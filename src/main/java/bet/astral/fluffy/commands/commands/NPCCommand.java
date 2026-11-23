package bet.astral.fluffy.commands.commands;

import bet.astral.cloudplusplus.annotations.Cloud;
import bet.astral.fluffy.FluffyCommandRegisterer;
import bet.astral.fluffy.commands.FluffyCommand;
import bet.astral.fluffy.manager.NPCManager;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.placeholder.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.paper.PaperCommandManager;
import org.incendo.cloud.permission.Permission;

@Cloud
public class NPCCommand extends FluffyCommand {
    public NPCCommand(FluffyCommandRegisterer registerer, PaperCommandManager.Bootstrapped<CommandSender> commandManager) {
        super(registerer, commandManager);
        command("spawn-npc", Translations.COMMAND_SPAWN_NPC_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.npc.spawn"))
                        .senderType(Player.class)
                        .handler(this::handle)).register();
    }

    private void handle(@NonNull CommandContext<? extends Player> handler){
        Player player = handler.sender();
        player.getScheduler().run(fluffy(), t->{
            NPCManager npcManager = fluffy().getNpcManager();
            npcManager.spawnNPC(player.getLocation(), player);
            fluffy().getMessenger().message(player, Translations.COMMAND_NPC_SPAWNED, Placeholder.of("getPlayer", player.getName()));
        }, null);
    }
}
