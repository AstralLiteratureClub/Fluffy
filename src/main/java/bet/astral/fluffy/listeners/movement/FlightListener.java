package bet.astral.fluffy.listeners.movement;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.user.BlockCombatUser;
import bet.astral.fluffy.api.combat.user.CombatUser;
import bet.astral.fluffy.api.events.CombatEnterEvent;
import bet.astral.fluffy.api.events.player.PlayerCombatFullEndEvent;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.manager.CombatManager;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class FlightListener implements Listener {
	private static final int UNSET_FLIGHT_TIMER = Integer.MIN_VALUE;

	private final FluffyCombat fluffy;

	public FlightListener(FluffyCombat fluffy) {
		this.fluffy = fluffy;
		CombatConfig config = fluffy.getCombatConfig();
		fluffy.printDebug("FlightListener initialized (mode="
				+ (config != null ? config.getFlightMode() : "null")
				+ ", ticks=" + (config != null ? config.getFlightTicks() : "null") + ")");

		Bukkit.getGlobalRegionScheduler().runAtFixedRate(fluffy, task -> {
			if (FluffyCombat.emergencyStop || !fluffy.isEnabled()) {
				task.cancel();
				return;
			}
			CombatConfig currentConfig = fluffy.getCombatConfig();
			if (currentConfig == null || currentConfig.getFlightMode() == CombatConfig.FlightMode.ALLOW) {
				return;
			}
			CombatManager combatManager = fluffy.getCombatManager();
			if (combatManager == null) {
				return;
			}
			for (Player player : Bukkit.getOnlinePlayers()) {
				if (!combatManager.hasTags(player)) {
					continue;
				}
				runOnPlayerThread(player, () -> enforceFlight(player, currentConfig, "periodic-check"));
			}
		}, 5L, 5L);
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onCombatEnter(CombatEnterEvent event) {
		CombatConfig config = fluffy.getCombatConfig();
		if (config == null || config.getFlightMode() == CombatConfig.FlightMode.ALLOW) {
			fluffy.printDebug("FlightListener.onCombatEnter skipped (mode="
					+ (config != null ? config.getFlightMode() : "null") + ")");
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
	public void onCombatEnd(PlayerCombatFullEndEvent event) {
		OfflinePlayer player = event.getPlayer();
		if (player instanceof Player oPlayer && fluffy.getUserManager() != null) {
			resetFlightState(fluffy.getUserManager().getUser(oPlayer));
		}
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		if (fluffy.getUserManager() != null) {
			resetFlightState(fluffy.getUserManager().getUser(event.getPlayer()));
		}
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
	public void onFlightToggle(PlayerToggleFlightEvent event) {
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
		fluffy.printDebug("FlightListener.onFlightToggle for " + player.getName()
				+ " (toggleOn=" + toggleOn + ", mode=" + config.getFlightMode()
				+ ", ticks=" + config.getFlightTicks()
				+ ", timer=" + (user != null ? user.getFlightTimer() : "null") + ")");

		if (!toggleOn) {
			cancelFlightTask(user);
			if (isStrictDeny(config)) {
				disableFlight(player, "toggle-off-deny");
			}
			return;
		}

		if (isStrictDeny(config)) {
			event.setCancelled(true);
			disableFlight(player, "toggle-deny");
			scheduleDelayedDisable(player, "toggle-deny-delayed");
			return;
		}

		int configuredTicks = config.getFlightTicks();
		if (configuredTicks < 0) {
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
			disableFlight(player, "toggle-ticks-expired");
			scheduleDelayedDisable(player, "toggle-ticks-expired-delayed");
			return;
		}

		startFlightTimer(player, user);
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onPlayerMove(PlayerMoveEvent event) {
		Player player = event.getPlayer();
		if (!player.isFlying() && !player.getAllowFlight()) {
			return;
		}
		if (player.getGameMode() == GameMode.SPECTATOR) {
			return;
		}
		CombatConfig config = fluffy.getCombatConfig();
		if (config == null || config.getFlightMode() == CombatConfig.FlightMode.ALLOW) {
			return;
		}
		if (fluffy.getCombatManager() == null || !fluffy.getCombatManager().hasTags(player)) {
			return;
		}
		enforceFlight(player, config, "move");
	}

	private void handleCombatEnter(@Nullable CombatUser user, CombatConfig config) {
		Player player = resolveOnlinePlayer(user);
		if (player == null || player.getGameMode() == GameMode.SPECTATOR) {
			return;
		}

		fluffy.printDebug("FlightListener.handleCombatEnter for " + player.getName()
				+ " (mode=" + config.getFlightMode()
				+ ", ticks=" + config.getFlightTicks()
				+ ", isFlying=" + player.isFlying()
				+ ", allowFlight=" + player.getAllowFlight() + ")");

		runOnPlayerThread(player, () -> {
			enforceFlight(player, config, "combat-enter");
			if (isStrictDeny(config)) {
				scheduleDelayedDisable(player, "combat-enter-delayed");
			}
		});
	}

	private void enforceFlight(Player player, CombatConfig config, String reason) {
		if (!player.isOnline() || player.getGameMode() == GameMode.SPECTATOR) {
			return;
		}
		if (fluffy.getCombatManager() == null || !fluffy.getCombatManager().hasTags(player)) {
			return;
		}

		CombatUser user = fluffy.getUserManager() != null ? fluffy.getUserManager().getUser(player) : null;
		if (isStrictDeny(config)) {
			cancelFlightTask(user);
			disableFlight(player, reason);
			return;
		}

		int configuredTicks = config.getFlightTicks();
		if (configuredTicks < 0 || user == null) {
			return;
		}

		if (user.getFlightTimer() == UNSET_FLIGHT_TIMER) {
			user.setFlightTimer(configuredTicks);
		}
		if (user.getFlightTimer() <= 0) {
			cancelFlightTask(user);
			disableFlight(player, reason + "-ticks-expired");
		} else if (player.isFlying()) {
			ScheduledTask currentTask = user.getTaskFlightTimer();
			if (currentTask == null || currentTask.isCancelled()) {
				startFlightTimer(player, user);
			}
		}
	}

	private void startFlightTimer(Player player, CombatUser user) {
		cancelFlightTask(user);
		fluffy.printDebug("FlightListener.startFlightTimer for " + player.getName() + " (remaining=" + user.getFlightTimer() + ")");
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
						disableFlight(player, "timer-expired");
					}
				}, () -> resetFlightState(user), 1L, 1L));
	}

	private void scheduleDelayedDisable(Player player, String reason) {
		player.getScheduler().runDelayed(fluffy, task -> {
			CombatConfig currentConfig = fluffy.getCombatConfig();
			if (currentConfig == null || currentConfig.getFlightMode() == CombatConfig.FlightMode.ALLOW) {
				return;
			}
			if (!player.isOnline() || player.getGameMode() == GameMode.SPECTATOR) {
				return;
			}
			if (fluffy.getCombatManager() == null || !fluffy.getCombatManager().hasTags(player)) {
				return;
			}
			if (isStrictDeny(currentConfig)) {
				disableFlight(player, reason);
			} else if (fluffy.getUserManager() != null) {
				CombatUser user = fluffy.getUserManager().getUser(player);
				if (user != null && user.getFlightTimer() != UNSET_FLIGHT_TIMER && user.getFlightTimer() <= 0) {
					disableFlight(player, reason);
				}
			}
		}, null, 1L);
	}

	private boolean isStrictDeny(CombatConfig config) {
		return config.getFlightMode() == CombatConfig.FlightMode.DENY
				|| (config.getFlightMode() == CombatConfig.FlightMode.ALLOW_TICKS && config.getFlightTicks() == 0);
	}

	private void disableFlight(Player player, String reason) {
		if (!player.isOnline() || player.getGameMode() == GameMode.SPECTATOR) {
			return;
		}
		boolean wasFlying = player.isFlying();
		boolean wasAllowed = player.getAllowFlight();
		if (!wasFlying && !wasAllowed) {
			return;
		}
		if (wasFlying) {
			player.setFlying(false);
		}
		if (wasAllowed) {
			player.setAllowFlight(false);
		}
		fluffy.printDebug("FlightListener.disableFlight for " + player.getName()
				+ " (" + reason + "): wasFlying=" + wasFlying + ", wasAllowed=" + wasAllowed
				+ ", nowFlying=" + player.isFlying() + ", nowAllowed=" + player.getAllowFlight());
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

		OfflinePlayer player = user.getPlayer();
		if (player instanceof Player oPlayer) {
			if (oPlayer.getGameMode() == GameMode.CREATIVE) {
				oPlayer.setAllowFlight(true);
			}
		}
	}
}