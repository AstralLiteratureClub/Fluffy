package bet.astral.fluffy.manager;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.events.AccountLoadEvent;
import bet.astral.fluffy.statistic.Account;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class StatisticManager implements Listener, Manager {
	private final Map<UUID, Account> users = new ConcurrentHashMap<>();
	private final FluffyCombat fluffy;


	public StatisticManager(FluffyCombat fluffyCombat) {
		this.fluffy = fluffyCombat;
	}

	public void onEnable() {
		for (Player player : Bukkit.getOnlinePlayers()) {
			load(player);
		}
	}

	public void onDisable() {
		for (Account account : users.values()){
			account.save();
		}
	}

	@EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
	public void onLogin(PlayerJoinEvent event) {
		load(event.getPlayer());
	}

	@EventHandler()
	public void onQuit(PlayerQuitEvent event) {
		Account user = users.get(event.getPlayer().getUniqueId());
		if (user != null) {
			user.save().thenRun(() -> users.remove(user.getId())).thenRun(()-> fluffy.getComponentLogger().info("Saved user {}", event.getPlayer().getName()));
		}
	}

	@Nullable
	public Account get(UUID uuid) {
		if (uuid == null) {
			return null;
		}
		return users.get(uuid);
	}

	@Nullable
	public Account get(Player player) {
		if (player == null) {
			return null;
		}
		return users.get(player.getUniqueId());
	}

	public CompletableFuture<Void> load(OfflinePlayer player) {
		if (player == null || users.get(player.getUniqueId()) != null){
			return CompletableFuture.completedFuture(null);
		}
		if (fluffy.getStatisticsDatabase() == null) {
			return CompletableFuture.completedFuture(null);
		}
		return fluffy.getStatisticsDatabase()
				.load(player.getUniqueId()).thenAccept(account->{
					if (account != null) {
						users.put(account.getId(), account);
						AccountLoadEvent event = new AccountLoadEvent(true, account);
						event.callEvent();
					}
				});
	}
}