package com.codewithmosh.store.DTOs;

public record CategoryDto(Short id, String name) {
    public Short getId() {
        return id;
    }
}