package bet.astral.fluffy.manager;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.tag.BlockCombatTag;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import bet.astral.fluffy.api.combat.user.BlockCombatUser;
import bet.astral.fluffy.api.combat.user.CombatUser;
import bet.astral.fluffy.api.events.CombatEnterEvent;
import bet.astral.fluffy.api.events.CombatTagEndEvent;
import bet.astral.fluffy.api.events.player.PlayerCombatFullEndEvent;
import bet.astral.fluffy.api.setting.Setting;
import bet.astral.fluffy.api.setting.actionbar.ActionBarBarMode;
import bet.astral.fluffy.api.setting.actionbar.ActionBarMode;
import bet.astral.fluffy.api.setting.actionbar.HealthDesign;
import bet.astral.fluffy.api.setting.actionbar.TimerDesign;
import bet.astral.fluffy.api.setting.bossbar.BossBarColorSetting;
import bet.astral.fluffy.api.setting.bossbar.BossBarMode;
import bet.astral.fluffy.api.setting.bossbar.BossBarOverlaySetting;
import bet.astral.fluffy.api.setting.bossbar.BossBarProgressMode;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.messenger.FluffyMessenger;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.component.ComponentType;
import bet.astral.messenger.v2.info.MessageInfoBuilder;
import bet.astral.messenger.v2.placeholder.Placeholder;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderList;
import bet.astral.messenger.v2.translation.TranslationKey;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class CombatDisplayManager implements Manager, Listener {
    private final FluffyCombat fluffy;
    private final Map<UUID, Map<String, BossBar>> activeBossBars = new ConcurrentHashMap<>();
    private final Set<UUID> activeActionBars = ConcurrentHashMap.newKeySet();
    private final Map<UUID, HealthSnapshot> healthCache = new ConcurrentHashMap<>();
    private final Map<Integer, Material> blockMaterialCache = new ConcurrentHashMap<>();
    private final AtomicLong tickCounter = new AtomicLong(0);

    private volatile ScheduledTask updateTask;
    private volatile int scheduledInterval = -1;

    private record HealthSnapshot(double health, double maxHealth) {
    }

    private record TagSnapshot(
            @NotNull String key,
            boolean isBlockTag,
            @NotNull String opponentName,
            boolean hasOpponentHealth,
            double opponentHealth,
            double opponentMaxHealth,
            int ticksLeft
    ) {
    }

    public CombatDisplayManager(@NotNull FluffyCombat fluffy) {
        this.fluffy = fluffy;
    }

    @Override
    public void onEnable() {
        scheduleTask();
    }

    @Override
    public void onDisable() {
        cancelTask();
        for (Map.Entry<UUID, Map<String, BossBar>> entry : activeBossBars.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null && player.isOnline()) {
                for (BossBar bar : entry.getValue().values()) {
                    player.hideBossBar(bar);
                }
            }
        }
        activeBossBars.clear();

        for (UUID uuid : activeActionBars) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                player.sendActionBar(Component.empty());
            }
        }
        activeActionBars.clear();
        healthCache.clear();
        blockMaterialCache.clear();
    }

    public synchronized void onConfigReload() {
        CombatConfig config = fluffy.getCombatConfig();
        if (config == null) {
            return;
        }
        int desiredInterval = Math.max(1, config.getCombatDisplayUpdateIntervalTicks());
        if (updateTask == null || updateTask.isCancelled() || scheduledInterval != desiredInterval) {
            scheduleTask();
        }
        refreshAll();
    }

    private synchronized void scheduleTask() {
        cancelTask();
        if (FluffyCombat.emergencyStop || FluffyCombat.isStopping) {
            return;
        }
        CombatConfig config = fluffy.getCombatConfig();
        int interval = config != null ? Math.max(1, config.getCombatDisplayUpdateIntervalTicks()) : 2;
        scheduledInterval = interval;
        updateTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(fluffy, task -> {
            if (FluffyCombat.emergencyStop || FluffyCombat.isStopping) {
                task.cancel();
                return;
            }
            tickCounter.addAndGet(interval);
            tickAll();
        }, 1L, interval);
    }

    private synchronized void cancelTask() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        scheduledInterval = -1;
    }

    private void tickAll() {
        CombatManager combatManager = fluffy.getCombatManager();
        if (combatManager == null) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            if (!combatManager.hasTags(player)) {
                if (activeBossBars.containsKey(uuid) || activeActionBars.contains(uuid)) {
                    player.getScheduler().run(fluffy, t -> clearPlayer(player), null);
                }
                continue;
            }
            player.getScheduler().run(fluffy, t -> renderForPlayer(player), null);
        }
    }

    public void refreshAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            refreshPlayer(player);
        }
    }

    public void refreshPlayer(@Nullable Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        player.getScheduler().run(fluffy, t -> renderForPlayer(player), null);
    }

    public void clearPlayer(@Nullable Player player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUniqueId();
        Map<String, BossBar> bars = activeBossBars.remove(uuid);
        if (bars != null && player.isOnline()) {
            for (BossBar bar : bars.values()) {
                player.hideBossBar(bar);
            }
        }
        if (activeActionBars.remove(uuid) && player.isOnline()) {
            player.sendActionBar(Component.empty());
        }
    }

    private void hideAllBossBars(@NotNull Player player) {
        Map<String, BossBar> bars = activeBossBars.remove(player.getUniqueId());
        if (bars != null) {
            for (BossBar bar : bars.values()) {
                player.hideBossBar(bar);
            }
        }
    }

    private void clearActionBar(@NotNull Player player) {
        if (activeActionBars.remove(player.getUniqueId())) {
            player.sendActionBar(Component.empty());
        }
    }

    private void renderForPlayer(@NotNull Player player) {
        if (!player.isOnline() || FluffyCombat.emergencyStop || FluffyCombat.isStopping) {
            clearPlayer(player);
            return;
        }
        CombatManager combatManager = fluffy.getCombatManager();
        CombatConfig config = fluffy.getCombatConfig();
        if (combatManager == null || config == null) {
            clearPlayer(player);
            return;
        }

        // Update this player's cached health snapshot on their owning region thread
        healthCache.put(player.getUniqueId(), readOwnHealth(player));

        List<CombatTag> activeTags = collectActiveTags(player, combatManager);
        if (activeTags.isEmpty()) {
            clearPlayer(player);
            return;
        }

        CombatUser user = fluffy.getUserManager() != null ? fluffy.getUserManager().getUser(player) : null;
        int totalTicks = Math.max(1, config.getTicks());
        int switchInterval = Math.max(1, config.getCombatDisplaySwitchIntervalTicks());
        boolean showHealthPhase = ((tickCounter.get() / switchInterval) % 2) == 1;
        int totalActiveTags = activeTags.size();

        TagSnapshot primarySnapshot = buildTagSnapshot(player, activeTags.get(0));
        renderActionBar(player, user, config, primarySnapshot, totalTicks, showHealthPhase, totalActiveTags);

        boolean allowBossBarCustom = config.isBossBarCustomizationAllowed();
        boolean bossBarEnabled = config.isBossBarEnabled() && resolveSetting(user, Setting.BOSS_BAR_ENABLED, allowBossBarCustom);
        if (!bossBarEnabled) {
            hideAllBossBars(player);
            return;
        }

        int serverMaxBars = Math.max(1, config.getBossBarMaxBars());
        Integer resolvedMaxBars = resolveSetting(user, Setting.BOSS_BAR_MAX_BARS, allowBossBarCustom);
        int effectiveMaxBars = Math.max(1, Math.min(serverMaxBars, resolvedMaxBars != null ? resolvedMaxBars : serverMaxBars));

        int displayCount = Math.min(effectiveMaxBars, activeTags.size());
        List<TagSnapshot> bossBarSnapshots = new ArrayList<>(displayCount);
        bossBarSnapshots.add(primarySnapshot);
        for (int i = 1; i < displayCount; i++) {
            bossBarSnapshots.add(buildTagSnapshot(player, activeTags.get(i)));
        }

        renderBossBars(player, user, config, bossBarSnapshots, totalTicks, showHealthPhase, totalActiveTags);
    }

    private List<CombatTag> collectActiveTags(@NotNull Player player, @NotNull CombatManager combatManager) {
        List<CombatTag> rawTags = combatManager.getTags(player);
        if (rawTags.isEmpty()) {
            return List.of();
        }
        CombatTag latest = combatManager.getLatest(player);
        Map<String, CombatTag> deduped = new LinkedHashMap<>();
        for (CombatTag tag : rawTags) {
            if (tag == null || !tag.isActive(player)) {
                continue;
            }
            if (tag instanceof BlockCombatTag blockTag && !blockTag.getAttacker().isAlive()) {
                continue;
            }
            CombatUser selfUser = tag.getUser(player);
            if (selfUser == null || tag.getTicksLeft(selfUser) < 0) {
                continue;
            }
            String key = tagKey(player, tag);
            CombatTag existing = deduped.get(key);
            if (existing == null || tag == latest) {
                deduped.put(key, tag);
            }
        }
        if (deduped.isEmpty()) {
            return List.of();
        }
        List<CombatTag> active = new ArrayList<>(deduped.values());
        active.sort((a, b) -> {
            boolean aLatest = a == latest;
            boolean bLatest = b == latest;
            if (aLatest != bLatest) {
                return aLatest ? -1 : 1;
            }
            int ticksA = a.getTicksLeft(a.getUser(player));
            int ticksB = b.getTicksLeft(b.getUser(player));
            int cmp = Integer.compare(ticksB, ticksA);
            if (cmp != 0) {
                return cmp;
            }
            return tagKey(player, a).compareTo(tagKey(player, b));
        });
        return active;
    }

    private String tagKey(@NotNull Player viewer, @NotNull CombatTag tag) {
        if (tag instanceof BlockCombatTag blockTag) {
            return "block:" + blockTag.getAttacker().hashCode();
        }
        CombatUser opposite = tag.getOpposite(viewer);
        if (opposite != null && opposite.getUniqueId() != null) {
            return "player:" + opposite.getUniqueId();
        }
        return "tag:" + System.identityHashCode(tag);
    }

    private TagSnapshot buildTagSnapshot(@NotNull Player player, @NotNull CombatTag tag) {
        CombatUser selfUser = tag.getUser(player);
        int ticksLeft = Math.max(0, tag.getTicksLeft(selfUser));
        boolean isBlockTag = tag instanceof BlockCombatTag;
        String opponentName;
        boolean hasOpponentHealth = false;
        double opponentHealth = 0.0;
        double opponentMaxHealth = 20.0;

        if (isBlockTag) {
            BlockCombatTag blockTag = (BlockCombatTag) tag;
            Material mat = readBlockMaterialSafely(blockTag.getAttacker());
            opponentName = formatMaterialName(mat);
        } else {
            CombatUser opposite = tag.getOpposite(player);
            OfflinePlayer oppOffline = opposite != null ? opposite.getPlayer() : null;
            opponentName = (oppOffline != null && oppOffline.getName() != null) ? oppOffline.getName() : "Unknown";
            Player oppOnline = oppOffline != null ? oppOffline.getPlayer() : null;
            if (oppOnline != null && oppOnline.isOnline()) {
                HealthSnapshot snapshot = readHealthSafely(oppOnline);
                if (snapshot != null) {
                    hasOpponentHealth = true;
                    opponentHealth = snapshot.health();
                    opponentMaxHealth = snapshot.maxHealth();
                }
            }
        }

        return new TagSnapshot(
                tagKey(player, tag),
                isBlockTag,
                opponentName,
                hasOpponentHealth,
                opponentHealth,
                opponentMaxHealth,
                ticksLeft
        );
    }

    @Nullable
    private Material readBlockMaterialSafely(@NotNull BlockCombatUser blockUser) {
        int blockKey = blockUser.hashCode();
        Location loc = blockUser.getLocation();
        if (loc != null && Bukkit.isOwnedByCurrentRegion(loc)) {
            Material mat = blockUser.getBlock().getType();
            blockMaterialCache.put(blockKey, mat);
            return mat;
        }
        Material cached = blockMaterialCache.get(blockKey);
        if (cached == null && loc != null && loc.getWorld() != null) {
            Bukkit.getRegionScheduler().run(fluffy, loc, t -> blockMaterialCache.put(blockKey, blockUser.getBlock().getType()));
        }
        return cached;
    }

    private void renderActionBar(
            @NotNull Player player,
            @Nullable CombatUser user,
            @NotNull CombatConfig config,
            @NotNull TagSnapshot snapshot,
            int totalTicks,
            boolean showHealthPhase,
            int totalActiveTags
    ) {
        boolean allowCustom = config.isActionBarCustomizationAllowed();
        boolean enabled = config.isActionBarEnabled() && resolveSetting(user, Setting.ACTION_BAR_ENABLED, allowCustom);
        if (!enabled) {
            clearActionBar(player);
            return;
        }

        ActionBarMode mode = resolveSetting(user, Setting.ACTION_BAR_MODE, allowCustom);
        ActionBarBarMode barMode = resolveSetting(user, Setting.ACTION_BAR_BAR_MODE, allowCustom);
        HealthDesign healthDesign = resolveSetting(user, Setting.ACTION_BAR_HEALTH_DESIGN, allowCustom);
        TimerDesign timerDesign = resolveSetting(user, Setting.ACTION_BAR_TIMER_DESIGN, allowCustom);

        TranslationKey key;
        if (snapshot.isBlockTag()) {
            key = Translations.COMBAT_ACTION_BAR_BLOCK;
        } else if (!snapshot.hasOpponentHealth()) {
            key = Translations.COMBAT_ACTION_BAR_TIMER;
        } else {
            key = switch (mode) {
                case TIMER -> Translations.COMBAT_ACTION_BAR_TIMER;
                case HEALTH -> Translations.COMBAT_ACTION_BAR_HEALTH;
                case BOTH -> Translations.COMBAT_ACTION_BAR_BOTH;
                case SWITCH_HEALTH_TIMER -> showHealthPhase ? Translations.COMBAT_ACTION_BAR_HEALTH : Translations.COMBAT_ACTION_BAR_TIMER;
            };
        }

        Component barText = parseWithoutPrefix(player, key, snapshot.opponentName(), timerDesign.format(snapshot.ticksLeft()),
                healthDesign.format(snapshot.opponentHealth()), healthDesign.format(snapshot.opponentMaxHealth()), totalActiveTags);

        if (config.isActionBarVisualBarEnabled() && barMode != null && barMode != ActionBarBarMode.NONE) {
            boolean useHealth = switch (barMode) {
                case HEALTH -> snapshot.hasOpponentHealth() && snapshot.opponentMaxHealth() > 0.0;
                case SWITCH_HEALTH_TIMER -> showHealthPhase && snapshot.hasOpponentHealth() && snapshot.opponentMaxHealth() > 0.0;
                case TIMER, NONE -> false;
            };
            double ratio = useHealth
                    ? (snapshot.opponentHealth() / snapshot.opponentMaxHealth())
                    : ((double) snapshot.ticksLeft() / (double) totalTicks);
            NamedTextColor fillColor = useHealth
                    ? (ratio > 0.5 ? NamedTextColor.GREEN : (ratio > 0.25 ? NamedTextColor.YELLOW : NamedTextColor.RED))
                    : NamedTextColor.GOLD;
            barText = barText.append(Component.text(" ", NamedTextColor.GRAY)).append(buildVisualBar(config, ratio, fillColor));
        }

        player.sendActionBar(barText);
        activeActionBars.add(player.getUniqueId());
    }

    private Component buildVisualBar(@NotNull CombatConfig config, double ratio, NamedTextColor fillColor) {
        int segments = Math.max(1, config.getActionBarVisualBarSegments());
        String filledChar = config.getActionBarVisualBarFilledChar() != null ? config.getActionBarVisualBarFilledChar() : "|";
        String emptyChar = config.getActionBarVisualBarEmptyChar() != null ? config.getActionBarVisualBarEmptyChar() : "|";
        String prefix = config.getActionBarVisualBarPrefix() != null ? config.getActionBarVisualBarPrefix() : "[";
        String suffix = config.getActionBarVisualBarSuffix() != null ? config.getActionBarVisualBarSuffix() : "]";

        double clamped = Double.isNaN(ratio) ? 0.0 : Math.max(0.0, Math.min(1.0, ratio));
        int filled = (int) Math.round(clamped * segments);
        int empty = Math.max(0, segments - filled);
        return Component.text(prefix, NamedTextColor.DARK_GRAY)
                .append(Component.text(filledChar.repeat(filled), fillColor))
                .append(Component.text(emptyChar.repeat(empty), NamedTextColor.DARK_GRAY))
                .append(Component.text(suffix, NamedTextColor.DARK_GRAY));
    }

    private void renderBossBars(
            @NotNull Player player,
            @Nullable CombatUser user,
            @NotNull CombatConfig config,
            @NotNull List<TagSnapshot> snapshots,
            int totalTicks,
            boolean showHealthPhase,
            int totalActiveTags
    ) {
        boolean allowCustom = config.isBossBarCustomizationAllowed();
        BossBarMode mode = resolveSetting(user, Setting.BOSS_BAR_MODE, allowCustom);
        BossBarProgressMode progressMode = resolveSetting(user, Setting.BOSS_BAR_PROGRESS_MODE, allowCustom);
        BossBarColorSetting colorSetting = resolveSetting(user, Setting.BOSS_BAR_COLOR, allowCustom);
        BossBarOverlaySetting overlaySetting = resolveSetting(user, Setting.BOSS_BAR_OVERLAY, allowCustom);
        HealthDesign healthDesign = resolveSetting(user, Setting.BOSS_BAR_HEALTH_DESIGN, allowCustom);
        TimerDesign timerDesign = resolveSetting(user, Setting.BOSS_BAR_TIMER_DESIGN, allowCustom);

        BossBar.Color color = colorSetting.toBossBarColor();
        BossBar.Overlay overlay = overlaySetting.toBossBarOverlay();

        Map<String, BossBar> playerBars = activeBossBars.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>());
        Set<String> desiredKeys = new HashSet<>(snapshots.size());
        for (TagSnapshot snap : snapshots) {
            desiredKeys.add(snap.key());
        }

        Iterator<Map.Entry<String, BossBar>> it = playerBars.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, BossBar> entry = it.next();
            if (!desiredKeys.contains(entry.getKey())) {
                player.hideBossBar(entry.getValue());
                it.remove();
            }
        }

        for (TagSnapshot snap : snapshots) {
            TranslationKey key;
            if (snap.isBlockTag()) {
                key = Translations.COMBAT_BOSS_BAR_BLOCK;
            } else if (!snap.hasOpponentHealth()) {
                key = Translations.COMBAT_BOSS_BAR_TIMER;
            } else {
                key = switch (mode) {
                    case TIMER -> Translations.COMBAT_BOSS_BAR_TIMER;
                    case HEALTH -> Translations.COMBAT_BOSS_BAR_HEALTH;
                    case BOTH -> Translations.COMBAT_BOSS_BAR_BOTH;
                    case SWITCH_HEALTH_TIMER -> showHealthPhase ? Translations.COMBAT_BOSS_BAR_HEALTH : Translations.COMBAT_BOSS_BAR_TIMER;
                };
            }

            Component title = parseWithoutPrefix(player, key, snap.opponentName(), timerDesign.format(snap.ticksLeft()),
                    healthDesign.format(snap.opponentHealth()), healthDesign.format(snap.opponentMaxHealth()), totalActiveTags);

            float rawProgress = switch (progressMode) {
                case FULL -> 1.0f;
                case HEALTH -> (snap.hasOpponentHealth() && snap.opponentMaxHealth() > 0.0)
                        ? (float) (snap.opponentHealth() / snap.opponentMaxHealth())
                        : (float) snap.ticksLeft() / (float) totalTicks;
                case SWITCH_HEALTH_TIMER -> (showHealthPhase && snap.hasOpponentHealth() && snap.opponentMaxHealth() > 0.0)
                        ? (float) (snap.opponentHealth() / snap.opponentMaxHealth())
                        : (float) snap.ticksLeft() / (float) totalTicks;
                case TIMER -> (float) snap.ticksLeft() / (float) totalTicks;
            };
            float progress = Float.isNaN(rawProgress) ? 0.0f : Math.max(0.0f, Math.min(1.0f, rawProgress));

            BossBar existing = playerBars.get(snap.key());
            if (existing == null) {
                BossBar created = BossBar.bossBar(title, progress, color, overlay);
                playerBars.put(snap.key(), created);
                player.showBossBar(created);
            } else {
                existing.name(title);
                existing.progress(progress);
                if (existing.color() != color) {
                    existing.color(color);
                }
                if (existing.overlay() != overlay) {
                    existing.overlay(overlay);
                }
            }
        }
    }

    private <T> T resolveSetting(@Nullable CombatUser user, @NotNull Setting<T> setting, boolean allowCustomization) {
        if (!allowCustomization || user == null) {
            return setting.getValue();
        }
        T val = user.getEffectiveSettingValue(setting);
        return val != null ? val : setting.getValue();
    }

    private Component parseWithoutPrefix(@NotNull Player player, @NotNull TranslationKey key,
                                         @NotNull String opponent, @NotNull String timer,
                                         @NotNull String health, @NotNull String maxHealth,
                                         int tagCount) {
        PlaceholderList placeholders = new PlaceholderList();
        placeholders.add(Placeholder.plain("opponent", opponent));
        placeholders.add(Placeholder.plain("timer", timer));
        placeholders.add(Placeholder.plain("health", health));
        placeholders.add(Placeholder.plain("max_health", maxHealth));
        placeholders.add(Placeholder.plain("tags", String.valueOf(tagCount)));

        FluffyMessenger messenger = fluffy.getMessenger();
        Component parsed;
        synchronized (messenger) {
            parsed = messenger.disablePrefixForNextParse().parseComponent(
                    new MessageInfoBuilder(key)
                            .withReceiver(player)
                            .withPlaceholders(placeholders)
                            .build(),
                    ComponentType.CHAT
            );
        }
        return parsed != null ? parsed : Component.empty();
    }

    private HealthSnapshot readOwnHealth(@NotNull Player player) {
        double health = Math.max(0.0, player.getHealth());
        AttributeInstance maxAttr = player.getAttribute(Attribute.MAX_HEALTH);
        double maxHealth = maxAttr != null ? Math.max(1.0, maxAttr.getValue()) : 20.0;
        return new HealthSnapshot(health, maxHealth);
    }

    @Nullable
    private HealthSnapshot readHealthSafely(@NotNull Player target) {
        if (Bukkit.isOwnedByCurrentRegion(target)) {
            HealthSnapshot snapshot = readOwnHealth(target);
            healthCache.put(target.getUniqueId(), snapshot);
            return snapshot;
        }
        target.getScheduler().run(fluffy, t -> {
            if (target.isOnline()) {
                healthCache.put(target.getUniqueId(), readOwnHealth(target));
            }
        }, null);
        return healthCache.get(target.getUniqueId());
    }

    private static String formatMaterialName(@Nullable Material material) {
        if (material == null) {
            return "Block";
        }
        String[] parts = material.name().toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
        }
        return sb.length() > 0 ? sb.toString() : "Block";
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCombatEnter(CombatEnterEvent event) {
        CombatTag tag = event.getCombatTag();
        if (tag == null) {
            return;
        }
        CombatUser victim = tag.getVictim();
        if (victim != null && victim.getPlayer() != null && victim.getPlayer().isOnline()) {
            refreshPlayer(victim.getPlayer().getPlayer());
        }
        CombatUser attacker = tag.getAttacker();
        if (attacker != null && !(attacker instanceof BlockCombatUser) && attacker.getPlayer() != null && attacker.getPlayer().isOnline()) {
            refreshPlayer(attacker.getPlayer().getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCombatTagEnd(CombatTagEndEvent event) {
        CombatTag tag = event.getCombatTag();
        if (tag == null) {
            return;
        }
        if (tag instanceof BlockCombatTag blockTag) {
            blockMaterialCache.remove(blockTag.getAttacker().hashCode());
        }
        CombatUser victim = tag.getVictim();
        if (victim != null && victim.getPlayer() != null && victim.getPlayer().isOnline()) {
            refreshPlayer(victim.getPlayer().getPlayer());
        }
        CombatUser attacker = tag.getAttacker();
        if (attacker != null && !(attacker instanceof BlockCombatUser) && attacker.getPlayer() != null && attacker.getPlayer().isOnline()) {
            refreshPlayer(attacker.getPlayer().getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCombatFullEnd(PlayerCombatFullEndEvent event) {
        OfflinePlayer op = event.getPlayer();
        if (op == null) {
            return;
        }
        Player online = op.getPlayer();
        if (online != null && online.isOnline()) {
            online.getScheduler().run(fluffy, t -> clearPlayer(online), null);
        } else {
            activeBossBars.remove(op.getUniqueId());
            activeActionBars.remove(op.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        clearPlayer(player);
        healthCache.remove(player.getUniqueId());
    }
}
