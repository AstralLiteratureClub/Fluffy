package bet.astral.fluffy.manager;

import bet.astral.aura.api.Aura;
import bet.astral.aura.api.color.VanillaGlowColor;
import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.tag.BlockCombatTag;
import bet.astral.fluffy.api.combat.user.BlockCombatUser;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import bet.astral.fluffy.api.combat.user.CombatUser;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.api.events.CombatTagEndEvent;
import bet.astral.fluffy.api.events.player.PlayerCombatEndEvent;
import bet.astral.fluffy.api.events.player.PlayerCombatFullEndEvent;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.more4j.tuples.Quartet;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * @author Antritus
 * @since 1.0-SNAPSHOT
 */
public final class CombatManager implements Manager {
    static public final int TICK_TIMER = 5;
    private final Constructor<?> combatTagConstructor;
    private final Constructor<BlockCombatTag> blockCombatTagConstructor;

    {
        try {
            combatTagConstructor = CombatTag.class.getDeclaredConstructor(FluffyCombat.class, CombatUser.class, CombatUser.class);
            combatTagConstructor.setAccessible(true);
            blockCombatTagConstructor = BlockCombatTag.class.getDeclaredConstructor(FluffyCombat.class, CombatUser.class, BlockCombatUser.class);
            blockCombatTagConstructor.setAccessible(true);
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    private final FluffyCombat main;
    private ScheduledTask task;
    private final Map<String, CombatTag> tags = new ConcurrentHashMap<>();
    private volatile Map<UUID, CombatTag> latest = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> alreadyEnded = new ConcurrentHashMap<>();

    /**
     * Creates new CombatManager instance.
     *
     * @param main main instance
     * @see FluffyCombat#getCombatManager()
     */
    public CombatManager(FluffyCombat main) {
        this.main = main;
        task = null;
    }

    /**
     * Called from FluffyCommand enable() method
     *
     * @see FluffyCombat#onEnable()
     */
    public void onEnable() {
        task = Bukkit.getGlobalRegionScheduler().runAtFixedRate(main, new Consumer<>() {
            final Set<UUID> ended = new HashSet<>();

            /**
             * Maybe switching to a thread per getPlayer would be possible, but it's not something in my mind currently.
             */
            @Override
            public void accept(ScheduledTask scheduledTask) {
                if (FluffyCombat.emergencyStop) {
                    ended.clear();
                    alreadyEnded.clear();
                    tags.clear();
                    latest.clear();
                    scheduledTask.cancel();
                    return;
                }
                try {
                    // Make sure the ended list is not empty before looping them and copying the list
                    if (!ended.isEmpty()) {
                        for (UUID uniqueId : List.copyOf(ended)) {
                            if (!hasTags(Bukkit.getOfflinePlayer(uniqueId)) && (alreadyEnded.get(uniqueId) == null || !alreadyEnded.get(uniqueId))) {
                                OfflinePlayer player = main.getServer().getOfflinePlayer(uniqueId);
                                PlayerCombatFullEndEvent event = new PlayerCombatFullEndEvent(main, player);
                                event.callEvent();
                                alreadyEnded.put(uniqueId, true);
                                ended.remove(uniqueId);
                            }
                        }
                    }

                    CombatConfig config = main.getCombatConfig();
                    Set<String> deleteSet = new LinkedHashSet<>();
                    List<String> nullList = new ArrayList<>();
                    Map<UUID, CombatTag> latest = new ConcurrentHashMap<>();
                    Map<String, List<CombatTag>> userTags = new HashMap<>();
                    Map<CombatTag, Quartet<UUID, Boolean, UUID, Boolean>> combatEnded = new HashMap<>();

                    tags.forEach((key, tag) -> {
                        if (tag == null) {
                            nullList.add(key);
                        } else {
                            String[] ids = splitId(key);
                            userTags.putIfAbsent(ids[0], new ArrayList<>());
                            userTags.putIfAbsent(ids[1], new ArrayList<>());

                            // Check ticks left in combat
                            tag.setVictimTicksLeft(tag.getVictimTicksLeft() - TICK_TIMER);
                            tag.setAttackerTicksLeft(tag.getAttackerTicksLeft() - TICK_TIMER);

                            // Delete the tag if the ticks are done
                            if (tag.getVictimTicksLeft() < 0 || tag.getAttackerTicksLeft() < 0) {
                                deleteSet.add(key);
                                combatEnded.put(tag, Quartet.immutable(tag.getVictim().getUniqueId(), tag.getVictimTicksLeft() < 0,
                                        tag.getAttacker() instanceof BlockCombatUser ? null : tag.getAttacker().getUniqueId(), tag.getAttackerTicksLeft() < 0));
                            } else {
                                userTags.get(ids[0]).add(tag);
                                userTags.get(ids[1]).add(tag);

                                // Setting the victim's latest tag
                                CombatUser combatUser = tag.getVictim();
                                UUID uniqueId = combatUser.getUniqueId();
                                latest.putIfAbsent(uniqueId, tag);
                                int ticksLeft = tag.getVictimTicksLeft();
                                // Checking if the latest tag is less than current tag
                                if (latest.get(uniqueId).getTicksLeft(combatUser) < ticksLeft) {
                                    latest.put(uniqueId, tag);
                                }

                                // Checking if the tag is a block tag
                                if (!(tag.getAttacker() instanceof BlockCombatUser blockCombatUser)) {
                                    // Player attacker
                                    combatUser = tag.getAttacker();
                                    uniqueId = combatUser.getUniqueId();
                                    latest.putIfAbsent(uniqueId, tag);

                                    // Check if the latest tag is newer than the current one
                                    if (latest.get(uniqueId).getTicksLeft(combatUser) < ticksLeft) {
                                        // This tag is newer, make it latest
                                        latest.put(uniqueId, tag);
                                    }

                                    // Block attacker, doesn't need a latest
                                } else {
                                    // Checking if dead, and removing the tag if the block is dead
                                    if (!blockCombatUser.isAlive()) {
                                        tag.setAttackerTicksLeft(-1);
                                        tag.setVictimTicksLeft(-1);
                                        deleteSet.add(key);
                                    }
                                }
                            }
                        }
                    });
                    deleteSet.forEach(key -> {
                        CombatTag tag = tags.get(key);
                        if (tag == null) return;
                        if (tag.getAttacker() instanceof BlockCombatUser blockCombatUser) {
                            OfflinePlayer victimOP = tag.getVictim().getPlayer();
                            if (victimOP != null && victimOP.isOnline()) {
                                Player victim = victimOP.getPlayer();
                                if (victim != null) {
                                    Block block = blockCombatUser.getBlock();
                                    removeGlow(main, victim, block);
                                }
                            }
                        } else {
                            OfflinePlayer victimOP = tag.getVictim().getPlayer();
                            OfflinePlayer attackerOP = tag.getAttacker().getPlayer();
                            if (victimOP != null && attackerOP != null && victimOP.isOnline() && attackerOP.isOnline()) {
                                Player victimP = victimOP.getPlayer();
                                Player attackerP = attackerOP.getPlayer();
                                if (victimP != null && attackerP != null) {
                                    removeGlow(main, attackerP, victimP);
                                    removeGlow(main, victimP, attackerP);
                                }
                            }
                        }
                    });
                    nullList.forEach(tags::remove);
                    deleteSet.forEach(key -> {
                        CombatTag tag = tags.remove(key);
                        if (tag == null) return;
                        CombatUser victim = tag.getVictim();
                        CombatUser attacker = tag.getAttacker();
                        OfflinePlayer victimPlayer = victim != null ? victim.getPlayer() : null;
                        Set<String> keys = tags.keySet();
                        if (victimPlayer != null && victimPlayer.isOnline()) {
                            if (keys.isEmpty() || keys.stream().noneMatch(id -> id.contains(victimPlayer.getUniqueId().toString()))) {
                                main.getMessenger().message(victimPlayer, Translations.COMBAT_END);
                            }
                        }
                        if (attacker != null && !(attacker instanceof BlockCombatUser)) {
                            OfflinePlayer attackerPlayer = attacker.getPlayer();
                            if (attackerPlayer != null && attackerPlayer.isOnline()) {
                                if (keys.isEmpty() || keys.stream().noneMatch(id -> id.contains(attackerPlayer.getUniqueId().toString()))) {
                                    main.getMessenger().message(attackerPlayer, Translations.COMBAT_END);
                                }
                            }
                        }
                        CombatTagEndEvent event = new CombatTagEndEvent(main, tag);
                        event.callEvent();

                        handleHookTag(tag.getVictim(), tag.getAttacker());
                    });

                    combatEnded.forEach((key, value) -> {
                        UUID victim = value.getFirst();
                        UUID attacker = value.getThird();
                        if (value.getSecond()) {
                            OfflinePlayer player = main.getServer().getOfflinePlayer(victim);
                            PlayerCombatEndEvent event = new PlayerCombatEndEvent(main, key, player);
                            event.callEvent();
                        }
                        if (attacker != null) {
                            if (value.getFourth()) {
                                OfflinePlayer player = main.getServer().getOfflinePlayer(attacker);
                                PlayerCombatEndEvent event = new PlayerCombatEndEvent(main, key, player);
                                event.callEvent();
                            }
                            ended.add(value.getThird());
                        }
                        ended.add(value.getFirst());
                    });

                    latest.forEach((key, tag) -> {
                        if (tag == null) return;
                        if (tag.getAttacker() instanceof BlockCombatUser blockCombatUser) {
                            OfflinePlayer victimOP = tag.getVictim().getPlayer();
                            if (victimOP != null && victimOP.isOnline()) {
                                Player victim = victimOP.getPlayer();
                                if (victim != null) {
                                    makeGlow(main, victim, victim, tag);
                                }
                            }
                        } else {
                            OfflinePlayer victimOP = tag.getVictim().getPlayer();
                            OfflinePlayer attackerOP = tag.getAttacker().getPlayer();
                            if (victimOP != null && attackerOP != null) {
                                Player victimP = victimOP.getPlayer();
                                Player attackerP = attackerOP.getPlayer();
                                if (config.isCombatGlow() && config.isCombatGlowLatest()
                                        && victimP != null && attackerP != null) {
                                    makeGlow(main, victimP, attackerOP, tag);
                                    if (!victimOP.equals(attackerOP)) {
                                        makeGlow(main, attackerP, victimOP, tag);
                                    }
                                }

                                if (victimP != null && config.isCombatGlow()
                                        && (config.isCombatGlowAllTagged() || config.isCombatGlowCombatLogRejoin())) {
                                    List<CombatTag> tags = getTags(victimOP);
                                    for (CombatTag cTag : tags) {
                                        makeGlow(main, victimP, attackerOP, cTag);
                                    }
                                }

                                if (attackerP != null && config.isCombatGlow()
                                        && (config.isCombatGlowAllTagged() || config.isCombatGlowCombatLogRejoin())) {
                                    List<CombatTag> tags = getTags(attackerOP);
                                    for (CombatTag cTag : tags) {
                                        makeGlow(main, attackerP, victimOP, cTag);
                                    }
                                }
                            }
                        }
                    });

                    CombatManager.this.latest = latest;
                } catch (Exception e) {
                    getMain().getComponentLogger().error("Error accorded while running combat timer!", e);
                }
            }
        }, 20, TICK_TIMER);
    }

    private void handleHookTag(CombatUser user, CombatUser secondUser) {
        OfflinePlayer op = user != null ? user.getPlayer() : null;
        Player player = op != null ? op.getPlayer() : null;
        if (player == null) {
            return;
        }

        if (secondUser instanceof BlockCombatUser blockUser) {
            main.getHookManager().onCombatEnd(player, blockUser.getBlock());
        } else if (secondUser != null) {
            OfflinePlayer secondOp = secondUser.getPlayer();
            if (secondOp != null) {
                main.getHookManager().onCombatEnd(player, secondOp);
            }
        }
    }

    public static void makeGlow(@NotNull FluffyCombat fluffy, @NotNull Player whoSees, @NotNull OfflinePlayer ignore, @NotNull CombatTag tag) {
        CombatConfig combatConfig = fluffy.getCombatConfig();
        if (!combatConfig.isCombatGlow()) {
            return;
        }

        final boolean isLatest = fluffy.getCombatManager().isLatest(whoSees, tag);
        final boolean isVictim = tag.getVictim().getUniqueId().equals(whoSees.getUniqueId());
        final CombatUser attacker = isVictim ? tag.getAttacker() : tag.getVictim();
        final CombatUser victim = isVictim ? tag.getVictim() : tag.getAttacker();
        if (attacker.getUniqueId().equals(ignore.getUniqueId()) && !FluffyCombat.debug) {
            return;
        }

        boolean enabled = false;

        if (tag instanceof BlockCombatTag) {
            Block block = ((BlockCombatUser) tag.getAttacker()).getBlock();
            VanillaGlowColor shineColor = victim.getTaggedGlowColor().orElse(combatConfig.getCombatGlowAllTagged());
            if (isLatest && combatConfig.isCombatGlowLatest()) {
                shineColor = victim.getLatestGlowColor().orElse(combatConfig.getCombatGlowLatest());
            }


//            Aura.get().setGlowing(whoSees, block, shineColor);
			/*
			try {
				shine.setGlowing(whoSees, block, shineColor);
			} catch (ReflectiveOperationException e) {
				throw new RuntimeException(e);
			}

			 */
        } else {
            OfflinePlayer attackerPlayer = attacker.getPlayer();
            if (attackerPlayer instanceof Player attackerOnline) {
                VanillaGlowColor color = null;
                boolean isRejoin = attacker.getRejoinTimer() > 0;
                if (isRejoin && combatConfig.isCombatGlowCombatLogRejoin()) {
                    color = victim.getRejoinedGlowColor().orElse(combatConfig.getCombatGlowTagRejoin());
                    enabled = victim.isShowGlowingTagReLogged();
                } else if (isLatest && combatConfig.isCombatGlowLatest()) {
                    color = victim.getLatestGlowColor().orElse(combatConfig.getCombatGlowLatest());
                    enabled = victim.isShowGlowingLatest();
                }

                if (!enabled) {
                    color = victim.getTaggedGlowColor().orElse(combatConfig.getCombatGlowAllTagged());
                    enabled = victim.isShowGlowingTagged();
                }

                if (enabled && color != null) {
                    Aura.get().setGlowing(whoSees, attackerOnline, color);
                } else {
                    Aura.get().unsetGlowing(whoSees, attackerOnline);
                }
            }
        }
    }

    public static void removeGlow(@NotNull FluffyCombat fluffyCombat, Player whoSees, Entity entity) {
        Aura.get().unsetGlowing(whoSees, entity);
    }

    public static void removeGlow(@NotNull FluffyCombat fluffyCombat, Player whoSees, Block block) {
		/*
        Aura.get().unsetGlowing(whoSees, block);
		 */
    }


    /**
     * Called from FluffyCommand enable() method
     *
     * @see FluffyCombat#onDisable()
     */
    public void onDisable() {
        if (task != null) {
            task.cancel();
        }
        tags.clear();
    }

    @Nullable
    public CombatTag getLatest(OfflinePlayer player) {
        return latest.get(player.getUniqueId());
    }

    public boolean isLatest(@NotNull Player whoSees, @NotNull CombatTag tag) {
        if (getLatest(whoSees) == null) {
            return false;
        }
        return Objects.equals(getLatest(whoSees), tag);
    }

    /**
     * Returns true if the given players have no combat tag.
     * This is checked by using getTag(..., ...)
     *
     * @param player  getPlayer
     * @param player2 getPlayer 2
     * @return is tag from getTag() null or not
     * @see #getTag(OfflinePlayer, OfflinePlayer)
     */
    public boolean hasTag(OfflinePlayer player, OfflinePlayer player2) {
        return getTag(player, player2) != null;
    }

    /**
     * Returns true if the given players have no combat tag.
     * This is checked by using getTag(..., ...)
     *
     * @param player getPlayer
     * @param block  block
     * @return is tag from getTag() null or not
     * @see #getTag(OfflinePlayer, OfflinePlayer)
     */
    public synchronized boolean hasTag(OfflinePlayer player, BlockCombatUser block) {
        return getTag(player, block) != null;
    }

    public synchronized boolean isActive(CombatTag tag, OfflinePlayer player) {
        return isActive(tag, player.getUniqueId());
    }

    public synchronized boolean isActive(CombatTag tag, UUID playerId) {
        return tag.isActive(playerId);
    }

    public synchronized boolean isActive(BlockCombatTag tag, BlockCombatUser block) {
        return tag.isActive(block);
    }


    /**
     * Checks using getPlayer-player2 if tag exists,
     * if not it flips the players around to see.
     * If no tag is found will return null.
     *
     * @param player  getPlayer
     * @param player2 getPlayer-2
     * @return combat tag, null if no tag is found.
     */
    @Nullable
    public synchronized CombatTag getTag(OfflinePlayer player, OfflinePlayer player2) {
        CombatTag tag = tags.get(toId(player, player2));
        if (tag == null) {
            tag = tags.get(toId(player2, player));
        }
        return tag;
    }

    /**
     * Checks using getPlayer-block.hashCode() if tag exists,
     * If no tag is found will return null.
     *
     * @param player getPlayer
     * @param block  block
     * @return combat tag, null if no tag is found.
     */
    @Nullable
    public synchronized CombatTag getTag(OfflinePlayer player, BlockCombatUser block) {
        return tags.get(toId(player, block));
    }

    /**
     * Creates a new instance of combat tag and stores it to the combat tags map.
     *
     * @param playerVictim   victim
     * @param playerAttacker attacker
     * @return instance of the tag
     */
    @NotNull
    public synchronized CombatTag create(Player playerVictim, OfflinePlayer playerAttacker) {
        if (FluffyCombat.emergencyStop) {
            return null;
        }
        NPCManager npcManager = getMain().getNpcManager();
        if (playerVictim == null) {
            playerVictim = (Player) playerAttacker;
        } else if (playerAttacker == null) {
            playerAttacker = playerVictim;
        }

        CombatUser combatUserVictim = main.getUserManager().getUser(playerVictim);
        if (npcManager.isFluffyNPC(playerVictim)) {
            combatUserVictim = main.getUserManager().createAndLoadASync(
                    playerVictim
            );
        }
        @Nullable
        CombatUser combatUserAttacker = main.getUserManager().getUser(playerAttacker.getUniqueId());

        if (npcManager.isFluffyNPC(playerVictim) && combatUserVictim == null) {
            combatUserVictim = main.getUserManager().createAndLoadASync(playerVictim);
        }

        if (combatUserAttacker == null) {
            combatUserAttacker = main.getUserManager().createAndLoadASync(playerAttacker);
        }

        alreadyEnded.remove(playerVictim.getUniqueId());
        alreadyEnded.remove(playerAttacker.getUniqueId());

        try {
            CombatTag tag = (CombatTag) combatTagConstructor.newInstance(main, combatUserVictim != null ? combatUserVictim : combatUserAttacker,
                    combatUserAttacker != null ? combatUserAttacker : combatUserVictim);
            tags.remove(toId(playerAttacker, playerVictim));
            tags.remove(toId(playerVictim, playerAttacker));
            tags.put(toId(playerVictim, playerAttacker), tag);

            updateLatest(playerVictim, tag);
            updateLatest(playerAttacker, tag);
            return tag;
        } catch (InstantiationException | InvocationTargetException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Creates a new instance of combat tag and stores it to the combat tags map.
     *
     * @param playerVictim victim
     * @param block        attacker
     * @return instance of the tag
     */
    @NotNull
    public synchronized CombatTag create(Player playerVictim, BlockCombatUser block) {
        if (FluffyCombat.emergencyStop) {
            return null;
        }
        alreadyEnded.remove(playerVictim.getUniqueId());
        CombatUser combatUserVictim = main.getUserManager().getUser(playerVictim);

        NPCManager npcManager = getMain().getNpcManager();
        if (npcManager.isFluffyNPC(playerVictim) && combatUserVictim == null) {
            combatUserVictim = getMain().getUserManager().createAndLoadASync(playerVictim);
        }
        try {
            BlockCombatTag tag = blockCombatTagConstructor.newInstance(main, combatUserVictim, block);
            tags.remove(toId(playerVictim, block));
            tags.put(toId(playerVictim, block), tag);
            updateLatest(playerVictim, tag);
            return tag;
        } catch (InstantiationException | InvocationTargetException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    private void updateLatest(OfflinePlayer p, CombatTag tag) {
        latest.put(p.getUniqueId(), tag);
    }


    /**
     * Returns all tags where getPlayer is part of.
     *
     * @param player getPlayer
     * @return empty list if none found, else all tags where getPlayer is in the key
     */
    public synchronized List<CombatTag> getTags(OfflinePlayer player) {
        List<CombatTag> returnList = new ArrayList<>();
        tags.forEach((key, tag) -> {
            if (key.contains(player.getUniqueId().toString())) {
                returnList.add(tag);
            }
        });
        return returnList;
    }

    /**
     * Returns all tags where getPlayer is part of.
     *
     * @param player getPlayer
     * @return empty list if none found, else all tags where getPlayer is in the key
     */
    public synchronized List<CombatTag> getTags(UUID player) {
        List<CombatTag> returnList = new ArrayList<>();
        tags.forEach((key, tag) -> {
            if (key.contains(player.toString())) {
                returnList.add(tag);
            }
        });
        return returnList;
    }

    /**
     * Checks keys and tries to find any key that contains the id of the getPlayer
     *
     * @param player getPlayer
     * @return found tags
     */
    public synchronized boolean hasTags(UUID player) {
        List<String> keys = tags.keySet().stream().filter(key -> key.contains(player.toString())).toList();
        for (String key : keys) {
            CombatTag tag = this.tags.get(key);
            if (tag != null && isActive(tag, player)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks keys and tries to find any key that contains the id of the getPlayer
     *
     * @param player getPlayer
     * @return found tags
     */
    public synchronized boolean hasTags(OfflinePlayer player) {
        if (player == null) return false;
        List<String> keys = tags.keySet().stream().filter(key -> key.contains(player.getUniqueId().toString())).toList();
        for (String key : keys) {
            CombatTag tag = this.tags.get(key);
            if (tag != null && isActive(tag, player)) {
                return true;
            }
        }
        return false;
    }

    public synchronized boolean hasTags(BlockCombatUser user) {
        if (user == null) return false;
        List<String> keys = tags.keySet().stream().filter(key -> key.contains(String.valueOf(user.hashCode()))).toList();
        for (String key : keys) {
            CombatTag tag = this.tags.get(key);
            if (tag instanceof BlockCombatTag blockCombatTag && isActive(blockCombatTag, user)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Generates players uniqueIds to new the format of tags string id.
     *
     * @param player  getPlayer
     * @param player2 getPlayer 2
     * @return id format
     */
    private synchronized String toId(OfflinePlayer player, OfflinePlayer player2) {
        return "{" + player.getUniqueId() + "}-{" + player2.getUniqueId() + "}";
    }

    /**
     * Generates uniqueIds to new the format of tags string id.
     *
     * @param uuid  unique id
     * @param uuid2 unique id 2
     * @return id format
     */
    private synchronized String toId(UUID uuid, UUID uuid2) {
        return "{" + uuid + "}-{" + uuid2 + "}";
    }


    /**
     * Generates players uniqueIds to new the format of tags string id.
     *
     * @param player getPlayer
     * @param block  block
     * @return id format
     */
    private synchronized String toId(OfflinePlayer player, BlockCombatUser block) {
        return toId(player.getUniqueId(), block);
    }

    /**
     * Generates uniqueIds to new the format of tags string id.
     *
     * @param uuid            unique id
     * @param blockCombatUser combatUser
     * @return id format
     */
    private synchronized String toId(UUID uuid, BlockCombatUser blockCombatUser) {
        return "{" + uuid + "}-{" + blockCombatUser.hashCode() + "}";
    }

    private synchronized String[] splitId(String key) {
        key = key.replace("{", "");
        String[] ids = key.split("}-");
        ids[0] = ids[0].replace("}", "").replace("{", "");
        ids[1] = ids[1].replace("}", "").replace("{", "");
        return ids;
    }


    /**
     * Returns the main class instance of the plugin.
     *
     * @return main class instance
     */
    @NotNull
    public FluffyCombat getMain() {
        return main;
    }


    /**
     * Extends the combat of a given getPlayer.
     *
     * @param uniqueId getPlayer
     */
    public void resetTagTicks(@NotNull UUID uniqueId) {
        List<CombatTag> tags = getTags(uniqueId);

        for (CombatTag tag : tags) {
            if (tag.isActive(uniqueId)) {
                tag.resetTicks(uniqueId);
            }
        }
    }

    /**
     * Extends the combat of a given getPlayer.
     *
     * @param user getPlayer
     */
    public void resetTagTicks(@NotNull Player user) {
        resetTagTicks(user.getUniqueId());
    }

    /**
     * Extends the combat of a given getPlayer.
     *
     * @param user getPlayer
     */
    public void resetTagTicks(@NotNull CombatUser user) {
        resetTagTicks(user.getUniqueId());
    }
}
