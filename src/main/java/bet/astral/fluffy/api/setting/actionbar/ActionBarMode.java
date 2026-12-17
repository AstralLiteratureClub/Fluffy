package bet.astral.fluffy.api.setting.actionbar;

import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.translation.TranslationKey;
import org.jetbrains.annotations.NotNull;

public enum ActionBarMode implements Designable {
    TIMER(Translations.SETTING_VALUE_ACTION_BAR_MODE_TIMER),
    HEALTH(Translations.SETTING_VALUE_ACTION_BAR_MODE_HEALTH),
    BOTH(Translations.SETTING_VALUE_ACTION_BAR_MODE_BOTH),
    SWITCH_HEALTH_TIMER(Translations.SETTING_VALUE_ACTION_BAR_MODE_SWITCH_HEALTH_TIMER);

    private final TranslationKey translationKey;

    ActionBarMode(TranslationKey translationKey) {
        this.translationKey = translationKey;
    }

    @Override
    public @NotNull TranslationKey translationKey() {
        return translationKey;
    }
}
