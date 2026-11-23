package bet.astral.fluffy;

import bet.astral.aura.AuraPlugin;
import bet.astral.cloudplusplus.minecraft.paper.bootstrap.BootstrapHandler;
import bet.astral.fluffy.api.CombatUser;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.cosmetics.manager.EffectManager;
import bet.astral.fluffy.cosmetics.parser.EffectParser;
import bet.astral.fluffy.database.ICombatLogDatabase;
import bet.astral.fluffy.database.SQLiteCombatLogDatabase;
import bet.astral.fluffy.database.StatisticsDatabase;
import bet.astral.fluffy.leaderboard.LeaderboardManager;
import bet.astral.fluffy.listeners.IgnoreRegistration;
import bet.astral.fluffy.listeners.block.LiquidOwnerListener;
import bet.astral.fluffy.listeners.hitdetection.*;
import bet.astral.fluffy.manager.*;
import bet.astral.fluffy.messenger.DeathTranslations;
import bet.astral.fluffy.messenger.FluffyMessenger;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.fluffy.utils.Log4jConsoleStreamer;
import bet.astral.guiman.GUIMan;
import bet.astral.messenger.v2.source.LanguageTable;
import bet.astral.messenger.v2.source.source.LanguageSource;
import bet.astral.messenger.v2.source.source.gson.GsonLanguageSource;
import bet.astral.messenger.v3.minecraft.paper.PaperMessenger;
import bet.astral.more4j.tuples.Pair;
import com.google.gson.*;
import com.jeff_media.armorequipevent.ArmorEquipEvent;
import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfoList;
import io.github.classgraph.ScanResult;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.apache.commons.lang3.Validate;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Collectors;

import static bet.astral.fluffy.utils.Resource.loadResourceAsTemp;
import static bet.astral.fluffy.utils.Resource.loadResourceToFile;


@Getter
public class FluffyCombat extends JavaPlugin implements Listener {
    public static boolean emergencyStop = false;
    public static final NamespacedKey PROJECTILE_ITEM_KEY = new NamespacedKey("fluffy", "shooter_tool");
    @Getter(AccessLevel.NONE)
    private static final MiniMessage miniMessage = MiniMessage.miniMessage();
    @Getter(AccessLevel.NONE)
    private static Map<Chunk, Map<Location, Pair<UUID, Material>>> blockOwners = new HashMap<>();

    public static Pair<UUID, Material> getBlockData(Block block) {
        if (blockOwners.get(block.getChunk()) == null) {
            return null;
        }

        Pair<UUID, Material> data = blockOwners.get(block.getChunk()).get(block.getLocation());
        if (data == null) {
            return null;
        }
        if (data.getSecond() != block.getType()) {
            return null;
        }
        return data;
    }

    public static boolean isOwned(Block block) {
        return getBlockData(block) != null;
    }

    public static UUID getBlockOwner(Block block) {
        Pair<UUID, Material> blockData = getBlockData(block);
        if (blockData == null) {
            return null;
        }
        if (blockData.getSecond() != block.getType()) {
            return null;
        }
        return blockData.getFirst();
    }

    public static @Nullable Block findNearestOwnedBlock(Player player, Material... allowedMaterials) {
        Validate.notNull(player, "Player cannot be null.");

        Location playerLocation = player.getLocation();
        List<Block> surroundingBlocks = getSurroundingBlocks(playerLocation, allowedMaterials);

        return getNearestOwnedBlock(player, surroundingBlocks);
    }

    private static List<Block> getSurroundingBlocks(Location playerLocation, Material... materials) {
        Set<Material> set = Arrays.stream(materials).collect(Collectors.toSet());
        ;
        List<Block> surroundingBlocks = new ArrayList<>();
        int radius = 1; // Adjust as needed
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    Block block = playerLocation.clone().add(x, y, z).getBlock();
                    if (set.contains(block.getType())) {
                        surroundingBlocks.add(block);
                    }
                }
            }
        }
        return surroundingBlocks;
    }

    public static @Nullable Block getNearestOwnedBlock(Player player, List<Block> blocks) {
        Block nearestBlock = null;
        double shortestDistance = Double.MAX_VALUE;
        for (Block block : blocks) {
            if (isOwned(block)) {
                double distance = block.getLocation().distanceSquared(player.getLocation());
                if (distance < shortestDistance) {
                    shortestDistance = distance;
                    nearestBlock = block;
                }
            }
        }
        return nearestBlock;
    }

    public static void clearBlockData(Chunk chunk, Location location) {
        if (blockOwners.get(chunk) != null) {
            blockOwners.get(chunk).remove(location);
        }
    }

    public static void clearIncorrectBlockData(Chunk chunk) {
        List<Block> remove = new ArrayList<>();
        if (blockOwners.get(chunk) != null) {
            for (Location location : blockOwners.get(chunk).keySet()) {
                if (blockOwners.get(chunk).get(location).getSecond() != location.getBlock().getType()) {
                    if (blockOwners.get(chunk).get(location).getSecond() == Material.FIRE && location.getBlock().getType() == Material.SOUL_FIRE) {
                        continue;
                    }
                    if (blockOwners.get(chunk).get(location).getSecond() == Material.SOUL_FIRE && location.getBlock().getType() == Material.FIRE) {
                        continue;
                    }
                    remove.add(location.getBlock());
                }
            }
        }
        for (Block block : remove) {
            blockOwners.get(block.getChunk()).remove(block.getLocation());
        }
    }

    public static void setBlockOwner(OfflinePlayer player, Block block) {
        blockOwners.putIfAbsent(block.getChunk(), new HashMap<>());
        blockOwners.get(block.getChunk()).put(block.getLocation(), Pair.immutable(player.getUniqueId(), block.getType()));
    }

    public static void setBlockOwner(OfflinePlayer player, Block block, Material material) {
        blockOwners.putIfAbsent(block.getChunk(), new HashMap<>());
        blockOwners.get(block.getChunk()).put(block.getLocation(), Pair.immutable(player.getUniqueId(), material));
    }

    public static boolean isPaper;

    static {
        try {
            Class.forName("io.papermc.paper.plugin.bootstrap.PluginBootstrap");
            isPaper = true;
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    public static boolean isStopping = false;
    public static boolean debug = false;
    private FluffyMessenger messenger;
    private CombatManager combatManager;
    private UserManager userManager;
    private BlockUserManager blockUserManager;
    private final HookManager hookManager = new HookManager(this);
    private CooldownManager cooldownManager;
    private CombatLogManager combatLogManager;
    private StatisticManager statisticManager;
    private LeaderboardManager leaderboardManager;
    @Setter
    private RegionManager regionManager = RegionManager.NONE;
    @Setter
    private NPCManager npcManager = NPCManager.NONE;
    private CombatConfig combatConfig;
    private AnchorDetection anchorDetection;
    private BedDetection bedDetection;
    private CrystalDetection crystalDetection;
    private TNTDetection tntDetection;
    private MagicDetection magicDetection;
    private LiquidOwnerListener lavaDetection;
    private FireDetection fireDetection;
    private FileConfiguration configuration;
    private BootstrapHandler handler;
    private StatisticsDatabase statisticsDatabase;
    private ICombatLogDatabase combatLogDatabase;
    private EffectManager deathEffectManager = new EffectManager(this, "death-effects.json", Translations.DEATH_EFFECT_CHOSEN, Translations.DEATH_EFFECT_MENU_TITLE, Translations.DEATH_EFFECT_MENU_CLOSE, Translations.DEATH_EFFECT_MENU_RETURN);
    private EffectManager hitEffectManager = new EffectManager(this, "hit-effects.json", Translations.HIT_EFFECT_CHOSEN, Translations.HIT_EFFECT_MENU_TITLE, Translations.HIT_EFFECT_MENU_CLOSE, Translations.HIT_EFFECT_MENU_RETURN);
    private EffectManager arrowTrailManager = new EffectManager(this, "arrow-trails.json", Translations.ARROW_TRAIL_CHOSEN, Translations.ARROW_TRAIL_MENU_TITLE, Translations.ARROW_TRAIL_MENU_CLOSE, Translations.ARROW_TRAIL_MENU_RETURN);

    public List<EffectManager> getEffectManagers() {
        List<EffectManager> managers = new ArrayList<>(3);
        if (hitEffectManager != null) managers.add(hitEffectManager);
        if (deathEffectManager != null) managers.add(deathEffectManager);
        if (arrowTrailManager != null) managers.add(arrowTrailManager);
        return managers;
    }
    private Log4jConsoleStreamer consoleStreamer;

    public FluffyCombat(@NotNull BootstrapHandler handler, FluffyMessenger messenger) {
        this.handler = handler;
        this.messenger = messenger;
    }

    @Override
    public void onLoad() {
        reloadConfig();

        hookManager.onLoad();
    }

    @Override
    public void onEnable() {
        PaperMessenger.init(this);
        GUIMan.init(this);
        AuraPlugin.init(this);
        handler.init();
        reloadConfig();
        debug = getConfig().getBoolean("debug");
        combatLogDatabase = new SQLiteCombatLogDatabase(this);
        statisticsDatabase = new StatisticsDatabase(this);
        combatLogDatabase.onEnable();
        statisticsDatabase.onEnable();

        statisticManager = new StatisticManager(this);
        statisticManager.onEnable();

        leaderboardManager = new LeaderboardManager(this);
        leaderboardManager.onEnable();

        combatManager = new CombatManager(this);
        userManager = new UserManager(this);
        blockUserManager = new BlockUserManager(this);
        cooldownManager = new CooldownManager(this);
        combatLogManager = new CombatLogManager();
        combatManager.onEnable();
        userManager.onEnable();
        getComponentLogger().info("Starting hook manager...");
        hookManager.onEnable();
        getComponentLogger().info("Hook manager loaded!");

        registerDefaultListeners();
        if (!getServer().getPluginManager().isPluginEnabled(this)) {
            FluffyCombat.emergencyStop = true;
            return;
        }
        registerListeners(this);
        registerListeners(cooldownManager);
        registerListeners(statisticManager);
		/*
		registerListeners(new LiquidOwnerListener(this));
		registerListeners(new BeginCombatListener(this));
		registerListeners(new ElytraWhileInCombatListener(this));
		registerListeners(new FlightWhileInCombatListener(this));
		registerListeners(new TridentWhileInCombatListener(this));
		registerListeners(new BreakCombatTaggedBlockListener(this));
		registerListeners(new CombatEndListener(this));
		registerListeners(new ExecuteCommandWhileInCombatListener(this));
		registerListeners(new QuitWhileInCombatListener(this));
		registerListeners(new LiquidOwnerListener(this));
		registerListeners(new ConnectionListener(this));
		registerListeners(new ArmorChangeListener(this));
		registerListeners(new RegionWallListener(this));
		registerListeners(new DeathListener(this));
		 */
        if (npcManager instanceof Listener listener) {
            registerListeners(listener);
        }

        ArmorEquipEvent.registerListener(this);

        anchorDetection = new AnchorDetection(this);
        crystalDetection = new CrystalDetection(this);
        bedDetection = new BedDetection(this);
        tntDetection = new TNTDetection(this, crystalDetection);
        magicDetection = new MagicDetection(this);
        fireDetection = new FireDetection(this);
        lavaDetection = new LiquidOwnerListener(this);
        registerListeners(
                anchorDetection,
                bedDetection,
                crystalDetection,
                fireDetection,
                tntDetection,
                magicDetection,
                lavaDetection
        );

        //statisticDatabase = new CombinedStatisticDatabase(this);

        registerListeners(this);

        getServer().getGlobalRegionScheduler().runAtFixedRate(this, task -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                CombatUser user = userManager.getUser(player.getUniqueId());
                if (user == null || user.getLastFireDamage() == null) {
                    continue;
                }
                player.getScheduler().run(this, pTask -> {
                    if (user.getLastFireDamage() != null && player.getFireTicks() == 0) {
                        user.setLastFireDamage(null);
                    }
                }, null);
            }
        }, 1, 1);

        // Initialize and attach the handler to the server's logger
        consoleStreamer = new Log4jConsoleStreamer(this);

        getLogger().info("Fluffy Combat Management plugin has loaded!");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent event) {
        clearIncorrectBlockData(event.getChunk());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    private void blockBreak(BlockBreakEvent event) {
        FluffyCombat.clearBlockData(event.getBlock().getChunk(), event.getBlock().getLocation());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void bucketFill(PlayerBucketFillEvent event) {
        clearBlockData(event.getBlock().getChunk(), event.getBlock().getLocation());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void blockFade(BlockFadeEvent event) {
        clearBlockData(event.getBlock().getChunk(), event.getBlock().getLocation());
    }

    @Override
    public void onDisable() {
        emergencyStop = true;
        isStopping = true;

        disableManagers();

        if (statisticsDatabase != null) {
            statisticsDatabase.onDisable();
        }
        if (combatLogDatabase != null) {
            combatLogDatabase.onDisable();
        }

        if (consoleStreamer != null) {
            consoleStreamer.unregister();
        }
    }

    private void disableManagers() {
        Class<?> clazz = this.getClass();

        for (Field field : clazz.getDeclaredFields()) {
            if (!Manager.class.isAssignableFrom(field.getType())) {
                continue;
            }
            try {
                field.setAccessible(true);
                disableIfNotNull(field.get(this));
            } catch (IllegalAccessException | RuntimeException e) {
                getComponentLogger().error("Found an exception while trying to disable a manager.", e);
            }
        }
    }

    void disableIfNotNull(Object obj) {
        if (obj == null) {
            return;
        }

        Class<?> clazz = obj.getClass();
        try {
            Method method = clazz.getMethod("onDisable");
            method.setAccessible(true);
            method.invoke(obj);
        } catch (NoSuchMethodException e) {
            // Manager has no onDisable, nothing to do
        } catch (InvocationTargetException e) {
            getComponentLogger().error("Couldn't invoke onDisable() on class {}", clazz.getName(), e.getCause() != null ? e.getCause() : e);
        } catch (IllegalAccessException e) {
            getComponentLogger().error("Couldn't access onDisable() on class {}", clazz.getName(), e);
        }
    }

    private final java.util.Set<Class<?>> registeredListenerClasses = new java.util.HashSet<>();

    void registerDefaultListeners() {
        try {
            ClassGraph classGraph = new ClassGraph()
                    .overrideClassLoaders(getClass().getClassLoader(), FluffyCombat.class.getClassLoader(), Thread.currentThread().getContextClassLoader())
                    .acceptPackages("bet.astral.fluffy.listeners")
                    .enableAllInfo();
            ScanResult result = classGraph.scan();
            ClassInfoList classInfo = result.getClassesImplementing(Listener.class.getName());

            List<String> classes = classInfo.getNames();
            for (String clazzName : classes) {
                try {
                    Class<?> clazz = Class.forName(clazzName, true, getClass().getClassLoader());
                    if (clazz.isAnnotationPresent(IgnoreRegistration.class) || clazz.isInterface() || java.lang.reflect.Modifier.isAbstract(clazz.getModifiers())) {
                        continue;
                    }
                    if (registeredListenerClasses.contains(clazz)) {
                        continue;
                    }
                    Listener listener = null;
                    if (isFluffyConstructorListener(clazz)) {
                        Constructor<?> constructor = clazz.getConstructor(this.getClass());
                        constructor.setAccessible(true);
                        listener = (Listener) constructor.newInstance(this);
                    } else if (isEmptyConstructorListener(clazz)) {
                        Constructor<?> constructor = clazz.getConstructor();
                        constructor.setAccessible(true);
                        listener = (Listener) constructor.newInstance();
                    } else {
                        continue;
                    }

                    registerListeners(listener);
                } catch (Exception e) {
                    getComponentLogger().warn("Failed to register listener {}: {}", clazzName, e.getMessage());
                }
            }
        } catch (Exception e) {
            getComponentLogger().error("Couldn't scan listeners via ClassGraph", e);
        }

        registerFallbackListeners();

    }

    private void registerFallbackListeners() {
        Class<?>[] fallback = new Class<?>[]{
                bet.astral.fluffy.listeners.cosmetics.ArrowTrailListener.class,
                bet.astral.fluffy.listeners.cosmetics.DeathEffectListener.class,
                bet.astral.fluffy.listeners.cosmetics.HitEffectListener.class,
                bet.astral.fluffy.listeners.combat.BeginCombatListener.class,
                bet.astral.fluffy.listeners.combat.end.CombatEndListener.class,
                bet.astral.fluffy.listeners.ArmorChangeListener.class,
                bet.astral.fluffy.listeners.ConnectionListener.class,
                bet.astral.fluffy.listeners.DeathListener.class,
                bet.astral.fluffy.listeners.combat.BreakCombatTaggedBlockListener.class,
                bet.astral.fluffy.listeners.combat.ExecuteCommandWhileInCombatListener.class,
                bet.astral.fluffy.listeners.combat.QuitWhileInCombatListener.class,
                bet.astral.fluffy.listeners.combat.mobility.ElytraWhileInCombatListener.class,
                bet.astral.fluffy.listeners.combat.mobility.FlightWhileInCombatListener.class,
                bet.astral.fluffy.listeners.combat.mobility.TridentWhileInCombatListener.class,
                bet.astral.fluffy.listeners.region.RegionWallListener.class,
                bet.astral.fluffy.listeners.PickupPriorityListener.class,
                bet.astral.fluffy.listeners.NewPlayerKeepInventoryListener.class
        };
        for (Class<?> clazz : fallback) {
            if (registeredListenerClasses.contains(clazz)) {
                continue;
            }
            try {
                Listener listener = null;
                if (isFluffyConstructorListener(clazz)) {
                    Constructor<?> constructor = clazz.getConstructor(FluffyCombat.class);
                    constructor.setAccessible(true);
                    listener = (Listener) constructor.newInstance(this);
                } else if (isEmptyConstructorListener(clazz)) {
                    Constructor<?> constructor = clazz.getConstructor();
                    constructor.setAccessible(true);
                    listener = (Listener) constructor.newInstance();
                }
                if (listener != null) {
                    registerListeners(listener);
                }
            } catch (Exception e) {
                getComponentLogger().warn("Could not register fallback listener {}: {}", clazz.getName(), e.getMessage());
            }
        }
    }

    boolean isFluffyConstructorListener(Class<?> clazz) {
        try {
            Constructor<?> constructor = clazz.getDeclaredConstructor(FluffyCombat.class);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    boolean isEmptyConstructorListener(Class<?> clazz) {
        try {
            Constructor<?> constructor = clazz.getDeclaredConstructor();
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    public void registerListeners(Listener @NotNull ... listener) {
        for (Listener list : listener) {
            if (list == null) {
                continue;
            }
            registeredListenerClasses.add(list.getClass());
            getServer().getPluginManager().registerEvents(list, this);
        }
    }

    @Override
    public @NotNull FileConfiguration getConfig() {
        return configuration;
    }

    @Override
    public void reloadConfig() {
        uploadUploads();

        super.reloadConfig();

        // Reload configuration
        configuration = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "config.yml"));
        debug = getConfig().getBoolean("debug", false);

        // Reload the plugin config
        if (combatConfig == null) {
            combatConfig = new CombatConfig(this);
        } else {
            combatConfig.reload(getConfig());
        }

        if (cooldownManager != null) {
            cooldownManager.loadCooldowns();
        }

        // Clear registry to allow new registry of effects, then parse each cosmetics file
        for (EffectManager effectManager : getEffectManagers()) {
            effectManager.clearRegistry();
            File effectsFile = new File(getDataFolder(), effectManager.getFileName());
            if (!effectsFile.exists()) {
                continue;
            }
            try {
                new EffectParser(this, effectManager).parse(effectsFile);
            } catch (RuntimeException e) {
                getComponentLogger().error("Couldn't parse cosmetics file {}. No cosmetics were loaded from it.", effectManager.getFileName(), e);
            }
        }

        // Clear all languages loaded.
        messenger.getLanguages().clear();

        // Register new US language source
        registerGsonLanguageSource("messages/en_us.json");

        // Load all core translations
        messenger.loadTranslations(Translations.class);
        messenger.loadTranslations(DeathTranslations.class);

        // Load translations from cosmetics
        for (EffectManager effectManager : getEffectManagers()) {
            try {
                registerEffectTranslations(effectManager);
            } catch (RuntimeException e) {
                getComponentLogger().error("Couldn't load translations from {}.", effectManager.getFileName(), e);
            }
        }
    }

    void registerGsonLanguageSource(String path) {
        if (path.startsWith("/") || path.startsWith("\\")) {
            path = path.substring(1);
        }
        File file = new File(getDataFolder(), path);
        if (!file.exists()) {
            return;
        }
        LanguageSource languageSource = new GsonLanguageSource(messenger, Locale.US, file, MiniMessage.miniMessage());
        LanguageTable table = messenger.getLanguageTable(languageSource.getLocale());
        if (table == null) {
            table = LanguageTable.of(languageSource);
            messenger.registerLanguageTable(languageSource.getLocale(), table);
            return;
        }
        table.addAdditionalLanguageSource(languageSource);
    }

    void registerEffectTranslations(EffectManager effectManager) {
        registerGsonLanguageSource(effectManager.getFileName());

        effectManager.loadTranslations();
    }

    private void uploadUploads() {
        String[] files = new String[]{
                "config|yml",
                "deaths|yml",
                "deaths-npc|yml",
                "statistics|json",
                "hit-effects|json",
                "death-effects|json",
                "arrow-trails|json",
        };
        for (String name : files) {
            name = name.replace("dm/", "discord-messages/");

            String[] split = name.split("\\|");
            String fileName = split[0];
            String ending = split[1];
            File fileTemp = loadResourceAsTemp("/upload/" + fileName, ending);
            File file = loadResourceToFile("/upload/" + fileName, ending, new File(getDataFolder(), fileName + "." + ending), true);
            if (ending.matches("(?i)yml") || ending.matches("(?i)yaml")) {
                loadConfig(getConfig(fileTemp), getConfig(file), file);
            } else if (ending.matches("(?i)json")) {
                loadJson(fileTemp, file);
            }
        }
    }

    private void loadConfig(FileConfiguration tempConfig, FileConfiguration config, File file) {
        Set<String> keys = tempConfig.getKeys(false);
        for (String key : keys) {
            addDefaults(key, tempConfig, config);
        }
        try {
            config.save(file);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void loadJson(File tempFile, File targetFile) {
        if (!tempFile.exists() || !targetFile.exists()) {
            return;
        }
        try {
            Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
            JsonObject tempObj;
            try (java.io.FileReader reader = new java.io.FileReader(tempFile)) {
                tempObj = gson.fromJson(reader, JsonObject.class);
            }
            if (tempObj == null) {
                return;
            }

            JsonObject targetObj;
            try (java.io.FileReader reader = new java.io.FileReader(targetFile)) {
                targetObj = gson.fromJson(reader, JsonObject.class);
            }
            if (targetObj == null) {
                targetObj = new JsonObject();
            }

            boolean modified = false;
            for (Map.Entry<String, JsonElement> entry : tempObj.entrySet()) {
                String key = entry.getKey();
                if (key.equals("effects")) {
                    if (!targetObj.has("effects")) {
                        targetObj.add("effects", entry.getValue());
                        modified = true;
                    } else if (entry.getValue().isJsonArray() && targetObj.get("effects").isJsonArray()) {
                        JsonArray targetArray = targetObj.getAsJsonArray("effects");
                        JsonArray tempArray = entry.getValue().getAsJsonArray();
                        Set<String> existingNames = new HashSet<>();
                        for (JsonElement el : targetArray) {
                            if (el.isJsonObject() && el.getAsJsonObject().has("name")) {
                                existingNames.add(el.getAsJsonObject().get("name").getAsString().toLowerCase());
                            }
                        }
                        for (JsonElement el : tempArray) {
                            if (el.isJsonObject() && el.getAsJsonObject().has("name")) {
                                String effName = el.getAsJsonObject().get("name").getAsString().toLowerCase();
                                if (!existingNames.contains(effName)) {
                                    targetArray.add(el);
                                    existingNames.add(effName);
                                    modified = true;
                                }
                            }
                        }
                    }
                } else if (!targetObj.has(key)) {
                    targetObj.add(key, entry.getValue());
                    modified = true;
                }
            }

            if (modified) {
                try (java.io.FileWriter writer = new java.io.FileWriter(targetFile)) {
                    gson.toJson(targetObj, writer);
                    writer.flush();
                }
            }
        } catch (Exception e) {
            getComponentLogger().warn("Failed to merge defaults for JSON file {}: {}", targetFile.getName(), e.getMessage());
        }
    }

    private void addDefaults(String key, Configuration tempConfig, Configuration config) {
        Object value = tempConfig.get(key);

        if (value instanceof ConfigurationSection section) {
            for (String k : section.getKeys(false)) {
                addDefaults(key + "." + k, tempConfig, config);
            }
        } else if (!config.contains(key)) {
            config.set(key, value); // create the key/value FIRST
        }

        // now attach comments, since the path exists
        List<String> comment = tempConfig.getComments(key);
        if (!comment.isEmpty() && config.getInlineComments(key).isEmpty()) {
            config.setComments(key, comment);
        }
        comment = tempConfig.getInlineComments(key);
        if (!comment.isEmpty() && config.getInlineComments(key).isEmpty()) {
            config.setInlineComments(key, comment);
        }
    }

    private FileConfiguration getConfig(File file) {
        return YamlConfiguration.loadConfiguration(file);
    }

    public void printDebug(String message) {
        if (debug) {
            getSLF4JLogger().info("DEBUG INFO - {}", message);
        }
    }
}