package bet.astral.fluffy.listeners.death;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.api.events.death.CombatDeathEvent;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Gives the killer exclusive pickup rights to the victim's death drops for a configurable time.
 * <p>
 * Flow:
 * <ol>
 *     <li>{@link CombatDeathEvent} (fired during {@link PlayerDeathEvent} LOWEST) records the killer.</li>
 *     <li>{@link PlayerDeathEvent} MONITOR snapshots the final drop list and opens a capture window.</li>
 *     <li>Paper spawns the drops synchronously right after the death event. Each matching
 *     {@link ItemSpawnEvent} gets the killer and an expiry stored in the item's PDC.</li>
 *     <li>Pickup (players, mobs, hoppers) and merging are blocked while the protection is active.</li>
 * </ol>
 * The vanilla item owner is deliberately NOT used: it is saved with the entity and has no expiry,
 * so items in chunks that unload (or a server stop) before release would stay locked. The PDC
 * expiry is wall-clock based and simply stops applying once it has passed, so nothing needs to be released.
 */
public class PickupPriorityListener implements Listener {
    /** Death drops spawn at the victim's position; allow some slack for spread/eye height. */
    private static final double MAX_DROP_DISTANCE_SQUARED = 3.0 * 3.0;
    private static final long MILLIS_PER_TICK = 50L;

    private final FluffyCombat fluffy;
    private final NamespacedKey ownerKey;
    private final NamespacedKey expiryKey;
    /** victim -> killer, filled by CombatDeathEvent and consumed by PlayerDeathEvent MONITOR. */
    private final Map<UUID, UUID> pendingKillers = new ConcurrentHashMap<>();
    /** Deaths whose drops are being spawned this tick. A list, as a spawn handler can trigger a nested death. */
    private final List<DropCapture> captures = new CopyOnWriteArrayList<>();
    /**
     * Latest expiry handed out since enable. Lets every handler skip the PDC lookup when nothing can be protected.
     * Items still protected across a restart lose protection early, which is acceptable for a few-seconds window.
     */
    private volatile long latestExpiry;

    public PickupPriorityListener(FluffyCombat fluffy) {
        this.fluffy = fluffy;
        this.ownerKey = new NamespacedKey(fluffy, "pickup_priority_owner");
        this.expiryKey = new NamespacedKey(fluffy, "pickup_priority_expiry");
    }

    private boolean isEnabled() {
        CombatConfig config = fluffy.getCombatConfig();
        return config != null && config.isItemPickupPriority() && config.getPickupPriorityTicks() > 0;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCombatDeath(@NotNull CombatDeathEvent event) {
        if (!isEnabled()) {
            return;
        }
        OfflinePlayer damager = event.getDamager();
        //noinspection ConstantValue - damager can be null despite the annotation (see CombatDeathListener)
        if (damager == null) {
            return;
        }
        UUID victimId = event.getVictim().getUniqueId();
        if (victimId.equals(damager.getUniqueId())) {
            return;
        }
        pendingKillers.put(victimId, damager.getUniqueId());
    }

    // Not ignoreCancelled: the pending killer entry must always be consumed to avoid leaking it.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(@NotNull PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        UUID killerId = pendingKillers.remove(victim.getUniqueId());

        // keepInventory is not checked on purpose: loot tables/plugins can still add drops.
        if (event.isCancelled() || event.getDrops().isEmpty() || !isEnabled()) {
            return;
        }
        // Same exclusion as CombatDeathListener; NPC plugins handle their own drops.
        if (fluffy.getNpcManager() != null && fluffy.getNpcManager().isNPC(victim)) {
            return;
        }
        if (killerId == null) {
            Player killer = victim.getKiller();
            if (killer == null || killer.getUniqueId().equals(victim.getUniqueId())) {
                return;
            }
            killerId = killer.getUniqueId();
        }

        List<ItemStack> expected = new ArrayList<>(event.getDrops().size());
        for (ItemStack drop : event.getDrops()) {
            if (drop != null && !drop.isEmpty()) {
                expected.add(drop.clone());
            }
        }
        if (expected.isEmpty()) {
            return;
        }

        long expiry = System.currentTimeMillis() + fluffy.getCombatConfig().getPickupPriorityTicks() * MILLIS_PER_TICK;
        latestExpiry = Math.max(latestExpiry, expiry);
        DropCapture capture = new DropCapture(killerId, expiry, victim.getLocation(), expected);
        captures.add(capture);

        // Drops spawn in the same tick; drop leftover expectations (e.g. cancelled spawns) next tick on the region.
        Location deathLoc = victim.getLocation();
        fluffy.getServer().getRegionScheduler().execute(fluffy, deathLoc, () -> captures.remove(capture));
    }

    // LOWEST so we see the stack before other plugins modify it; tagging a spawn that is later cancelled is harmless.
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onItemSpawn(@NotNull ItemSpawnEvent event) {
        if (captures.isEmpty()) {
            return;
        }
        Item item = event.getEntity();
        Location location = item.getLocation();
        ItemStack stack = item.getItemStack();
        // Newest first: a nested death fires its spawns before the outer death's remaining drops.
        for (int i = captures.size() - 1; i >= 0; i--) {
            DropCapture capture;
            try {
                capture = captures.get(i);
            } catch (IndexOutOfBoundsException ignored) {
                continue;
            }
            if (location.getWorld() != capture.world
                    || location.distanceSquared(capture.location) > MAX_DROP_DISTANCE_SQUARED
                    || !capture.consume(stack)) {
                continue;
            }
            PersistentDataContainer pdc = item.getPersistentDataContainer();
            pdc.set(ownerKey, PersistentDataType.LONG_ARRAY,
                    new long[]{capture.killer.getMostSignificantBits(), capture.killer.getLeastSignificantBits()});
            pdc.set(expiryKey, PersistentDataType.LONG, capture.expiry);
            if (capture.isEmpty()) {
                captures.remove(capture);
            }
            return;
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEntityPickup(@NotNull EntityPickupItemEvent event) {
        Protection protection = getProtection(event.getItem());
        if (protection != null && !protection.isOwner(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInventoryPickup(@NotNull InventoryPickupItemEvent event) {
        if (getProtection(event.getItem()) != null) {
            event.setCancelled(true);
        }
    }

    /** Merging would give the merged stack only one of the two protections. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onItemMerge(@NotNull ItemMergeEvent event) {
        Protection source = getProtection(event.getEntity());
        Protection target = getProtection(event.getTarget());
        if ((source != null || target != null) && (source == null || !source.equals(target))) {
            event.setCancelled(true);
        }
    }

    /**
     * @return the active protection of the item, or null if it has none or it has expired.
     * Expired markers are removed lazily.
     */
    private @Nullable Protection getProtection(@NotNull Item item) {
        long now = System.currentTimeMillis();
        if (now > latestExpiry) {
            return null;
        }
        PersistentDataContainer pdc = item.getPersistentDataContainer();
        Long expiry = pdc.get(expiryKey, PersistentDataType.LONG);
        if (expiry == null) {
            return null;
        }
        long[] owner = pdc.get(ownerKey, PersistentDataType.LONG_ARRAY);
        if (now > expiry || owner == null || owner.length != 2) {
            pdc.remove(expiryKey);
            pdc.remove(ownerKey);
            return null;
        }
        return new Protection(owner[0], owner[1], expiry);
    }

    private record Protection(long ownerMost, long ownerLeast, long expiry) {
        boolean isOwner(@NotNull UUID uuid) {
            return uuid.getMostSignificantBits() == ownerMost && uuid.getLeastSignificantBits() == ownerLeast;
        }
    }

    private static final class DropCapture {
        private final UUID killer;
        private final long expiry;
        private final World world;
        private final Location location;
        private final List<ItemStack> expected;

        private DropCapture(UUID killer, long expiry, Location location, List<ItemStack> expected) {
            this.killer = killer;
            this.expiry = expiry;
            this.world = location.getWorld();
            this.location = location;
            this.expected = expected;
        }

        /** Removes a matching expected drop. Only spawned items matching the death drops get protected. */
        private synchronized boolean consume(@NotNull ItemStack spawned) {
            for (Iterator<ItemStack> it = expected.iterator(); it.hasNext(); ) {
                ItemStack drop = it.next();
                if (drop.getAmount() == spawned.getAmount() && drop.isSimilar(spawned)) {
                    it.remove();
                    return true;
                }
            }
            return false;
        }

        private synchronized boolean isEmpty() {
            return expected.isEmpty();
        }
    }
}
