package bet.astral.fluffy.listeners;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.user.BlockCombatUser;
import bet.astral.fluffy.api.CombatCause;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import bet.astral.fluffy.api.combat.user.CombatUser;
import bet.astral.fluffy.api.events.CombatEnterEvent;
import bet.astral.fluffy.api.events.damage.precombat.PreCombatDamageEvent;
import bet.astral.fluffy.api.events.damage.precombat.PreCombatDamageUsingCustomBlockEvent;
import bet.astral.fluffy.api.events.damage.precombat.PreCombatDamageUsingCustomEntityEvent;
import bet.astral.fluffy.listeners.damage.detection.DetectionHelper;
import bet.astral.fluffy.manager.BlockUserManager;
import bet.astral.fluffy.manager.CombatManager;
import bet.astral.fluffy.messenger.Placeholders;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.Messenger;
import bet.astral.messenger.v2.placeholder.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.projectiles.BlockProjectileSource;
import org.bukkit.projectiles.ProjectileSource;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static bet.astral.fluffy.FluffyCombat.PROJECTILE_ITEM_KEY;
import static org.bukkit.event.entity.EntityDamageEvent.DamageCause.*;
import static org.bukkit.persistence.PersistentDataType.BYTE_ARRAY;

/**
 * @author Antritus
 * @since 1.0-SNAPSHOT
 */
public class BeginCombatListener implements Listener {
    private final FluffyCombat combat;

    public BeginCombatListener(FluffyCombat combat) {
        this.combat = combat;
    }

    public static boolean isAny(EntityDamageEvent.DamageCause damageCause, EntityDamageEvent.DamageCause... causes) {
        for (EntityDamageEvent.DamageCause cause : causes) {
            if (cause == damageCause) {
                return true;
            }
        }
        return false;
    }

    public static void handle(Player victim, OfflinePlayer attacker, Block damageBlock, CombatCause combatCause, double damageDealt) {
        handle(victim, attacker, damageBlock, combatCause, null, damageDealt);
    }

    public static void handle(Player victim, OfflinePlayer attacker, Block damageBlock, CombatCause combatCause, ItemStack itemStack, double damageDealt) {
        handle(victim, attacker, combatCause, damageBlock, itemStack, false, damageDealt);
    }

    public static boolean cannotEnterCombat(Player player) {
        if (player == null) {
            return true;
        }
        FluffyCombat fluffyCombat = FluffyCombat.getPlugin(FluffyCombat.class);

        // If getPlayer is an NPC but not a fluffy combat logger NPC, they cannot enter combat
        if (fluffyCombat.getNpcManager().isNPC(player) && !fluffyCombat.getNpcManager().isFluffyNPC(player)) {
            return true;
        }

        // Make sure regions protect the players
        if (fluffyCombat.getRegionManager().isWithinNoCombatRegion(player.getLocation())) {
            return true;
        }

        return !fluffyCombat.getRegionManager().canEnterCombat(player, player.getLocation());
    }

    public static void handle(Player victim, OfflinePlayer attacker, CombatCause combatCause, Block damageBlock, ItemStack itemStack, boolean fireTicks, double damageDealt) {
        if (FluffyCombat.emergencyStop) {
            return;
        }
        if (victim == null || attacker == null) {
            return;
        }

        if (victim.getUniqueId().equals(attacker.getUniqueId()) && !FluffyCombat.debug) {
            return;
        }

        if (cannotEnterCombat(victim)) {
            return;
        }

        FluffyCombat fluffy = FluffyCombat.getPlugin(FluffyCombat.class);
        CombatManager cM = fluffy.getCombatManager();
        Messenger mm = fluffy.getMessenger();
        List<Placeholder> placeholders = new LinkedList<>(Placeholders.combatPlaceholders(victim, attacker, combatCause, itemStack));
        if (!cM.hasTags(victim) && !fluffy.getNpcManager().isNPC(victim)) {
            mm.message(victim, Translations.COMBAT_ENTER_VICTIM, placeholders);
        }
        if (!cM.hasTags(attacker) && !fluffy.getNpcManager().isNPC(attacker)) {
            if (attacker.isOnline()) {
                mm.message(attacker, Translations.COMBAT_ENTER_ATTACKER, placeholders);
            }
        }

        CombatTag tag = cM.getTag(victim, attacker);
        if (tag == null) {
            tag = fluffy.getCombatManager().create(victim, attacker);
            CombatEnterEvent enterEvent = new CombatEnterEvent(fluffy, tag);
            enterEvent.callEvent();
            fluffy.getHookManager().onCombatBegin(victim, attacker);
        } else {
            fluffy.getHookManager().onCombatUpdate(victim, attacker);
        }

        tag.setDamageDealt(attacker, tag.getDamageDealt(attacker) + damageDealt);

        if (victim.getUniqueId().equals(tag.getVictim().getUniqueId())) {
            tag.setVictimCombatCause(combatCause);
        } else {
            tag.setAttackerCombatCause(combatCause);
        }
        tag.resetTicks();
        if (attacker.getUniqueId().equals(tag.getAttacker().getUniqueId())) {
            tag.setAttackerWeapon(itemStack);
        } else {
            tag.setVictimWeapon(itemStack);
        }
        if (combatCause == CombatCause.FIRE || combatCause == CombatCause.LAVA) {
            CombatUser user = tag.getUser(victim);
            if (user != null) {
                user.setLastFireDamage(attacker.getUniqueId());
            }
            if (damageBlock != null) {
                if (victim.getUniqueId().equals(tag.getVictim().getUniqueId())) {
                    tag.setLastVictimBlockDamage(damageBlock);
                } else {
                    tag.setLastAttackerBlockDamage(damageBlock);
                }
            }
        } else if (itemStack != null && (itemStack.containsEnchantment(Enchantment.FIRE_ASPECT) && combatCause == CombatCause.MELEE
                || itemStack.getType() == Material.BOW && itemStack.containsEnchantment(Enchantment.FLAME))) {
            CombatUser user = tag.getUser(victim);
            if (user != null) {
                user.setLastFireDamage(attacker.getUniqueId());
            }
        } else if (fireTicks) {
            CombatUser user = tag.getUser(victim);
            if (user != null) {
                user.setLastFireDamage(attacker.getUniqueId());
            }
        }
    }

    public static void handle(Player victim, Block attacker, CombatCause combatCause) {
        handle(victim, attacker, combatCause, null);
    }

    public static void handle(Player victim, Block attacker, CombatCause combatCause, @Nullable ItemStack itemStack) {
        if (FluffyCombat.emergencyStop) {
            return;
        }
        if (victim == null || attacker == null) {
            return;
        }

        if (victim.isDead()) {
            return;
        }
        if (cannotEnterCombat(victim)) {
            return;
        }

        FluffyCombat combat = FluffyCombat.getPlugin(FluffyCombat.class);
        BlockUserManager blockUserManager = combat.getBlockUserManager();

        if (blockUserManager.getUser(attacker.getLocation()) == null ||
                !Objects.requireNonNull(blockUserManager.getUser(attacker.getLocation())).isAlive()) {
            blockUserManager.create(attacker);
        }
        BlockCombatUser blockUser = blockUserManager.getUser(attacker.getLocation());
        if (blockUser != null) {
            handle(victim, blockUser, combatCause, itemStack);
        }
    }

    public static void handle(Player victim, BlockCombatUser attacker, CombatCause combatCause) {
        handle(victim, attacker, combatCause, null);
    }

    public static void handle(Player victim, BlockCombatUser attacker, CombatCause combatCause, @Nullable ItemStack itemStack) {
        if (FluffyCombat.emergencyStop) {
            return;
        }
        if (victim == null || attacker == null) {
            return;
        }

        if (victim.isDead()) {
            return;
        }
        if (cannotEnterCombat(victim)) {
            return;
        }

        FluffyCombat fluffy = FluffyCombat.getPlugin(FluffyCombat.class);

        CombatManager cM = fluffy.getCombatManager();
        Messenger mm = fluffy.getMessenger();
        if (!cM.hasTags(victim)) {
            Placeholder[] placeholders = Placeholders.combatPlaceholders(victim, null, combatCause, itemStack).toArray(Placeholder[]::new);
            mm.message(victim, Translations.COMBAT_ENTER_VICTIM, placeholders);
        }
        CombatTag tag = cM.getTag(victim, attacker);
        if (tag == null) {
            tag = fluffy.getCombatManager().create(victim, attacker);
        }

        if (tag != null) {
            tag.setLastVictimBlockDamage(attacker.getBlock());
            tag.setVictimCombatCause(combatCause);
            tag.resetTicks();
            CombatEnterEvent enterEvent = new CombatEnterEvent(fluffy, tag);
            enterEvent.callEvent();

            fluffy.getHookManager().onCombatBegin(victim, attacker.getBlock());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    private void onEntityBlockDamageEvent(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        if (event.getCause() == FIRE) {
            Block nearest = DetectionHelper.findNearestOwnedBlock(victim, Material.FIRE, Material.SOUL_FIRE);
            if (nearest == null) {
                return;
            }
            UUID owner = DetectionHelper.getBlockOwner(nearest);
            if (owner == null) {
                return;
            }

            Material material = nearest.getType();
            if (material == Material.FIRE || material == Material.SOUL_FIRE) {
                OfflinePlayer attacker = Bukkit.getOfflinePlayer(owner);

                PreCombatDamageUsingCustomBlockEvent preDamageEvent =
                        new PreCombatDamageUsingCustomBlockEvent(combat,
                                victim,
                                attacker,
                                CombatCause.FIRE,
                                nearest.getState(),
                                nearest,
                                null
                        );
                preDamageEvent.callEvent();
                if (preDamageEvent.isCancelled()) {
                    event.setCancelled(true);
                    return;
                }

                handle(victim, attacker, nearest, CombatCause.FIRE, event.getFinalDamage());
            }
        } else if (event.getCause() == LAVA) {
            Block block = DetectionHelper.findNearestOwnedBlock(victim, Material.LAVA);
            if (block == null) {
                return;
            }
            UUID owner = DetectionHelper.getBlockOwner(block);
            if (owner == null) {
                return;
            }

            OfflinePlayer attacker = Bukkit.getOfflinePlayer(owner);

            PreCombatDamageUsingCustomBlockEvent preDamageEvent =
                    new PreCombatDamageUsingCustomBlockEvent(combat,
                            victim,
                            attacker,
                            CombatCause.FIRE,
                            block.getState(),
                            block,
                            null
                    );
            preDamageEvent.callEvent();
            if (preDamageEvent.isCancelled()) {
                event.setCancelled(true);
                return;
            }

            handle(victim, attacker, block, CombatCause.FIRE, event.getFinalDamage());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        if (event.getCause() == FIRE_TICK) {
            CombatUser user = combat.getUserManager().getUser(victim);
            if (user == null) {
                return;
            }
            if (user.getLastFireDamage() != null) {
                if (!combat.getCombatManager().hasTags(victim)) {
                    return;
                }
                handle(victim, Bukkit.getOfflinePlayer(user.getLastFireDamage()), null, CombatCause.FIRE, event.getFinalDamage());
                return;
            }
        }
        if (isAny(event.getCause(), MAGIC, WITHER, POISON)) {
            return;
        }
        OfflinePlayer attacker;
        if (!(event.getDamager() instanceof Player player)) {
            if (event.getDamager() instanceof ThrownPotion) {
                // Handled in MagicDetection
                return;
            }
            if (event.getDamager() instanceof Projectile projectile) {
                if (projectile.getShooter() instanceof Player whoShot) {
                    byte[] bytes = projectile.getPersistentDataContainer().get(PROJECTILE_ITEM_KEY, BYTE_ARRAY);
                    ItemStack itemStack = null;
                    if (bytes != null) {
                        itemStack = ItemStack.deserializeBytes(bytes);
                    }

                    PreCombatDamageUsingCustomEntityEvent preDamageEvent = new PreCombatDamageUsingCustomEntityEvent(combat,
                            victim,
                            whoShot,
                            CombatCause.PROJECTILE,
                            itemStack,
                            projectile
                    );
                    preDamageEvent.callEvent();
                    if (preDamageEvent.isCancelled()) {
                        event.setCancelled(true);
                        return;
                    }

                    if (projectile instanceof Arrow arrow) {
                        handle(victim, whoShot, CombatCause.PROJECTILE, null, itemStack, arrow.getFireTicks() > 0, event.getFinalDamage());
                        return;
                    }
                    handle(victim, whoShot, null, CombatCause.PROJECTILE, itemStack, event.getFinalDamage());
                    return;
                } else {
                    return;
                }
            } else {
                return;
            }
        } else {
            attacker = player;
        }

        ItemStack itemStack = event.getDamager().getWeapon();
        PreCombatDamageEvent preDamageEvent = new PreCombatDamageEvent(combat,
                victim,
                attacker,
                CombatCause.MELEE,
                itemStack
        );
        preDamageEvent.callEvent();
        if (preDamageEvent.isCancelled()) {
            event.setCancelled(true);
            return;
        }

        handle(victim, attacker, null, CombatCause.MELEE, event.getFinalDamage());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    private void onEntityDamage(ProjectileLaunchEvent event) {
        ProjectileSource source = event.getEntity().getShooter();
        Projectile projectile = event.getEntity();
        if (source instanceof BlockProjectileSource) {
            // todo Add support for projectiles (dispenser)
        } else if (source instanceof LivingEntity entity && entity.getEquipment() != null) {
            ItemStack itemStack = entity.getEquipment().getItemInMainHand();
            if (itemStack.isEmpty()) {
                return;
            }
            projectile.getPersistentDataContainer().set(PROJECTILE_ITEM_KEY, BYTE_ARRAY, itemStack.serializeAsBytes());
        }
    }
}