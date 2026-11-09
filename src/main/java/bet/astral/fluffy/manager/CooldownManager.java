package bet.astral.fluffy.manager;

import bet.astral.fluffy.cooldowns.Cooldown;
import bet.astral.fluffy.cooldowns.EnderPearlCooldown;
import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.events.player.PlayerCombatFullEndEvent;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.placeholder.Placeholder;
import bet.astral.messenger.v2.translation.TranslationKey;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class CooldownManager implements Listener, Manager {
	private final Map<Material, Cooldown> cooldowns = new HashMap<>();
	private final FluffyCombat fluffy;

	public CooldownManager(FluffyCombat fluffy) {
		this.fluffy = fluffy;
		loadCooldowns();
	}

	public void register(@NotNull Material material, double seconds, @Nullable NamespacedKey sound, boolean message, boolean resetCombatTime) {
		if (material == Material.ENDER_PEARL) {
			cooldowns.put(material, new EnderPearlCooldown(fluffy, seconds, sound, message, resetCombatTime));
		} else {
			cooldowns.put(material, new Cooldown(fluffy, material, seconds, sound, message, resetCombatTime));
		}
	}

	public void loadCooldowns() {
		cooldowns.clear();
		if (!fluffy.getCombatConfig().isCustomCooldowns()) {
			return;
		}
		FileConfiguration configuration = fluffy.getConfig();
		List<Map<?, ?>> cooldownListMap = configuration.getMapList("cooldowns.cooldowns");
		Registry<@NotNull Material> materials = Registry.MATERIAL;
		for (Map<?, ?> cooldownMap : cooldownListMap) {
			if (cooldownMap == null) {
				continue;
			}
			Object matObj = cooldownMap.get("material");
			if (!(matObj instanceof String matStr)) {
				continue;
			}
			NamespacedKey key = NamespacedKey.fromString(matStr);
			if (key == null) {
				continue;
			}
			Material material = materials.get(key);
			if (material == null) {
				continue;
			}
			Object objTime = cooldownMap.get("cooldown");
			double seconds = 0;
			if (objTime instanceof Number num) {
				seconds = num.doubleValue();
			}

			NamespacedKey soundKeyUse = null;
			Object soundObj = cooldownMap.get("sounds");
			if (soundObj instanceof Map<?, ?> soundMap) {
				Object useObj = soundMap.get("use");
				if (useObj instanceof String useStr) {
					soundKeyUse = NamespacedKey.fromString(useStr);
				}
			} else if (soundObj instanceof ConfigurationSection section) {
				String soundKeyUseString = section.getString("use");
				if (soundKeyUseString != null) {
					soundKeyUse = NamespacedKey.fromString(soundKeyUseString);
				}
			}

			Object objResetCombatTime = cooldownMap.get("reset-combat-time");
			boolean resetCombatTime = objResetCombatTime instanceof Boolean b && b;

			Object objMessage = cooldownMap.get("message");
			boolean message = objMessage instanceof Boolean b && b;

			register(material, seconds, soundKeyUse, message, resetCombatTime);
		}
	}

	@EventHandler
	public void onCombatEnd(PlayerCombatFullEndEvent event) {
		if (!fluffy.getCombatConfig().isResetCooldownsOnDeath()) {
			return;
		}
		if (event.isAsynchronous()) {
			Bukkit.getScheduler().runTask(fluffy, () -> cooldowns.forEach(((material, cooldown) -> {
				if (event.player() instanceof Player) {
					cooldown.remove((Player) event.player());
				}
			})));
			return;
		}
		cooldowns.forEach(((material, cooldown) -> {
			if (event.player() instanceof Player) {
				cooldown.remove((Player) event.player());
			}
		}));
	}

	@EventHandler
	public void onEat(PlayerItemConsumeEvent event) {
		if (!fluffy.getCombatConfig().isCustomCooldowns()) {
			return;
		}
		Material material = event.getItem().getType();
		if (cooldowns.get(material) != null) {
			CombatManager combatManager = fluffy.getCombatManager();
			Player player = event.getPlayer();
			if (combatManager.hasTags(player)) {
				if (player.hasPermission("fluffy.bypass.combat-cooldown." + material.name().toLowerCase())) {
					return;
				}
				Cooldown cooldown = cooldowns.get(material);
				if (!cooldown.hasCooldown(player)) {
					handleCooldown(player, cooldown);
				} else {
					event.setCancelled(true);
					message(player, cooldown);
				}
			}
		}
	}

	/**
	 * Handles the cooldown process. Sends the cooldown sound and handles {@link Cooldown#handleCooldown(Player)}
	 * @param player player
	 * @param cooldown cooldown
	 */
	private void handleCooldown(Player player, @NotNull Cooldown cooldown) {
		if (cooldown.seconds() > 0) {
			cooldown.handleCooldown(player);
		}
		if (cooldown.sound() != null) {
			Sound sound = Sound.sound(
					cooldown.sound().key(),
					Sound.Source.PLAYER,
					1,
					1
			);
			player.playSound(sound);
		}
		if (cooldown.resetCombatTime()) {
			fluffy.getCombatManager().resetTagTicks(player);
		}
	}

	/**
	 * Handles messaging of the player
	 * @param player player
	 * @param cooldown cooldown
	 */
	private void message(Player player, @NotNull Cooldown cooldown) {
		if (cooldown.message()) {
			TranslationKey key = TranslationKey.of("listener.cooldown." + cooldown.material().getKey());
			if (fluffy.getMessenger().getBaseComponent(key, Locale.US) == null) {
				key = Translations.LISTENER_COOLDOWN_DEFAULT;
			}
			fluffy.getMessenger()
					.message(player, key, Placeholder.of("cooldown", cooldown.seconds()), Placeholder.of("type", Component.translatable(cooldown.material().translationKey())));
		}
	}

	@EventHandler
	public void onEnderPearl(ProjectileLaunchEvent event) {
		if (!fluffy.getCombatConfig().isCustomCooldowns()) {
			return;
		}
		if (event.getEntityType() == EntityType.ENDER_PEARL
				&& event.getEntity().getShooter() != null
				&& event.getEntity().getShooter() instanceof Player player
		) {
			Material material = Material.ENDER_PEARL;
			if (cooldowns.get(material) != null) {
				CombatManager combatManager = fluffy.getCombatManager();
				if (combatManager.hasTags(player)) {
					Cooldown cooldown = cooldowns.get(material);
					if (!cooldown.hasCooldown(player)) {
						handleCooldown(player, cooldown);
						message(player, cooldown);
					} else {
						event.setCancelled(true);
					}
				}
			}
		}
	}

	@Override
	public void onDisable() {
	}

	@Override
	public void onEnable() {
	}
}