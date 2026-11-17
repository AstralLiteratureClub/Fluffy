package bet.astral.fluffy;

import bet.astral.cloudplusplus.annotations.Cloud;
import bet.astral.cloudplusplus.minecraft.paper.bootstrap.BootstrapCommandRegisterer;
import bet.astral.cloudplusplus.minecraft.paper.bootstrap.BootstrapHandler;
import bet.astral.cloudplusplus.minecraft.paper.mapper.CommandSourceStackToCommandSenderMapper;
import bet.astral.fluffy.commands.commands.LeaderboardCommand;
import bet.astral.fluffy.commands.commands.NPCCommand;
import bet.astral.fluffy.commands.commands.SettingsCommand;
import bet.astral.fluffy.commands.commands.StatisticsCommand;
import bet.astral.fluffy.commands.commands.admin.EmergencyStopCommand;
import bet.astral.fluffy.commands.commands.cosmetics.ArrowTrailsCommand;
import bet.astral.fluffy.commands.commands.cosmetics.DeathEffectsCommand;
import bet.astral.fluffy.commands.commands.cosmetics.HitEffectsCommand;
import bet.astral.fluffy.commands.commands.debug.*;
import bet.astral.fluffy.messenger.FluffyMessenger;
import bet.astral.messenger.v2.Messenger;
import bet.astral.messenger.v2.receiver.Receiver;
import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfoList;
import io.github.classgraph.ScanResult;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import lombok.Getter;
import org.bukkit.command.CommandSender;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.paper.PaperCommandManager;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FluffyCommandRegisterer implements BootstrapCommandRegisterer<CommandSender> {
	private final Logger logger = LoggerFactory.getLogger("FluffyCommandRegisterer");
	private PaperCommandManager.Bootstrapped<CommandSender> commandManager;
	private final BootstrapHandler handler = new BootstrapHandler();
	private FluffyMessenger messenger;
	@Getter
	private BootstrapContext bootstrapContext;

	public FluffyCommandRegisterer(BootstrapContext context, FluffyMessenger messenger) {
		commandManager = PaperCommandManager
				.builder(new CommandSourceStackToCommandSenderMapper())
				.executionCoordinator(ExecutionCoordinator.asyncCoordinator())
				.buildBootstrapped(context);

		org.incendo.cloud.minecraft.extras.MinecraftExceptionHandler.<CommandSender>createNative()
				.defaultHandlers()
				.registerTo(commandManager);

		commandManager.exceptionController().registerHandler(org.incendo.cloud.exception.NoSuchCommandException.class, ctx -> {
			CommandSender sender = ctx.context().sender();
			sender.sendMessage(net.kyori.adventure.text.Component.text("Unknown command: " + ctx.exception().suppliedCommand(), net.kyori.adventure.text.format.NamedTextColor.RED));
		});

		this.messenger = messenger;
		this.bootstrapContext = context;
		try {
			registerCommands("bet.astral.fluffy.commands.commands");
		} catch (Exception e) {
			logger.error("Error registering commands: ", e);
		}
	}

	@Override
	public void registerCommands(String... pkg) {
		Set<Class<?>> registeredClasses = new HashSet<>();
		for (String subPackage : pkg) {
			try (ScanResult scanResult = new ClassGraph()
					.overrideClassLoaders(getClass().getClassLoader(), FluffyCommandRegisterer.class.getClassLoader(), Thread.currentThread().getContextClassLoader())
					.enableAllInfo().acceptPackages(subPackage).scan()) {
				ClassInfoList classInfo = scanResult.getClassesWithAnnotation(Cloud.class);
				List<String> classes = classInfo.getNames();
				for (String clazzName : classes) {
					try {
						Class<?> clazz = Class.forName(clazzName, true, getClass().getClassLoader());
						registerCommand(clazz);
						registeredClasses.add(clazz);
					} catch (Exception e) {
						logger.error("Failed to register command class: " + clazzName, e);
					}
				}
			} catch (Exception e) {
				logger.error("Exception scanning package " + subPackage, e);
			}
		}

		// Fallback registration of all known command classes to guarantee no commands are skipped
		Class<?>[] commandClasses = new Class<?>[]{
				ArrowTrailsCommand.class,
				DeathEffectsCommand.class,
				HitEffectsCommand.class,
				ConfigCommand.class,
				DebugToggleCommand.class,
				StatisticsCommand.class,
				LeaderboardCommand.class,
				SettingsCommand.class,
				NPCCommand.class,
				EmergencyStopCommand.class,
				BlockOwnerCommand.class,
				ConsoleStreamer.class,
				GUISlotsCommand.class,
				PluginHooksCommand.class,
				TagCommand.class
		};
		for (Class<?> clazz : commandClasses) {
			if (!registeredClasses.contains(clazz)) {
				try {
					registerCommand(clazz);
					registeredClasses.add(clazz);
				} catch (Exception e) {
					logger.error("Fallback registration failed for " + clazz.getName(), e);
				}
			}
		}
	}

	@Override
	public Logger getSlf4jLogger() {
		return logger;
	}

	@Override
	public Messenger getMessenger() {
		return messenger;
	}

	@Override
	public Receiver convertToReceiver(@NotNull CommandSender commandSender) {
		return messenger.convertReceiver(commandSender);
	}

	@Override
	public boolean isDebug() {
		return true;
	}

	@Override
	public PaperCommandManager.Bootstrapped<CommandSender> getCommandManager() {
		return commandManager;
	}

	@Override
	public @NotNull BootstrapHandler getHandler() {
		return handler;
	}
}
