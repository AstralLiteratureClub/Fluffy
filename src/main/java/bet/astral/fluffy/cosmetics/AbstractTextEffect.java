package bet.astral.fluffy.cosmetics;

import bet.astral.fluffy.FluffyCombat;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.ThreadLocalRandom;

public abstract class AbstractTextEffect extends Effect {
    private final boolean seeThrough;
    private final boolean shadowed;
    private final Display.Billboard billboard;
    private final Color backgroundColor;
    private final Animation animation;
    private final long duration;
    private final float scale;
    private final Vector offset;
    private final double randomSpread;

    public AbstractTextEffect(FluffyCombat plugin, String name, boolean seeThrough, boolean shadowed, Display.Billboard billboard, Color backgroundColor, Animation animation) {
        this(plugin, name, seeThrough, shadowed, billboard, backgroundColor, animation, 20L, 1.0f, new Vector(0, 0, 0), 0.0);
    }

    public AbstractTextEffect(FluffyCombat plugin, String name, boolean seeThrough, boolean shadowed, Display.Billboard billboard, Color backgroundColor, Animation animation,
                              long duration, float scale, @NotNull Vector offset, double randomSpread) {
        super(plugin, name);
        this.seeThrough = seeThrough;
        this.shadowed = shadowed;
        this.billboard = billboard;
        this.backgroundColor = backgroundColor;
        this.animation = animation != null ? animation : Animation.STAY;
        this.duration = Math.max(1L, duration);
        this.scale = scale > 0 ? scale : 1.0f;
        this.offset = offset;
        this.randomSpread = Math.max(0.0, randomSpread);
    }

    public abstract Component getDisplay(OfflinePlayer player, Entity entity, EffectData effectData);

    @Override
    public void run(OfflinePlayer player, Entity entity, Location location, EffectData effectData) {
        Component display = getDisplay(player, entity, effectData);
        if (display == null || location == null || location.getWorld() == null) return;

        Location spawnLoc = location.clone().add(offset);
        if (randomSpread > 0) {
            double rx = (ThreadLocalRandom.current().nextDouble() * 2 - 1) * randomSpread;
            double ry = (ThreadLocalRandom.current().nextDouble() * 2 - 1) * randomSpread;
            double rz = (ThreadLocalRandom.current().nextDouble() * 2 - 1) * randomSpread;
            spawnLoc.add(rx, ry, rz);
        }

        spawnLoc.getWorld().spawn(spawnLoc, TextDisplay.class, t -> {
            t.text(display);
            t.setBillboard(billboard);
            t.setSeeThrough(seeThrough);
            if (shadowed) {
                t.setShadowed(true);
            }
            t.setPersistent(false);
            if (backgroundColor != null) {
                t.setBackgroundColor(backgroundColor);
            }

            Transformation transformation = animation.getAnimationTransformation(scale);
            Transformation initialTransformation = animation.getInitialSize(scale);

            if (initialTransformation != null) {
                t.setTransformation(initialTransformation);
            } else if (scale != 1.0f) {
                t.setTransformation(new Transformation(
                        new org.joml.Vector3f(0f, 0f, 0f),
                        new org.joml.AxisAngle4f(),
                        new org.joml.Vector3f(scale, scale, scale),
                        new org.joml.AxisAngle4f()
                ));
            }

            if (transformation != null) {
                t.getScheduler().runDelayed(getPlugin(), task -> {
                    if (!t.isValid()) {
                        return;
                    }
                    int interpDuration = (int) Math.max(1, duration - 2);
                    t.setInterpolationDelay(0);
                    t.setInterpolationDuration(interpDuration);
                    t.setTransformation(transformation);
                }, null, 2);
            }

            // Auto-remove text display
            t.getScheduler().runDelayed(getPlugin(), task -> {
                if (t.isValid()) {
                    t.remove();
                }
            }, null, duration);
        });
    }

    public enum Animation {
        EXPAND {
            @Override
            public Transformation getAnimationTransformation(float scale) {
                return new Transformation(
                        new org.joml.Vector3f(0f, 0f, 0f),
                        new org.joml.AxisAngle4f(),
                        new org.joml.Vector3f(scale, scale, scale),
                        new org.joml.AxisAngle4f()
                );
            }

            @Override
            public Transformation getInitialSize(float scale) {
                return new Transformation(
                        new org.joml.Vector3f(0f, 0f, 0f),
                        new org.joml.AxisAngle4f(),
                        new org.joml.Vector3f(0.01f, 0.01f, 0.01f),
                        new org.joml.AxisAngle4f()
                );
            }
        },
        SHRINK {
            @Override
            public Transformation getAnimationTransformation(float scale) {
                return new Transformation(
                        new org.joml.Vector3f(0f, 0f, 0f),
                        new org.joml.AxisAngle4f(),
                        new org.joml.Vector3f(0.01f, 0.01f, 0.01f),
                        new org.joml.AxisAngle4f()
                );
            }

            @Override
            public Transformation getInitialSize(float scale) {
                return new Transformation(
                        new org.joml.Vector3f(0f, 0f, 0f),
                        new org.joml.AxisAngle4f(),
                        new org.joml.Vector3f(scale, scale, scale),
                        new org.joml.AxisAngle4f()
                );
            }
        },
        FLOAT_UP {
            @Override
            public Transformation getAnimationTransformation(float scale) {
                return new Transformation(
                        new org.joml.Vector3f(0f, 0.6f, 0f),
                        new org.joml.AxisAngle4f(),
                        new org.joml.Vector3f(scale * 0.8f, scale * 0.8f, scale * 0.8f),
                        new org.joml.AxisAngle4f()
                );
            }

            @Override
            public Transformation getInitialSize(float scale) {
                return new Transformation(
                        new org.joml.Vector3f(0f, 0f, 0f),
                        new org.joml.AxisAngle4f(),
                        new org.joml.Vector3f(scale, scale, scale),
                        new org.joml.AxisAngle4f()
                );
            }
        },
        STAY;

        public Transformation getAnimationTransformation(float scale) {
            return null;
        }

        public Transformation getInitialSize(float scale) {
            return null;
        }
    }
}
