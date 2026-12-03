package bet.astral.fluffy.listeners.damage.detection.block;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import bet.astral.fluffy.api.events.damage.combat.CombatDamageUsingRespawnAnchorEvent;
import bet.astral.fluffy.api.events.damage.precombat.PreCombatDamageUsingRespawnAnchorEvent;
import bet.astral.fluffy.listeners.BeginCombatListener;
import bet.astral.fluffy.listeners.damage.detection.DetectionHelper;
import bet.astral.fluffy.listeners.IgnoreRegistration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.type.RespawnAnchor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@IgnoreRegistration
public class AnchorDetection implements Listener {
	public final Map<Location, AnchorTag> detectionMap = new ConcurrentHashMap<>();
	private final FluffyCombat fluffyCombat;

	public AnchorDetection(FluffyCombat fluffyCombat) {
		this.fluffyCombat = fluffyCombat;
	}

	@EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
	private void onAnchorClick(PlayerInteractEvent event) {
		if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
			return;
		}
		World world = event.getPlayer().getWorld();
		World.Environment environment = world.getEnvironment();
		if (environment == World.Environment.NETHER) {
			return;
		}
		Block block = event.getClickedBlock();
		if (block == null) {
			return;
		}

		ItemStack itemStack = event.getPlayer().getInventory().getItemInMainHand();
		if (itemStack.getType() == Material.AIR) {
			itemStack = event.getPlayer().getInventory().getItemInOffHand();
		}
		if (block.getType() != Material.RESPAWN_ANCHOR) {
			return;
		}
		if (event.getPlayer().isSneaking()
				&& itemStack.getType() != Material.AIR) {
			return;
		}
		RespawnAnchor anchor = (RespawnAnchor) block.getBlockData();
		int charges = anchor.getCharges();
		Player player = event.getPlayer();
		Location location = block.getLocation().toBlockLocation();
		if (itemStack.getType() == Material.GLOWSTONE
				|| charges > 0) {
			AnchorTag anchorTag = new AnchorTag(location, player, itemStack, charges);
			detectionMap.put(location, anchorTag);
		}
		if (detectionMap.get(location) != null) {
			fluffyCombat.getServer().getAsyncScheduler().runDelayed(fluffyCombat,
					(x) -> detectionMap.remove(location),
					100, TimeUnit.MILLISECONDS);
		}
	}

	@EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
	private void onAnchorExplode(EntityDamageByBlockEvent event) {
		if (!fluffyCombat.getCombatConfig().isAnchorDetection()) {
			return;
		}
		if (!(event.getEntity() instanceof Player victim)) {
			return;
		}
		BlockState blockState = event.getDamagerBlockState();
		if (blockState == null) {
			return;
		}
		if (blockState.getType() != Material.RESPAWN_ANCHOR) {
			return;
		}
		Location location = blockState.getLocation().toBlockLocation();
		location.setWorld(victim.getWorld());
		AnchorTag tag = detectionMap.get(location);
		// Clear the tag after 3 ticks
		DetectionHelper.timedRemovalKeyIfSameValue(fluffyCombat, detectionMap, location, tag, 3);

		if (tag == null) {
			return;
		}


		if (tag.owner==victim && !FluffyCombat.debug){
			return;
		}

		PreCombatDamageUsingRespawnAnchorEvent preCombatDamageEvent = new PreCombatDamageUsingRespawnAnchorEvent(
				fluffyCombat, victim, tag.owner, blockState, event.getDamager(), tag.itemStack);
		preCombatDamageEvent.callEvent();

		if (preCombatDamageEvent.isCancelled()){
			event.setCancelled(true);
			return;
		}

		BeginCombatListener.handle(victim, tag.owner, blockState.getBlock(), CombatCause.RESPAWN_ANCHOR, tag.itemStack, event.getFinalDamage());
		CombatTag combatTag = fluffyCombat.getCombatManager().getLatest(victim);
		CombatDamageUsingRespawnAnchorEvent damageEvent = new CombatDamageUsingRespawnAnchorEvent(
				fluffyCombat, combatTag, victim, tag.owner, blockState, event.getDamager(), tag.itemStack);
		damageEvent.callEvent();
	}


	public FluffyCombat fluffyCombat() {
		return fluffyCombat;
	}

	public record AnchorTag(Location location, Player owner, ItemStack itemStack, int charges) {
		@Override
			public @NotNull String toString() {
				return "AnchorTag[" +
						"location=" + location + ", " +
						"owner=" + owner + ", " +
						"itemStack=" + itemStack + ", " +
						"charges=" + charges + ']';
			}
		}


}