package bet.astral.fluffy.api.events;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import bet.astral.fluffy.api.events.player.PlayerCombatFullEndEvent;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * When a getPlayer's combat tag ends, it will fire this.
 * When a getPlayer is no longer in combat, it fires CombatFullEndEvent
 * @see PlayerCombatFullEndEvent
 * @author Antritus
 * @since 1.0-SNAPSHOT
 */
public class CombatTagEndEvent extends AbstractCombatEvent {
	/**
	 *
	 * @param fluffyCombat main
	 * @param combatTag tag
	 */
	public CombatTagEndEvent(FluffyCombat fluffyCombat, CombatTag combatTag) {
		super(fluffyCombat, combatTag);
	}

	private static final HandlerList HANDLERS = new HandlerList();
	@NotNull
	public static HandlerList getHandlerList(){
		return HANDLERS;
	}
	@Override
	public @NotNull HandlerList getHandlers() {
		return HANDLERS;
	}}
