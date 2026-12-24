package com.codewithmosh.store.DTOs;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class ProductDto {
    public Long id;

    public 
    @NotBlank 
        String name;

    public String description;

    public
    @NotNull 
    @DecimalMin(value = "0.01") 
        BigDecimal price;

    public Short categoryId;

    public String deletedAt;
}
