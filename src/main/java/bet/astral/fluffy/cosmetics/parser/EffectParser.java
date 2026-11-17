package bet.astral.fluffy.cosmetics.parser;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.cosmetics.*;
import bet.astral.fluffy.cosmetics.Effect;
import bet.astral.fluffy.cosmetics.manager.EffectManager;
import bet.astral.messenger.v2.component.ComponentBaseBuilder;
import bet.astral.messenger.v2.component.ComponentPart;
import bet.astral.messenger.v2.component.ComponentType;
import bet.astral.messenger.v2.source.LanguageTable;
import bet.astral.messenger.v2.translation.TranslationKey;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.entity.Display;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

public class EffectParser {
    private final FluffyCombat fluffy;
    private final EffectManager effectManager;

    public EffectParser(FluffyCombat fluffy, EffectManager effectManager) {
        this.fluffy = fluffy;
        this.effectManager = effectManager;
    }

    public void parse(File file) {
        try {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            JsonReader reader = gson.newJsonReader(new FileReader(file));
            JsonElement element = gson.fromJson(reader, JsonElement.class);

            if (element == null || !element.isJsonObject()) {
                return;
            }

            JsonObject root = element.getAsJsonObject();
            LanguageTable languageTable = fluffy.getMessenger().getLanguageTable(Locale.US);

            // Register all top-level string translation keys directly into language table
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                String key = entry.getKey();
                if (key.equals("effects")) continue;
                if (entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isString()) {
                    String strVal = entry.getValue().getAsString();
                    if (languageTable != null) {
                        try {
                            Component comp = MiniMessage.miniMessage().deserialize(strVal);
                            ComponentBaseBuilder builder = new ComponentBaseBuilder(TranslationKey.of(key));
                            builder.setComponentPart(ComponentType.CHAT, ComponentPart.of(comp));
                            languageTable.addComponentBase(TranslationKey.of(key), builder.build());
                        } catch (Exception ignored) {
                        }
                    }
                }
            }

            JsonElement effectsElem = root.get("effects");
            if (effectsElem != null && effectsElem.isJsonArray()) {
                for (JsonElement jsonElement : effectsElem.getAsJsonArray()) {
                    if (jsonElement.isJsonObject()) {
                        ConfigurableEffect effect = parse(jsonElement.getAsJsonObject());
                        if (effect == null) {
                            continue;
                        }
                        effectManager.registerEffect(effect);
                    }
                }
            }
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (Exception e) {
            fluffy.getComponentLogger().error("Failed to parse cosmetic config {}: {}", file.getName(), e.getMessage());
        }
    }

    public ConfigurableEffect parse(@NotNull JsonObject obj) {
        if (!obj.has("name")) {
            return null;
        }
        String name = obj.get("name").getAsString();
        try {
            String materialName = obj.has("material") ? obj.get("material").getAsString() : "minecraft:stone";
            NamespacedKey matKey = NamespacedKey.fromString(materialName);
            Material material = matKey != null ? Registry.MATERIAL.get(matKey) : null;
            if (material == null) {
                material = Material.MAGMA_CREAM;
            }

            String permission = obj.has("permission") && !obj.get("permission").isJsonNull()
                    ? obj.get("permission").getAsString()
                    : null;

            List<Effect> effects = new ArrayList<>();
            JsonElement actionsElem = obj.get("action");
            if (actionsElem != null && actionsElem.isJsonArray()) {
                for (JsonElement element : actionsElem.getAsJsonArray()) {
                    if (!element.isJsonObject()) continue;
                    JsonObject action = element.getAsJsonObject();

                    try {
                        String typeStr = action.has("type") ? action.get("type").getAsString().toUpperCase(Locale.ROOT) : "PARTICLE";
                        Type type = Type.valueOf(typeStr);
                        Effect effect = switch (type) {
                            case PARTICLE -> parseParticleEffect(name, action);
                            case TEXT -> parseTextEffect(name, action);
                            case TRANSLATION -> parseTranslationEffect(name, action);
                        };

                        if (effect != null) {
                            effects.add(effect);
                        }
                    } catch (IllegalArgumentException e) {
                        fluffy.getLogger().warning("Invalid action type in cosmetic " + name + ": " + e.getMessage());
                    } catch (Exception e) {
                        fluffy.getComponentLogger().warn("Error parsing action in cosmetic {}: {}", name, e.getMessage());
                    }
                }
            }

            String formattedKey = effectManager.getName() + "." + name.toLowerCase() + ".name";
            String descKey = effectManager.getName() + "." + name.toLowerCase() + ".description";
            LanguageTable languageTable = fluffy.getMessenger().getLanguageTable(Locale.US);
            if (languageTable != null) {
                if (obj.has("display-name") && obj.get("display-name").isJsonPrimitive()) {
                    try {
                        Component comp = MiniMessage.miniMessage().deserialize(obj.get("display-name").getAsString());
                        ComponentBaseBuilder builder = new ComponentBaseBuilder(TranslationKey.of(formattedKey));
                        builder.setComponentPart(ComponentType.CHAT, ComponentPart.of(comp));
                        languageTable.addComponentBase(TranslationKey.of(formattedKey), builder.build());
                    } catch (Exception ignored) {
                    }
                } else if (obj.has("title") && obj.get("title").isJsonPrimitive()) {
                    try {
                        Component comp = MiniMessage.miniMessage().deserialize(obj.get("title").getAsString());
                        ComponentBaseBuilder builder = new ComponentBaseBuilder(TranslationKey.of(formattedKey));
                        builder.setComponentPart(ComponentType.CHAT, ComponentPart.of(comp));
                        languageTable.addComponentBase(TranslationKey.of(formattedKey), builder.build());
                    } catch (Exception ignored) {
                    }
                }
                if (obj.has("description") && obj.get("description").isJsonPrimitive()) {
                    try {
                        Component comp = MiniMessage.miniMessage().deserialize(obj.get("description").getAsString());
                        ComponentBaseBuilder builder = new ComponentBaseBuilder(TranslationKey.of(descKey));
                        builder.setComponentPart(ComponentType.CHAT, ComponentPart.of(comp));
                        languageTable.addComponentBase(TranslationKey.of(descKey), builder.build());
                    } catch (Exception ignored) {
                    }
                }
            }

            return new ConfigurableEffect(
                    effects,
                    fluffy,
                    name,
                    TranslationKey.of(formattedKey),
                    TranslationKey.of(descKey),
                    ItemStack.of(material),
                    permission
            );
        } catch (Exception e) {
            fluffy.getComponentLogger().warn("Couldn't load cosmetic {} skipping it: {}", name, e.getMessage());
        }
        return null;
    }

    private @Nullable ParticleEffect parseParticleEffect(String name, JsonObject obj) {
        if (!obj.has("particle")) {
            return null;
        }
        String particleName = obj.get("particle").getAsString();
        NamespacedKey particleKey = NamespacedKey.fromString(particleName);
        Particle particle = particleKey != null ? Registry.PARTICLE_TYPE.get(particleKey) : null;
        if (particle == null) {
            throw new IllegalStateException("Unknown particle type: " + particleName);
        }

        int amount = getOrElse(obj.get("amount"), JsonElement::getAsInt, 1);
        double spread = getOrElse(obj.get("spread"), JsonElement::getAsDouble, 0.1D);
        double x = getOrElse(obj.get("x"), JsonElement::getAsDouble, spread);
        double y = getOrElse(obj.get("y"), JsonElement::getAsDouble, spread);
        double z = getOrElse(obj.get("z"), JsonElement::getAsDouble, spread);
        double extra = getOrElse(obj.get("extra"), JsonElement::getAsDouble, 0.0D);
        String data = getOrElse(obj.get("data"), JsonElement::getAsString, null);

        double offX = getOrElse(obj.get("offset-x"), JsonElement::getAsDouble, 0.0);
        double offY = getOrElse(obj.get("offset-y"), JsonElement::getAsDouble, 0.0);
        double offZ = getOrElse(obj.get("offset-z"), JsonElement::getAsDouble, 0.0);
        Vector offset = new Vector(offX, offY, offZ);

        boolean force = getOrElse(obj.get("force"), JsonElement::getAsBoolean, false);

        ParticleEffect.Shape shape = ParticleEffect.Shape.POINT;
        if (obj.has("shape")) {
            try {
                shape = ParticleEffect.Shape.valueOf(obj.get("shape").getAsString().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
            }
        }
        double radius = getOrElse(obj.get("radius"), JsonElement::getAsDouble, 0.5D);
        double height = getOrElse(obj.get("height"), JsonElement::getAsDouble, 1.5D);
        int points = getOrElse(obj.get("points"), JsonElement::getAsInt, 12);

        return new ParticleEffect(
                fluffy,
                name + "-particle-effect",
                particle,
                amount,
                x,
                y,
                z,
                extra,
                data,
                offset,
                force,
                shape,
                radius,
                height,
                points
        );
    }

    private @Nullable TextEffect parseTextEffect(String name, JsonObject obj) {
        String value = obj.has("text") ? obj.get("text").getAsString() : null;
        if (value == null) {
            return null;
        }
        Display.Billboard billboard = parseBillboard(obj);
        boolean seeThrough = getOrElse(obj.get("see-through"), JsonElement::getAsBoolean, false);
        boolean shadowed = getOrElse(obj.get("shadowed"), JsonElement::getAsBoolean, true);
        Color background = parseHex(getOrElse(obj.get("color"), JsonElement::getAsString, null));
        AbstractTextEffect.Animation animation = parseAnimation(obj);

        long duration = getOrElse(obj.get("duration"), JsonElement::getAsLong, 20L);
        float scale = getOrElse(obj.get("scale"), JsonElement::getAsFloat, 1.0f);
        Vector offset = parseOffset(obj);
        double randomSpread = getOrElse(obj.get("random-spread"), JsonElement::getAsDouble,
                getOrElse(obj.get("random-offset"), JsonElement::getAsDouble, 0.0));

        return new TextEffect(fluffy, name + "-text-effect", MiniMessage.miniMessage().deserialize(value),
                seeThrough, shadowed, billboard, background, animation, duration, scale, offset, randomSpread);
    }

    private @Nullable TextTranslationEffect parseTranslationEffect(String name, JsonObject obj) {
        String value = obj.has("translation") ? obj.get("translation").getAsString() : null;
        if (value == null) {
            return null;
        }
        Display.Billboard billboard = parseBillboard(obj);
        boolean seeThrough = getOrElse(obj.get("see-through"), JsonElement::getAsBoolean, false);
        boolean shadowed = getOrElse(obj.get("shadowed"), JsonElement::getAsBoolean, true);
        Color background = parseHex(getOrElse(obj.get("color"), JsonElement::getAsString, null));
        AbstractTextEffect.Animation animation = parseAnimation(obj);

        long duration = getOrElse(obj.get("duration"), JsonElement::getAsLong, 20L);
        float scale = getOrElse(obj.get("scale"), JsonElement::getAsFloat, 1.0f);
        Vector offset = parseOffset(obj);
        double randomSpread = getOrElse(obj.get("random-spread"), JsonElement::getAsDouble,
                getOrElse(obj.get("random-offset"), JsonElement::getAsDouble, 0.0));

        return new TextTranslationEffect(fluffy, name + "-text-effect", TranslationKey.of(value),
                seeThrough, shadowed, billboard, background, animation, duration, scale, offset, randomSpread);
    }

    private Display.Billboard parseBillboard(JsonObject obj) {
        return getOrElse(obj.get("billboard"), element -> {
            try {
                return Display.Billboard.valueOf(element.getAsString().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return Display.Billboard.CENTER;
            }
        }, Display.Billboard.CENTER);
    }

    private AbstractTextEffect.Animation parseAnimation(JsonObject obj) {
        return getOrElse(obj.get("animation"), element -> {
            try {
                return AbstractTextEffect.Animation.valueOf(element.getAsString().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return AbstractTextEffect.Animation.STAY;
            }
        }, AbstractTextEffect.Animation.STAY);
    }

    private Vector parseOffset(JsonObject obj) {
        double offX = getOrElse(obj.get("offset-x"), JsonElement::getAsDouble, 0.0);
        double offY = getOrElse(obj.get("offset-y"), JsonElement::getAsDouble, 0.0);
        double offZ = getOrElse(obj.get("offset-z"), JsonElement::getAsDouble, 0.0);
        return new Vector(offX, offY, offZ);
    }

    private <T> T getOrElse(JsonElement element, Function<JsonElement, T> elementToType, T orElse) {
        if (element == null || element.isJsonNull()) {
            return orElse;
        }
        try {
            return elementToType.apply(element);
        } catch (Exception e) {
            return orElse;
        }
    }

    public static Color parseHex(String color) {
        if (color == null || color.isBlank()) {
            return null;
        }
        try {
            String hex = color.startsWith("#") ? color.substring(1) : color;
            if (hex.length() == 6) {
                int red = Integer.parseInt(hex.substring(0, 2), 16);
                int green = Integer.parseInt(hex.substring(2, 4), 16);
                int blue = Integer.parseInt(hex.substring(4, 6), 16);
                return Color.fromRGB(red, green, blue);
            }
        } catch (NumberFormatException e) {
            FluffyCombat.getPlugin(FluffyCombat.class).getComponentLogger().warn("Couldn't parse hex color: {}", color);
        }
        return null;
    }

    enum Type {
        TRANSLATION,
        TEXT,
        PARTICLE
    }
}