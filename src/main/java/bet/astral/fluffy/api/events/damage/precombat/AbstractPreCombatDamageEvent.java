package bet.astral.fluffy.api.events.damage.precombat;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Getter
public abstract class AbstractPreCombatDamageEvent extends Event implements Cancellable {
    private final FluffyCombat fluffyCombat;
    private final Player victim;
    private final OfflinePlayer damager;
    private final CombatCause combatCause;
    @Getter(AccessLevel.NONE)
    private boolean cancel;

    public AbstractPreCombatDamageEvent(FluffyCombat fluffyCombat, @NotNull Player victim, @NotNull OfflinePlayer damager, @NotNull CombatCause combatCause, @Nullable ItemStack itemStack) {
        this.fluffyCombat = fluffyCombat;
        this.victim = victim;
        this.damager = damager;
        this.combatCause = combatCause;
    }
    public AbstractPreCombatDamageEvent(boolean async, FluffyCombat fluffyCombat, @NotNull Player victim, @NotNull OfflinePlayer damager, @NotNull CombatCause combatCause, @Nullable ItemStack itemStack) {
        super(async);
        this.fluffyCombat = fluffyCombat;
        this.victim = victim;
        this.damager = damager;
        this.combatCause = combatCause;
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
