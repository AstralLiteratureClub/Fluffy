package bet.astral.fluffy.events;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PlayerFirstJoinEvent extends PlayerJoinEvent {
    public PlayerFirstJoinEvent(@NotNull Player playerJoined, @Nullable Component joinMessage) {
        super(playerJoined, joinMessage);
    }
}
