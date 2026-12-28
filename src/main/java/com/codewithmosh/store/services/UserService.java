package com.codewithmosh.store.services;

import java.util.Locale;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.codewithmosh.store.DTOs.ChangePasswordRequest;
import com.codewithmosh.store.DTOs.RegisterUserRequest;
import com.codewithmosh.store.DTOs.UpdateUserRequest;
import com.codewithmosh.store.entities.User;
import com.codewithmosh.store.exceptions.EmailAlreadyExistsException;
import com.codewithmosh.store.exceptions.InvalidPasswordException;
import com.codewithmosh.store.exceptions.NotFoundException;
import com.codewithmosh.store.mappers.UserMapper;
import com.codewithmosh.store.repositories.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {
    private static final Set<String> SORTABLE = Set.of("id", "name", "email");

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional(readOnly = true)
    public Page<User> getAll(Pageable pageable) {
        boolean allowed = pageable.getSort().stream().allMatch(o -> SORTABLE.contains(o.getProperty()));
        var safe = allowed ? pageable
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("id"));
        return userRepository.findAll(safe);
    }

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("User " + id));
    }

    @Transactional
    public User register(RegisterUserRequest req) {
        var email = normalize(req.email());
        if (userRepository.existsByEmail(email)) throw new EmailAlreadyExistsException();
        var user = userMapper.toEntity(req);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(req.password()));
        return userRepository.save(user);
    }

    @Transactional
    public User update(Long id, UpdateUserRequest req) {
        var user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("User " + id));
        var email = normalize(req.email());
        if (!email.equals(user.getEmail()) && userRepository.existsByEmail(email))
            throw new EmailAlreadyExistsException();
        userMapper.update(req, user);
        user.setEmail(email);
        return user;
    }

    @Transactional
    public void changePassword(Long id, ChangePasswordRequest req) {
        var user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("User " + id));
        if (!passwordEncoder.matches(req.oldPassword(), user.getPassword()))
            throw new InvalidPasswordException();
        user.setPassword(passwordEncoder.encode(req.newPassword()));
    }
}
