package bet.astral.fluffy.api.setting.actionbar;

import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.translation.TranslationKey;
import org.jetbrains.annotations.NotNull;

public enum ActionBarBarMode implements Designable {
    NONE(Translations.SETTING_VALUE_ACTION_BAR_BAR_MODE_NONE),
    TIMER(Translations.SETTING_VALUE_ACTION_BAR_BAR_MODE_TIMER),
    HEALTH(Translations.SETTING_VALUE_ACTION_BAR_BAR_MODE_HEALTH),
    SWITCH_HEALTH_TIMER(Translations.SETTING_VALUE_ACTION_BAR_BAR_MODE_SWITCH_HEALTH_TIMER);

    private final TranslationKey translationKey;

    ActionBarBarMode(TranslationKey translationKey) {
        this.translationKey = translationKey;
    }

    @Override
    public @NotNull TranslationKey translationKey() {
        return translationKey;
    }
}
