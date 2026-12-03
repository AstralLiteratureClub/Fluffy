package bet.astral.fluffy.listeners.damage.block;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.listeners.damage.detection.DetectionHelper;
import lombok.Getter;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;

import java.util.UUID;

public class LiquidOwnerListener implements Listener {
	@Getter
	private final FluffyCombat fluffy;

	public LiquidOwnerListener(FluffyCombat fluffy) {
		this.fluffy = fluffy;
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	private void onLiquidMove(BlockFromToEvent event) {
		if (event.getBlock() != null && event.getToBlock() != null && event.getBlock().getType() == Material.LAVA){
			UUID owner = DetectionHelper.getBlockOwner(event.getBlock());
			if (owner != null)
				DetectionHelper.setBlockOwner(Bukkit.getOfflinePlayer(owner), event.getToBlock(), event.getBlock().getType());
		}
	}


	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	private void onLiquidPlace(PlayerBucketEmptyEvent event) {
		if (event.getBlock() == null || event.getPlayer() == null) {
			return;
		}
		Block block = event.getBlock();
		if (event.getBucket() == Material.LAVA_BUCKET) {
			DetectionHelper.setBlockOwner(event.getPlayer(), block, Material.LAVA);
		}
	}

	private Material bucketMapper(Material material){
		switch (material){
			case WATER_BUCKET -> {
				return Material.WATER;
			}
			case LAVA_BUCKET -> {
				return Material.LAVA;
			}
		}
		return null;
	}
}
