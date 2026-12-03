package bet.astral.fluffy.listeners.damage.detection;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import bet.astral.fluffy.manager.CombatManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class VoidDetection implements Listener {
	private final FluffyCombat fluffy;

	public VoidDetection(@NotNull FluffyCombat fluffy) {
		this.fluffy = fluffy;
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	private void onVoidDamage(@NotNull EntityDamageEvent event) {
		if (event.getCause() != EntityDamageEvent.DamageCause.VOID) {
			return;
		}
		if (!(event.getEntity() instanceof Player victim)) {
			return;
		}
		CombatManager combatManager = fluffy.getCombatManager();
		if (combatManager == null || !combatManager.hasTags(victim)) {
			return;
		}

		CombatTag latest = combatManager.getLatest(victim);
		if (latest != null && latest.isActive(victim)) {
			latest.resetTicks();
		}

		List<CombatTag> tags = combatManager.getTags(victim);
		for (CombatTag tag : tags) {
			if (tag != null && tag.isActive(victim)) {
				tag.resetTicks();
			}
		}
	}
}

