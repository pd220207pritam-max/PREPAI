package com.prepai.util;

import com.prepai.model.SequencedScorePoint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public enum ScoreRange {

    LAST_10(10),
    LAST_30(30),
    ALL(Integer.MAX_VALUE);

    private final int limit;

    ScoreRange(int limit) {
        this.limit = limit;
    }

    public List<SequencedScorePoint> apply(List<SequencedScorePoint> list) {
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        int size = list.size();
        if (size <= limit) {
            return Collections.unmodifiableList(new ArrayList<>(list));
        }
        return Collections.unmodifiableList(new ArrayList<>(list.subList(size - limit, size)));
    }

    public static Optional<SequencedScorePoint> findBest(List<SequencedScorePoint> slice) {
        if (slice == null || slice.isEmpty()) {
            return Optional.empty();
        }
        SequencedScorePoint best = null;
        double maxScore = -1.0;
        for (SequencedScorePoint pt : slice) {
            if (pt != null && pt.scorePercent() >= maxScore) {
                maxScore = pt.scorePercent();
                best = pt;
            }
        }
        return Optional.ofNullable(best);
    }
}
