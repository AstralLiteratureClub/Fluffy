package bet.astral.fluffy.listeners.movement;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.user.BlockCombatUser;
import bet.astral.fluffy.api.combat.user.CombatUser;
import bet.astral.fluffy.api.events.CombatEnterEvent;
import bet.astral.fluffy.api.events.player.PlayerCombatEndEvent;
import bet.astral.fluffy.api.events.player.PlayerCombatFullEndEvent;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.hooks.npc.citizens.CitizensNPCManager;
import bet.astral.fluffy.manager.CombatManager;
import bet.astral.fluffy.messenger.Translations;
import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import com.destroystokyo.paper.event.player.PlayerElytraBoostEvent;
import com.jeff_media.armorequipevent.ArmorEquipEvent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseArmorEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ElytraListener implements Listener {
    private final FluffyCombat fluffy;
    public static final NamespacedKey ELYTRA_KEY = new NamespacedKey("fluffy", "elytra");
    private final Set<UUID> affectedPlayers = ConcurrentHashMap.newKeySet();

    public ElytraListener(FluffyCombat fluffy) {
        this.fluffy = fluffy;

        Bukkit.getGlobalRegionScheduler().runAtFixedRate(fluffy, task -> {
            if (FluffyCombat.emergencyStop || !fluffy.isEnabled()) {
                task.cancel();
                return;
            }
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (isNPC(player)) {
                    continue;
                }
                if (isPlayerElytraRestricted(player)) {
                    runOnPlayerThread(player, () -> {
                        if (player.isOnline() && isPlayerElytraRestricted(player)) {
                            handleElytraItem(player);
                        }
                    });
                } else if (affectedPlayers.contains(player.getUniqueId())) {
                    runOnPlayerThread(player, () -> {
                        if (player.isOnline() && !isPlayerElytraRestricted(player)) {
                            restorePlayerElytras(player);
                            affectedPlayers.remove(player.getUniqueId());
                        }
                    });
                }
            }
        }, 5L, 5L);
    }

    public static <P, C> void setValue(ItemStack itemStack, NamespacedKey key, PersistentDataType<P, C> type, C value) {
        if (itemStack == null || itemStack.isEmpty()) {
            return;
        }
        itemStack.editPersistentDataContainer(pdc -> pdc.set(key, type, value));
    }

    public static void resetValue(ItemStack itemStack, NamespacedKey key) {
        if (itemStack == null || itemStack.isEmpty()) {
            return;
        }
        itemStack.editPersistentDataContainer(pdc -> pdc.remove(key));
    }

    public static boolean isGliderItem(@Nullable ItemStack itemStack) {
        return itemStack != null && !itemStack.isEmpty() && itemStack.hasData(DataComponentTypes.GLIDER);
    }

    public static boolean isUnflyableElytra(@Nullable ItemStack itemStack) {
        return itemStack != null && !itemStack.isEmpty() && itemStack.getPersistentDataContainer().has(ELYTRA_KEY);
    }

    public static ItemStack makeUnflyableElytra(ItemStack itemStack) {
        if (!isGliderItem(itemStack)) {
            return itemStack;
        }

        itemStack.unsetData(DataComponentTypes.GLIDER);
        setValue(itemStack, ELYTRA_KEY, PersistentDataType.BOOLEAN, true);
        return itemStack;
    }

    public static ItemStack convertElytraBack(ItemStack itemStack) {
        if (!isUnflyableElytra(itemStack)) {
            return itemStack;
        }
        itemStack.resetData(DataComponentTypes.GLIDER);
        if (!itemStack.hasData(DataComponentTypes.GLIDER)) {
            itemStack.setData(DataComponentTypes.GLIDER);
        }
        resetValue(itemStack, ELYTRA_KEY);
        return itemStack;
    }

    public static boolean disablePlayerElytras(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        if (player.isGliding()) {
            player.setGliding(false);
        }

        boolean modified = false;
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (isGliderItem(item)) {
                inventory.setItem(i, makeUnflyableElytra(item));
                modified = true;
            } else if (isUnflyableElytra(item)) {
                modified = true;
            }
        }

        ItemStack cursor = player.getItemOnCursor();
        if (isGliderItem(cursor)) {
            player.setItemOnCursor(makeUnflyableElytra(cursor));
            modified = true;
        } else if (isUnflyableElytra(cursor)) {
            modified = true;
        }

        Inventory top = player.getOpenInventory().getTopInventory();
        if (top.getType() == InventoryType.CRAFTING) {
            for (int i = 0; i < top.getSize(); i++) {
                ItemStack item = top.getItem(i);
                if (isGliderItem(item)) {
                    top.setItem(i, makeUnflyableElytra(item));
                    modified = true;
                } else if (isUnflyableElytra(item)) {
                    modified = true;
                }
            }
        }
        return modified;
    }

    public static void restorePlayerElytras(@Nullable Player player) {
        if (player == null) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (isUnflyableElytra(item)) {
                inventory.setItem(i, convertElytraBack(item));
            }
        }

        ItemStack cursor = player.getItemOnCursor();
        if (isUnflyableElytra(cursor)) {
            player.setItemOnCursor(convertElytraBack(cursor));
        }

        Inventory top = player.getOpenInventory().getTopInventory();
        restoreInventoryElytras(top);
    }

    public static void restoreInventoryElytras(@Nullable Inventory inventory) {
        if (inventory == null) {
            return;
        }
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (isUnflyableElytra(item)) {
                inventory.setItem(i, convertElytraBack(item));
            }
        }
    }

    private boolean isNPC(@Nullable Player player) {
        return player != null && fluffy.getNpcManager() != null && fluffy.getNpcManager().isNPC(player);
    }

    private boolean isElytraRestrictedByConfig() {
        CombatConfig config = fluffy.getCombatConfig();
        return config != null && config.getElytraMode() != CombatConfig.ElytraMode.TRUE;
    }

    private boolean isPlayerElytraRestricted(@Nullable Player player) {
        if (player == null || isNPC(player) || !isElytraRestrictedByConfig()) {
            return false;
        }
        CombatManager combatManager = fluffy.getCombatManager();
        return combatManager != null && combatManager.hasTags(player);
    }

    private void runOnPlayerThread(@NonNull Player player, @NonNull Runnable action) {
        if (Bukkit.isOwnedByCurrentRegion(player)) {
            action.run();
        } else {
            player.getScheduler().run(fluffy, task -> action.run(), null);
        }
    }

    private @Nullable Player resolveOnlinePlayer(@Nullable CombatUser user) {
        if (user == null || user instanceof BlockCombatUser || user.getUniqueId() == null) {
            return null;
        }
        Player player = Bukkit.getPlayer(user.getUniqueId());
        return (player != null && !isNPC(player)) ? player : null;
    }

    private void scheduleGlideStopFollowUp(@NonNull Player player) {
        player.getScheduler().runDelayed(fluffy, task -> {
            if (player.isOnline() && isPlayerElytraRestricted(player)) {
                if (player.isGliding()) {
                    player.setGliding(false);
                }
                handleElytraItem(player);
            }
        }, null, 1L);
    }

    public void handleElytraItem(@NonNull Player player) {
        if (disablePlayerElytras(player)) {
            affectedPlayers.add(player.getUniqueId());
        }
    }

    private void handleCombatEnd(@Nullable OfflinePlayer offlinePlayer) {
        if (offlinePlayer == null) {
            return;
        }
        CombatManager combatManager = fluffy.getCombatManager();
        if (combatManager != null && combatManager.hasTags(offlinePlayer)) {
            return;
        }
        Player player = offlinePlayer.getPlayer();
        if (player == null || isNPC(player)) {
            affectedPlayers.remove(offlinePlayer.getUniqueId());
            return;
        }
        runOnPlayerThread(player, () -> {
            if (!isPlayerElytraRestricted(player)) {
                restorePlayerElytras(player);
                affectedPlayers.remove(player.getUniqueId());
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCombatEnter(CombatEnterEvent event) {
        if (!isElytraRestrictedByConfig()) {
            return;
        }
        Player victim = resolveOnlinePlayer(event.getCombatTag().getVictim());
        if (victim != null) {
            runOnPlayerThread(victim, () -> {
                handleElytraItem(victim);
                scheduleGlideStopFollowUp(victim);
            });
        }

        Player attacker = resolveOnlinePlayer(event.getCombatTag().getAttacker());
        if (attacker != null && (victim == null || !attacker.getUniqueId().equals(victim.getUniqueId()))) {
            runOnPlayerThread(attacker, () -> {
                handleElytraItem(attacker);
                scheduleGlideStopFollowUp(attacker);
            });
        }
    }

    @EventHandler
    public void onPlayerCombatEnd(PlayerCombatEndEvent event) {
        handleCombatEnd(event.getPlayer());
    }

    @EventHandler
    public void onPlayerCombatFullEnd(PlayerCombatFullEndEvent event) {
        handleCombatEnd(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onDeath(PlayerDeathEvent event) {
        // Citizens 2 break this completely with their own NPCs
        if (fluffy.getNpcManager() != null && fluffy.getNpcManager() instanceof CitizensNPCManager
                && fluffy.getNpcManager().isNPC(event.getPlayer())) {
            return;
        }

        fixItemsList(event.getDrops());
        fixItemsList(event.getItemsToKeep());
        restorePlayerElytras(event.getEntity());
        affectedPlayers.remove(event.getEntity().getUniqueId());
    }

    public void fixItemsList(List<ItemStack> items) {
        if (items == null) {
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            ItemStack itemStack = items.get(i);
            if (isUnflyableElytra(itemStack)) {
                items.set(i, convertElytraBack(itemStack));
            }
        }
    }

    @EventHandler
    private void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (isNPC(player)) {
            return;
        }
        if (isPlayerElytraRestricted(player)) {
            handleElytraItem(player);
        } else {
            restorePlayerElytras(player);
            affectedPlayers.remove(player.getUniqueId());
        }
    }

    @EventHandler
    private void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (isNPC(player)) {
            return;
        }
        if (isPlayerElytraRestricted(player)) {
            handleElytraItem(player);
        } else {
            restorePlayerElytras(player);
            affectedPlayers.remove(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    private void onQuitLowest(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        restorePlayerElytras(player);
        affectedPlayers.remove(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private void onQuitMonitor(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        restorePlayerElytras(player);
        affectedPlayers.remove(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onItemDrop(PlayerDropItemEvent event) {
        ItemStack dropped = event.getItemDrop().getItemStack();
        if (isUnflyableElytra(dropped)) {
            event.getItemDrop().setItemStack(convertElytraBack(dropped));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player) || isNPC(player)) {
            return;
        }
        ItemStack groundStack = event.getItem().getItemStack();
        if (isPlayerElytraRestricted(player)) {
            if (event.getRemaining() == 0 && isGliderItem(groundStack)) {
                event.getItem().setItemStack(makeUnflyableElytra(groundStack));
                affectedPlayers.add(player.getUniqueId());
            }
            player.getScheduler().run(fluffy, task -> {
                if (player.isOnline() && isPlayerElytraRestricted(player)) {
                    handleElytraItem(player);
                }
            }, null);
        } else if (isUnflyableElytra(groundStack)) {
            event.getItem().setItemStack(convertElytraBack(groundStack));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    private void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!isPlayerElytraRestricted(player)) {
            return;
        }
        PlayerInventory inv = player.getInventory();
        boolean changed = false;
        ItemStack main = inv.getItemInMainHand();
        if (isGliderItem(main)) {
            inv.setItemInMainHand(makeUnflyableElytra(main));
            changed = true;
        }
        ItemStack off = inv.getItemInOffHand();
        if (isGliderItem(off)) {
            inv.setItemInOffHand(makeUnflyableElytra(off));
            changed = true;
        }
        ItemStack chest = inv.getChestplate();
        if (isGliderItem(chest)) {
            inv.setChestplate(makeUnflyableElytra(chest));
            changed = true;
        }
        if (changed) {
            affectedPlayers.add(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        if (!isPlayerElytraRestricted(player)) {
            return;
        }
        ItemStack item = player.getInventory().getItem(event.getNewSlot());
        if (isGliderItem(item)) {
            player.getInventory().setItem(event.getNewSlot(), makeUnflyableElytra(item));
            affectedPlayers.add(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onSwapHandItems(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (!isPlayerElytraRestricted(player)) {
            return;
        }
        if (isGliderItem(event.getMainHandItem())) {
            event.setMainHandItem(makeUnflyableElytra(event.getMainHandItem()));
            affectedPlayers.add(player.getUniqueId());
        }
        if (isGliderItem(event.getOffHandItem())) {
            event.setOffHandItem(makeUnflyableElytra(event.getOffHandItem()));
            affectedPlayers.add(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || isNPC(player)) {
            return;
        }
        Inventory top = event.getView().getTopInventory();
        boolean externalTop = top.getType() != InventoryType.CRAFTING && top.getType() != InventoryType.CREATIVE;

        if (!isPlayerElytraRestricted(player)) {
            if (isUnflyableElytra(event.getCurrentItem())) {
                event.setCurrentItem(convertElytraBack(event.getCurrentItem()));
            }
            if (isUnflyableElytra(event.getCursor())) {
                convertElytraBack(event.getCursor());
            }
            return;
        }

        if (!externalTop) {
            if (isGliderItem(event.getCurrentItem())) {
                event.setCurrentItem(makeUnflyableElytra(event.getCurrentItem()));
                affectedPlayers.add(player.getUniqueId());
            }
            if (isGliderItem(event.getCursor())) {
                makeUnflyableElytra(event.getCursor());
                affectedPlayers.add(player.getUniqueId());
            }
        } else if (event.isShiftClick()) {
            if (event.getClickedInventory() == event.getView().getBottomInventory()) {
                if (isUnflyableElytra(event.getCurrentItem())) {
                    event.setCurrentItem(convertElytraBack(event.getCurrentItem()));
                }
            } else if (event.getClickedInventory() == top) {
                if (isGliderItem(event.getCurrentItem())) {
                    event.setCurrentItem(makeUnflyableElytra(event.getCurrentItem()));
                    affectedPlayers.add(player.getUniqueId());
                }
            }
        }

        player.getScheduler().run(fluffy, task -> {
            if (externalTop) {
                restoreInventoryElytras(top);
            }
            if (!player.isOnline()) {
                return;
            }
            if (isPlayerElytraRestricted(player)) {
                handleElytraItem(player);
            } else {
                restorePlayerElytras(player);
                affectedPlayers.remove(player.getUniqueId());
            }
        }, null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || isNPC(player)) {
            return;
        }
        Inventory top = event.getView().getTopInventory();
        boolean externalTop = top.getType() != InventoryType.CRAFTING && top.getType() != InventoryType.CREATIVE;

        player.getScheduler().run(fluffy, task -> {
            if (externalTop) {
                restoreInventoryElytras(top);
            }
            if (!player.isOnline()) {
                return;
            }
            if (isPlayerElytraRestricted(player)) {
                handleElytraItem(player);
            } else {
                restorePlayerElytras(player);
                affectedPlayers.remove(player.getUniqueId());
            }
        }, null);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    private void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player) || isNPC(player)) {
            return;
        }
        Inventory top = event.getView().getTopInventory();
        if (top.getType() != InventoryType.CRAFTING && top.getType() != InventoryType.CREATIVE) {
            restoreInventoryElytras(top);
        }
        if (isPlayerElytraRestricted(player)) {
            handleElytraItem(player);
        } else if (affectedPlayers.contains(player.getUniqueId())) {
            restorePlayerElytras(player);
            affectedPlayers.remove(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onInventoryMoveItem(InventoryMoveItemEvent event) {
        if (isUnflyableElytra(event.getItem())) {
            event.setItem(convertElytraBack(event.getItem()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onArmorStandManipulate(PlayerArmorStandManipulateEvent event) {
        Player player = event.getPlayer();
        ArmorStand stand = event.getRightClicked();
        stand.getScheduler().run(fluffy, task -> {
            EntityEquipment equipment = stand.getEquipment();
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (!stand.canUseEquipmentSlot(slot)) {
                    continue;
                }
                ItemStack item = equipment.getItem(slot);
                if (isUnflyableElytra(item)) {
                    equipment.setItem(slot, convertElytraBack(item));
                }
            }
        }, null);
        player.getScheduler().run(fluffy, task -> {
            if (!player.isOnline()) {
                return;
            }
            if (isPlayerElytraRestricted(player)) {
                handleElytraItem(player);
            } else {
                restorePlayerElytras(player);
            }
        }, null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onInteractEntity(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof ItemFrame frame)) {
            return;
        }
        Player player = event.getPlayer();
        frame.getScheduler().run(fluffy, task -> {
            ItemStack item = frame.getItem();
            if (isUnflyableElytra(item)) {
                frame.setItem(convertElytraBack(item));
            }
        }, null);
        player.getScheduler().run(fluffy, task -> {
            if (player.isOnline() && isPlayerElytraRestricted(player)) {
                handleElytraItem(player);
            }
        }, null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onDispenseArmor(BlockDispenseArmorEvent event) {
        if (event.getTargetEntity() instanceof Player player && isPlayerElytraRestricted(player)) {
            if (isGliderItem(event.getItem())) {
                event.setItem(makeUnflyableElytra(event.getItem()));
                affectedPlayers.add(player.getUniqueId());
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onSwap(ArmorEquipEvent event) {
        Player player = event.getPlayer();
        if (isPlayerElytraRestricted(player)) {
            if (isGliderItem(event.getOldArmorPiece())) {
                event.setOldArmorPiece(makeUnflyableElytra(event.getOldArmorPiece()));
                affectedPlayers.add(player.getUniqueId());
            }
            if (isGliderItem(event.getNewArmorPiece())) {
                event.setNewArmorPiece(makeUnflyableElytra(event.getNewArmorPiece()));
                affectedPlayers.add(player.getUniqueId());
            }
        } else {
            if (isUnflyableElytra(event.getOldArmorPiece())) {
                event.setOldArmorPiece(convertElytraBack(event.getOldArmorPiece()));
            }
            if (isUnflyableElytra(event.getNewArmorPiece())) {
                event.setNewArmorPiece(convertElytraBack(event.getNewArmorPiece()));
            }
        }
    }

    @EventHandler
    private void onArmorChange(PlayerArmorChangeEvent event) {
        Player player = event.getPlayer();
        if (isNPC(player)) {
            return;
        }
        if (isPlayerElytraRestricted(player)) {
            handleElytraItem(player);
        } else if (isUnflyableElytra(event.getNewItem()) || isUnflyableElytra(event.getOldItem())) {
            restorePlayerElytras(player);
            affectedPlayers.remove(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onEntityToggleGlide(EntityToggleGlideEvent e) {
        if (!(e.getEntity() instanceof Player player)) {
            return;
        }
        if (!e.isGliding()) {
            return;
        }
        if (!isPlayerElytraRestricted(player)) {
            return;
        }

        fluffy.getMessenger().message(player, Translations.COMBAT_CANNOT_USE_ELYTRA);
        e.setCancelled(true);
        handleElytraItem(player);
        scheduleGlideStopFollowUp(player);
    }

    @EventHandler
    private void onElytraBoost(PlayerElytraBoostEvent event) {
        if (fluffy.getCombatConfig() == null || fluffy.getCombatConfig().isElytraBoostAllowed()) {
            return;
        }
        CombatManager combatManager = fluffy.getCombatManager();
        Player player = event.getPlayer();
        if (combatManager != null && combatManager.hasTags(player)) {
            event.setCancelled(true);
            event.setShouldConsume(false);
            fluffy.getMessenger()
                    .message(player, Translations.COMBAT_CANNOT_USE_ELYTRA_BOOST);
        }
    }
}