package com.cs3300.project2.food;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

/** Covers the provider paths that fail fast before any request reaches the USDA API. */
class FoodDataCentralProviderTest {
    private static final String NOT_CONFIGURED = "Food search is not configured. Set FDC_API_KEY on the server.";

    private final JsonMapper json = JsonMapper.builder().build();
    private final FoodDataCentralMapper mapper = new FoodDataCentralMapper();

    private FoodDataCentralProvider providerWithKey(String apiKey) {
        return new FoodDataCentralProvider(apiKey, json, mapper);
    }

    @Test
    void searchWithoutApiKeyReportsMissingConfiguration() {
        // Search fails locally when FDC_API_KEY is empty.
        FoodDataException ex = assertThrows(FoodDataException.class,
                () -> providerWithKey("").search("oats"));

        assertEquals(NOT_CONFIGURED, ex.getMessage());
    }

    @Test
    void nullOrWhitespaceApiKeyCountsAsMissing() {
        assertThrows(FoodDataException.class, () -> providerWithKey(null).search("oats"));
        assertThrows(FoodDataException.class, () -> providerWithKey("   ").search("oats"));
    }

    @Test
    void detailsLookupWithoutApiKeyReportsMissingConfiguration() {
        FoodDataException ex = assertThrows(FoodDataException.class,
                () -> providerWithKey("").findDetails("123"));

        assertEquals(NOT_CONFIGURED, ex.getMessage());
    }

    @Test
    void rejectsMissingOrNonNumericFoodIdsBeforeCheckingConfiguration() {
        FoodDataCentralProvider provider = providerWithKey("");

        for (String foodId : new String[]{null, "", "abc", "12a", "-5", "1.5", "123/../456"}) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> provider.findDetails(foodId), "foodId: " + foodId);
            assertEquals("A valid USDA food ID is required", ex.getMessage());
        }
    }
}
