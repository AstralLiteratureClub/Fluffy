package bet.astral.fluffy.api.cooldowns;

import bet.astral.fluffy.FluffyCombat;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;

public class EnderPearlCooldown extends Cooldown {
	public EnderPearlCooldown(FluffyCombat fluffy, double seconds, NamespacedKey sound, boolean message, boolean resetCombatTime) {
		super(fluffy, Material.ENDER_PEARL, seconds, sound, message, resetCombatTime);
	}

	@Override
	public void handleCooldown(Player player) {
		super.handleCooldown(player);
		player.getScheduler().runDelayed(fluffy(), task -> {
			player.setCooldown(Material.ENDER_PEARL, ticks());
		}, null, 3L);
	}
}