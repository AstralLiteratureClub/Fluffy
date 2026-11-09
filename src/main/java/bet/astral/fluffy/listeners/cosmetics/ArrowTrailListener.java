package bet.astral.fluffy.listeners.cosmetics;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.cosmetics.Effect;
import bet.astral.fluffy.cosmetics.EffectData;
import bet.astral.fluffy.manager.RegionManager;
import org.bukkit.Location;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;

public class ArrowTrailListener implements Listener {
    private final FluffyCombat fluffy;

    public ArrowTrailListener(FluffyCombat fluffy) {
        this.fluffy = fluffy;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        Projectile projectile = event.getEntity();
        if (!(projectile.getShooter() instanceof Player player)) {
            return;
        }

        RegionManager regionManager = fluffy.getRegionManager();
        if (regionManager != null && !regionManager.canDisplayArrowTrails(projectile.getLocation())) {
            return;
        }

        if (fluffy.getArrowTrailManager() == null || fluffy.getArrowTrailManager().getPlayerEffects() == null) {
            return;
        }

        Effect effect = fluffy.getArrowTrailManager().getPlayerEffects().get(player.getUniqueId());
        if (effect == null) {
            return;
        }

        projectile.getScheduler().runAtFixedRate(fluffy, task -> {
            if (!projectile.isValid() || projectile.isDead()) {
                task.cancel();
                return;
            }
            if (projectile instanceof AbstractArrow arrow && arrow.isInBlock()) {
                task.cancel();
                return;
            }

            Location loc = projectile.getLocation();
            if (regionManager != null && !regionManager.canDisplayArrowTrails(loc)) {
                return;
            }

            effect.run(player, projectile, loc, EffectData.EMPTY);
        }, () -> {}, 1L, 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onProjectileHit(ProjectileHitEvent event) {
        Projectile projectile = event.getEntity();
        if (!(projectile.getShooter() instanceof Player player)) {
            return;
        }
        RegionManager regionManager = fluffy.getRegionManager();
        if (regionManager != null && !regionManager.canDisplayArrowTrails(projectile.getLocation())) {
            return;
        }
        if (fluffy.getArrowTrailManager() == null || fluffy.getArrowTrailManager().getPlayerEffects() == null) {
            return;
        }
        Effect effect = fluffy.getArrowTrailManager().getPlayerEffects().get(player.getUniqueId());
        if (effect != null) {
            effect.run(player, projectile, projectile.getLocation(), EffectData.EMPTY);
        }
    }
}
