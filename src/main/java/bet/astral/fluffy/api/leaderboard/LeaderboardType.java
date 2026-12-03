package bet.astral.fluffy.api.leaderboard;

import bet.astral.fluffy.api.statistic.Statistic;
import bet.astral.fluffy.api.statistic.Statistics;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.*;

@Getter
public enum LeaderboardType {
    KILLS("kills", "kills", "Kills", Statistics.KILLS_GLOBAL),
    DEATHS("deaths", "deaths", "Deaths", Statistics.DEATHS_GLOBAL),
    KILLSTREAK("killstreak", "highestKillstreak", "Killstreak", Statistics.STREAK_KILLS_HIGHEST, "streak", "highest_killstreak", "kill_streak"),
    CURRENT_KILLSTREAK("current_killstreak", "killstreak", "Current Killstreak", Statistics.STREAK_KILLS, "current_streak", "cstreak"),
    DEATHSTREAK("deathstreak", "highestDeathstreak", "Deathstreak", Statistics.STREAK_DEATHS_HIGHEST, "highest_deathstreak", "death_streak"),
    CURRENT_DEATHSTREAK("current_deathstreak", "deathstreak", "Current Deathstreak", Statistics.STREAK_DEATHS, "current_death_streak"),
    COMBAT_LOGS("combat_logs", "combatLogs", "Combat Logs", Statistics.COMBAT_LOGS, "combatlogs", "cl", "logs"),
    TOTEMS_POPPED("totems_popped", "killsTotem", "Totems Popped", Statistics.KILLS_TOTEM, "totem_kills", "kills_totem", "totems"),
    TOTEMS_USED("totems_used", "deathsTotem", "Totems Used", Statistics.DEATHS_TOTEM, "totem_deaths", "deaths_totem"),
    CRYSTAL_KILLS("crystal_kills", "killsCrystal", "Crystal Kills", Statistics.KILLS_CRYSTAL, "crystals", "kills_crystal"),
    ANCHOR_KILLS("anchor_kills", "killsAnchor", "Anchor Kills", Statistics.KILLS_ANCHOR, "anchors", "kills_anchor"),
    TNT_KILLS("tnt_kills", "killsTNT", "TNT Kills", Statistics.KILLS_TNT, "tnt", "kills_tnt"),
    BED_KILLS("bed_kills", "killsBed", "Bed Kills", Statistics.KILLS_BED, "beds", "kills_bed");

    private final String id;
    private final String column;
    private final String displayName;
    private final Statistic statistic;
    private final Set<String> aliases;

    LeaderboardType(String id, String column, String displayName, Statistic statistic, String... aliases) {
        this.id = id;
        this.column = column;
        this.displayName = displayName;
        this.statistic = statistic;
        this.aliases = new HashSet<>(Arrays.asList(aliases));
        this.aliases.add(id);
    }

    @Nullable
    public static LeaderboardType parse(String name) {
        if (name == null) return null;
        String clean = name.trim().toLowerCase(Locale.ROOT).replace("-", "_");
        for (LeaderboardType type : values()) {
            if (type.id.equals(clean) || type.name().toLowerCase(Locale.ROOT).equals(clean) || type.aliases.contains(clean)) {
                return type;
            }
        }
        return null;
    }

    public bet.astral.fluffy.messenger.Translations.Translation getChatTranslation() {
        return switch (this) {
            case KILLS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_KILLS_CHAT;
            case DEATHS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_DEATHS_CHAT;
            case KILLSTREAK -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_KILLSTREAK_CHAT;
            case CURRENT_KILLSTREAK -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_CURRENT_KILLSTREAK_CHAT;
            case DEATHSTREAK -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_DEATHSTREAK_CHAT;
            case CURRENT_DEATHSTREAK -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_CURRENT_DEATHSTREAK_CHAT;
            case COMBAT_LOGS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_COMBAT_LOGS_CHAT;
            case TOTEMS_POPPED -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_TOTEMS_POPPED_CHAT;
            case TOTEMS_USED -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_TOTEMS_USED_CHAT;
            case CRYSTAL_KILLS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_CRYSTAL_KILLS_CHAT;
            case ANCHOR_KILLS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_ANCHOR_KILLS_CHAT;
            case TNT_KILLS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_TNT_KILLS_CHAT;
            case BED_KILLS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_BED_KILLS_CHAT;
        };
    }

    public bet.astral.fluffy.messenger.Translations.Translation getHologramTranslation() {
        return switch (this) {
            case KILLS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_KILLS_HOLOGRAM;
            case DEATHS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_DEATHS_HOLOGRAM;
            case KILLSTREAK -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_KILLSTREAK_HOLOGRAM;
            case CURRENT_KILLSTREAK -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_CURRENT_KILLSTREAK_HOLOGRAM;
            case DEATHSTREAK -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_DEATHSTREAK_HOLOGRAM;
            case CURRENT_DEATHSTREAK -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_CURRENT_DEATHSTREAK_HOLOGRAM;
            case COMBAT_LOGS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_COMBAT_LOGS_HOLOGRAM;
            case TOTEMS_POPPED -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_TOTEMS_POPPED_HOLOGRAM;
            case TOTEMS_USED -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_TOTEMS_USED_HOLOGRAM;
            case CRYSTAL_KILLS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_CRYSTAL_KILLS_HOLOGRAM;
            case ANCHOR_KILLS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_ANCHOR_KILLS_HOLOGRAM;
            case TNT_KILLS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_TNT_KILLS_HOLOGRAM;
            case BED_KILLS -> bet.astral.fluffy.messenger.Translations.LEADERBOARD_BED_KILLS_HOLOGRAM;
        };
    }

    public static List<String> getSuggestions() {
        List<String> list = new ArrayList<>();
        for (LeaderboardType type : values()) {
            list.add(type.id);
        }
        return list;
    }
}
