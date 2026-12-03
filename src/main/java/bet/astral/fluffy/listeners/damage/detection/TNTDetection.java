package bet.astral.fluffy.listeners.damage.detection;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import bet.astral.fluffy.api.events.damage.combat.CombatDamageUsingTNTEvent;
import bet.astral.fluffy.api.events.damage.precombat.PreCombatDamageUsingTNTEvent;
import bet.astral.fluffy.listeners.BeginCombatListener;
import bet.astral.fluffy.listeners.IgnoreRegistration;
import bet.astral.fluffy.listeners.damage.detection.block.AnchorDetection;
import bet.astral.fluffy.listeners.damage.detection.block.BedDetection;
import bet.astral.fluffy.listeners.damage.detection.entity.CrystalDetection;
import bet.astral.more4j.tuples.Pair;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import com.jeff_media.morepersistentdatatypes.DataType;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.RespawnAnchor;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.TNTPrimeEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.projectiles.BlockProjectileSource;
import org.bukkit.projectiles.ProjectileSource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@IgnoreRegistration
public class TNTDetection implements Listener {
    public static final NamespacedKey FLUFFY_TNT_PRIMER_ENTITY = new NamespacedKey("fluffy", "tnt_primer_entity");
    public static final NamespacedKey FLUFFY_TNT_PRIMER_BLOCK = new NamespacedKey("fluffy", "tnt_primer_block");
    public static final NamespacedKey FLUFFY_TNT_LOCATION = new NamespacedKey("fluffy", "tnt_location");

    protected final Map<UUID, UUID> crystalOwners = new ConcurrentHashMap<>();
    public final Map<TNTPrimed, TNTPrimed> tntOwners = new ConcurrentHashMap<>();
    public final Map<TNTPrimed, UUID> anchorOwners = new ConcurrentHashMap<>();
    public final Map<TNTPrimed, UUID> bedOwners = new ConcurrentHashMap<>();
    public final Map<TNTPrimed, UUID> fireOwners = new ConcurrentHashMap<>();
    protected final Map<Location, Entity> primers = new ConcurrentHashMap<>();
    private final Map<Location, Block> blockPrimers = new ConcurrentHashMap<>();
    private static final Map<Location, Pair<Long, Block>> CACHED_BLOCK_PRIMERS = new ConcurrentHashMap<>();

    private final FluffyCombat fluffy;
    private final CrystalDetection crystalDetection;

    public TNTDetection(FluffyCombat fluffy, CrystalDetection crystalDetection) {
        this.fluffy = fluffy;
        this.crystalDetection = crystalDetection;
    }

    public static void setTNTPrimer(@NotNull Player player, @NotNull TNTPrimed primed) {
        PersistentDataContainer container = primed.getPersistentDataContainer();
        container.set(FLUFFY_TNT_PRIMER_ENTITY, DataType.UUID, player.getUniqueId());
    }

    @Nullable
    public static EntityType type(@NotNull TNTPrimed tntPrimed) {
        PersistentDataContainer container = tntPrimed.getPersistentDataContainer();
        UUID who = container.get(FLUFFY_TNT_PRIMER_ENTITY, DataType.UUID);
        if (who == null) {
            return null;
        }
        Entity entity = tntPrimed.getWorld().getEntity(who);
        if (entity == null) {
            return null;
        }
        return entity.getType();
    }

    @Nullable
    private static Object getPrimer(@NotNull TNTPrimed tntPrimed) {
        PersistentDataContainer container = tntPrimed.getPersistentDataContainer();
        UUID who = container.get(FLUFFY_TNT_PRIMER_ENTITY, DataType.UUID);
        if (who == null) {
            Location location = container.get(FLUFFY_TNT_PRIMER_BLOCK, DataType.LOCATION);
            if (location == null) {
                return null;
            }
            Pair<Long, Block> cachedType = CACHED_BLOCK_PRIMERS.get(location);
            if (cachedType == null) {
                return null;
            }
            if (System.currentTimeMillis() - cachedType.getFirst() > 8000) {
                CACHED_BLOCK_PRIMERS.remove(location);
                return null;
            }
            return cachedType.getSecond();
        }
        return tntPrimed.getWorld().getEntity(who);
    }

    public static @Nullable Block getBlockPrimer(TNTPrimed tntPrimed) {
        Object obj = getPrimer(tntPrimed);
        if (!(obj instanceof Block)) {
            return null;
        }
        return (Block) obj;
    }

    public static @Nullable Entity getEntityPrimer(TNTPrimed tntPrimed) {
        Object obj = getPrimer(tntPrimed);
        if (!(obj instanceof Entity)) {
            return null;
        }
        return (Entity) obj;
    }

    @Nullable
    public static Object getStartingEntityPrimer(TNTPrimed tntPrimed) {
        if (tntPrimed == null) {
            return null;
        }
        FluffyCombat fluffy = FluffyCombat.getPlugin(FluffyCombat.class);
        TNTDetection tntDetection = fluffy.getTntDetection();
        if (tntDetection == null) {
            return null;
        }
        Object obj = getPrimer(tntPrimed);
        if (obj instanceof Block block) {
            BlockData blockData = block.getBlockData();
            if (blockData instanceof RespawnAnchor) {
                UUID anchorOwner = tntDetection.anchorOwners.get(tntPrimed);
                return anchorOwner != null ? fluffy.getServer().getOfflinePlayer(anchorOwner) : null;
            } else if (blockData instanceof Bed) {
                UUID bedOwner = tntDetection.bedOwners.get(tntPrimed);
                return bedOwner != null ? fluffy.getServer().getOfflinePlayer(bedOwner) : null;
            } else if (DetectionHelper.isAny(blockData.getMaterial(), DetectionHelper.FIRE_BLOCKS)) {
                UUID owner = tntDetection.fireOwners.get(tntPrimed);
                return owner != null ? fluffy.getServer().getOfflinePlayer(owner) : null;
            }
        } else if (obj instanceof Entity entity) {
            switch (entity) {
                case LivingEntity livingEntity -> {
                    return livingEntity;
                }
                case Projectile projectile -> {
                    ProjectileSource source = projectile.getShooter();
                    if (source instanceof BlockProjectileSource) {
                        return null;
                    }
                    return source;
                }
                case TNTPrimed tnt -> {
                    TNTPrimed parentTnt = tntDetection.tntOwners.get(tnt);
                    return parentTnt != null ? getStartingEntityPrimer(parentTnt) : null;
                }
                case EnderCrystal enderCrystal -> {
                    CrystalDetection crystalDetect = fluffy.getCrystalDetection();
                    CrystalDetection.CrystalTag detected = crystalDetect != null ? crystalDetect.detectionMap.get(enderCrystal) : null;

                    if (detected == null) {
                        UUID owner = tntDetection.crystalOwners.get(entity.getUniqueId());
                        if (owner == null) {
                            return null;
                        }
                        Entity ownerEntity = fluffy.getServer().getPlayer(owner);
                        if (ownerEntity == null) {
                            ownerEntity = fluffy.getServer().getEntity(owner);
                            if (ownerEntity == null) {
                                OfflinePlayer player = fluffy.getServer().getOfflinePlayer(owner);
                                if (!player.hasPlayedBefore() && !player.isOnline()) {
                                    return null;
                                }
                                return player;
                            }
                        }
                        return ownerEntity;
                    }

                    if (detected.entity() instanceof Projectile projectile) {
                        if (projectile.getShooter() instanceof BlockProjectileSource) {
                            return null;
                        }
                        return projectile.getShooter();
                    }
                    return detected.entity();
                }
                default -> {
                }
            }
        }
        return null;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onTNTPrime(TNTPrimeEvent event) {
        if (!fluffy.getCombatConfig().isTNTDetection()) {
            return;
        }
        Location locCenterBlock = event.getBlock().getLocation().toBlockLocation();

        if (event.getCause() == TNTPrimeEvent.PrimeCause.EXPLOSION) {
            if (event.getPrimingBlock() != null) {
                Block block = event.getPrimingBlock();
                BlockData blockData = block.getBlockData();
                Location location = block.getLocation();
                Location blockLocation = location.toBlockLocation();

                blockPrimers.put(locCenterBlock, block);
                DetectionHelper.timedRemovalKeyIfSameValue(fluffy, blockPrimers, locCenterBlock, block, 150);
                if (blockData instanceof RespawnAnchor || blockData instanceof Bed) {
                    DetectionHelper.timedRemovalKeyIfSameValue(fluffy, blockPrimers, blockLocation, block, 150);
                    blockPrimers.put(blockLocation, block);
                }
            }

            Entity entity = event.getPrimingEntity();
            switch (entity) {
                case null -> {
                }
                case EnderCrystal crystal -> {
                    primers.put(locCenterBlock, crystal);
                    DetectionHelper.timedRemovalKeyIfSameValue(fluffy, primers, locCenterBlock, crystal, 150);
                }
                case TNTPrimed tnt -> {
                    primers.put(locCenterBlock, tnt);
                    DetectionHelper.timedRemovalKeyIfSameValue(fluffy, primers, locCenterBlock, tnt, 150);
                }
                case Projectile projectile -> {
                    if (projectile.getShooter() instanceof Entity shooterEntity) {
                        primers.put(locCenterBlock, shooterEntity);
                        DetectionHelper.timedRemovalKeyIfSameValue(fluffy, primers, locCenterBlock, shooterEntity, 150);
                    }
                }
                default -> {
                }
            }
        } else if (event.getCause() == TNTPrimeEvent.PrimeCause.PROJECTILE
                || event.getCause() == TNTPrimeEvent.PrimeCause.PLAYER
                || event.getCause() == TNTPrimeEvent.PrimeCause.BLOCK_BREAK) {
            Entity primingEntity = event.getPrimingEntity();
            if (primingEntity != null) {
                primers.put(locCenterBlock, primingEntity);
                DetectionHelper.timedRemovalKeyIfSameValue(fluffy, primers, locCenterBlock, primingEntity, 150);
            }
        } else if (event.getCause() == TNTPrimeEvent.PrimeCause.FIRE) {
            Block block = event.getPrimingBlock();
            if (block == null) {
                return;
            }
            @Nullable
            UUID owner = DetectionHelper.getBlockOwner(block);
            if (owner == null) {
                return;
            }
            Location location = block.getLocation().toBlockLocation();
            blockPrimers.put(location, block);
            DetectionHelper.timedRemovalKeyIfSameValue(fluffy, blockPrimers, locCenterBlock, block, 150);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    private void onTNTSPawn(@NotNull EntitySpawnEvent event) {
        if (!fluffy.getCombatConfig().isTNTDetection()) {
            return;
        }
        if (event.getEntity() instanceof TNTPrimed tnt) {
            Location location = tnt.getLocation().toBlockLocation();
            PersistentDataContainer container = tnt.getPersistentDataContainer();
            container.set(FLUFFY_TNT_LOCATION, DataType.LOCATION, location);

            Entity entity = primers.get(location);
            switch (entity) {
                case null -> {
                    Block block = blockPrimers.get(location);
                    if (block == null) {
                        return;
                    }
                    BlockData blockData = block.getBlockData();
                    Location mid = block.getLocation().toBlockLocation();
                    if (blockData instanceof RespawnAnchor) {
                        AnchorDetection anchorDetection = fluffy.getAnchorDetection();
                        if (anchorDetection != null) {
                            AnchorDetection.AnchorTag owner = anchorDetection.detectionMap.get(mid);
                            if (owner != null && owner.owner() != null) {
                                anchorOwners.put(tnt, owner.owner().getUniqueId());
                                DetectionHelper.timedRemovalKey(fluffy, anchorOwners, tnt, 150);
                            }
                        }
                    }
                    if (blockData instanceof Bed) {
                        blockPrimers.put(mid, block);
                        BedDetection bedDetection = fluffy.getBedDetection();
                        if (bedDetection != null) {
                            BedDetection.BedTag owner = bedDetection.detectionMap.get(mid);
                            if (owner != null && owner.owner() != null) {
                                bedOwners.put(tnt, owner.owner().getUniqueId());
                                DetectionHelper.timedRemovalKey(fluffy, bedOwners, tnt, 150);
                            }
                        }
                    }
                    if (DetectionHelper.isAny(blockData.getMaterial(), DetectionHelper.FIRE_BLOCKS)) {
                        @Nullable UUID owner = DetectionHelper.getBlockOwner(block);
                        if (owner == null) {
                            return;
                        }
                        fireOwners.put(tnt, owner);
                        DetectionHelper.timedRemovalKey(fluffy, fireOwners, tnt, 150);
                    }
                    blockPrimers.remove(location);
                    container.set(FLUFFY_TNT_PRIMER_BLOCK, DataType.LOCATION, block.getLocation());

                    Pair<Long, Block> data = Pair.immutable(System.currentTimeMillis(), block);
                    CACHED_BLOCK_PRIMERS.put(block.getLocation(), data);
                    DetectionHelper.timedRemovalKeyIfSameValue(fluffy, CACHED_BLOCK_PRIMERS, block.getLocation(), data, 150);
                    return;
                }
                case TNTPrimed tntPrimed -> {
                    tntOwners.put(tnt, tntPrimed);
                    DetectionHelper.timedRemovalKey(fluffy, tntOwners, tnt, 100);
                }
                case EnderCrystal crystal -> {
                    if (crystalDetection != null) {
                        CrystalDetection.CrystalTag owner = crystalDetection.detectionMap.get(crystal);
                        if (owner != null && owner.entity() != null) {
                            crystalOwners.put(entity.getUniqueId(), owner.entity().getUniqueId());
                            UUID id = entity.getUniqueId();
                            DetectionHelper.timedRemovalKey(fluffy, crystalOwners, id, 100);
                        }
                    }
                }
                default -> {
                }
            }
            primers.remove(location);
            container.set(FLUFFY_TNT_PRIMER_ENTITY, DataType.UUID, entity.getUniqueId());
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    private void onEntityRemove(@NotNull EntityRemoveFromWorldEvent event) {
        if (event.getEntity() instanceof TNTPrimed tnt) {
            Location location = tnt.getPersistentDataContainer().get(FLUFFY_TNT_LOCATION, DataType.LOCATION);
            if (location != null) {
                blockPrimers.remove(location);
                primers.remove(location);
            }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    private void onTNTDamage(@NotNull EntityDamageByEntityEvent event) {
        if (!fluffy.getCombatConfig().isTNTDetection()) {
            return;
        }
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        if (event.getDamager() instanceof TNTPrimed tnt) {
            PersistentDataContainer container = tnt.getPersistentDataContainer();
            UUID owner = container.get(FLUFFY_TNT_PRIMER_ENTITY, DataType.UUID);
            if (owner != null) {
                Object value = getStartingEntityPrimer(tnt);
                if (value == null) {
                    return;
                }
                if (value instanceof OfflinePlayer attacker) {
                    if (!fluffy.getCombatConfig().isTNTDetection()) {
                        return;
                    }

                    PreCombatDamageUsingTNTEvent preDamageEvent = new PreCombatDamageUsingTNTEvent(
                            fluffy, victim, attacker, null, tnt);
                    preDamageEvent.callEvent();
                    if (preDamageEvent.isCancelled()) {
                        event.setCancelled(true);
                        return;
                    }


                    BeginCombatListener.handle(victim, attacker, null, CombatCause.TNT, null, event.getFinalDamage());
                    CombatTag combatTag = fluffy.getCombatManager().getLatest(victim);
                    if (combatTag == null) {
                        return;
                    }
                    CombatDamageUsingTNTEvent damageEvent = new CombatDamageUsingTNTEvent(
                            fluffy, combatTag, victim, attacker, null, tnt);
                    damageEvent.callEvent();
                }
            }
        }
    }
}
