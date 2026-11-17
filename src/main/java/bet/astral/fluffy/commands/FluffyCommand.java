package bet.astral.fluffy.commands;

import bet.astral.cloudplusplus.minecraft.paper.bootstrap.commands.CPPBootstrapCommand;
import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.FluffyCommandRegisterer;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.incendo.cloud.description.Description;
import org.incendo.cloud.paper.PaperCommandManager;

public class FluffyCommand extends CPPBootstrapCommand<CommandSender> {
	private static boolean registered = false;
	private FluffyCombat fluffy;
	protected static RegistrableCommand<? extends CommandSender> root;
	protected static RegistrableCommand<? extends CommandSender> debug;
	public FluffyCommand(FluffyCommandRegisterer registerer, PaperCommandManager.Bootstrapped<CommandSender> commandManager) {
		super(registerer, commandManager);
		if (!registered) {
			registered = true;
			root = command("fluffy", Description.EMPTY, b->b
					.handler(context->{
						CommandSender sender = context.sender();
						fluffy().getMessenger().message(sender, bet.astral.fluffy.messenger.Translations.COMMAND_FLUFFY_INFO,
								bet.astral.messenger.v2.placeholder.Placeholder.of("version", fluffy().getPluginMeta().getVersion()),
								bet.astral.messenger.v2.placeholder.Placeholder.of("authors", String.join(", ", fluffy().getPluginMeta().getAuthors()))
						);
					}));
			root.register();

			debug = command(root, "debug", Description.EMPTY, b -> b
					.permission(org.incendo.cloud.permission.Permission.of("fluffy.debug"))
					.handler(context -> {
						CommandSender sender = context.sender();
						sender.sendMessage(net.kyori.adventure.text.Component.text("[Fluffy] Debug mode is currently: ", net.kyori.adventure.text.format.NamedTextColor.YELLOW)
								.append(net.kyori.adventure.text.Component.text(FluffyCombat.debug ? "ENABLED" : "DISABLED",
										FluffyCombat.debug ? net.kyori.adventure.text.format.NamedTextColor.GREEN : net.kyori.adventure.text.format.NamedTextColor.RED))
								.append(net.kyori.adventure.text.Component.text(" (Click to toggle)", net.kyori.adventure.text.format.NamedTextColor.GRAY)
										.hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(net.kyori.adventure.text.Component.text("Click to toggle debug mode", net.kyori.adventure.text.format.NamedTextColor.AQUA)))
										.clickEvent(net.kyori.adventure.text.event.ClickEvent.runCommand("/fluffy debug toggle"))));
					}));
			debug.register();
		}
	}

	public FluffyCombat fluffy(){
		if (fluffy==null){
			fluffy = FluffyCombat.getPlugin(FluffyCombat.class);
		}

		return fluffy;
	}


}
