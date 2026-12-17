package bet.astral.fluffy.api.leaderboard;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.manager.Manager;
import bet.astral.fluffy.messenger.FluffyMessenger;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.component.ComponentType;
import bet.astral.messenger.v2.placeholder.Placeholder;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderList;
import com.google.gson.reflect.TypeToken;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.jetbrains.annotations.Nullable;

import java.io.*;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class LeaderboardManager implements Manager, Listener {
    private final FluffyCombat fluffy;
    @Getter
    private final Map<String, HologramLeaderboard> holograms = new ConcurrentHashMap<>();
    private final File storageFile;
    private ScheduledTask updateTask;

    public LeaderboardManager(FluffyCombat fluffy) {
        this.fluffy = fluffy;
        this.storageFile = new File(fluffy.getDataFolder(), "leaderboards.json");
    }

    @Override
    public void onEnable() {
        load();
        fluffy.getServer().getPluginManager().registerEvents(this, fluffy);
        // Periodic update every 30s (600 ticks)
        updateTask = Bukkit.getAsyncScheduler().runAtFixedRate(fluffy, task -> updateAllHolograms(), 5L, 30L, TimeUnit.SECONDS);
    }

    @Override
    public void onDisable() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        save();
    }

    public synchronized void load() {
        if (!storageFile.exists()) {
            return;
        }
        try (Reader reader = new FileReader(storageFile)) {
            Type type = new TypeToken<Map<String, HologramLeaderboard>>() {}.getType();
            Map<String, HologramLeaderboard> loaded = Translations.GSON.fromJson(reader, type);
            if (loaded != null) {
                holograms.clear();
                holograms.putAll(loaded);
            }
        } catch (Exception e) {
            fluffy.getLogger().warning("Failed to load leaderboards.json: " + e.getMessage());
        }
    }

    public synchronized void save() {
        try {
            if (!storageFile.getParentFile().exists()) {
                storageFile.getParentFile().mkdirs();
            }
            try (Writer writer = new FileWriter(storageFile)) {
                Translations.GSON.toJson(holograms, writer);
            }
        } catch (Exception e) {
            fluffy.getLogger().warning("Failed to save leaderboards.json: " + e.getMessage());
        }
    }

    public @Nullable HologramLeaderboard getHologram(String name) {
        if (name == null) return null;
        return holograms.get(name.toLowerCase(Locale.ROOT));
    }

    public List<String> getHologramNames() {
        return new ArrayList<>(holograms.keySet());
    }

    public HologramLeaderboard createOrUpdateHologram(String name, LeaderboardType type, Location location) {
        String key = name.toLowerCase(Locale.ROOT);
        HologramLeaderboard existing = holograms.get(key);
        if (existing != null) {
            existing.remove(fluffy);
        }
        HologramLeaderboard hologram = new HologramLeaderboard(key, type, location);
        holograms.put(key, hologram);
        save();
        updateHologram(hologram);
        return hologram;
    }

    public boolean removeHologram(String name) {
        if (name == null) return false;
        String key = name.toLowerCase(Locale.ROOT);
        HologramLeaderboard removed = holograms.remove(key);
        if (removed != null) {
            removed.remove(fluffy);
            save();
            return true;
        }
        return false;
    }

    public void updateAllHolograms() {
        if (holograms.isEmpty()) return;
        Map<LeaderboardType, List<HologramLeaderboard>> byType = new HashMap<>();
        for (HologramLeaderboard hl : holograms.values()) {
            byType.computeIfAbsent(hl.getType(), k -> new ArrayList<>()).add(hl);
        }

        for (Map.Entry<LeaderboardType, List<HologramLeaderboard>> entry : byType.entrySet()) {
            LeaderboardType type = entry.getKey();
            List<HologramLeaderboard> targets = entry.getValue();
            renderLeaderboard(type, true).thenAccept(component -> {
                for (HologramLeaderboard hl : targets) {
                    hl.update(fluffy, component);
                }
            });
        }
    }

    public void updateHologram(HologramLeaderboard hologram) {
        renderLeaderboard(hologram.getType(), true).thenAccept(component -> {
            hologram.update(fluffy, component);
        });
    }

    public CompletableFuture<Component> renderLeaderboard(LeaderboardType type, boolean isHologram) {
        return fluffy.getStatisticsDatabase().getLeaderboard(type.getColumn(), 10).thenApply(entries -> {
            FluffyMessenger messenger = fluffy.getMessenger();

            Translations.Translation entryTranslation = isHologram ?
                    Translations.LEADERBOARD_FORMAT_HOLOGRAM_ENTRY :
                    Translations.LEADERBOARD_FORMAT_CHAT_ENTRY;

            Component typeName = messenger.disablePrefixForNextParse().parseComponent(type.getDisplayNameKey(), Locale.US, ComponentType.CHAT);
            if (typeName == null) {
                typeName = Component.text(type.getId());
            }

            Component entriesComponent;
            if (entries == null || entries.isEmpty()) {
                entriesComponent = messenger.disablePrefixForNextParse().parseComponent(Translations.LEADERBOARD_FORMAT_EMPTY, Locale.US, ComponentType.CHAT);
            } else {
                Component combined = Component.empty();
                for (int i = 0; i < entries.size(); i++) {
                    LeaderboardEntry entry = entries.get(i);
                    Component line = messenger.disablePrefixForNextParse().parseComponent(entryTranslation, Locale.US, ComponentType.CHAT,
                            Placeholder.of("rank", String.valueOf(entry.rank())),
                            Placeholder.of("name", entry.name()),
                            Placeholder.of("score", String.valueOf(entry.score())),
                            Placeholder.of("type", typeName)
                    );
                    if (i > 0) {
                        combined = combined.appendNewline();
                    }
                    combined = combined.append(line);
                }
                entriesComponent = combined;
            }

            PlaceholderList placeholders = new PlaceholderList();
            placeholders.add(Placeholder.of("type", typeName));
            placeholders.add(Placeholder.of("entries", entriesComponent));
            placeholders.add(Placeholder.of("leaderboard_entries", entriesComponent));

            for (int i = 1; i <= 10; i++) {
                if (entries != null && i <= entries.size()) {
                    LeaderboardEntry entry = entries.get(i - 1);
                    placeholders.add(Placeholder.of("top_" + i + "_name", entry.name()));
                    placeholders.add(Placeholder.of("top_" + i + "_score", String.valueOf(entry.score())));
                } else {
                    placeholders.add(Placeholder.of("top_" + i + "_name", "---"));
                    placeholders.add(Placeholder.of("top_" + i + "_score", "0"));
                }
            }

            Translations.Translation template = isHologram ? type.getHologramTranslation() : type.getChatTranslation();
            return messenger.disablePrefixForNextParse().parseComponent(template, Locale.US, ComponentType.CHAT, placeholders.toArray(new Placeholder[0]));
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();
        for (HologramLeaderboard hl : holograms.values()) {
            if (hl.getWorldName().equalsIgnoreCase(chunk.getWorld().getName())) {
                int chX = (int) Math.floor(hl.getX()) >> 4;
                int chZ = (int) Math.floor(hl.getZ()) >> 4;
                if (chX == chunk.getX() && chZ == chunk.getZ()) {
                    updateHologram(hl);
                }
            }
        }
    }
}
