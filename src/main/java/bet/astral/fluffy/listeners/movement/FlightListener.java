package bet.astral.fluffy.listeners.movement;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.user.BlockCombatUser;
import bet.astral.fluffy.api.combat.user.CombatUser;
import bet.astral.fluffy.api.events.CombatEnterEvent;
import bet.astral.fluffy.api.events.player.PlayerCombatFullEndEvent;
import bet.astral.fluffy.configs.CombatConfig;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class FlightListener implements Listener {
	private static final int UNSET_FLIGHT_TIMER = Integer.MIN_VALUE;

	private final FluffyCombat fluffy;

	public FlightListener(FluffyCombat fluffy) {
		this.fluffy = fluffy;
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	private void onCombatEnter(CombatEnterEvent event) {
		CombatConfig config = fluffy.getCombatConfig();
		if (config == null || config.getFlightMode() == CombatConfig.FlightMode.ALLOW) {
			return;
		}

		CombatUser victim = event.getCombatTag().getVictim();
		CombatUser attacker = event.getCombatTag().getAttacker();

		handleCombatEnter(victim, config);
		if (attacker != null && (victim == null || !attacker.equals(victim))) {
			UUID victimId = victim != null ? victim.getUniqueId() : null;
			if (victimId == null || !victimId.equals(attacker.getUniqueId())) {
				handleCombatEnter(attacker, config);
			}
		}
	}

	@EventHandler
	private void onCombatEnd(PlayerCombatFullEndEvent event) {
		OfflinePlayer player = event.getPlayer();
		if (player instanceof Player oPlayer && fluffy.getUserManager() != null) {
			resetFlightState(fluffy.getUserManager().getUser(oPlayer));
		}
	}

	@EventHandler
	private void onQuit(PlayerQuitEvent event) {
		if (fluffy.getUserManager() != null) {
			resetFlightState(fluffy.getUserManager().getUser(event.getPlayer()));
		}
	}

	@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
	private void onFlightToggle(PlayerToggleFlightEvent event) {
		CombatConfig config = fluffy.getCombatConfig();
		if (config == null || config.getFlightMode() == CombatConfig.FlightMode.ALLOW) {
			return;
		}

		Player player = event.getPlayer();
		if (player.getGameMode() == GameMode.SPECTATOR) {
			return;
		}
		if (fluffy.getCombatManager() == null || !fluffy.getCombatManager().hasTags(player)) {
			return;
		}

		CombatUser user = fluffy.getUserManager() != null ? fluffy.getUserManager().getUser(player) : null;
		boolean toggleOn = event.isFlying();
		if (!toggleOn) {
			cancelFlightTask(user);
			return;
		}

		if (config.getFlightMode() == CombatConfig.FlightMode.DENY) {
			event.setCancelled(true);
			disableFlight(player);
			return;
		}

		int configuredTicks = config.getFlightTicks();
		if (configuredTicks < 0) {
			return;
		}
		if (configuredTicks == 0) {
			event.setCancelled(true);
			disableFlight(player);
			return;
		}
		if (user == null) {
			return;
		}

		if (user.getFlightTimer() == UNSET_FLIGHT_TIMER) {
			user.setFlightTimer(configuredTicks);
		}
		if (user.getFlightTimer() <= 0) {
			event.setCancelled(true);
			disableFlight(player);
			return;
		}

		startFlightTimer(player, user);
	}

	private void handleCombatEnter(@Nullable CombatUser user, CombatConfig config) {
		Player player = resolveOnlinePlayer(user);
		if (player == null || player.getGameMode() == GameMode.SPECTATOR) {
			return;
		}

		if (config.getFlightMode() == CombatConfig.FlightMode.DENY) {
			cancelFlightTask(user);
			runOnPlayerThread(player, () -> disableFlight(player));
			return;
		}

		int configuredTicks = config.getFlightTicks();
		if (configuredTicks < 0) {
			return;
		}
		if (configuredTicks == 0) {
			cancelFlightTask(user);
			runOnPlayerThread(player, () -> disableFlight(player));
			return;
		}

		if (user.getFlightTimer() == UNSET_FLIGHT_TIMER) {
			user.setFlightTimer(configuredTicks);
		}

		runOnPlayerThread(player, () -> {
			if (!player.isOnline() || player.getGameMode() == GameMode.SPECTATOR) {
				return;
			}
			if (fluffy.getCombatManager() == null || !fluffy.getCombatManager().hasTags(player)) {
				return;
			}
			if (user.getFlightTimer() <= 0) {
				disableFlight(player);
			} else if (player.isFlying()) {
				startFlightTimer(player, user);
			}
		});
	}

	private void startFlightTimer(Player player, CombatUser user) {
		cancelFlightTask(user);
		user.setTaskFlightTimer(player.getScheduler().runAtFixedRate(fluffy,
				task -> {
					if (!player.isOnline() || fluffy.getCombatManager() == null || !fluffy.getCombatManager().hasTags(player)) {
						task.cancel();
						if (user.getTaskFlightTimer() == task) {
							user.setTaskFlightTimer(null);
						}
						return;
					}
					if (!player.isFlying()) {
						task.cancel();
						if (user.getTaskFlightTimer() == task) {
							user.setTaskFlightTimer(null);
						}
						return;
					}
					int remaining = user.getFlightTimer() - 1;
					user.setFlightTimer(remaining);
					if (remaining <= 0) {
						task.cancel();
						if (user.getTaskFlightTimer() == task) {
							user.setTaskFlightTimer(null);
						}
						disableFlight(player);
					}
				}, () -> resetFlightState(user), 1L, 1L));
	}

	private void disableFlight(Player player) {
		if (!player.isOnline() || player.getGameMode() == GameMode.SPECTATOR) {
			return;
		}
		if (player.isFlying()) {
			player.setFlying(false);
		}
		if (player.getAllowFlight()) {
			player.setAllowFlight(false);
		}
	}

	private void runOnPlayerThread(Player player, Runnable action) {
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
		return Bukkit.getPlayer(user.getUniqueId());
	}

	private void cancelFlightTask(@Nullable CombatUser user) {
		if (user == null) {
			return;
		}
		ScheduledTask task = user.getTaskFlightTimer();
		if (task != null && !task.isCancelled()) {
			task.cancel();
		}
		user.setTaskFlightTimer(null);
	}

	private void resetFlightState(@Nullable CombatUser user) {
		if (user == null) {
			return;
		}
		cancelFlightTask(user);
		user.setFlightTimer(UNSET_FLIGHT_TIMER);
	}
}