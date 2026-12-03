package bet.astral.fluffy.api.statistic;

import bet.astral.fluffy.api.events.player.PlayerNewHighStreakEvent;
import bet.astral.messenger.v2.placeholder.values.PlaceholderValue;
import net.kyori.adventure.text.Component;
import org.bukkit.OfflinePlayer;
import org.incendo.cloud.description.Description;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public interface Statistic extends PlaceholderValue {
	static void incrementStreak(OfflinePlayer player, StatisticAccount statisticAccount, Statistic streak, Statistic highestStreak){
		statisticAccount.increment(streak);
		if (statisticAccount.getStatistic(streak) > statisticAccount.getStatistic(highestStreak)) {
			statisticAccount.increment(highestStreak);
			PlayerNewHighStreakEvent event = new PlayerNewHighStreakEvent(player, statisticAccount, streak, highestStreak);
			event.callEvent();
		}
	}
	@NotNull
	String getName();
	boolean canOnlyIncrement();
	@Nullable
	StatisticType getType();
	boolean canBeReset();
	boolean isCacheOnly();

	@NotNull
	static Statistic of(@NotNull String name){
		return new StatisticImpl(name, true, false, null, false);
	}
	@NotNull
	static Statistic of(@NotNull String name, StatisticType type){
		return new StatisticImpl(name, true, false, type, false);
	}
	@NotNull
	static Statistic of(@NotNull String name, boolean canReset, boolean canOnlyIncrement){
		return new StatisticImpl(name, canReset, canOnlyIncrement, null, false);
	}
	@NotNull
	static Statistic of(@NotNull String name, boolean canReset, boolean canOnlyIncrement, boolean cacheOnly){
		return new StatisticImpl(name, canReset, canOnlyIncrement, null, cacheOnly);
	}
	@NotNull
	static Statistic of(@NotNull String name, StatisticType type, boolean canReset, boolean canOnlyIncrement){
		return new StatisticImpl(name, canReset, canOnlyIncrement, type, false);
	}
	@NotNull
	static Statistic of(@NotNull String name, StatisticType type, boolean canReset, boolean canOnlyIncrement, boolean cacheOnly){
		return new StatisticImpl(name, canReset, canOnlyIncrement, type, cacheOnly);
	}
	@NotNull
	static Statistic of(@NotNull String name, @NotNull Description description){
		return new StatisticDescriptionImpl(name, true, false, false, null, description);
	}
	@NotNull
	static Statistic of(@NotNull String name, StatisticType statisticType, @NotNull Description description){
		return new StatisticDescriptionImpl(name, true, false, false, statisticType, description);
	}
	@NotNull
	static Statistic of(@NotNull String name, boolean canReset, boolean canOnlyIncrement, @NotNull Description description){
		return new StatisticDescriptionImpl(name, canReset, canOnlyIncrement, false, null, description);
	}
	@NotNull
	static Statistic of(@NotNull String name, boolean canReset, boolean canOnlyIncrement, StatisticType type, @NotNull Description description){
		return new StatisticDescriptionImpl(name, canReset, canOnlyIncrement, false, type, description);
	}

	@Override
	default @NotNull Component getValue() {
		return Component.text(getName());
	}

	class StatisticImpl implements Statistic {
		@NotNull
		private final String name;
		private final boolean canBeReset;
		private final boolean canOnlyIncrement;
		private final StatisticType statisticType;
		private final boolean cacheOnly;
		protected StatisticImpl(@NotNull String name, boolean canBeReset, boolean canOnlyIncrement, StatisticType statisticType, boolean cacheOnly){
			this.name = name;
            this.canBeReset = canBeReset;
			this.canOnlyIncrement = canOnlyIncrement;
            this.statisticType = statisticType;
			this.cacheOnly = cacheOnly;
        }

		@Override
		public @NotNull String getName() {
			return name;
		}

		@Override
		public boolean canOnlyIncrement() {
			return canOnlyIncrement;
		}

		@Override
		public @Nullable StatisticType getType() {
			return statisticType;
		}

		@Override
		public boolean canBeReset() {
			return canBeReset;
		}

		@Override
		public boolean isCacheOnly() {
			return cacheOnly;
		}

		@Override
		public int hashCode() {
			return Objects.hashCode(name) * 11;
		}

		@Override
		public boolean equals(Object obj) {
			return (obj instanceof Statistic && ((Statistic) obj).getName().contentEquals(getName()));
		}
	}
	class StatisticDescriptionImpl extends StatisticImpl implements StatisticDescription {
		private final Description description;

		protected StatisticDescriptionImpl(@NotNull String name, boolean canReset, boolean canOnlyIncrement, boolean cacheOnly, StatisticType statisticType, Description description) {
			super(name, canReset, canOnlyIncrement, statisticType, cacheOnly);
			this.description = description;
		}

		@Override
		public Description getDescription() {
			return description;
		}
	}
}