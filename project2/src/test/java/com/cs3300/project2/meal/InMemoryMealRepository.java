package com.cs3300.project2.meal;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;
import org.springframework.context.annotation.Profile;

/** Test-only in-memory implementation. This class is not included in the application artifact. */
@Repository
@Profile("test")
public class InMemoryMealRepository implements MealRepository {

    // Stores meals without relying on external Firebase data.
    private final Map<String, Meal> store = new ConcurrentHashMap<>();

    @Override
    public List<Meal> findAll() {
        return store.values().stream()
                .sorted(Comparator.comparing(Meal::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    public Optional<Meal> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Meal save(Meal meal) {
        store.put(meal.id(), meal);
        return meal;
    }

    @Override
    public boolean deleteById(String id) {
        return store.remove(id) != null;
    }
}
