package bet.astral.fluffy.api.events;

import bet.astral.fluffy.api.statistic.StatisticAccount;
import lombok.Getter;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

public class AccountLoadEvent extends Event {
	private static final HandlerList HANDLER_LIST = new HandlerList();
	@NotNull
	@Getter
	private final StatisticAccount statisticAccount;

	public AccountLoadEvent(boolean async, @NotNull StatisticAccount statisticAccount) {
		super(async);
		this.statisticAccount = statisticAccount;
	}

	@NotNull
	public static HandlerList getHandlerList(){
		return HANDLER_LIST;
	}

	@Override
	public @NotNull HandlerList getHandlers() {
		return HANDLER_LIST;
	}
}
