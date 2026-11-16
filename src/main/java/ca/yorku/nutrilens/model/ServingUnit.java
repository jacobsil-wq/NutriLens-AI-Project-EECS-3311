
package ca.yorku.nutrilens.model;

public enum ServingUnit {

    GRAMS("g"),
    MILLILITRES("mL");

    private final String symbol;

    ServingUnit(String symbol) {
        this.symbol = symbol;
    }

    public String symbol() {
        return symbol;
    }
}
