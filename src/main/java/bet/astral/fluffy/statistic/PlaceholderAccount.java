package bet.astral.fluffy.statistic;

import bet.astral.fluffy.FluffyCombat;

import java.util.UUID;

public class PlaceholderAccount extends AccountImpl {
    public PlaceholderAccount(FluffyCombat fluffyCombat, UUID uniqueId) {
        super(fluffyCombat, uniqueId);
    }

    public void apply(Account account) {
        if (account == null) {
            return;
        }
        for (Statistic statistic : getAllStatistics().keySet()) {
            if (statistic.isCacheOnly()) {
                continue;
            }
            account.add(statistic, getStatistic(statistic));
        }
    }
}
