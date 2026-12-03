package bet.astral.fluffy.api.statistic;

import bet.astral.fluffy.FluffyCombat;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class PlaceholderAccount extends StatisticAccountImpl {
    private final Set<Statistic> resetStatistics = ConcurrentHashMap.newKeySet();
    private final Set<StatisticType> resetTypes = ConcurrentHashMap.newKeySet();

    public PlaceholderAccount(FluffyCombat fluffyCombat, UUID uniqueId) {
        super(fluffyCombat, uniqueId);
    }

    @Override
    public void reset(@NotNull Statistic statistic) {
        super.reset(statistic);
        if (statistic.canBeReset() && !statistic.isCacheOnly()) {
            resetStatistics.add(statistic);
        }
    }

    @Override
    public void reset(StatisticType statisticType) {
        super.reset(statisticType);
        if (statisticType != null) {
            resetTypes.add(statisticType);
        }
    }

    @Override
    public CompletableFuture<Void> save() {
        return CompletableFuture.completedFuture(null);
    }

    public void apply(StatisticAccount statisticAccount) {
        if (statisticAccount == null) {
            return;
        }
        for (StatisticType type : resetTypes) {
            statisticAccount.reset(type);
        }
        for (Statistic statistic : resetStatistics) {
            statisticAccount.reset(statistic);
        }
        for (Statistic statistic : getAllStatistics().keySet()) {
            if (statistic.isCacheOnly()) {
                continue;
            }
            int amount = getStatistic(statistic);
            if (amount > 0) {
                statisticAccount.add(statistic, amount);
            }
        }
        statisticAccount.save();
    }
}
