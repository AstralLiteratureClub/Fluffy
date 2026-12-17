package bet.astral.fluffy.api.setting.bossbar;

import bet.astral.fluffy.api.setting.actionbar.Designable;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.translation.TranslationKey;
import net.kyori.adventure.bossbar.BossBar;
import org.jetbrains.annotations.NotNull;

public enum BossBarColorSetting implements Designable {
    RED(BossBar.Color.RED, Translations.SETTING_VALUE_BOSS_BAR_COLOR_RED),
    PINK(BossBar.Color.PINK, Translations.SETTING_VALUE_BOSS_BAR_COLOR_PINK),
    BLUE(BossBar.Color.BLUE, Translations.SETTING_VALUE_BOSS_BAR_COLOR_BLUE),
    GREEN(BossBar.Color.GREEN, Translations.SETTING_VALUE_BOSS_BAR_COLOR_GREEN),
    YELLOW(BossBar.Color.YELLOW, Translations.SETTING_VALUE_BOSS_BAR_COLOR_YELLOW),
    PURPLE(BossBar.Color.PURPLE, Translations.SETTING_VALUE_BOSS_BAR_COLOR_PURPLE),
    WHITE(BossBar.Color.WHITE, Translations.SETTING_VALUE_BOSS_BAR_COLOR_WHITE);

    private final BossBar.Color color;
    private final TranslationKey translationKey;

    BossBarColorSetting(BossBar.Color color, TranslationKey translationKey) {
        this.color = color;
        this.translationKey = translationKey;
    }

    public BossBar.Color toBossBarColor() {
        return color;
    }

    @Override
    public @NotNull TranslationKey translationKey() {
        return translationKey;
    }
}
