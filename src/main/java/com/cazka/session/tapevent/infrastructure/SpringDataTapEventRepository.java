package com.cazka.session.tapevent.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataTapEventRepository extends JpaRepository<TapEventJpaEntity, UUID> {

    Optional<TapEventJpaEntity> findByIdempotencyKey(String idempotencyKey);

    Optional<TapEventJpaEntity> findFirstByCardUidHashAndCardIdIsNotNullOrderByCreatedAtDesc(
            String cardUidHash);

    Optional<TapEventJpaEntity> findFirstByCardIdOrderByCreatedAtDesc(UUID cardId);
}
