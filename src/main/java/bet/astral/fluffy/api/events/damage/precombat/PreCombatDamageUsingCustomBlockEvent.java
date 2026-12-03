package bet.astral.fluffy.api.events.damage.precombat;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class PreCombatDamageUsingCustomBlockEvent extends AbstractPreBlockCombatDamageEvent implements Cancellable {
	private static final HandlerList HANDLER_LIST = new HandlerList();
	private boolean cancel = false;

	public PreCombatDamageUsingCustomBlockEvent(FluffyCombat fluffyCombat, Player entity, OfflinePlayer damager, CombatCause combatCause, BlockState blockState, Block block, ItemStack itemStack) {
		super(fluffyCombat, entity, damager, combatCause, blockState, block, itemStack);
	}

	public PreCombatDamageUsingCustomBlockEvent(boolean isAsync, FluffyCombat fluffyCombat, Player entity, OfflinePlayer damager, CombatCause combatCause, BlockState blockState, Block block, ItemStack itemStack) {
		super(isAsync, fluffyCombat, entity, damager, combatCause, blockState, block, itemStack);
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
