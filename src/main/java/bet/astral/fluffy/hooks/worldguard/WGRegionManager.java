package bet.astral.fluffy.hooks.worldguard;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.manager.RegionManager;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.event.block.BreakBlockEvent;
import com.sk89q.worldguard.bukkit.event.block.PlaceBlockEvent;
import com.sk89q.worldguard.bukkit.event.block.UseBlockEvent;
import com.sk89q.worldguard.internal.platform.WorldGuardPlatform;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class WGRegionManager extends RegionManager implements Listener {
    private final WorldGuardHook worldGuardHook;

    public WGRegionManager(FluffyCombat fluffyCombat, WorldGuardHook worldGuardHook) {
        super(fluffyCombat);
        this.worldGuardHook = worldGuardHook;
    }

    @Override
    public void onEnable() {
        super.onEnable();
        fluffy.registerListeners(this);
    }

    public boolean isWithinNoCombatRegion(@NotNull Location location){
        return !Objects.requireNonNull(worldGuardHook.getWorldGuard().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(location.getWorld())))
                .getApplicableRegions(BukkitAdapter.asBlockVector(location)).testState(null, FluffyWGFlags.ALLOW_COMBAT_TAG);
    }

    @Override
    public boolean canDisplayHitEffects(Location location) {
        return canDo(location, FluffyWGFlags.ALLOW_HIT_EFFECTS);
    }

    @Override
    public boolean canDisplayDeathEffects(Location location) {
        return canDo(location, FluffyWGFlags.ALLOW_DEATH_EFFECTS);
    }

    private boolean canDo(Location location, StateFlag flag) {
        World world = BukkitAdapter.adapt(location.getWorld());
        WorldGuardPlatform platform = worldGuardHook.getWorldGuard().getPlatform();

        com.sk89q.worldguard.protection.managers.RegionManager regionManager =
                platform.getRegionContainer().get(world);

        if (regionManager == null){
            return true;
        }

        BlockVector3 vector3 = BlockVector3.at(
                location.getBlockX(),
                location.getBlockY(),
                location.getBlockZ()
        );
        ApplicableRegionSet regions = regionManager.getApplicableRegions(vector3);
        return regions.testState(null, flag);
    }

    @Nullable
    private <T> T queryFlagValue(@Nullable Player player, Location location, Flag<T> flag) {
        if (location == null || location.getWorld() == null || flag == null) {
            return null;
        }
        World world = BukkitAdapter.adapt(location.getWorld());
        WorldGuardPlatform platform = worldGuardHook.getWorldGuard().getPlatform();

        com.sk89q.worldguard.protection.managers.RegionManager regionManager =
                platform.getRegionContainer().get(world);

        if (regionManager == null) {
            return null;
        }

        BlockVector3 vector3 = BlockVector3.at(
                location.getBlockX(),
                location.getBlockY(),
                location.getBlockZ()
        );
        ApplicableRegionSet regions = regionManager.getApplicableRegions(vector3);
        LocalPlayer localPlayer = player != null && worldGuardHook.hookPlugin() != null
                ? worldGuardHook.hookPlugin().wrapPlayer(player)
                : null;
        return regions.queryValue(localPlayer, flag);
    }

    @Override
    public boolean canEnterCombat(Player victim, @NotNull Location location) {
        World world = BukkitAdapter.adapt(location.getWorld());
        WorldGuardPlatform platform = worldGuardHook.getWorldGuard().getPlatform();

        com.sk89q.worldguard.protection.managers.RegionManager regionManager =
                platform.getRegionContainer().get(world);

        if (regionManager == null){
            return true;
        }

        BlockVector3 vector3 = BlockVector3.at(
                location.getBlockX(),
                location.getBlockY(),
                location.getBlockZ()
        );
        ApplicableRegionSet regions = regionManager.getApplicableRegions(vector3);


        LocalPlayer localPlayer = worldGuardHook.hookPlugin().wrapPlayer(victim);
        return regions.testState(localPlayer, FluffyWGFlags.ALLOW_COMBAT_TAG);
    }


    @Override
    public boolean shouldRenderRegionWalls(Player player, Location location) {
        if (location.getWorld() != player.getWorld()){
            return false;
        }
        RegionContainer regionContainer = worldGuardHook.getWorldGuard().getPlatform().getRegionContainer();
        World world = BukkitAdapter.adapt(location.getWorld());
        com.sk89q.worldguard.protection.managers.RegionManager regionManager = regionContainer.get(world);
        if (regionManager == null){
            return false;
        }

        ApplicableRegionSet regions = regionManager.getApplicableRegions(BukkitAdapter.asBlockVector(location));
        boolean render = regions.testState(null, FluffyWGFlags.ZONE_BARRIER_RENDER) &&
                !regions.testState(worldGuardHook.hookPlugin().wrapPlayer(player), FluffyWGFlags.ENTER_ZONE_IN_COMBAT);
        boolean combat = worldGuardHook.main().getCombatManager().hasTags(player);

        return render && combat;
    }

    @Override
    public @Nullable BlockPlacementRule getBlockPlacementRule(@Nullable Player player, Location location) {
        return queryFlagValue(player, location, FluffyWGFlags.COMBAT_BLOCK_PLACEMENT);
    }

    @Override
    public int getTemporaryBlockDecayTicks(@Nullable Player player, Location location) {
        Integer regionTicks = queryFlagValue(player, location, FluffyWGFlags.COMBAT_BLOCK_TIME);
        if (regionTicks != null) {
            return regionTicks;
        }
        return super.getTemporaryBlockDecayTicks(player, location);
    }

    @Override
    public boolean canBuildWhileInCombat(Player player, Location location) {
        if (location == null || location.getWorld() == null) {
            return false;
        }
        BlockPlacementRule blockPlacementRule = getBlockPlacementRule(player, location);
        if (blockPlacementRule == null) {
            return canBuild(player, location);
        }
        return blockPlacementRule == BlockPlacementRule.ALLOW
                || blockPlacementRule == BlockPlacementRule.ALLOW_TEMPORARY;
    }

    @Override
    public boolean canUseRespawnAnchorInCombat(@Nullable Player player, Location location) {
        if (location == null || location.getWorld() == null) {
            return false;
        }
        StateFlag.State anchorState = queryFlagValue(player, location, FluffyWGFlags.COMBAT_RESPAWN_ANCHORS);
        if (anchorState == StateFlag.State.ALLOW) {
            return true;
        }
        if (anchorState == StateFlag.State.DENY) {
            return false;
        }

        BlockPlacementRule rule = getBlockPlacementRule(player, location);
        if (rule != null) {
            return rule == BlockPlacementRule.ALLOW || rule == BlockPlacementRule.ALLOW_TEMPORARY;
        }
        return player != null && canBuild(player, location);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlaceBlock(PlaceBlockEvent event) {
        if (!(event.getOriginalEvent() instanceof BlockPlaceEvent)) {
            return;
        }
        Player player = event.getCause().getFirstPlayer();
        if (player == null || !fluffy.getCombatManager().hasTags(player)) {
            return;
        }
        List<Block> blocks = event.getBlocks();
        if (blocks.isEmpty()) {
            return;
        }

        boolean allExplicitlyAllowed = true;
        for (Block block : blocks) {
            BlockPlacementRule rule = getBlockPlacementRule(player, block.getLocation());
            if (rule == BlockPlacementRule.DENY) {
                event.setResult(Event.Result.DENY);
                return;
            }
            if (rule != BlockPlacementRule.ALLOW && rule != BlockPlacementRule.ALLOW_TEMPORARY) {
                allExplicitlyAllowed = false;
            }
        }

        if (allExplicitlyAllowed) {
            event.setResult(Event.Result.ALLOW);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onUseBlock(UseBlockEvent event) {
        Player player = event.getCause().getFirstPlayer();
        if (player == null) {
            return;
        }
        List<Block> blocks = event.getBlocks();
        if (blocks.isEmpty()) {
            return;
        }

        boolean inCombat = fluffy.getCombatManager().hasTags(player);
        for (Block block : blocks) {
            if (block.getType() != org.bukkit.Material.RESPAWN_ANCHOR) {
                return;
            }
            Location loc = block.getLocation();
            if (!inCombat && !isPlayerPlaced(loc)) {
                return;
            }
            if (!canUseRespawnAnchorInCombat(player, loc)) {
                if (queryFlagValue(player, loc, FluffyWGFlags.COMBAT_RESPAWN_ANCHORS) == StateFlag.State.DENY) {
                    event.setResult(Event.Result.DENY);
                }
                return;
            }
        }

        event.setResult(Event.Result.ALLOW);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onBreakBlock(BreakBlockEvent event) {
        if (event.getOriginalEvent() instanceof BlockExplodeEvent blockExplodeEvent) {
            if (blockExplodeEvent.getExplodedBlockState().getType() == org.bukkit.Material.RESPAWN_ANCHOR) {
                Location anchorLoc = blockExplodeEvent.getBlock().getLocation();
                if (canUseRespawnAnchorInCombat(null, anchorLoc)) {
                    event.getBlocks().removeIf(block -> {
                        Location loc = block.getLocation();
                        return !isPlayerPlaced(loc) && !(canDo(loc, Flags.BUILD) && canDo(loc, Flags.OTHER_EXPLOSION));
                    });
                    event.setResult(Event.Result.ALLOW);
                }
            }
            return;
        }

        if (!(event.getOriginalEvent() instanceof BlockBreakEvent)) {
            return;
        }
        List<Block> blocks = event.getBlocks();
        if (blocks.isEmpty()) {
            return;
        }

        Player player = event.getCause().getFirstPlayer();
        for (Block block : blocks) {
            Location loc = block.getLocation();
            if (!isPlayerPlaced(loc)) {
                return;
            }
            if (player != null && fluffy.getCombatManager().hasTags(player)
                    && getBlockPlacementRule(player, loc) == BlockPlacementRule.DENY) {
                return;
            }
        }

        event.setResult(Event.Result.ALLOW);
    }

    @EventHandler(ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent event) {
        handleChunkLoad(event.getChunk());
    }

    @Override
    public boolean canBuild(Player player, Location location) {
        if (location == null || location.getWorld() == null) {
            return true;
        }
        World world = BukkitAdapter.adapt(location.getWorld());
        WorldGuardPlatform platform = worldGuardHook.getWorldGuard().getPlatform();
        RegionContainer container = platform.getRegionContainer();
        com.sk89q.worldguard.protection.managers.RegionManager regionManager = container.get(world);

        if (regionManager == null) {
            return true;
        }
        if (player == null || worldGuardHook.hookPlugin() == null) {
            return canDo(location, Flags.BUILD);
        }

        LocalPlayer localPlayer = worldGuardHook.hookPlugin().wrapPlayer(player);
        if (platform.getSessionManager().hasBypass(localPlayer, world)) {
            return true;
        }

        RegionQuery query = container.createQuery();
        return query.testBuild(BukkitAdapter.adapt(location), localPlayer, Flags.BLOCK_PLACE);
    }

    @Override
    public Color getBarrierColor(Location location) {
        World world = BukkitAdapter.adapt(location.getWorld());
        RegionContainer container = worldGuardHook.getWorldGuard().getPlatform().getRegionContainer();
        com.sk89q.worldguard.protection.managers.RegionManager regionManager = container.get(world);
        if (regionManager == null){
            return Color.RED;
        }

        ApplicableRegionSet regions = regionManager.getApplicableRegions(BukkitAdapter.asBlockVector(location));
        if (regions.getRegions().isEmpty()){
            return Color.RED;
        }

        Color color = regions.queryValue(null, FluffyWGFlags.ZONE_BARRIER_COLOR);
        if (color == null) {
            return Color.RED;
        }

        return color;
    }

    @Override
    public Material getBarrierMaterial(Location location) {
        World world = BukkitAdapter.adapt(location.getWorld());
        RegionContainer container = worldGuardHook.getWorldGuard().getPlatform().getRegionContainer();
        com.sk89q.worldguard.protection.managers.RegionManager regionManager = container.get(world);
        if (regionManager == null){
            return Material.GLASS;
        }

        ApplicableRegionSet regions = regionManager.getApplicableRegions(BukkitAdapter.asBlockVector(location));
        if (regions.getRegions().isEmpty()){
            return Material.GLASS;
        }

        Material material = regions.queryValue(null, FluffyWGFlags.ZONE_BARRIER_MATERIAL);
        if (material == null) {
            return Material.GLASS;
        }

        return material;
    }

    @Override
    public void checkAndReplaceBarrier(@NotNull Player player) {
        org.bukkit.World world = player.getWorld();
        RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
        com.sk89q.worldguard.protection.managers.RegionManager
                regions = container.get(BukkitAdapter.adapt(world));
        if (regions == null) return;

        List<Location> locations = getSphereVisible(player, 15);
        Set<Location> actuallyUsed = new HashSet<>();

        for (Location location : locations) {
            ApplicableRegionSet regionSet = regions.getApplicableRegions(BukkitAdapter.asBlockVector(location));
            if (!regionSet.getRegions().isEmpty()) {
                for (ProtectedRegion region : regionSet) {
                    if (isRegionBorder(location, region, regions)) {
                        if (shouldRenderRegionWalls(player, location)){
                            actuallyUsed.add(location);
                            handleBlockPlacement(location, player);
                        }
                    }
                }
            }
        }

        clearOldLocations(player, actuallyUsed);
    }

    public boolean isRegionBorder(Location location, ProtectedRegion region, com.sk89q.worldguard.protection.managers.RegionManager regionManager) {
        // Create the current BlockVector3 for the location
        BlockVector3 currentVector = BlockVector3.at(location.getBlockX(), location.getBlockY(), location.getBlockZ());

        // Offsets to check all surrounding blocks on the same Y level
        int[][] offsets = {
                {-1, 0}, // West
                {1, 0},  // East
                {0, -1}, // South
                {0, 1},  // North
        };

        // Check each offset position to see if it lies outside the region
        for (int[] offset : offsets) {
            BlockVector3 offsetVector = currentVector.add(offset[0], 0, offset[1]);
            ApplicableRegionSet regions = regionManager.getApplicableRegions(offsetVector);

            // If the offset position is not part of the region, it's a border
            if (!regions.getRegions().contains(region)) {
                return true;
            }
        }

        // If all surrounding positions are part of the region, it's not a border
        return false;
    }

}
