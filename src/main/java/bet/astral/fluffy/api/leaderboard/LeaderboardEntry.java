package bet.astral.fluffy.api.leaderboard;

import java.util.UUID;

public record LeaderboardEntry(UUID uniqueId, String name, int score, int rank) {
}
