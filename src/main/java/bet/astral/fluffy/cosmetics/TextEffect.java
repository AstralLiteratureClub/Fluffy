package bet.astral.fluffy.cosmetics;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.messenger.FluffyMessenger;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.util.Vector;

public class TextEffect extends AbstractTextEffect {
    private final Component component;

    public TextEffect(FluffyCombat plugin, String name, String text, boolean seeThrough, boolean shadowed, Display.Billboard billboard, Color background, Animation animation) {
        this(plugin, name, Component.text(text), seeThrough, shadowed, billboard, background, animation, 20L, 1.0f, new Vector(0, 0, 0), 0.0);
    }

    public TextEffect(FluffyCombat plugin, String name, Component component, boolean seeThrough, boolean shadowed, Display.Billboard billboard, Color background, Animation animation) {
        this(plugin, name, component, seeThrough, shadowed, billboard, background, animation, 20L, 1.0f, new Vector(0, 0, 0), 0.0);
    }

    public TextEffect(FluffyCombat plugin, String name, Component component, boolean seeThrough, boolean shadowed, Display.Billboard billboard, Color background, Animation animation,
                      long duration, float scale, Vector offset, double randomSpread) {
        super(plugin, name, seeThrough, shadowed, billboard, background, animation, duration, scale, offset, randomSpread);
        this.component = component;
    }

    @Override
    public Component getDisplay(OfflinePlayer player, Entity entity, EffectData effectData) {
        return component;
    }

    @Override
    public void loadTranslations(FluffyMessenger messenger) {
    }
}
