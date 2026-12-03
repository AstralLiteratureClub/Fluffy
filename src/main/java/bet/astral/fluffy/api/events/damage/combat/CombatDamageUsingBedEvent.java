package bet.astral.fluffy.api.events.damage.combat;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class CombatDamageUsingBedEvent extends AbstractBlockCombatDamageEvent implements Cancellable {
	private static final HandlerList HANDLER_LIST = new HandlerList();
	private boolean cancel = false;

	public CombatDamageUsingBedEvent(FluffyCombat fluffyCombat, CombatTag combatTag, Player entity, Player damager, BlockState bed, Block block, ItemStack itemStack) {
		super(fluffyCombat, combatTag, entity, damager, CombatCause.BED, bed, block, itemStack);
	}

	public CombatDamageUsingBedEvent(boolean isAsync, FluffyCombat fluffyCombat, CombatTag combatTag, Player entity, Player damager, BlockState bed, Block block, ItemStack itemStack) {
		super(isAsync, fluffyCombat, combatTag, entity, damager, CombatCause.BED, bed, block, itemStack);
	}

	@Nullable
	public org.bukkit.block.data.type.Bed getBedData() {
		if (getBlockState() != null && getBlockState().getBlockData() instanceof org.bukkit.block.data.type.Bed bedData) {
			return bedData;
		}
		return null;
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
