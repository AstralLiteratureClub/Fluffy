package bet.astral.fluffy.listeners.combat.mobility;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatUser;
import bet.astral.fluffy.events.player.PlayerCombatFullEndEvent;
import bet.astral.fluffy.configs.CombatConfig;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerToggleFlightEvent;

public class FlightWhileInCombatListener implements Listener {
	private final FluffyCombat fluffy;

	public FlightWhileInCombatListener(FluffyCombat fluffy) {
		this.fluffy = fluffy;
	}

	@EventHandler
	private void onCombatEnd(PlayerCombatFullEndEvent event){
		OfflinePlayer player = event.getPlayer();
		if (player instanceof Player oPlayer && fluffy.getUserManager() != null){
			CombatUser user = fluffy.getUserManager().getUser(oPlayer);
			if (user == null) {
				return;
			}
			ScheduledTask task = user.getTaskFlightTimer();
			if (task != null && !task.isCancelled()){
				task.cancel();
				if (fluffy.getCombatConfig() != null) {
					user.setFlightTimer(fluffy.getCombatConfig().getFlightTicks());
				}
				user.setTaskFlightTimer(null);
			}
		}
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	private void onFlightToggle(PlayerToggleFlightEvent event){
		if (fluffy.getCombatConfig() == null || fluffy.getCombatConfig().getFlightMode() == CombatConfig.FlightMode.ALLOW){
			return;
		}
		if (!event.isFlying()){
			return;
		}
		Player player = event.getPlayer();
		if (fluffy.getCombatManager() != null && fluffy.getCombatManager().hasTags(player)){
			boolean toggleOn = player.isFlying();
			if (!toggleOn) {
				if (fluffy.getUserManager() != null) {
					CombatUser user = fluffy.getUserManager().getUser(player);
					if (user != null && user.getTaskFlightTimer() != null && !user.getTaskFlightTimer().isCancelled()){
						user.getTaskFlightTimer().cancel();
						user.setTaskFlightTimer(null);
					}
				}
			} else {
				if (fluffy.getCombatConfig().getFlightMode() == CombatConfig.FlightMode.DENY) {
					event.setCancelled(true);
					return;
				}
			}
			if (fluffy.getUserManager() == null) {
				return;
			}
			CombatUser user = fluffy.getUserManager().getUser(player);
			if (user == null) {
				return;
			}
			if (user.getTaskFlightTimer() != null && !user.getTaskFlightTimer().isCancelled()){
				user.getTaskFlightTimer().cancel();
				user.setTaskFlightTimer(null);
			}
			user.setFlightTimer(fluffy.getCombatConfig().getFlightTicks());
			user.setTaskFlightTimer(player.getScheduler().runAtFixedRate(fluffy,
					task -> {
						if (!player.isOnline()){
							task.cancel();
							user.setTaskFlightTimer(null);
							if (fluffy.getCombatConfig() != null) {
								user.setFlightTimer(fluffy.getCombatConfig().getFlightTicks());
							}
							return;
						}
						user.setFlightTimer(user.getFlightTimer() - 1);
						if (user.getFlightTimer() <= 0){
							task.cancel();
							user.setTaskFlightTimer(null);
							if (player.isOnline()) {
								player.setAllowFlight(false);
							}
						}
					}, () -> {
						user.setTaskFlightTimer(null);
						if (fluffy.getCombatConfig() != null) {
							user.setFlightTimer(fluffy.getCombatConfig().getFlightTicks());
						}
					}, 1L, 1L));
		}
	}
}
