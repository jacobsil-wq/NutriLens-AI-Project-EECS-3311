package ca.yorku.nutrilens.model;

/** User-supplied context. Never infer food category from a product name or OCR. */
public enum FoodCategory {
    UNSPECIFIED("Unspecified / mixed product", 0),
    WHOLE_FRUIT_VEGETABLE("Whole fruit or vegetable", 18),
    WHOLE_GRAIN_LEGUME("Whole grain or legume", 13),
    NUTS_SEEDS("Nuts or seeds", 11),
    OTHER("Other packaged food", 0);

    private final String display;
    private final int contextPoints;
    FoodCategory(String display, int contextPoints) {
        this.display = display;
        this.contextPoints = contextPoints;
    }
    public String displayName() { return display; }
    public int contextPoints() { return contextPoints; }
    @Override public String toString() { return display; }
}
