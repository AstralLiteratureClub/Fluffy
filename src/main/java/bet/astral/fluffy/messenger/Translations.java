package bet.astral.fluffy.messenger;

import bet.astral.messenger.v2.component.ComponentType;
import bet.astral.messenger.v2.translation.TranslationKey;
import bet.astral.messenger.v2.translation.serializer.gson.TranslationGsonHelper;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;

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
	public static final Translation LISTENER_COOLDOWN_ENDER_PEARL = new Translation("listener.cooldown.minecraft:enderpearl").add(ComponentType.CHAT, text("<yellow>You're on cooldown with <light_purple>Ender Pearl<yellow> for <white>%time% seconds<yellow>."));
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

	public static final Translation SETTING_ACTION_BAR_PAGE = new Translation("setting.action-bar.page").add(ComponentType.CHAT, text("Action Bar Settings"));
	public static final Translation SETTING_ACTION_BAR_ENABLED = new Translation("setting.action-bar.enabled").add(ComponentType.CHAT, text("Action Bar Enabled"));
	public static final Translation SETTING_ACTION_BAR_TYPE = new Translation("setting.action-bar.type").add(ComponentType.CHAT, text("Action Bar Type: %design%"));
	public static final Translation SETTING_ACTION_BAR_HEALTH_MODE = new Translation("setting.action-bar.health-design").add(ComponentType.CHAT, text("Health Design: %design%"));
	public static final Translation SETTING_ACTION_BAR_TIMER_MODE = new Translation("setting.action-bar.timer-design").add(ComponentType.CHAT, text("Timer Design: %design%"));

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
