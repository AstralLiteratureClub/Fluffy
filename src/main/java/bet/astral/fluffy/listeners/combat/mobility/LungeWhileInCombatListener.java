package bet.astral.fluffy.listeners.combat.mobility;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.manager.CombatManager;
import bet.astral.fluffy.messenger.Translations;
import io.papermc.paper.event.entity.EntityLungeEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class LungeWhileInCombatListener implements Listener {
    private final FluffyCombat fluffy;
    public LungeWhileInCombatListener(FluffyCombat fluffy){
        this.fluffy = fluffy;
    }

    @EventHandler
    private void onPlayerLunge(EntityLungeEvent e) {
        if (fluffy.getCombatConfig() == null || fluffy.getCombatConfig().isLungeBoostAllowed()){
            return;
        }
        if (e.getEntity() instanceof Player) {
            return;
        }

        CombatManager combatManager = fluffy.getCombatManager();
        Player player = (Player) e.getEntity();
        if (combatManager != null && combatManager.hasTags(player)) {
            e.setCancelled(true);
            fluffy.getMessenger().message(player, Translations.COMBAT_CANNOT_USE_LUNGE);
        }
    }
}