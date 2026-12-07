package com.example.review.tx;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/** Same repository against a real PostgreSQL. Skipped when Docker is not running. */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class PostgresContainerTest {

    @Container
    @ServiceConnection // wires the datasource to the container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired ClaimRepository repository;

    @Test
    void savesAndFindsByReference() {
        repository.save(new ClaimEntity("PG-1"));
        assertThat(repository.existsByReference("PG-1")).isTrue();
    }
}
