package com.ridehailing.service;

import com.ridehailing.model.user.Captain;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class LeaderboardService {

    public List<Captain> getTopCaptains(List<Captain> captains, int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Limit must be positive");
        }
        if (captains == null || captains.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Captain list cannot be null or contain null values");
        }

        return captains.stream()
                .sorted(Comparator.comparingDouble(Captain::getAverageRating).reversed()
                        .thenComparing(Comparator.comparingInt(Captain::getRatingCount).reversed())
                        .thenComparing(Captain::getId))
                .limit(limit)
                .toList();
    }

    public List<Captain> getFlaggedCaptains(List<Captain> captains) {
        if (captains == null || captains.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Captain list cannot be null or contain null values");
        }
        return captains.stream()
                .filter(Captain::isFlagged)
                .sorted(Comparator.comparingDouble(Captain::getAverageRating)
                        .thenComparing(Captain::getId))
                .toList();
    }
}
