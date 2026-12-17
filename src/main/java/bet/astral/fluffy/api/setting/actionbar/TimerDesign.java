package bet.astral.fluffy.api.setting.actionbar;

import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.translation.TranslationKey;
import org.jetbrains.annotations.NotNull;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public enum TimerDesign implements Designable {
    MINUTES_AND_SECONDS_ROUNDED_DECIMAL("%mm %ss", "0.0", Translations.SETTING_VALUE_TIMER_DESIGN_MINUTES_AND_SECONDS_ROUNDED_DECIMAL),
    MINUTES_AND_SECONDS_ROUNDED("%mm %ss", "0", Translations.SETTING_VALUE_TIMER_DESIGN_MINUTES_AND_SECONDS_ROUNDED),
    MINUTES_AND_SECONDS_DECIMAL("%m:%s", "00.0", Translations.SETTING_VALUE_TIMER_DESIGN_MINUTES_AND_SECONDS_DECIMAL),
    MINUTES_AND_SECONDS("%m:%s", "00", Translations.SETTING_VALUE_TIMER_DESIGN_MINUTES_AND_SECONDS),
    SECONDS_ROUNDED("%ss", "0.0", Translations.SETTING_VALUE_TIMER_DESIGN_SECONDS_ROUNDED),
    SECONDS("%ss", "0", Translations.SETTING_VALUE_TIMER_DESIGN_SECONDS);

    private final ThreadLocal<DecimalFormat> formatter;
    private final String timeFormat;
    private final String secondsFormat;
    private final TranslationKey translationKey;

    TimerDesign(String timeFormat, String secondsFormat, TranslationKey translationKey) {
        this.timeFormat = timeFormat;
        this.secondsFormat = secondsFormat;
        this.translationKey = translationKey;
        this.formatter = ThreadLocal.withInitial(() -> new DecimalFormat(secondsFormat, DecimalFormatSymbols.getInstance(Locale.US)));
    }

    public String format(int ticks) {
        double seconds = Math.max(0, ticks) * 0.05;
        DecimalFormat df = formatter.get();

        switch (this) {
            case SECONDS, SECONDS_ROUNDED -> {
                String formatted = df.format(seconds);
                return this.timeFormat.replace("%s", formatted);
            }
            default -> {
                int minutes = (int) (seconds / 60);
                double remainingSeconds = seconds % 60;
                double roundingThreshold = secondsFormat.contains(".") ? 59.95 : 59.5;
                if (remainingSeconds >= roundingThreshold) {
                    minutes++;
                    remainingSeconds = 0;
                }
                return this.timeFormat
                        .replace("%m", String.valueOf(minutes))
                        .replace("%s", df.format(remainingSeconds));
            }
        }
    }

    @Override
    public @NotNull TranslationKey translationKey() {
        return translationKey;
    }
}
