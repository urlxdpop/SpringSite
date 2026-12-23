package com.codewithmosh.store.DTOs;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class CategoryDto {
    public Byte id;
    public String name;
    public String deletedAt;
}
