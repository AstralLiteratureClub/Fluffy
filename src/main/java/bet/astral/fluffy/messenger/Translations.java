package bet.astral.fluffy.messenger;

import bet.astral.aura.api.color.VanillaGlowColor;
import bet.astral.messenger.v2.component.ComponentType;
import bet.astral.messenger.v2.translation.TranslationKey;
import bet.astral.messenger.v2.translation.serializer.gson.TranslationGsonHelper;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import static bet.astral.messenger.v2.translation.Translation.text;

public class Translations {
	public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Map<String, bet.astral.messenger.v2.translation.Translation> translations = new HashMap<>();
	public static final Translation MESSENGER_PREFIX = new Translation("messenger.settings.prefix").add(ComponentType.CHAT, text("<!italic><light_purple><bold>Fluffy<!bold> "));
	public static final Translation COMMAND_BLOCK_OWNER_DESCRIPTION = new Translation("commands.block-owner.description").add(ComponentType.CHAT, text("Allows administrators to see who have placed blocks. Only specific blocks can have owners."));
	public static final Translation COMMAND_BLOCK_OWNER_LOCATION_DESCRIPTION = new Translation("commands.block-owner.location-description").add(ComponentType.CHAT, text("Specific location to see information from"));
	public static final Translation COMMAND_BLOCK_OWNER_TARGET_BLOCk = new Translation("commands.block-owner.unknown-block-target").add(ComponentType.CHAT, text("<red>Couldn't find a block being targeted."));
	public static final Translation COMMAND_BLOCK_OWNER_NO_DATA = new Translation("commands.block-owner.no-data").add(ComponentType.CHAT, text("<red>No data found for block <white>%x%<gray>, <white>%y%<gray>, <white>%z%"));
	public static final TranslationKey COMMAND_BLOCK_OWNER_INFO = new Translation("commands.block-owner.info").add(ComponentType.CHAT,
			text("<yellow>Block Owner: <white>%owner% <gray>(%owner_id%)").appendNewline(),
			text("<yellow>Type: <white>%type%").appendSpace(),
			text("<yellow>X: <white>%x%<gray>, <yellow>Y: <white>%y%<gray>, <yellow>Z: <white>%z%")
	);
	public static final Translation COMMAND_STATISTICS_DESCRIPTION = new Translation("commands.statistics.description").add(ComponentType.CHAT, text("Allows players to see their own and others statistics."));
	public static final Translation COMMAND_STATISTICS_WHO_DESCRIPTION = new Translation("commands.statistics.who-arg.description").add(ComponentType.CHAT, text("Who to see statistics of"));
	public static final TranslationKey COMMAND_STATISTICS_SELF = new Translation("commands.statistics.self").add(ComponentType.CHAT,
			text("<yellow>Your statistics").appendNewline(),
			text(" <gray>- <yellow>Kills: <white>%kills% <gray>(<aqua><hover:show_text:'<yellow>Amount of player kills'>%kills_global%<reset><gray>/<green><hover:show_text:'<yellow>Amount of other players totems activated'>%kills_totem%<reset><gray>)").appendNewline(),
			text(" <gray>- <yellow>Killstreak: <aqua><hover:show_text:'<yellow>Current streak of killing other players until dying'>%streak_kills%<reset><gray>/<dark_aqua><hover:show_text:'<yellow>Highest streak of player kills until dying'>%streak_kills_highest%<reset> <gray>(<green><hover:show_text:'<yellow>Current streak of activating player totems until dying'>%streak_kills_totem%<reset><gray>/<dark_green><hover:show_text:'<yellow>Highest streak of activating player totems until dying'>%streak_kills_totem_highest%<reset><gray>)").appendNewline(),
			text(" <gray>- <yellow>Deaths: <white>%deaths% <gray>(<aqua><hover:show_text:'<yellow>Amount of player deaths'>%deaths_global%<reset><gray>/<green><hover:show_text:'<yellow>Amount of totem resurrections'>%deaths_totem%<reset><gray>)").appendNewline(),
			text(" <gray>- <yellow>Combat Logs: <white>%combat_logs%").appendNewline()
	);
	public static final TranslationKey COMMAND_STATISTICS_OTHER = new Translation("commands.statistics.other").add(ComponentType.CHAT,
			text("<yellow>%player%'s statistics").appendNewline(),
			text(" <gray>- <yellow>Kills: <white>%kills% <gray>(<aqua><hover:show_text:'<yellow>Amount of player kills'>%kills_global%<reset><gray>/<green><hover:show_text:'<yellow>Amount of other players totems activated'>%kills_totem%<reset><gray>)").appendNewline(),
			text(" <gray>- <yellow>Killstreak: <aqua><hover:show_text:'<yellow>Current streak of killing other players until dying'>%streak_kills%<reset><gray>/<dark_aqua><hover:show_text:'<yellow>Highest streak of player kills until dying'>%streak_kills_highest%<reset> <gray>(<green><hover:show_text:'<yellow>Current streak of activating player totems until dying'>%streak_kills_totem%<reset><gray>/<dark_green><hover:show_text:'<yellow>Highest streak of activating player totems until dying'>%streak_kills_totem_highest%<reset><gray>)").appendNewline(),
			text(" <gray>- <yellow>Deaths: <white>%deaths% <gray>(<aqua><hover:show_text:'<yellow>Amount of player deaths'>%deaths_global%<reset><gray>/<green><hover:show_text:'<yellow>Amount of totem resurrections'>%deaths_totem%<reset><gray>)").appendNewline(),
			text(" <gray>- <yellow>Combat Logs: <white>%combat_logs%").appendNewline()
	);
	public static final Translation COMMAND_TAG_DESCRIPTION = new Translation("commands.tag.description").add(ComponentType.CHAT, text("Allows administrators to see combat tags of players."));
	public static final Translation COMMAND_TAG_WHO_DESCRIPTION = new Translation("commands.tag.who-arg.description").add(ComponentType.CHAT, text("Who to see combat tags of."));
	public static final Translation COMMAND_TAG_NO_TAGS_SELF = new Translation("commands.tag.no-tags-self").add(ComponentType.CHAT, text("<red>You do not have any combat tags!"));
	public static final Translation COMMAND_TAG_NO_TAGS_OTHER = new Translation("commands.tag.no-tags-other").add(ComponentType.CHAT, text("<red>%who% does not have any combat tags!"));
	public static final Translation COMMAND_TAG_INFO_SELF = new Translation("commands.tag.info-self").add(ComponentType.CHAT, text("<yellow>Your combat tags (Highest = Newest)"));
	public static final Translation COMMAND_TAG_INFO_OTHER = new Translation("commands.tag.info-other").add(ComponentType.CHAT, text("<yellow>%who%'s combat tags (Highest = Newest)"));
	public static final Translation COMMAND_TAG_INFO_BLOCK = new Translation("commands.tag.tag-block").add(ComponentType.CHAT, text("<yellow>- <white>(Block) <yellow>%who% <white>x%x%<gray>, <white>y%y%<gray>, <white>z%z%<gray>, <white>%world% <gray>(<yellow>%ticks% <gray>ticks)"));
	public static final Translation COMMAND_TAG_INFO_PLAYER = new Translation("commands.tag.tag-player").add(ComponentType.CHAT, text("<yellow>- <yellow>%who% <gray>(<yellow>%ticks% <gray>ticks)"));
	public static final Translation LISTENER_COOLDOWN_DEFAULT = new Translation("listener.cooldown.default").add(ComponentType.CHAT, text("<yellow>You're on cooldown with <white>%type%<yellow> for <white>%time% seconds<yellow>."));
	public static final Translation LISTENER_COOLDOWN_ENDER_PEARL = new Translation("listener.cooldown.minecraft:ender_pearl").add(ComponentType.CHAT, text("<yellow>You're on cooldown with <light_purple>Ender Pearl<yellow> for <white>%time% seconds<yellow>."));
	public static final Translation LISTENER_COOLDOWN_ENCHANTED_GOLDEN_APPLE = new Translation("listener.cooldown.minecraft:enchanted_golden_apple").add(ComponentType.CHAT, text("<yellow>You're on cooldown with <light_purple>Enchanted Golden Apple<yellow> for <white>%time% seconds<yellow>."));
	public static final Translation COMBAT_END = new Translation("combat.end").add(ComponentType.CHAT, text("<red>You're no longer in combat!")).add(ComponentType.SUBTITLE, text("<gray>You're no longer in combat!"));
	public static final Translation COMBAT_LOGGED_BROADCAST = new Translation("combat.logged.broadcast").add(ComponentType.CHAT, text("<white>%player% <dark_red>has logged out while in combat!"));
	public static final Translation COMBAT_REJOINED_BROADCAST = new Translation("combat.rejoin.broadcast").add(ComponentType.CHAT, text("<white>%player% <yellow>quit while in combat. They were killed when they combat logged!"));
	public static final Translation COMBAT_REJOINED_PLAYER = new Translation("combat.rejoin.player").add(ComponentType.CHAT, text("<dark_red>You last time quit while in combat!"));
	public static final Translation COMBAT_REJOINED_PLAYER_KILLED = new Translation("combat.rejoin.player.killed").add(ComponentType.CHAT, text("<dark_red>You last time quit while in combat!"));
	public static final Translation COMBAT_REJOINED_PLAYER_NPC_ALIVE = new Translation("combat.rejoin.player.npc-alive").add(ComponentType.CHAT, text("<dark_red>You last time quit while in combat!"));
	public static final Translation COMBAT_CANNOT_USE_COMMANDS = new Translation("combat.command.canceled").add(ComponentType.CHAT, text("<red>You cannot use this command in combat!"));
	public static final Translation COMBAT_CANNOT_USE_TRIDENT_RIPTIDE = new Translation("combat.item.trident-riptide-canceled").add(ComponentType.CHAT, text("<red>You cannot use riptide tridents while in combat!"));
	public static final Translation COMBAT_CANNOT_USE_LUNGE = new Translation("combat.item.lunge-canceled").add(ComponentType.CHAT, text("<red>You cannot use lunge while in combat!"));
	public static final Translation COMBAT_CANNOT_USE_ELYTRA = new Translation("combat.item.elytra-canceled").add(ComponentType.CHAT, text("<red>You cannot use elytra while in combat!"));
	public static final Translation COMBAT_CANNOT_USE_ELYTRA_BOOST = new Translation("combat.item.elytra-boost-canceled").add(ComponentType.CHAT, text("<red>You cannot use rockets to boost your elytra while in combat!"));
	public static final Translation COMBAT_ENTER_VICTIM = new Translation("combat.enter.victim").add(ComponentType.CHAT, text("<red>You're now in combat with <white>%attacker%<red>!"));
	public static final Translation COMBAT_ENTER_ATTACKER = new Translation("combat.enter.attacker").add(ComponentType.CHAT, text("<red>You're now in combat with <white>%victim%<red>!"));

	public static final Translation HIT_EFFECT_CHOSEN = new Translation("hit-effect.chosen").add(ComponentType.CHAT, text("You chose hit effect: %effect%"));
	public static final Translation HIT_EFFECT_MENU_TITLE = new Translation("hit-effect.menu.title").add(ComponentType.CHAT, text("Hit Effects"));
	public static final Translation HIT_EFFECT_MENU_RETURN = new Translation("hit-effect.menu.button.return").add(ComponentType.CHAT, text("<red>Return"));
	public static final Translation HIT_EFFECT_MENU_CLOSE = new Translation("hit-effect.menu.button.close").add(ComponentType.CHAT, text("<red>Close"));

	public static final Translation DEATH_EFFECT_CHOSEN = new Translation("death-effect.chosen").add(ComponentType.CHAT, text("<yellow>You chose kill effect: %effect%"));
	public static final Translation DEATH_EFFECT_MENU_TITLE = new Translation("death-effect.menu.title").add(ComponentType.CHAT, text("Kill Effects"));
	public static final Translation DEATH_EFFECT_MENU_RETURN = new Translation("death-effect.menu.button.return").add(ComponentType.CHAT, text("<red>Return"));
	public static final Translation DEATH_EFFECT_MENU_CLOSE = new Translation("death-effect.menu.button.close").add(ComponentType.CHAT, text("<red>Close"));

	public static final Translation ARROW_TRAIL_CHOSEN = new Translation("arrow-trail.chosen").add(ComponentType.CHAT, text("<yellow>You chose arrow trail: %effect%"));
	public static final Translation ARROW_TRAIL_MENU_TITLE = new Translation("arrow-trail.menu.title").add(ComponentType.CHAT, text("Arrow Trails"));
	public static final Translation ARROW_TRAIL_MENU_RETURN = new Translation("arrow-trail.menu.button.return").add(ComponentType.CHAT, text("<red>Return"));
	public static final Translation ARROW_TRAIL_MENU_CLOSE = new Translation("arrow-trail.menu.button.close").add(ComponentType.CHAT, text("<red>Close"));

	public static final Translation COSMETIC_MENU_UNEQUIP = new Translation("cosmetics.menu.button.unequip").add(ComponentType.CHAT, text("<yellow>Unequip"));
	public static final Translation COSMETIC_MENU_UNEQUIP_DESCRIPTION = new Translation("cosmetics.menu.button.unequip.description").add(ComponentType.CHAT, text("<gray>Removes your currently selected cosmetic."));
	public static final Translation COSMETIC_UNEQUIPPED = new Translation("cosmetics.unequipped").add(ComponentType.CHAT, text("<yellow>Your cosmetic has been unequipped."));
	public static final Translation COSMETIC_NO_PERMISSION = new Translation("cosmetics.no-permission").add(ComponentType.CHAT, text("<red>You have not unlocked %effect%<red>!"));
	public static final Translation COSMETIC_SELECTED_LORE = new Translation("cosmetics.menu.selected").add(ComponentType.CHAT, text("<green>✔ Selected"));

	public static final Translation HIT_EFFECT_DAMAGE_INDICATOR_NAME = new Translation("hit-effect.effect.damage-indicator.name").add(ComponentType.CHAT, text("<red>Damage indicator"));
	public static final Translation HIT_EFFECT_DAMAGE_INDICATOR_DESCRIPTION = new Translation("hit-effect.effect.damage-indicator.description").add(ComponentType.CHAT, text("<yellow>Hit effect: <red>-N ❤"));
	public static final Translation HIT_EFFECT_DAMAGE_INDICATOR = new Translation("hit-effect.effect.damage-indicator").add(ComponentType.CHAT, text("<red>-%damage% ❤"));

	public static final Translation COMMAND_DEATH_EFFECTS_DESCRIPTION = new Translation("commands.death-effects.description").add(ComponentType.CHAT, text("Opens the kill effects cosmetic menu."));
	public static final Translation COMMAND_HIT_EFFECTS_DESCRIPTION = new Translation("commands.hit-effects.description").add(ComponentType.CHAT, text("Opens the hit effects cosmetic menu."));
	public static final Translation COMMAND_ARROW_TRAILS_DESCRIPTION = new Translation("commands.arrow-trails.description").add(ComponentType.CHAT, text("Opens the arrow trails cosmetic menu."));
	public static final Translation COMMAND_SPAWN_NPC_DESCRIPTION = new Translation("commands.spawn-npc.description").add(ComponentType.CHAT, text("Spawns a combat logger test NPC for the player."));
	public static final Translation COMMAND_NPC_SPAWNED = new Translation("commands.spawn-npc.spawned").add(ComponentType.CHAT, text("<green>Spawned combat NPC for <white>%player%<green>."));
	public static final Translation COMMAND_CONFIG_RELOAD_DESCRIPTION = new Translation("commands.config.reload.description").add(ComponentType.CHAT, text("Reloads the configuration."));
	public static final Translation COMMAND_CONFIG_RELOADING = new Translation("commands.config.reloading").add(ComponentType.CHAT, text("<yellow>Reloading fluffy config..."));
	public static final Translation COMMAND_CONFIG_RELOADED = new Translation("commands.config.reloaded").add(ComponentType.CHAT, text("<green>Reloaded configuration!"));
	public static final Translation COMMAND_CONFIG_ERROR = new Translation("commands.config.error").add(ComponentType.CHAT, text("<red>Caught an error while trying to reload the config: <white>%error%"));
	public static final TranslationKey COMMAND_FLUFFY_INFO = new Translation("commands.fluffy.info").add(ComponentType.CHAT,
			text("<red><bold>Fluffy <gray>| <white>v%version%").appendNewline(),
			text("<gray>- Authors: <white>%authors%")
	);
	public static final Translation COMMAND_STATISTICS_SPECIFY_PLAYER = new Translation("commands.statistics.specify-player").add(ComponentType.CHAT, text("<red>You must specify a player when running from console: /stats <player>"));
	public static final Translation COMMAND_STATISTICS_LOADING = new Translation("commands.statistics.loading").add(ComponentType.CHAT, text("<yellow>Loading..."));
	public static final Translation COMMAND_STATISTICS_LOAD_FAILED = new Translation("commands.statistics.load-failed").add(ComponentType.CHAT, text("<red>Could not load statistics for %player%"));
	public static final Translation COMMAND_STATISTICS_EDIT_SPECIFY_AMOUNT = new Translation("commands.statistics.edit.specify-amount").add(ComponentType.CHAT, text("<red>You must specify an amount for action %action%."));
	public static final Translation COMMAND_STATISTICS_EDIT_AMOUNT_NON_NEGATIVE = new Translation("commands.statistics.edit.amount-non-negative").add(ComponentType.CHAT, text("<red>Amount must be a non-negative number."));
	public static final Translation COMMAND_STATISTICS_EDIT_SUCCESS = new Translation("commands.statistics.edit.success").add(ComponentType.CHAT, text("<green>Successfully %action% %statistic% for %player% (%old_value% -> %new_value%)."));
	public static final Translation DEBUG_GUI_SLOT_CLICKED = new Translation("commands.debug.gui-slots.clicked").add(ComponentType.CHAT, text("<yellow>You've clicked slot: <white>%slot%"));
	public static final Translation COMMAND_PLUGIN_HOOKS_DESCRIPTION = new Translation("commands.plugin-hooks.description").add(ComponentType.CHAT, text("Displays plugin hook states."));
	public static final Translation COMMAND_PLUGIN_HOOKS_INFO = new Translation("commands.plugin-hooks.info").add(ComponentType.CHAT, text("<yellow>Hook: <white>%name% <gray>| State: <green>%state%"));

	public static final Translation BEEP = new Translation("beep").add(ComponentType.CHAT, text("<red>Beep"));

	public static final Translation REGION_ENTER_IN_COMBAT = new Translation("combat.region.cannot-enter").add(ComponentType.CHAT, text("<red>You are not permitted to enter this region while in combat!"));
	public static final Translation REGION_ENTER_IN_COMBAT_COMBAT_EXTENDED = new Translation("combat.region.cannot-enter-extended-tag").add(ComponentType.CHAT, text("<red>Your combat tag was extended for trying to attempt to escape!"));

	public static final Translation COMMAND_SETTINGS_DESCRIPTION = new Translation("commands.settings.description").add(ComponentType.CHAT, text("Opens your personal combat display and glow settings."));
	public static final Translation SETTING_MAIN_TITLE = new Translation("setting.main.title").add(ComponentType.CHAT, text("<gold><bold>Combat Settings"));
	public static final Translation SETTING_MAIN_BODY = new Translation("setting.main.body").add(ComponentType.CHAT, text("<gray>Choose a category to customize your combat display."));
	public static final Translation SETTING_BACK_BUTTON = new Translation("setting.button.back").add(ComponentType.CHAT, text("<gray>← Back"));
	public static final Translation SETTING_CLOSE_BUTTON = new Translation("setting.button.close").add(ComponentType.CHAT, text("Close"));
	public static final Translation SETTING_RESET_BUTTON = new Translation("setting.button.reset").add(ComponentType.CHAT, text("<red>Reset to Defaults"));
	public static final Translation SETTING_CATEGORY_SERVER_OFF = new Translation("setting.category.server-off").add(ComponentType.CHAT, text("%label% <dark_red>[Server Off]"));
	public static final Translation SETTING_CATEGORY_ON = new Translation("setting.category.on").add(ComponentType.CHAT, text("%label% <green>[ON]"));
	public static final Translation SETTING_CATEGORY_OFF = new Translation("setting.category.off").add(ComponentType.CHAT, text("%label% <red>[OFF]"));
	public static final Translation SETTING_FEATURE_DISABLED = new Translation("setting.feature-disabled").add(ComponentType.CHAT, text("<red>This combat display is currently disabled by the server."));
	public static final Translation SETTING_PAGE_BODY = new Translation("setting.page.body").add(ComponentType.CHAT, text("<gray>Click any setting below to toggle or cycle its value."));
	public static final Translation SETTING_CUSTOMIZATION_DISABLED = new Translation("setting.customization-disabled").add(ComponentType.CHAT, text("<red>Player customization for this section is disabled on this server."));
	public static final Translation SETTING_OPTION_SELECTED = new Translation("setting.option.selected").add(ComponentType.CHAT, text("<green><bold>✔ %option%"));
	public static final Translation SETTING_OPTION_SELECTED_TOOLTIP = new Translation("setting.option.selected-tooltip").add(ComponentType.CHAT, text("<green>Currently selected"));
	public static final Translation SETTING_OPTION_SELECT_TOOLTIP = new Translation("setting.option.select-tooltip").add(ComponentType.CHAT, text("<gray>Click to select"));

	public static final Translation SETTING_VALUE_ENABLED = new Translation("setting.value.enabled").add(ComponentType.CHAT, text("<green>Enabled"));
	public static final Translation SETTING_VALUE_DISABLED = new Translation("setting.value.disabled").add(ComponentType.CHAT, text("<red>Disabled"));

	public static final Translation SETTING_ACTION_BAR_PAGE = new Translation("setting.action-bar.page").add(ComponentType.CHAT, text("Action Bar Settings"));
	public static final Translation SETTING_ACTION_BAR_ENABLED = new Translation("setting.action-bar.toggle").add(ComponentType.CHAT, text("Action Bar: %value%"));
	public static final Translation SETTING_ACTION_BAR_TYPE = new Translation("setting.action-bar.mode").add(ComponentType.CHAT, text("Action Bar Mode: %design%"));
	public static final Translation SETTING_ACTION_BAR_BAR_MODE = new Translation("setting.action-bar.bar-mode").add(ComponentType.CHAT, text("Bar Display: %design%"));
	public static final Translation SETTING_ACTION_BAR_BAR_MODE_TOOLTIP = new Translation("setting.action-bar.bar-mode.tooltip").add(ComponentType.CHAT, text("<gray>Show opponent health or combat timer as a visual bar in the action bar."));
	public static final Translation SETTING_ACTION_BAR_HEALTH_MODE = new Translation("setting.action-bar.health-design").add(ComponentType.CHAT, text("Health Design: %design%"));
	public static final Translation SETTING_ACTION_BAR_TIMER_MODE = new Translation("setting.action-bar.timer-design").add(ComponentType.CHAT, text("Timer Design: %design%"));

	public static final Translation SETTING_BOSS_BAR_PAGE = new Translation("setting.boss-bar.page").add(ComponentType.CHAT, text("Boss Bar Settings"));
	public static final Translation SETTING_BOSS_BAR_ENABLED = new Translation("setting.boss-bar.enabled").add(ComponentType.CHAT, text("Boss Bar: %value%"));
	public static final Translation SETTING_BOSS_BAR_MAX_BARS = new Translation("setting.boss-bar.max-bars").add(ComponentType.CHAT, text("Max Boss Bars: <yellow>%value%"));
	public static final Translation SETTING_BOSS_BAR_MAX_BARS_TOOLTIP = new Translation("setting.boss-bar.max-bars.tooltip").add(ComponentType.CHAT, text("<gray>Maximum simultaneous boss bars shown for active combat tags (1 = latest tag only)."));
	public static final Translation SETTING_BOSS_BAR_MODE = new Translation("setting.boss-bar.mode").add(ComponentType.CHAT, text("Boss Bar Text: %design%"));
	public static final Translation SETTING_BOSS_BAR_PROGRESS = new Translation("setting.boss-bar.bar-fill").add(ComponentType.CHAT, text("Bar Fill: %design%"));
	public static final Translation SETTING_BOSS_BAR_PROGRESS_TOOLTIP = new Translation("setting.boss-bar.bar-fill.tooltip").add(ComponentType.CHAT, text("<gray>Show opponent health or combat timer as the boss bar fill."));
	public static final Translation SETTING_BOSS_BAR_COLOR = new Translation("setting.boss-bar.color").add(ComponentType.CHAT, text("Boss Bar Color: %design%"));
	public static final Translation SETTING_BOSS_BAR_COLOR_TOOLTIP = new Translation("setting.boss-bar.color.tooltip").add(ComponentType.CHAT, text("<gray>Click to open the boss bar color picker."));
	public static final Translation SETTING_BOSS_BAR_COLOR_MENU_TITLE = new Translation("setting.boss-bar.color.menu-title").add(ComponentType.CHAT, text("<gold><bold>Select Boss Bar Color"));
	public static final Translation SETTING_BOSS_BAR_COLOR_MENU_BODY = new Translation("setting.boss-bar.color.menu-body").add(ComponentType.CHAT, text("<gray>Click any color to select it for your combat boss bar."));
	public static final Translation SETTING_BOSS_BAR_OVERLAY = new Translation("setting.boss-bar.overlay").add(ComponentType.CHAT, text("Boss Bar Style: %design%"));
	public static final Translation SETTING_BOSS_BAR_HEALTH_MODE = new Translation("setting.boss-bar.health-design").add(ComponentType.CHAT, text("Health Design: %design%"));
	public static final Translation SETTING_BOSS_BAR_TIMER_MODE = new Translation("setting.boss-bar.timer-design").add(ComponentType.CHAT, text("Timer Design: %design%"));

	public static final Translation SETTING_GLOW_PAGE = new Translation("setting.glow.page").add(ComponentType.CHAT, text("Glow Settings"));
	public static final Translation SETTING_GLOW_BODY = new Translation("setting.glow.body").add(ComponentType.CHAT, text("<gray>Customize combat outline glow visibility and colors."));
	public static final Translation SETTING_GLOW_SERVER_DISABLED = new Translation("setting.glow.server-disabled").add(ComponentType.CHAT, text("<red>Combat glow is currently disabled by the server."));
	public static final Translation SETTING_GLOW_LATEST_TOGGLE = new Translation("setting.glow.latest.toggle").add(ComponentType.CHAT, text("<white>Latest Tag Glow: %value%"));
	public static final Translation SETTING_GLOW_LATEST_COLOR = new Translation("setting.glow.latest.color").add(ComponentType.CHAT, text("<white>Latest Glow Color: %color%"));
	public static final Translation SETTING_GLOW_LATEST_COLOR_TITLE = new Translation("setting.glow.latest.color.menu-title").add(ComponentType.CHAT, text("<gold><bold>Latest Glow Color"));
	public static final Translation SETTING_GLOW_TAGGED_TOGGLE = new Translation("setting.glow.tagged.toggle").add(ComponentType.CHAT, text("<white>All Tagged Glow: %value%"));
	public static final Translation SETTING_GLOW_TAGGED_COLOR = new Translation("setting.glow.tagged.color").add(ComponentType.CHAT, text("<white>Tagged Glow Color: %color%"));
	public static final Translation SETTING_GLOW_TAGGED_COLOR_TITLE = new Translation("setting.glow.tagged.color.menu-title").add(ComponentType.CHAT, text("<gold><bold>Tagged Glow Color"));
	public static final Translation SETTING_GLOW_REJOINED_TOGGLE = new Translation("setting.glow.rejoined.toggle").add(ComponentType.CHAT, text("<white>Combat Logged Glow: %value%"));
	public static final Translation SETTING_GLOW_REJOINED_COLOR = new Translation("setting.glow.rejoined.color").add(ComponentType.CHAT, text("<white>Rejoined Glow Color: %color%"));
	public static final Translation SETTING_GLOW_REJOINED_COLOR_TITLE = new Translation("setting.glow.rejoined.color.menu-title").add(ComponentType.CHAT, text("<gold><bold>Rejoined Glow Color"));
	public static final Translation SETTING_GLOW_COLOR_TOOLTIP = new Translation("setting.glow.color.tooltip").add(ComponentType.CHAT, text("<gray>Click to open the glow color picker."));
	public static final Translation SETTING_GLOW_COLOR_MENU_BODY = new Translation("setting.glow.color.menu-body").add(ComponentType.CHAT, text("<gray>Click any color to select it, or choose Server Default."));
	public static final Translation SETTING_GLOW_DISABLE_ALL = new Translation("setting.glow.disable-all").add(ComponentType.CHAT, text("<red>Disable All Glowing Toggles"));

	// Enum value translations: ActionBarMode
	public static final Translation SETTING_VALUE_ACTION_BAR_MODE_TIMER = new Translation("setting.value.action-bar-mode.timer").add(ComponentType.CHAT, text("Timer"));
	public static final Translation SETTING_VALUE_ACTION_BAR_MODE_HEALTH = new Translation("setting.value.action-bar-mode.health").add(ComponentType.CHAT, text("Health"));
	public static final Translation SETTING_VALUE_ACTION_BAR_MODE_BOTH = new Translation("setting.value.action-bar-mode.both").add(ComponentType.CHAT, text("Health & Timer"));
	public static final Translation SETTING_VALUE_ACTION_BAR_MODE_SWITCH_HEALTH_TIMER = new Translation("setting.value.action-bar-mode.switch-health-timer").add(ComponentType.CHAT, text("Switch (Health / Timer)"));

	// Enum value translations: ActionBarBarMode
	public static final Translation SETTING_VALUE_ACTION_BAR_BAR_MODE_NONE = new Translation("setting.value.action-bar-bar-mode.none").add(ComponentType.CHAT, text("<gray>Off"));
	public static final Translation SETTING_VALUE_ACTION_BAR_BAR_MODE_TIMER = new Translation("setting.value.action-bar-bar-mode.timer").add(ComponentType.CHAT, text("<yellow>Timer Bar"));
	public static final Translation SETTING_VALUE_ACTION_BAR_BAR_MODE_HEALTH = new Translation("setting.value.action-bar-bar-mode.health").add(ComponentType.CHAT, text("<red>Health Bar"));
	public static final Translation SETTING_VALUE_ACTION_BAR_BAR_MODE_SWITCH_HEALTH_TIMER = new Translation("setting.value.action-bar-bar-mode.switch-health-timer").add(ComponentType.CHAT, text("<aqua>Switch (Health / Timer)"));

	// Enum value translations: HealthDesign
	public static final Translation SETTING_VALUE_HEALTH_DESIGN_PRECISE = new Translation("setting.value.health-design.precise").add(ComponentType.CHAT, text("18.74"));
	public static final Translation SETTING_VALUE_HEALTH_DESIGN_ROUNDED = new Translation("setting.value.health-design.rounded").add(ComponentType.CHAT, text("18.7"));
	public static final Translation SETTING_VALUE_HEALTH_DESIGN_INTEGER = new Translation("setting.value.health-design.integer").add(ComponentType.CHAT, text("19"));

	// Enum value translations: TimerDesign
	public static final Translation SETTING_VALUE_TIMER_DESIGN_MINUTES_AND_SECONDS_ROUNDED_DECIMAL = new Translation("setting.value.timer-design.minutes-and-seconds-rounded-decimal").add(ComponentType.CHAT, text("0m 15.5s"));
	public static final Translation SETTING_VALUE_TIMER_DESIGN_MINUTES_AND_SECONDS_ROUNDED = new Translation("setting.value.timer-design.minutes-and-seconds-rounded").add(ComponentType.CHAT, text("0m 16s"));
	public static final Translation SETTING_VALUE_TIMER_DESIGN_MINUTES_AND_SECONDS_DECIMAL = new Translation("setting.value.timer-design.minutes-and-seconds-decimal").add(ComponentType.CHAT, text("0:15.5"));
	public static final Translation SETTING_VALUE_TIMER_DESIGN_MINUTES_AND_SECONDS = new Translation("setting.value.timer-design.minutes-and-seconds").add(ComponentType.CHAT, text("0:16"));
	public static final Translation SETTING_VALUE_TIMER_DESIGN_SECONDS_ROUNDED = new Translation("setting.value.timer-design.seconds-rounded").add(ComponentType.CHAT, text("15.5s"));
	public static final Translation SETTING_VALUE_TIMER_DESIGN_SECONDS = new Translation("setting.value.timer-design.seconds").add(ComponentType.CHAT, text("16s"));

	// Enum value translations: BossBarMode
	public static final Translation SETTING_VALUE_BOSS_BAR_MODE_TIMER = new Translation("setting.value.boss-bar-mode.timer").add(ComponentType.CHAT, text("Timer"));
	public static final Translation SETTING_VALUE_BOSS_BAR_MODE_HEALTH = new Translation("setting.value.boss-bar-mode.health").add(ComponentType.CHAT, text("Health"));
	public static final Translation SETTING_VALUE_BOSS_BAR_MODE_BOTH = new Translation("setting.value.boss-bar-mode.both").add(ComponentType.CHAT, text("Health & Timer"));
	public static final Translation SETTING_VALUE_BOSS_BAR_MODE_SWITCH_HEALTH_TIMER = new Translation("setting.value.boss-bar-mode.switch-health-timer").add(ComponentType.CHAT, text("Switch (Health / Timer)"));

	// Enum value translations: BossBarProgressMode
	public static final Translation SETTING_VALUE_BOSS_BAR_PROGRESS_TIMER = new Translation("setting.value.boss-bar-progress.timer").add(ComponentType.CHAT, text("<yellow>Timer Bar"));
	public static final Translation SETTING_VALUE_BOSS_BAR_PROGRESS_HEALTH = new Translation("setting.value.boss-bar-progress.health").add(ComponentType.CHAT, text("<red>Health Bar"));
	public static final Translation SETTING_VALUE_BOSS_BAR_PROGRESS_SWITCH_HEALTH_TIMER = new Translation("setting.value.boss-bar-progress.switch-health-timer").add(ComponentType.CHAT, text("<aqua>Switch (Health / Timer)"));
	public static final Translation SETTING_VALUE_BOSS_BAR_PROGRESS_FULL = new Translation("setting.value.boss-bar-progress.full").add(ComponentType.CHAT, text("<gray>Always Full"));

	// Enum value translations: BossBarColorSetting
	public static final Translation SETTING_VALUE_BOSS_BAR_COLOR_RED = new Translation("setting.value.boss-bar-color.red").add(ComponentType.CHAT, text("<red>Red"));
	public static final Translation SETTING_VALUE_BOSS_BAR_COLOR_PINK = new Translation("setting.value.boss-bar-color.pink").add(ComponentType.CHAT, text("<light_purple>Pink"));
	public static final Translation SETTING_VALUE_BOSS_BAR_COLOR_BLUE = new Translation("setting.value.boss-bar-color.blue").add(ComponentType.CHAT, text("<blue>Blue"));
	public static final Translation SETTING_VALUE_BOSS_BAR_COLOR_GREEN = new Translation("setting.value.boss-bar-color.green").add(ComponentType.CHAT, text("<green>Green"));
	public static final Translation SETTING_VALUE_BOSS_BAR_COLOR_YELLOW = new Translation("setting.value.boss-bar-color.yellow").add(ComponentType.CHAT, text("<yellow>Yellow"));
	public static final Translation SETTING_VALUE_BOSS_BAR_COLOR_PURPLE = new Translation("setting.value.boss-bar-color.purple").add(ComponentType.CHAT, text("<dark_purple>Purple"));
	public static final Translation SETTING_VALUE_BOSS_BAR_COLOR_WHITE = new Translation("setting.value.boss-bar-color.white").add(ComponentType.CHAT, text("<white>White"));

	// Enum value translations: BossBarOverlaySetting
	public static final Translation SETTING_VALUE_BOSS_BAR_OVERLAY_PROGRESS = new Translation("setting.value.boss-bar-overlay.progress").add(ComponentType.CHAT, text("Solid"));
	public static final Translation SETTING_VALUE_BOSS_BAR_OVERLAY_NOTCHED_6 = new Translation("setting.value.boss-bar-overlay.notched-6").add(ComponentType.CHAT, text("6 Segments"));
	public static final Translation SETTING_VALUE_BOSS_BAR_OVERLAY_NOTCHED_10 = new Translation("setting.value.boss-bar-overlay.notched-10").add(ComponentType.CHAT, text("10 Segments"));
	public static final Translation SETTING_VALUE_BOSS_BAR_OVERLAY_NOTCHED_12 = new Translation("setting.value.boss-bar-overlay.notched-12").add(ComponentType.CHAT, text("12 Segments"));
	public static final Translation SETTING_VALUE_BOSS_BAR_OVERLAY_NOTCHED_20 = new Translation("setting.value.boss-bar-overlay.notched-20").add(ComponentType.CHAT, text("20 Segments"));

	// Enum value translations: VanillaGlowColor
	public static final Translation SETTING_VALUE_GLOW_COLOR_DEFAULT = new Translation("setting.value.glow-color.default").add(ComponentType.CHAT, text("<gray>Server Default"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_BLACK = new Translation("setting.value.glow-color.black").add(ComponentType.CHAT, text("<black>Black"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_DARK_BLUE = new Translation("setting.value.glow-color.dark-blue").add(ComponentType.CHAT, text("<dark_blue>Dark Blue"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_DARK_GREEN = new Translation("setting.value.glow-color.dark-green").add(ComponentType.CHAT, text("<dark_green>Dark Green"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_DARK_AQUA = new Translation("setting.value.glow-color.dark-aqua").add(ComponentType.CHAT, text("<dark_aqua>Dark Aqua"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_DARK_RED = new Translation("setting.value.glow-color.dark-red").add(ComponentType.CHAT, text("<dark_red>Dark Red"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_DARK_PURPLE = new Translation("setting.value.glow-color.dark-purple").add(ComponentType.CHAT, text("<dark_purple>Dark Purple"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_GOLD = new Translation("setting.value.glow-color.gold").add(ComponentType.CHAT, text("<gold>Gold"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_GRAY = new Translation("setting.value.glow-color.gray").add(ComponentType.CHAT, text("<gray>Gray"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_DARK_GRAY = new Translation("setting.value.glow-color.dark-gray").add(ComponentType.CHAT, text("<dark_gray>Dark Gray"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_BLUE = new Translation("setting.value.glow-color.blue").add(ComponentType.CHAT, text("<blue>Blue"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_GREEN = new Translation("setting.value.glow-color.green").add(ComponentType.CHAT, text("<green>Green"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_AQUA = new Translation("setting.value.glow-color.aqua").add(ComponentType.CHAT, text("<aqua>Aqua"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_RED = new Translation("setting.value.glow-color.red").add(ComponentType.CHAT, text("<red>Red"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_LIGHT_PURPLE = new Translation("setting.value.glow-color.light-purple").add(ComponentType.CHAT, text("<light_purple>Light Purple"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_YELLOW = new Translation("setting.value.glow-color.yellow").add(ComponentType.CHAT, text("<yellow>Yellow"));
	public static final Translation SETTING_VALUE_GLOW_COLOR_WHITE = new Translation("setting.value.glow-color.white").add(ComponentType.CHAT, text("<white>White"));

	public static final Translation COMBAT_ACTION_BAR_TIMER = new Translation("combat.display.action-bar.timer").add(ComponentType.CHAT, text("<red>⚔ In Combat <gray>| <white>%opponent% <gray>| <yellow>%timer%"));
	public static final Translation COMBAT_ACTION_BAR_HEALTH = new Translation("combat.display.action-bar.health").add(ComponentType.CHAT, text("<red>⚔ %opponent% <gray>| <red>%health%/%max_health% ❤"));
	public static final Translation COMBAT_ACTION_BAR_BOTH = new Translation("combat.display.action-bar.both").add(ComponentType.CHAT, text("<red>⚔ %opponent% <gray>| <red>%health%/%max_health% ❤ <gray>| <yellow>%timer%"));
	public static final Translation COMBAT_ACTION_BAR_BLOCK = new Translation("combat.display.action-bar.block").add(ComponentType.CHAT, text("<red>⚔ In Combat <gray>| <white>%opponent% <gray>| <yellow>%timer%"));

	public static final Translation COMBAT_BOSS_BAR_TIMER = new Translation("combat.display.boss-bar.timer").add(ComponentType.CHAT, text("<red><bold>⚔ In Combat</bold> <gray>| <white>%opponent% <gray>| <yellow>%timer%"));
	public static final Translation COMBAT_BOSS_BAR_HEALTH = new Translation("combat.display.boss-bar.health").add(ComponentType.CHAT, text("<red><bold>⚔ %opponent%</bold> <gray>| <red>%health%/%max_health% ❤"));
	public static final Translation COMBAT_BOSS_BAR_BOTH = new Translation("combat.display.boss-bar.both").add(ComponentType.CHAT, text("<red><bold>⚔ %opponent%</bold> <gray>| <red>%health%/%max_health% ❤ <gray>| <yellow>%timer%"));
	public static final Translation COMBAT_BOSS_BAR_BLOCK = new Translation("combat.display.boss-bar.block").add(ComponentType.CHAT, text("<red><bold>⚔ In Combat</bold> <gray>| <white>%opponent% <gray>| <yellow>%timer%"));

	public static final Translation NEW_PLAYER_PROTECTION_INFORM_ATTACKER = new Translation("new-player.protection.inform-attacker").add(ComponentType.CHAT, text("<white>%player% <red>is currently protected"));
	public static final Translation NEW_PLAYER_PROTECTION_INFORM_VICTIM = new Translation("new-player.protection.inform-victim").add(ComponentType.CHAT, text("<green>You are protected from player combat for <white>%time_left% <green>seconds"));

	// Leaderboard formatting
	public static final Translation LEADERBOARD_FORMAT_CHAT_ENTRY = new Translation("leaderboards.format.chat.entry").add(ComponentType.CHAT, text("<gold>#%rank% <yellow>%name% <gray>- <white>%score%"));
	public static final Translation LEADERBOARD_FORMAT_HOLOGRAM_ENTRY = new Translation("leaderboards.format.hologram.entry").add(ComponentType.CHAT, text("<gold>#%rank% <yellow>%name% <gray>- <white>%score%"));
	public static final Translation LEADERBOARD_FORMAT_EMPTY = new Translation("leaderboards.format.empty").add(ComponentType.CHAT, text("<gray>No entries found."));

	// Leaderboards per type (chat and hologram)
	public static final Translation LEADERBOARD_KILLS_CHAT = new Translation("leaderboards.kills.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top Kills ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_KILLS_HOLOGRAM = new Translation("leaderboards.kills.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top Kills</bold></gold>").appendNewline(),
			text("%entries%")
	);

	public static final Translation LEADERBOARD_DEATHS_CHAT = new Translation("leaderboards.deaths.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top Deaths ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_DEATHS_HOLOGRAM = new Translation("leaderboards.deaths.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top Deaths</bold></gold>").appendNewline(),
			text("%entries%")
	);

	public static final Translation LEADERBOARD_KILLSTREAK_CHAT = new Translation("leaderboards.killstreak.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top Killstreak ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_KILLSTREAK_HOLOGRAM = new Translation("leaderboards.killstreak.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top Killstreak</bold></gold>").appendNewline(),
			text("%entries%")
	);

	public static final Translation LEADERBOARD_CURRENT_KILLSTREAK_CHAT = new Translation("leaderboards.current_killstreak.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top Current Killstreak ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_CURRENT_KILLSTREAK_HOLOGRAM = new Translation("leaderboards.current_killstreak.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top Current Killstreak</bold></gold>").appendNewline(),
			text("%entries%")
	);

	public static final Translation LEADERBOARD_DEATHSTREAK_CHAT = new Translation("leaderboards.deathstreak.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top Deathstreak ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_DEATHSTREAK_HOLOGRAM = new Translation("leaderboards.deathstreak.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top Deathstreak</bold></gold>").appendNewline(),
			text("%entries%")
	);

	public static final Translation LEADERBOARD_CURRENT_DEATHSTREAK_CHAT = new Translation("leaderboards.current_deathstreak.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top Current Deathstreak ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_CURRENT_DEATHSTREAK_HOLOGRAM = new Translation("leaderboards.current_deathstreak.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top Current Deathstreak</bold></gold>").appendNewline(),
			text("%entries%")
	);

	public static final Translation LEADERBOARD_COMBAT_LOGS_CHAT = new Translation("leaderboards.combat_logs.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top Combat Logs ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_COMBAT_LOGS_HOLOGRAM = new Translation("leaderboards.combat_logs.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top Combat Logs</bold></gold>").appendNewline(),
			text("%entries%")
	);

	public static final Translation LEADERBOARD_TOTEMS_POPPED_CHAT = new Translation("leaderboards.totems_popped.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top Totems Popped ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_TOTEMS_POPPED_HOLOGRAM = new Translation("leaderboards.totems_popped.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top Totems Popped</bold></gold>").appendNewline(),
			text("%entries%")
	);

	public static final Translation LEADERBOARD_TOTEMS_USED_CHAT = new Translation("leaderboards.totems_used.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top Totems Used ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_TOTEMS_USED_HOLOGRAM = new Translation("leaderboards.totems_used.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top Totems Used</bold></gold>").appendNewline(),
			text("%entries%")
	);

	public static final Translation LEADERBOARD_CRYSTAL_KILLS_CHAT = new Translation("leaderboards.crystal_kills.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top Crystal Kills ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_CRYSTAL_KILLS_HOLOGRAM = new Translation("leaderboards.crystal_kills.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top Crystal Kills</bold></gold>").appendNewline(),
			text("%entries%")
	);

	public static final Translation LEADERBOARD_ANCHOR_KILLS_CHAT = new Translation("leaderboards.anchor_kills.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top Anchor Kills ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_ANCHOR_KILLS_HOLOGRAM = new Translation("leaderboards.anchor_kills.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top Anchor Kills</bold></gold>").appendNewline(),
			text("%entries%")
	);

	public static final Translation LEADERBOARD_TNT_KILLS_CHAT = new Translation("leaderboards.tnt_kills.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top TNT Kills ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_TNT_KILLS_HOLOGRAM = new Translation("leaderboards.tnt_kills.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top TNT Kills</bold></gold>").appendNewline(),
			text("%entries%")
	);

	public static final Translation LEADERBOARD_BED_KILLS_CHAT = new Translation("leaderboards.bed_kills.chat").add(ComponentType.CHAT,
			text("<gold><bold>━━━━━ Top Bed Kills ━━━━━</bold></gold>").appendNewline(),
			text("%entries%").appendNewline(),
			text("<gold><bold>━━━━━━━━━━━━━━━━━━━━━━━━━</bold></gold>")
	);
	public static final Translation LEADERBOARD_BED_KILLS_HOLOGRAM = new Translation("leaderboards.bed_kills.hologram").add(ComponentType.CHAT,
			text("<gold><bold>Top Bed Kills</bold></gold>").appendNewline(),
			text("%entries%")
	);

	// Leaderboard admin messages
	public static final Translation LEADERBOARD_ADMIN_SET_SUCCESS = new Translation("leaderboards.admin.set.success").add(ComponentType.CHAT, text("<green>Leaderboard hologram <white>%name%<green> set to <white>%type%<green> at your location."));
	public static final Translation LEADERBOARD_ADMIN_REMOVE_SUCCESS = new Translation("leaderboards.admin.remove.success").add(ComponentType.CHAT, text("<green>Leaderboard hologram <white>%name%<green> has been removed."));
	public static final Translation LEADERBOARD_ADMIN_REMOVE_NOT_FOUND = new Translation("leaderboards.admin.remove.not-found").add(ComponentType.CHAT, text("<red>Leaderboard hologram <white>%name%<red> not found."));
	public static final Translation LEADERBOARD_ADMIN_LIST_HEADER = new Translation("leaderboards.admin.list.header").add(ComponentType.CHAT, text("<yellow><bold>Leaderboard Holograms (<white>%count%<yellow>):</bold></yellow>"));
	public static final Translation LEADERBOARD_ADMIN_LIST_ENTRY = new Translation("leaderboards.admin.list.entry").add(ComponentType.CHAT, text("<gray>- <yellow>%name% <gray>(<white>%type%<gray>) at <white>%world% %x%, %y%, %z%"));
	public static final Translation LEADERBOARD_ADMIN_LIST_EMPTY = new Translation("leaderboards.admin.list.empty").add(ComponentType.CHAT, text("<gray>No leaderboard holograms registered."));
	public static final Translation LEADERBOARD_ADMIN_UPDATE_SUCCESS = new Translation("leaderboards.admin.update.success").add(ComponentType.CHAT, text("<green>Updated leaderboard hologram <white>%name%<green>."));
	public static final Translation LEADERBOARD_ADMIN_UPDATE_ALL = new Translation("leaderboards.admin.update.all").add(ComponentType.CHAT, text("<green>Updated all <white>%count%<green> leaderboard hologram(s)."));
	public static final Translation LEADERBOARD_ADMIN_PLAYER_ONLY = new Translation("leaderboards.admin.player-only").add(ComponentType.CHAT, text("<red>Only players can set leaderboard holograms at their location."));
	public static final Translation LEADERBOARD_UNKNOWN_TYPE = new Translation("leaderboards.unknown-type").add(ComponentType.CHAT, text("<red>Unknown leaderboard type: <white>%type%<red>. Available types: <white>%types%"));
	public static final Translation COMMAND_LEADERBOARD_DESCRIPTION = new Translation("commands.leaderboard.description").add(ComponentType.CHAT, text("Views top statistics leaderboards."));
	public static final Translation COMMAND_LEADERBOARD_ADMIN_DESCRIPTION = new Translation("commands.leaderboard.admin.description").add(ComponentType.CHAT, text("Manages leaderboard holograms."));
	public static final Translation LEADERBOARD_HELP = new Translation("leaderboards.help").add(ComponentType.CHAT,
			text("<yellow><bold>Leaderboard Commands:</bold></yellow>").appendNewline(),
			text("<yellow>/leaderboard <type></yellow> <gray>- View top leaderboard for a statistic").appendNewline(),
			text("<yellow>Available types: <white>%types%")
	);
	public static final Translation LEADERBOARD_ADMIN_HELP = new Translation("leaderboards.admin.help").add(ComponentType.CHAT,
			text("<yellow><bold>Leaderboard Admin Commands:</bold></yellow>").appendNewline(),
			text("<yellow>/leaderboard admin set <name> <type></yellow> <gray>- Create or update a leaderboard hologram").appendNewline(),
			text("<yellow>/leaderboard admin remove <name></yellow> <gray>- Remove a leaderboard hologram").appendNewline(),
			text("<yellow>/leaderboard admin list</yellow> <gray>- List all leaderboard holograms").appendNewline(),
			text("<yellow>/leaderboard admin update [name]</yellow> <gray>- Force immediate hologram refresh")
	);
	public static final Translation LEADERBOARD_TYPE_KILLS = new Translation("leaderboards.type.kills").add(ComponentType.CHAT, text("Kills"));
	public static final Translation LEADERBOARD_TYPE_DEATHS = new Translation("leaderboards.type.deaths").add(ComponentType.CHAT, text("Deaths"));
	public static final Translation LEADERBOARD_TYPE_KILLSTREAK = new Translation("leaderboards.type.killstreak").add(ComponentType.CHAT, text("Killstreak"));
	public static final Translation LEADERBOARD_TYPE_CURRENT_KILLSTREAK = new Translation("leaderboards.type.current_killstreak").add(ComponentType.CHAT, text("Current Killstreak"));
	public static final Translation LEADERBOARD_TYPE_DEATHSTREAK = new Translation("leaderboards.type.deathstreak").add(ComponentType.CHAT, text("Deathstreak"));
	public static final Translation LEADERBOARD_TYPE_CURRENT_DEATHSTREAK = new Translation("leaderboards.type.current_deathstreak").add(ComponentType.CHAT, text("Current Deathstreak"));
	public static final Translation LEADERBOARD_TYPE_COMBAT_LOGS = new Translation("leaderboards.type.combat_logs").add(ComponentType.CHAT, text("Combat Logs"));
	public static final Translation LEADERBOARD_TYPE_TOTEMS_POPPED = new Translation("leaderboards.type.totems_popped").add(ComponentType.CHAT, text("Totems Popped"));
	public static final Translation LEADERBOARD_TYPE_TOTEMS_USED = new Translation("leaderboards.type.totems_used").add(ComponentType.CHAT, text("Totems Used"));
	public static final Translation LEADERBOARD_TYPE_CRYSTAL_KILLS = new Translation("leaderboards.type.crystal_kills").add(ComponentType.CHAT, text("Crystal Kills"));
	public static final Translation LEADERBOARD_TYPE_ANCHOR_KILLS = new Translation("leaderboards.type.anchor_kills").add(ComponentType.CHAT, text("Anchor Kills"));
	public static final Translation LEADERBOARD_TYPE_TNT_KILLS = new Translation("leaderboards.type.tnt_kills").add(ComponentType.CHAT, text("TNT Kills"));
	public static final Translation LEADERBOARD_TYPE_BED_KILLS = new Translation("leaderboards.type.bed_kills").add(ComponentType.CHAT, text("Bed Kills"));
	public static final Translation LEADERBOARD_TYPE_UNKNOWN = new Translation("leaderboards.type.unknown").add(ComponentType.CHAT, text("Unknown"));

	public static Translation getGlowColorTranslation(@Nullable VanillaGlowColor color) {
		if (color == null) {
			return SETTING_VALUE_GLOW_COLOR_DEFAULT;
		}
		return switch (color) {
			case BLACK -> SETTING_VALUE_GLOW_COLOR_BLACK;
			case DARK_BLUE -> SETTING_VALUE_GLOW_COLOR_DARK_BLUE;
			case DARK_GREEN -> SETTING_VALUE_GLOW_COLOR_DARK_GREEN;
			case DARK_AQUA -> SETTING_VALUE_GLOW_COLOR_DARK_AQUA;
			case DARK_RED -> SETTING_VALUE_GLOW_COLOR_DARK_RED;
			case DARK_PURPLE -> SETTING_VALUE_GLOW_COLOR_DARK_PURPLE;
			case GOLD -> SETTING_VALUE_GLOW_COLOR_GOLD;
			case GRAY -> SETTING_VALUE_GLOW_COLOR_GRAY;
			case DARK_GRAY -> SETTING_VALUE_GLOW_COLOR_DARK_GRAY;
			case BLUE -> SETTING_VALUE_GLOW_COLOR_BLUE;
			case GREEN -> SETTING_VALUE_GLOW_COLOR_GREEN;
			case AQUA -> SETTING_VALUE_GLOW_COLOR_AQUA;
			case RED -> SETTING_VALUE_GLOW_COLOR_RED;
			case LIGHT_PURPLE -> SETTING_VALUE_GLOW_COLOR_LIGHT_PURPLE;
			case YELLOW -> SETTING_VALUE_GLOW_COLOR_YELLOW;
			case WHITE -> SETTING_VALUE_GLOW_COLOR_WHITE;
		};
	}


	public static Collection<bet.astral.messenger.v2.translation.Translation> getTranslations(){
		return translations.values();
	}

	public static JsonObject getDefaults(){
		return TranslationGsonHelper.getDefaults(Translations.class, MiniMessage.miniMessage(), GSON);
	}

	public static final class Translation extends bet.astral.messenger.v2.translation.Translation {
		public Translation(String key) {
			super(key);
			translations.put(key, this);
		}

		@Override
		public Translation add(ComponentType componentType, Component component) {
			return (Translation) super.add(componentType, component);
		}

		@Override
		public Translation add(ComponentType componentType, Component... component) {
			return (Translation) super.add(componentType, component);
		}

		@Override
		public Translation add(ComponentType componentType, Component component, Title.Times times) {
			return (Translation) super.add(componentType, component, times);
		}
	}
}
