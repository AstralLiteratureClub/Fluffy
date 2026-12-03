package bet.astral.fluffy.api.leaderboard;

import bet.astral.fluffy.FluffyCombat;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@Getter
@Setter
public class HologramLeaderboard {
    private final String name;
    private LeaderboardType type;
    private String worldName;
    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;
    private @Nullable UUID entityId;

    public HologramLeaderboard(@NotNull String name, @NotNull LeaderboardType type, @NotNull Location location) {
        this.name = name;
        this.type = type;
        this.worldName = location.getWorld() != null ? location.getWorld().getName() : "world";
        this.x = location.getX();
        this.y = location.getY();
        this.z = location.getZ();
        this.yaw = location.getYaw();
        this.pitch = location.getPitch();
    }

    public HologramLeaderboard(String name, LeaderboardType type, String worldName, double x, double y, double z, float yaw, float pitch, @Nullable UUID entityId) {
        this.name = name;
        this.type = type;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.entityId = entityId;
    }

    public @Nullable Location getLocation() {
        World world = Bukkit.getWorld(worldName);
        if (world == null) return null;
        return new Location(world, x, y, z, yaw, pitch);
    }

    public void update(FluffyCombat fluffy, Component text) {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return;
        }

        Location loc = new Location(world, x, y, z, yaw, pitch);
        if (!Bukkit.isOwnedByCurrentRegion(loc)) {
            Bukkit.getRegionScheduler().execute(fluffy, loc, () -> update(fluffy, text));
            return;
        }
        if (!loc.isChunkLoaded()) {
            return;
        }

        TextDisplay display = null;
        if (entityId != null) {
            Entity entity = world.getEntity(entityId);
            if (entity instanceof TextDisplay td && entity.isValid() && !entity.isDead()) {
                display = td;
            }
        }

        NamespacedKey tagKey = new NamespacedKey(fluffy, "leaderboard");

        if (display == null) {
            // Find existing TextDisplay by tag within a small radius
            for (Entity nearby : world.getNearbyEntities(loc, 3.0, 3.0, 3.0)) {
                if (nearby instanceof TextDisplay td) {
                    String tag = td.getPersistentDataContainer().get(tagKey, PersistentDataType.STRING);
                    if (name.equalsIgnoreCase(tag)) {
                        display = td;
                        entityId = display.getUniqueId();
                        break;
                    }
                }
            }
        }

        if (display == null) {
            // Spawn a new TextDisplay
            display = world.spawn(loc, TextDisplay.class, td -> {
                td.setBillboard(Display.Billboard.CENTER);
                td.setDefaultBackground(true);
                td.setShadowed(true);
                td.setAlignment(TextDisplay.TextAlignment.CENTER);
                td.setPersistent(true);
                td.getPersistentDataContainer().set(tagKey, PersistentDataType.STRING, name);
            });
            entityId = display.getUniqueId();
        }

        display.text(text);
    }

    public void remove(FluffyCombat fluffy) {
        World world = Bukkit.getWorld(worldName);
        if (world == null) return;

        Location loc = new Location(world, x, y, z);
        if (!Bukkit.isOwnedByCurrentRegion(loc)) {
            Bukkit.getRegionScheduler().execute(fluffy, loc, () -> remove(fluffy));
            return;
        }

        if (entityId != null) {
            Entity entity = world.getEntity(entityId);
            if (entity != null) {
                entity.remove();
            }
        }

        if (loc.isChunkLoaded()) {
            NamespacedKey tagKey = new NamespacedKey(fluffy, "leaderboard");
            for (Entity nearby : world.getNearbyEntities(loc, 3.0, 3.0, 3.0)) {
                if (nearby instanceof TextDisplay td) {
                    String tag = td.getPersistentDataContainer().get(tagKey, PersistentDataType.STRING);
                    if (name.equalsIgnoreCase(tag)) {
                        td.remove();
                    }
                }
            }
        }
    }
}
