package bet.astral.fluffy.api.setting;

import bet.astral.fluffy.api.setting.actionbar.Designable;
import bet.astral.messenger.v2.placeholder.Placeholder;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderCollection;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderList;
import bet.astral.messenger.v2.translation.TranslationKey;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.UUID;
import java.util.function.Function;

public class EnumSetting<E extends Enum<?>> extends Setting<E> {
    public EnumSetting(UUID uniqueId, TranslationKey name, E value) {
        super(uniqueId, name, value);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void parse(Object v) {
        String value = v.toString();
        Enum<?> match = Arrays.stream(this.getValue().getClass().getEnumConstants())
                .filter(e -> e.name().equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No enum constant named: " + value));
        this.setValue((E) match);
    }

    @Override
    public String serialize() {
        return getValue() != null ? getValue().name() : "";
    }

    @Override
    public Setting<E> clone() {
        return new EnumSetting<>(getUniqueId(), getName(), getValue());
    }

    @Override
    @SuppressWarnings("unchecked")
    public void settingClicked() {
        E[] constants = (E[]) getValue().getClass().getEnumConstants();
        int index = getValue().ordinal();
        index++;
        if (index >= constants.length) {
            index = 0;
        }
        setValue(constants[index]);
    }

    @Override
    public PlaceholderCollection getPlaceholders(@NotNull Function<TranslationKey, Component> translator) {
        PlaceholderList placeholders = new PlaceholderList();
        if (getValue() instanceof Designable designable) {
            Component rendered = translator.apply(designable.translationKey());
            placeholders.add(Placeholder.of("design", rendered));
            placeholders.add(Placeholder.of("value", rendered));
        } else if (getValue() != null) {
            placeholders.add("design", getValue().name());
            placeholders.add("value", getValue().name());
        }
        return placeholders;
    }
}