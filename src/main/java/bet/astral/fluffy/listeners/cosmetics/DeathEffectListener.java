package bet.astral.fluffy.listeners.cosmetics;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.cosmetics.Effect;
import bet.astral.fluffy.cosmetics.EffectData;
import bet.astral.fluffy.cosmetics.TranslationTextEffectData;
import bet.astral.fluffy.cosmetics.manager.EffectManager;
import bet.astral.fluffy.events.damage.death.CombatDeathEvent;
import bet.astral.fluffy.manager.RegionManager;
import bet.astral.fluffy.messenger.Placeholders;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderList;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DeathEffectListener implements Listener {
    private final FluffyCombat fluffy;
    private final Map<UUID, Long> recentDeaths = new HashMap<>();

    public DeathEffectListener(FluffyCombat fluffy) {
        this.fluffy = fluffy;
    }

    private boolean isDebounced(UUID uuid) {
        long now = System.currentTimeMillis();
        recentDeaths.entrySet().removeIf(entry -> now - entry.getValue() > 5000L);
        Long last = recentDeaths.put(uuid, now);
        return last != null && (now - last) < 500L;
    }

    private void triggerEffect(OfflinePlayer killer, LivingEntity victim, Location deathLoc, TranslationTextEffectData effectData) {
        RegionManager regionManager = fluffy.getRegionManager();
        if (regionManager != null && !regionManager.canDisplayDeathEffects(deathLoc)) {
            return;
        }

        EffectManager effectManager = fluffy.getDeathEffectManager();
        if (effectManager == null || effectManager.getPlayerEffects() == null) {
            return;
        }

        Effect effect = effectManager.getPlayerEffects().get(killer.getUniqueId());
        if (effect != null) {
            effect.run(killer, victim, deathLoc, effectData != null ? effectData : EffectData.EMPTY);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCombatDeath(CombatDeathEvent event) {
        Player victim = event.getVictim();
        if (victim == null || isDebounced(victim.getUniqueId())) {
            return;
        }

        Location deathLoc = victim.getLocation().clone().add(0, 0.5, 0);

        PlaceholderList placeholders = new PlaceholderList();
        placeholders.add("total-damage", event.getDamagerDamageDealt());
        placeholders.addAll(Placeholders.combatPlaceholders(victim, event.getDamager(), event.getCombatCause(), event.getItemStack()));
        TranslationTextEffectData effectData = new TranslationTextEffectData(placeholders);

        triggerEffect(event.getDamager(), victim, deathLoc, effectData);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        Player killer = victim.getKiller();
        if (killer == null || isDebounced(victim.getUniqueId())) {
            return;
        }

        Location deathLoc = victim.getLocation().clone().add(0, 0.5, 0);
        PlaceholderList placeholders = new PlaceholderList();
        placeholders.addAll(Placeholders.playerPlaceholders("victim", victim));
        placeholders.addAll(Placeholders.playerPlaceholders("attacker", killer));
        placeholders.addAll(Placeholders.playerPlaceholders("getPlayer", killer));
        TranslationTextEffectData effectData = new TranslationTextEffectData(placeholders);

        triggerEffect(killer, victim, deathLoc, effectData);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDeath(EntityDeathEvent event) {
        if (event instanceof PlayerDeathEvent) {
            return;
        }
        LivingEntity victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || isDebounced(victim.getUniqueId())) {
            return;
        }

        Location deathLoc = victim.getLocation().clone().add(0, 0.5, 0);
        PlaceholderList placeholders = new PlaceholderList();
        placeholders.addAll(Placeholders.playerPlaceholders("attacker", killer));
        placeholders.addAll(Placeholders.playerPlaceholders("getPlayer", killer));
        TranslationTextEffectData effectData = new TranslationTextEffectData(placeholders);

        triggerEffect(killer, victim, deathLoc, effectData);
    }
}
