package com.cs3300.project2.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Flow;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Mock HTTP storage for repository JSON tests; it does not emulate Firebase security rules. */
public final class RealtimeDatabaseTestStore {
    private final JsonMapper json;
    private final HttpClient http;
    private final Pattern route;
    private final Map<String, String> records = new LinkedHashMap<>();
    private final List<HttpRequest> requests = new ArrayList<>();

    public RealtimeDatabaseTestStore(JsonMapper json, String collection) throws Exception {
        this.json = json;
        this.route = Pattern.compile("/users/(user-a|user-b)/" + Pattern.quote(collection) + "(?:/([^/]+))?\\.json");
        this.http = mock(HttpClient.class);
        when(http.send(any(HttpRequest.class),
                org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenAnswer(call -> respond(call.getArgument(0)));
    }

    public RealtimeDatabaseDocuments documents() {
        return new RealtimeDatabaseDocuments(
                new FirebaseSettings("unused-test-key", "https://pantry.example/"), json, http);
    }

    public List<HttpRequest> requests() {
        return List.copyOf(requests);
    }

    public JsonNode stored(String path) {
        return json.readTree(records.get(path));
    }

    public void seed(String path, String body) {
        records.put(path, body);
    }

    @SuppressWarnings("unchecked")
    private HttpResponse<String> respond(HttpRequest request) {
        requests.add(request);
        String path = request.uri().getRawPath();
        Matcher match = route.matcher(path);
        assertTrue(match.matches(), "Unexpected storage path: " + path);
        assertEquals("https", request.uri().getScheme());
        assertEquals("pantry.example", request.uri().getHost());
        String token = match.group(1).equals("user-a") ? "token-a%2Bvalue" : "token-b%2Fvalue";
        assertEquals("auth=" + token, request.uri().getRawQuery());
        assertEquals("application/json", request.headers().firstValue("Accept").orElseThrow());
        if (match.group(2) == null) {
            assertEquals("GET", request.method(), "Collection operations must be reads");
        }
        String body;
        switch (request.method()) {
            case "PUT" -> {
                assertEquals("application/json", request.headers().firstValue("Content-Type").orElseThrow());
                body = requestBody(request);
                records.put(path, body);
            }
            case "DELETE" -> {
                records.remove(path);
                body = "null";
            }
            case "GET" -> {
                if (records.containsKey(path)) {
                    body = records.get(path);
                } else {
                    String prefix = path.substring(0, path.length() - ".json".length()) + "/";
                    Map<String, JsonNode> collection = new LinkedHashMap<>();
                    records.forEach((key, value) -> {
                        if (key.startsWith(prefix)) {
                            collection.put(key.substring(prefix.length(), key.length() - ".json".length()),
                                    json.readTree(value));
                        }
                    });
                    body = collection.isEmpty() ? "null" : json.writeValueAsString(collection);
                }
            }
            default -> throw new AssertionError("Unexpected storage method: " + request.method());
        }
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn(body);
        return response;
    }

    private static String requestBody(HttpRequest request) {
        HttpResponse.BodySubscriber<String> subscriber = HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8);
        request.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<ByteBuffer>() {
            @Override
            public void onSubscribe(Flow.Subscription subscription) {
                subscriber.onSubscribe(subscription);
            }

            @Override
            public void onNext(ByteBuffer buffer) {
                subscriber.onNext(List.of(buffer));
            }

            @Override
            public void onError(Throwable error) {
                subscriber.onError(error);
            }

            @Override
            public void onComplete() {
                subscriber.onComplete();
            }
        });
        return subscriber.getBody().toCompletableFuture().join();
    }
}
