package com.codewithmosh.store.DTOs;

import com.codewithmosh.store.entities.Role;

public record MeDto(Long id, String name, String email, Role role) {
}