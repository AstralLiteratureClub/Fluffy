package bet.astral.fluffy.api.statistic;

import bet.astral.fluffy.FluffyCombat;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Range;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Getter
public class StatisticAccountImpl implements StatisticAccount {
	private final UUID uniqueId;
	private final FluffyCombat fluffyCombat;
	private final Map<Statistic, Integer> statistics = new ConcurrentHashMap<>();
	private final Map<Statistic, Integer> statisticsCacheOny = new ConcurrentHashMap<>();

	public StatisticAccountImpl(FluffyCombat fluffyCombat, UUID uniqueId) {
		this.fluffyCombat = fluffyCombat;
		this.uniqueId = uniqueId;
	}

	protected void addStatisticPlaceholder(Statistic statistic, int amount) {
		setDefault(statistic, 0);
		statistics.put(statistic, statistics.get(statistic)+amount);
	}

	@Override
	public Map<Statistic, Integer> getAllStatistics() {
		return statistics;
	}

	@Override
	public int getStatistic(Statistic statistic) {
		return statistics.get(statistic) != null ? statistics.get(statistic) : 0;
	}

	private boolean has(Statistic statistic){
		return statistics.get(statistic) != null;
	}

	@Override
	public void increment(Statistic statistic) {
		if (!has(statistic)){
			setDefault(statistic, 1);
			return;
		}
		statistics.put(statistic, statistics.get(statistic)+1);
		if (!statistic.isCacheOnly()) {
			save();
		}
	}

	@Override
	public void add(Statistic statistic, @Range(from = 0, to = Integer.MAX_VALUE) int amount) {
		statistics.putIfAbsent(statistic, 0);
		int a = statistics.get(statistic);
		a += amount;
		if (a < 0){
			a = 0;
		}
		statistics.put(statistic, a);
		if (!statistic.isCacheOnly()) {
			save();
		}
	}

	@Override
	public void decrement(@NotNull Statistic statistic) {
		int a = getStatistic(statistic) - 1;
		if (a < 0) {
			a = 0;
		}
		statistics.put(statistic, a);
		if (!statistic.isCacheOnly()) {
			save();
		}
	}

	@Override
	public void remove(@NotNull Statistic statistic, @Range(from = 0, to = Integer.MAX_VALUE) int amount) {
		statistics.putIfAbsent(statistic, 0);
		int a = statistics.get(statistic);
		a -= amount;
		if (a < 0){
			a = 0;
		}
		statistics.put(statistic, a);
		if (!statistic.isCacheOnly()) {
			save();
		}
	}

	@Override
	public void reset(@NotNull Statistic statistic) {
		if (statistic.canBeReset()) {
			statistics.put(statistic, 0);
			if (!statistic.isCacheOnly()) {
				save();
			}
		}
	}

	@Override
	public void reset(StatisticType statisticType) {
		StatisticType[] types = new StatisticType[]{statisticType};
		if (statisticType == StatisticType.STREAKS) {
			types = new StatisticType[]{StatisticType.STREAKS, StatisticType.KILL_STREAKS, StatisticType.DEATH_STREAKS};
		}
		
		boolean modified = false;
		for (StatisticType type : types) {
			for (Statistic statistic : statistics.keySet()) {
				if (statistic.getType() == null){
					continue;
				}
				if (statistic.getType().equals(type)) {
					if (statistic.canBeReset()) {
						statistics.put(statistic, 0);
						if (!statistic.isCacheOnly()) {
							modified = true;
						}
					}
				}
			}
		}
		if (modified) {
			save();
		}
	}

	@Override
	public void set(@NotNull Statistic statistic, @Range(from = 0, to = Integer.MAX_VALUE) int amount) {
		statistics.put(statistic, Math.max(0, amount));
		if (!statistic.isCacheOnly()) {
			save();
		}
	}

	public void setRaw(@NotNull Statistic statistic, @Range(from = 0, to = Integer.MAX_VALUE) int amount) {
		statistics.put(statistic, Math.max(0, amount));
	}

	@Override
	public void setDefault(Statistic statistic, @Range(from = 0, to = Integer.MAX_VALUE) int amount) {
		if (statistics.putIfAbsent(statistic, amount) == null && !statistic.isCacheOnly()) {
			save();
		}
	}


	@Override
	public CompletableFuture<Void> delete(@NotNull Statistic statistic) {
		if (statistic.canOnlyIncrement()) {
			return CompletableFuture.completedFuture(null);
		}
		statistics.remove(statistic);
		return save();
	}

	@Override
	public CompletableFuture<Void> save() {
		if (fluffyCombat == null || fluffyCombat.getStatisticsDatabase() == null) {
			return CompletableFuture.completedFuture(null);
		}
		return fluffyCombat.getStatisticsDatabase().save(this);
	}

	//

	@Override
	public void addCacheOnly(Statistic statistic, @Range(from = -1, to = Integer.MAX_VALUE) int amount) {
		statisticsCacheOny.putIfAbsent(statistic, 0);
		int a = statisticsCacheOny.get(statistic);
		a += amount;
		if (a < 0){
			a = 0;
		}
		statisticsCacheOny.put(statistic, a);
	}

	@Override
	public void incrementCacheOnly(Statistic statistic) {
		if (!has(statistic)){
			setDefault(statistic, 1);
			return;
		}
		statisticsCacheOny.put(statistic, statisticsCacheOny.get(statistic)+1);
	}

	@Override
	public void decrementCacheOnly(Statistic statistic) {
		int a = getStatistic(statistic) - 1;
		if (a < 0) {
			a = 0;
		}
		statisticsCacheOny.put(statistic, a);
	}

	@Override
	public void removeCacheOnly(Statistic statistic, @Range(from = -1, to = Integer.MAX_VALUE) int amount) {
		statisticsCacheOny.putIfAbsent(statistic, 0);
		int a = statisticsCacheOny.get(statistic);
		a -= amount;
		if (a < 0){
			a = 0;
		}
		statisticsCacheOny.put(statistic, a);
	}

	@Override
	public void resetCacheOnly(Statistic statistic) {
		if (statistic.canBeReset()) {
			statisticsCacheOny.put(statistic, 0);
		}
	}

	@Override
	public void setCacheOnly(Statistic statistic, @Range(from = -1, to = Integer.MAX_VALUE) int amount) {
		statisticsCacheOny.put(statistic, amount);
	}

	@Override
	public void setDefaultCacheOnly(Statistic statistic, @Range(from = -1, to = Integer.MAX_VALUE) int amount) {
		statisticsCacheOny.putIfAbsent(statistic, amount);
	}

	@Override
	public UUID getId() {
		return uniqueId;
	}
}
