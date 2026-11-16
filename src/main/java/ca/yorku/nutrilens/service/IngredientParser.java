package ca.yorku.nutrilens.service;

import ca.yorku.nutrilens.model.Ingredient;
import java.util.*;

/** Splits commas outside nested parentheses and preserves the original ingredient wording. */
public final class IngredientParser {
    public List<Ingredient> parseIngredients(String raw) {
        List<Ingredient> result = new ArrayList<>();
        if (raw == null || raw.isBlank()) return result;
        int depth = 0;
        StringBuilder current = new StringBuilder();
        for (char ch : raw.toCharArray()) {
            if (ch == '(') depth++;
            if (ch == ')') depth = Math.max(0, depth - 1);
            if (ch == ',' && depth == 0) {
                add(current.toString(), result);
                current.setLength(0);
            } else current.append(ch);
        }
        add(current.toString(), result);
        return result;
    }
    private void add(String input, List<Ingredient> result) {
        String label = input.strip();
        if (!label.isEmpty())
            result.add(new Ingredient(label, label.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ")));
    }
}
