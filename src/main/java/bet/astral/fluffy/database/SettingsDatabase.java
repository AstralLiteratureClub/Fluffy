package bet.astral.fluffy.database;

import bet.astral.aura.api.color.VanillaGlowColor;
import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.user.CombatUser;
import bet.astral.fluffy.api.setting.Setting;
import org.apache.commons.lang3.EnumUtils;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class SettingsDatabase extends Connect {

    public SettingsDatabase(FluffyCombat fluffyCombat) {
        super(fluffyCombat);
    }

    @Override
    public Connection connect() {
        File file = new File(getFluffy().getDataFolder(), "settings.db");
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
            try (Statement statement = getConnection().createStatement()) {
                statement.execute("""
                        CREATE TABLE IF NOT EXISTS user_settings (
                            uniqueId VARCHAR(36) NOT NULL,
                            settingId VARCHAR(36) NOT NULL,
                            value TEXT NOT NULL,
                            PRIMARY KEY (uniqueId, settingId)
                        )
                        """);
                statement.execute("""
                        CREATE TABLE IF NOT EXISTS user_glow_settings (
                            uniqueId VARCHAR(36) PRIMARY KEY,
                            showLatest INT NOT NULL DEFAULT 1,
                            showTagged INT NOT NULL DEFAULT 1,
                            showRejoined INT NOT NULL DEFAULT 1,
                            latestColor TEXT,
                            taggedColor TEXT,
                            rejoinedColor TEXT
                        )
                        """);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public CompletableFuture<Void> loadIntoUser(CombatUser user) {
        if (user == null || user.getUniqueId() == null) {
            return CompletableFuture.completedFuture(null);
        }
        UUID uniqueId = user.getUniqueId();
        return CompletableFuture.runAsync(() -> loadIntoUserSync(user))
                .exceptionally(exception("Encountered error while loading settings for " + uniqueId));
    }

    public void loadIntoUserSync(@NotNull CombatUser user) {
        UUID uniqueId = user.getUniqueId();
        if (uniqueId == null) {
            return;
        }
        synchronized (this) {
            try {
                if (getConnection() == null || getConnection().isClosed()) {
                    return;
                }
                try (PreparedStatement stmt = getConnection().prepareStatement(
                        "SELECT settingId, value FROM user_settings WHERE uniqueId = ?")) {
                    stmt.setString(1, uniqueId.toString());
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs != null && rs.next()) {
                            String idStr = rs.getString("settingId");
                            String rawValue = rs.getString("value");
                            try {
                                UUID settingId = UUID.fromString(idStr);
                                Setting<?> template = Setting.getById(settingId);
                                if (template != null) {
                                    Setting<?> clone = template.clone();
                                    clone.parse(rawValue);
                                    user.getSettings().putIfAbsent(settingId, clone);
                                }
                            } catch (IllegalArgumentException ignored) {
                            }
                        }
                    }
                }

                try (PreparedStatement stmt = getConnection().prepareStatement(
                        "SELECT showLatest, showTagged, showRejoined, latestColor, taggedColor, rejoinedColor FROM user_glow_settings WHERE uniqueId = ?")) {
                    stmt.setString(1, uniqueId.toString());
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (rs != null && rs.next()) {
                            user.setShowGlowingLatest(rs.getInt("showLatest") != 0);
                            user.setShowGlowingTagged(rs.getInt("showTagged") != 0);
                            user.setShowGlowingTagReLogged(rs.getInt("showRejoined") != 0);

                            String latest = rs.getString("latestColor");
                            String tagged = rs.getString("taggedColor");
                            String rejoined = rs.getString("rejoinedColor");
                            user.setLatestGlowColor(latest != null ? EnumUtils.getEnumIgnoreCase(VanillaGlowColor.class, latest) : null);
                            user.setTaggedGlowColor(tagged != null ? EnumUtils.getEnumIgnoreCase(VanillaGlowColor.class, tagged) : null);
                            user.setRejoinedGlowColor(rejoined != null ? EnumUtils.getEnumIgnoreCase(VanillaGlowColor.class, rejoined) : null);
                        }
                    }
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public CompletableFuture<Void> saveSetting(UUID uniqueId, Setting<?> setting) {
        if (uniqueId == null || setting == null || setting.getUniqueId() == null) {
            return CompletableFuture.completedFuture(null);
        }
        String serialized = setting.serialize();
        UUID settingId = setting.getUniqueId();
        Runnable task = () -> saveSettingSync(uniqueId, settingId, serialized);
        if (FluffyCombat.isStopping) {
            try {
                task.run();
            } catch (Exception e) {
                exception("Encountered error while saving setting " + settingId + " for " + uniqueId).apply(e);
            }
            return CompletableFuture.completedFuture(null);
        }
        return CompletableFuture.runAsync(task)
                .exceptionally(exception("Encountered error while saving setting " + settingId + " for " + uniqueId));
    }

    private void saveSettingSync(UUID uniqueId, UUID settingId, String value) {
        synchronized (this) {
            try {
                if (getConnection() == null || getConnection().isClosed()) {
                    return;
                }
                String sql = "INSERT INTO user_settings (uniqueId, settingId, value) VALUES (?, ?, ?) " +
                        "ON CONFLICT(uniqueId, settingId) DO UPDATE SET value = excluded.value";
                try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
                    stmt.setString(1, uniqueId.toString());
                    stmt.setString(2, settingId.toString());
                    stmt.setString(3, value != null ? value : "");
                    stmt.executeUpdate();
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public CompletableFuture<Void> deleteSettings(UUID uniqueId, Collection<? extends Setting<?>> settings) {
        if (uniqueId == null || settings == null || settings.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        var ids = settings.stream()
                .filter(s -> s != null && s.getUniqueId() != null)
                .map(s -> s.getUniqueId().toString())
                .toList();
        if (ids.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        Runnable task = () -> deleteSettingsSync(uniqueId, ids);
        if (FluffyCombat.isStopping) {
            try {
                task.run();
            } catch (Exception e) {
                exception("Encountered error while deleting settings for " + uniqueId).apply(e);
            }
            return CompletableFuture.completedFuture(null);
        }
        return CompletableFuture.runAsync(task)
                .exceptionally(exception("Encountered error while deleting settings for " + uniqueId));
    }

    private void deleteSettingsSync(UUID uniqueId, Collection<String> settingIds) {
        synchronized (this) {
            try {
                if (getConnection() == null || getConnection().isClosed()) {
                    return;
                }
                try (PreparedStatement stmt = getConnection().prepareStatement(
                        "DELETE FROM user_settings WHERE uniqueId = ? AND settingId = ?")) {
                    for (String settingId : settingIds) {
                        stmt.setString(1, uniqueId.toString());
                        stmt.setString(2, settingId);
                        stmt.addBatch();
                    }
                    stmt.executeBatch();
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public CompletableFuture<Void> saveGlowSettings(CombatUser user) {
        if (user == null || user.getUniqueId() == null) {
            return CompletableFuture.completedFuture(null);
        }
        UUID uniqueId = user.getUniqueId();
        boolean showLatest = user.isShowGlowingLatest();
        boolean showTagged = user.isShowGlowingTagged();
        boolean showRejoined = user.isShowGlowingTagReLogged();
        String latestColor = user.getLatestGlowColor().map(Enum::name).orElse(null);
        String taggedColor = user.getTaggedGlowColor().map(Enum::name).orElse(null);
        String rejoinedColor = user.getRejoinedGlowColor().map(Enum::name).orElse(null);

        Runnable task = () -> saveGlowSettingsSync(uniqueId, showLatest, showTagged, showRejoined, latestColor, taggedColor, rejoinedColor);
        if (FluffyCombat.isStopping) {
            try {
                task.run();
            } catch (Exception e) {
                exception("Encountered error while saving glow settings for " + uniqueId).apply(e);
            }
            return CompletableFuture.completedFuture(null);
        }
        return CompletableFuture.runAsync(task)
                .exceptionally(exception("Encountered error while saving glow settings for " + uniqueId));
    }

    private void saveGlowSettingsSync(UUID uniqueId, boolean showLatest, boolean showTagged, boolean showRejoined,
                                      String latestColor, String taggedColor, String rejoinedColor) {
        synchronized (this) {
            try {
                if (getConnection() == null || getConnection().isClosed()) {
                    return;
                }
                String sql = "INSERT INTO user_glow_settings (uniqueId, showLatest, showTagged, showRejoined, latestColor, taggedColor, rejoinedColor) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                        "ON CONFLICT(uniqueId) DO UPDATE SET " +
                        "showLatest = excluded.showLatest, showTagged = excluded.showTagged, showRejoined = excluded.showRejoined, " +
                        "latestColor = excluded.latestColor, taggedColor = excluded.taggedColor, rejoinedColor = excluded.rejoinedColor";
                try (PreparedStatement stmt = getConnection().prepareStatement(sql)) {
                    stmt.setString(1, uniqueId.toString());
                    stmt.setInt(2, showLatest ? 1 : 0);
                    stmt.setInt(3, showTagged ? 1 : 0);
                    stmt.setInt(4, showRejoined ? 1 : 0);
                    stmt.setString(5, latestColor);
                    stmt.setString(6, taggedColor);
                    stmt.setString(7, rejoinedColor);
                    stmt.executeUpdate();
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }
}
