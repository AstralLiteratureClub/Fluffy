package bet.astral.fluffy.commands.commands.debug;

import bet.astral.cloudplusplus.annotations.Cloud;
import bet.astral.fluffy.FluffyCommandRegisterer;
import bet.astral.fluffy.commands.FluffyCommand;
import bet.astral.fluffy.configs.CombatConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.description.Description;
import org.incendo.cloud.paper.PaperCommandManager;
import org.incendo.cloud.parser.standard.StringParser;
import org.incendo.cloud.permission.Permission;
import org.incendo.cloud.suggestion.SuggestionProvider;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

@Cloud
public class ConfigCommand extends FluffyCommand {
    public ConfigCommand(FluffyCommandRegisterer registerer, PaperCommandManager.Bootstrapped<CommandSender> commandManager) {
        super(registerer, commandManager);
        RegistrableCommand<? extends CommandSender> configRoot = command(root, "config", Description.EMPTY, b -> b);
        configRoot.register();

        command(configRoot, "reload", Description.EMPTY,
                b -> b.permission(Permission.of("fluffy.debug.reload-config"))
                        .handler(this::handle)
        ).register();

        List<String> fieldNames = getEditableFieldNames();

        command(configRoot, "view", Description.EMPTY,
                b -> b.permission(Permission.of("fluffy.debug.see-config"))
                        .handler(context -> {
                            CommandSender sender = context.sender();
                            CombatConfig config = fluffy().getCombatConfig();

                            Class<CombatConfig> configClass = (Class<CombatConfig>) config.getClass();
                            for (Field field : configClass.getDeclaredFields()) {
                                if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic() || field.getName().equals("fluffy") || field.getName().equals("FIELD_TO_YAML_PATH")) {
                                    continue;
                                }
                                field.setAccessible(true);
                                try {
                                    Object obj = field.get(config);
                                    sender.sendMessage(formatConfigLine(field.getName(), obj, field.getType()));
                                } catch (IllegalAccessException e) {
                                    throw new RuntimeException(e);
                                }
                            }
                        })
        ).register();

        command(configRoot, "toggle", Description.of("Toggle a config value"),
                b -> b.permission(Permission.of("fluffy.debug.edit-config"))
                        .required(StringParser.<CommandSender>stringComponent()
                                .name("field")
                                .suggestionProvider(SuggestionProvider.suggestingStrings(fieldNames)))
                        .handler(context -> {
                            CommandSender sender = context.sender();
                            String fieldName = context.get("field");
                            CombatConfig config = fluffy().getCombatConfig();
                            try {
                                Object newVal = config.toggleField(fieldName);
                                Field field = config.getClass().getDeclaredField(fieldName);
                                sender.sendMessage(formatConfigLine(fieldName, newVal, field.getType()));
                            } catch (NoSuchFieldException e) {
                                sender.sendMessage(Component.text("Unknown config field: " + fieldName, NamedTextColor.RED));
                            } catch (Exception e) {
                                sender.sendMessage(Component.text("Error toggling " + fieldName + ": " + e.getMessage(), NamedTextColor.RED));
                            }
                        })
        ).register();

        command(configRoot, "set", Description.of("Set a config value"),
                b -> b.permission(Permission.of("fluffy.debug.edit-config"))
                        .required(StringParser.<CommandSender>stringComponent()
                                .name("field")
                                .suggestionProvider(SuggestionProvider.suggestingStrings(fieldNames)))
                        .required(StringParser.<CommandSender>stringComponent(StringParser.StringMode.GREEDY)
                                .name("value"))
                        .handler(context -> {
                            CommandSender sender = context.sender();
                            String fieldName = context.get("field");
                            String valStr = context.get("value");
                            CombatConfig config = fluffy().getCombatConfig();
                            try {
                                Object newVal = config.setField(fieldName, valStr);
                                Field field = config.getClass().getDeclaredField(fieldName);
                                sender.sendMessage(formatConfigLine(fieldName, newVal, field.getType()));
                            } catch (NoSuchFieldException e) {
                                sender.sendMessage(Component.text("Unknown config field: " + fieldName, NamedTextColor.RED));
                            } catch (Exception e) {
                                sender.sendMessage(Component.text("Error setting " + fieldName + ": " + e.getMessage(), NamedTextColor.RED));
                            }
                        })
        ).register();
    }

    private static List<String> getEditableFieldNames() {
        List<String> list = new ArrayList<>();
        for (Field f : CombatConfig.class.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic() || f.getName().equals("fluffy") || f.getName().equals("FIELD_TO_YAML_PATH")) {
                continue;
            }
            list.add(f.getName());
        }
        return list;
    }

    public static Component formatConfigLine(String fieldName, Object value, Class<?> type) {
        Component line = Component.text("Name: ", NamedTextColor.WHITE)
                .append(Component.text(fieldName, NamedTextColor.YELLOW))
                .append(Component.text(" Value: ", NamedTextColor.WHITE));

        Component valComp = Component.text(String.valueOf(value), NamedTextColor.LIGHT_PURPLE);
        if (type == boolean.class || type == Boolean.class) {
            valComp = valComp
                    .hoverEvent(HoverEvent.showText(Component.text("Click to toggle " + fieldName, NamedTextColor.AQUA)))
                    .clickEvent(ClickEvent.runCommand("/fluffy config toggle " + fieldName));
        } else if (type.isEnum()) {
            valComp = valComp
                    .hoverEvent(HoverEvent.showText(Component.text("Click to cycle " + fieldName, NamedTextColor.AQUA)))
                    .clickEvent(ClickEvent.runCommand("/fluffy config toggle " + fieldName));
        } else {
            valComp = valComp
                    .hoverEvent(HoverEvent.showText(Component.text("Click to edit " + fieldName, NamedTextColor.AQUA)))
                    .clickEvent(ClickEvent.suggestCommand("/fluffy config set " + fieldName + " "));
        }
        return line.append(valComp);
    }

    private void handle(@NonNull CommandContext<? extends CommandSender> handler) {
        CommandSender sender = handler.sender();
        fluffy().getMessenger().message(sender, bet.astral.fluffy.messenger.Translations.COMMAND_CONFIG_RELOADING);

        try {
            fluffy().reloadConfig();
            fluffy().getMessenger().message(sender, bet.astral.fluffy.messenger.Translations.COMMAND_CONFIG_RELOADED);
        } catch (Exception e) {
            fluffy().getMessenger().message(sender, bet.astral.fluffy.messenger.Translations.COMMAND_CONFIG_ERROR,
                    bet.astral.messenger.v2.placeholder.Placeholder.of("error", e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName())
            );
        }
    }

    public static Component exceptionToComponent(Throwable throwable) {
        if (throwable == null) {
            return Component.empty();
        }

        Component builder = Component.text("");

        String message = throwable.getMessage();
        String exceptionName = throwable.getClass().getName();
        String headerText = exceptionName + (message != null ? ": " + message : "");

        builder = builder.append(Component.text(headerText, NamedTextColor.RED, TextDecoration.BOLD));
        builder = builder.append(Component.newline());

        for (StackTraceElement element : throwable.getStackTrace()) {
            builder = builder.append(Component.text("    at ", NamedTextColor.GRAY));
            builder = builder.append(Component.text(element.toString(), NamedTextColor.DARK_GRAY));
            builder = builder.append(Component.newline());
        }

        Throwable cause = throwable.getCause();
        if (cause != null && cause != throwable) {
            builder = builder.append(Component.text("Caused by: ", NamedTextColor.GOLD, TextDecoration.BOLD));
            builder = builder.append(exceptionToComponent(cause));
        }

        return builder;
    }
}
