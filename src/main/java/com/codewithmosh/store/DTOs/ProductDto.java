package com.codewithmosh.store.DTOs;

import java.math.BigDecimal;

public record ProductDto(
    Long id, 
    String name, 
    String description, 
    BigDecimal price, 
    Short categoryId) {

}