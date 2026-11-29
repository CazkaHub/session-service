package com.cazka.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cazka.session.session.domain.SessionStatus;
import com.cazka.session.session.infrastructure.ChargingSessionJpaEntity;
import com.cazka.session.session.infrastructure.SpringDataChargingSessionRepository;
import com.cazka.session.support.TestJwtSupport;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
class SessionPostgresTestcontainersTest {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:18-alpine")
                    .withDatabaseName("cazka")
                    .withUsername("cazka_test")
                    .withPassword("cazka_test");

    @Autowired private SpringDataChargingSessionRepository sessionRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add(
                "spring.sql.init.schema-locations",
                () -> "classpath:db/manual/001__create_session_tables.sql");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("cazka.security.jwt.public-key", TestJwtSupport::publicKeyPem);
    }

    @Test
    void manualSqlEnforcesPartialUniqueIndexOneActivePerCardAndLocker() {
        Instant now = Instant.now();
        UUID cardId = UUID.randomUUID();
        UUID lockerId = UUID.randomUUID();
        UUID stationId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID tariffId = UUID.randomUUID();

        sessionRepository.saveAndFlush(
                new ChargingSessionJpaEntity(
                        UUID.randomUUID(),
                        cardId,
                        stationId,
                        lockerId,
                        deviceId,
                        tariffId,
                        SessionStatus.ACTIVE,
                        now,
                        now,
                        now));

        assertThatThrownBy(() ->
                        sessionRepository.saveAndFlush(
                                new ChargingSessionJpaEntity(
                                        UUID.randomUUID(),
                                        cardId,
                                        stationId,
                                        UUID.randomUUID(),
                                        deviceId,
                                        tariffId,
                                        SessionStatus.ACTIVE,
                                        now,
                                        now,
                                        now)))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(sessionRepository.findByCardIdAndStatus(cardId, SessionStatus.ACTIVE))
                .isPresent();
    }
}
