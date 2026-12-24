package com.codewithmosh.store;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.codewithmosh.store.DTOs.CategoryDto;
import com.codewithmosh.store.DTOs.CategoryRequest;
import com.codewithmosh.store.DTOs.ProductDto;
import com.codewithmosh.store.DTOs.ProductRequest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class DemoApplicationTests {

	@Autowired
	private RestTestClient client;

	@Test
	void productsCrudFlowShouldWork() {
		client.get().uri("/products")
				.exchange()
				.expectStatus().isOk();

		client.get().uri("/products/0")
				.exchange()
				.expectStatus().isNotFound();

		CategoryDto[] categories = client.get().uri("/categories")
				.exchange()
				.expectStatus().isOk()
				.expectBody(CategoryDto[].class)
				.returnResult()
				.getResponseBody();

		CategoryDto category;
		if (categories == null || categories.length == 0) {
			CategoryRequest dto = new CategoryRequest("Rat");
			category = client.post().uri("/categories")
					.body(dto)
					.exchange()
					.expectStatus().isCreated()
					.expectBody(CategoryDto.class)
					.returnResult()
					.getResponseBody();
		} else {
			category = categories[0];
		}

		Short categoryId = category.id();

		ProductRequest createRequest = new ProductRequest("Rat", "usefull", BigDecimal.valueOf(299.22), categoryId);

		var result = client.post().uri("/products")
				.body(createRequest)
				.exchange()
				.expectStatus().isCreated()
				.expectBody(ProductDto.class)
				.returnResult();

		Long id = result.getResponseBody().id();

		client.get().uri("/products/" + id)
				.exchange()
				.expectStatus().isOk();

		ProductRequest updateRequest = new ProductRequest("not rat", "useless", BigDecimal.valueOf(29.22), categoryId);

		client.put().uri("/products/" + id)
				.body(updateRequest)
				.exchange()
				.expectStatus().isOk();

		client.delete().uri("/products/" + id)
				.exchange()
				.expectStatus().isNoContent();

		client.get().uri("/products?size=100")
				.exchange()
				.expectStatus().isOk()
				.expectBody()
				.jsonPath("$.content[?(@.id == " + id + ")]").isEmpty();

		createRequest = new ProductRequest("incorect product", "desc", BigDecimal.valueOf(-5), categoryId);

		client.post().uri("/products")
				.body(createRequest)
				.exchange()
				.expectStatus().isBadRequest();

		createRequest = new ProductRequest("incorect product", "desc", BigDecimal.valueOf(99999999.99999), categoryId);

		client.post().uri("/products")
				.body(createRequest)
				.exchange()
				.expectStatus().isBadRequest();

		createRequest = new ProductRequest("x".repeat(300), "desc", BigDecimal.valueOf(97), categoryId);

		client.post().uri("/products")
				.body(createRequest)
				.exchange()
				.expectStatus().isBadRequest();

		createRequest = new ProductRequest("incorect product", "desc", BigDecimal.valueOf(80), (short) 0);

		client.post().uri("/products")
				.body(createRequest)
				.exchange()
				.expectStatus().isNotFound();

		client.put().uri("/products/0")
				.body(updateRequest)
				.exchange()
				.expectStatus().isNotFound();

		client.delete().uri("/products/0")
				.exchange()
				.expectStatus().isNotFound();
	}
}
