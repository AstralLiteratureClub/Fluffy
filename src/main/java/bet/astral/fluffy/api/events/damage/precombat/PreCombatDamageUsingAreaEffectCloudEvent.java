package bet.astral.fluffy.api.events.damage.precombat;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PreCombatDamageUsingAreaEffectCloudEvent extends AbstractPreEntityCombatDamageEvent implements Cancellable {
	private static final HandlerList HANDLER_LIST = new HandlerList();
	private boolean cancel;

	public PreCombatDamageUsingAreaEffectCloudEvent(FluffyCombat fluffyCombat, @NotNull Player entity, @NotNull OfflinePlayer damager, @Nullable ItemStack itemStack, @NotNull AreaEffectCloud usedEntity) {
		super(fluffyCombat, entity, damager, CombatCause.ENDER_CRYSTAL, itemStack, usedEntity);
	}

	public PreCombatDamageUsingAreaEffectCloudEvent(boolean isAsync, FluffyCombat fluffyCombat, @NotNull Player entity, @NotNull OfflinePlayer damager, @Nullable ItemStack itemStack, @NotNull AreaEffectCloud usedEntity) {
		super(isAsync, fluffyCombat, entity, damager, CombatCause.ENDER_CRYSTAL, itemStack, usedEntity);
	}

	@Override
	public @NotNull AreaEffectCloud getUsedEntity() {
		return (AreaEffectCloud) super.getUsedEntity();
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
