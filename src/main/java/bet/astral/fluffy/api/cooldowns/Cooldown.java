package bet.astral.fluffy.api.cooldowns;

import bet.astral.fluffy.FluffyCombat;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class Cooldown implements Listener {
	private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();
	private final FluffyCombat fluffy;
	private final Material material;
	private final double seconds;
	private final int ticks;
	private final long millis;
	private final NamespacedKey sound;
	private final boolean message;
	private final boolean resetCombatTime;


	public Cooldown(FluffyCombat fluffy, Material material, double seconds, NamespacedKey sound, boolean message, boolean resetCombatTime) {
		this.fluffy = fluffy;
		this.material = material;
		this.seconds = Math.max(0.0, seconds);
		this.ticks = (int) Math.round(this.seconds * 20.0);
		this.millis = Math.round(this.seconds * 1000.0);
		this.sound = sound;
		this.message = message;
		this.resetCombatTime = resetCombatTime;
	}

	public Cooldown(FluffyCombat fluffy, Material material, double seconds, boolean message, boolean resetCombatTime) {
		this(fluffy, material, seconds, null, message, resetCombatTime);
	}


	public void handleCooldown(@NotNull Player player) {
		if (millis <= 0 || ticks <= 0) {
			return;
		}
		cooldowns.put(player.getUniqueId(), System.currentTimeMillis() + millis);
		player.setCooldown(material, ticks);
	}

	public boolean hasCooldown(@NotNull Player player) {
		return remainingMillis(player) > 0;
	}

	public long remainingMillis(@NotNull Player player) {
		Long expiresAt = cooldowns.get(player.getUniqueId());
		if (expiresAt == null) {
			return 0L;
		}
		long remaining = expiresAt - System.currentTimeMillis();
		if (remaining <= 0L) {
			cooldowns.remove(player.getUniqueId(), expiresAt);
			return 0L;
		}
		return remaining;
	}

	public int remainingTicks(@NotNull Player player) {
		long remaining = remainingMillis(player);
		if (remaining <= 0L) {
			return 0;
		}
		return (int) Math.ceil(remaining / 50.0);
	}

	public double remainingSeconds(@NotNull Player player) {
		return remainingMillis(player) / 1000.0;
	}

	public boolean remove(@NotNull UUID playerId) {
		return cooldowns.remove(playerId) != null;
	}

	public void remove(@NotNull Player player) {
		cooldowns.remove(player.getUniqueId());
		player.setCooldown(material, 0);
	}

	public void pruneIfExpired(@NotNull UUID playerId) {
		Long expiresAt = cooldowns.get(playerId);
		if (expiresAt != null && expiresAt <= System.currentTimeMillis()) {
			cooldowns.remove(playerId, expiresAt);
		}
	}

	public void clear() {
		cooldowns.clear();
	}

	public Material material() {
		return material;
	}

	public double seconds() {
		return seconds;
	}

	public int ticks() {
		return ticks;
	}

	public long millis() {
		return millis;
	}

	public FluffyCombat fluffy() {
		return fluffy;
	}

	@Nullable
	public NamespacedKey sound() {
		return sound;
	}

	public boolean message() {
		return message;
	}

	public boolean resetCombatTime() {
		return resetCombatTime;
	}
}
