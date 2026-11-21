package bet.astral.fluffy.listeners;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatUser;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.events.PlayerFirstJoinEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;

public class ConnectionListener implements Listener {
	private final FluffyCombat fluffy;

	public ConnectionListener(FluffyCombat combat) {
		this.fluffy = combat;
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onFirstJoin(PlayerJoinEvent event) {
		if (!event.getPlayer().hasPlayedBefore()) {
			PlayerFirstJoinEvent firstJoinEvent = new PlayerFirstJoinEvent(event.getPlayer(), event.joinMessage());
			Component before = firstJoinEvent.joinMessage();

			firstJoinEvent.callEvent();

			Component after = firstJoinEvent.joinMessage();
			if (after != before) {
				event.joinMessage(after);
			}
		}

	}


	@EventHandler(priority = EventPriority.NORMAL)
	private void onJoin(@NotNull PlayerJoinEvent event){
		if (fluffy.getUserManager() == null) {
			return;
		}
		fluffy.getUserManager().load(event.getPlayer());
		CombatUser user = fluffy.getUserManager().getUser(event.getPlayer());
		CombatConfig config = fluffy.getCombatConfig();
		if (config == null) {
			return;
		}
		int rejoinTicks = config.getCombatLogRejoinTicks();
		if (user != null){
			if (user.getTaskRejoinTimer() != null){
				user.getTaskRejoinTimer().cancel();
				user.setTaskRejoinTimer(null);
			}
			user.setRejoinTimer(rejoinTicks);
			user.setTaskRejoinTimer(new BukkitRunnable() {
				@Override
				public void run() {
					int ticks = user.getRejoinTimer();
					if (ticks>=0){
						ticks--;
						user.setRejoinTimer(ticks);
					} else {
						user.setRejoinTimer(-1);
						user.setTaskRejoinTimer(null);
						cancel();
					}
				}
			}.runTaskTimerAsynchronously(fluffy, 5, 1));
		}
	}
}
