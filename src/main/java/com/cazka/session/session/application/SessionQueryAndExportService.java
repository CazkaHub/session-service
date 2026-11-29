package com.cazka.session.session.application;

import com.cazka.session.common.error.SessionException;
import com.cazka.session.common.util.CsvSanitizer;
import com.cazka.session.common.util.UidHashMasker;
import com.cazka.session.config.SessionProperties;
import com.cazka.session.session.domain.SessionStatus;
import com.cazka.session.session.infrastructure.ChargingSessionJpaEntity;
import com.cazka.session.session.infrastructure.SpringDataChargingSessionRepository;
import com.cazka.session.tapevent.infrastructure.SpringDataTapEventRepository;
import com.cazka.session.tapevent.infrastructure.TapEventJpaEntity;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionQueryAndExportService {

    private static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Jakarta");

    private final SpringDataChargingSessionRepository sessionRepository;
    private final SpringDataTapEventRepository tapEventRepository;
    private final SessionProperties properties;

    public SessionQueryAndExportService(
            SpringDataChargingSessionRepository sessionRepository,
            SpringDataTapEventRepository tapEventRepository,
            SessionProperties properties) {
        this.sessionRepository = sessionRepository;
        this.tapEventRepository = tapEventRepository;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public Page<ChargingSessionJpaEntity> listSessions(
            LocalDate startDate,
            LocalDate endDate,
            UUID stationId,
            UUID cardId,
            String statusParam,
            Integer page,
            Integer limit) {
        validateDateRange(startDate, endDate, false);
        int resolvedPage = page != null ? page : 1;
        int resolvedLimit = limit != null ? limit : properties.getSession().getDefaultPageSize();
        int maxPageSize = properties.getSession().getMaxPageSize();
        if (resolvedPage < 1 || resolvedLimit < 1 || resolvedLimit > maxPageSize) {
            throw new SessionException(
                    "ERR_INVALID_PAGINATION",
                    "Parameter page minimal 1 dan limit antara 1 sampai " + maxPageSize,
                    HttpStatus.BAD_REQUEST);
        }

        SessionStatus statusFilter = parseStatus(statusParam);
        Specification<ChargingSessionJpaEntity> spec =
                buildSpec(startDate, endDate, stationId, cardId, statusFilter);
        PageRequest pageable =
                PageRequest.of(
                        resolvedPage - 1, resolvedLimit, Sort.by(Sort.Direction.DESC, "startTime"));
        return sessionRepository.findAll(spec, pageable);
    }

    @Transactional(readOnly = true)
    public String exportCsv(
            LocalDate startDate,
            LocalDate endDate,
            UUID stationId,
            UUID cardId,
            String statusParam) {
        validateDateRange(startDate, endDate, true);
        SessionStatus statusFilter = parseStatus(statusParam);
        Specification<ChargingSessionJpaEntity> spec =
                buildSpec(startDate, endDate, stationId, cardId, statusFilter);
        List<ChargingSessionJpaEntity> sessions =
                sessionRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "startTime"));

        StringBuilder sb = new StringBuilder();
        sb.append(
                "sessionId,status,stationId,lockerId,deviceId,cardId,cardUidHashMasked,startTime,rentalStartedAt,endTime,durationSeconds,totalEnergyWh,baseCostRp,rentalCostRp,energyCostRp,totalCostRp,estimatedPlnCostRp\n");
        for (ChargingSessionJpaEntity s : sessions) {
            String maskedHash = resolveMaskedCardHash(s.getCardId());
            sb.append(CsvSanitizer.escape(s.getId()))
                    .append(',')
                    .append(CsvSanitizer.escape(s.getStatus()))
                    .append(',')
                    .append(CsvSanitizer.escape(s.getStationId()))
                    .append(',')
                    .append(CsvSanitizer.escape(s.getLockerId()))
                    .append(',')
                    .append(CsvSanitizer.escape(s.getDeviceId()))
                    .append(',')
                    .append(CsvSanitizer.escape(s.getCardId()))
                    .append(',')
                    .append(CsvSanitizer.escape(maskedHash))
                    .append(',')
                    .append(CsvSanitizer.escape(s.getStartTime()))
                    .append(',')
                    .append(CsvSanitizer.escape(s.getRentalStartedAt()))
                    .append(',')
                    .append(CsvSanitizer.escape(s.getEndTime()))
                    .append(',')
                    .append(s.getDurationSeconds())
                    .append(',')
                    .append(CsvSanitizer.escape(s.getTotalEnergyWh()))
                    .append(',')
                    .append(s.getBaseCostRp())
                    .append(',')
                    .append(s.getRentalCostRp())
                    .append(',')
                    .append(s.getEnergyCostRp())
                    .append(',')
                    .append(s.getTotalCostRp())
                    .append(',')
                    .append(s.getEstimatedPlnCostRp())
                    .append('\n');
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public ChargingSessionJpaEntity getSessionById(UUID sessionId) {
        return sessionRepository
                .findById(sessionId)
                .orElseThrow(() ->
                        new SessionException(
                                "ERR_SESSION_NOT_FOUND",
                                "Sesi tidak ditemukan",
                                HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public String resolveMaskedCardHash(UUID cardId) {
        return tapEventRepository
                .findFirstByCardIdOrderByCreatedAtDesc(cardId)
                .map(TapEventJpaEntity::getCardUidHash)
                .map(UidHashMasker::mask)
                .orElse(null);
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate, boolean checkExportMax) {
        if (startDate != null && endDate != null) {
            if (startDate.isAfter(endDate)) {
                throw new SessionException(
                        "ERR_INVALID_DATE_RANGE",
                        "startDate tidak boleh lebih besar dari endDate",
                        HttpStatus.BAD_REQUEST);
            }
            if (checkExportMax) {
                long days = ChronoUnit.DAYS.between(startDate, endDate);
                int maxDays = properties.getSession().getMaxExportRangeDays();
                if (days > maxDays) {
                    throw new SessionException(
                            "ERR_EXPORT_RANGE_TOO_LARGE",
                            "Rentang export maksimal " + maxDays + " hari",
                            HttpStatus.BAD_REQUEST);
                }
            }
        }
    }

    private SessionStatus parseStatus(String statusParam) {
        if (statusParam == null || statusParam.isBlank()) {
            return null;
        }
        try {
            return SessionStatus.valueOf(statusParam.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new SessionException(
                    "ERR_INVALID_REQUEST", "Status sesi tidak valid", HttpStatus.BAD_REQUEST);
        }
    }

    private Specification<ChargingSessionJpaEntity> buildSpec(
            LocalDate startDate,
            LocalDate endDate,
            UUID stationId,
            UUID cardId,
            SessionStatus statusFilter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (startDate != null) {
                Instant from = startDate.atStartOfDay(DISPLAY_ZONE).toInstant();
                predicates.add(cb.greaterThanOrEqualTo(root.get("startTime"), from));
            }
            if (endDate != null) {
                Instant toExclusive = endDate.plusDays(1).atStartOfDay(DISPLAY_ZONE).toInstant();
                predicates.add(cb.lessThan(root.get("startTime"), toExclusive));
            }
            if (stationId != null) {
                predicates.add(cb.equal(root.get("stationId"), stationId));
            }
            if (cardId != null) {
                predicates.add(cb.equal(root.get("cardId"), cardId));
            }
            if (statusFilter != null) {
                predicates.add(cb.equal(root.get("status"), statusFilter));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
