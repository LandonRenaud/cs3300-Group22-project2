package com.cs3300.project2.ingredient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.cs3300.project2.common.RealtimeDatabaseTestStore;
import com.cs3300.project2.common.UserContext;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@ActiveProfiles("test")
// Tests Firebase-backed ingredient storage through a mock HTTP response store.
class RealtimeDatabaseIngredientRepositoryTest {
    @Autowired
    private JsonMapper json;

    private RealtimeDatabaseTestStore store;

    @BeforeEach
    void setUp() throws Exception {
        // Reset identity and start a separate ingredient store for the test user.
        UserContext.clear();
        store = new RealtimeDatabaseTestStore(json, "ingredients");
        UserContext.set("user-a", "token-a+value");
    }

    @AfterEach
    void clearIdentity() {
        UserContext.clear();
    }

    @Test
    void roundTripsQuantityExpiryAndNutritionThroughJsonAndANewRepository() {
        // Verify full JSON persistence and reopening by ID and collection.
        Ingredient ingredient = ingredient("food-1", "Oats \"rolled\" 燕麦");

        assertEquals(ingredient, repository().save(ingredient));

        HttpRequest put = store.requests().getFirst();
        assertEquals("PUT", put.method());
        assertEquals("https://pantry.example/users/user-a/ingredients/food-1.json?auth=token-a%2Bvalue",
                put.uri().toString());
        assertEquals("application/json", put.headers().firstValue("Content-Type").orElseThrow());
        JsonNode payload = store.stored("/users/user-a/ingredients/food-1.json");
        assertEquals(250.5, payload.get("quantity").asDouble());
        assertEquals("2026-12-08", payload.get("expirationDate").asText());
        assertEquals(100.0, payload.at("/nutritionBasis/amount").asDouble());
        assertEquals("mg", payload.at("/nutritionPerUnit/additionalNutrients/sodium/unit").asText());
        assertEquals(2.0, payload.at("/nutritionPerUnit/additionalNutrients/sodium/amount").asDouble());
        assertEquals("12345", payload.at("/nutritionSource/foodId").asText());

        RealtimeDatabaseIngredientRepository reopened = repository();
        assertEquals(ingredient, reopened.findById(ingredient.id()).orElseThrow());
        assertEquals(List.of(ingredient), reopened.findAll());
    }

    @Test
    void listsAnEmptyCollectionAndSortsSavedIngredientsIgnoringCase() {
        // Empty reads stay empty and saved ingredients sort case-insensitively.
        RealtimeDatabaseIngredientRepository repository = repository();
        assertTrue(repository.findAll().isEmpty());
        Ingredient oats = ingredient("oats", "Oats");
        Ingredient apple = ingredient("apple", "apple");
        Ingredient banana = ingredient("banana", "Banana");
        repository.save(oats);
        repository.save(apple);
        repository.save(banana);

        assertEquals(List.of(apple, banana, oats), repository.findAll());
    }

    @Test
    void replacesTheSameIdWithoutKeepingOldQuantityExpiryOrNutrition() {
        // Saving at an existing ID replaces every field of the old ingredient.
        Ingredient original = ingredient("food-1", "Oats");
        repository().save(original);
        Ingredient replacement = new Ingredient(original.id(), "Rice", 2.25, "kg",
                new NutritionInfo(360, 7, 80, 1), null,
                new NutritionBasis(100, "g", "per 100 g"), null);

        assertEquals(replacement, repository().save(replacement));
        assertEquals(replacement, repository().findById(original.id()).orElseThrow());
        assertEquals(List.of(replacement), repository().findAll());
    }

    @Test
    void isolatesReadListUpdateAndDeleteWhenUsersShareAnIngredientId() {
        // A shared ingredient ID must remain isolated for each authenticated user.
        RealtimeDatabaseIngredientRepository repository = repository();
        Ingredient first = ingredient("shared", "User A oats");
        Ingredient second = ingredient("shared", "User B oats");
        repository.save(first);

        UserContext.set("user-b", "token-b/value");
        int firstUserBRequest = store.requests().size();
        assertTrue(repository.findById("shared").isEmpty());
        assertTrue(repository.findAll().isEmpty());
        assertFalse(repository.deleteById("shared"));
        repository.save(second);
        Ingredient updated = second.withQuantity(5);
        repository.save(updated);
        assertEquals(List.of(updated), repository.findAll());
        assertEquals(updated, repository.findById("shared").orElseThrow());
        for (HttpRequest request : store.requests().subList(firstUserBRequest, store.requests().size())) {
            assertTrue(request.uri().getRawPath().startsWith("/users/user-b/ingredients"));
            assertEquals("auth=token-b%2Fvalue", request.uri().getRawQuery());
        }

        UserContext.set("user-a", "token-a+value");
        assertEquals(first, repository.findById("shared").orElseThrow());
        assertEquals(List.of(first), repository.findAll());
        assertTrue(repository.deleteById("shared"));
        assertTrue(repository.findAll().isEmpty());

        UserContext.set("user-b", "token-b/value");
        assertEquals(updated, repository().findById("shared").orElseThrow());
        assertEquals(List.of(updated), repository().findAll());
    }

    @Test
    void deletesOnlyTheRequestedIngredientAndDoesNotSendDeleteForMissingIds() {
        // Deletes affect only the selected ID and missing IDs produce no DELETE.
        Ingredient first = ingredient("first", "Oats");
        Ingredient retained = ingredient("retained", "Rice");
        repository().save(first);
        repository().save(retained);

        assertTrue(repository().deleteById(first.id()));
        assertTrue(repository().findById(first.id()).isEmpty());
        assertFalse(repository().deleteById(first.id()));
        assertEquals(List.of(retained), repository().findAll());
        List<HttpRequest> deletes = store.requests().stream().filter(r -> r.method().equals("DELETE")).toList();
        assertEquals(1, deletes.size());
        assertEquals("/users/user-a/ingredients/first.json", deletes.getFirst().uri().getRawPath());
    }

    @Test
    void readsLegacyNutritionWithoutBasisOrSourceAsPerInventoryUnit() {
        // Legacy nutrition records default to a basis matching the inventory unit.
        store.seed("/users/user-a/ingredients/legacy.json", """
                {"id":"legacy","name":"Eggs","quantity":2,"unit":"item",
                 "nutritionPerUnit":{"calories":70,"proteinGrams":6,"carbsGrams":0,"fatGrams":5},
                 "expirationDate":null}
                """);

        Ingredient restored = repository().findById("legacy").orElseThrow();

        assertEquals(new NutritionBasis(1, "item", "per item"), restored.nutritionBasis());
        assertNull(restored.nutritionSource());
        assertNull(restored.expirationDate());
        assertEquals(Map.of(), restored.nutritionPerUnit().additionalNutrients());
        assertEquals(new NutritionInfo(140, 12, 0, 10), restored.totalNutrition());
    }

    @Test
    void requiresAnAuthenticatedIdentityBeforeAnyStorageRequest() {
        // No repository operation should reach storage without an authenticated user.
        UserContext.clear();
        RealtimeDatabaseIngredientRepository repository = repository();

        assertThrows(IllegalStateException.class, repository::findAll);
        assertThrows(IllegalStateException.class, () -> repository.findById("food-1"));
        assertThrows(IllegalStateException.class, () -> repository.save(ingredient("food-1", "Oats")));
        assertThrows(IllegalStateException.class, () -> repository.deleteById("food-1"));
        assertTrue(store.requests().isEmpty());
    }

    private RealtimeDatabaseIngredientRepository repository() {
        return new RealtimeDatabaseIngredientRepository(store.documents());
    }

    private Ingredient ingredient(String id, String name) {
        // Reusable fixture containing quantity, nutrition, expiry, and source metadata.
        return new Ingredient(id, name, 250.5, "g",
                new NutritionInfo(379, 13.2, 67.7, 6.5,
                        Map.of("sodium", new NutrientValue("Sodium, Na", 2, "mg"))),
                LocalDate.of(2026, 12, 8), new NutritionBasis(100, "g", "per 100 g"),
                new NutritionSource("USDA_FDC", "12345", "Oats, rolled", "2026-12-01T12:00:00Z"));
    }
}
