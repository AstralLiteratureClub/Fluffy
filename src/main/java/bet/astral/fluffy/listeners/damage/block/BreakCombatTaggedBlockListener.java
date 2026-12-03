package bet.astral.fluffy.listeners.damage.block;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.user.BlockCombatUser;
import bet.astral.fluffy.manager.BlockUserManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

public class BreakCombatTaggedBlockListener implements Listener {
	private final FluffyCombat fluffy;

	public BreakCombatTaggedBlockListener(FluffyCombat fluffyCombat) {
		this.fluffy = fluffyCombat;
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	private void onBlockBreak(BlockBreakEvent event){
		BlockUserManager blockUserManager = fluffy.getBlockUserManager();
		BlockCombatUser blockCombatUser = blockUserManager.getUser(event.getBlock().getLocation());
		if (blockCombatUser == null){
			return;
		}
		blockCombatUser.setAlive(false);
		if (fluffy.getCombatConfig().isCombatGlow()) {
            // TODO update aura to allow glowing blocks
//				fluffy.getShine().removeGlowing(ShineReceiver.of(event.getBlock()), event.getPlayer());
        }
	}
}
