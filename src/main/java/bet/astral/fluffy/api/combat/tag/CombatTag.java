package bet.astral.fluffy.api.combat.tag;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import bet.astral.fluffy.api.combat.user.CombatUser;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * @author Antritus
 * @since 1.0-SNAPSHOT
 */
@Getter
@Setter
public class CombatTag {
	public static int ticks;
	private final FluffyCombat fluffyCombat;
	private final CombatUser victim;
	@NotNull
	private final CombatUser attacker;
	private int victimTicksLeft = ticks;
	private int attackerTicksLeft = ticks;
	private boolean isDeadVictim = false;
	private boolean isDeadAttacker = false;
	private CombatCause victimCombatCause;
	private CombatCause attackerCombatCause;
	private ItemStack victimWeapon;
	private ItemStack attackerWeapon;

	private int victimRejoinTimer;
	private int attackerRejoinTimer;
	private double victimDamageDealt;
	private double attackerDamageDealt;
	private boolean isVictimFalling = true;
	private boolean isAttackerFalling = true;

	private Block lastVictimBlockDamage = null;
	private Block lastAttackerBlockDamage = null;

	/**
	 * Creates new instance of the class.
	 * This should not be initialized outside the combat manager.
	 * @param combat main class instance
	 * @param victim who was attacked
	 * @param attacker who attacked
	 */
	protected CombatTag(FluffyCombat combat, CombatUser victim, @NotNull CombatUser attacker) {
		this.fluffyCombat = combat;
		this.victim = victim;
		this.attacker = attacker;
		int defaultTicks = combat != null && combat.getCombatConfig() != null ? combat.getCombatConfig().getTicks() : CombatTag.ticks;
		this.victimTicksLeft = defaultTicks;
		this.attackerTicksLeft = defaultTicks;
	}

	/**
	 * Returns the main class
	 * @return main class
	 */
	@NotNull
	public FluffyCombat getFluffyCombat() {
		return fluffyCombat;
	}

	/**
	 * Returns the (attacker) of this combat tag.
	 * When combat tags are updated in combat, it doesn't matter who is the attacker.
	 * Attacker is just a label and doesn't get changed even that the victim might attack back.
	 * @return attacker's combat user
	 */
	@NotNull
	public CombatUser getAttacker() {
		return attacker;
	}

	/**
	 * Returns the (victim) of this combat tag.
	 * When combat tags are updated in combat, it doesn't matter who is the victim.
	 * The Victim is just a label and doesn't get changed even that the attacker might be attacked by victim.
	 * @return attacker's combat user
	 */
	@NotNull
	public CombatUser getVictim() {
		return victim;
	}


	/**
	 * Returns the ticks left for given user.
	 * @param user user
	 * @return ticks
	 */
	public int getTicksLeft(CombatUser user){
		if (attacker==user){
			return attackerTicksLeft;
		}
		return victimTicksLeft;
	}
	/**
	 * Resets the ticks to the default amount.
	 */
	public void resetTicks() {
		int defaultTicks = fluffyCombat != null && fluffyCombat.getCombatConfig() != null ? fluffyCombat.getCombatConfig().getTicks() : CombatTag.ticks;
		this.attackerTicksLeft = defaultTicks;
		this.victimTicksLeft = defaultTicks;
	}


	@ApiStatus.Internal
	public final boolean isDeadVictim() {
		return isDeadVictim;
	}

	@ApiStatus.Internal
	public boolean isDeadAttacker() {
		return isDeadAttacker;
	}

	@ApiStatus.Internal
	public final void setDeadVictim(boolean deadVictim) {
		isDeadVictim = deadVictim;
	}

	@ApiStatus.Internal
	public final void setDeadAttacker(boolean deadAttacker) {
		isDeadAttacker = deadAttacker;
	}

	/**
	 * Returns true if given getPlayer is in combat and not dead
	 * @param playerId getPlayer
	 * @return true if dead after tag
	 */
	public boolean isActive(UUID playerId) {
		if (playerId == null) {
			return false;
		}
		if (victim != null && playerId.equals(victim.getUniqueId())){
			return !isDeadVictim;
		} else if (attacker != null && playerId.equals(attacker.getUniqueId())){
			return !isDeadAttacker;
		}
		return false;
	}
	/**
	 * Returns true if given getPlayer is in combat and not dead
	 * @param player getPlayer
	 * @return true if dead after tag
	 */
	public boolean isActive(Player player) {
		if (player == null) {
			return false;
		}
		return isActive(player.getUniqueId());
	}

	public CombatUser getUser(Player player) {
		if (player == null) {
			return null;
		}
		if (victim != null && player.getUniqueId().equals(this.victim.getUniqueId())) {
			return this.victim;
		}
		return attacker;
	}

	public double getDamageDealt(OfflinePlayer player){
		if (player == null) {
			return 0.0;
		}
		if (victim != null && player.getUniqueId().equals(this.victim.getUniqueId())) {
			return this.victimDamageDealt;
		}
		return this.attackerDamageDealt;
	}
	public void setDamageDealt(OfflinePlayer player, double amount){
		if (player == null) {
			return;
		}
		if (victim != null && player.getUniqueId().equals(this.victim.getUniqueId())){
			this.victimDamageDealt = amount;
		} else {
			this.attackerDamageDealt = amount;
		}
	}

	public CombatUser getOpposite(@NotNull Player player){
		if (victim != null && player.getUniqueId().equals(this.victim.getUniqueId())) {
			return this.attacker;
		}
		return victim;
	}
	public CombatUser getOpposite(@NotNull UUID uniqueId){
		if (victim != null && uniqueId.equals(this.victim.getUniqueId())) {
			return this.attacker;
		}
		return victim;
	}

	public void resetTicks(UUID uniqueId){
		int defaultTicks = fluffyCombat != null && fluffyCombat.getCombatConfig() != null ? fluffyCombat.getCombatConfig().getTicks() : CombatTag.ticks;
		if (victim == attacker){
			this.attackerTicksLeft = defaultTicks;
			this.victimTicksLeft = defaultTicks;
		} else if (uniqueId != null && victim != null && uniqueId.equals(victim.getUniqueId())){
			this.victimTicksLeft = defaultTicks;
		} else {
			this.attackerTicksLeft = defaultTicks;
		}
	}
}
