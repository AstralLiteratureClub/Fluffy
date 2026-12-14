package bet.astral.fluffy.listeners.movement;

import bet.astral.fluffy.api.events.CombatEnterEvent;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerEvent;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.hooks.npc.citizens.CitizensNPCManager;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.manager.CombatManager;

import com.destroystokyo.paper.event.player.PlayerElytraBoostEvent;
import com.jeff_media.armorequipevent.ArmorEquipEvent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

public class ElytraListener implements Listener {
    private final FluffyCombat fluffy;
    public static final NamespacedKey ELYTRA_KEY = new NamespacedKey("fluffy", "elytra");


    public ElytraListener(FluffyCombat fluffy) {
        this.fluffy = fluffy;
    }

    public static <P, C> void setValue(ItemStack itemStack, NamespacedKey key, PersistentDataType<P, C> type, C value) {
        if (itemStack == null || itemStack.isEmpty()) {
            return;
        }
        itemStack.editPersistentDataContainer(pdc->pdc.set(key, type, value));
    }

    public static void resetValue(ItemStack itemStack, NamespacedKey key) {
        if (itemStack == null || itemStack.isEmpty()) {
            return;
        }
        itemStack.editPersistentDataContainer(pdc->pdc.remove(key));
    }

    public static ItemStack makeUnflyableElytra(ItemStack itemStack) {
        if (itemStack == null || itemStack.isEmpty() || itemStack.getItemMeta() == null) {
            return itemStack;
        }
        if (!itemStack.hasData(DataComponentTypes.GLIDER)){
            return itemStack;
        }

        itemStack.unsetData(DataComponentTypes.GLIDER);
        setValue(itemStack, ELYTRA_KEY, PersistentDataType.BOOLEAN, true);
        return itemStack;
    }

    public static ItemStack convertElytraBack(ItemStack itemStack) {
        if (itemStack == null || itemStack.isEmpty() || itemStack.getItemMeta() == null) {
            return itemStack;
        }
        if (!itemStack.getPersistentDataContainer().has(ELYTRA_KEY)) {
            return itemStack;
        }
        itemStack.setData(DataComponentTypes.GLIDER);
        resetValue(itemStack, ELYTRA_KEY);
        return itemStack;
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
    }

    @EventHandler(ignoreCancelled = true)
    public void onCombatEnter(CombatEnterEvent event) {
        handleElytraItem((Player) event.getCombatTag().getVictim().getPlayer());
        if (event.getCombatTag().getAttacker().getPlayer() instanceof Player player) {
            handleElytraItem(player);
        }
    }

    public void handleElytraItem(@NonNull Player player) {
        ItemStack itemStack = player.getInventory().getChestplate();
        if (itemStack.isEmpty()){
            return;
        }
        if (itemStack.hasData(DataComponentTypes.GLIDER)){
            return;
        }

        player.getInventory().setChestplate(
                makeUnflyableElytra(itemStack));
    }


    public void fixItemsList(List<ItemStack> items) {
        if (items == null) return;
        List<ItemStack> newDrops = new ArrayList<>();
        for (ItemStack itemStack : items) {
            if (itemStack != null && !itemStack.isEmpty() && itemStack.getItemMeta() != null && itemStack.getPersistentDataContainer().has(ELYTRA_KEY)) {
                convertElytraBack(itemStack);
                newDrops.add(itemStack);
            } else if (itemStack != null) {
                newDrops.add(itemStack);
            }
        }
        items.clear();
        items.addAll(newDrops);
    }

    private void handleEvent(PlayerEvent event) {
        for (ItemStack itemStack : event.getPlayer().getInventory().getContents()) {
            if (itemStack == null || itemStack.isEmpty()) {
                continue;
            }
            convertElytraBack(itemStack);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    private void onQuit(PlayerQuitEvent event) {
        handleEvent(event);
    }

    @EventHandler
    private void onItemDrop(PlayerDropItemEvent event) {
        event.getItemDrop().setItemStack(
                convertElytraBack(event.getItemDrop().getItemStack()));
    }

    @EventHandler
    private void onItemPickup(PlayerAttemptPickupItemEvent event) {
        event.getItem().setItemStack(
                convertElytraBack(event.getItem().getItemStack()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onItemInventoryPickup(InventoryClickEvent event) {
        event.setCurrentItem(convertElytraBack(event.getCurrentItem()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onSwap(ArmorEquipEvent event) {
        event.setOldArmorPiece(convertElytraBack(event.getOldArmorPiece()));
        event.setNewArmorPiece(convertElytraBack(event.getNewArmorPiece()));

        if (fluffy.getCombatManager().hasTags(event.getPlayer())){
            event.setNewArmorPiece(makeUnflyableElytra(event.getNewArmorPiece()));
        }
    }

    @EventHandler
    private void onEntityToggleGlide(EntityToggleGlideEvent e) {
        if (!(e.getEntity() instanceof Player player)) return;
        ItemStack itemStack = player.getInventory().getChestplate();
        if (!itemStack.hasData(DataComponentTypes.GLIDER)) {
            return;
        }
        if (fluffy.getCombatConfig() == null || fluffy.getCombatConfig().getElytraMode() == CombatConfig.ElytraMode.TRUE) {
            return;
        }
        CombatManager combatManager = fluffy.getCombatManager();
        if (combatManager == null || !combatManager.hasTags(player)) {
            return;
        }
        if (!player.isGliding()) {
            fluffy.getMessenger().message(player, Translations.COMBAT_CANNOT_USE_ELYTRA);
        }

        e.setCancelled(true);
        player.setGliding(false);
        player.getScheduler().runDelayed(fluffy, (task) -> {
            if (player.isOnline()) {
                player.setGliding(false);
            }
        }, null, 2);
        player.getInventory().setChestplate(makeUnflyableElytra(itemStack));

        player.getScheduler().runDelayed(fluffy, (task) -> {
            if (!player.isOnline()) return;
            for (ItemStack item : player.getInventory().getContents()) {
                if (item == null || item.isEmpty() || item.getItemMeta() == null || !item.getPersistentDataContainer().has(ELYTRA_KEY)) {
                    continue;
                }
                convertElytraBack(item);
            }
        }, null, 25);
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