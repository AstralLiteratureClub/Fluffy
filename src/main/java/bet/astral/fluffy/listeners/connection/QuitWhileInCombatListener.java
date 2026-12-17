package bet.astral.fluffy.listeners.connection;

import bet.astral.aura.api.Aura;
import bet.astral.aura.api.color.VanillaGlowColor;
import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.user.BlockCombatUser;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import bet.astral.fluffy.api.combat.user.CombatUser;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.database.ICombatLogDatabase;
import bet.astral.fluffy.api.events.CombatLogEvent;
import bet.astral.fluffy.manager.CombatManager;
import bet.astral.fluffy.manager.NPCManager;
import bet.astral.fluffy.manager.UserManager;
import bet.astral.fluffy.messenger.Placeholders;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.fluffy.api.statistic.StatisticAccount;
import bet.astral.fluffy.api.statistic.PlaceholderAccount;
import bet.astral.fluffy.api.statistic.Statistics;
import bet.astral.messenger.v2.Messenger;
import bet.astral.messenger.v2.delay.Delay;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderList;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderMap;
import bet.astral.messenger.v2.translation.TranslationKey;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class QuitWhileInCombatListener implements Listener {
	private final FluffyCombat fluffy;

	public QuitWhileInCombatListener(FluffyCombat fluffy) {
		this.fluffy = fluffy;
	}

	@EventHandler
	private void onJoin(PlayerJoinEvent event) {
		Player player = event.getPlayer();
		fluffy.getCombatLogManager().hasCombatLogged(player);
		ICombatLogDatabase combatLogDB = fluffy.getCombatLogDatabase();
		if (combatLogDB == null) {
			return;
		}
		var logFuture = combatLogDB.getLog(player.getUniqueId());
		if (logFuture == null) {
			return;
		}
		logFuture.thenAccept(log -> {
			if (log != null) {
				player.getScheduler().run(fluffy, task -> {
					Messenger messenger = fluffy.getMessenger();
					TranslationKey playerMessage = Translations.COMBAT_REJOINED_PLAYER;
					TranslationKey broadCastMessage = Translations.COMBAT_REJOINED_BROADCAST;

					PlaceholderMap placeholders = new PlaceholderMap();
					placeholders.addAll(Placeholders.playerPlaceholders("player", player));

					NPCManager npcManager = fluffy.getNpcManager();
					if (log.isKilled()) {
						playerMessage = Translations.COMBAT_REJOINED_PLAYER_KILLED;
						UUID killer = log.getKilledBy();
						if (killer != null) {
							OfflinePlayer killerOP = Bukkit.getOfflinePlayer(killer);
							if (killerOP.getName() != null) {
								placeholders.add("killer", killerOP.getName());
							}
						}

						if (fluffy.getCombatConfig().getCombatLogAction() == CombatConfig.CombatLogAction.SPAWN_NPC) {
							player.getInventory().clear();
							player.setHealth(0);
						}
					} else {
						Object npc = fluffy.getNpcManager().getCombatLogNPC(player.getUniqueId());
						if (npc != null) {
							playerMessage = Translations.COMBAT_REJOINED_PLAYER_NPC_ALIVE;

							Location location = npcManager.getLocation(npc);
							if (location == null) {
								return;
							}

							player.teleportAsync(location);
							npcManager.clearNPC(npc);
						}
					}

					if (fluffy.getCombatConfig().isCombatGlow()
							&& fluffy.getCombatConfig().isCombatGlowCombatLogRejoin()
							&& Aura.get() != null) {
						VanillaGlowColor defaultRejoin = fluffy.getCombatConfig().getCombatGlowTagRejoin();
						for (Player p : Bukkit.getOnlinePlayers()) {
							if (p.equals(player) && !FluffyCombat.debug) {
								continue;
							}
							CombatUser u = fluffy.getUserManager().getUser(p);
							if (u != null && u.isShowGlowingTagReLogged()) {
								VanillaGlowColor color = u.getRejoinedGlowColor().orElse(defaultRejoin != null ? defaultRejoin : VanillaGlowColor.BLUE);
								Aura.get().setGlowing(p, player, color);
							}
						}
					}

					messenger.broadcast(broadCastMessage, placeholders);
					messenger.message(player, Delay.ofTicks(10), playerMessage, placeholders);
				}, null);
			}
		});
	}

	@EventHandler(priority = EventPriority.LOWEST)
	private void onQuit(@NotNull PlayerQuitEvent event) {
		if (FluffyCombat.isStopping) {
			return;
		}
		Player player = event.getPlayer();
		CombatManager cM = fluffy.getCombatManager();
		UserManager uM = fluffy.getUserManager();
		if (cM.hasTags(player)) {
			if (!fluffy.getCombatConfig().isCombatLogQuitEnabled()) {
				return;
			}
			if (player.hasPermission("fluffy.bypass.combat-log")) {
				return;
			}
			Messenger messenger = fluffy.getMessenger();
			CombatUser user = uM.getUser(event.getPlayer());
			if (user == null) {
				user = uM.createAndLoadASync(player);
			}
			CombatLogEvent logEvent = new CombatLogEvent(fluffy, player, cM.getTags(player));
			if (logEvent.isCancelled()) {
				return;
			}
			PlaceholderList placeholders = new PlaceholderList(Placeholders.playerPlaceholders("player", player));

			messenger.broadcast(Translations.COMBAT_LOGGED_BROADCAST, placeholders);

			ICombatLogDatabase combatLogDB = fluffy.getCombatLogDatabase();
			if (combatLogDB != null) {
				combatLogDB.save(player.getUniqueId());
			}

			if (fluffy.getCombatConfig().getCombatLogAction() == CombatConfig.CombatLogAction.NOTHING) {
				return;
			} else if (fluffy.getCombatConfig().getCombatLogAction() == CombatConfig.CombatLogAction.SPAWN_NPC) {
				NPCManager npcManager = fluffy.getNpcManager();
				npcManager.spawnNPC(player.getLocation(), player);
				return;
			} else if (fluffy.getCombatConfig().getCombatLogAction() == CombatConfig.CombatLogAction.KILL) {
				boolean destroyed = false;
				if (user != null) {
					user.setting("logged", true);
				}
				while (true) {
					if (destroyed) {
						CombatTag latest = fluffy.getCombatManager().getLatest(player);
						CombatUser opposite = latest != null ? latest.getOpposite(player) : null;

						Player killer = null;
						if (opposite != null && !(opposite instanceof BlockCombatUser) && !opposite.getUniqueId().equals(player.getUniqueId())) {
							killer = Bukkit.getPlayer(opposite.getUniqueId());
						}
						player.setKiller(killer);
						player.setHealth(0);

						fluffy.getCombatManager().getTags(player)
								.forEach(tag -> {
									tag.setVictimTicksLeft(-1);
									tag.setAttackerTicksLeft(-1);
									if (tag.getVictim().getUniqueId().equals(player.getUniqueId())) {
										tag.setDeadVictim(true);
									} else {
										tag.setDeadAttacker(true);
									}
								});
						break;
					}
					if (player.getInventory().getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING) {
						EntityResurrectEvent entityResurrectEvent = new EntityResurrectEvent(player, EquipmentSlot.HAND);
						if (!entityResurrectEvent.callEvent()) {
							break;
						}
						player.getInventory().setItemInMainHand(null);
						continue;
					} else if (player.getInventory().getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING) {
						EntityResurrectEvent entityResurrectEvent = new EntityResurrectEvent(player, EquipmentSlot.OFF_HAND);
						if (!entityResurrectEvent.callEvent()) {
							break;
						}
						player.getInventory().setItemInOffHand(null);
						Location location = event.getPlayer().getEyeLocation();
						World world = location.getWorld();
						world.spawnParticle(Particle.TOTEM_OF_UNDYING, location, 1);
						world.playSound(location, Sound.ITEM_TOTEM_USE, 1, 1);
						continue;
					}
					destroyed = true;
				}
			}
		}
	}

	@SuppressWarnings("removal")
	@EventHandler(priority = EventPriority.LOWEST)
	private void onDeath(PlayerDeathEvent event) {
		if (FluffyCombat.isStopping) {
			return;
		}

		Player player = event.getEntity();
		if (fluffy.getNpcManager().isNPC(player)) {
			return;
		}

		if (!fluffy.getCombatConfig().isCombatLogQuitEnabled()) {
			return;
		}

		if (fluffy.getCombatConfig().getCombatLogAction() != CombatConfig.CombatLogAction.KILL) {
			return;
		}
		UserManager uM = fluffy.getUserManager();
		CombatUser user = uM.getUser(player);
		if (user == null) {
			return;
		}
		Object property = user.get("logged");
		if (property != null) {
			if (property instanceof Boolean && (boolean) property) {
				user.setting("logged", null);
				World world = player.getWorld();
				CombatConfig config = fluffy.getCombatConfig();
				boolean keepInventory = config.getIsCombatLogKillKeepItem().toBooleanOrElseGet(() -> world.getGameRuleValue(GameRule.KEEP_INVENTORY));
				boolean keepExp = config.getIsCombatLogKillKeepExp().toBooleanOrElseGet(() -> world.getGameRuleValue(GameRule.KEEP_INVENTORY));

				event.setKeepLevel(keepExp);
				event.setKeepInventory(keepInventory);
				if (keepInventory) {
					event.getDrops().clear();
				}

				StatisticAccount statisticAccount = fluffy.getStatisticManager().get(player.getUniqueId());
				PlaceholderAccount placeholderAccount = null;
				java.util.concurrent.CompletableFuture<StatisticAccount> loadFuture = null;
				if (statisticAccount == null) {
					placeholderAccount = new PlaceholderAccount(fluffy, player.getUniqueId());
					statisticAccount = placeholderAccount;
					loadFuture = fluffy.getStatisticManager().load(player.getUniqueId());
				}
				statisticAccount.increment(Statistics.STREAK_COMBAT_LOGS);
				statisticAccount.increment(Statistics.COMBAT_LOGS);
				statisticAccount.reset(Statistics.STREAK_KILLS);
				statisticAccount.reset(Statistics.STREAK_KILLS_TOTEM);
				if (placeholderAccount != null && loadFuture != null) {
					final PlaceholderAccount finalPlaceholder = placeholderAccount;
					loadFuture.thenAccept(finalPlaceholder::apply);
				} else {
					statisticAccount.save();
				}

				if (fluffy.getCombatLogDatabase() != null) {
					fluffy.getCombatLogDatabase().update(event.getPlayer().getUniqueId(), null);
				}
			}
		}
	}
}
