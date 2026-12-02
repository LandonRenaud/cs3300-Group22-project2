package com.cs3300.project2.food;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.List;

class FoodServiceTest {
    private final FoodNutritionProvider provider = mock(FoodNutritionProvider.class);
    private final FoodService service = new FoodService(provider);

    @Test
    void trimsQueriesAndReturnsProviderMatches() {
        List<FoodSearchResult> matches = List.of(new FoodSearchResult("123", "Oats", "Foundation", null, 379.0));
        when(provider.search("oats")).thenReturn(matches);

        assertEquals(matches, service.search("  oats  "));
        verify(provider).search("oats");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " \t\n")
    void blankQueriesDoNotCallExternalProvider(String query) {
        assertTrue(service.search(query).isEmpty());
        verifyNoInteractions(provider);
    }

    @Test
    void shortQueriesDoNotCallExternalProvider() {
        assertTrue(service.search(" a ").isEmpty());
        verifyNoInteractions(provider);
    }

    @Test
    void acceptsQueriesAtTheCharacterLimit() {
        String query = "x".repeat(100);

        service.search(query);

        verify(provider).search(query);
    }

    @Test
    void rejectsOverlongQueries() {
        assertThrows(IllegalArgumentException.class, () -> service.search("x".repeat(101)));
        verifyNoInteractions(provider);
    }

    @Test
    void delegatesFoodDetailsLookup() {
        FoodDetails details = new FoodDetails("123", "Oats", null, null, null);
        when(provider.findDetails("123")).thenReturn(details);
        assertSame(details, service.details("123"));
    }
}
