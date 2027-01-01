package com.codewithmosh.store;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.codewithmosh.store.DTOs.LoginRequest;
import com.codewithmosh.store.entities.User;
import com.codewithmosh.store.repositories.UserRepository;
import com.codewithmosh.store.security.AppUserPrincipal;

import static org.junit.jupiter.api.Assertions.*;

@IntegrationTest
class AuthApiTests {
    static final String PASSWORD = "Passw0rd!x";

    @Autowired
    RestTestClient client;
    @Autowired
    UserRepository userRepository;
    @Autowired
    PasswordEncoder encoder;
    @Autowired
    AuthenticationManager authenticationManager;

    private String createUser(boolean enabled) {
        String email = "au-" + UUID.randomUUID() + "@test.local";
        userRepository.save(User.builder().name("T").email(email)
                .password(encoder.encode(PASSWORD)).enabled(enabled).build());
        return email;
    }

    private EntityExchangeResult<byte[]> login(String email, String password) {
        return client.post().uri("/auth/login").body(new LoginRequest(email, password))
                .exchange().expectBody().returnResult();
    }

    private String sessionCookie(String email) {
        var result = login(email, PASSWORD);
        assertEquals(200, result.getStatus().value());
        return result.getResponseHeaders().getFirst(HttpHeaders.SET_COOKIE).split(";", 2)[0];
    }

    @Test
    void loginReturnsProfileAndSetsHardenedCookie() {
        String email = createUser(true);
        var result = login(email.toUpperCase(), PASSWORD);
        String setCookie = result.getResponseHeaders().getFirst(HttpHeaders.SET_COOKIE);
        assertTrue(setCookie.contains("HttpOnly"));
        assertTrue(setCookie.contains("SameSite=Lax"));
        String body = new String(result.getResponseBody());
        assertTrue(body.contains(email));
        assertFalse(body.contains("password") || body.contains("$2"));
    }

    @Test
    void meWorksWithSessionAndGives401Without() {
        String cookie = sessionCookie(createUser(true));
        client.get().uri("/me").header(HttpHeaders.COOKIE, cookie)
                .exchange().expectStatus().isOk();
        client.get().uri("/me").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void allFailuresLookIdentical() {
        String bad = login(createUser(true), "WrongPassw0rd!").getResponseBodyContent() == null
                ? "" : "";
        var wrongPassword = login(createUser(true), "WrongPassw0rd!");
        var unknownEmail  = login("nobody-" + UUID.randomUUID() + "@test.local", PASSWORD);
        var disabledUser  = login(createUser(false), PASSWORD);

        for (var r : List.of(wrongPassword, unknownEmail, disabledUser))
            assertEquals(401, r.getStatus().value());
        assertArrayEquals(wrongPassword.getResponseBody(), unknownEmail.getResponseBody());
        assertArrayEquals(wrongPassword.getResponseBody(), disabledUser.getResponseBody());
    }

    @Test
    void logoutInvalidatesSession() {
        String cookie = sessionCookie(createUser(true));
        client.post().uri("/auth/logout").header(HttpHeaders.COOKIE, cookie)
                .exchange().expectStatus().isNoContent();
        client.get().uri("/me").header(HttpHeaders.COOKIE, cookie)
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void credentialsAreErasedAfterAuthentication() {
        String email = createUser(true);
        var auth = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, PASSWORD));
        assertNull(((AppUserPrincipal) auth.getPrincipal()).getPassword());
    }
}