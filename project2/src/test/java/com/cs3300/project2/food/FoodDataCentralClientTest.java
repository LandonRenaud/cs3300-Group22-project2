package com.cs3300.project2.food;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.net.http.HttpClient;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.cs3300.project2.common.FirebaseClient;

// Verifies the USDA HTTP client singleton and its transport configuration.
class FoodDataCentralClientTest {

    @Test
    void getInstanceAlwaysReturnsTheSameClient() {
        // The client singleton must remain stable across callers.
        assertSame(FoodDataCentralClient.getInstance(), FoodDataCentralClient.getInstance());
    }

    @Test
    void sharesOneHttpTransport() {
        // Both accesses should reuse exactly one HTTP transport.
        HttpClient http = FoodDataCentralClient.getInstance().http();

        assertNotNull(http);
        assertSame(http, FoodDataCentralClient.getInstance().http());
    }

    @Test
    void httpTransportFollowsRedirects() {
        // Normal redirects are required for the USDA API transport.
        assertEquals(HttpClient.Redirect.NORMAL, FoodDataCentralClient.getInstance().http().followRedirects());
    }

    @Test
    void pointsAtTheUsdaFoodDataCentralApi() {
        // Keep the configured API base URL protected by a direct assertion.
        assertEquals("https://api.nal.usda.gov/fdc/v1", FoodDataCentralClient.API_BASE_URL);
    }

    @Test
    void isSeparateFromTheFirebaseClient() {
        // USDA and Firebase traffic must use independent HTTP transports.
        assertNotSame(FirebaseClient.getInstance().http(), FoodDataCentralClient.getInstance().http());
    }

    @Test
    void cannotBeInstantiatedOrSubclassedFromOutside() {
        // The private final singleton shape must not be bypassed externally.
        Constructor<?>[] constructors = FoodDataCentralClient.class.getDeclaredConstructors();

        assertEquals(1, constructors.length);
        assertTrue(Modifier.isPrivate(constructors[0].getModifiers()));
        assertTrue(Modifier.isFinal(FoodDataCentralClient.class.getModifiers()));
    }

    @Test
    void concurrentCallersReceiveTheSameInstance() throws Exception {
        // Concurrent initialization should still produce only one singleton.
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<FoodDataCentralClient>> calls = IntStream.range(0, 64)
                    .<Callable<FoodDataCentralClient>>mapToObj(i -> FoodDataCentralClient::getInstance)
                    .toList();
            Set<FoodDataCentralClient> seen = ConcurrentHashMap.newKeySet();
            for (Future<FoodDataCentralClient> result : pool.invokeAll(calls)) {
                seen.add(result.get());
            }
            assertEquals(1, seen.size());
        } finally {
            pool.shutdownNow();
        }
    }
}
