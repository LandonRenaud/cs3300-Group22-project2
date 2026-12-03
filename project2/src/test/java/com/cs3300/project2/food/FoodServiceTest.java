package com.cs3300.project2.food;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.List;

// Unit tests for food query limits and provider delegation.
class FoodServiceTest {
    private final FoodNutritionProvider provider = mock(FoodNutritionProvider.class);
    private final FoodService service = new FoodService(provider);

    @Test
    void trimsQueriesAndReturnsProviderMatches() {
        // Provider input should be trimmed while returned matches remain unchanged.
        List<FoodSearchResult> matches = List.of(new FoodSearchResult("123", "Oats", "Foundation", null, 379.0));
        when(provider.search("oats")).thenReturn(matches);

        assertEquals(matches, service.search("  oats  "));
        verify(provider).search("oats");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " \t\n")
    void blankQueriesDoNotCallExternalProvider(String query) {
        // Null, empty, and whitespace-only searches avoid external requests.
        assertTrue(service.search(query).isEmpty());
        verifyNoInteractions(provider);
    }

    @Test
    void shortQueriesDoNotCallExternalProvider() {
        // A one-character search is intentionally treated as having no matches.
        assertTrue(service.search(" a ").isEmpty());
        verifyNoInteractions(provider);
    }

    @Test
    void acceptsQueriesAtTheCharacterLimit() {
        // The maximum allowed length should still be forwarded unchanged.
        String query = "x".repeat(100);

        service.search(query);

        verify(provider).search(query);
    }

    @Test
    void rejectsOverlongQueries() {
        // Queries beyond the limit fail before provider interaction.
        assertThrows(IllegalArgumentException.class, () -> service.search("x".repeat(101)));
        verifyNoInteractions(provider);
    }

    @Test
    void delegatesFoodDetailsLookup() {
        // Detail requests should return the provider result without modification.
        FoodDetails details = new FoodDetails("123", "Oats", null, null, null);
        when(provider.findDetails("123")).thenReturn(details);
        assertSame(details, service.details("123"));
    }
}
