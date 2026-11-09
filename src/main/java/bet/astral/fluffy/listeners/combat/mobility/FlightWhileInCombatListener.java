package bet.astral.fluffy.listeners.combat.mobility;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatUser;
import bet.astral.fluffy.events.player.PlayerCombatFullEndEvent;
import bet.astral.fluffy.configs.CombatConfig;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.scheduler.BukkitTask;

public class FlightWhileInCombatListener implements Listener {
	private final FluffyCombat fluffy;

	public FlightWhileInCombatListener(FluffyCombat fluffy) {
		this.fluffy = fluffy;
	}

	@EventHandler
	private void onCombatEnd(PlayerCombatFullEndEvent event){
		OfflinePlayer player = event.player();
		if (player instanceof Player oPlayer && fluffy.getUserManager() != null){
			CombatUser user = fluffy.getUserManager().getUser(oPlayer);
			if (user == null) {
				return;
			}
			BukkitTask task = user.getTaskFlightTimer();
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
			user.setTaskFlightTimer(fluffy.getServer().getScheduler().runTaskTimer(fluffy,
					()->{
						if (!player.isOnline()){
							if (user.getTaskFlightTimer() != null) {
								user.getTaskFlightTimer().cancel();
								user.setTaskFlightTimer(null);
							}
							if (fluffy.getCombatConfig() != null) {
								user.setFlightTimer(fluffy.getCombatConfig().getFlightTicks());
							}
							return;
						}
						user.setFlightTimer(user.getFlightTimer() - 1);
						if (user.getFlightTimer() <= 0){
							if (user.getTaskFlightTimer() != null) {
								user.getTaskFlightTimer().cancel();
								user.setTaskFlightTimer(null);
							}
							if (player.isOnline()) {
								player.setAllowFlight(false);
							}
						}
					}, 1, 1));
		}
	}
}
