package ca.yorku.nutrilens.model;

import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Collections;

/** Signed factor contributions; missing data makes a score provisional. */
public record ScoreBreakdown(int score, Map<String, Integer> contributions, boolean provisional,
                             String limitation) {
    public ScoreBreakdown {
        contributions = Collections.unmodifiableMap(new LinkedHashMap<>(contributions));
    }
}
