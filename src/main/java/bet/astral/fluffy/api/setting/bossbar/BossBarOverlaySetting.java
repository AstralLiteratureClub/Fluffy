package bet.astral.fluffy.api.setting.bossbar;

import bet.astral.fluffy.api.setting.actionbar.Designable;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.translation.TranslationKey;
import net.kyori.adventure.bossbar.BossBar;
import org.jetbrains.annotations.NotNull;

public enum BossBarOverlaySetting implements Designable {
    PROGRESS(BossBar.Overlay.PROGRESS, Translations.SETTING_VALUE_BOSS_BAR_OVERLAY_PROGRESS),
    NOTCHED_6(BossBar.Overlay.NOTCHED_6, Translations.SETTING_VALUE_BOSS_BAR_OVERLAY_NOTCHED_6),
    NOTCHED_10(BossBar.Overlay.NOTCHED_10, Translations.SETTING_VALUE_BOSS_BAR_OVERLAY_NOTCHED_10),
    NOTCHED_12(BossBar.Overlay.NOTCHED_12, Translations.SETTING_VALUE_BOSS_BAR_OVERLAY_NOTCHED_12),
    NOTCHED_20(BossBar.Overlay.NOTCHED_20, Translations.SETTING_VALUE_BOSS_BAR_OVERLAY_NOTCHED_20);

    private final BossBar.Overlay overlay;
    private final TranslationKey translationKey;

    BossBarOverlaySetting(BossBar.Overlay overlay, TranslationKey translationKey) {
        this.overlay = overlay;
        this.translationKey = translationKey;
    }

    public BossBar.Overlay toBossBarOverlay() {
        return overlay;
    }

    @Override
    public @NotNull TranslationKey translationKey() {
        return translationKey;
    }
}
