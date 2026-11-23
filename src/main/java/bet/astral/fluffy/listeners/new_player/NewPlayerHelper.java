package bet.astral.fluffy.listeners.new_player;

import bet.astral.fluffy.FluffyCombat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import org.bukkit.Statistic;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class NewPlayerHelper {
    public static boolean isDamageProtected(FluffyCombat fluffy, Player player) {
        if (!fluffy.getCombatConfig().isNewPlayerDamageProtection()) {
            return false;
        }
        return getDamageProtectedTicksLeft(fluffy, player) > 0;
    }

    public static int getDamageProtectedTicksLeft(FluffyCombat fluffy, Player player) {
        int protectionTicks = fluffy.getCombatConfig().getNewPlayerDamageProtectionTicks();
        int playtimeTicks = getPlaytimeTicks(player);

        int ticksLeft = playtimeTicks - protectionTicks;

        return Math.min(ticksLeft, 0);
    }

    public static int getPlaytimeTicks(Player player) {
        return player.getStatistic(Statistic.PLAY_ONE_MINUTE);
    }

    public static boolean isNaked(Player player) {
        return
                (!isArmor(player, EquipmentSlot.HEAD) &&
                        !isArmor(player, EquipmentSlot.CHEST) &&
                        !isArmor(player, EquipmentSlot.LEGS) &&
                        !isArmor(player, EquipmentSlot.FEET)
                );
    }

    public static boolean isArmor(Player player, EquipmentSlot slot) {
        return hasArmorProtection(player.getInventory().getItem(slot));
    }

    public static boolean hasArmorProtection(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) {
            return false;
        }

        ItemAttributeModifiers modifiers = item.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (modifiers == null) {
            return false;
        }

        return modifiers.modifiers().stream().anyMatch(entry ->
                (entry.attribute() == Attribute.ARMOR || entry.attribute() == Attribute.ARMOR_TOUGHNESS)
                        && entry.modifier().getAmount() > 0
                        && entry.modifier().getSlotGroup() != EquipmentSlotGroup.HAND
                        && entry.modifier().getSlotGroup() != EquipmentSlotGroup.MAINHAND
                        && entry.modifier().getSlotGroup() != EquipmentSlotGroup.OFFHAND
        );
    }
}
