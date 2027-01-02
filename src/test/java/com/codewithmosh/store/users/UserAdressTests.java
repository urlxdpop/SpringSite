package com.codewithmosh.store.user;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import com.codewithmosh.store.auth.IntegrationTest;
import com.codewithmosh.store.entities.Address;
import com.codewithmosh.store.entities.User;
import com.codewithmosh.store.repositories.UserRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@IntegrationTest
class UserAddressTests {
    @Autowired
    UserRepository userRepository;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    TransactionTemplate tx;

    @Test
    void removedAddressIsDeletedNotOrphaned() {
        Long[] ids = tx.execute(s -> {
            var user = User.builder().name("A").email("a-" + UUID.randomUUID() + "@test.local")
                    .password("x").build();
            user.addAddress(Address.builder().street("s").city("c").zip("1").state("st").build());
            userRepository.save(user);
            return new Long[] { user.getId(), user.getAddresses().get(0).getId() };
        });
        assertEquals(1, count(ids[1]));

        tx.executeWithoutResult(s -> {
            var user = userRepository.findById(ids[0]).orElseThrow();
            user.removeAddress(user.getAddresses().get(0));
        });
        assertEquals(0, count(ids[1]));
    }

    @Test
    void databaseRejectsAddressWithoutUser() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
                "INSERT INTO addresses (street, city, zip, state, user_id) VALUES ('s','c','1','st', NULL)"));
    }

    private long count(Long addressId) {
        return jdbc.queryForObject("SELECT count(*) FROM addresses WHERE id = ?", Long.class, addressId);
    }
}