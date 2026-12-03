package bet.astral.fluffy.api.events.damage.precombat;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public abstract class AbstractPreBlockCombatDamageEvent extends AbstractPreCombatDamageEvent {
	private final BlockState blockState;
	private final Block block;

	public AbstractPreBlockCombatDamageEvent(FluffyCombat fluffyCombat, Player entity, OfflinePlayer damager, CombatCause combatCause, BlockState blockState, Block block, ItemStack itemStack) {
		super(fluffyCombat, entity, damager, combatCause, itemStack);
		this.blockState = blockState;
		this.block = block;
	}

	public AbstractPreBlockCombatDamageEvent(boolean isAsync, FluffyCombat fluffyCombat, Player entity, OfflinePlayer damager, CombatCause combatCause, BlockState blockState, Block block, ItemStack itemStack) {
		super(isAsync, fluffyCombat, entity, damager, combatCause, itemStack);
		this.blockState = blockState;
		this.block = block;
	}

	@Nullable
	public BlockState getBlockState() {
		return blockState;
	}

	@Nullable
	public Block getBlock() {
		return block;
	}
}
