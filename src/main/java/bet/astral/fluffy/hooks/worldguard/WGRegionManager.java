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
    private com.sk89q.worldguard.bukkit.WorldGuardPlugin getWorldGuardPlugin() {
        com.sk89q.worldguard.bukkit.WorldGuardPlugin plugin = worldGuardHook.hookPlugin();
        return plugin != null ? plugin : com.sk89q.worldguard.bukkit.WorldGuardPlugin.inst();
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
        com.sk89q.worldguard.bukkit.WorldGuardPlugin wgPlugin = getWorldGuardPlugin();
        LocalPlayer localPlayer = player != null && wgPlugin != null
                ? wgPlugin.wrapPlayer(player)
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


        com.sk89q.worldguard.bukkit.WorldGuardPlugin wgPlugin = getWorldGuardPlugin();
        LocalPlayer localPlayer = victim != null && wgPlugin != null ? wgPlugin.wrapPlayer(victim) : null;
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
        com.sk89q.worldguard.bukkit.WorldGuardPlugin wgPlugin = getWorldGuardPlugin();
        LocalPlayer localPlayer = wgPlugin != null ? wgPlugin.wrapPlayer(player) : null;
        boolean render = regions.testState(null, FluffyWGFlags.ZONE_BARRIER_RENDER) &&
                !regions.testState(localPlayer, FluffyWGFlags.ENTER_ZONE_IN_COMBAT);
        boolean combat = worldGuardHook.main().getCombatManager().hasTags(player);

        return render && combat;
    }

    @Override
    public @Nullable BlockPlacementRule getBlockPlacementRule(@Nullable Player player, Location location) {
        StateFlag.State state = queryFlagValue(player, location, FluffyWGFlags.COMBAT_BLOCK_PLACEMENT);
        if (state == null) {
            return null;
        }
        return state == StateFlag.State.ALLOW ? BlockPlacementRule.ALLOW : BlockPlacementRule.DENY;
    }

    @Override
    public int getTemporaryBlockDecayTicks(@Nullable Player player, Location location) {
        Integer regionTicks = queryFlagValue(player, location, FluffyWGFlags.COMBAT_BLOCK_TIME);
        if (regionTicks != null && regionTicks > 0) {
            return regionTicks;
        }
        return super.getTemporaryBlockDecayTicks(player, location);
    }

    @Override
    public boolean canBuildWhileInCombat(Player player, Location location) {
        if (location == null || location.getWorld() == null) {
            return false;
        }
        return getBlockPlacementRule(player, location) == BlockPlacementRule.ALLOW;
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

        return getBlockPlacementRule(player, location) == BlockPlacementRule.ALLOW;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlaceBlock(PlaceBlockEvent event) {
        Event original = event.getOriginalEvent();
        boolean isRightClickInteract = original instanceof org.bukkit.event.player.PlayerInteractEvent interactEvent
                && interactEvent.getAction() == org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK;
        if (!(original instanceof BlockPlaceEvent)
                && !(original instanceof org.bukkit.event.player.PlayerBucketEmptyEvent)
                && !isRightClickInteract) {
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

        for (Block block : blocks) {
            if (getBlockPlacementRule(player, block.getLocation()) != BlockPlacementRule.ALLOW) {
                return;
            }
        }

        event.setResult(Event.Result.ALLOW);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onUseBlock(UseBlockEvent event) {
        Player player = event.getCause().getFirstPlayer();
        if (player == null || !fluffy.getCombatManager().hasTags(player)) {
            return;
        }
        List<Block> blocks = event.getBlocks();
        if (blocks.isEmpty()) {
            return;
        }

        boolean allAnchors = true;
        boolean allPlayerPlaced = true;
        for (Block block : blocks) {
            if (block.getType() != org.bukkit.Material.RESPAWN_ANCHOR) {
                allAnchors = false;
            }
            if (!isPlayerPlaced(block.getLocation())) {
                allPlayerPlaced = false;
            }
        }

        if (allAnchors) {
            for (Block block : blocks) {
                if (!canUseRespawnAnchorInCombat(player, block.getLocation())) {
                    return;
                }
            }
            event.setResult(Event.Result.ALLOW);
            return;
        }

        if (allPlayerPlaced) {
            for (Block block : blocks) {
                if (getBlockPlacementRule(player, block.getLocation()) != BlockPlacementRule.ALLOW) {
                    return;
                }
            }
            event.setResult(Event.Result.ALLOW);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onBreakBlock(BreakBlockEvent event) {
        Event original = event.getOriginalEvent();
        if (original instanceof BlockExplodeEvent blockExplodeEvent) {
            boolean isAllowedAnchor = blockExplodeEvent.getExplodedBlockState().getType() == org.bukkit.Material.RESPAWN_ANCHOR
                    && canUseRespawnAnchorInCombat(null, blockExplodeEvent.getBlock().getLocation());
            boolean hasPlayerPlaced = false;
            for (Block block : event.getBlocks()) {
                if (isPlayerPlaced(block.getLocation())) {
                    hasPlayerPlaced = true;
                    break;
                }
            }
            if (isAllowedAnchor || hasPlayerPlaced) {
                event.getBlocks().removeIf(block -> {
                    Location loc = block.getLocation();
                    return !isPlayerPlaced(loc) && !(canDo(loc, Flags.BUILD) && canDo(loc, Flags.OTHER_EXPLOSION));
                });
                event.setResult(Event.Result.ALLOW);
            }
            return;
        }

        if (original instanceof org.bukkit.event.entity.EntityExplodeEvent entityExplodeEvent) {
            boolean hasPlayerPlaced = false;
            for (Block block : event.getBlocks()) {
                if (isPlayerPlaced(block.getLocation())) {
                    hasPlayerPlaced = true;
                    break;
                }
            }
            if (hasPlayerPlaced) {
                StateFlag explosionFlag = getExplosionFlag(entityExplodeEvent.getEntityType());
                event.getBlocks().removeIf(block -> {
                    Location loc = block.getLocation();
                    return !isPlayerPlaced(loc) && !(canDo(loc, Flags.BUILD) && canDo(loc, explosionFlag));
                });
                event.setResult(Event.Result.ALLOW);
            }
            return;
        }

        if (original instanceof BlockPlaceEvent) {
            Player player = event.getCause().getFirstPlayer();
            if (player == null || !fluffy.getCombatManager().hasTags(player)) {
                return;
            }
            List<Block> blocks = event.getBlocks();
            if (blocks.isEmpty()) {
                return;
            }
            for (Block block : blocks) {
                if (getBlockPlacementRule(player, block.getLocation()) != BlockPlacementRule.ALLOW) {
                    return;
                }
            }
            event.setResult(Event.Result.ALLOW);
            return;
        }

        if (!(original instanceof BlockBreakEvent)
                && !(original instanceof org.bukkit.event.player.PlayerInteractEvent)
                && !(original instanceof org.bukkit.event.player.PlayerBucketFillEvent)) {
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

        for (Block block : blocks) {
            Location loc = block.getLocation();
            if (!isPlayerPlaced(loc) || getBlockPlacementRule(player, loc) != BlockPlacementRule.ALLOW) {
                return;
            }
        }

        event.setResult(Event.Result.ALLOW);
    }

    private StateFlag getExplosionFlag(org.bukkit.entity.EntityType entityType) {
        if (entityType == null) {
            return Flags.OTHER_EXPLOSION;
        }
        return switch (entityType) {
            case TNT, TNT_MINECART -> Flags.TNT;
            case CREEPER -> Flags.CREEPER_EXPLOSION;
            case FIREBALL, SMALL_FIREBALL, GHAST -> Flags.GHAST_FIREBALL;
            case WITHER, WITHER_SKULL -> Flags.WITHER_DAMAGE;
            default -> Flags.OTHER_EXPLOSION;
        };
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
        com.sk89q.worldguard.bukkit.WorldGuardPlugin wgPlugin = getWorldGuardPlugin();
        if (player == null || wgPlugin == null) {
            return canDo(location, Flags.BUILD);
        }

        LocalPlayer localPlayer = wgPlugin.wrapPlayer(player);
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
