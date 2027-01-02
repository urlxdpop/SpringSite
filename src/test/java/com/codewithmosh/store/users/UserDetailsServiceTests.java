package com.codewithmosh.store;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.codewithmosh.store.entities.Role;
import com.codewithmosh.store.entities.User;
import com.codewithmosh.store.repositories.UserRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@IntegrationTest
class UserDetailsServiceTests {
    @Autowired UserDetailsService service;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder encoder;

    private String save(boolean enabled, Role role) {
        String email = "ud-" + UUID.randomUUID() + "@test.local";
        userRepository.save(User.builder().name("T").email(email)
                .password(encoder.encode("Passw0rd!x")).role(role).enabled(enabled).build());
        return email;
    }
    
    @Test
    void loadsByEmailIgnoringCaseAndSpaces() {
        String email = save(true, Role.USER);
        var details = service.loadUserByUsername("  " + email.toUpperCase() + " ");
        assertEquals(email, details.getUsername());
    }

    @Test
    void exposesRoleAsAuthority() {
        var details = service.loadUserByUsername(save(true, Role.ADMIN));
        assertTrue(details.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void disabledUserIsReportedDisabled() {
        assertFalse(service.loadUserByUsername(save(false, Role.USER)).isEnabled());
    }

    @Test
    void unknownEmailThrows() {
        assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserByUsername("nobody-" + UUID.randomUUID() + "@test.local"));
    }

    @Test
    void principalToStringDoesNotLeakHash() {
        var details = service.loadUserByUsername(save(true, Role.USER));
        assertFalse(details.toString().contains("$2"));
    }
}
