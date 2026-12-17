package bet.astral.fluffy.listeners.region;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.events.player.PlayerCombatFullEndEvent;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Set;

public class RegionWallListener implements Listener {
    private final FluffyCombat fluffy;

    public RegionWallListener(FluffyCombat fluffy) {
        this.fluffy = fluffy;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player player = e.getPlayer();
        player.getScheduler().runAtFixedRate(fluffy, t->{
            if (!player.isOnline()) {
                t.cancel();
                return;
            }
            if (fluffy.getCombatManager() != null && fluffy.getCombatManager().hasTags(player)) {
                if (fluffy.getRegionManager() != null) {
                    fluffy.getRegionManager().checkAndReplaceBarrier(player);
                }
            }
        }, null, 5, 10);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (fluffy.getRegionManager() != null) {
            fluffy.getRegionManager().clearBarrierTracking(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onEnd(PlayerCombatFullEndEvent event) {
        OfflinePlayer oPlayer = event.getPlayer();
        if (oPlayer == null) {
            return;
        }
        if (fluffy.getNpcManager() != null && fluffy.getNpcManager().isNPC(oPlayer)){
            return;
        }

        if (oPlayer instanceof Player player){
            if (fluffy.getRegionManager() != null) {
                fluffy.getRegionManager().clearOldLocations(player, Set.of());
            }
        }
    }
}
