package bet.astral.fluffy.api.events.damage.combat;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public abstract class CombatDamageUsingCustomBlockEvent extends AbstractBlockCombatDamageEvent implements Cancellable {
	private static final HandlerList HANDLER_LIST = new HandlerList();
	private boolean cancel = false;

	public CombatDamageUsingCustomBlockEvent(FluffyCombat fluffyCombat, CombatTag combatTag, Player entity, OfflinePlayer damager, CombatCause combatCause, BlockState blockState, Block block, ItemStack itemStack) {
		super(fluffyCombat, combatTag, entity, damager, combatCause, blockState, block, itemStack);
	}

	public CombatDamageUsingCustomBlockEvent(boolean isAsync, FluffyCombat fluffyCombat, CombatTag combatTag, Player entity, OfflinePlayer damager, CombatCause combatCause, BlockState blockState, Block block, ItemStack itemStack) {
		super(isAsync, fluffyCombat, combatTag, entity, damager, combatCause, blockState, block, itemStack);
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
