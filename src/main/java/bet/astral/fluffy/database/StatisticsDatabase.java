package bet.astral.fluffy.database;

import bet.astral.fluffy.helper.PackedPreparedStatement;
import bet.astral.fluffy.helper.PackedResultSet;
import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.statistic.Account;
import bet.astral.fluffy.statistic.AccountImpl;
import bet.astral.fluffy.statistic.Statistics;

import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import bet.astral.fluffy.leaderboard.LeaderboardEntry;

public class StatisticsDatabase extends Connect {
    private static final Map<String, String> EXPECTED_COLUMNS = new LinkedHashMap<>();

    static {
        EXPECTED_COLUMNS.put("kills", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("killsAnchor", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("killsCrystal", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("killsTNT", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("killsBed", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("deaths", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("deathsAnchor", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("deathsCrystal", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("deathsTNT", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("deathsBed", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("killstreak", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("highestKillstreak", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("deathstreak", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("highestDeathstreak", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("combatLogStreak", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("combatLogs", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("killsTotem", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("killstreakTotem", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("highestKillstreakTotem", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("deathsTotem", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("deathstreakTotem", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("highestDeathstreakTotem", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("streakKillsGlobal", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("streakDeathsGlobal", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("streakKillsAnchor", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("streakDeathsAnchor", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("streakKillsCrystal", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("streakDeathsCrystal", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("streakKillsTNT", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("streakDeathsTNT", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("streakKillsBed", "INT DEFAULT 0");
        EXPECTED_COLUMNS.put("streakDeathsBed", "INT DEFAULT 0");
    }

    public StatisticsDatabase(FluffyCombat fluffyCombat) {
        super(fluffyCombat);
    }

    @Override
    public Connection connect() {
        File file = new File(getFluffy().getDataFolder(), "users.db");
        if (!file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }

        try {
            Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA journal_mode=WAL;");
                statement.execute("PRAGMA busy_timeout=5000;");
            }
            return connection;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void onEnable() {
        synchronized (this) {
            try {
                StringBuilder createSql = new StringBuilder("CREATE TABLE IF NOT EXISTS stats (uniqueId VARCHAR(36) PRIMARY KEY");
                for (Map.Entry<String, String> col : EXPECTED_COLUMNS.entrySet()) {
                    createSql.append(", ").append(col.getKey()).append(" ").append(col.getValue());
                }
                createSql.append(")");

                try (PreparedStatement statement = getConnection().prepareStatement(createSql.toString())) {
                    statement.execute();
                }

                try (Statement statement = getConnection().createStatement()) {
                    statement.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_stats_uniqueId ON stats(uniqueId)");
                }

                // Check and migrate existing tables to add any missing columns
                Set<String> existingColumns = new HashSet<>();
                try (Statement infoStatement = getConnection().createStatement();
                     ResultSet rs = infoStatement.executeQuery("PRAGMA table_info(stats)")) {
                    while (rs != null && rs.next()) {
                        existingColumns.add(rs.getString("name").toLowerCase());
                    }
                }

                for (Map.Entry<String, String> col : EXPECTED_COLUMNS.entrySet()) {
                    if (!existingColumns.contains(col.getKey().toLowerCase())) {
                        try (Statement alterStatement = getConnection().createStatement()) {
                            alterStatement.execute("ALTER TABLE stats ADD COLUMN " + col.getKey() + " " + col.getValue());
                        }
                    }
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public CompletableFuture<Void> save(Account account){
        if (account == null || account.getId() == null) {
            return CompletableFuture.completedFuture(null);
        }
        return CompletableFuture.runAsync(()->{
            synchronized (this) {
                try {
                    String sql = "INSERT INTO stats (" +
                            "uniqueId, kills, killsAnchor, killsCrystal, killsTNT, killsBed, " +
                            "deaths, deathsAnchor, deathsCrystal, deathsTNT, deathsBed, " +
                            "killstreak, highestKillstreak, deathstreak, highestDeathstreak, " +
                            "combatLogStreak, combatLogs, killsTotem, killstreakTotem, highestKillstreakTotem, " +
                            "deathsTotem, deathstreakTotem, highestDeathstreakTotem, " +
                            "streakKillsGlobal, streakDeathsGlobal, streakKillsAnchor, streakDeathsAnchor, " +
                            "streakKillsCrystal, streakDeathsCrystal, streakKillsTNT, streakDeathsTNT, " +
                            "streakKillsBed, streakDeathsBed) VALUES (" +
                            "?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                            "ON CONFLICT(uniqueId) DO UPDATE SET " +
                            "kills=excluded.kills, killsAnchor=excluded.killsAnchor, killsCrystal=excluded.killsCrystal, killsTNT=excluded.killsTNT, killsBed=excluded.killsBed, " +
                            "deaths=excluded.deaths, deathsAnchor=excluded.deathsAnchor, deathsCrystal=excluded.deathsCrystal, deathsTNT=excluded.deathsTNT, deathsBed=excluded.deathsBed, " +
                            "killstreak=excluded.killstreak, highestKillstreak=excluded.highestKillstreak, deathstreak=excluded.deathstreak, highestDeathstreak=excluded.highestDeathstreak, " +
                            "combatLogStreak=excluded.combatLogStreak, combatLogs=excluded.combatLogs, killsTotem=excluded.killsTotem, killstreakTotem=excluded.killstreakTotem, highestKillstreakTotem=excluded.highestKillstreakTotem, " +
                            "deathsTotem=excluded.deathsTotem, deathstreakTotem=excluded.deathstreakTotem, highestDeathstreakTotem=excluded.highestDeathstreakTotem, " +
                            "streakKillsGlobal=excluded.streakKillsGlobal, streakDeathsGlobal=excluded.streakDeathsGlobal, streakKillsAnchor=excluded.streakKillsAnchor, streakDeathsAnchor=excluded.streakDeathsAnchor, " +
                            "streakKillsCrystal=excluded.streakKillsCrystal, streakDeathsCrystal=excluded.streakDeathsCrystal, streakKillsTNT=excluded.streakKillsTNT, streakDeathsTNT=excluded.streakDeathsTNT, " +
                            "streakKillsBed=excluded.streakKillsBed, streakDeathsBed=excluded.streakDeathsBed";

                    try (PackedPreparedStatement insertStatement = new PackedPreparedStatement(getConnection().prepareStatement(sql))) {
                        insertStatement.setUUID(1, account.getId());
                        insertStatement.setInt(2, account.getStatistic(Statistics.KILLS_GLOBAL));
                        insertStatement.setInt(3, account.getStatistic(Statistics.KILLS_ANCHOR));
                        insertStatement.setInt(4, account.getStatistic(Statistics.KILLS_CRYSTAL));
                        insertStatement.setInt(5, account.getStatistic(Statistics.KILLS_TNT));
                        insertStatement.setInt(6, account.getStatistic(Statistics.KILLS_BED));
                        insertStatement.setInt(7, account.getStatistic(Statistics.DEATHS_GLOBAL));
                        insertStatement.setInt(8, account.getStatistic(Statistics.DEATHS_ANCHOR));
                        insertStatement.setInt(9, account.getStatistic(Statistics.DEATHS_CRYSTAL));
                        insertStatement.setInt(10, account.getStatistic(Statistics.DEATHS_TNT));
                        insertStatement.setInt(11, account.getStatistic(Statistics.DEATHS_BED));
                        insertStatement.setInt(12, account.getStatistic(Statistics.STREAK_KILLS));
                        insertStatement.setInt(13, account.getStatistic(Statistics.STREAK_KILLS_HIGHEST));
                        insertStatement.setInt(14, account.getStatistic(Statistics.STREAK_DEATHS));
                        insertStatement.setInt(15, account.getStatistic(Statistics.STREAK_DEATHS_HIGHEST));
                        insertStatement.setInt(16, account.getStatistic(Statistics.STREAK_COMBAT_LOGS));
                        insertStatement.setInt(17, account.getStatistic(Statistics.COMBAT_LOGS));
                        insertStatement.setInt(18, account.getStatistic(Statistics.KILLS_TOTEM));
                        insertStatement.setInt(19, account.getStatistic(Statistics.STREAK_KILLS_TOTEM));
                        insertStatement.setInt(20, account.getStatistic(Statistics.STREAK_KILLS_TOTEM_HIGHEST));
                        insertStatement.setInt(21, account.getStatistic(Statistics.DEATHS_TOTEM));
                        insertStatement.setInt(22, account.getStatistic(Statistics.STREAK_DEATHS_TOTEM));
                        insertStatement.setInt(23, account.getStatistic(Statistics.STREAK_DEATHS_TOTEM_HIGHEST));
                        insertStatement.setInt(24, account.getStatistic(Statistics.STREAK_KILLS_GLOBAL));
                        insertStatement.setInt(25, account.getStatistic(Statistics.STREAK_DEATHS_GLOBAL));
                        insertStatement.setInt(26, account.getStatistic(Statistics.STREAK_KILLS_ANCHOR));
                        insertStatement.setInt(27, account.getStatistic(Statistics.STREAK_DEATHS_ANCHOR));
                        insertStatement.setInt(28, account.getStatistic(Statistics.STREAK_KILLS_CRYSTAL));
                        insertStatement.setInt(29, account.getStatistic(Statistics.STREAK_DEATHS_CRYSTAL));
                        insertStatement.setInt(30, account.getStatistic(Statistics.STREAK_KILLS_TNT));
                        insertStatement.setInt(31, account.getStatistic(Statistics.STREAK_DEATHS_TNT));
                        insertStatement.setInt(32, account.getStatistic(Statistics.STREAK_KILLS_BED));
                        insertStatement.setInt(33, account.getStatistic(Statistics.STREAK_DEATHS_BED));
                        insertStatement.executeUpdate();
                    }
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }
        }).exceptionally(exception("Encountered error while trying to save user of " + account.getId()));
    }

    public CompletableFuture<Account> load(UUID uniqueId){
        if (uniqueId == null) {
            return CompletableFuture.completedFuture(null);
        }
        return CompletableFuture.supplyAsync(()->{
            synchronized (this) {
                try {
                    Account account = new AccountImpl(getFluffy(), uniqueId);
                    try (PackedPreparedStatement getStatement = new PackedPreparedStatement(
                            getConnection().prepareStatement("SELECT * FROM stats WHERE uniqueId = ?"))) {
                        getStatement.setUUID(1, uniqueId);
                        try (ResultSet resultSet = getStatement.executeQuery()) {
                            PackedResultSet packedSet = new PackedResultSet(resultSet);
                            if (resultSet != null && resultSet.next()){
                                account.set(Statistics.KILLS_GLOBAL, packedSet.getInt("kills"));
                                account.set(Statistics.KILLS_ANCHOR, packedSet.getInt("killsAnchor"));
                                account.set(Statistics.KILLS_CRYSTAL, packedSet.getInt("killsCrystal"));
                                account.set(Statistics.KILLS_TNT, packedSet.getInt("killsTNT"));
                                account.set(Statistics.KILLS_BED, packedSet.getInt("killsBed"));
                                account.set(Statistics.DEATHS_GLOBAL, packedSet.getInt("deaths"));
                                account.set(Statistics.DEATHS_ANCHOR, packedSet.getInt("deathsAnchor"));
                                account.set(Statistics.DEATHS_CRYSTAL, packedSet.getInt("deathsCrystal"));
                                account.set(Statistics.DEATHS_TNT, packedSet.getInt("deathsTNT"));
                                account.set(Statistics.DEATHS_BED, packedSet.getInt("deathsBed"));
                                account.set(Statistics.STREAK_KILLS, packedSet.getInt("killstreak"));
                                account.set(Statistics.STREAK_KILLS_HIGHEST, packedSet.getInt("highestKillstreak"));
                                account.set(Statistics.STREAK_DEATHS, packedSet.getInt("deathstreak"));
                                account.set(Statistics.STREAK_DEATHS_HIGHEST, packedSet.getInt("highestDeathstreak"));
                                account.set(Statistics.STREAK_COMBAT_LOGS, packedSet.getInt("combatLogStreak"));
                                account.set(Statistics.COMBAT_LOGS, packedSet.getInt("combatLogs"));
                                account.set(Statistics.KILLS_TOTEM, packedSet.getInt("killsTotem"));
                                account.set(Statistics.STREAK_KILLS_TOTEM, packedSet.getInt("killstreakTotem"));
                                account.set(Statistics.STREAK_KILLS_TOTEM_HIGHEST, packedSet.getInt("highestKillstreakTotem"));
                                account.set(Statistics.DEATHS_TOTEM, packedSet.getInt("deathsTotem"));
                                account.set(Statistics.STREAK_DEATHS_TOTEM, packedSet.getInt("deathstreakTotem"));
                                account.set(Statistics.STREAK_DEATHS_TOTEM_HIGHEST, packedSet.getInt("highestDeathstreakTotem"));
                                account.set(Statistics.STREAK_KILLS_GLOBAL, packedSet.getInt("streakKillsGlobal"));
                                account.set(Statistics.STREAK_DEATHS_GLOBAL, packedSet.getInt("streakDeathsGlobal"));
                                account.set(Statistics.STREAK_KILLS_ANCHOR, packedSet.getInt("streakKillsAnchor"));
                                account.set(Statistics.STREAK_DEATHS_ANCHOR, packedSet.getInt("streakDeathsAnchor"));
                                account.set(Statistics.STREAK_KILLS_CRYSTAL, packedSet.getInt("streakKillsCrystal"));
                                account.set(Statistics.STREAK_DEATHS_CRYSTAL, packedSet.getInt("streakDeathsCrystal"));
                                account.set(Statistics.STREAK_KILLS_TNT, packedSet.getInt("streakKillsTNT"));
                                account.set(Statistics.STREAK_DEATHS_TNT, packedSet.getInt("streakDeathsTNT"));
                                account.set(Statistics.STREAK_KILLS_BED, packedSet.getInt("streakKillsBed"));
                                account.set(Statistics.STREAK_DEATHS_BED, packedSet.getInt("streakDeathsBed"));
                            }
                        }
                    }

                    return account;
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }
        }).exceptionally(exception("Encountered error while trying to get stats of " + uniqueId));
    }

    public CompletableFuture<List<LeaderboardEntry>> getLeaderboard(String columnName, int limit) {
        if (!EXPECTED_COLUMNS.containsKey(columnName)) {
            return CompletableFuture.completedFuture(Collections.emptyList());
        }
        return CompletableFuture.supplyAsync(() -> {
            synchronized (this) {
                List<LeaderboardEntry> entries = new ArrayList<>();
                String sql = "SELECT uniqueId, " + columnName + " FROM stats WHERE " + columnName + " > 0 ORDER BY " + columnName + " DESC LIMIT " + limit;
                try (Statement statement = getConnection().createStatement();
                     ResultSet rs = statement.executeQuery(sql)) {
                    int rank = 1;
                    while (rs != null && rs.next()) {
                        String uuidStr = rs.getString("uniqueId");
                        UUID uuid;
                        try {
                            uuid = UUID.fromString(uuidStr);
                        } catch (Exception e) {
                            continue;
                        }
                        int score = rs.getInt(columnName);
                        org.bukkit.OfflinePlayer offlinePlayer = org.bukkit.Bukkit.getOfflinePlayer(uuid);
                        String name = offlinePlayer.getName();
                        if (name == null || name.isBlank()) {
                            name = uuid.toString().substring(0, 8);
                        }
                        entries.add(new LeaderboardEntry(uuid, name, score, rank++));
                    }
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
                return entries;
            }
        }).exceptionally(e -> {
            getFluffy().getLogger().warning("Failed to query leaderboard for " + columnName + ": " + e.getMessage());
            return Collections.emptyList();
        });
    }
}
