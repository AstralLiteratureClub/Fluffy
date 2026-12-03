package bet.astral.fluffy.listeners.geyser;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.listeners.IgnoreRegistration;
import io.papermc.paper.event.player.PlayerClientLoadedWorldEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

@IgnoreRegistration
public class BedrockDeathBugListener implements Listener {
    private final FluffyCombat fluffyCombat;

    public BedrockDeathBugListener(FluffyCombat fluffyCombat) {
        this.fluffyCombat = fluffyCombat;
    }

    @EventHandler
    public void onClientLoadedWorld(PlayerClientLoadedWorldEvent event) {
        Player player = event.getPlayer();
        player.getScheduler().run(fluffyCombat, task -> {
            if (player.isDead()) player.spigot().respawn();
        }, null);
    }
}
