package bet.astral.fluffy.listeners.region;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.events.CombatTagEndEvent;
import bet.astral.fluffy.api.events.player.PlayerCombatFullEndEvent;
import bet.astral.fluffy.manager.RegionManager;
import bet.astral.fluffy.manager.RegionManager.BlockPlacementRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDropItemEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CombatBlockPlacementListener implements Listener {
    private record FallingBlockInfo(UUID ownerId, long expiresAtMillis) {}

    private final FluffyCombat fluffyCombat;
    private final Map<UUID, FallingBlockInfo> trackedFallingBlocks = new ConcurrentHashMap<>();

    public CombatBlockPlacementListener(FluffyCombat fluffyCombat) {
        this.fluffyCombat = fluffyCombat;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (!fluffyCombat.getCombatManager().hasTags(player)) {
            return;
        }

        RegionManager regionManager = fluffyCombat.getRegionManager();
        if (event instanceof BlockMultiPlaceEvent multiPlaceEvent) {
            List<BlockState> states = multiPlaceEvent.getReplacedBlockStates();
            boolean allOverrideAllowed = true;
            for (BlockState state : states) {
                Location loc = state.getLocation();
                BlockPlacementRule rule = regionManager.getBlockPlacementRule(player, loc);
                if (rule == BlockPlacementRule.DENY || !regionManager.canBuildWhileInCombat(player, loc)) {
                    event.setCancelled(true);
                    return;
                }
                if (rule != BlockPlacementRule.ALLOW && rule != BlockPlacementRule.ALLOW_TEMPORARY
                        && regionManager.canBuild(player, loc)) {
                    allOverrideAllowed = false;
                }
            }
            if (event.isCancelled() && allOverrideAllowed && event.canBuild()) {
                event.setBuild(true);
                event.setCancelled(false);
            }
            return;
        }

        Location location = event.getBlock().getLocation();
        BlockPlacementRule rule = regionManager.getBlockPlacementRule(player, location);
        if (rule == BlockPlacementRule.DENY || !regionManager.canBuildWhileInCombat(player, location)) {
            event.setCancelled(true);
            return;
        }

        if (event.isCancelled() && event.canBuild()
                && (rule == BlockPlacementRule.ALLOW
                || rule == BlockPlacementRule.ALLOW_TEMPORARY
                || (!regionManager.canBuild(player, location) && regionManager.canBuildWhileInCombat(player, location)))) {
            event.setBuild(true);
            event.setCancelled(false);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlaceMonitor(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (!fluffyCombat.getCombatManager().hasTags(player)) {
            return;
        }

        RegionManager regionManager = fluffyCombat.getRegionManager();
        if (event instanceof BlockMultiPlaceEvent multiPlaceEvent) {
            for (BlockState replacedState : multiPlaceEvent.getReplacedBlockStates()) {
                Location loc = replacedState.getLocation();
                if (shouldTrackTemporary(regionManager, player, loc)) {
                    regionManager.markAsPlayerPlaced(player, loc, replacedState.getBlockData());
                }
            }
            return;
        }

        Location location = event.getBlock().getLocation();
        if (shouldTrackTemporary(regionManager, player, location)) {
            regionManager.markAsPlayerPlaced(player, location, event.getBlockReplacedState().getBlockData());
        }
    }

    private boolean shouldTrackTemporary(RegionManager regionManager, Player player, Location location) {
        BlockPlacementRule rule = regionManager.getBlockPlacementRule(player, location);
        if (rule != null) {
            return rule == BlockPlacementRule.ALLOW_TEMPORARY;
        }
        return !regionManager.canBuild(player, location) && regionManager.canBuildWhileInCombat(player, location);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawnAnchorInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null || clickedBlock.getType() != Material.RESPAWN_ANCHOR) {
            return;
        }

        Player player = event.getPlayer();
        RegionManager regionManager = fluffyCombat.getRegionManager();
        Location loc = clickedBlock.getLocation();
        boolean inCombat = fluffyCombat.getCombatManager().hasTags(player);
        if (!inCombat && !regionManager.isPlayerPlaced(loc)) {
            return;
        }

        if (!regionManager.canUseRespawnAnchorInCombat(player, loc)) {
            if (inCombat) {
                event.setCancelled(true);
            }
            return;
        }

        if (event.useInteractedBlock() == Event.Result.DENY) {
            event.setUseInteractedBlock(Event.Result.ALLOW);
            event.setUseItemInHand(Event.Result.ALLOW);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawnAnchorExplodeAllow(BlockExplodeEvent event) {
        if (event.getExplodedBlockState().getType() != Material.RESPAWN_ANCHOR) {
            return;
        }

        RegionManager regionManager = fluffyCombat.getRegionManager();
        Location anchorLocation = event.getBlock().getLocation();
        if (!regionManager.canUseRespawnAnchorInCombat(null, anchorLocation)) {
            return;
        }

        if (event.isCancelled()) {
            event.blockList().removeIf(block -> !regionManager.isPlayerPlaced(block.getLocation()));
            event.setCancelled(false);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawnAnchorDamageAllow(EntityDamageByBlockEvent event) {
        if (!event.isCancelled()) {
            return;
        }
        BlockState damagerState = event.getDamagerBlockState();
        if (damagerState == null || damagerState.getType() != Material.RESPAWN_ANCHOR) {
            return;
        }

        RegionManager regionManager = fluffyCombat.getRegionManager();
        Location anchorLocation = damagerState.getLocation();
        if (!regionManager.canUseRespawnAnchorInCombat(null, anchorLocation)) {
            return;
        }

        if (event.getEntity() instanceof Player victim
                && !regionManager.canEnterCombat(victim, victim.getLocation())) {
            return;
        }

        event.setCancelled(false);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBlockBreak(BlockBreakEvent event) {
        RegionManager regionManager = fluffyCombat.getRegionManager();
        Location location = event.getBlock().getLocation();
        if (!regionManager.isPlayerPlaced(location)) {
            return;
        }

        Player player = event.getPlayer();
        if (fluffyCombat.getCombatManager().hasTags(player)
                && regionManager.getBlockPlacementRule(player, location) == BlockPlacementRule.DENY) {
            return;
        }

        if (event.isCancelled()) {
            event.setCancelled(false);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreakMonitor(BlockBreakEvent event) {
        RegionManager regionManager = fluffyCombat.getRegionManager();
        Block block = event.getBlock();
        Location location = block.getLocation();
        if (regionManager.untrackPlacedBlock(location, true) != null) {
            BlockData data = block.getBlockData();
            if (data instanceof Bed bed) {
                BlockFace otherFace = bed.getPart() == Bed.Part.FOOT ? bed.getFacing() : bed.getFacing().getOppositeFace();
                regionManager.untrackPlacedBlock(block.getRelative(otherFace).getLocation(), true);
            } else if (data instanceof Bisected bisected
                    && !(data instanceof Stairs)
                    && !(data instanceof TrapDoor)) {
                BlockFace otherFace = bisected.getHalf() == Bisected.Half.BOTTOM ? BlockFace.UP : BlockFace.DOWN;
                regionManager.untrackPlacedBlock(block.getRelative(otherFace).getLocation(), true);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        RegionManager regionManager = fluffyCombat.getRegionManager();
        for (Block block : event.blockList()) {
            regionManager.untrackPlacedBlock(block.getLocation(), true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        RegionManager regionManager = fluffyCombat.getRegionManager();
        regionManager.untrackPlacedBlock(event.getBlock().getLocation(), true);
        for (Block block : event.blockList()) {
            regionManager.untrackPlacedBlock(block.getLocation(), true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        RegionManager regionManager = fluffyCombat.getRegionManager();
        if (regionManager.isPlayerPlaced(event.getBlock().getLocation())) {
            event.setCancelled(true);
            return;
        }
        for (Block block : event.getBlocks()) {
            if (regionManager.isPlayerPlaced(block.getLocation())) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        RegionManager regionManager = fluffyCombat.getRegionManager();
        if (regionManager.isPlayerPlaced(event.getBlock().getLocation())) {
            event.setCancelled(true);
            return;
        }
        for (Block block : event.getBlocks()) {
            if (regionManager.isPlayerPlaced(block.getLocation())) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        if (!(event.getEntity() instanceof FallingBlock fallingBlock)) {
            return;
        }

        RegionManager regionManager = fluffyCombat.getRegionManager();
        Location blockLocation = event.getBlock().getLocation();

        if (event.getTo().isAir()) {
            RegionManager.PlacedBlock placed = regionManager.untrackPlacedBlock(blockLocation, true);
            if (placed != null) {
                trackedFallingBlocks.put(
                        fallingBlock.getUniqueId(),
                        new FallingBlockInfo(placed.getOwnerId(), placed.getExpiresAtMillis())
                );
            }
        } else {
            FallingBlockInfo info = trackedFallingBlocks.remove(fallingBlock.getUniqueId());
            if (info != null) {
                long now = System.currentTimeMillis();
                boolean expired = info.expiresAtMillis() > 0 && now >= info.expiresAtMillis();
                boolean combatEnded = !fluffyCombat.getCombatManager().hasTags(info.ownerId());
                if (expired || combatEnded
                        || regionManager.getBlockPlacementRule(null, blockLocation) == BlockPlacementRule.DENY) {
                    fallingBlock.setDropItem(false);
                    event.setCancelled(true);
                    return;
                }

                int remainingTicks = info.expiresAtMillis() > 0
                        ? Math.max(1, (int) ((info.expiresAtMillis() - now + 49L) / 50L))
                        : -1;
                regionManager.markAsPlayerPlaced(
                        info.ownerId(),
                        blockLocation,
                        event.getBlock().getBlockData(),
                        remainingTicks
                );
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFallingBlockDropItem(EntityDropItemEvent event) {
        if (event.getEntity() instanceof FallingBlock fallingBlock) {
            trackedFallingBlocks.remove(fallingBlock.getUniqueId());
        }
    }

    @EventHandler
    public void onCombatFullEnd(PlayerCombatFullEndEvent event) {
        if (event.getPlayer() != null) {
            fluffyCombat.getRegionManager().clearPlacedBlocks(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onCombatTagEnd(CombatTagEndEvent event) {
        if (event.getCombatTag() == null) {
            return;
        }
        UUID victimId = event.getCombatTag().getVictim() != null ? event.getCombatTag().getVictim().getUniqueId() : null;
        if (victimId != null && !fluffyCombat.getCombatManager().hasTags(victimId)) {
            fluffyCombat.getRegionManager().clearPlacedBlocks(victimId);
        }

        UUID attackerId = event.getCombatTag().getAttacker() != null ? event.getCombatTag().getAttacker().getUniqueId() : null;
        if (attackerId != null && !fluffyCombat.getCombatManager().hasTags(attackerId)) {
            fluffyCombat.getRegionManager().clearPlacedBlocks(attackerId);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!fluffyCombat.getCombatManager().hasTags(player)) {
            fluffyCombat.getRegionManager().clearPlacedBlocks(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        fluffyCombat.getRegionManager().clearPlacedBlocks(event.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent event) {
        fluffyCombat.getRegionManager().handleChunkLoad(event.getChunk());
    }
}
