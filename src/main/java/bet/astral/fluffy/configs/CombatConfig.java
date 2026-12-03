package bet.astral.fluffy.configs;

import bet.astral.aura.api.color.VanillaGlowColor;
import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.util.TriState;
import org.apache.commons.lang3.EnumUtils;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@Getter
@Setter
public class CombatConfig {
	private final FluffyCombat fluffy;

	private int ticks;

	private final List<PotionEffectType> potionsToBeginCombat = new LinkedList<>();
	private boolean isPotionStartCombat;
	private boolean isDispenserLingeringPotionCombat;
	private boolean isDispenserSplashPotionCombat;

	private List<String> commandsToDisable = new LinkedList<>();
	private boolean isCommandsDisabled;
	private boolean isCustomCooldowns;

	private boolean isResetCooldownsOnDeath;


	private boolean isCombatLogQuitEnabled;
	private CombatLogAction combatLogAction;

	private int combatLogRejoinTicks;

	private boolean isCombatLogDiscordEnabled;
	private String combatLogDiscordNPCSpawn;
	private String combatLogDiscordNPCDeath;
	private String combatLogDiscordNPCSurvive;
	private String combatLogDiscordKillMessage;
	private String combatLogDiscordNoneMessage;

	private boolean isCombatLogKillTotemBypass;
	private int combatLogKillTotemBypassAmount;
	private TriState isCombatLogKillKeepItem;
	private TriState isCombatLogKillKeepExp;

	private boolean isCombatLogNPCArmor;
	private boolean isCombatLogNPCAttackAI;
	private boolean isCombatLogNPCKnockback;
	private boolean isCombatLogNPCDamageCombatReset;
	private boolean isCombatLogNPCDeathKeepItems;
	private boolean isCombatLogNPCDeathKeepExperience;

	private boolean isCombatGlow;
	private boolean isCombatGlowLatest;
	private boolean isCombatGlowAllTagged;
	private boolean isCombatGlowCombatLogRejoin;
	private VanillaGlowColor combatGlowLatest;
	private VanillaGlowColor combatGlowAllTagged;
	private VanillaGlowColor combatGlowTagRejoin;

	private ElytraMode elytraMode;
	private boolean isElytraBoostAllowed;

	private boolean isTridentBoostAllowed;
	private boolean isLungeBoostAllowed;

	private boolean isArmorChangeAllowed;
	private boolean isArmorHotSwapAllowed;
	private boolean isArmorHotBarEquipAllowed;

	private boolean isAnchorDetection;
	private boolean isBedDetection;
	private boolean isCrystalDetection;
	private boolean isTNTDetection;
	private boolean isLingeringPotionDetection;
	private boolean isSplashPotionDetection;

	private boolean isItemPickupPriority;
	private int pickupPriorityTicks;

	private boolean isNewPlayerKeepInventory;
	private int newPlayerKeepInventoryTicks; // Ticks

	private boolean isNewPlayerDamageProtection;
	private int newPlayerDamageProtectionTicks; // Ticks

	private boolean keepExperience;

	private FlightMode flightMode;
	private int flightTicks;

	private int temporaryBlockTicks;

	private boolean isBedrockGeyserFixEnabled;

	public CombatConfig(FluffyCombat fluffy){
		this.fluffy = fluffy;
		reload(fluffy.getConfig());
	}

	private int secondsToTicks(int seconds) {
		return seconds*20;
	}

	public void reload(@NotNull FileConfiguration configuration){
		ticks = CombatTag.ticks = configuration.getInt("time");

		isCustomCooldowns = configuration.getBoolean("cooldowns.enabled", true);
		isResetCooldownsOnDeath = configuration.getBoolean("cooldowns.reset-on-combat-end", true);

		isBedrockGeyserFixEnabled = configuration.getBoolean("bedrock.falling-void-bug-fix.enaled", true);

		isCombatLogQuitEnabled = configuration.getBoolean("combat-log.quit.enabled", true);
		combatLogAction = EnumUtils.getEnumIgnoreCase(CombatLogAction.class, configuration.getString("combat-log.quit.action"), CombatLogAction.NOTHING);

		combatLogRejoinTicks = configuration.getInt("combat-log.join.rejoin-ticks");

		isCombatLogDiscordEnabled = configuration.getBoolean("combat-log.quit.discord-dms.enabled");
		combatLogDiscordNPCSpawn = configuration.getString("combat-log.quit.discord-dms.npc.spawn");
		combatLogDiscordNPCDeath = configuration.getString("combat-log.quit.discord-dms.npc.death");
		combatLogDiscordNPCSurvive = configuration.getString("combat-log.quit.discord-dms.npc.survive");
		combatLogDiscordKillMessage = configuration.getString("combat-log.quit.discord-dms.death");
		combatLogDiscordNoneMessage = configuration.getString("combat-log.quit.discord-dms.none");

		isCombatLogKillTotemBypass = configuration.getBoolean("combat-log.quit.kill.totem-bypass");
		combatLogKillTotemBypassAmount = configuration.getInt("combat-log.quit.kill.totems-to-bypass");
		isCombatLogKillKeepItem = EnumUtils.getEnumIgnoreCase(TriState.class, configuration.getString("combat-log.quit.kill.keep-items"), TriState.NOT_SET);
		isCombatLogKillKeepExp = EnumUtils.getEnumIgnoreCase(TriState.class, configuration.getString("combat-log.quit.kill.keep-experience"), TriState.NOT_SET);

		isCombatLogNPCArmor = configuration.getBoolean("combat-log.quit.npc.equip-armor");
		isCombatLogNPCAttackAI = configuration.getBoolean("combat-log.quit.npc.attack-others");
		isCombatLogNPCKnockback =  configuration.getBoolean("combat-log.quit.npc.knockback");
		isCombatLogNPCDamageCombatReset = configuration.getBoolean("combat-log.quit.npc.damage.restart-combat");
		isCombatLogNPCDeathKeepItems = configuration.getBoolean("combat-log.quit.npc.death.keep-items");
		isCombatLogNPCDeathKeepExperience = configuration.getBoolean("combat-log.quit.npc.death.keep-experience");

		isCombatGlow = configuration.getBoolean("glowing.enabled");
		isCombatGlowLatest = configuration.getBoolean("glowing.latest.enabled");
		isCombatGlowAllTagged = configuration.getBoolean("glowing.regular.enabled");
		isCombatGlowCombatLogRejoin = configuration.getBoolean("glowing.combat-log.enabled");
		combatGlowLatest = EnumUtils.getEnumIgnoreCase(VanillaGlowColor.class, configuration.getString("glowing.latest.color"), VanillaGlowColor.RED);
		combatGlowAllTagged = EnumUtils.getEnumIgnoreCase(VanillaGlowColor.class, configuration.getString("glowing.regular.color"), VanillaGlowColor.GOLD);
		combatGlowTagRejoin = EnumUtils.getEnumIgnoreCase(VanillaGlowColor.class, configuration.getString("glowing.combat-log.color"), VanillaGlowColor.BLUE);

		isCommandsDisabled = configuration.getBoolean("commands.combat.enabled", true);
		commandsToDisable = configuration.getStringList("commands.combat.disabled-list");

		elytraMode = EnumUtils.getEnumIgnoreCase(ElytraMode.class, configuration.getString("elytra.allow-in-combat"), ElytraMode.FALSE);
		isElytraBoostAllowed = configuration.getBoolean("elytra.rocket-boost.allow-in-combat", true);

		isTridentBoostAllowed = configuration.getBoolean("trident.riptide.allow-in-combat", true);
		isLungeBoostAllowed = configuration.getBoolean("spear.lunge.allow-in-combat", true);

		isAnchorDetection = configuration.getBoolean("anchors.begin-combat", true);
		isBedDetection = configuration.getBoolean("beds.begin-combat", true);
		isCrystalDetection = configuration.getBoolean("crystals.begin-combat", true);
		isTNTDetection = configuration.getBoolean("tnt.begin-combat", true);

		isPotionStartCombat = configuration.getBoolean("potions.begin-combat.enabled", true);
		isSplashPotionDetection = configuration.getBoolean("potions.begin-combat.splash", true);
		isLingeringPotionDetection = configuration.getBoolean("potions.begin-combat.lingering", true);
		isDispenserLingeringPotionCombat = configuration.getBoolean("potions.begin-combat.block-sources.dispenser.lingering", true);
		isDispenserSplashPotionCombat = configuration.getBoolean("potions.begin-combat.block-sources.dispenser.splash", true);
		if (!isSplashPotionDetection){
			isDispenserSplashPotionCombat = false;
		}
		if (!isLingeringPotionDetection){
			isDispenserLingeringPotionCombat = false;
		}
		potionsToBeginCombat.clear();
		for (String potionString : configuration.getStringList("potions.begin-combat.types")) {
			potionString = potionString.toLowerCase();
			NamespacedKey key;
			if (potionString.contains(":")){
				String[] split = potionString.split(":");
				if (split[0].contentEquals("minecraft")){
					key = NamespacedKey.minecraft(split[1]);
				} else {
					key = new NamespacedKey(split[0], split[1]);
				}
			} else {
				key = NamespacedKey.minecraft(potionString);
			}
			@Nullable
			PotionEffectType type = Registry.POTION_EFFECT_TYPE.get(key);
			if (type == null) {
				continue;
			}
			potionsToBeginCombat.add(type);
		}

		flightMode = EnumUtils.getEnumIgnoreCase(FlightMode.class, configuration.getString("flight.flight-mode"), FlightMode.DENY);
		flightTicks = configuration.getInt("flight.allow-flight-time", 0);

		temporaryBlockTicks = configuration.getInt("combat-block-placement.temporary-block-time", secondsToTicks(10));

		isArmorChangeAllowed = configuration.getBoolean("armor-change.allow-armor-change", true);
		isArmorHotSwapAllowed = configuration.getBoolean("armor-change.allow-hotbar-swap", true);
		isArmorHotBarEquipAllowed = configuration.getBoolean("armor-change.allow-hotbar-equip", true);

		isItemPickupPriority = configuration.getBoolean("pickup-priority.enabled", false);
		pickupPriorityTicks = configuration.getInt("pickup-priority.time", 100);

		isNewPlayerKeepInventory = configuration.getBoolean("new-player.keep-inventory.enabled", configuration.getBoolean("new-getPlayer.keep-inventory.enabled", false));
		newPlayerKeepInventoryTicks = configuration.getInt("new-player.keep-inventory.time", configuration.getInt("new-getPlayer.keep-inventory.time", 300));
		isNewPlayerDamageProtection = configuration.getBoolean("new-player.damage-protection.enabled", configuration.getBoolean("new-getPlayer.damage-protection.enabled", false));
		newPlayerDamageProtectionTicks = configuration.getInt("new-player.damage-protection.time", configuration.getInt("new-getPlayer.damage-protection.time", secondsToTicks(300)));


//		statisticDatabaseType = EnumUtils.getEnumIgnoreCase(AbstractDatabase.DBType.class, "database.statistic.type");
//		if (statisticDatabaseType == null){
//			throw new RuntimeException("Couldn't find a correct database type for database database.statistic.type");
//		}
	}

	public FluffyCombat fluffy() {
		return fluffy;
	}

	public static final Map<String, String> FIELD_TO_YAML_PATH = new HashMap<>();
	static {
		FIELD_TO_YAML_PATH.put("ticks", "time");
		FIELD_TO_YAML_PATH.put("isCustomCooldowns", "cooldowns.enabled");
		FIELD_TO_YAML_PATH.put("isResetCooldownsOnDeath", "cooldowns.reset-on-combat-end");
		FIELD_TO_YAML_PATH.put("isCombatLogQuitEnabled", "combat-log.quit.enabled");
		FIELD_TO_YAML_PATH.put("combatLogAction", "combat-log.quit.action");
		FIELD_TO_YAML_PATH.put("combatLogRejoinTicks", "combat-log.join.rejoin-ticks");
		FIELD_TO_YAML_PATH.put("isCombatLogDiscordEnabled", "combat-log.quit.discord-dms.enabled");
		FIELD_TO_YAML_PATH.put("combatLogDiscordNPCSpawn", "combat-log.quit.discord-dms.npc.spawn");
		FIELD_TO_YAML_PATH.put("combatLogDiscordNPCDeath", "combat-log.quit.discord-dms.npc.death");
		FIELD_TO_YAML_PATH.put("combatLogDiscordNPCSurvive", "combat-log.quit.discord-dms.npc.survive");
		FIELD_TO_YAML_PATH.put("combatLogDiscordKillMessage", "combat-log.quit.discord-dms.death");
		FIELD_TO_YAML_PATH.put("combatLogDiscordNoneMessage", "combat-log.quit.discord-dms.none");
		FIELD_TO_YAML_PATH.put("isCombatLogKillTotemBypass", "combat-log.quit.kill.totem-bypass");
		FIELD_TO_YAML_PATH.put("combatLogKillTotemBypassAmount", "combat-log.quit.kill.totems-to-bypass");
		FIELD_TO_YAML_PATH.put("isCombatLogKillKeepItem", "combat-log.quit.kill.keep-items");
		FIELD_TO_YAML_PATH.put("isCombatLogKillKeepExp", "combat-log.quit.kill.keep-experience");
		FIELD_TO_YAML_PATH.put("isCombatLogNPCArmor", "combat-log.quit.npc.equip-armor");
		FIELD_TO_YAML_PATH.put("isCombatLogNPCAttackAI", "combat-log.quit.npc.attack-others");
		FIELD_TO_YAML_PATH.put("isCombatLogNPCKnockback", "combat-log.quit.npc.knockback");
		FIELD_TO_YAML_PATH.put("isCombatLogNPCDamageCombatReset", "combat-log.quit.npc.damage.restart-combat");
		FIELD_TO_YAML_PATH.put("isCombatLogNPCDeathKeepItems", "combat-log.quit.npc.death.keep-items");
		FIELD_TO_YAML_PATH.put("isCombatLogNPCDeathKeepExperience", "combat-log.quit.npc.death.keep-experience");
		FIELD_TO_YAML_PATH.put("isCombatGlow", "glowing.enabled");
		FIELD_TO_YAML_PATH.put("isCombatGlowLatest", "glowing.latest.enabled");
		FIELD_TO_YAML_PATH.put("isCombatGlowAllTagged", "glowing.regular.enabled");
		FIELD_TO_YAML_PATH.put("isCombatGlowCombatLogRejoin", "glowing.combat-log.enabled");
		FIELD_TO_YAML_PATH.put("combatGlowLatest", "glowing.latest.color");
		FIELD_TO_YAML_PATH.put("combatGlowAllTagged", "glowing.regular.color");
		FIELD_TO_YAML_PATH.put("combatGlowTagRejoin", "glowing.combat-log.color");
		FIELD_TO_YAML_PATH.put("isCommandsDisabled", "commands.combat.enabled");
		FIELD_TO_YAML_PATH.put("elytraMode", "elytra.allow-in-combat");
		FIELD_TO_YAML_PATH.put("isElytraBoostAllowed", "elytra.rocket-boost.allow-in-combat");
		FIELD_TO_YAML_PATH.put("isTridentBoostAllowed", "trident.riptide.allow-in-combat");
		FIELD_TO_YAML_PATH.put("isLungeBoostAllowed", "spear.lunge.allow-in-combat");
		FIELD_TO_YAML_PATH.put("isAnchorDetection", "anchors.begin-combat");
		FIELD_TO_YAML_PATH.put("isBedDetection", "beds.begin-combat");
		FIELD_TO_YAML_PATH.put("isCrystalDetection", "crystals.begin-combat");
		FIELD_TO_YAML_PATH.put("isTNTDetection", "tnt.begin-combat");
		FIELD_TO_YAML_PATH.put("isPotionStartCombat", "potions.begin-combat.enabled");
		FIELD_TO_YAML_PATH.put("isSplashPotionDetection", "potions.begin-combat.splash");
		FIELD_TO_YAML_PATH.put("isLingeringPotionDetection", "potions.begin-combat.lingering");
		FIELD_TO_YAML_PATH.put("isDispenserLingeringPotionCombat", "potions.begin-combat.block-sources.dispenser.lingering");
		FIELD_TO_YAML_PATH.put("isDispenserSplashPotionCombat", "potions.begin-combat.block-sources.dispenser.splash");
		FIELD_TO_YAML_PATH.put("flightMode", "flight.flight-mode");
		FIELD_TO_YAML_PATH.put("flightTicks", "flight.allow-flight-time");
		FIELD_TO_YAML_PATH.put("temporaryBlockTicks", "combat-block-placement.temporary-block-time");
		FIELD_TO_YAML_PATH.put("isArmorChangeAllowed", "armor-change.allow-armor-change");
		FIELD_TO_YAML_PATH.put("isArmorHotSwapAllowed", "armor-change.allow-hotbar-swap");
		FIELD_TO_YAML_PATH.put("isArmorHotBarEquipAllowed", "armor-change.allow-hotbar-equip");
		FIELD_TO_YAML_PATH.put("isItemPickupPriority", "pickup-priority.enabled");
		FIELD_TO_YAML_PATH.put("pickupPriorityTicks", "pickup-priority.time");
		FIELD_TO_YAML_PATH.put("isNewPlayerKeepInventory", "new-player.keep-inventory.enabled");
		FIELD_TO_YAML_PATH.put("newPlayerKeepInventoryTicks", "new-player.keep-inventory.time");
		FIELD_TO_YAML_PATH.put("isNewPlayerDamageProtection", "new-player.damage-protection.enabled");
		FIELD_TO_YAML_PATH.put("newPlayerDamageProtectionTicks", "new-player.damage-protection.time");
		FIELD_TO_YAML_PATH.put("isBedrockGeyserFixEnabled", "bedrock.falling-void-bug-fix.enabled");
	}

	public void setTicks(int ticks) {
		this.ticks = ticks;
		CombatTag.ticks = ticks;
	}

	public Object toggleField(String fieldName) throws Exception {
		Field field = getClass().getDeclaredField(fieldName);
		field.setAccessible(true);
		Class<?> type = field.getType();
		Object current = field.get(this);
		Object nextVal;

		if (type == boolean.class || type == Boolean.class) {
			boolean curBool = current != null && (Boolean) current;
			nextVal = !curBool;
			field.set(this, nextVal);
		} else if (type.isEnum()) {
			Object[] constants = type.getEnumConstants();
			if (constants != null && constants.length > 0) {
				int idx = -1;
				for (int i = 0; i < constants.length; i++) {
					if (constants[i].equals(current)) {
						idx = i;
						break;
					}
				}
				nextVal = constants[(idx + 1) % constants.length];
				field.set(this, nextVal);
			} else {
				return current;
			}
		} else {
			return current;
		}

		if (fieldName.equals("ticks") && nextVal instanceof Integer t) {
			CombatTag.ticks = t;
		}

		saveFieldToConfig(fieldName, nextVal);
		return nextVal;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public Object setField(String fieldName, String rawValue) throws Exception {
		Field field = getClass().getDeclaredField(fieldName);
		field.setAccessible(true);
		Class<?> type = field.getType();
		Object parsedVal;

		if (type == boolean.class || type == Boolean.class) {
			parsedVal = Boolean.parseBoolean(rawValue);
		} else if (type == int.class || type == Integer.class) {
			parsedVal = Integer.parseInt(rawValue);
		} else if (type == double.class || type == Double.class) {
			parsedVal = Double.parseDouble(rawValue);
		} else if (type == long.class || type == Long.class) {
			parsedVal = Long.parseLong(rawValue);
		} else if (type.isEnum()) {
			parsedVal = EnumUtils.getEnumIgnoreCase((Class<? extends Enum>) type, rawValue);
			if (parsedVal == null) {
				throw new IllegalArgumentException("Invalid enum constant: " + rawValue);
			}
		} else if (type == String.class) {
			parsedVal = rawValue;
		} else {
			throw new UnsupportedOperationException("Cannot set type: " + type.getSimpleName());
		}

		field.set(this, parsedVal);
		if (fieldName.equals("ticks") && parsedVal instanceof Integer t) {
			CombatTag.ticks = t;
		}
		saveFieldToConfig(fieldName, parsedVal);
		return parsedVal;
	}

	public void saveFieldToConfig(String fieldName, Object val) {
		String yamlPath = FIELD_TO_YAML_PATH.get(fieldName);
		if (yamlPath != null) {
			Object saveVal = val instanceof Enum<?> e ? e.name() : val;
			fluffy.getConfig().set(yamlPath, saveVal);
			try {
				fluffy.getConfig().save(new File(fluffy.getDataFolder(), "config.yml"));
			} catch (IOException e) {
				fluffy.getComponentLogger().warn("Failed to save config.yml: {}", e.getMessage());
			}
		}
	}

	public enum CombatLogAction {
		KILL,
		NOTHING,
		SPAWN_NPC
	}
	public enum FlightMode {
		DENY,
		ALLOW,
		ALLOW_TICKS
	}

	public enum ElytraMode {
		TRUE,
		FALSE
	}
}
