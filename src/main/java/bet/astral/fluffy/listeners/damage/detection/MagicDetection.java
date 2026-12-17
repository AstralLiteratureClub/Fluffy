package bet.astral.fluffy.listeners.damage.detection;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.user.BlockCombatUser;
import bet.astral.fluffy.api.CombatCause;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.api.events.damage.precombat.PreCombatDamageEvent;
import bet.astral.fluffy.api.events.damage.precombat.PreCombatDamageUsingAreaEffectCloudEvent;
import bet.astral.fluffy.api.events.damage.precombat.PreCombatDamageUsingThrownPotionEvent;
import bet.astral.fluffy.listeners.BeginCombatListener;
import bet.astral.fluffy.listeners.IgnoreRegistration;
import bet.astral.fluffy.manager.BlockUserManager;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Dispenser;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import org.bukkit.projectiles.BlockProjectileSource;
import org.bukkit.projectiles.ProjectileSource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@IgnoreRegistration
public class MagicDetection implements Listener {
	private static FluffyCombat fluffy;
	protected final Map<PotionEffectType, Map<UUID, Object>> whoGave = new ConcurrentHashMap<>();

	public MagicDetection(FluffyCombat fluffyCombat) {
		MagicDetection.fluffy = fluffyCombat;
	}

	/**
	 * Entity combat effect handling
	 * @param attacker attacker
	 * @param to entity
	 * @param effectList effect
	 */
	public static void handleEffects(@Nullable LivingEntity attacker, @NotNull Entity to, @NotNull List<@NotNull PotionEffectType> effectList) {
		MagicDetection magicDetection = fluffy.getMagicDetection();
		if (magicDetection == null) return;
		effectList.forEach(effect -> {
			Map<UUID, Object> map = magicDetection.whoGave.computeIfAbsent(effect, k -> new ConcurrentHashMap<>());
			if (attacker != null) {
				map.put(to.getUniqueId(), attacker.getUniqueId());
			} else {
				map.remove(to.getUniqueId());
			}
		});
	}

	/**
	 * Block combat effect handling
	 * @param hashCode block hashcode
	 * @param to entity
	 * @param effectList list of effects
	 */
	public static void handleEffects(int hashCode, @NotNull Entity to, @NotNull List<@NotNull PotionEffectType> effectList) {
		MagicDetection magicDetection = fluffy.getMagicDetection();
		if (magicDetection == null) return;
		effectList.forEach(effect -> {
			magicDetection.whoGave.computeIfAbsent(effect, k -> new ConcurrentHashMap<>())
					.put(to.getUniqueId(), hashCode);
		});
	}

	private static void handleEffectCloud(AreaEffectCloud areaEffectCloud, LivingEntity entity) {
		if (!(entity instanceof Player player)) {
			return;
		}
		CombatConfig combatConfig = fluffy.getCombatConfig();

		ProjectileSource source = areaEffectCloud.getSource();
		if (source == null) {
			return;
		}

		List<PotionEffectType> types = effects(areaEffectCloud);
		List<PotionEffectType> combat = combatConfig.getPotionsToBeginCombat();
		boolean isCombatEnabling = isCombat(types, combat);
		if (!isCombatEnabling) {
			return;
		}
		if (source instanceof BlockProjectileSource blockProjectileSource) {
			Block block = blockProjectileSource.getBlock();
			if (block.getType() == Material.DISPENSER) {
				if (!combatConfig.isDispenserLingeringPotionCombat()) {
					return;
				}
				BeginCombatListener.handle(player, block, CombatCause.LINGERING_POTION);
				BlockCombatUser blockCombatUser = fluffy.getBlockUserManager().getUser(block.getLocation());
				if (blockCombatUser != null) {
					handleEffects(blockCombatUser.hashCode(), player, types);
				}
			}
			return;
		}
		if (source instanceof LivingEntity livingEntity) {
			handleEffects(livingEntity, player, types);
		}
		if (source instanceof Player attacker) {
			BeginCombatListener.handle(player, attacker, null, CombatCause.LINGERING_POTION, 0);
		}
	}
	private static boolean willTriggerCombat(AreaEffectCloud areaEffectCloud, Player entity) {
		CombatConfig combatConfig = fluffy.getCombatConfig();

		ProjectileSource source = areaEffectCloud.getSource();
		if (source == null) {
			return false;
		}

		List<PotionEffectType> types = effects(areaEffectCloud);
		List<PotionEffectType> combat = combatConfig.getPotionsToBeginCombat();
		boolean isCombatEnabling = isCombat(types, combat);
		if (!isCombatEnabling) {
			return false;
		}
        return !(source instanceof LivingEntity livingEntity);
    }

	private static boolean isCombat(List<PotionEffectType> types, List<PotionEffectType> combatPotions) {
		for (PotionEffectType type : types) {
			for (PotionEffectType other : combatPotions) {
				if (other.getKey().equals(type.getKey())) {
					return true;
				}
			}
		}
		return false;
	}

	private static List<PotionEffectType> effects(ThrownPotion potion) {
		PotionMeta meta = potion.getPotionMeta();
		if (meta == null) {
			return List.of();
		}
		PotionType baseType = meta.getBasePotionType();
		return combine(baseType != null ? baseType.getPotionEffects() : List.of(),
				meta.getCustomEffects());
	}

	private static List<PotionEffectType> effects(AreaEffectCloud potion) {
		PotionType baseType = potion.getBasePotionType();
		return combine(baseType != null ? baseType.getPotionEffects() : List.of(),
				potion.getCustomEffects());
	}

	private static List<PotionEffectType> combine(@NotNull List<@NotNull PotionEffect> effects, @NotNull List<@NotNull PotionEffect> effects2) {
		List<PotionEffectType> types = new LinkedList<>();
		for (@NotNull PotionEffect type : effects) {
			types.add(type.getType());
		}
		for (@NotNull PotionEffect type : effects2) {
			if (types.contains(type.getType())) {
				continue;
			}
			types.add(type.getType());
		}
		return types;
	}

	private static void handleSplash(ThrownPotion potion, LivingEntity entity) {
		if (!(entity instanceof Player player)) {
			return;
		}
		CombatConfig combatConfig = fluffy.getCombatConfig();
		ProjectileSource source = potion.getShooter();
		if (source instanceof BlockProjectileSource && !combatConfig.isDispenserSplashPotionCombat()) {
			return;
		}
		List<PotionEffectType> types = effects(potion);
		boolean isCombatEnabling = isCombat(types, fluffy.getCombatConfig().getPotionsToBeginCombat());
		if (!isCombatEnabling) {
			return;
		}
		if (source instanceof BlockProjectileSource projectileSource) {
			Block block = projectileSource.getBlock();
			BeginCombatListener.handle(player, block, CombatCause.SPLASH_POTION);
			BlockCombatUser blockCombatUser = fluffy.getBlockUserManager().getUser(block.getLocation());
			if (blockCombatUser != null) {
				handleEffects(blockCombatUser.hashCode(), player, types);
			}
		} else if (source instanceof Player attacker) {
			BeginCombatListener.handle(player, attacker, null, CombatCause.SPLASH_POTION, 0);
			handleEffects(attacker, player, types);
		} else if (source instanceof LivingEntity livingEntity) {
			handleEffects(livingEntity, player, types);
		}
	}

	private static boolean willTriggerCombat(ThrownPotion potion, LivingEntity entity) {
		if (!(entity instanceof Player player)) {
			return false;
		}
		CombatConfig combatConfig = fluffy.getCombatConfig();
		ProjectileSource source = potion.getShooter();
		if (source instanceof BlockProjectileSource && !combatConfig.isDispenserSplashPotionCombat()) {
			return false;
		}
		List<PotionEffectType> types = effects(potion);
		boolean isCombatEnabling = isCombat(types, fluffy.getCombatConfig().getPotionsToBeginCombat());
		if (!isCombatEnabling) {
			return false;
		}
        return source instanceof Player attacker;
    }

	@EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
	private void onPotionSplash(PotionSplashEvent event) {
		CombatConfig combatConfig = fluffy.getCombatConfig();
		if (!combatConfig.isSplashPotionDetection()) {
			return;
		}

		if (event.getAffectedEntities().isEmpty()) {
			return;
		}

		for (LivingEntity livingEntity : event.getAffectedEntities().stream().filter(entity -> entity instanceof Player player && player.getGameMode() != GameMode.CREATIVE && player.getGameMode() != GameMode.SPECTATOR).toList()) {

			if (willTriggerCombat(event.getPotion(), livingEntity)) {
				if (livingEntity instanceof Player victim) {
					ProjectileSource source = event.getPotion().getShooter();

					PreCombatDamageUsingThrownPotionEvent preDamageEvent = new PreCombatDamageUsingThrownPotionEvent(
							fluffy, victim, (Player) source, event.getPotion().getItem(), event.getPotion());
					preDamageEvent.callEvent();
					if (preDamageEvent.isCancelled()){
						event.setIntensity(victim, 0);
						continue;
					}
				}
			}

			handleSplash(event.getPotion(), livingEntity);
		}
	}

	@EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
	private void onAreaEffect(AreaEffectCloudApplyEvent event) {
		AreaEffectCloud cloud = event.getEntity();
		for (LivingEntity livingEntity : event.getAffectedEntities().stream().filter(entity -> entity instanceof Player player && player.getGameMode() != GameMode.CREATIVE && player.getGameMode() != GameMode.SPECTATOR).toList()) {

			if (livingEntity instanceof Player victim) {
				if (willTriggerCombat(event.getEntity(), victim)) {

					PreCombatDamageUsingAreaEffectCloudEvent preDamageEvent = new PreCombatDamageUsingAreaEffectCloudEvent(
							fluffy, victim, (Player) cloud.getSource(), null, cloud);
					preDamageEvent.callEvent();
					if (preDamageEvent.isCancelled()){
						event.getAffectedEntities().remove(victim);
						continue;
					}
				}
			}

			handleEffectCloud(cloud, livingEntity);
		}
	}

	@EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
	private void onMagicDamageMore(EntityDamageByEntityEvent event) {
		if (event.getDamager() instanceof AreaEffectCloud || event.getDamager() instanceof ThrownPotion) {
			return;
		}
		if (!(event.getEntity() instanceof Player victim)) {
			return;
		}
		PotionEffectType effectType;
		switch (event.getCause()) {
			case POISON -> effectType = PotionEffectType.POISON;
			case MAGIC -> effectType = PotionEffectType.INSTANT_DAMAGE;
			case WITHER -> effectType = PotionEffectType.WITHER;
			default -> effectType = null;
		}
		if (effectType == null) {
			return;
		}
		CombatConfig combatConfig = fluffy.getCombatConfig();
		if (combatConfig.getPotionsToBeginCombat().stream().noneMatch(potion -> potion.getKey().equals(effectType.getKey()))) {
			return;
		}

		Map<UUID, Object> effectMap = whoGave.get(effectType);
		if (effectMap == null) {
			return;
		}
		Object who = effectMap.get(event.getEntity().getUniqueId());
		if (who == null) {
			return;
		}

		if (who instanceof Integer hash) {
			BlockUserManager blockUserManager = fluffy.getBlockUserManager();
			BlockCombatUser blockUser = blockUserManager.getUser(hash);
			if (blockUser == null || !blockUser.isAlive()) {
				return;
			}
			BeginCombatListener.handle(victim, blockUser, CombatCause.EFFECT_STATUS);
		} else if (who instanceof UUID uuid) {
			OfflinePlayer player = fluffy.getServer().getOfflinePlayer(uuid);

			PreCombatDamageEvent preDamageEvent = new PreCombatDamageEvent(
					fluffy, victim, player, CombatCause.EFFECT_STATUS, null);
			preDamageEvent.callEvent();
			if (preDamageEvent.isCancelled()) {
				event.setCancelled(true);
				return;
			}


			BeginCombatListener.handle(victim, player, null, CombatCause.EFFECT_STATUS, event.getFinalDamage());
		}
	}

	@EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
	private void onMagicDamage(EntityDamageByEntityEvent event) {
		if (!(event.getEntity() instanceof Player player)) {
			return;
		}
		CombatConfig combatConfig = fluffy.getCombatConfig();
		if (event.getDamager() instanceof AreaEffectCloud areaEffectCloud) {
			handleEffectCloud(areaEffectCloud, player);
		} else if (event.getDamager() instanceof ThrownPotion potion) {
			if (!combatConfig.isSplashPotionDetection()) {
				return;
			}
			ProjectileSource source = potion.getShooter();
			List<PotionEffectType> types = new LinkedList<>();
			boolean isCombatEnabling = false;
			for (PotionEffect potionEffect : potion.getPotionMeta().getCustomEffects()) {
				types.add(potionEffect.getType());
				if (combatConfig.getPotionsToBeginCombat().stream().anyMatch(potionType -> potionType.getKey().equals(potionEffect.getType().getKey()))) {
					isCombatEnabling = true;
				}
			}
			if (!isCombatEnabling) {
				return;
			}
			if (source instanceof BlockProjectileSource projectileSource) {
				Block block = projectileSource.getBlock();
				if (block.getBlockData() instanceof Dispenser) {
					if (!combatConfig.isDispenserSplashPotionCombat()) {
						return;
					}
					BeginCombatListener.handle(player, block, CombatCause.SPLASH_POTION);
					BlockCombatUser blockCombatUser = fluffy.getBlockUserManager().getUser(block.getLocation());
					if (blockCombatUser != null) {
						handleEffects(blockCombatUser.hashCode(), player, types);
					}
				}
				return;
			}
			if (source instanceof LivingEntity livingEntity) {
				handleEffects(livingEntity, player, types);
			}
			if (source instanceof Player attacker) {

				PreCombatDamageEvent preDamageEvent = new PreCombatDamageEvent(
						fluffy, player, attacker, CombatCause.SPLASH_POTION, null);
				preDamageEvent.callEvent();
				if (preDamageEvent.isCancelled()) {
					event.setCancelled(true);
					return;
				}

				BeginCombatListener.handle(player, attacker, null, CombatCause.SPLASH_POTION, event.getFinalDamage());
			}
		}
	}
}