package bet.astral.fluffy.api.setting.bossbar;

import bet.astral.fluffy.api.setting.actionbar.Designable;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.translation.TranslationKey;
import org.jetbrains.annotations.NotNull;

public enum BossBarMode implements Designable {
    TIMER(Translations.SETTING_VALUE_BOSS_BAR_MODE_TIMER),
    HEALTH(Translations.SETTING_VALUE_BOSS_BAR_MODE_HEALTH),
    BOTH(Translations.SETTING_VALUE_BOSS_BAR_MODE_BOTH),
    SWITCH_HEALTH_TIMER(Translations.SETTING_VALUE_BOSS_BAR_MODE_SWITCH_HEALTH_TIMER);

    private final TranslationKey translationKey;

    BossBarMode(TranslationKey translationKey) {
        this.translationKey = translationKey;
    }

    @Override
    public @NotNull TranslationKey translationKey() {
        return translationKey;
    }
}
