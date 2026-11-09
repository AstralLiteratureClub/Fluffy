package bet.astral.fluffy.listeners;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.*;
import bet.astral.fluffy.database.ICombatLogDatabase;
import bet.astral.fluffy.events.damage.death.CombatDeathEvent;
import bet.astral.fluffy.manager.CombatManager;
import bet.astral.fluffy.statistic.*;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderMap;
import bet.astral.messenger.v2.translation.TranslationKey;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static bet.astral.fluffy.statistic.Statistic.incrementStreak;

public class DeathListener implements Listener {
    private final FluffyCombat fluffy;

    public DeathListener(@NotNull FluffyCombat fluffy) {
        this.fluffy = fluffy;
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityResurrect(@NotNull EntityResurrectEvent event) {
        if (event.getEntity() instanceof Player player) {
            Account account = fluffy.getStatisticManager().get(player);
            if (account == null) {
                account = new PlaceholderAccount(fluffy, player.getUniqueId());
                fluffy.getStatisticManager().load(player);
            }

            account.increment(Statistics.DEATHS_TOTEM);
            account.reset(Statistics.STREAK_KILLS_TOTEM);
            Statistic.incrementStreak(player, account, Statistics.STREAK_DEATHS_TOTEM, Statistics.STREAK_DEATHS_TOTEM_HIGHEST);
            if (!fluffy.getCombatManager().hasTags(player.getUniqueId())) {
                return;
            }
            CombatTag tag = fluffy.getCombatManager().getLatest(player);
            if (tag == null || tag instanceof BlockCombatTag) {
                return;
            }
            CombatUser opposite = tag.getOpposite(player);
            if (opposite == null) {
                return;
            }
            Account attackerAccount = opposite.getStatisticsAccount();
            if (attackerAccount == null || player.getUniqueId().equals(attackerAccount.getId())) {
                return;
            }
            if (opposite.getPlayer() != null) {
                Statistic.incrementStreak(opposite.getPlayer(), attackerAccount, Statistics.STREAK_KILLS_TOTEM, Statistics.STREAK_KILLS_TOTEM_HIGHEST);
            }
            attackerAccount.increment(Statistics.KILLS_TOTEM);
            attackerAccount.reset(Statistics.STREAK_DEATHS);
            attackerAccount.reset(Statistics.STREAK_DEATHS_TOTEM);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    private void onDeath(@NotNull PlayerDeathEvent event) {
        EntityDamageEvent entityDamageEvent = event.getEntity().getLastDamageCause();
        if (entityDamageEvent == null) {
            return;
        }
        fluffy.printDebug("Damage Event: " + entityDamageEvent.getEventName());
        if (fluffy.getNpcManager() != null && fluffy.getNpcManager().isNPC(event.getPlayer())) {
            fluffy.printDebug("Ignoring combat death as victim is an npc...");
            return;
        }

        final Player player = event.getPlayer();
        final CombatManager combatManager = fluffy.getCombatManager();
        if (combatManager == null) {
            return;
        }
        final CombatTag tag = combatManager.getLatest(player);

        final ItemStack weapon;
        boolean isVictim = false;
        boolean isBlock = false;
        Block lastBlockDamage = null;

        fluffy.printDebug("Done setting default variables.");
        if (tag != null) {
            fluffy.printDebug("Combat tag is not null");
            isVictim = tag.getVictim() != null && player.getUniqueId().equals(tag.getVictim().getUniqueId());
            weapon = isVictim ? tag.getAttackerWeapon() : tag.getVictimWeapon();
            isBlock = isVictim ? tag.getAttacker() instanceof BlockCombatUser : tag.getVictim() instanceof BlockCombatUser;
            lastBlockDamage = isVictim ? tag.getLastVictimBlockDamage() : tag.getLastAttackerBlockDamage();

            // Call death event
            Entity damager = event.getDamageSource().getCausingEntity();
            CombatDeathEvent combatDeathEvent = new CombatDeathEvent(
                    fluffy,
                    tag,
                    event.getEntity(),
                    isVictim ? (tag.getAttacker() != null ? tag.getAttacker().getPlayer() : null) : (tag.getVictim() != null ? tag.getVictim().getPlayer() : null),
                    isVictim ? tag.getVictimCombatCause() : tag.getAttackerCombatCause(),
                    damager,
                    lastBlockDamage,
                    lastBlockDamage != null ? lastBlockDamage.getState() : null,
                    weapon
            );
            fluffy.printDebug("Calling combat death event");
            fluffy.getServer().getPluginManager().callEvent(combatDeathEvent);
        } else {
            weapon = null;
        }
        fluffy.printDebug("Updating victim account");
        Account victimAcc = fluffy.getStatisticManager().get(player);
        if (fluffy.getNpcManager() != null && fluffy.getNpcManager().isNPC(player)) {
            fluffy.printDebug("Victim is an NPC");
            OfflinePlayer owner = fluffy.getNpcManager().getOwnerFromNPC(player);
            if (owner != null) {
                victimAcc = fluffy.getStatisticManager().get(owner.getUniqueId());
                if (victimAcc == null) {
                    victimAcc = new PlaceholderAccount(fluffy, owner.getUniqueId());
                    fluffy.getStatisticManager().load(owner);
                }
            }
        }
        if (victimAcc == null) {
            victimAcc = new PlaceholderAccount(fluffy, player.getUniqueId());
            fluffy.getStatisticManager().load(player);
        }
        fluffy.printDebug("Starting to update victim account");
        incrementStreak(player, victimAcc, Statistics.STREAK_DEATHS, Statistics.STREAK_DEATHS_HIGHEST);
        victimAcc.increment(Statistics.DEATHS_GLOBAL);
        victimAcc.reset(StatisticType.KILL_STREAKS);
        victimAcc.save();

        PlaceholderMap placeholders = new PlaceholderMap();
        TranslationKey deathMessage = null;

        if (tag != null) {
            fluffy.printDebug("Starting attacker account incrementation");
            Account attackerAcc = !isBlock ? (isVictim ? tag.getAttacker().getStatisticsAccount() : tag.getVictim().getStatisticsAccount()) : null;
            fluffy.printDebug("Attack account: " + (attackerAcc != null ? attackerAcc.getId() : "NULL"));
            if (attackerAcc != null) {
                if (!FluffyCombat.debug && attackerAcc.getId().equals(player.getUniqueId())) {
                } else {
                    fluffy.printDebug("Trying to manage stats of the attacker!");
                    debugPrintStats(attackerAcc, Statistics.KILLS_GLOBAL, Statistics.STREAK_KILLS, Statistics.STREAK_KILLS_HIGHEST);

                    fluffy.printDebug("Incrementing kills");
                    attackerAcc.increment(Statistics.KILLS_GLOBAL);
                    fluffy.printDebug("Getting offline player");
                    UUID attackerUUID = isVictim ? (tag.getAttacker() != null ? tag.getAttacker().getUniqueId() : null) : (tag.getVictim() != null ? tag.getVictim().getUniqueId() : null);
                    if (attackerUUID != null) {
                        OfflinePlayer attackerPlayer = Bukkit.getOfflinePlayer(attackerUUID);
                        fluffy.printDebug("Incrementing kill streaks");
                        incrementStreak(attackerPlayer, attackerAcc, Statistics.STREAK_KILLS, Statistics.STREAK_KILLS_HIGHEST);
                    }
                    fluffy.printDebug("Resetting stats");
                    attackerAcc.reset(StatisticType.DEATH_STREAKS);
                    attackerAcc.reset(Statistics.STREAK_DEATHS_TOTEM);
                    attackerAcc.reset(Statistics.STREAK_COMBAT_LOGS);
                    fluffy.printDebug("Trying to save attacker...!");
                    attackerAcc.save();

                    fluffy.printDebug("Re-Checking stats!");
                    debugPrintStats(attackerAcc, Statistics.KILLS_GLOBAL, Statistics.STREAK_KILLS, Statistics.STREAK_KILLS_HIGHEST);
                }
            }

            final CombatUser victimUser = isVictim ? tag.getVictim() : tag.getAttacker();
            final CombatUser attackerUser = !isVictim ? tag.getAttacker() : tag.getVictim();
            final CombatCause lastCombatCause = isVictim ? tag.getVictimCombatCause() : tag.getAttackerCombatCause();

            fluffy.printDebug("Starting NPC management");
            if (fluffy.getNpcManager() != null && fluffy.getNpcManager().isFluffyNPC(player)) {
                UUID owner = fluffy.getNpcManager().getUniqueId(player);
                if (owner != null) {
                    fluffy.printDebug("NPC found to have an owner");
                    ICombatLogDatabase combatLogDB = fluffy.getCombatLogDatabase();
                    if (combatLogDB != null && combatLogDB.getLog(player.getUniqueId()) != null) {
                        combatLogDB.getLog(player.getUniqueId()).thenAccept((log) -> {
                            if (log != null) {
                                combatLogDB.save(owner);
                                if (attackerAcc != null) {
                                    fluffy.printDebug("Updated combat logs");
                                    combatLogDB.update(owner, attackerAcc.getId());
                                }
                            }
                        });
                    }
                }
            }
        }

        if (victimAcc instanceof PlaceholderAccount placeholderAccount) {
            Account realAccount = fluffy.getStatisticManager().get(placeholderAccount.getId());
            if (realAccount != null) {
                placeholderAccount.apply(realAccount);
                realAccount.save();
            }
        }

        // Cancel all combat tags of victim
        fluffy.printDebug("Start deletion of the combat tag!");
        if (combatManager.hasTags(player)) {
            fluffy.printDebug("Found combat tags");
            List<CombatTag> tags = combatManager.getTags(player);
            tags.forEach(cyclingTag -> {
                fluffy.printDebug("Deleting combat tag");
                cyclingTag.setAttackerTicksLeft(-1);
                cyclingTag.setVictimTicksLeft(-1);
                if (cyclingTag.getAttacker() != null && player.getUniqueId().equals(cyclingTag.getAttacker().getUniqueId())) {
                    cyclingTag.setDeadAttacker(true);
                } else {
                    cyclingTag.setDeadVictim(true);
                }
            });
        }
    }

    private void debugPrintStats(Account account, Statistic... stats) {
        if (account == null) return;
        for (Statistic statistic : stats) {
            fluffy.printDebug(statistic.getName() + " - " + account.getStatistic(statistic));
        }
    }
}