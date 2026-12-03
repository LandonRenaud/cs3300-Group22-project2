package com.cs3300.project2.meal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpRequest;
import java.util.List;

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
// Tests Firebase-backed meal storage through a mock HTTP response store.
class RealtimeDatabaseMealRepositoryTest {
    @Autowired
    private JsonMapper json;

    private RealtimeDatabaseTestStore store;

    @BeforeEach
    void setUp() throws Exception {
        // Reset identity and start a separate store for the test user.
        UserContext.clear();
        store = new RealtimeDatabaseTestStore(json, "meals");
        UserContext.set("user-a", "token-a+value");
    }

    @AfterEach
    void clearIdentity() {
        UserContext.clear();
    }

    @Test
    void roundTripsNotesAndIngredientOrderThroughJsonAndANewRepository() {
        // Verify the JSON payload and that reopening the repository restores the meal.
        Meal meal = meal("meal-1", "Breakfast \"special\" 早餐");

        assertEquals(meal, repository().save(meal));

        HttpRequest put = store.requests().getFirst();
        assertEquals("PUT", put.method());
        assertEquals("https://pantry.example/users/user-a/meals/meal-1.json?auth=token-a%2Bvalue",
                put.uri().toString());
        assertEquals("application/json", put.headers().firstValue("Content-Type").orElseThrow());
        JsonNode payload = store.stored("/users/user-a/meals/meal-1.json");
        assertEquals(meal.name(), payload.get("name").asText());
        assertEquals("Mix first.\nBake for 10 minutes.", payload.get("notes").asText());
        assertEquals(2, payload.get("ingredients").size());
        assertEquals("Oats", payload.at("/ingredients/0/name").asText());
        assertEquals(45.5, payload.at("/ingredients/0/quantity").asDouble());
        assertEquals("ml", payload.at("/ingredients/1/unit").asText());

        RealtimeDatabaseMealRepository reopened = repository();
        assertEquals(meal, reopened.findById(meal.id()).orElseThrow());
        assertEquals(List.of(meal), reopened.findAll());
    }

    @Test
    void listsAnEmptyCollectionAndSortsSavedMealsIgnoringCase() {
        // Empty reads should stay empty and saved meals should sort case-insensitively.
        RealtimeDatabaseMealRepository repository = repository();
        assertTrue(repository.findAll().isEmpty());
        Meal ziti = meal("ziti", "Ziti");
        Meal apple = meal("apple", "apple oatmeal");
        Meal bowl = meal("bowl", "Breakfast bowl");
        repository.save(ziti);
        repository.save(apple);
        repository.save(bowl);

        assertEquals(List.of(apple, bowl, ziti), repository.findAll());
    }

    @Test
    void replacesTheSameIdWithoutKeepingOldNotesOrIngredientLines() {
        // Saving at an existing ID replaces the complete meal snapshot.
        Meal original = meal("meal-1", "Breakfast");
        repository().save(original);
        Meal replacement = new Meal(original.id(), "Eggs", "", List.of(new MealIngredient("Eggs", 3, "item")));

        assertEquals(replacement, repository().save(replacement));
        assertEquals(replacement, repository().findById(original.id()).orElseThrow());
        assertEquals(List.of(replacement), repository().findAll());
    }

    @Test
    void isolatesReadListUpdateAndDeleteWhenUsersShareAMealId() {
        // A shared meal ID must remain separate for each authenticated user.
        RealtimeDatabaseMealRepository repository = repository();
        Meal first = meal("shared", "User A breakfast");
        Meal second = meal("shared", "User B breakfast");
        repository.save(first);

        UserContext.set("user-b", "token-b/value");
        int firstUserBRequest = store.requests().size();
        assertTrue(repository.findById("shared").isEmpty());
        assertTrue(repository.findAll().isEmpty());
        assertFalse(repository.deleteById("shared"));
        repository.save(second);
        Meal updated = new Meal(second.id(), "User B lunch", "New recipe", List.of(new MealIngredient("Rice", 80, "g")));
        repository.save(updated);
        assertEquals(List.of(updated), repository.findAll());
        assertEquals(updated, repository.findById("shared").orElseThrow());
        for (HttpRequest request : store.requests().subList(firstUserBRequest, store.requests().size())) {
            assertTrue(request.uri().getRawPath().startsWith("/users/user-b/meals"));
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
    void deletesOnlyTheRequestedMealAndDoesNotSendDeleteForMissingIds() {
        // Deletes are scoped to the requested ID and missing deletes stay harmless.
        Meal first = meal("first", "Breakfast");
        Meal retained = meal("retained", "Lunch");
        repository().save(first);
        repository().save(retained);

        assertTrue(repository().deleteById(first.id()));
        assertTrue(repository().findById(first.id()).isEmpty());
        assertFalse(repository().deleteById(first.id()));
        assertEquals(List.of(retained), repository().findAll());
        List<HttpRequest> deletes = store.requests().stream().filter(r -> r.method().equals("DELETE")).toList();
        assertEquals(1, deletes.size());
        assertEquals("/users/user-a/meals/first.json", deletes.getFirst().uri().getRawPath());
    }

    @Test
    void requiresAnAuthenticatedIdentityBeforeAnyStorageRequest() {
        // No repository operation should reach storage without a current user.
        UserContext.clear();
        RealtimeDatabaseMealRepository repository = repository();

        assertThrows(IllegalStateException.class, repository::findAll);
        assertThrows(IllegalStateException.class, () -> repository.findById("meal-1"));
        assertThrows(IllegalStateException.class, () -> repository.save(meal("meal-1", "Breakfast")));
        assertThrows(IllegalStateException.class, () -> repository.deleteById("meal-1"));
        assertTrue(store.requests().isEmpty());
    }

    private RealtimeDatabaseMealRepository repository() {
        return new RealtimeDatabaseMealRepository(store.documents());
    }

    private Meal meal(String id, String name) {
        // Reusable full meal fixture with notes and ordered ingredient lines.
        return new Meal(id, name, "Mix first.\nBake for 10 minutes.",
                List.of(new MealIngredient("Oats", 45.5, "g"), new MealIngredient("Milk", 120, "ml")));
    }
}
