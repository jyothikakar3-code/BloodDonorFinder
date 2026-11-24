package com.example.blooddonorfinder;

import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.repository.UserRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs only when explicitly enabled against a real, disposable MySQL database. */
@SpringBootTest
@ActiveProfiles("mysql-integration")
@Transactional
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_INTEGRATION", matches = "true")
class MySqlIntegrationTests {
    @Autowired private Flyway flyway;
    @Autowired private UserRepository users;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void realMySqlAppliesMigrationsAndPersistsAuthenticatedAccountData() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("3");
        String email = "mysql-integration-" + UUID.randomUUID() + "@example.test";
        User saved = users.saveAndFlush(new User("MySQL Integration", email, null,
            passwordEncoder.encode("integration-password-123"), UserRole.USER));
        User loaded = users.findById(saved.getId()).orElseThrow();
        assertThat(passwordEncoder.matches("integration-password-123", loaded.getPasswordHash())).isTrue();
        assertThat(loaded.isActive()).isTrue();
    }
}
