package com.cs3300.project2.auth;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.cs3300.project2.common.UserContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class AuthControllerTest {

    private final FirebaseIdentityService identity = mock(FirebaseIdentityService.class);
    private final AuthController controller = new AuthController(identity);
    private final AuthController.Credentials credentials = new AuthController.Credentials("test@test.com", "test-password");
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new AuthExceptionHandler())
            .addFilters(new FirebaseTokenFilter(identity))
            .build();

    @AfterEach
    void clearIdentity() {
        UserContext.clear();
    }

    @Test
    void registerReturnsTheServiceResponse() {
        var response = new AuthController.AuthResponse(
                "test-id-token", "test-refresh-token", credentials.email(), 3600);

        when(identity.register(credentials)).thenReturn(response);

        assertEquals(response, controller.register(credentials));
        verify(identity).register(credentials);
    }

    @Test
    void loginReturnsTheServiceResponse() {
        var response = new AuthController.AuthResponse(
                "test-id-token", "test-refresh-token", credentials.email(), 3600);

        when(identity.login(credentials)).thenReturn(response);

        assertEquals(response, controller.login(credentials));
        verify(identity).login(credentials);
    }

    @ParameterizedTest
    @ValueSource(strings = {"register", "login"})
    void publicSignInRoutesAcceptJsonWithoutAnExistingToken(String operation) throws Exception {
        var response = new AuthController.AuthResponse("id-token", "refresh-token", credentials.email(), 3600);
        if (operation.equals("register")) when(identity.register(credentials)).thenReturn(response);
        else when(identity.login(credentials)).thenReturn(response);
        String path = "/api/auth/" + operation;

        mvc.perform(post(path).servletPath(path).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@test.com\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idToken").value("id-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-token"))
                .andExpect(jsonPath("$.email").value("test@test.com"))
                .andExpect(jsonPath("$.expiresIn").value(3600));
        if (operation.equals("register")) verify(identity).register(credentials);
        else verify(identity).login(credentials);
        verifyNoMoreInteractions(identity);
    }

    @Test
    void refreshReturnsTheRenewedSessionWithoutRequiringAnIdToken() throws Exception {
        when(identity.refresh("old-refresh")).thenReturn(
                new AuthController.AuthResponse("new-id", "new-refresh", "test@test.com", 3600));

        mvc.perform(post("/api/auth/refresh").servletPath("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"refreshToken\":\"old-refresh\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idToken").value("new-id"))
                .andExpect(jsonPath("$.refreshToken").value("new-refresh"));
        verify(identity).refresh("old-refresh");
    }

    @Test
    void meReturnsTheUserVerifiedByTheRealFilterAndClearsTheContext() throws Exception {
        when(identity.verifyIdToken("valid-token")).thenReturn("verified-user");

        mvc.perform(get("/api/auth/me").servletPath("/api/auth/me")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uid").value("verified-user"));

        verify(identity).verifyIdToken("valid-token");
        assertThrows(IllegalStateException.class, UserContext::requireUid);
    }

    @Test
    void meIsNotOneOfThePublicAuthenticationRoutes() throws Exception {
        mvc.perform(get("/api/auth/me").servletPath("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(identity);
    }

    @Test
    void invalidCredentialsReturnBadRequestWithAReadableDetail() throws Exception {
        when(identity.login(credentials)).thenThrow(new IllegalArgumentException("Enter a valid email address"));

        mvc.perform(post("/api/auth/login").servletPath("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@test.com\",\"password\":\"test-password\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Enter a valid email address"));
    }

    @Test
    void firebaseRejectionReturnsTheProviderErrorDetails() throws Exception {
        when(identity.register(credentials)).thenThrow(new FirebaseAuthException("Email already registered", "EMAIL_EXISTS", 400));

        mvc.perform(post("/api/auth/register").servletPath("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@test.com\",\"password\":\"test-password\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Email already registered"))
                .andExpect(jsonPath("$.firebaseCode").value("EMAIL_EXISTS"))
                .andExpect(jsonPath("$.firebaseStatus").value(400));
    }

    @Test
    void firebaseOutageReturnsServiceUnavailable() throws Exception {
        when(identity.login(credentials)).thenThrow(new IllegalStateException("Firebase Authentication is unavailable"));

        mvc.perform(post("/api/auth/login").servletPath("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@test.com\",\"password\":\"test-password\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("Firebase Authentication is unavailable"));
    }
}
