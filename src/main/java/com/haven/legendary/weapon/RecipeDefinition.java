package com.haven.legendary.weapon;

import java.util.List;
import java.util.Map;

/** Shape rows plus ingredient map. Ingredient values: a vanilla Material name. */
public record RecipeDefinition(boolean enabled, List<String> shape, Map<Character, String> ingredients) {
    public static final RecipeDefinition NONE = new RecipeDefinition(false, List.of(), Map.of());
}
