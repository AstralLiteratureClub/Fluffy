package bet.astral.fluffy.listeners.new_player;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.listeners.IgnoreRegistration;
import bet.astral.fluffy.listeners.death.PickupPriorityListener;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Lets players with little playtime keep their inventory on death.
 * Runs at HIGH so MONITOR listeners (e.g. {@link PickupPriorityListener}) see the final drop list.
 */

@IgnoreRegistration
public class NewPlayerKeepInventoryListener implements Listener {
    private static final long TICKS_PER_MINUTE = 20L * 60L;

    private final FluffyCombat fluffy;

    public NewPlayerKeepInventoryListener(FluffyCombat fluffy) {
        this.fluffy = fluffy;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(@NotNull PlayerDeathEvent event) {
        CombatConfig config = fluffy.getCombatConfig();
        if (config == null || !config.isNewPlayerKeepInventory() || event.getKeepInventory()) {
            return;
        }
        Player player = event.getPlayer();
        // Combat-log NPCs and other plugin NPCs have their own drop rules.
        if (fluffy.getNpcManager() != null && fluffy.getNpcManager().isNPC(player)) {
            return;
        }

        long playedTicks = player.getStatistic(Statistic.PLAY_ONE_MINUTE); // despite the name, this is in ticks
        if (playedTicks >= config.getNewPlayerKeepInventoryTicks() * TICKS_PER_MINUTE) {
            return;
        }

        event.setKeepInventory(true);
        event.getDrops().clear();
    }
}
