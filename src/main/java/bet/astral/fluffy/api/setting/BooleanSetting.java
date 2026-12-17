package bet.astral.fluffy.api.setting;

import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.placeholder.Placeholder;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderCollection;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderList;
import bet.astral.messenger.v2.translation.TranslationKey;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.function.Function;

public class BooleanSetting extends Setting<Boolean> {
    public BooleanSetting(UUID uniqueId, TranslationKey name, Boolean value) {
        super(uniqueId, name, value);
    }

    @Override
    public void parse(Object v) {
        if (v instanceof Boolean b) {
            this.setValue(b);
        } else {
            this.setValue(Boolean.parseBoolean(String.valueOf(v)));
        }
    }

    @Override
    public String serialize() {
        return String.valueOf(Boolean.TRUE.equals(getValue()));
    }

    @Override
    public Setting<Boolean> clone() {
        return new BooleanSetting(getUniqueId(), getName(), getValue());
    }

    @Override
    public void settingClicked() {
        setValue(!Boolean.TRUE.equals(getValue()));
    }

    @Override
    public PlaceholderCollection getPlaceholders(@NotNull Function<TranslationKey, Component> translator) {
        boolean enabled = Boolean.TRUE.equals(getValue());
        Component state = translator.apply(enabled ? Translations.SETTING_VALUE_ENABLED : Translations.SETTING_VALUE_DISABLED);
        PlaceholderList placeholders = new PlaceholderList();
        placeholders.add(Placeholder.of("value", state));
        placeholders.add(Placeholder.of("design", state));
        return placeholders;
    }
}
