package bet.astral.fluffy.manager;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.events.AccountLoadEvent;
import bet.astral.fluffy.api.statistic.StatisticAccount;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class StatisticManager implements Listener, Manager {
	private final Map<UUID, StatisticAccount> users = new ConcurrentHashMap<>();
	private final FluffyCombat fluffy;
	@Getter
	@Setter
	private boolean isMigrationEnabled;

	public StatisticManager(FluffyCombat fluffyCombat) {
		this.fluffy = fluffyCombat;
		this.isMigrationEnabled = false;
	}

	public void onEnable() {
		for (Player player : Bukkit.getOnlinePlayers()) {
			load(player);
		}
	}

	public void onDisable() {
		CompletableFuture<?>[] futures = users.values().stream()
				.map(StatisticAccount::save)
				.toArray(CompletableFuture[]::new);
		CompletableFuture.allOf(futures).join();
	}

	@EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
	public void onLogin(PlayerJoinEvent event) {
		load(event.getPlayer());
	}

	@EventHandler()
	public void onQuit(PlayerQuitEvent event) {
		StatisticAccount user = users.get(event.getPlayer().getUniqueId());
		if (user != null) {
			user.save().thenRun(() -> users.remove(user.getId())).thenRun(()-> fluffy.getComponentLogger().info("Saved user {}", event.getPlayer().getName()));
		}
	}

	@Nullable
	public StatisticAccount get(UUID uuid) {
		if (uuid == null) {
			return null;
		}
		return users.get(uuid);
	}

	@Nullable
	public StatisticAccount get(Player player) {
		if (player == null) {
			return null;
		}
		return users.get(player.getUniqueId());
	}

	@Nullable
	public StatisticAccount loadSync(UUID uniqueId) {
		if (uniqueId == null) {
			return null;
		}
		StatisticAccount existing = users.get(uniqueId);
		if (existing != null) {
			return existing;
		}
		if (fluffy.getStatisticsDatabase() == null) {
			return null;
		}
		try {
			StatisticAccount account = fluffy.getStatisticsDatabase().loadSync(uniqueId);
			return registerLoadedAccount(account);
		} catch (Exception e) {
			fluffy.getStatisticsDatabase()
					.exception("Encountered error while trying to get stats of " + uniqueId)
					.apply(e);
			return null;
		}
	}

	@Nullable
	public StatisticAccount loadSync(OfflinePlayer player) {
		if (player == null) {
			return null;
		}
		return loadSync(player.getUniqueId());
	}

	public CompletableFuture<StatisticAccount> load(UUID uniqueId) {
		if (uniqueId == null) {
			return CompletableFuture.completedFuture(null);
		}
		StatisticAccount existing = users.get(uniqueId);
		if (existing != null) {
			return CompletableFuture.completedFuture(existing);
		}
		if (fluffy.getStatisticsDatabase() == null) {
			return CompletableFuture.completedFuture(null);
		}
		return fluffy.getStatisticsDatabase()
				.load(uniqueId).thenApply(this::registerLoadedAccount);
	}

	public CompletableFuture<Void> load(OfflinePlayer player) {
		if (player == null) {
			return CompletableFuture.completedFuture(null);
		}
		return load(player.getUniqueId()).thenAccept(account -> {});
	}

	@Nullable
	private StatisticAccount registerLoadedAccount(@Nullable StatisticAccount account) {
		if (account == null) {
			return null;
		}
		StatisticAccount previous = users.putIfAbsent(account.getId(), account);
		if (previous != null) {
			return previous;
		}
		AccountLoadEvent event = new AccountLoadEvent(!Bukkit.isPrimaryThread(), account);
		event.callEvent();
		return account;
	}
}