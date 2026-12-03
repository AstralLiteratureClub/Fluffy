package bet.astral.fluffy.listeners.damage.detection.block;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.CombatCause;
import bet.astral.fluffy.api.combat.tag.CombatTag;
import bet.astral.fluffy.api.events.damage.combat.CombatDamageUsingBedEvent;
import bet.astral.fluffy.api.events.damage.precombat.PreCombatDamageUsingBedEvent;
import bet.astral.fluffy.listeners.BeginCombatListener;
import bet.astral.fluffy.listeners.IgnoreRegistration;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Bed;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
@IgnoreRegistration
public class BedDetection implements Listener {
	private final FluffyCombat fluffy;
	public final Map<Location, BedTag> detectionMap = new ConcurrentHashMap<>();

	public BedDetection(FluffyCombat fluffy) {
		this.fluffy = fluffy;
	}

	public void clear(Location location){
		if (location == null) return;
		BedTag tag = detectionMap.get(location);
		if (tag != null){
			if (tag.headLocation != null) detectionMap.remove(tag.headLocation);
			if (tag.bodyLocation != null) detectionMap.remove(tag.bodyLocation);
		}
	}

	public static Block getOppositePart(Block block) {
		Bed bedData = (Bed) block.getBlockData();
		Block face;
		if (bedData.getPart() == Bed.Part.HEAD) {
			face = block.getRelative(bedData.getFacing().getOppositeFace());
		} else {
			face = block.getRelative(bedData.getFacing());
		}
		if (!(face.getBlockData() instanceof Bed)) return null;
		return face;
	}


	@EventHandler
	private void onInteract(PlayerInteractEvent event) {
		if (!fluffy.getCombatConfig().isBedDetection()) {
			return;
		}
		if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
			return;
		}
		Player player = event.getPlayer();
		World world = player.getWorld();
		World.Environment environment = world.getEnvironment();
		if (environment != World.Environment.NETHER
				&& environment != World.Environment.THE_END) {
			return;
		}
		Block block = event.getClickedBlock();
		if (block == null) {
			return;
		}
		if (!(block.getBlockData() instanceof Bed bed)) {
			return;
		}
		ItemStack itemStack = player.getInventory().getItemInMainHand();
		if (itemStack.getType().isAir()) {
			itemStack = player.getInventory().getItemInOffHand();
		}
		if (player.isSneaking() && !itemStack.getType().isAir()) {
			return;
		}

		Bed.Part part = bed.getPart();
		Block headBed = part == Bed.Part.HEAD ? block : getOppositePart(block);
		Block footBed = part == Bed.Part.FOOT ? block : getOppositePart(block);
		Location headLoc = headBed != null ? headBed.getLocation().toBlockLocation() : null;
		Location footLoc = footBed != null ? footBed.getLocation().toBlockLocation() : null;
		BedTag tag = new BedTag(headLoc, footLoc, player, itemStack);
		if (headLoc != null) detectionMap.put(headLoc, tag);
		if (footLoc != null) detectionMap.put(footLoc, tag);
		fluffy.getServer().getAsyncScheduler().runDelayed(fluffy,
				(x) -> clear(headLoc != null ? headLoc : footLoc),
				2,
				TimeUnit.SECONDS
		);
	}

	@EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
	private void onBedExplode(EntityDamageByBlockEvent event) {
		if (!fluffy.getCombatConfig().isBedDetection()) {
			return;
		}
		if (!(event.getEntity() instanceof Player victim)) {
			return;
		}
		org.bukkit.block.BlockState state = event.getDamagerBlockState();
		if (state == null) {
			return;
		}
		boolean isBed = org.bukkit.Tag.BEDS.isTagged(state.getType()) || (state.getBlockData() instanceof org.bukkit.block.data.type.Bed);
		if (!isBed) {
			return;
		}
		Location location = state.getLocation().toBlockLocation();
		location.setWorld(victim.getWorld());
		BedTag bedTag = detectionMap.get(location);
		if (bedTag == null){
			return;
		}

		if (bedTag.owner.getUniqueId().equals(victim.getUniqueId()) && !FluffyCombat.debug){
			return;
		}

		PreCombatDamageUsingBedEvent preCombatDamageEvent = new PreCombatDamageUsingBedEvent(
				fluffy, victim, bedTag.owner, state, event.getDamager(), bedTag.itemStack);
		preCombatDamageEvent.callEvent();
		if (preCombatDamageEvent.isCancelled()){
			event.setCancelled(true);
			return;
		}


		ItemStack itemStack = bedTag.itemStack;
		BeginCombatListener.handle(victim, bedTag.owner, location.getBlock(), CombatCause.BED, itemStack, event.getFinalDamage());
		CombatTag tag = fluffy.getCombatManager().getLatest(victim);
		if (tag == null){
			return;
		}
		CombatDamageUsingBedEvent damageEvent = new CombatDamageUsingBedEvent(
				fluffy, tag, victim, bedTag.owner, state, event.getDamager(), bedTag.itemStack);
		damageEvent.callEvent();
	}


	public record BedTag(@Nullable Location headLocation, @Nullable Location bodyLocation, @NotNull Player owner,
	                     @Nullable ItemStack itemStack) {
	}
}