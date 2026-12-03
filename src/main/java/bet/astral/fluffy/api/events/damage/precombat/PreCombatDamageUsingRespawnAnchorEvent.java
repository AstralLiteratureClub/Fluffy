package bet.astral.fluffy.api.events.damage.precombat;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class PreCombatDamageUsingRespawnAnchorEvent extends AbstractPreBlockCombatDamageEvent implements Cancellable {
	private static final HandlerList HANDLER_LIST = new HandlerList();
	private boolean cancel;

	public PreCombatDamageUsingRespawnAnchorEvent(FluffyCombat fluffyCombat, Player entity, Player damager, BlockState blockState, Block block, ItemStack itemStack) {
		super(fluffyCombat, entity, damager, CombatCause.RESPAWN_ANCHOR, blockState, block, itemStack);
	}

	public PreCombatDamageUsingRespawnAnchorEvent(boolean isAsync, FluffyCombat fluffyCombat, Player entity, Player damager, BlockState blockState, Block block, ItemStack itemStack) {
		super(isAsync, fluffyCombat, entity, damager, CombatCause.RESPAWN_ANCHOR, blockState, block, itemStack);
	}

	@Override
	public @NotNull Player getDamager() {
		return (Player) super.getDamager();
	}

	@Override
	public @NotNull HandlerList getHandlers() {
		return HANDLER_LIST;
	}
	public static HandlerList getHandlerList(){
		return HANDLER_LIST;
	}

	@Override
	public boolean isCancelled() {
		return cancel;
	}

	@Override
	public void setCancelled(boolean cancel) {
		this.cancel = cancel;
	}
}
