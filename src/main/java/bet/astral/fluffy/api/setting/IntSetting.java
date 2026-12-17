package bet.astral.fluffy.api.setting;

import bet.astral.messenger.v2.placeholder.collection.PlaceholderCollection;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderList;
import bet.astral.messenger.v2.translation.TranslationKey;
import lombok.Getter;

import java.util.UUID;

@Getter
public class IntSetting extends Setting<Integer> {
    private Integer maxValue;
    private final Integer minValue;

    public IntSetting(UUID uniqueId, TranslationKey name, Integer maxValue, Integer minValue, Integer value) {
        super(uniqueId, name, value);
        this.maxValue = maxValue;
        this.minValue = minValue;
        setValue(value);
    }

    public void setMaxValue(int maxValue) {
        this.maxValue = Math.max(minValue, maxValue);
        if (getValue() != null) {
            setValue(getValue());
        }
    }

    @Override
    public void parse(Object v) {
        if (v instanceof Number n) {
            this.setValue(n.intValue());
        } else {
            this.setValue(Integer.parseInt(String.valueOf(v)));
        }
    }

    @Override
    public String serialize() {
        return String.valueOf(getValue());
    }

    @Override
    public Setting<Integer> clone() {
        return new IntSetting(getUniqueId(), getName(), maxValue, minValue, getValue());
    }

    @Override
    public void settingClicked() {
        int value = getValue();
        value++;
        if (value > maxValue) {
            value = minValue;
        } else if (value < minValue) {
            value = minValue;
        }
        this.setValue(value);
    }

    @Override
    public void setValue(Integer value) {
        if (value == null || value < minValue) {
            value = minValue;
        } else if (value > maxValue) {
            value = maxValue;
        }
        super.setValue(value);
    }

    @Override
    public PlaceholderCollection getPlaceholders(@org.jetbrains.annotations.NotNull java.util.function.Function<TranslationKey, net.kyori.adventure.text.Component> translator) {
        PlaceholderList placeholders = new PlaceholderList();
        placeholders.add("value", String.valueOf(getValue()));
        placeholders.add("design", String.valueOf(getValue()));
        return placeholders;
    }
}
