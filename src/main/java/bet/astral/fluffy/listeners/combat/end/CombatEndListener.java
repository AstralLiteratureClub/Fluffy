package bet.astral.fluffy.listeners.combat.end;

import bet.astral.aura.api.Aura;
import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.BlockCombatUser;
import bet.astral.fluffy.api.CombatTag;
import bet.astral.fluffy.api.CombatUser;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.events.CombatTagEndEvent;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class CombatEndListener implements Listener {
	private final FluffyCombat fluffy;
	public CombatEndListener(FluffyCombat fluffy){
		this.fluffy = fluffy;
	}

	public FluffyCombat fluffy() {
		return fluffy;
	}
	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	private void onCombatEnd(CombatTagEndEvent event){
		CombatTag tag = event.getCombatTag();
		if (tag == null) {
			return;
		}
		CombatUser victim = tag.getVictim();
		CombatUser attacker = tag.getAttacker();
		if (victim == null || attacker == null) {
			return;
		}
		if (attacker instanceof BlockCombatUser){
			return;
		}
		CombatConfig config = fluffy.getCombatConfig();
		if (config != null && config.isCombatGlow()) {
			OfflinePlayer attackerOP = attacker.getPlayer();
			OfflinePlayer victimOP = victim.getPlayer();
			if (victimOP instanceof Player victimP && attackerOP instanceof Player attackerP) {
				Aura.get().unsetGlowing(attackerP, victimP);
				Aura.get().unsetGlowing(victimP, attackerP);
			}
		}
	}
}