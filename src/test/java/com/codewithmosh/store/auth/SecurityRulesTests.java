package com.codewithmosh.store;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

@IntegrationTest
class SecurityRulesTests {
    @Autowired RestTestClient client;

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
            "POST,/products", "PUT,/products/1", "DELETE,/products/1",
            "POST,/categories", "PUT,/categories/1", "DELETE,/categories/1",
            "GET,/users", "GET,/users/1", "PUT,/users/1", "POST,/users/1/change-password"})
    void anonymousCannotUseProtectedEndpoints(String method, String path) {
        client.method(HttpMethod.valueOf(method)).uri(path)
                .exchange().expectStatus().isUnauthorized();
    }

    @ParameterizedTest(name = "GET {0}")
    @ValueSource(strings = {"/products", "/products/0", "/categories", "/categories/1"})
    void catalogIsPublic(String path) {
        client.get().uri(path).exchange().expectStatus().value(s -> assertNotEquals(401, s));
    }
}