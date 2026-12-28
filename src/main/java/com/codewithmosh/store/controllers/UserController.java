package com.codewithmosh.store.controllers;


import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import com.codewithmosh.store.DTOs.ChangePasswordRequest;
import com.codewithmosh.store.DTOs.RegisterUserRequest;
import com.codewithmosh.store.DTOs.UpdateUserRequest;
import com.codewithmosh.store.DTOs.UserDto;
import com.codewithmosh.store.mappers.UserMapper;
import com.codewithmosh.store.services.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/users")
public class UserController {
    private final UserService userService;
    private final UserMapper userMapper;

    @GetMapping
    public PagedModel<UserDto> getAll(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(userService.getAll(pageable).map(userMapper::toDto));
    }

    @GetMapping("/{id}")
    public UserDto getById(@PathVariable Long id) { return userMapper.toDto(userService.getById(id)); }

    @PostMapping
    public ResponseEntity<UserDto> register(@Valid @RequestBody RegisterUserRequest request,
                                            UriComponentsBuilder ub) {
        var saved = userService.register(request);
        var uri = ub.path("/users/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(uri).body(userMapper.toDto(saved));
    }

    @PutMapping("/{id}")
    public UserDto update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return userMapper.toDto(userService.update(id, request));
    }

    @PostMapping("/{id}/change-password")
    public ResponseEntity<Void> changePassword(@PathVariable Long id,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(id, request);
        return ResponseEntity.noContent().build();
    }
}