package bet.astral.fluffy.database;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.database.cache.CombatLog;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.sql.*;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class SQLiteCombatLogDatabase extends Connect implements ICombatLogDatabase{
    public SQLiteCombatLogDatabase(FluffyCombat fluffyCombat) {
        super(fluffyCombat);
    }

    @Override
    public Connection connect() {
        File file = new File(getFluffy().getDataFolder(), "combatlog.db");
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
        try {
            PreparedStatement statement = getConnection().prepareStatement("CREATE TABLE IF NOT EXISTS combatlog (uniqueId VARCHAR(36), date BIGINT, wasKilled BOOL DEFAULT false, killer VARCHAR(36))");
            statement.execute();
            statement.close();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public CompletableFuture<@Nullable CombatLog> getLog(UUID uniqueId){
        CompletableFuture<CombatLog> result = CompletableFuture.supplyAsync(()->{
            synchronized (this) {
                try {
                    if (getConnection() == null || getConnection().isClosed()) {
                        return null;
                    }
                    PreparedStatement statement = getConnection().prepareStatement("SELECT * FROM combatlog WHERE uniqueId = ?");
                    statement.setString(1, uniqueId.toString());
                    ResultSet resultSet = statement.executeQuery();
                    if (resultSet == null || !resultSet.next()) {
                        if (resultSet != null){
                            resultSet.close();
                        }
                        statement.close();

                        delete(uniqueId);
                        return null;
                    }

                    long date = resultSet.getLong("date");
                    String killer = resultSet.getString("killer");
                    UUID killerUUID = killer != null ? UUID.fromString(killer) : null;
                    boolean killed = resultSet.getBoolean("wasKilled");

                    CombatLog combatLog = new CombatLog(uniqueId, Date.from(Instant.ofEpochMilli(date)), killerUUID, killed);

                    resultSet.close();
                    statement.close();

                    delete(uniqueId);
                    return combatLog;
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }
        });
        return result.exceptionally(exception("Encountered error while trying to get combat log of "+ uniqueId.toString()));
    }

    public synchronized void delete(UUID uniqueId) throws SQLException {
        if (getConnection() == null || getConnection().isClosed()) {
            return;
        }
        PreparedStatement statement = getConnection().prepareStatement("DELETE FROM combatlog WHERE uniqueId = ?");
        statement.setString(1, uniqueId.toString());
        statement.executeUpdate();

        statement.close();
    }

    private synchronized void saveSync(UUID uniqueId) {
        try {
            if (getConnection() == null || getConnection().isClosed()) {
                return;
            }
            delete(uniqueId);

            PreparedStatement statement = getConnection().prepareStatement("INSERT INTO combatlog (uniqueId, date) VALUES (?, ?)");
            statement.setString(1, uniqueId.toString());
            statement.setLong(2, System.currentTimeMillis());
            statement.executeUpdate();
            statement.close();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void save(UUID uniqueId){
        if (FluffyCombat.isStopping) {
            try {
                saveSync(uniqueId);
            } catch (Exception e) {
                exception("Encountered an exception while trying to save "+uniqueId +" combat log!").apply(e);
            }
            return;
        }
        CompletableFuture.runAsync(() -> saveSync(uniqueId))
                .exceptionally(exception("Encountered an exception while trying to save "+uniqueId +" combat log!"));
    }

    private synchronized void updateSync(UUID uniqueId, UUID killer) {
        try {
            if (getConnection() == null || getConnection().isClosed()) {
                return;
            }
            if (killer != null) {
                PreparedStatement statement = getConnection().prepareStatement("UPDATE combatlog SET killer = ?, wasKilled = ? WHERE uniqueId = ?");
                statement.setString(1, killer.toString());
                statement.setBoolean(2, true);
                statement.setString(3, uniqueId.toString());

                statement.executeUpdate();
                statement.close();
            } else {
                PreparedStatement statement = getConnection().prepareStatement("UPDATE combatlog SET wasKilled = ? WHERE uniqueId = ?");
                statement.setBoolean(1, true);
                statement.setString(2, uniqueId.toString());

                statement.executeUpdate();
                statement.close();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void update(UUID uniqueId, UUID killer){
        if (FluffyCombat.isStopping) {
            try {
                updateSync(uniqueId, killer);
            } catch (Exception e) {
                exception("Encountered an exception while trying to save "+uniqueId +" combat log killer " + killer+"!").apply(e);
            }
            return;
        }
        CompletableFuture.runAsync(() -> updateSync(uniqueId, killer))
                .exceptionally(exception("Encountered an exception while trying to save "+uniqueId +" combat log killer " + killer+"!"));
    }

}
