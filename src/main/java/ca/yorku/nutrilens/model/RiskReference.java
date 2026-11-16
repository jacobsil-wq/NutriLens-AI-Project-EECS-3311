package ca.yorku.nutrilens.model;

import java.util.Objects;

/** Pre-reviewed reference supporting a specific statement in a risk report. */
public record RiskReference(String organization, String title, String url) {
    public RiskReference {
        Objects.requireNonNull(organization);
        Objects.requireNonNull(title);
        Objects.requireNonNull(url);
    }
}
