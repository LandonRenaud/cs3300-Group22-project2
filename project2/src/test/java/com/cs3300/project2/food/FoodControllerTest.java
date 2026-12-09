package com.cs3300.project2.food;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.cs3300.project2.ingredient.NutritionBasis;
import com.cs3300.project2.ingredient.NutritionInfo;
import com.cs3300.project2.ingredient.NutritionSource;

/** HTTP-level tests for food search and nutrition lookup; the USDA provider is mocked. */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class FoodControllerTest {
    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private FoodNutritionProvider provider;

    @Test
    void searchReturnsGenericAndBrandedMatches() throws Exception {
        // Verify both USDA data types and their optional brand metadata.
        when(provider.search("oats")).thenReturn(List.of(
                new FoodSearchResult("123", "Oats, rolled", "Foundation", null, 379.0),
                new FoodSearchResult("456", "Instant Oatmeal", "Branded", "Acme Foods", null)));

        mvc.perform(get("/api/foods/search").param("q", "oats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].foodId").value("123"))
                .andExpect(jsonPath("$[0].description").value("Oats, rolled"))
                .andExpect(jsonPath("$[0].dataType").value("Foundation"))
                .andExpect(jsonPath("$[0].caloriesPer100g").value(379.0))
                .andExpect(jsonPath("$[1].dataType").value("Branded"))
                .andExpect(jsonPath("$[1].brandOwner").value("Acme Foods"));
    }

    @Test
    void searchTrimsTheQueryBeforeCallingTheProvider() throws Exception {
        // HTTP search should trim the query before provider delegation.
        when(provider.search("oats")).thenReturn(List.of());

        mvc.perform(get("/api/foods/search").param("q", "  oats  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        verify(provider).search("oats");
    }

    @Test
    void missingBlankOrOneCharacterQueriesReturnNothingWithoutCallingUsda() throws Exception {
        // Missing, blank, and one-character searches return empty arrays locally.
        mvc.perform(get("/api/foods/search"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/foods/search").param("q", "   "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/foods/search").param("q", " a "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        verifyNoInteractions(provider);
    }

    @Test
    void overlongQueriesAreRejectedWithoutCallingUsda() throws Exception {
        // Oversized search text fails at the controller before provider use.
        mvc.perform(get("/api/foods/search").param("q", "x".repeat(101)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Search text must be 100 characters or fewer"));
        verifyNoInteractions(provider);
    }

    @Test
    void usdaFailuresDuringSearchReturnBadGateway() throws Exception {
        // USDA search failures should become a clear 502 response.
        when(provider.search("oats"))
                .thenThrow(new FoodDataException("USDA search limit reached. Please wait and try again."));

        mvc.perform(get("/api/foods/search").param("q", "oats"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("USDA search limit reached. Please wait and try again."));
    }

    @Test
    void detailsReturnNutritionWithBasisAndSource() throws Exception {
        // Detail responses include nutrition, basis, and source attribution.
        when(provider.findDetails("123")).thenReturn(new FoodDetails("123", "Oats, rolled",
                new NutritionInfo(379, 13.2, 67.7, 6.5),
                new NutritionBasis(100, "g", null),
                new NutritionSource("USDA FoodData Central", "123", "Oats, rolled", "2026-11-21T00:00:00Z")));

        mvc.perform(get("/api/foods/123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.foodId").value("123"))
                .andExpect(jsonPath("$.description").value("Oats, rolled"))
                .andExpect(jsonPath("$.nutritionPerUnit.calories").value(379.0))
                .andExpect(jsonPath("$.nutritionPerUnit.proteinGrams").value(13.2))
                .andExpect(jsonPath("$.nutritionBasis.amount").value(100.0))
                .andExpect(jsonPath("$.nutritionBasis.unit").value("g"))
                .andExpect(jsonPath("$.nutritionBasis.label").value("per 100.0 g"))
                .andExpect(jsonPath("$.nutritionSource.foodId").value("123"));
    }

    @Test
    void invalidFoodIdsReturnBadRequest() throws Exception {
        // Invalid FDC identifiers are reported as bad requests.
        when(provider.findDetails("abc"))
                .thenThrow(new IllegalArgumentException("A valid USDA food ID is required"));

        mvc.perform(get("/api/foods/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A valid USDA food ID is required"));
    }

    @Test
    void usdaFailuresDuringDetailsLookupReturnBadGateway() throws Exception {
        // USDA detail lookup failures should become a clear 502 response.
        when(provider.findDetails("123"))
                .thenThrow(new FoodDataException("USDA food data is temporarily unavailable (HTTP 503)"));

        mvc.perform(get("/api/foods/123"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("USDA food data is temporarily unavailable (HTTP 503)"));
    }
}
