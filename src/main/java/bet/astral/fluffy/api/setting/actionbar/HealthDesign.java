package bet.astral.fluffy.api.setting.actionbar;

import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.translation.TranslationKey;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public enum HealthDesign implements Designable {
    PRECISE("0.00", Translations.SETTING_VALUE_HEALTH_DESIGN_PRECISE),
    ROUNDED("0.0", Translations.SETTING_VALUE_HEALTH_DESIGN_ROUNDED),
    INTEGER("0", Translations.SETTING_VALUE_HEALTH_DESIGN_INTEGER);

    private final ThreadLocal<DecimalFormat> formatter;
    @Getter
    private final String format;
    private final TranslationKey translationKey;

    HealthDesign(String format, TranslationKey translationKey) {
        this.format = format;
        this.translationKey = translationKey;
        this.formatter = ThreadLocal.withInitial(() -> new DecimalFormat(format, DecimalFormatSymbols.getInstance(Locale.US)));
    }

    public DecimalFormat getFormatter() {
        return formatter.get();
    }

    public String format(int v) {
        return formatter.get().format(v);
    }

    public String format(double v) {
        return formatter.get().format(v);
    }

    public String format(float v) {
        return formatter.get().format(v);
    }

    @Override
    public @NotNull TranslationKey translationKey() {
        return translationKey;
    }
}
