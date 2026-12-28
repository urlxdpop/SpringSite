package com.codewithmosh.store;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.codewithmosh.store.DTOs.ChangePasswordRequest;
import com.codewithmosh.store.DTOs.RegisterUserRequest;
import com.codewithmosh.store.DTOs.UpdateUserRequest;
import com.codewithmosh.store.DTOs.UserDto;
import com.codewithmosh.store.repositories.UserRepository;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    void registerRejectsInvalidInput(String caseName, String name, String email, String password) {
        client.post().uri("/users").body(new RegisterUserRequest(name, email, password))
                .exchange().expectStatus().isBadRequest();
    }

    static Stream<Arguments> invalidRegistrations() {
        return Stream.of(
                Arguments.of("blank name", " ", "ok@test.local", PASSWORD),
                Arguments.of("name too long", "x".repeat(300), "ok@test.local", PASSWORD),
                Arguments.of("invalid email", "Bob", "not-an-email", PASSWORD),
                Arguments.of("null email", "Bob", null, PASSWORD),
                Arguments.of("password too short", "Bob", "ok@test.local", "short"),
                Arguments.of("password over 72 chars", "Bob", "ok@test.local", "a".repeat(73)),
                Arguments.of("password over 72 bytes", "Bob", "ok@test.local", "я".repeat(40)));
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
        var pool = Executors.newFixedThreadPool(threads);
        var ready = new CountDownLatch(threads);
        var go = new CountDownLatch(1);

        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/users"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build();
                ready.countDown();
                go.await();
                return http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            }));
        }
        ready.await();
        go.countDown();

        List<Integer> codes = new ArrayList<>();
        for (var f : futures)
            codes.add(f.get(30, TimeUnit.SECONDS));
        pool.shutdown();

        assertEquals(1, Collections.frequency(codes, 201), codes::toString);
        assertEquals(threads - 1, Collections.frequency(codes, 409), codes::toString);
        assertEquals(1, userRepository.countByEmail(email));
    }

    @Test
    void publicUserDeletionDoesNotExist() {
        Long id = register(uniqueEmail()).id();
        client.delete().uri("/users/" + id).exchange().expectStatus().isEqualTo(405);
    }

    @Test
    void FastTest() {
        String body = client.post().uri("/users")
                .body(new RegisterUserRequest("Bob", "ok@test.local", "я".repeat(40)))
                .exchange().expectBody(String.class).returnResult().getResponseBody();
        System.out.println(body);
    }
}