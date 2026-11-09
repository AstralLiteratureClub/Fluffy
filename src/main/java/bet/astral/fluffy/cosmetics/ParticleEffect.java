package bet.astral.fluffy.cosmetics;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.messenger.FluffyMessenger;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static bet.astral.fluffy.cosmetics.parser.EffectParser.parseHex;

/**
 * Fully configurable particle effect.
 * <p>
 * Every value can be configured in the cosmetics json files:
 * <ul>
 *     <li>{@code particle} - particle key (e.g. minecraft:flame)</li>
 *     <li>{@code amount} - particles spawned per point</li>
 *     <li>{@code x}, {@code y}, {@code z} / {@code spread} - random offset (spread) of the particles</li>
 *     <li>{@code extra} - particle speed / extra value (decimal)</li>
 *     <li>{@code data} - particle data (block / item key, hex color, "#color,size", "#from,#to,size", number)</li>
 *     <li>{@code offset-x}, {@code offset-y}, {@code offset-z} - offset of the effect origin</li>
 *     <li>{@code force} - show to players far away</li>
 *     <li>{@code shape} - POINT, CIRCLE, SPHERE, PILLAR, SPIRAL</li>
 *     <li>{@code radius}, {@code height}, {@code points} - shape settings</li>
 * </ul>
 */
public class ParticleEffect extends Effect {
    private final Particle particle;
    private final int amount;
    private final double x;
    private final double y;
    private final double z;
    private final double extra;
    private final Object particleData;
    private final Vector offset;
    private final boolean force;
    private final Shape shape;
    private final double radius;
    private final double height;
    private final int points;

    public ParticleEffect(FluffyCombat plugin, String name, Particle particle, int amount, double x, double y, double z, double extra, String data) {
        this(plugin, name, particle, amount, x, y, z, extra, data, new Vector(), false, Shape.POINT, 0.5, 2.0, 12);
    }

    public ParticleEffect(FluffyCombat plugin, String name, @NotNull Particle particle, int amount, double x, double y, double z, double extra, @Nullable String data,
                          @NotNull Vector offset, boolean force, @NotNull Shape shape, double radius, double height, int points) {
        super(plugin, name);
        this.particle = particle;
        this.amount = Math.max(0, amount);
        this.x = x;
        this.y = y;
        this.z = z;
        this.extra = extra;
        this.offset = offset;
        this.force = force;
        this.shape = shape;
        this.radius = radius;
        this.height = height;
        this.points = Math.max(1, points);

        Type type = Type.findTypeByParticle(particle);
        Object parsed = type.createData(data);
        if (parsed == null && type.requiresData()) {
            parsed = type.defaultData();
        }
        if (parsed == null && particle.getDataType() != Void.class && type == Type.NORMAL) {
            throw new IllegalStateException("Particle " + particle.getKey() + " requires data of type " + particle.getDataType().getSimpleName() + " which is not supported in cosmetics.");
        }
        this.particleData = parsed;
    }

    @Override
    public void run(OfflinePlayer player, Entity entity, Location location, EffectData effectData) {
        if (location == null || location.getWorld() == null) {
            return;
        }
        Location origin = location.clone().add(offset);
        World world = origin.getWorld();
        try {
            switch (shape) {
                case POINT -> spawn(world, origin);
                case CIRCLE -> {
                    for (int i = 0; i < points; i++) {
                        double angle = 2 * Math.PI * i / points;
                        spawn(world, origin.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius));
                    }
                }
                case SPHERE -> {
                    // Fibonacci sphere for an even distribution
                    double golden = Math.PI * (3 - Math.sqrt(5));
                    for (int i = 0; i < points; i++) {
                        double yy = points == 1 ? 0 : 1 - (i / (double) (points - 1)) * 2;
                        double r = Math.sqrt(1 - yy * yy);
                        double theta = golden * i;
                        spawn(world, origin.clone().add(Math.cos(theta) * r * radius, yy * radius, Math.sin(theta) * r * radius));
                    }
                }
                case PILLAR -> {
                    for (int i = 0; i < points; i++) {
                        spawn(world, origin.clone().add(0, height * i / points, 0));
                    }
                }
                case SPIRAL -> {
                    for (int i = 0; i < points; i++) {
                        double progress = i / (double) points;
                        double angle = progress * 4 * Math.PI;
                        spawn(world, origin.clone().add(Math.cos(angle) * radius, height * progress, Math.sin(angle) * radius));
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            getPlugin().getComponentLogger().warn("Couldn't spawn particle {} for cosmetic {}: {}", particle.getKey(), getName(), e.getMessage());
        }
    }

    private void spawn(World world, Location location) {
        world.spawnParticle(particle, location, amount, x, y, z, extra, particleData, force);
    }

    @Override
    public void loadTranslations(FluffyMessenger messenger) {
    }

    public enum Shape {
        POINT,
        CIRCLE,
        SPHERE,
        PILLAR,
        SPIRAL
    }

    private enum Type {
        NORMAL(Void.class),
        BLOCK(BlockData.class) {
            @Override
            public Object createData(String data) {
                Material material = parseMaterial(data);
                return material != null && material.isBlock() ? material.createBlockData() : null;
            }

            @Override
            public Object defaultData() {
                return Material.REDSTONE_BLOCK.createBlockData();
            }
        },
        ITEM(ItemStack.class) {
            @Override
            public Object createData(String data) {
                Material material = parseMaterial(data);
                return material != null && material.isItem() ? ItemStack.of(material) : null;
            }

            @Override
            public Object defaultData() {
                return ItemStack.of(Material.REDSTONE);
            }
        },
        COLOR(Color.class) {
            @Override
            public Object createData(String data) {
                if (data == null || data.isBlank()) {
                    return null;
                }
                return parseColor(data.split(",")[0].trim());
            }

            @Override
            public Object defaultData() {
                return Color.WHITE;
            }
        },
        DUST(Particle.DustOptions.class) {
            @Override
            public Object createData(String data) {
                if (data == null || data.isBlank()) {
                    return null;
                }
                String[] split = data.split(",");
                Color color = parseColor(split[0].trim());
                float size = split.length > 1 ? parseFloat(split[1], 1F) : 1F;
                return new Particle.DustOptions(color != null ? color : Color.RED, size);
            }

            @Override
            public Object defaultData() {
                return new Particle.DustOptions(Color.RED, 1F);
            }
        },
        DUST_TRANSITION(Particle.DustTransition.class) {
            @Override
            public Object createData(String data) {
                if (data == null || data.isBlank()) {
                    return null;
                }
                String[] split = data.split(",");
                Color from = parseColor(split[0].trim());
                Color to = split.length > 1 ? parseColor(split[1].trim()) : null;
                float size = split.length > 2 ? parseFloat(split[2], 1F) : 1F;
                if (from == null) from = Color.RED;
                if (to == null) to = from;
                return new Particle.DustTransition(from, to, size);
            }

            @Override
            public Object defaultData() {
                return new Particle.DustTransition(Color.RED, Color.WHITE, 1F);
            }
        },
        FLOAT(Float.class) {
            @Override
            public Object createData(String data) {
                return data == null || data.isBlank() ? null : parseFloat(data, 0F);
            }

            @Override
            public Object defaultData() {
                return 0F;
            }
        },
        INT(Integer.class) {
            @Override
            public Object createData(String data) {
                if (data == null || data.isBlank()) {
                    return null;
                }
                try {
                    return Integer.parseInt(data.trim());
                } catch (NumberFormatException e) {
                    return null;
                }
            }

            @Override
            public Object defaultData() {
                return 0;
            }
        },
        ;

        private final Class<?> clazz;

        Type(Class<?> clazz) {
            this.clazz = clazz;
        }

        public static Type findTypeByParticle(Particle particle) {
            Class<?> dataType = particle.getDataType();
            for (Type type : Type.values()) {
                if (type.clazz == dataType) {
                    return type;
                }
            }
            if (dataType == float.class) return FLOAT;
            if (dataType == int.class) return INT;
            return NORMAL;
        }

        public boolean requiresData() {
            return this != NORMAL;
        }

        public Object createData(String data) {
            return null;
        }

        public Object defaultData() {
            return null;
        }

        private static @Nullable Material parseMaterial(String data) {
            if (data == null || data.isBlank()) {
                return null;
            }
            String type = data.split(",")[0].trim();
            Material material = Material.matchMaterial(type);
            if (material == null && type.contains(":")) {
                material = Material.matchMaterial(type.substring(type.indexOf(':') + 1));
            }
            return material;
        }

        private static float parseFloat(String value, float orElse) {
            try {
                return Float.parseFloat(value.trim());
            } catch (NumberFormatException e) {
                return orElse;
            }
        }

        private static @Nullable Color parseColor(String value) {
            if (value == null || value.isBlank()) {
                return null;
            }
            if (value.startsWith("#")) {
                return parseHex(value);
            }
            try {
                return Color.fromRGB(Integer.parseInt(value) & 0xFFFFFF);
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }
}
