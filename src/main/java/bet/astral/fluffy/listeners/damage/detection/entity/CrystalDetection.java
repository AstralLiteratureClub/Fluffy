package bet.astral.fluffy.listeners.damage.detection.entity;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import bet.astral.fluffy.api.events.damage.combat.CombatDamageUsingEnderCrystalEvent;
import bet.astral.fluffy.api.events.damage.precombat.PreCombatDamageUsingEnderCrystalEvent;
import bet.astral.fluffy.listeners.BeginCombatListener;
import bet.astral.fluffy.listeners.damage.detection.DetectionHelper;
import bet.astral.fluffy.listeners.IgnoreRegistration;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.projectiles.BlockProjectileSource;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@IgnoreRegistration
public class CrystalDetection implements Listener {

	public final Map<EnderCrystal, CrystalTag> detectionMap = new ConcurrentHashMap<>();
	private final FluffyCombat fluffy;

	public CrystalDetection(FluffyCombat fluffy) {
		this.fluffy = fluffy;
	}


	@EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
	private void onPlayerAttackCrystal(EntityDamageByEntityEvent event){
		if (!fluffy.getCombatConfig().isCrystalDetection()) {
			return;
		}

		if (!(event.getEntity() instanceof EnderCrystal enderCrystal)){
			return;
		}
		if (event.getDamager() instanceof Player player){
			ItemStack itemStack = player.getInventory().getItemInMainHand();
			CrystalTag crystalTag = new CrystalTag(enderCrystal, player, itemStack);
			detectionMap.put(enderCrystal, crystalTag);
		} else {
			Entity entity = event.getDamager();
			ItemStack itemStack = null;
			if (entity instanceof LivingEntity){
				EntityEquipment entityEquipment = ((LivingEntity) entity).getEquipment();
				if (entityEquipment != null){
					itemStack = entityEquipment.getItemInMainHand();
				}
			}
			CrystalTag crystalTag = new CrystalTag(enderCrystal, entity, itemStack);
			detectionMap.put(enderCrystal, crystalTag);
		}
		DetectionHelper.timedRemovalKey(fluffy, detectionMap, enderCrystal, 3);
	}

	@EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
	private void onCrystalAttack(final EntityDamageByEntityEvent event){
		if (!fluffy.getCombatConfig().isCrystalDetection()) {
			return;
		}
		if (!(event.getDamager() instanceof EnderCrystal crystal)){
			return;
		}
		if (!(event.getEntity() instanceof Player victim)){
			return;
		}
		CrystalTag tag = detectionMap.get(crystal);
		if (tag == null) {
			return;
		}
		// Timed removal to allow TNT to be flagged by this crystal.
		DetectionHelper.timedRemovalKey(fluffy, detectionMap, crystal, 3);
		Entity entity = tag.entity;
		if (entity instanceof Projectile projectile){
			if (projectile.getShooter() instanceof BlockProjectileSource){
				return;
			}
			entity = (Entity) projectile.getShooter();
			if (entity == null){
				return;
			}
		}

		if (!(entity instanceof OfflinePlayer attacker)){
			return;
		}


		if (attacker.getUniqueId().equals(victim.getUniqueId()) && !FluffyCombat.debug){
			return;
		}

		PreCombatDamageUsingEnderCrystalEvent preCombatDamageEvent = new PreCombatDamageUsingEnderCrystalEvent(
				fluffy, victim, attacker, tag.itemStack, crystal);
		preCombatDamageEvent.callEvent();
		if (preCombatDamageEvent.isCancelled()){
			event.setCancelled(true);
			return;
		}


		ItemStack itemStack = tag.itemStack;
		BeginCombatListener.handle(victim, attacker, null, CombatCause.ENDER_CRYSTAL, itemStack, event.getFinalDamage());
		CombatTag combatTag = fluffy.getCombatManager().getLatest(victim);
		if (combatTag == null){
			return;
		}
		CombatDamageUsingEnderCrystalEvent damageEvent = new CombatDamageUsingEnderCrystalEvent(
				fluffy, combatTag, victim, attacker, tag.itemStack, crystal);
		damageEvent.callEvent();
	}

	public FluffyCombat fluffy() {
		return fluffy;
	}

	public record CrystalTag(EnderCrystal crystal, Entity entity, ItemStack itemStack) {
	}
}
