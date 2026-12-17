package bet.astral.fluffy.manager;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.cooldowns.Cooldown;
import bet.astral.fluffy.api.cooldowns.EnderPearlCooldown;
import bet.astral.fluffy.api.events.player.PlayerCombatFullEndEvent;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.placeholder.Placeholder;
import bet.astral.messenger.v2.translation.TranslationKey;
import com.destroystokyo.paper.event.player.PlayerElytraBoostEvent;
import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent;
import io.papermc.paper.event.player.PlayerItemCooldownEvent;
import io.papermc.paper.event.player.PlayerItemGroupCooldownEvent;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CooldownManager implements Listener, Manager {
	public static final String BYPASS_ALL_PERMISSION = "fluffy.bypass.combat-cooldown.*";
	private static final double DEFAULT_MESSAGE_THROTTLE_SECONDS = 1.5;

	private final Map<Material, Cooldown> cooldowns = new ConcurrentHashMap<>();
	private final Map<UUID, Map<Material, Long>> lastMessageTimes = new ConcurrentHashMap<>();
	private volatile long messageThrottleMillis = Math.round(DEFAULT_MESSAGE_THROTTLE_SECONDS * 1000.0);
	private final FluffyCombat fluffy;

	public CooldownManager(FluffyCombat fluffy) {
		this.fluffy = fluffy;
		registerBypassParentPermission();
		loadCooldowns();
	}

	private void registerBypassParentPermission() {
		PluginManager pm = Bukkit.getPluginManager();
		Permission parent = pm.getPermission(BYPASS_ALL_PERMISSION);
		if (parent == null) {
			pm.addPermission(new Permission(BYPASS_ALL_PERMISSION, "Bypass all combat item cooldowns", PermissionDefault.FALSE));
		} else if (parent.getDefault() != PermissionDefault.FALSE) {
			parent.setDefault(PermissionDefault.FALSE);
		}
	}

	private void registerBypassPermission(@NotNull Material material) {
		registerBypassParentPermission();
		String permName = bypassPermission(material);
		PluginManager pm = Bukkit.getPluginManager();
		Permission perm = pm.getPermission(permName);
		if (perm == null) {
			perm = new Permission(permName, "Bypass combat cooldown for " + material.name().toLowerCase(Locale.ROOT), PermissionDefault.FALSE);
			pm.addPermission(perm);
			perm.addParent(BYPASS_ALL_PERMISSION, true);
		} else {
			if (perm.getDefault() != PermissionDefault.FALSE) {
				perm.setDefault(PermissionDefault.FALSE);
			}
			perm.addParent(BYPASS_ALL_PERMISSION, true);
		}
	}

	private String bypassPermission(@NotNull Material material) {
		return "fluffy.bypass.combat-cooldown." + material.name().toLowerCase(Locale.ROOT);
	}

	public void register(@NotNull Material material, double seconds, @Nullable NamespacedKey sound, boolean message, boolean resetCombatTime) {
		registerBypassPermission(material);
		if (material == Material.ENDER_PEARL) {
			cooldowns.put(material, new EnderPearlCooldown(fluffy, seconds, sound, message, resetCombatTime));
		} else {
			cooldowns.put(material, new Cooldown(fluffy, material, seconds, sound, message, resetCombatTime));
		}
	}

	@Nullable
	public Cooldown getCooldown(@NotNull Material material) {
		return cooldowns.get(material);
	}

	public void loadCooldowns() {
		cooldowns.values().forEach(Cooldown::clear);
		cooldowns.clear();
		lastMessageTimes.clear();
		if (!fluffy.getCombatConfig().isCustomCooldowns()) {
			return;
		}
		FileConfiguration configuration = fluffy.getConfig();
		double throttleSeconds = Math.max(0.0, configuration.getDouble("cooldowns.message-cooldown", DEFAULT_MESSAGE_THROTTLE_SECONDS));
		messageThrottleMillis = Math.round(throttleSeconds * 1000.0);
		List<Map<?, ?>> cooldownListMap = configuration.getMapList("cooldowns.cooldowns");
		for (Map<?, ?> cooldownMap : cooldownListMap) {
			if (cooldownMap == null) {
				continue;
			}
			Object matObj = cooldownMap.get("material");
			if (!(matObj instanceof String matStr)) {
				continue;
			}
			Material material = resolveMaterial(matStr);
			if (material == null) {
				fluffy.getComponentLogger().warn("Unknown cooldown material in config.yml: '{}'", matStr);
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
				if (useObj instanceof String useStr && !useStr.isBlank()) {
					soundKeyUse = NamespacedKey.fromString(useStr.trim().toLowerCase(Locale.ROOT));
				}
			} else if (soundObj instanceof ConfigurationSection section) {
				String soundKeyUseString = section.getString("use");
				if (soundKeyUseString != null && !soundKeyUseString.isBlank()) {
					soundKeyUse = NamespacedKey.fromString(soundKeyUseString.trim().toLowerCase(Locale.ROOT));
				}
			}

			Object objResetCombatTime = cooldownMap.get("reset-combat-time");
			boolean resetCombatTime = objResetCombatTime instanceof Boolean b && b;

			Object objMessage = cooldownMap.get("message");
			boolean message = objMessage instanceof Boolean b && b;

			register(material, seconds, soundKeyUse, message, resetCombatTime);
		}
		fluffy.printDebug("Loaded " + cooldowns.size() + " combat item cooldown(s): " + cooldowns.keySet());
	}

	@Nullable
	private Material resolveMaterial(@NotNull String raw) {
		String trimmed = raw.trim();
		if (trimmed.isEmpty()) {
			return null;
		}
		NamespacedKey key = NamespacedKey.fromString(trimmed.toLowerCase(Locale.ROOT));
		if (key != null) {
			Material mat = Registry.MATERIAL.get(key);
			if (mat != null) {
				return mat;
			}
		}
		return Material.matchMaterial(trimmed);
	}

	private boolean hasBypass(@NotNull Player player, @NotNull Material material) {
		return player.hasPermission(bypassPermission(material));
	}

	private boolean tryUse(@NotNull Player player, @NotNull Material material) {
		if (!fluffy.getCombatConfig().isCustomCooldowns()) {
			return true;
		}
		Cooldown cooldown = cooldowns.get(material);
		if (cooldown == null) {
			return true;
		}
		if (hasBypass(player, material)) {
			fluffy.printDebug("CooldownManager: " + player.getName() + " bypassed cooldown for " + material);
			return true;
		}
		if (cooldown.hasCooldown(player)) {
			int remainingTicks = cooldown.remainingTicks(player);
			if (remainingTicks > 0 && player.getCooldown(material) <= 0) {
				player.setCooldown(material, remainingTicks);
			}
			fluffy.printDebug("CooldownManager: Blocked " + player.getName() + " from using " + material + " (" + remainingTicks + " ticks left)");
			message(player, cooldown, cooldown.remainingSeconds(player));
			return false;
		}
		if (!fluffy.getCombatManager().hasTags(player)) {
			return true;
		}
		fluffy.printDebug("CooldownManager: Applying " + cooldown.seconds() + "s (" + cooldown.ticks() + "t) cooldown on " + material + " for " + player.getName());
		handleCooldown(player, cooldown);
		if (cooldown.seconds() > 0) {
			message(player, cooldown, cooldown.seconds());
		}
		return true;
	}

	private void resetPlayerCooldowns(@NotNull UUID playerId) {
		lastMessageTimes.remove(playerId);
		List<Material> clearedMaterials = new ArrayList<>();
		for (Map.Entry<Material, Cooldown> entry : cooldowns.entrySet()) {
			if (entry.getValue().remove(playerId)) {
				clearedMaterials.add(entry.getKey());
			}
		}
		if (clearedMaterials.isEmpty()) {
			return;
		}
		Player player = Bukkit.getPlayer(playerId);
		if (player != null) {
			player.getScheduler().run(fluffy, task -> {
				for (Material material : clearedMaterials) {
					player.setCooldown(material, 0);
				}
			}, null);
		}
	}

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void onItemCooldown(PlayerItemGroupCooldownEvent event) {
		if (!fluffy.getCombatConfig().isCustomCooldowns() || event.getCooldown() <= 0) {
			return;
		}
		Material material = event instanceof PlayerItemCooldownEvent itemEvent
				? itemEvent.getType()
				: Registry.MATERIAL.get(event.getCooldownGroup());
		if (material == null) {
			return;
		}
		Cooldown cooldown = cooldowns.get(material);
		if (cooldown == null) {
			return;
		}
		int remainingTicks = cooldown.remainingTicks(event.getPlayer());
		if (remainingTicks > 0 && event.getCooldown() != remainingTicks) {
			event.setCooldown(remainingTicks);
		}
	}

	@EventHandler
	public void onCombatEnd(PlayerCombatFullEndEvent event) {
		if (!fluffy.getCombatConfig().isResetCooldownsOnDeath() || event.getPlayer() == null) {
			return;
		}
		resetPlayerCooldowns(event.getPlayer().getUniqueId());
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onDeath(PlayerDeathEvent event) {
		if (!fluffy.getCombatConfig().isResetCooldownsOnDeath()) {
			return;
		}
		resetPlayerCooldowns(event.getPlayer().getUniqueId());
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onQuit(PlayerQuitEvent event) {
		UUID playerId = event.getPlayer().getUniqueId();
		lastMessageTimes.remove(playerId);
		cooldowns.values().forEach(cooldown -> cooldown.pruneIfExpired(playerId));
	}

	@EventHandler(ignoreCancelled = true)
	public void onEat(PlayerItemConsumeEvent event) {
		if (!tryUse(event.getPlayer(), event.getItem().getType())) {
			event.setCancelled(true);
		}
	}

	@EventHandler(ignoreCancelled = true)
	public void onProjectileLaunch(PlayerLaunchProjectileEvent event) {
		Player player = event.getPlayer();
		Material material = event.getItemStack().getType();
		if (!tryUse(player, material)) {
			event.setCancelled(true);
			Cooldown cooldown = cooldowns.get(material);
			if (cooldown != null && cooldown.hasCooldown(player)) {
				// Vanilla sends a 0-tick ClientboundCooldownPacket after cancelling projectile launch; resync next tick.
				player.getScheduler().runDelayed(fluffy, task -> {
					int remaining = cooldown.remainingTicks(player);
					if (remaining > 0) {
						player.setCooldown(material, remaining);
					}
				}, null, 1L);
			}
		}
	}

	@EventHandler(ignoreCancelled = true)
	public void onTridentLaunch(ProjectileLaunchEvent event) {
		if (event.getEntityType() == EntityType.TRIDENT
				&& event.getEntity().getShooter() instanceof Player player) {
			if (!tryUse(player, Material.TRIDENT)) {
				event.setCancelled(true);
			}
		}
	}

	@EventHandler(ignoreCancelled = true)
	public void onBowShoot(EntityShootBowEvent event) {
		if (!fluffy.getCombatConfig().isCustomCooldowns() || !(event.getEntity() instanceof Player player)) {
			return;
		}
		Material bowMaterial = event.getBow() != null ? event.getBow().getType() : null;
		Material consumableMaterial = event.getConsumable() != null ? event.getConsumable().getType() : null;
		if (consumableMaterial == bowMaterial) {
			consumableMaterial = null;
		}

		// Pre-check both so neither enters cooldown if the other is already on cooldown
		if (isBlockedByCooldown(player, bowMaterial) || isBlockedByCooldown(player, consumableMaterial)) {
			event.setCancelled(true);
			return;
		}

		if (bowMaterial != null && !tryUse(player, bowMaterial)) {
			event.setCancelled(true);
			return;
		}
		if (consumableMaterial != null && !tryUse(player, consumableMaterial)) {
			event.setCancelled(true);
		}
	}

	private boolean isBlockedByCooldown(@NotNull Player player, @Nullable Material material) {
		if (material == null) {
			return false;
		}
		Cooldown cooldown = cooldowns.get(material);
		if (cooldown == null || hasBypass(player, material)) {
			return false;
		}
		if (cooldown.hasCooldown(player)) {
			int remainingTicks = cooldown.remainingTicks(player);
			if (remainingTicks > 0 && player.getCooldown(material) <= 0) {
				player.setCooldown(material, remainingTicks);
			}
			message(player, cooldown, cooldown.remainingSeconds(player));
			return true;
		}
		return false;
	}

	@EventHandler(ignoreCancelled = true)
	public void onElytraBoost(PlayerElytraBoostEvent event) {
		if (!tryUse(event.getPlayer(), event.getItemStack().getType())) {
			event.setCancelled(true);
		}
	}

	@EventHandler(ignoreCancelled = true)
	public void onResurrect(EntityResurrectEvent event) {
		if (event.getEntity() instanceof Player player) {
			if (!tryUse(player, Material.TOTEM_OF_UNDYING)) {
				event.setCancelled(true);
			}
		}
	}

	@EventHandler
	public void onInteract(PlayerInteractEvent event) {
		if (!fluffy.getCombatConfig().isCustomCooldowns()) {
			return;
		}
		if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
			return;
		}
		if (event.useItemInHand() == Event.Result.DENY) {
			return;
		}
		ItemStack item = event.getItem();
		if (item == null || item.getType() == Material.TOTEM_OF_UNDYING) {
			return;
		}
		Material material = item.getType();
		Cooldown cooldown = cooldowns.get(material);
		if (cooldown == null) {
			return;
		}
		Player player = event.getPlayer();
		if (hasBypass(player, material)) {
			return;
		}
		if (cooldown.hasCooldown(player)) {
			event.setUseItemInHand(Event.Result.DENY);
			int remainingTicks = cooldown.remainingTicks(player);
			if (remainingTicks > 0 && player.getCooldown(material) <= 0) {
				player.setCooldown(material, remainingTicks);
			}
			Block clicked = event.getClickedBlock();
			if (clicked == null || !clicked.getType().isInteractable() || player.isSneaking()) {
				message(player, cooldown, cooldown.remainingSeconds(player));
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

	private boolean shouldSendMessage(@NotNull Player player, @NotNull Material material) {
		long throttle = messageThrottleMillis;
		if (throttle <= 0L) {
			return true;
		}
		long now = System.currentTimeMillis();
		Map<Material, Long> playerMessages = lastMessageTimes.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>());
		boolean[] allowed = {false};
		playerMessages.compute(material, (mat, lastSent) -> {
			if (lastSent == null || now - lastSent >= throttle) {
				allowed[0] = true;
				return now;
			}
			return lastSent;
		});
		return allowed[0];
	}

	/**
	 * Handles messaging of the player
	 * @param player player
	 * @param cooldown cooldown
	 * @param seconds duration or remaining seconds
	 */
	private void message(Player player, @NotNull Cooldown cooldown, double seconds) {
		if (!cooldown.message() || !shouldSendMessage(player, cooldown.material())) {
			return;
		}
		TranslationKey key = TranslationKey.of("listener.cooldown." + cooldown.material().getKey());
		if (fluffy.getMessenger().getBaseComponent(key, Locale.US) == null) {
			key = Translations.LISTENER_COOLDOWN_DEFAULT;
		}
		String formattedTime = formatSeconds(seconds);
		fluffy.getMessenger().message(
				player,
				key,
				Placeholder.of("time", formattedTime),
				Placeholder.of("cooldown", formattedTime),
				Placeholder.of("type", Component.translatable(cooldown.material().translationKey()))
		);
	}

	private String formatSeconds(double seconds) {
		double clamped = Math.max(0.1, seconds);
		double rounded = Math.round(clamped * 10.0) / 10.0;
		if (rounded == Math.floor(rounded)) {
			return Long.toString((long) rounded);
		}
		return String.format(Locale.US, "%.1f", rounded);
	}

	@Override
	public void onDisable() {
		cooldowns.values().forEach(Cooldown::clear);
		cooldowns.clear();
		lastMessageTimes.clear();
	}

	@Override
	public void onEnable() {
	}
}