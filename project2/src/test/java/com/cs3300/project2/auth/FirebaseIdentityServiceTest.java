package com.cs3300.project2.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Flow;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import com.cs3300.project2.common.FirebaseSettings;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class FirebaseIdentityServiceTest {
    private final HttpClient http = mock(HttpClient.class);
    private final JsonMapper json = JsonMapper.builder().build();
    private final FirebaseIdentityService identity = new FirebaseIdentityService(
            new FirebaseSettings("test-api-key", "https://database.example"), json, http);
    private final AuthController.Credentials credentials = new AuthController.Credentials(
            "  cook@example.com  ", "test-password");

    @Test
    void registrationSendsNormalizedCredentialsAndReturnsTheFirebaseSession() throws Exception {
        respond(200, """
                {"idToken":"new-id","refreshToken":"new-refresh","expiresIn":"3600"}
                """);

        assertEquals(new AuthController.AuthResponse("new-id", "new-refresh", "cook@example.com", 3600),
                identity.register(credentials));

        HttpRequest request = sentRequest();
        assertEquals("https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=test-api-key",
                request.uri().toString());
        assertEquals(json.readTree("""
                {"email":"cook@example.com","password":"test-password","returnSecureToken":true}
                """), payload(request));
    }

    @Test
    void loginUsesThePasswordSignInEndpointAndReturnsTheSession() throws Exception {
        respond(200, """
                {"idToken":"login-id","refreshToken":"login-refresh","expiresIn":"1800"}
                """);

        assertEquals(new AuthController.AuthResponse("login-id", "login-refresh", "cook@example.com", 1800),
                identity.login(credentials));

        HttpRequest request = sentRequest();
        assertEquals("https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=test-api-key",
                request.uri().toString());
        assertEquals(json.readTree("""
                {"email":"cook@example.com","password":"test-password","returnSecureToken":true}
                """), payload(request));
    }

    @Test
    void invalidCredentialsAreRejectedBeforeSendingAnyPassword() {
        for (AuthController.Credentials invalid : new AuthController.Credentials[]{null,
                new AuthController.Credentials(null, "test-password"),
                new AuthController.Credentials("not-an-email", "test-password"),
                new AuthController.Credentials("cook@example.com", "short"),
                new AuthController.Credentials("cook@example.com", null)}) {
            assertThrows(IllegalArgumentException.class, () -> identity.register(invalid));
            assertThrows(IllegalArgumentException.class, () -> identity.login(invalid));
        }
        verifyNoInteractions(http);
    }

    @Test
    void refreshUsesTheNewTokenToLookUpTheEmailWhenFirebaseOmitsIt() throws Exception {
        HttpResponse<String> refreshed = response(200, """
                {"id_token":"renewed-id","refresh_token":"renewed-refresh","expires_in":"3600"}
                """);
        HttpResponse<String> account = response(200, """
                {"users":[{"localId":"user-a","email":"cook@example.com"}]}
                """);
        when(http.send(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(refreshed, account);

        assertEquals(new AuthController.AuthResponse("renewed-id", "renewed-refresh", "cook@example.com", 3600),
                identity.refresh("old-refresh"));

        ArgumentCaptor<HttpRequest> requests = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http, org.mockito.Mockito.times(2)).send(requests.capture(),
                org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any());
        HttpRequest refresh = requests.getAllValues().get(0);
        assertEquals("https://securetoken.googleapis.com/v1/token?key=test-api-key", refresh.uri().toString());
        assertEquals(json.readTree("""
                {"grant_type":"refresh_token","refresh_token":"old-refresh"}
                """), payload(refresh));
        HttpRequest lookup = requests.getAllValues().get(1);
        assertEquals("https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=test-api-key",
                lookup.uri().toString());
        assertEquals(json.readTree("{\"idToken\":\"renewed-id\"}"), payload(lookup));
    }

    @Test
    void blankRefreshTokensNeverReachFirebase() {
        for (String token : new String[]{null, "", "   "}) {
            assertThrows(IllegalArgumentException.class, () -> identity.refresh(token));
        }
        verifyNoInteractions(http);
    }

    @Test
    void tokenVerificationUsesTheUidReturnedByFirebase() throws Exception {
        respond(200, "{\"users\":[{\"localId\":\"verified-user\",\"email\":\"cook@example.com\"}]}");

        assertEquals("verified-user", identity.verifyIdToken("id-to-verify"));

        HttpRequest request = sentRequest();
        assertEquals("https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=test-api-key",
                request.uri().toString());
        assertEquals(json.readTree("{\"idToken\":\"id-to-verify\"}"), payload(request));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"users\":[]}", "{\"users\":[{}]}"})
    void tokenVerificationRejectsResponsesWithoutAUserIdentity(String body) throws Exception {
        respond(200, body);

        assertThrows(IllegalArgumentException.class, () -> identity.verifyIdToken("unresolved-id"));
    }

    @Test
    void duplicateRegistrationPreservesTheFirebaseErrorAndGivesAnActionableMessage() throws Exception {
        respond(400, "{\"error\":{\"message\":\"EMAIL_EXISTS\"}}");

        FirebaseAuthException error = assertThrows(FirebaseAuthException.class, () -> identity.register(credentials));

        assertEquals("EMAIL_EXISTS", error.firebaseCode());
        assertEquals(400, error.firebaseStatus());
        assertEquals("An account already exists for this email. Log in instead, or sign up with another email.",
                error.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"INVALID_PASSWORD", "EMAIL_NOT_FOUND", "INVALID_LOGIN_CREDENTIALS", "USER_DISABLED"})
    void failedLoginUsesAGenericMessageAndPreservesTheProviderCode(String code) throws Exception {
        respond(400, "{\"error\":{\"message\":\"" + code + "\"}}");

        FirebaseAuthException error = assertThrows(FirebaseAuthException.class, () -> identity.login(credentials));

        assertEquals("Email or password is incorrect.", error.getMessage());
        assertEquals(code, error.firebaseCode());
    }

    @Test
    void revokedRefreshTokenReportsAnExpiredSession() throws Exception {
        respond(400, "{\"error\":{\"message\":\"TOKEN_EXPIRED\"}}");

        FirebaseAuthException error = assertThrows(FirebaseAuthException.class, () -> identity.refresh("revoked"));

        assertEquals("Your session expired. Please log in again.", error.getMessage());
        assertEquals("TOKEN_EXPIRED", error.firebaseCode());
    }

    @Test
    void transportFailureIsReportedAsServiceUnavailability() throws Exception {
        IOException cause = new IOException("Connection unavailable");
        when(http.send(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenThrow(cause);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> identity.login(credentials));

        assertEquals("Firebase Authentication is unavailable", error.getMessage());
        assertSame(cause, error.getCause());
    }

    private void respond(int status, String body) throws Exception {
        HttpResponse<String> result = response(status, body);
        when(http.send(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(result);
    }

    @SuppressWarnings("unchecked")
    private HttpResponse<String> response(int status, String body) {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn(body);
        return response;
    }

    private HttpRequest sentRequest() throws Exception {
        ArgumentCaptor<HttpRequest> request = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http).send(request.capture(), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any());
        return request.getValue();
    }

    private JsonNode payload(HttpRequest request) {
        assertEquals("POST", request.method());
        assertEquals("application/json", request.headers().firstValue("Content-Type").orElseThrow());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        CompletableFuture<String> body = new CompletableFuture<>();
        request.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<ByteBuffer>() {
            public void onSubscribe(Flow.Subscription subscription) { subscription.request(Long.MAX_VALUE); }
            public void onNext(ByteBuffer buffer) {
                byte[] chunk = new byte[buffer.remaining()];
                buffer.get(chunk);
                bytes.writeBytes(chunk);
            }
            public void onError(Throwable error) { body.completeExceptionally(error); }
            public void onComplete() { body.complete(bytes.toString(StandardCharsets.UTF_8)); }
        });
        return json.readTree(body.join());
    }
}
