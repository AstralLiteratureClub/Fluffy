package bet.astral.fluffy.manager;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.combat.user.CombatUser;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class UserManager implements Manager {
	private final FluffyCombat fluffyCombat;
	private final Map<UUID, CombatUser> users = new ConcurrentHashMap<>();

	/**
	 * Creates new instance of user manager.
	 * @see FluffyCombat#getUserManager()
	 * @param fluffyCombat fluffy
	 */
	public UserManager(FluffyCombat fluffyCombat) {
		this.fluffyCombat = fluffyCombat;
		fluffyCombat.getServer().getAsyncScheduler().runAtFixedRate(fluffyCombat,
				(x) -> {
					List<UUID> removeList = new LinkedList<>();
					for (CombatUser user : users.values()) {
						if (user == null || user.getPlayer() == null) {
							continue;
						}
						if (!user.getPlayer().isOnline()) {
							removeList.add(user.getUniqueId());
						}
					}
					for (UUID uuid : removeList) {
						users.remove(uuid);
					}
				}, 1, 15, java.util.concurrent.TimeUnit.SECONDS);
	}

	/**
	 * Returns the main instance of the plugin
	 * @return main instance
	 */
	@NotNull
	public FluffyCombat getFluffyCombat() {
		return fluffyCombat;
	}

	/**
	 * Returns all users of the server,
	 * which are cached
	 * @return users map
	 */
	@NotNull
	public Map<UUID, CombatUser> getUsers() {
		return users;
	}

	/**
	 * Gets user from users map with given id
	 * @param uuid id
	 * @return combat user, null if not found
	 */
	@Nullable
	public CombatUser getUser(UUID uuid) {
		if (uuid == null) {
			return null;
		}
		return users.get(uuid);
	}

	/**
	 * Gets user from users map with given getPlayer's id
	 * @param player getPlayer
	 * @return combat user, null if not found
	 */
	@Nullable
	public CombatUser getUser(Player player) {
		if (player == null) {
			return null;
		}
		return users.get(player.getUniqueId());
	}

	private CombatUser createUser(UUID id) {
		CombatUser user = new CombatUser(fluffyCombat, id);
		if (fluffyCombat.getSettingsDatabase() != null) {
			fluffyCombat.getSettingsDatabase().loadIntoUser(user);
		}
		return user;
	}

	/**
	 * Triggered when getPlayer joins the server
	 * @param player getPlayer
	 */
	public void load(OfflinePlayer player) {
		if (player == null) {
			return;
		}
		users.computeIfAbsent(player.getUniqueId(), this::createUser);
	}

	/**
	 * Triggered when plugin starts
	 */
	public void onEnable() {
		Bukkit.getOnlinePlayers().forEach(this::load);
	}

	/**
	 * Triggered when plugin disables
	 */
	public void onDisable() {
	}

	public CombatUser createAndLoadASync(OfflinePlayer player) {
		if (player == null) {
			return null;
		}
		if (fluffyCombat.getNpcManager().isNPC(player)) {
			UUID uniqueId = fluffyCombat.getNpcManager().getUniqueId(player);
			return uniqueId != null ? fluffyCombat.getUserManager().getUser(uniqueId) : null;
		}
		return users.computeIfAbsent(player.getUniqueId(), this::createUser);
	}

	public void reassignCombatUser(Player whoToClone, UUID uniqueId) {
		if (whoToClone == null || uniqueId == null) {
			return;
		}
		CombatUser user = users.get(whoToClone.getUniqueId());
		if (user != null) {
			users.put(uniqueId, user);
		}
	}
}
