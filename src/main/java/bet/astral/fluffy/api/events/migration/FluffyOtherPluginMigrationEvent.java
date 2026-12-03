package bet.astral.fluffy.api.events.migration;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.statistic.StatisticAccount;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

public class FluffyOtherPluginMigrationEvent extends Event {
    private static final HandlerList HANDLER_LIST = new HandlerList();
    private final FluffyCombat fluffyCombat;

    public FluffyOtherPluginMigrationEvent(FluffyCombat fluffyCombat) {
        super();
        this.fluffyCombat = fluffyCombat;
    }

    public void provideMigratedPlayerAccounts(Set<StatisticAccount> accounts) {
        for (StatisticAccount statisticAccount : accounts) {
            fluffyCombat.getStatisticsDatabase().save(statisticAccount);
        }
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
