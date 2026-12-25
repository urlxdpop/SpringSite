package com.codewithmosh.store;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.codewithmosh.store.DTOs.CategoryDto;
import com.codewithmosh.store.DTOs.CategoryRequest;
import com.codewithmosh.store.DTOs.ProductDto;
import com.codewithmosh.store.DTOs.ProductRequest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class ProductsApiTests {

	@Autowired
	RestTestClient client;
	private Short categoryId;
	private int random = (int) (Math.random() * 100000);

	@BeforeEach
	void createCategory() {
		categoryId = client.post().uri("/categories")
				.body(new CategoryRequest("test-" + UUID.randomUUID()))
				.exchange().expectStatus().isCreated()
				.expectBody(CategoryDto.class).returnResult().getResponseBody().id();
	}

	@AfterEach
	void cleanUp() {
		client.delete().uri("/categories/" + categoryId).exchange();
	}

	private Long createProduct(String name) {
		return client.post().uri("/products")
				.body(new ProductRequest(name, "desc", new BigDecimal("10.00"), categoryId))
				.exchange().expectStatus().isCreated()
				.expectBody(ProductDto.class).returnResult().getResponseBody().id();
	}

	@Test
	void createdProductIsReadableUpdatableAndDeletable() {
		var createRequest = new ProductRequest("Gaming Mouse" + random, "Wireless", new BigDecimal("59.99"),
				categoryId);
		ProductDto created = client.post().uri("/products")
				.body(createRequest)
				.exchange()
				.expectStatus().isCreated()
				.expectBody(ProductDto.class)
				.returnResult().getResponseBody();

		assertNotNull(created);
		assertNotNull(created.id());
		assertEquals("Gaming Mouse" + random, created.name());
		assertEquals(0, new BigDecimal("59.99").compareTo(created.price()));
		assertEquals(categoryId, created.categoryId());

		Long id = created.id();

		client.get().uri("/products/" + id)
				.exchange()
				.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.id").isEqualTo(id)
				.jsonPath("$.name").isEqualTo("Gaming Mouse" + random);

		var updateRequest = new ProductRequest("Pro Mouse" + random, "Wired", new BigDecimal("79.50"), categoryId);
		client.put().uri("/products/" + id)
				.body(updateRequest)
				.exchange()
				.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.name").isEqualTo("Pro Mouse" + random)
				.jsonPath("$.description").isEqualTo("Wired")
				.jsonPath("$.price").isEqualTo(79.50);

		client.get().uri("/products/" + id)
				.exchange()
				.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.name").isEqualTo("Pro Mouse" + random)
				.jsonPath("$.price").isEqualTo(79.50);

		String listUri = "/products?categoryId=" + categoryId + "&size=100";

		client.get().uri(listUri).exchange().expectStatus().isOk()
				.expectBody().jsonPath("$.content[?(@.id == " + id + ")]").isNotEmpty();

		client.delete().uri("/products/" + id).exchange().expectStatus().isNoContent();

		client.get().uri(listUri).exchange().expectStatus().isOk()
				.expectBody().jsonPath("$.content[?(@.id == " + id + ")]").isEmpty();
	}

	@Test
	void deletedProductIsHiddenFromListAndById() {
		Long id = createProduct("to-delete" + random);
		client.delete().uri("/products/" + id).exchange().expectStatus().isNoContent();

		client.get().uri("/products/" + id).exchange().expectStatus().isNotFound();
		client.get().uri("/products?size=100").exchange().expectStatus().isOk()
				.expectBody().jsonPath("$.content[?(@.id == " + id + ")]").isEmpty();
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("invalidInputs")
	void rejectsInvalidInput(String caseName, String name, BigDecimal price) {
		client.post().uri("/products")
				.body(new ProductRequest(name, "desc", price, categoryId))
				.exchange().expectStatus().isBadRequest();
	}

	static Stream<Arguments> invalidInputs() {
		return Stream.of(
				Arguments.of("negative price", "ok", new BigDecimal("-5")),
				Arguments.of("too many digits", "ok", new BigDecimal("99999999.99999")),
				Arguments.of("null price", "ok", null),
				Arguments.of("name too long", "x".repeat(300), new BigDecimal("97")),
				Arguments.of("blank name", " ", new BigDecimal("97")));
	}

	@Test
	void unknownCategoryInBodyGives422() {
		ProductRequest createRequest = new ProductRequest("incorect product", "desc", BigDecimal.valueOf(80),
				Short.MAX_VALUE);

		client.post().uri("/products")
				.body(createRequest)
				.exchange()
				.expectStatus().isEqualTo(422);
	}

	@Test
	void unknownProductInUrlGives404() {
		client.get().uri("/products/" + Long.MAX_VALUE).exchange().expectStatus().isNotFound();
		client.put().uri("/products/" + Long.MAX_VALUE)
				.body(new ProductRequest("name", "desc", new BigDecimal("10.00"), categoryId))
				.exchange().expectStatus().isNotFound();
		client.delete().uri("/products/" + Long.MAX_VALUE).exchange().expectStatus().isNotFound();
	}

	@Test
	void updateWithUnknownCategoryGives422AndKeepsProduct() {
		Long id = createProduct("keep" + random);

		client.put().uri("/products/" + id)
				.body(new ProductRequest("changed", "desc", new BigDecimal("1.00"), Short.MAX_VALUE))
				.exchange().expectStatus().isEqualTo(422);

		client.get().uri("/products/" + id).exchange().expectStatus().isOk()
				.expectBody().jsonPath("$.name").isEqualTo("keep" + random);
	}

	@Test
	void deletedCategoryHidesItsProductsAndRejectsNewOnes() {
		Long id = createProduct("in-deleted-category" + random);
		client.delete().uri("/categories/" + categoryId).exchange().expectStatus().isNoContent();

		client.get().uri("/products/" + id).exchange().expectStatus().isNotFound();
		client.post().uri("/products")
				.body(new ProductRequest("x", "desc", new BigDecimal("10.00"), categoryId))
				.exchange().expectStatus().isEqualTo(422);
	}

	@Test
	void deletedProductCannotBeUpdatedOrDeletedAgain() {
		Long id = createProduct("gone" + random);
		client.delete().uri("/products/" + id).exchange().expectStatus().isNoContent();

		client.put().uri("/products/" + id)
				.body(new ProductRequest("x", "desc", new BigDecimal("10.00"), categoryId))
				.exchange().expectStatus().isNotFound();
		client.delete().uri("/products/" + id).exchange().expectStatus().isNotFound();
	}
}