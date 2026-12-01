package com.cs3300.project2.food;

import java.net.http.HttpClient;

/**
 * Singleton pattern: the one shared USDA FoodData Central REST client for the whole application.
 *
 * <p>{@link FoodDataCentralProvider} sends every food search and nutrition lookup through this
 * instance, so all USDA calls share one connection pool and one configuration, matching how
 * {@link com.cs3300.project2.common.FirebaseClient} serves the Firebase services.
 *
 * <p>The constructor is private, so no other code can create a second client. The instance is
 * created lazily and thread-safely the first time {@link #getInstance()} is called
 * (initialization-on-demand holder idiom).
 */
public final class FoodDataCentralClient {

    /** Base URL of the USDA FoodData Central REST API. */
    public static final String API_BASE_URL = "https://api.nal.usda.gov/fdc/v1";

    private final HttpClient http;

    private FoodDataCentralClient() {
        this.http = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /** The JVM loads this class, and so creates the instance, only on first access. */
    private static final class Holder {
        private static final FoodDataCentralClient INSTANCE = new FoodDataCentralClient();
    }

    public static FoodDataCentralClient getInstance() {
        return Holder.INSTANCE;
    }

    /** The shared HTTP transport used for all USDA FoodData Central requests. */
    public HttpClient http() {
        return http;
    }
}
