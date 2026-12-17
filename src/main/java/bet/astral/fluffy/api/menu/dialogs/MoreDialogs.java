package bet.astral.fluffy.api.menu.dialogs;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import lombok.Getter;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public class MoreDialogs implements Listener {

    public static void dialog(Player player, Component dialogName, boolean deleteAfterClose, List<MultiActionListComponent> actions) {
        dialog(player, dialogName, null, deleteAfterClose, 1, 220, Component.text("Close"), null, actions);
    }

    public static void dialog(
            Player player,
            Component dialogName,
            @Nullable Component bodyMessage,
            boolean deleteAfterClose,
            int columns,
            int buttonWidth,
            @Nullable Component exitLabel,
            @Nullable Consumer<Player> onExit,
            List<MultiActionListComponent> actions
    ) {
        List<ActionButton> actionButtons = actions.stream()
                .map(comp -> {
                    ActionButton.Builder btn = ActionButton.builder(comp.getTitle().apply(null))
                            .width(buttonWidth)
                            .action(DialogAction.customClick((view, audience) -> {
                                if (audience instanceof Player p) {
                                    comp.getAction().accept(p);
                                    if (comp.isReopenOnClick()) {
                                        dialog(p, dialogName, bodyMessage, deleteAfterClose, columns, buttonWidth, exitLabel, onExit, actions);
                                    }
                                }
                            }, ClickCallback.Options.builder().uses(1).build()));
                    if (comp.getTooltip() != null) {
                        Component tip = comp.getTooltip().apply(null);
                        if (tip != null) {
                            btn.tooltip(tip);
                        }
                    }
                    return btn.build();
                })
                .toList();

        DialogBase.Builder baseBuilder = DialogBase.builder(dialogName)
                .canCloseWithEscape(true);
        if (bodyMessage != null) {
            baseBuilder.body(List.of(DialogBody.plainMessage(bodyMessage)));
        }

        Component finalExitLabel = exitLabel != null ? exitLabel : Component.text("Close");
        ActionButton exitButton = ActionButton.builder(finalExitLabel)
                .width(Math.min(buttonWidth, 200))
                .action(DialogAction.customClick((view, audience) -> {
                    if (audience instanceof Player p && onExit != null) {
                        onExit.accept(p);
                    }
                }, ClickCallback.Options.builder().uses(1).build()))
                .build();

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(baseBuilder.build())
                .type(DialogType.multiAction(actionButtons)
                        .columns(Math.max(1, columns))
                        .exitAction(exitButton)
                        .build()
                ));
        player.showDialog(dialog);
    }

    public static MultiActionListComponent multiActionListComponent(Key dialogName, String actionName, Function<Void, Component> title, Consumer<Player> action) {
        return multiActionListComponent(dialogName, actionName, title, null, action, true);
    }

    public static MultiActionListComponent multiActionListComponent(Key dialogName, String actionName, Function<Void, Component> title, Consumer<Player> action, boolean reopenOnClick) {
        return multiActionListComponent(dialogName, actionName, title, null, action, reopenOnClick);
    }

    public static MultiActionListComponent multiActionListComponent(Key dialogName, String actionName, Function<Void, Component> title, @Nullable Function<Void, Component> tooltip, Consumer<Player> action, boolean reopenOnClick) {
        return new MultiActionListComponent(Key.key(dialogName.namespace(), dialogName.value() + "/" + actionName), title, tooltip, action, reopenOnClick);
    }

    @Getter
    public static class MultiActionListComponent {
        private final Key key;
        private final Function<Void, Component> title;
        @Nullable
        private final Function<Void, Component> tooltip;
        private final Consumer<Player> action;
        private final boolean reopenOnClick;

        private MultiActionListComponent(Key key, Function<Void, Component> title, @Nullable Function<Void, Component> tooltip, Consumer<Player> action, boolean reopenOnClick) {
            this.key = key;
            this.title = title;
            this.tooltip = tooltip;
            this.action = action;
            this.reopenOnClick = reopenOnClick;
        }
    }
}
