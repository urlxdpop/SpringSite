package com.codewithmosh.store;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.codewithmosh.store.DTOs.ChangePasswordRequest;
import com.codewithmosh.store.DTOs.RegisterUserRequest;
import com.codewithmosh.store.DTOs.UpdateUserRequest;
import com.codewithmosh.store.DTOs.UserDto;
import com.codewithmosh.store.entities.Role;
import com.codewithmosh.store.repositories.UserRepository;
import com.codewithmosh.store.support.Concurrency;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

@IntegrationTest
class UsersApiTests {
    private static final String PASSWORD = "Passw0rd!x";

    @Autowired
    RestTestClient client;
    @Autowired
    UserRepository userRepository;
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    JdbcTemplate jdbc;
    @Value("${local.server.port}")
    int port;

    private static String uniqueEmail() {
        return "u-" + UUID.randomUUID() + "@test.local";
    }

    private UserDto register(String email) {
        return client.post().uri("/users").body(new RegisterUserRequest("Bob", email, PASSWORD))
                .exchange().expectStatus().isCreated()
                .expectBody(UserDto.class).returnResult().getResponseBody();
    }

    @Test
    void registerNormalizesEmailAndNeverReturnsPassword() {
        String email = uniqueEmail();
        client.post().uri("/users").body(new RegisterUserRequest("Bob", email.toUpperCase(), PASSWORD))
                .exchange().expectStatus().isCreated()
                .expectHeader().exists("Location")
                .expectBody()
                .jsonPath("$.id").isNotEmpty()
                .jsonPath("$.email").isEqualTo(email)
                .jsonPath("$.password").doesNotExist();
    }

    @Test
    void passwordIsStoredAsBcryptHash() {
        String email = uniqueEmail();
        register(email);
        String stored = userRepository.findByEmail(email).orElseThrow().getPassword();
        assertTrue(stored.startsWith("$2"));
        assertTrue(passwordEncoder.matches(PASSWORD, stored));
    }

    @Test
    void duplicateEmailInAnotherCaseGives409() {
        String email = uniqueEmail();
        register(email);
        client.post().uri("/users").body(new RegisterUserRequest("Eve", email.toUpperCase(), PASSWORD))
                .exchange().expectStatus().isEqualTo(409);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRegistrations")
    void registerRejectsInvalidInput(String caseName, String name, String email,
            String password, String errorField) {
        client.post().uri("/users").body(new RegisterUserRequest(name, email, password))
                .exchange().expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors." + errorField).exists();
    }

    static Stream<Arguments> invalidRegistrations() {
        return Stream.of(
                Arguments.of("blank name", " ", "ok@test.local", PASSWORD, "name"),
                Arguments.of("name too long", "x".repeat(300), "ok@test.local", PASSWORD, "name"),
                Arguments.of("invalid email", "Bob", "not-an-email", PASSWORD, "email"),
                Arguments.of("null email", "Bob", null, PASSWORD, "email"),
                Arguments.of("password too short", "Bob", "ok@test.local", "short", "password"),
                Arguments.of("password over 72 chars", "Bob", "ok@test.local", "a".repeat(73), "password"),
                Arguments.of("password over 72 bytes", "Bob", "ok@test.local", "я".repeat(40),
                        "passwordWithinBcryptLimit"));
    }

    @Test
    void changePasswordRequiresCorrectOldPassword() {
        String email = uniqueEmail();
        Long id = register(email).id();
        String url = "/users/" + id + "/change-password";

        client.post().uri(url).body(new ChangePasswordRequest("wrong-old-pass", "NewPassw0rd!"))
                .exchange().expectStatus().isBadRequest();
        client.post().uri(url).body(new ChangePasswordRequest(PASSWORD, "NewPassw0rd!"))
                .exchange().expectStatus().isNoContent();

        String stored = userRepository.findByEmail(email).orElseThrow().getPassword();
        assertTrue(passwordEncoder.matches("NewPassw0rd!", stored));
        assertFalse(passwordEncoder.matches(PASSWORD, stored));
    }

    @Test
    void updateToTakenEmailGives409ButOwnEmailIsFine() {
        String mine = uniqueEmail(), other = uniqueEmail();
        Long id = register(mine).id();
        register(other);

        client.put().uri("/users/" + id).body(new UpdateUserRequest("Bob", other))
                .exchange().expectStatus().isEqualTo(409);
        client.put().uri("/users/" + id).body(new UpdateUserRequest("Bobby", mine))
                .exchange().expectStatus().isOk();
    }

    @Test
    void unknownUserGives404() {
        client.get().uri("/users/" + Long.MAX_VALUE).exchange().expectStatus().isNotFound();
    }

    @Test
    void parallelRegistrationWithSameEmailCreatesExactlyOneUser() throws Exception {
        String email = uniqueEmail();
        String body = """
                {"name":"Race","email":"%s","password":"%s"}""".formatted(email, PASSWORD);
        int threads = 8;
        var http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

        var codes = Concurrency.runConcurrently(threads, () -> {
            var req = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:" + port + "/users"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            return http.send(req, HttpResponse.BodyHandlers.discarding()).statusCode();
        });

        assertEquals(1, Collections.frequency(codes, 201), codes::toString);
        assertEquals(threads - 1, Collections.frequency(codes, 409), codes::toString);
        assertEquals(1, userRepository.countByEmail(email));
    }

    @Test
    void databaseRejectsEmailsThatDifferOnlyInCase() {
        String email = uniqueEmail();
        jdbc.update("INSERT INTO users (name, email, password) VALUES ('a', ?, 'x')", email);
        assertThrows(DataIntegrityViolationException.class, () -> jdbc
                .update("INSERT INTO users (name, email, password) VALUES ('b', ?, 'x')", email.toUpperCase()));
    }

    @Test
    void publicUserDeletionDoesNotExist() {
        Long id = register(uniqueEmail()).id();
        client.delete().uri("/users/" + id).exchange().expectStatus().isEqualTo(405);
    }

    @Test
    void registrationIgnoresRoleAndEnabledInBody() {
        String email = uniqueEmail();
        client.post().uri("/users")
                .body(Map.of("name", "Eve", "email", email, "password", PASSWORD,
                        "role", "ADMIN", "enabled", false))
                .exchange().expectStatus().isCreated();

        var user = userRepository.findByEmail(email).orElseThrow();
        assertEquals(Role.USER, user.getRole());
        assertTrue(user.isEnabled());
    }
}