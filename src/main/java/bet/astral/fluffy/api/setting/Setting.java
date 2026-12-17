package bet.astral.fluffy.api.setting;

import bet.astral.fluffy.api.setting.actionbar.ActionBarBarMode;
import bet.astral.fluffy.api.setting.actionbar.ActionBarMode;
import bet.astral.fluffy.api.setting.actionbar.HealthDesign;
import bet.astral.fluffy.api.setting.actionbar.TimerDesign;
import bet.astral.fluffy.api.setting.bossbar.BossBarColorSetting;
import bet.astral.fluffy.api.setting.bossbar.BossBarMode;
import bet.astral.fluffy.api.setting.bossbar.BossBarOverlaySetting;
import bet.astral.fluffy.api.setting.bossbar.BossBarProgressMode;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderCollection;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderList;
import bet.astral.messenger.v2.translation.TranslationKey;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Setter
@Getter
public abstract class Setting<T> implements Cloneable {
    private static final Map<UUID, Setting<?>> REGISTRY = new ConcurrentHashMap<>();

    public static final BooleanSetting ACTION_BAR_ENABLED = register(new BooleanSetting(
            UUID.fromString("f9c971d3-003c-4078-99f7-288bb2a30176"),
            Translations.SETTING_ACTION_BAR_ENABLED,
            true));
    public static final EnumSetting<ActionBarMode> ACTION_BAR_MODE = register(new EnumSetting<>(
            UUID.fromString("b2192556-33ce-47de-9d15-91b77ae782aa"),
            Translations.SETTING_ACTION_BAR_TYPE,
            ActionBarMode.BOTH));
    public static final EnumSetting<ActionBarBarMode> ACTION_BAR_BAR_MODE = register(new EnumSetting<>(
            UUID.fromString("c41a9e3b-72d1-4a56-8b9f-3e1a052d8c01"),
            Translations.SETTING_ACTION_BAR_BAR_MODE,
            ActionBarBarMode.NONE));
    public static final EnumSetting<HealthDesign> ACTION_BAR_HEALTH_DESIGN = register(new EnumSetting<>(
            UUID.fromString("b6ec3cf6-e169-408a-82eb-807dd4591369"),
            Translations.SETTING_ACTION_BAR_HEALTH_MODE,
            HealthDesign.ROUNDED));
    public static final EnumSetting<TimerDesign> ACTION_BAR_TIMER_DESIGN = register(new EnumSetting<>(
            UUID.fromString("ddf9990e-218e-4a96-ba8b-f507bfee53a1"),
            Translations.SETTING_ACTION_BAR_TIMER_MODE,
            TimerDesign.SECONDS_ROUNDED));
    public static final SettingPage ACTION_BAR_PAGE = new SettingPage(
            Key.key("fluffy:action_bar"),
            Translations.SETTING_ACTION_BAR_PAGE,
            ACTION_BAR_ENABLED,
            ACTION_BAR_MODE,
            ACTION_BAR_BAR_MODE,
            ACTION_BAR_HEALTH_DESIGN,
            ACTION_BAR_TIMER_DESIGN);

    public static final BooleanSetting BOSS_BAR_ENABLED = register(new BooleanSetting(
            UUID.fromString("8a1e7d5e-61a2-4c9f-9f0c-2d4f0194e101"),
            Translations.SETTING_BOSS_BAR_ENABLED,
            true));
    public static final IntSetting BOSS_BAR_MAX_BARS = register(new IntSetting(
            UUID.fromString("8a1e7d5e-61a2-4c9f-9f0c-2d4f0194e108"),
            Translations.SETTING_BOSS_BAR_MAX_BARS,
            5,
            1,
            3));
    public static final EnumSetting<BossBarMode> BOSS_BAR_MODE = register(new EnumSetting<>(
            UUID.fromString("8a1e7d5e-61a2-4c9f-9f0c-2d4f0194e102"),
            Translations.SETTING_BOSS_BAR_MODE,
            BossBarMode.BOTH));
    public static final EnumSetting<BossBarProgressMode> BOSS_BAR_PROGRESS_MODE = register(new EnumSetting<>(
            UUID.fromString("8a1e7d5e-61a2-4c9f-9f0c-2d4f0194e103"),
            Translations.SETTING_BOSS_BAR_PROGRESS,
            BossBarProgressMode.TIMER));
    public static final EnumSetting<BossBarColorSetting> BOSS_BAR_COLOR = register(new EnumSetting<>(
            UUID.fromString("8a1e7d5e-61a2-4c9f-9f0c-2d4f0194e104"),
            Translations.SETTING_BOSS_BAR_COLOR,
            BossBarColorSetting.RED));
    public static final EnumSetting<BossBarOverlaySetting> BOSS_BAR_OVERLAY = register(new EnumSetting<>(
            UUID.fromString("8a1e7d5e-61a2-4c9f-9f0c-2d4f0194e105"),
            Translations.SETTING_BOSS_BAR_OVERLAY,
            BossBarOverlaySetting.PROGRESS));
    public static final EnumSetting<HealthDesign> BOSS_BAR_HEALTH_DESIGN = register(new EnumSetting<>(
            UUID.fromString("8a1e7d5e-61a2-4c9f-9f0c-2d4f0194e106"),
            Translations.SETTING_BOSS_BAR_HEALTH_MODE,
            HealthDesign.ROUNDED));
    public static final EnumSetting<TimerDesign> BOSS_BAR_TIMER_DESIGN = register(new EnumSetting<>(
            UUID.fromString("8a1e7d5e-61a2-4c9f-9f0c-2d4f0194e107"),
            Translations.SETTING_BOSS_BAR_TIMER_MODE,
            TimerDesign.SECONDS_ROUNDED));
    public static final SettingPage BOSS_BAR_PAGE = new SettingPage(
            Key.key("fluffy:boss_bar"),
            Translations.SETTING_BOSS_BAR_PAGE,
            BOSS_BAR_ENABLED,
            BOSS_BAR_MAX_BARS,
            BOSS_BAR_MODE,
            BOSS_BAR_PROGRESS_MODE,
            BOSS_BAR_COLOR,
            BOSS_BAR_OVERLAY,
            BOSS_BAR_HEALTH_DESIGN,
            BOSS_BAR_TIMER_DESIGN);

    private static <S extends Setting<?>> S register(S setting) {
        REGISTRY.put(setting.getUniqueId(), setting);
        return setting;
    }

    @Nullable
    public static Setting<?> getById(UUID uniqueId) {
        return uniqueId != null ? REGISTRY.get(uniqueId) : null;
    }

    public static Collection<Setting<?>> getRegisteredSettings() {
        return Collections.unmodifiableCollection(REGISTRY.values());
    }

    private final UUID uniqueId;
    private final TranslationKey name;
    private T value;

    public Setting(UUID uniqueId, TranslationKey name, T value) {
        this.uniqueId = uniqueId;
        this.name = name;
        this.value = value;
    }

    public abstract void parse(Object v);

    public String serialize() {
        return value != null ? String.valueOf(value) : "";
    }

    public abstract Setting<T> clone();

    public abstract void settingClicked();

    public PlaceholderCollection getPlaceholders(@org.jetbrains.annotations.NotNull java.util.function.Function<TranslationKey, net.kyori.adventure.text.Component> translator) {
        return new PlaceholderList();
    }
}
