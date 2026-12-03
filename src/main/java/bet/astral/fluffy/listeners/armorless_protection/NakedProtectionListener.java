package bet.astral.fluffy.listeners.armorless_protection;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.user.CombatUser;
import bet.astral.fluffy.api.events.CombatEnterEvent;
import bet.astral.fluffy.api.events.death.CombatDeathEvent;
import bet.astral.fluffy.api.events.player.PlayerCombatFullEndEvent;
import bet.astral.fluffy.api.statistic.StatisticAccount;
import bet.astral.fluffy.api.statistic.Statistics;
import bet.astral.fluffy.listeners.new_player.NewPlayerHelper;
import com.jeff_media.armorequipevent.ArmorEquipEvent;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

public class NakedProtectionListener implements Listener {
    private final FluffyCombat fluffyCombat;

    public NakedProtectionListener(FluffyCombat fluffyCombat) {
        this.fluffyCombat = fluffyCombat;
    }

    @EventHandler(ignoreCancelled = true)
    public void onCombatEnter(CombatEnterEvent event) {
        CombatUser victim = event.getCombatTag().getVictim();
        Player victimPlayer = victim.getPlayer().getPlayer();

        if (fluffyCombat.getCombatManager().getTags(victimPlayer).size() > 1) {
            return;
        }

        boolean naked = NewPlayerHelper.isNaked(victimPlayer);

        victim.setWasNakedAtFightStart(naked);
    }

    @EventHandler
    public void onArmorEquip(ArmorEquipEvent event) {
        Player player = event.getPlayer();
        if (fluffyCombat.getCombatManager().hasTags(player)) {
            ItemStack itemStack = event.getNewArmorPiece();

            if (NewPlayerHelper.hasArmorProtection(itemStack)) {
                CombatUser user = fluffyCombat.getUserManager().getUser(player);
                user.setEquippedArmorInFight(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerCombatFullEnd(PlayerCombatFullEndEvent event) {
        OfflinePlayer offlinePlayer = event.getPlayer();
        if (offlinePlayer instanceof Player player) {
            CombatUser user = fluffyCombat.getUserManager().getUser(player);

            user.setEquippedArmorInFight(false);
            user.setWasNakedAtFightStart(false);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCombatDeath(CombatDeathEvent event) {
        Player victim = event.getVictim();
        CombatUser victimUser = fluffyCombat.getUserManager().getUser(victim);

        if (victimUser != null && event.getDamager() != null && victimUser.isWasNakedAtFightStart() && !victimUser.isEquippedArmorInFight()) {
            fluffyCombat.getStatisticManager().load(event.getDamager())
                    .thenRunAsync(()->{
                        StatisticAccount statisticAccount = fluffyCombat.getStatisticManager().get(event.getDamager().getUniqueId());
                        if (statisticAccount == null) {
                            return;
                        }
                        statisticAccount.increment(Statistics.KILLS_NAKED_PLAYER);
                        statisticAccount.increment(Statistics.KILLS_NAKED_PLAYER_SINCE_DEATH);

                         // TODO Add warning or something
                    })
            ;
        }
    }

}
