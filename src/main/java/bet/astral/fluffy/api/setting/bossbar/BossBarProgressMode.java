package bet.astral.fluffy.api.setting.bossbar;

import bet.astral.fluffy.api.setting.actionbar.Designable;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.translation.TranslationKey;
import org.jetbrains.annotations.NotNull;

public enum BossBarProgressMode implements Designable {
    TIMER(Translations.SETTING_VALUE_BOSS_BAR_PROGRESS_TIMER),
    HEALTH(Translations.SETTING_VALUE_BOSS_BAR_PROGRESS_HEALTH),
    SWITCH_HEALTH_TIMER(Translations.SETTING_VALUE_BOSS_BAR_PROGRESS_SWITCH_HEALTH_TIMER),
    FULL(Translations.SETTING_VALUE_BOSS_BAR_PROGRESS_FULL);

    private final TranslationKey translationKey;

    BossBarProgressMode(TranslationKey translationKey) {
        this.translationKey = translationKey;
    }

    @Override
    public @NotNull TranslationKey translationKey() {
        return translationKey;
    }
}
