package bet.astral.fluffy.commands;

import bet.astral.aura.api.color.VanillaGlowColor;
import bet.astral.cloudplusplus.annotations.Cloud;
import bet.astral.fluffy.FluffyCommandRegisterer;
import bet.astral.fluffy.api.combat.user.CombatUser;
import bet.astral.fluffy.api.menu.dialogs.MoreDialogs;
import bet.astral.fluffy.api.setting.IntSetting;
import bet.astral.fluffy.api.setting.Setting;
import bet.astral.fluffy.api.setting.SettingPage;
import bet.astral.fluffy.api.setting.bossbar.BossBarColorSetting;
import bet.astral.fluffy.configs.CombatConfig;
import bet.astral.fluffy.messenger.FluffyMessenger;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.component.ComponentType;
import bet.astral.messenger.v2.info.MessageInfoBuilder;
import bet.astral.messenger.v2.placeholder.Placeholder;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderCollection;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderList;
import bet.astral.messenger.v2.translation.TranslationKey;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.paper.PaperCommandManager;
import org.incendo.cloud.permission.Permission;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

@Cloud
public class SettingsCommand extends FluffyCommand {
    private static final int DIALOG_BUTTON_WIDTH = 220;
    private static final int COLOR_BUTTON_WIDTH = 130;
    private static final Key MAIN_DIALOG_KEY = Key.key("fluffy:settings_main");
    private static final Key GLOW_DIALOG_KEY = Key.key("fluffy:settings_glow");
    private static final Key BOSS_BAR_COLOR_DIALOG_KEY = Key.key("fluffy:settings_boss_bar_color");
    private static final Key GLOW_COLOR_DIALOG_KEY = Key.key("fluffy:settings_glow_color");

    private static final class GlowColors {
        private static final VanillaGlowColor[] VALUES = Stream.concat(
                Stream.of((VanillaGlowColor) null),
                Arrays.stream(VanillaGlowColor.values())
        ).toArray(VanillaGlowColor[]::new);
    }

    public SettingsCommand(FluffyCommandRegisterer registerer, PaperCommandManager.Bootstrapped<CommandSender> commandManager) {
        super(registerer, commandManager);

        // Standalone command: /combat-settings (aliases: /combatsettings, /csettings)
        command("combat-settings", Translations.COMMAND_SETTINGS_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.settings"))
                        .senderType(Player.class)
                        .handler(this::handleOpenMain), "combatsettings", "csettings").register();

        // Subcommand: /fluffy settings
        command(root, "settings", Translations.COMMAND_SETTINGS_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.settings"))
                        .senderType(Player.class)
                        .handler(this::handleOpenMain)).register();
    }

    private void handleOpenMain(@NonNull CommandContext<? extends Player> context) {
        Player player = context.sender();
        player.getScheduler().run(fluffy(), task -> showMainMenu(player), null);
    }

    public void showMainMenu(Player player) {
        CombatConfig config = fluffy().getCombatConfig();

        Component title = parseNoPrefix(player, Translations.SETTING_MAIN_TITLE, null);
        Component body = parseNoPrefix(player, Translations.SETTING_MAIN_BODY, null);

        List<MoreDialogs.MultiActionListComponent> buttons = new ArrayList<>();

        buttons.add(MoreDialogs.multiActionListComponent(
                MAIN_DIALOG_KEY,
                "action-bar",
                v -> {
                    CombatUser user = getOrLoadUser(player);
                    return buildCategoryLabel(
                            player,
                            parseNoPrefix(player, Setting.ACTION_BAR_PAGE.getTitle(), null),
                            config != null && config.isActionBarEnabled(),
                            config != null && config.isActionBarEnabled()
                                    && resolveBoolean(user, Setting.ACTION_BAR_ENABLED, config.isActionBarCustomizationAllowed())
                    );
                },
                p -> openPage(p, Setting.ACTION_BAR_PAGE),
                false
        ));

        buttons.add(MoreDialogs.multiActionListComponent(
                MAIN_DIALOG_KEY,
                "boss-bar",
                v -> {
                    CombatUser user = getOrLoadUser(player);
                    return buildCategoryLabel(
                            player,
                            parseNoPrefix(player, Setting.BOSS_BAR_PAGE.getTitle(), null),
                            config != null && config.isBossBarEnabled(),
                            config != null && config.isBossBarEnabled()
                                    && resolveBoolean(user, Setting.BOSS_BAR_ENABLED, config.isBossBarCustomizationAllowed())
                    );
                },
                p -> openPage(p, Setting.BOSS_BAR_PAGE),
                false
        ));

        buttons.add(MoreDialogs.multiActionListComponent(
                MAIN_DIALOG_KEY,
                "glow",
                v -> {
                    CombatUser user = getOrLoadUser(player);
                    boolean serverGlow = config != null && config.isCombatGlow();
                    boolean userGlow = user != null && (user.isShowGlowingLatest() || user.isShowGlowingTagged() || user.isShowGlowingTagReLogged());
                    return buildCategoryLabel(
                            player,
                            parseNoPrefix(player, Translations.SETTING_GLOW_PAGE, null),
                            serverGlow,
                            serverGlow && userGlow
                    );
                },
                this::openGlowSettings,
                false
        ));

        MoreDialogs.dialog(
                player,
                title,
                body,
                true,
                1,
                DIALOG_BUTTON_WIDTH,
                parseNoPrefix(player, Translations.SETTING_CLOSE_BUTTON, null),
                null,
                buttons
        );
    }

    private Component buildCategoryLabel(Player player, Component baseLabel, boolean serverEnabled, boolean effectivelyOn) {
        PlaceholderList placeholders = new PlaceholderList();
        placeholders.add(Placeholder.of("label", baseLabel));
        TranslationKey key;
        if (!serverEnabled) {
            key = Translations.SETTING_CATEGORY_SERVER_OFF;
        } else {
            key = effectivelyOn ? Translations.SETTING_CATEGORY_ON : Translations.SETTING_CATEGORY_OFF;
        }
        return parseNoPrefix(player, key, placeholders);
    }

    private boolean resolveBoolean(@Nullable CombatUser user, Setting<Boolean> setting, boolean allowCustomization) {
        if (!allowCustomization || user == null) {
            return Boolean.TRUE.equals(setting.getValue());
        }
        return Boolean.TRUE.equals(user.getEffectiveSettingValue(setting));
    }

    public void openPage(Player player, SettingPage page) {
        CombatConfig config = fluffy().getCombatConfig();

        boolean featureEnabled = true;
        boolean allowCustom = true;
        if (config != null) {
            if (page == Setting.ACTION_BAR_PAGE) {
                featureEnabled = config.isActionBarEnabled();
                allowCustom = config.isActionBarCustomizationAllowed();
            } else if (page == Setting.BOSS_BAR_PAGE) {
                featureEnabled = config.isBossBarEnabled();
                allowCustom = config.isBossBarCustomizationAllowed();
            }
        }

        final boolean canCustomize = allowCustom;
        Key key = page.getKey();
        Component pageTitle = parseNoPrefix(player, page.getTitle(), null);

        Component body;
        if (!featureEnabled) {
            body = parseNoPrefix(player, Translations.SETTING_FEATURE_DISABLED, null);
        } else if (!canCustomize) {
            body = parseNoPrefix(player, Translations.SETTING_CUSTOMIZATION_DISABLED, null);
        } else {
            body = parseNoPrefix(player, Translations.SETTING_PAGE_BODY, null);
        }

        Function<TranslationKey, Component> translator = k -> parseNoPrefix(player, k, null);

        List<MoreDialogs.MultiActionListComponent> components = new ArrayList<>();
        for (Setting<?> template : page.getSettings()) {
            if (template == Setting.ACTION_BAR_BAR_MODE && (config == null || !config.isActionBarVisualBarEnabled())) {
                continue;
            }
            if (template == Setting.BOSS_BAR_MAX_BARS && config != null && config.getBossBarMaxBars() <= 1) {
                continue;
            }
            boolean isBossBarColor = template == Setting.BOSS_BAR_COLOR;
            Function<Void, Component> tooltip = getTooltipForSetting(player, template);

            components.add(MoreDialogs.multiActionListComponent(
                    key,
                    template.getName().getKey().replace(".", "/"),
                    v -> {
                        CombatUser currentUser = getOrLoadUser(player);
                        Setting<?> displaySetting = (canCustomize && currentUser != null && currentUser.hasSetting(template))
                                ? currentUser.getSetting(template)
                                : template;
                        if (displaySetting instanceof IntSetting intSetting && template instanceof IntSetting templateInt) {
                            intSetting.setMaxValue(templateInt.getMaxValue());
                        }
                        PlaceholderCollection placeholders = displaySetting.getPlaceholders(translator);
                        return parseNoPrefix(player, template.getName(), placeholders);
                    },
                    tooltip,
                    p -> {
                        if (!canCustomize) {
                            fluffy().getMessenger().message(p, Translations.SETTING_CUSTOMIZATION_DISABLED);
                            if (isBossBarColor) {
                                openPage(p, page);
                            }
                            return;
                        }
                        if (isBossBarColor) {
                            openBossBarColorMenu(p);
                            return;
                        }
                        CombatUser targetUser = getOrLoadUser(p);
                        if (targetUser == null) {
                            return;
                        }
                        Setting<?> userSetting = targetUser.getSetting(template);
                        if (userSetting instanceof IntSetting intSetting && template instanceof IntSetting templateInt) {
                            intSetting.setMaxValue(templateInt.getMaxValue());
                        }
                        userSetting.settingClicked();
                        if (fluffy().getSettingsDatabase() != null) {
                            fluffy().getSettingsDatabase().saveSetting(p.getUniqueId(), userSetting);
                        }
                        if (fluffy().getCombatDisplayManager() != null) {
                            fluffy().getCombatDisplayManager().refreshPlayer(p);
                        }
                    },
                    !isBossBarColor
            ));
        }

        if (canCustomize) {
            components.add(MoreDialogs.multiActionListComponent(
                    key,
                    "reset-defaults",
                    v -> parseNoPrefix(player, Translations.SETTING_RESET_BUTTON, null),
                    p -> {
                        CombatUser targetUser = getOrLoadUser(p);
                        if (targetUser == null) {
                            return;
                        }
                        for (Setting<?> template : page.getSettings()) {
                            targetUser.removeSetting(template);
                        }
                        if (fluffy().getSettingsDatabase() != null) {
                            fluffy().getSettingsDatabase().deleteSettings(p.getUniqueId(), page.getSettings());
                        }
                        if (fluffy().getCombatDisplayManager() != null) {
                            fluffy().getCombatDisplayManager().refreshPlayer(p);
                        }
                    },
                    true
            ));
        }

        MoreDialogs.dialog(
                player,
                pageTitle,
                body,
                true,
                1,
                DIALOG_BUTTON_WIDTH,
                parseNoPrefix(player, Translations.SETTING_BACK_BUTTON, null),
                this::showMainMenu,
                components
        );
    }

    @Nullable
    private Function<Void, Component> getTooltipForSetting(Player player, Setting<?> template) {
        if (template == Setting.BOSS_BAR_COLOR) {
            return v -> parseNoPrefix(player, Translations.SETTING_BOSS_BAR_COLOR_TOOLTIP, null);
        }
        if (template == Setting.BOSS_BAR_PROGRESS_MODE) {
            return v -> parseNoPrefix(player, Translations.SETTING_BOSS_BAR_PROGRESS_TOOLTIP, null);
        }
        if (template == Setting.BOSS_BAR_MAX_BARS) {
            return v -> parseNoPrefix(player, Translations.SETTING_BOSS_BAR_MAX_BARS_TOOLTIP, null);
        }
        if (template == Setting.ACTION_BAR_BAR_MODE) {
            return v -> parseNoPrefix(player, Translations.SETTING_ACTION_BAR_BAR_MODE_TOOLTIP, null);
        }
        return null;
    }

    public void openBossBarColorMenu(Player player) {
        Component title = parseNoPrefix(player, Translations.SETTING_BOSS_BAR_COLOR_MENU_TITLE, null);
        Component body = parseNoPrefix(player, Translations.SETTING_BOSS_BAR_COLOR_MENU_BODY, null);

        List<MoreDialogs.MultiActionListComponent> colorButtons = new ArrayList<>();
        for (BossBarColorSetting colorOption : BossBarColorSetting.values()) {
            colorButtons.add(MoreDialogs.multiActionListComponent(
                    BOSS_BAR_COLOR_DIALOG_KEY,
                    colorOption.name().toLowerCase(),
                    v -> {
                        CombatUser currentUser = getOrLoadUser(player);
                        BossBarColorSetting active = currentUser != null
                                ? currentUser.getEffectiveSettingValue(Setting.BOSS_BAR_COLOR)
                                : Setting.BOSS_BAR_COLOR.getValue();
                        boolean selected = active == colorOption;
                        Component nameComp = parseNoPrefix(player, colorOption.translationKey(), null);
                        if (selected) {
                            PlaceholderList placeholders = new PlaceholderList();
                            placeholders.add(Placeholder.of("option", nameComp));
                            return parseNoPrefix(player, Translations.SETTING_OPTION_SELECTED, placeholders);
                        }
                        return nameComp;
                    },
                    v -> {
                        CombatUser currentUser = getOrLoadUser(player);
                        BossBarColorSetting active = currentUser != null
                                ? currentUser.getEffectiveSettingValue(Setting.BOSS_BAR_COLOR)
                                : Setting.BOSS_BAR_COLOR.getValue();
                        return parseNoPrefix(player,
                                active == colorOption ? Translations.SETTING_OPTION_SELECTED_TOOLTIP : Translations.SETTING_OPTION_SELECT_TOOLTIP,
                                null);
                    },
                    p -> {
                        CombatUser targetUser = getOrLoadUser(p);
                        if (targetUser == null) {
                            return;
                        }
                        targetUser.setSetting(Setting.BOSS_BAR_COLOR, colorOption);
                        if (fluffy().getSettingsDatabase() != null) {
                            fluffy().getSettingsDatabase().saveSetting(p.getUniqueId(), targetUser.getSetting(Setting.BOSS_BAR_COLOR));
                        }
                        if (fluffy().getCombatDisplayManager() != null) {
                            fluffy().getCombatDisplayManager().refreshPlayer(p);
                        }
                    },
                    true
            ));
        }

        MoreDialogs.dialog(
                player,
                title,
                body,
                true,
                2,
                COLOR_BUTTON_WIDTH,
                parseNoPrefix(player, Translations.SETTING_BACK_BUTTON, null),
                p -> openPage(p, Setting.BOSS_BAR_PAGE),
                colorButtons
        );
    }

    public void openGlowSettings(Player player) {
        CombatUser user = getOrLoadUser(player);
        if (user == null) {
            return;
        }
        CombatConfig config = fluffy().getCombatConfig();
        Component title = parseNoPrefix(player, Translations.SETTING_GLOW_PAGE, null);
        Component body = parseNoPrefix(player,
                (config != null && config.isCombatGlow()) ? Translations.SETTING_GLOW_BODY : Translations.SETTING_GLOW_SERVER_DISABLED,
                null);

        MoreDialogs.dialog(
                player,
                title,
                body,
                true,
                1,
                DIALOG_BUTTON_WIDTH,
                parseNoPrefix(player, Translations.SETTING_BACK_BUTTON, null),
                this::showMainMenu,
                List.of(
                        MoreDialogs.multiActionListComponent(GLOW_DIALOG_KEY, "latest-tagged-toggle",
                                t -> getToggleMessage(player, Translations.SETTING_GLOW_LATEST_TOGGLE, user.isShowGlowingLatest()),
                                p -> {
                                    user.setShowGlowingLatest(!user.isShowGlowingLatest());
                                    saveGlow(p, user);
                                }),
                        MoreDialogs.multiActionListComponent(GLOW_DIALOG_KEY, "latest-tagged-glow",
                                t -> getColorSettingLabel(player, Translations.SETTING_GLOW_LATEST_COLOR, user.getLatestGlowColor().orElse(null)),
                                t -> parseNoPrefix(player, Translations.SETTING_GLOW_COLOR_TOOLTIP, null),
                                p -> openGlowColorMenu(
                                        p,
                                        Translations.SETTING_GLOW_LATEST_COLOR_TITLE,
                                        () -> user.getLatestGlowColor().orElse(null),
                                        color -> {
                                            user.setLatestGlowColor(color);
                                            saveGlow(p, user);
                                        }
                                ),
                                false),
                        MoreDialogs.multiActionListComponent(GLOW_DIALOG_KEY, "combat-tag-toggle",
                                t -> getToggleMessage(player, Translations.SETTING_GLOW_TAGGED_TOGGLE, user.isShowGlowingTagged()),
                                p -> {
                                    user.setShowGlowingTagged(!user.isShowGlowingTagged());
                                    saveGlow(p, user);
                                }),
                        MoreDialogs.multiActionListComponent(GLOW_DIALOG_KEY, "combat-tag-glow",
                                t -> getColorSettingLabel(player, Translations.SETTING_GLOW_TAGGED_COLOR, user.getTaggedGlowColor().orElse(null)),
                                t -> parseNoPrefix(player, Translations.SETTING_GLOW_COLOR_TOOLTIP, null),
                                p -> openGlowColorMenu(
                                        p,
                                        Translations.SETTING_GLOW_TAGGED_COLOR_TITLE,
                                        () -> user.getTaggedGlowColor().orElse(null),
                                        color -> {
                                            user.setTaggedGlowColor(color);
                                            saveGlow(p, user);
                                        }
                                ),
                                false),
                        MoreDialogs.multiActionListComponent(GLOW_DIALOG_KEY, "combat-logged-toggle",
                                t -> getToggleMessage(player, Translations.SETTING_GLOW_REJOINED_TOGGLE, user.isShowGlowingTagReLogged()),
                                p -> {
                                    user.setShowGlowingTagReLogged(!user.isShowGlowingTagReLogged());
                                    saveGlow(p, user);
                                }),
                        MoreDialogs.multiActionListComponent(GLOW_DIALOG_KEY, "combat-logged-glow",
                                t -> getColorSettingLabel(player, Translations.SETTING_GLOW_REJOINED_COLOR, user.getRejoinedGlowColor().orElse(null)),
                                t -> parseNoPrefix(player, Translations.SETTING_GLOW_COLOR_TOOLTIP, null),
                                p -> openGlowColorMenu(
                                        p,
                                        Translations.SETTING_GLOW_REJOINED_COLOR_TITLE,
                                        () -> user.getRejoinedGlowColor().orElse(null),
                                        color -> {
                                            user.setRejoinedGlowColor(color);
                                            saveGlow(p, user);
                                        }
                                ),
                                false),
                        MoreDialogs.multiActionListComponent(GLOW_DIALOG_KEY, "disable-all-glows",
                                t -> parseNoPrefix(player, Translations.SETTING_GLOW_DISABLE_ALL, null),
                                p -> {
                                    user.setShowGlowingLatest(false);
                                    user.setShowGlowingTagged(false);
                                    user.setShowGlowingTagReLogged(false);
                                    saveGlow(p, user);
                                })
                )
        );
    }

    private void openGlowColorMenu(
            Player player,
            TranslationKey titleKey,
            Supplier<VanillaGlowColor> currentColorSupplier,
            Consumer<VanillaGlowColor> onSelectColor
    ) {
        Component title = parseNoPrefix(player, titleKey, null);
        Component body = parseNoPrefix(player, Translations.SETTING_GLOW_COLOR_MENU_BODY, null);

        List<MoreDialogs.MultiActionListComponent> buttons = new ArrayList<>();
        for (VanillaGlowColor colorOption : GlowColors.VALUES) {
            String keySuffix = colorOption != null ? colorOption.name().toLowerCase() : "server_default";
            buttons.add(MoreDialogs.multiActionListComponent(
                    GLOW_COLOR_DIALOG_KEY,
                    keySuffix,
                    v -> {
                        boolean selected = Objects.equals(currentColorSupplier.get(), colorOption);
                        Component label = getColorComponent(player, colorOption);
                        if (selected) {
                            PlaceholderList placeholders = new PlaceholderList();
                            placeholders.add(Placeholder.of("option", label));
                            return parseNoPrefix(player, Translations.SETTING_OPTION_SELECTED, placeholders);
                        }
                        return label;
                    },
                    v -> parseNoPrefix(player,
                            Objects.equals(currentColorSupplier.get(), colorOption)
                                    ? Translations.SETTING_OPTION_SELECTED_TOOLTIP
                                    : Translations.SETTING_OPTION_SELECT_TOOLTIP,
                            null),
                    p -> onSelectColor.accept(colorOption),
                    true
            ));
        }

        MoreDialogs.dialog(
                player,
                title,
                body,
                true,
                2,
                COLOR_BUTTON_WIDTH,
                parseNoPrefix(player, Translations.SETTING_BACK_BUTTON, null),
                this::openGlowSettings,
                buttons
        );
    }

    private void saveGlow(Player player, CombatUser user) {
        if (fluffy().getSettingsDatabase() != null) {
            fluffy().getSettingsDatabase().saveGlowSettings(user);
        }
        if (fluffy().getCombatManager() != null) {
            fluffy().getCombatManager().refreshGlow(player);
        }
    }

    @Nullable
    private CombatUser getOrLoadUser(Player player) {
        if (fluffy().getUserManager() == null) {
            return null;
        }
        CombatUser user = fluffy().getUserManager().getUser(player);
        if (user == null) {
            fluffy().getUserManager().load(player);
            user = fluffy().getUserManager().getUser(player);
        }
        return user;
    }

    private Component parseNoPrefix(Player player, TranslationKey key, @Nullable PlaceholderCollection placeholders) {
        FluffyMessenger m = fluffy().getMessenger();
        MessageInfoBuilder builder = new MessageInfoBuilder(key).withReceiver(player);
        if (placeholders != null) {
            builder.withPlaceholders(placeholders);
        }
        Component parsed;
        synchronized (m) {
            parsed = m.disablePrefixForNextParse().parseComponent(builder.build(), ComponentType.CHAT);
        }
        return parsed != null ? parsed : Component.text(key.getKey());
    }

    private Component getColorComponent(Player player, @Nullable VanillaGlowColor colorKey) {
        return parseNoPrefix(player, Translations.getGlowColorTranslation(colorKey), null);
    }

    private Component getColorSettingLabel(Player player, TranslationKey key, @Nullable VanillaGlowColor colorKey) {
        PlaceholderList placeholders = new PlaceholderList();
        placeholders.add(Placeholder.of("color", getColorComponent(player, colorKey)));
        return parseNoPrefix(player, key, placeholders);
    }

    private Component getToggleMessage(Player player, TranslationKey key, boolean state) {
        Component value = parseNoPrefix(player, state ? Translations.SETTING_VALUE_ENABLED : Translations.SETTING_VALUE_DISABLED, null);
        PlaceholderList placeholders = new PlaceholderList();
        placeholders.add(Placeholder.of("value", value));
        return parseNoPrefix(player, key, placeholders);
    }
}