package bet.astral.fluffy.listeners.new_player;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.events.damage.precombat.*;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderList;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class NewPlayerProtectionListener implements Listener {
    private Map<UUID, Map<UUID, Long>> lastMessage = new HashMap<>();
    private final FluffyCombat fluffyCombat;

    public NewPlayerProtectionListener(FluffyCombat fluffyCombat) {
        this.fluffyCombat = fluffyCombat;
    }

    public void handle(AbstractPreCombatDamageEvent event) {
        if (!fluffyCombat.getCombatConfig().isNewPlayerDamageProtection()){
            return;
        }

        Player victim = event.getVictim();

        if (!NewPlayerHelper.isDamageProtected(fluffyCombat, victim)) {
            return;
        }

        PlaceholderList placeholders = new PlaceholderList();

        int ticksLeft = NewPlayerHelper.getDamageProtectedTicksLeft(fluffyCombat, victim);

        float timeLeft = ticksLeft/20f;
        placeholders.add("time_left", timeLeft);
        placeholders.add("getPlayer", victim.getName());
        placeholders.add("attacker", event.getDamager().getName());

        if (event.getDamager() instanceof Player damager) {
            lastMessage.putIfAbsent(damager.getUniqueId(), new HashMap<>());
            lastMessage.get(damager.getUniqueId()).putIfAbsent(victim.getUniqueId(), (long) System.currentTimeMillis()-10000);

            long last = lastMessage.get(damager.getUniqueId()).get(victim.getUniqueId());
            long since = System.currentTimeMillis() - last;
            if (since > 1000) {
                fluffyCombat.getMessenger().message(damager, Translations.NEW_PLAYER_PROTECTION_INFORM_ATTACKER, placeholders);
            }
        }

        lastMessage.putIfAbsent(victim.getUniqueId(), new HashMap<>());
        lastMessage.get(victim.getUniqueId()).putIfAbsent(victim.getUniqueId(), System.currentTimeMillis() -10000);

        long last = lastMessage.get(victim.getUniqueId()).get(victim.getUniqueId());
        long since = System.currentTimeMillis() - last;
        if (since > 2000) {
            fluffyCombat.getMessenger().message(victim, Translations.NEW_PLAYER_PROTECTION_INFORM_VICTIM, placeholders);
        }

        event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPreCombatDamage(PreCombatDamageEvent event) {
        handle(event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPreCombatDamageUsingAreaEffectCloud(PreCombatDamageUsingAreaEffectCloudEvent event) {
        handle(event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPreCombatDamageUsingBed(PreCombatDamageUsingBedEvent event) {
        handle(event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPreCombatDamageUsingCustomBlock(PreCombatDamageUsingCustomBlockEvent event) {
        handle(event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPreCombatDamageUsingCustomEntity(PreCombatDamageUsingCustomEntityEvent event) {
        handle(event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPreCombatDamageUsingEnderCrystal(PreCombatDamageUsingEnderCrystalEvent event) {
        handle(event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPreCombatDamageUsingRespawnAnchor(PreCombatDamageUsingRespawnAnchorEvent event) {
        handle(event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPreCombatDamageUsingThrownPotion(PreCombatDamageUsingThrownPotionEvent event) {
        handle(event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPreCombatDamageUsingTNT(PreCombatDamageUsingTNTEvent event) {
        handle(event);
    }
}
