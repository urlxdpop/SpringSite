package com.codewithmosh.store.controllers;

import java.util.Locale;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.codewithmosh.store.DTOs.LoginRequest;
import com.codewithmosh.store.DTOs.MeDto;
import com.codewithmosh.store.mappers.UserMapper;
import com.codewithmosh.store.security.AppUserPrincipal;
import com.codewithmosh.store.services.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final SessionAuthenticationStrategy sessionStrategy;
    private final SecurityContextRepository contextRepository;
    private final UserService userService;
    private final UserMapper userMapper;
    private final SecurityContextHolderStrategy holder = SecurityContextHolder.getContextHolderStrategy();

    @PostMapping("/auth/login")
    public MeDto login(@Valid @RequestBody LoginRequest req,
                       HttpServletRequest request, HttpServletResponse response) {
        var token = UsernamePasswordAuthenticationToken.unauthenticated(
                req.email().trim().toLowerCase(Locale.ROOT), req.password());
        Authentication auth = authenticationManager.authenticate(token);

        sessionStrategy.onAuthentication(auth, request, response);
        SecurityContext context = holder.createEmptyContext();
        context.setAuthentication(auth);
        holder.setContext(context);
        contextRepository.saveContext(context, request, response);

        return userMapper.toMeDto(userService.getById(((AppUserPrincipal) auth.getPrincipal()).getId()));
    }

    @GetMapping("/me")
    public MeDto me(@AuthenticationPrincipal AppUserPrincipal principal) {
        return userMapper.toMeDto(userService.getById(principal.getId()));
    }
}