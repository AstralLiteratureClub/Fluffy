package bet.astral.fluffy.api.events.damage.precombat;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import lombok.Getter;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Getter
public abstract class AbstractPreEntityCombatDamageEvent extends AbstractPreCombatDamageEvent {
	@NotNull
	private final Entity usedEntity;
	public AbstractPreEntityCombatDamageEvent(FluffyCombat fluffyCombat, @NotNull Player entity, @NotNull OfflinePlayer damager, @NotNull CombatCause combatCause, @Nullable ItemStack itemStack, @NotNull Entity usedEntity) {
		super(fluffyCombat, entity, damager, combatCause, itemStack);
		this.usedEntity = usedEntity;
	}

	public AbstractPreEntityCombatDamageEvent(boolean isAsync, FluffyCombat fluffyCombat, @NotNull Player entity, @NotNull OfflinePlayer damager, @NotNull CombatCause combatCause, @Nullable ItemStack itemStack, @NotNull Entity usedEntity) {
		super(isAsync, fluffyCombat, entity, damager, combatCause, itemStack);
		this.usedEntity = usedEntity;
	}
}
