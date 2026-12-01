package com.cs3300.project2.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.cs3300.project2.common.UserContext;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;

class FirebaseTokenFilterTest {
    private final FirebaseIdentityService identity = mock(FirebaseIdentityService.class);
    private final FirebaseTokenFilter filter = new FirebaseTokenFilter(identity);
    private final FilterChain chain = mock(FilterChain.class);

    @BeforeEach
    @AfterEach
    void clearIdentity() {
        UserContext.clear();
    }

    @Test
    void missingOrNonBearerCredentialsCannotReachProtectedEndpoints() throws Exception {
        for (String header : new String[]{null, "", "Basic credentials"}) {
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request("/api/ingredients", header), response, chain);

            assertEquals(401, response.getStatus());
            assertEquals("Sign in to continue", response.getErrorMessage());
        }
        verifyNoInteractions(identity, chain);
        assertNoIdentity();
    }

    @Test
    void anInvalidOrExpiredTokenDoesNotReachTheController() throws Exception {
        when(identity.verifyIdToken("expired-token")).thenThrow(new IllegalArgumentException("Expired"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request("/api/auth/me", "Bearer expired-token"), response, chain);

        assertEquals(401, response.getStatus());
        assertEquals("Your session is invalid or expired", response.getErrorMessage());
        verify(identity).verifyIdToken("expired-token");
        verifyNoInteractions(chain);
        assertNoIdentity();
    }

    @Test
    void authenticationServiceFailureFailsClosed() throws Exception {
        when(identity.verifyIdToken("token")).thenThrow(new IllegalStateException("Firebase unavailable"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request("/api/meals", "Bearer token"), response, chain);

        assertEquals(401, response.getStatus());
        verifyNoInteractions(chain);
        assertNoIdentity();
    }

    @Test
    void verifiedIdentityExistsOnlyWhileProcessingItsRequest() throws Exception {
        when(identity.verifyIdToken("token-a")).thenReturn("user-a");
        when(identity.verifyIdToken("token-b")).thenReturn("user-b");

        for (String suffix : new String[]{"a", "b"}) {
            AtomicInteger calls = new AtomicInteger();
            filter.doFilter(request("/api/ingredients", "Bearer token-" + suffix),
                    new MockHttpServletResponse(), (request, response) -> {
                        calls.incrementAndGet();
                        assertEquals("user-" + suffix, UserContext.requireUid());
                        assertEquals("token-" + suffix, UserContext.requireIdToken());
                    });
            assertEquals(1, calls.get());
            assertNoIdentity();
        }
    }

    @Test
    void downstreamFailureStillClearsTheRequestIdentity() {
        when(identity.verifyIdToken("token")).thenReturn("user-a");
        ServletException failure = new ServletException("Controller failed");

        ServletException thrown = assertThrows(ServletException.class, () -> filter.doFilter(
                request("/api/meals", "Bearer token"), new MockHttpServletResponse(), (request, response) -> {
                    assertEquals("user-a", UserContext.requireUid());
                    throw failure;
                }));

        assertSame(failure, thrown);
        assertNoIdentity();
    }

    @Test
    void publicPagesAndSessionCreationRoutesDoNotRequireAnExistingToken() throws Exception {
        for (String path : new String[]{"/Home.html", "/api/auth/register", "/api/auth/login", "/api/auth/refresh"}) {
            MockHttpServletRequest request = request(path, null);
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, chain);

            verify(chain).doFilter(request, response);
            assertNoIdentity();
        }
        verifyNoInteractions(identity);
    }

    private MockHttpServletRequest request(String path, String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setServletPath(path);
        if (authorization != null) request.addHeader("Authorization", authorization);
        return request;
    }

    private void assertNoIdentity() {
        assertThrows(IllegalStateException.class, UserContext::requireUid);
        assertThrows(IllegalStateException.class, UserContext::requireIdToken);
    }
}
