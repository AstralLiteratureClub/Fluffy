package bet.astral.fluffy.manager;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.user.BlockCombatUser;
import bet.astral.fluffy.listeners.damage.detection.DetectionHelper;
import bet.astral.more4j.tuples.Pair;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;


public abstract class RegionManager implements Manager {
    public static final RegionManager NONE = new RegionManager(null) {
        @Override
        public boolean canDisplayHitEffects(Location location) {
            return true;
        }

        @Override
        public boolean canDisplayDeathEffects(Location location) {
            return true;
        }

        @Override
        public boolean canDisplayArrowTrails(Location location) {
            return true;
        }

        @Override
        public boolean canEnterCombat(Player victim, Location location) {
            return true;
        }

        @Override
        public Color getBarrierColor(Location location) {
            return Color.RED;
        }

        @Override
        public Material getBarrierMaterial(Location location) {
            return Material.BARRIER;
        }

        @Override
        public boolean canBuildWhileInCombat(Player player, Location location) {
            return true;
        }

        @Override
        public void markAsPlayerPlaced(Player player, Location location) {

        }

        @Override
        public void markAsPlayerPlaced(Player player, Location location, BlockData originalBlockData) {

        }

        @Override
        public void markAsPlayerPlaced(UUID ownerId, Location location, BlockData originalBlockData, int decayTicks) {

        }

        @Override
        public void clearPlacedBlocks(Player player) {

        }

        @Override
        public void clearPlacedBlocks(UUID playerId) {

        }

        @Override
        public boolean canBuild(Player player, Location location) {
            return true;
        }

        @Override
        public void clearOldLocations(Player player, Set<Location> locations) {

        }
    };

    public record ChunkPos(UUID worldId, long chunkKey) {
        public static ChunkPos of(Location location) {
            return new ChunkPos(
                    Objects.requireNonNull(location.getWorld()).getUID(),
                    Chunk.getChunkKey(location.getBlockX() >> 4, location.getBlockZ() >> 4)
            );
        }

        public static ChunkPos of(Chunk chunk) {
            return new ChunkPos(chunk.getWorld().getUID(), chunk.getChunkKey());
        }
    }

    public static final class PlacedBlock {
        private final UUID ownerId;
        private final Location location;
        private final BlockData originalBlockData;
        private final long expiresAtMillis;
        private volatile ScheduledTask task;

        public PlacedBlock(UUID ownerId, Location location, BlockData originalBlockData, long expiresAtMillis) {
            this.ownerId = ownerId;
            this.location = location;
            this.originalBlockData = originalBlockData;
            this.expiresAtMillis = expiresAtMillis;
        }

        public UUID getOwnerId() {
            return ownerId;
        }

        public Location getLocation() {
            return location;
        }

        public BlockData getOriginalBlockData() {
            return originalBlockData;
        }

        public long getExpiresAtMillis() {
            return expiresAtMillis;
        }

        public void setTask(@Nullable ScheduledTask task) {
            this.task = task;
        }

        public void cancelTask() {
            ScheduledTask current = this.task;
            this.task = null;
            if (current != null) {
                current.cancel();
            }
        }
    }

    protected final FluffyCombat fluffy;
    private final Map<UUID, Set<Location>> barrierLocations = new ConcurrentHashMap<>();
    private final Map<UUID, Map<Location, BlockData>> barrierMaterials = new ConcurrentHashMap<>();
    private final Map<org.bukkit.Material, BlockData> defaultBlockData = new ConcurrentHashMap<>();

    private final Map<Location, PlacedBlock> placedBlocks = new ConcurrentHashMap<>();
    private final Map<UUID, Set<Location>> playerPlacedBlocks = new ConcurrentHashMap<>();
    private final Map<ChunkPos, Set<Location>> chunkPlacedBlocks = new ConcurrentHashMap<>();
    private final Map<ChunkPos, Map<Location, BlockData>> pendingUnloadedRestores = new ConcurrentHashMap<>();

    protected RegionManager(FluffyCombat fluffy) {
        this.fluffy = fluffy;
    }

    @Override
    public void onDisable() {
        clearAllPlacedBlocks();
    }

    @Override
    public void onEnable() {

    }

    public boolean isWithinNoCombatRegion(Location location){
        return false;
    }

    public abstract boolean canDisplayHitEffects(Location location);
    public abstract boolean canDisplayDeathEffects(Location location);
    public boolean canDisplayArrowTrails(Location location) {
        return canDisplayHitEffects(location);
    }

    public abstract boolean canEnterCombat(Player victim, Location location);
    public abstract Color getBarrierColor(Location location);
    public abstract Material getBarrierMaterial(Location location);
    public boolean shouldRenderRegionWalls(Player player, Location location){
        return false;
    }
    public org.bukkit.Material getBarrier(Location location){
        return org.bukkit.Material.valueOf(
                getBarrierMaterial(location).materialId
                        .replace("%color%", getBarrierColor(location).name())
        );
    }

    // Combat zone temporary block placement
    @Nullable
    public BlockPlacementRule getBlockPlacementRule(@Nullable Player player, Location location) {
        return null;
    }

    public int getTemporaryBlockDecayTicks(@Nullable Player player, Location location) {
        if (fluffy != null && fluffy.getCombatConfig() != null) {
            int ticks = fluffy.getCombatConfig().getTemporaryBlockTicks();
            if (ticks > 0) {
                return ticks;
            }
        }
        return 200;
    }

    public abstract boolean canBuildWhileInCombat(Player player, Location location);

    public boolean canUseRespawnAnchorInCombat(@Nullable Player player, Location location) {
        return canBuildWhileInCombat(player, location);
    }

    private static Location normalizeBlockLocation(Location location) {
        return new Location(location.getWorld(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    public void markAsPlayerPlaced(Player player, Location location) {
        if (player == null || location == null) {
            return;
        }
        markAsPlayerPlaced(player, location, org.bukkit.Material.AIR.createBlockData());
    }

    public void markAsPlayerPlaced(Player player, Location location, @Nullable BlockData originalBlockData) {
        if (player == null || location == null) {
            return;
        }
        int decayTicks = getTemporaryBlockDecayTicks(player, location);
        markAsPlayerPlaced(player.getUniqueId(), location, originalBlockData, decayTicks);
    }

    public void markAsPlayerPlaced(UUID ownerId, Location location, @Nullable BlockData originalBlockData, int decayTicks) {
        if (fluffy == null || ownerId == null || location == null || location.getWorld() == null) {
            return;
        }

        Location blockLoc = normalizeBlockLocation(location);
        ChunkPos chunkPos = ChunkPos.of(blockLoc);
        BlockData restoreData = originalBlockData != null
                ? originalBlockData.clone()
                : org.bukkit.Material.AIR.createBlockData();

        PlacedBlock previous = placedBlocks.remove(blockLoc);
        if (previous != null) {
            previous.cancelTask();
            restoreData = previous.getOriginalBlockData();
            if (!ownerId.equals(previous.getOwnerId())) {
                Set<Location> prevSet = playerPlacedBlocks.get(previous.getOwnerId());
                if (prevSet != null) {
                    prevSet.remove(blockLoc);
                }
            }
        } else {
            Map<Location, BlockData> unloadedMap = pendingUnloadedRestores.get(chunkPos);
            if (unloadedMap != null) {
                BlockData pendingData = unloadedMap.remove(blockLoc);
                if (pendingData != null) {
                    restoreData = pendingData;
                }
            }
        }

        long expiresAtMillis = decayTicks > 0 ? System.currentTimeMillis() + (decayTicks * 50L) : -1L;
        PlacedBlock placed = new PlacedBlock(ownerId, blockLoc, restoreData, expiresAtMillis);

        placedBlocks.put(blockLoc, placed);
        playerPlacedBlocks.computeIfAbsent(ownerId, k -> ConcurrentHashMap.newKeySet()).add(blockLoc);
        chunkPlacedBlocks.computeIfAbsent(chunkPos, k -> ConcurrentHashMap.newKeySet()).add(blockLoc);

        if (decayTicks > 0 && !FluffyCombat.isStopping && fluffy.isEnabled()) {
            ScheduledTask scheduled = fluffy.getServer().getRegionScheduler().runDelayed(
                    fluffy,
                    blockLoc,
                    task -> removePlacedBlock(placed),
                    decayTicks
            );
            placed.setTask(scheduled);
            if (placedBlocks.get(blockLoc) != placed) {
                placed.cancelTask();
            }
        }
    }

    public boolean isPlayerPlaced(Location location) {
        if (location == null || location.getWorld() == null) {
            return false;
        }
        return placedBlocks.containsKey(normalizeBlockLocation(location));
    }

    @Nullable
    public PlacedBlock getPlacedBlock(Location location) {
        if (location == null || location.getWorld() == null) {
            return null;
        }
        return placedBlocks.get(normalizeBlockLocation(location));
    }

    @Nullable
    public PlacedBlock untrackPlacedBlock(Location location, boolean restoreNonAirOriginal) {
        if (location == null || location.getWorld() == null) {
            return null;
        }
        Location blockLoc = normalizeBlockLocation(location);
        PlacedBlock placed = placedBlocks.remove(blockLoc);
        if (placed == null) {
            return null;
        }

        placed.cancelTask();
        removeIndexReferences(placed);
        cleanupBlockCombatState(blockLoc);

        if (restoreNonAirOriginal
                && !placed.getOriginalBlockData().getMaterial().isAir()
                && fluffy != null
                && fluffy.isEnabled()
                && !FluffyCombat.isStopping) {
            BlockData original = placed.getOriginalBlockData();
            fluffy.getServer().getRegionScheduler().runDelayed(fluffy, blockLoc, task -> {
                if (placedBlocks.containsKey(blockLoc)) {
                    return;
                }
                Block block = blockLoc.getBlock();
                if (block.getType().isAir() || block.isLiquid()) {
                    block.setBlockData(original, true);
                }
            }, 1L);
        }

        return placed;
    }

    public void removePlacedBlock(Location location) {
        if (location == null || location.getWorld() == null) {
            return;
        }
        PlacedBlock placed = placedBlocks.remove(normalizeBlockLocation(location));
        if (placed != null) {
            finishRemovePlacedBlock(placed);
        }
    }

    private void removePlacedBlock(PlacedBlock expected) {
        if (expected == null) {
            return;
        }
        if (placedBlocks.remove(expected.getLocation(), expected)) {
            finishRemovePlacedBlock(expected);
        }
    }

    private void removeIndexReferences(PlacedBlock placed) {
        Location blockLoc = placed.getLocation();
        Set<Location> playerSet = playerPlacedBlocks.get(placed.getOwnerId());
        if (playerSet != null) {
            playerSet.remove(blockLoc);
            if (playerSet.isEmpty()) {
                playerPlacedBlocks.remove(placed.getOwnerId(), Collections.emptySet());
            }
        }

        ChunkPos chunkPos = ChunkPos.of(blockLoc);
        Set<Location> chunkSet = chunkPlacedBlocks.get(chunkPos);
        if (chunkSet != null) {
            chunkSet.remove(blockLoc);
            if (chunkSet.isEmpty()) {
                chunkPlacedBlocks.remove(chunkPos, Collections.emptySet());
            }
        }
    }

    private void finishRemovePlacedBlock(PlacedBlock placed) {
        placed.cancelTask();
        removeIndexReferences(placed);

        Location loc = placed.getLocation();
        World world = loc.getWorld();
        if (world == null) {
            return;
        }

        int chunkX = loc.getBlockX() >> 4;
        int chunkZ = loc.getBlockZ() >> 4;

        if (fluffy == null || FluffyCombat.isStopping || !fluffy.isEnabled()) {
            if (Bukkit.isPrimaryThread()) {
                if (!world.isChunkLoaded(chunkX, chunkZ)) {
                    world.getChunkAt(chunkX, chunkZ);
                }
                restoreBlockAt(loc, placed.getOriginalBlockData());
            }
            return;
        }

        if (!world.isChunkLoaded(chunkX, chunkZ)) {
            pendingUnloadedRestores
                    .computeIfAbsent(ChunkPos.of(loc), k -> new ConcurrentHashMap<>())
                    .putIfAbsent(loc, placed.getOriginalBlockData());
            return;
        }

        if (Bukkit.isOwnedByCurrentRegion(loc)) {
            if (!placedBlocks.containsKey(loc)) {
                restoreBlockAt(loc, placed.getOriginalBlockData());
            }
        } else {
            fluffy.getServer().getRegionScheduler().execute(fluffy, loc, () -> {
                if (!placedBlocks.containsKey(loc)) {
                    restoreBlockAt(loc, placed.getOriginalBlockData());
                }
            });
        }
    }

    private void cleanupBlockCombatState(Location loc) {
        World world = loc.getWorld();
        if (world != null && world.isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
            Chunk chunk = loc.getChunk();
            DetectionHelper.clearBlockData(chunk, loc);
        }
        if (fluffy != null && fluffy.getBlockUserManager() != null) {
            BlockCombatUser blockUser = fluffy.getBlockUserManager().getUser(loc);
            if (blockUser != null) {
                blockUser.setAlive(false);
                fluffy.getBlockUserManager().delete(loc);
            }
        }
    }

    private void restoreBlockAt(Location loc, BlockData originalData) {
        World world = loc.getWorld();
        if (world == null) {
            return;
        }

        cleanupBlockCombatState(loc);

        Block block = loc.getBlock();
        BlockData current = block.getBlockData();

        // Prevent multi-block items (beds, doors, tall plants) from popping off as item drops
        if (current instanceof Bed bed) {
            BlockFace otherFace = bed.getPart() == Bed.Part.FOOT ? bed.getFacing() : bed.getFacing().getOppositeFace();
            Block other = block.getRelative(otherFace);
            if (other.getBlockData() instanceof Bed) {
                block.setBlockData(originalData, false);
                Location otherLoc = normalizeBlockLocation(other.getLocation());
                PlacedBlock otherPlaced = placedBlocks.remove(otherLoc);
                if (otherPlaced != null) {
                    otherPlaced.cancelTask();
                    removeIndexReferences(otherPlaced);
                    cleanupBlockCombatState(otherLoc);
                    other.setBlockData(otherPlaced.getOriginalBlockData(), true);
                } else {
                    other.setBlockData(org.bukkit.Material.AIR.createBlockData(), true);
                }
                block.getState().update(true, true);
                return;
            }
        } else if (current instanceof Bisected bisected
                && !(current instanceof Stairs)
                && !(current instanceof TrapDoor)) {
            BlockFace otherFace = bisected.getHalf() == Bisected.Half.BOTTOM ? BlockFace.UP : BlockFace.DOWN;
            Block other = block.getRelative(otherFace);
            if (other.getType() == current.getMaterial()) {
                block.setBlockData(originalData, false);
                Location otherLoc = normalizeBlockLocation(other.getLocation());
                PlacedBlock otherPlaced = placedBlocks.remove(otherLoc);
                if (otherPlaced != null) {
                    otherPlaced.cancelTask();
                    removeIndexReferences(otherPlaced);
                    cleanupBlockCombatState(otherLoc);
                    other.setBlockData(otherPlaced.getOriginalBlockData(), true);
                } else {
                    other.setBlockData(org.bukkit.Material.AIR.createBlockData(), true);
                }
                block.getState().update(true, true);
                return;
            }
        }

        block.setBlockData(originalData, true);
    }

    public void clearPlacedBlocks(Player player) {
        if (player != null) {
            clearPlacedBlocks(player.getUniqueId());
        }
    }

    public void clearPlacedBlocks(UUID playerId) {
        if (playerId == null) {
            return;
        }
        Set<Location> locations = playerPlacedBlocks.remove(playerId);
        if (locations == null || locations.isEmpty()) {
            return;
        }
        for (Location loc : List.copyOf(locations)) {
            PlacedBlock placed = placedBlocks.get(loc);
            if (placed != null && playerId.equals(placed.getOwnerId())) {
                removePlacedBlock(placed);
            }
        }
    }

    public void clearAllPlacedBlocks() {
        for (PlacedBlock placed : List.copyOf(placedBlocks.values())) {
            removePlacedBlock(placed);
        }
        placedBlocks.clear();
        playerPlacedBlocks.clear();
        chunkPlacedBlocks.clear();

        if (Bukkit.isPrimaryThread()) {
            for (Map.Entry<ChunkPos, Map<Location, BlockData>> chunkEntry : List.copyOf(pendingUnloadedRestores.entrySet())) {
                pendingUnloadedRestores.remove(chunkEntry.getKey());
                for (Map.Entry<Location, BlockData> entry : chunkEntry.getValue().entrySet()) {
                    Location loc = entry.getKey();
                    World world = loc.getWorld();
                    if (world != null) {
                        int cx = loc.getBlockX() >> 4;
                        int cz = loc.getBlockZ() >> 4;
                        if (!world.isChunkLoaded(cx, cz)) {
                            world.getChunkAt(cx, cz);
                        }
                        restoreBlockAt(loc, entry.getValue());
                    }
                }
            }
        }
    }

    public void handleChunkLoad(Chunk chunk) {
        if (chunk == null) {
            return;
        }
        ChunkPos chunkPos = ChunkPos.of(chunk);

        Map<Location, BlockData> pending = pendingUnloadedRestores.remove(chunkPos);
        if (pending != null && !pending.isEmpty()) {
            for (Map.Entry<Location, BlockData> entry : pending.entrySet()) {
                Location loc = entry.getKey();
                if (!placedBlocks.containsKey(loc)) {
                    restoreBlockAt(loc, entry.getValue());
                }
            }
        }

        Set<Location> activeInChunk = chunkPlacedBlocks.get(chunkPos);
        if (activeInChunk != null && !activeInChunk.isEmpty()) {
            long now = System.currentTimeMillis();
            for (Location loc : List.copyOf(activeInChunk)) {
                PlacedBlock placed = placedBlocks.get(loc);
                if (placed == null) {
                    activeInChunk.remove(loc);
                    continue;
                }
                if (placed.getExpiresAtMillis() > 0 && now >= placed.getExpiresAtMillis()) {
                    removePlacedBlock(placed);
                } else if (placed.getExpiresAtMillis() > now && fluffy != null && fluffy.isEnabled() && !FluffyCombat.isStopping) {
                    int remainingTicks = Math.max(1, (int) ((placed.getExpiresAtMillis() - now + 49L) / 50L));
                    placed.cancelTask();
                    ScheduledTask scheduled = fluffy.getServer().getRegionScheduler().runDelayed(
                            fluffy,
                            loc,
                            task -> removePlacedBlock(placed),
                            remainingTicks
                    );
                    placed.setTask(scheduled);
                    if (placedBlocks.get(loc) != placed) {
                        placed.cancelTask();
                    }
                }
            }
        }
    }

    public abstract boolean canBuild(Player player, Location location);


    public void clearOldLocations(Player player, Set<Location> locations){
        if (player == null) {
            return;
        }
        if (fluffy.getNpcManager() != null && fluffy.getNpcManager().isNPC(player)){
            return;
        }
        Set<Location> tracked = this.barrierLocations.get(player.getUniqueId());
        if (tracked == null || tracked.isEmpty()){
            return;
        }
        Set<Location> cloned = new HashSet<>(tracked);
        if (locations != null && !locations.isEmpty()) {
            cloned.removeIf(locations::contains);
        }

        tracked.removeAll(cloned);
        if (tracked.isEmpty()) {
            this.barrierLocations.remove(player.getUniqueId(), tracked);
            this.barrierMaterials.remove(player.getUniqueId());
        }

        for (Location loc : cloned) {
            clearBlockPlacement(loc, player);
        }
    }

    public void clearBarrierTracking(UUID playerId) {
        if (playerId == null) {
            return;
        }
        this.barrierLocations.remove(playerId);
        this.barrierMaterials.remove(playerId);
    }

    public void checkAndReplaceBarrier(Player player){

    }
    public void clearBlockPlacement(Location location, Player player){
        if (location == null || player == null || !player.isOnline()) {
            return;
        }
        World world = location.getWorld();
        if (world == null) {
            return;
        }

        Runnable restore = () -> {
            if (!player.isOnline()) {
                return;
            }
            int chunkX = location.getBlockX() >> 4;
            int chunkZ = location.getBlockZ() >> 4;
            if (!world.isChunkLoaded(chunkX, chunkZ)) {
                return;
            }
            Block block = location.getBlock();
            player.sendBlockChange(location, block.getBlockData());
        };

        if (Bukkit.isOwnedByCurrentRegion(location)) {
            restore.run();
        } else if (fluffy != null && fluffy.isEnabled() && !FluffyCombat.isStopping) {
            fluffy.getServer().getRegionScheduler().execute(fluffy, location, restore);
        }
    }
    public void handleBlockPlacement(Location location, Player player){
        if (location == null || player == null || location.getWorld() == null) {
            return;
        }
        if (!Bukkit.isOwnedByCurrentRegion(location)) {
            if (fluffy != null && fluffy.isEnabled() && !FluffyCombat.isStopping) {
                fluffy.getServer().getRegionScheduler().execute(fluffy, location, () -> {
                    if (player.isOnline()) {
                        handleBlockPlacement(location, player);
                    }
                });
            }
            return;
        }
        if (location.getBlock().getType()!= org.bukkit.Material.AIR){
            switch (location.getBlock().getType()){
                case OAK_SAPLING,
                     SPRUCE_SAPLING,
                     BIRCH_SAPLING,
                     JUNGLE_SAPLING,
                     ACACIA_SAPLING,
                     DARK_OAK_SAPLING,
                     MANGROVE_PROPAGULE,
                     CHERRY_SAPLING,
                     BROWN_MUSHROOM,
                     RED_MUSHROOM,
                     CRIMSON_FUNGUS,
                     WARPED_FUNGUS,
                     SHORT_GRASS,
                     FERN,
                     DEAD_BUSH,
                     DANDELION,
                     POPPY,
                     BLUE_ORCHID,
                     ALLIUM,
                     AZURE_BLUET,
                     RED_TULIP,
                     ORANGE_TULIP,
                     WHITE_TULIP,
                     PINK_TULIP,
                     OXEYE_DAISY,
                     CORNFLOWER,
                     LILY_OF_THE_VALLEY,
                     TORCHFLOWER,
                     WITHER_ROSE,
                     PINK_PETALS,
                     SUGAR_CANE,
                     CRIMSON_ROOTS,
                     WARPED_ROOTS,
                     NETHER_SPROUTS,
                     WEEPING_VINES,
                     TWISTING_VINES,
                     CAVE_VINES,
                     TALL_GRASS,
                     LARGE_FERN,
                     SUNFLOWER,
                     LILAC,
                     ROSE_BUSH,
                     PEONY,
                     PITCHER_PLANT,
                     PITCHER_CROP,
                     GLOW_LICHEN,
                     HANGING_ROOTS,
                     FROGSPAWN,
                     WHEAT,
                     PUMPKIN_STEM,
                     MELON_STEM,
                     BEETROOTS,
                     SWEET_BERRIES,
                     NETHER_WART,
                     LILY_PAD,
                     KELP_PLANT,
                     KELP,
                     TUBE_CORAL,
                     TUBE_CORAL_FAN,
                     DEAD_TUBE_CORAL,
                     DEAD_TUBE_CORAL_FAN,
                     BRAIN_CORAL,
                     BRAIN_CORAL_FAN,
                     DEAD_BRAIN_CORAL,
                     DEAD_BRAIN_CORAL_FAN,
                     BUBBLE_CORAL,
                     BUBBLE_CORAL_FAN,
                     DEAD_BUBBLE_CORAL,
                     DEAD_BUBBLE_CORAL_FAN,
                     FIRE_CORAL,
                     FIRE_CORAL_FAN,
                     DEAD_FIRE_CORAL,
                     DEAD_FIRE_CORAL_FAN,
                     HORN_CORAL,
                     HORN_CORAL_FAN,
                     DEAD_HORN_CORAL,
                     DEAD_HORN_CORAL_FAN,
                     SCULK_VEIN,
                     MOSS_CARPET,
                     SNOW,
                     SMALL_AMETHYST_BUD,
                     MEDIUM_AMETHYST_BUD

                        ->{

                }default -> {
                    return;
                }
            }
        }

        org.bukkit.Material material = getBarrier(location);
        BlockData blockData = material.createBlockData();
        if (blockData instanceof MultipleFacing multipleFacing){
            //noinspection unchecked
            Pair<BlockFace, Boolean>[] blockFaces = new Pair[]{
                    isMultiFace(player, location, BlockFace.NORTH),
                    isMultiFace(player, location, BlockFace.WEST),
                    isMultiFace(player, location, BlockFace.EAST),
                    isMultiFace(player, location, BlockFace.SOUTH)
            };

            for (Pair<BlockFace, Boolean> blockFace : blockFaces) {
                multipleFacing.setFace(blockFace.getFirst(), blockFace.getSecond());
            }

            player.sendBlockChange(location, blockData);
        } else {
            player.sendBlockChange(location, getBarrier(location).createBlockData());
        }

        barrierLocations.computeIfAbsent(player.getUniqueId(), k -> ConcurrentHashMap.newKeySet()).add(location);
    }

    public Pair<BlockFace, Boolean> isMultiFace(Player player, Location location, BlockFace blockFace){
        if (barrierMaterials.get(player.getUniqueId()) == null || barrierMaterials.get(player.getUniqueId()).isEmpty()){
            return Pair.immutable(blockFace, false);
        }

        Location relative = location.getBlock().getRelative(blockFace).getLocation();
        BlockData materialData = barrierMaterials.get(player.getUniqueId()).get(relative);

        if (materialData == null){
            org.bukkit.Material material = location.getBlock().getType();
            if (material.isAir()){
                return Pair.immutable(blockFace, false);
            }

            BlockData blockData = defaultBlockData.get(material);
            if (blockData == null){
                blockData = material.createBlockData();
                defaultBlockData.put(material, blockData);
            }
            return Pair.immutable(blockFace, blockData instanceof MultipleFacing);
        }

        org.bukkit.Material material = materialData.getMaterial();
        BlockData blockData = defaultBlockData.get(material);
        if (blockData == null){
            defaultBlockData.put(material, material.createBlockData());
            blockData = defaultBlockData.get(material);
        }

        return Pair.immutable(blockFace, blockData instanceof MultipleFacing);
    }

    public List<Location> getSphere(Location location, int radius, boolean empty) {
        List<Location> locations = new ArrayList<>();

        int bx = location.getBlockX();
        int by = location.getBlockY();
        int bz = location.getBlockZ();

        for (int x = bx - radius; x <= bx + radius; x++) {
            for (int y = by - radius; y <= by + radius; y++) {
                for (int z = bz - radius; z <= bz + radius; z++) {
                    double distance = ((bx - x) * (bx - x) + (bz - z) * (bz - z) + (by - y) * (by - y));
                    if (distance < radius * radius && (!empty && distance < (radius - 1) * (radius - 1))) {
                        locations.add(new Location(location.getWorld(), x, y, z));
                    }
                }
            }
        }

        return locations;
    }

    public List<Location> getSphereVisible(Player player, int radius) {
        Location head = player.getEyeLocation();
        Vector playerDirection = head.getDirection().normalize();
        float fov = 180F; // Field of view in degrees
        double halfFov = Math.toRadians(fov / 2); // Convert FOV to radians and divide by 2 for calculations

        List<Location> locations = new LinkedList<>();
        List<Location> allLocations = getSphere(head, radius, false); // Get all locations in the sphere

        for (Location loc : allLocations) {
            Vector toLocation = loc.toVector().subtract(head.toVector()).normalize(); // Vector from getPlayer to location
            double angle = playerDirection.angle(toLocation); // Angle between the getPlayer's direction and the location

            if (angle <= halfFov) { // If the angle is within the FOV
                locations.add(loc);
            }
        }

        return locations;
    }

    public enum Color {
        RED,
        ORANGE,
        YELLOW,
        LIME,
        GREEN,
        LIGHT_BLUE,
        CYAN,
        BLUE,
        PURPLE,
        MAGENTA,
        PINK,
        BLACK,
        GRAY,
        LIGHT_GRAY,
        WHITE,
        BROWN
    }

    public enum Material {
        GLASS("%color%_STAINED_GLASS"),
//        GLASS_PANE("%color%_STAINED_GLASS_PANE"),
        BARRIER("BARRIER")
        ;

        private final String materialId;

        Material(String materialId) {
            this.materialId = materialId;
        }
    }

    public enum BlockPlacementRule {
        DENY,
        ALLOW,
    }
}
