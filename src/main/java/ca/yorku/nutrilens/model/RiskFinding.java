package ca.yorku.nutrilens.model;

import java.util.List;
import java.util.Objects;

/** A distinct concern; sourceNumbers refer to the report's references, starting at 1. */
public record RiskFinding(
        String topic,
        String level,
        String evidenceStrength,
        String explanation,
        List<Integer> sourceNumbers) {
    public RiskFinding {
        Objects.requireNonNull(topic);
        Objects.requireNonNull(level);
        Objects.requireNonNull(evidenceStrength);
        Objects.requireNonNull(explanation);
        sourceNumbers = List.copyOf(Objects.requireNonNull(sourceNumbers));
    }
}
