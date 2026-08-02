package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.BootcampValidationItem;
import com.example.resilient_api.domain.model.UserBootcamp;
import com.example.resilient_api.domain.model.User;
import com.example.resilient_api.domain.spi.BootcampValidatorGateway;
import com.example.resilient_api.domain.spi.ReportRegistrationGateway;
import com.example.resilient_api.domain.spi.UserBootcampPersistencePort;
import com.example.resilient_api.domain.spi.UserPersistencePort;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.core.publisher.Flux;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class BootcampEnrollmentUseCase {

    private static final Logger log = LoggerFactory.getLogger(BootcampEnrollmentUseCase.class);

    private static final int MAX_BOOTCAMPS = 5;

    private final UserPersistencePort userPersistencePort;
    private final UserBootcampPersistencePort userBootcampPersistencePort;
    private final BootcampValidatorGateway bootcampValidatorGateway;
    private final ReportRegistrationGateway reportRegistrationGateway;

    public BootcampEnrollmentUseCase(UserPersistencePort userPersistencePort,
                                      UserBootcampPersistencePort userBootcampPersistencePort,
                                      BootcampValidatorGateway bootcampValidatorGateway,
                                      ReportRegistrationGateway reportRegistrationGateway) {
        this.userPersistencePort = userPersistencePort;
        this.userBootcampPersistencePort = userBootcampPersistencePort;
        this.bootcampValidatorGateway = bootcampValidatorGateway;
        this.reportRegistrationGateway = reportRegistrationGateway;
    }

    public Mono<Void> enrollBootcamps(Long userId, List<Long> bootcampIds, String messageId) {
        List<Long> normalizedBootcampIds = normalizeBootcampIds(bootcampIds);

        if (normalizedBootcampIds.isEmpty()) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_BOOTCAMP_REQUEST));
        }

        if (normalizedBootcampIds.size() > MAX_BOOTCAMPS) {
            return Mono.error(new BusinessException(TechnicalMessage.MAX_BOOTCAMPS_EXCEEDED));
        }

        return userPersistencePort.existsById(userId)
                .flatMap(exists -> exists ? Mono.just(Boolean.TRUE)
                        : Mono.error(new BusinessException(TechnicalMessage.USER_NOT_FOUND)))
            .then(Mono.defer(() -> validateRequestedBootcamps(normalizedBootcampIds, messageId)))
                .flatMap(requestedBootcamps -> validateCapacityAndOverlap(userId, requestedBootcamps, messageId)
                        .thenReturn(requestedBootcamps))
                .flatMap(requestedBootcamps -> saveEnrollments(userId, requestedBootcamps)
                    .doOnSuccess(savedEnrollments -> sendReportsAsync(userId, requestedBootcamps)))
                .then();
    }

    private List<Long> normalizeBootcampIds(List<Long> bootcampIds) {
        if (bootcampIds == null) {
            return List.of();
        }

        return bootcampIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    private Mono<List<BootcampValidationItem>> validateRequestedBootcamps(List<Long> requestedBootcampIds,
                                                                           String messageId) {
        return bootcampValidatorGateway.validateBootcamps(requestedBootcampIds, messageId)
                .flatMap(validBootcamps -> {
                    if (validBootcamps == null || validBootcamps.size() != requestedBootcampIds.size()) {
                        return Mono.error(new BusinessException(TechnicalMessage.BOOTCAMP_NOT_FOUND));
                    }

                    Set<Long> validIds = validBootcamps.stream()
                            .map(BootcampValidationItem::id)
                            .collect(Collectors.toSet());

                    boolean missingRequestedBootcamp = requestedBootcampIds.stream()
                            .anyMatch(bootcampId -> !validIds.contains(bootcampId));

                    if (missingRequestedBootcamp) {
                        return Mono.error(new BusinessException(TechnicalMessage.BOOTCAMP_NOT_FOUND));
                    }

                    if (hasInvalidBootcampData(validBootcamps)) {
                        return Mono.error(new BusinessException(TechnicalMessage.INVALID_BOOTCAMP_REQUEST));
                    }

                    return Mono.just(validBootcamps);
                });
    }

    private Mono<Void> validateCapacityAndOverlap(Long userId,
                                                  List<BootcampValidationItem> requestedBootcamps,
                                                  String messageId) {
        return userBootcampPersistencePort.countByUserId(userId)
                .flatMap(currentEnrollments -> validateCurrentCapacity(currentEnrollments, requestedBootcamps.size()))
            .then(Mono.defer(() -> userBootcampPersistencePort.findByUserId(userId)
                .map(UserBootcamp::bootcampId)
                .collectList()))
                .flatMap(existingBootcampIds -> existingBootcampIds.isEmpty()
                        ? Mono.empty()
                        : bootcampValidatorGateway.validateBootcamps(existingBootcampIds, messageId)
                        .flatMap(existingBootcamps -> {
                            if (hasInvalidBootcampData(existingBootcamps)) {
                                return Mono.error(new BusinessException(TechnicalMessage.INVALID_BOOTCAMP_REQUEST));
                            }

                            if (hasOverlap(existingBootcamps, requestedBootcamps)) {
                                return Mono.error(new BusinessException(TechnicalMessage.BOOTCAMP_OVERLAP));
                            }

                            return Mono.empty();
                        }));
    }

    private Mono<Long> validateCurrentCapacity(Long currentEnrollments, int requestedEnrollments) {
        if (currentEnrollments + requestedEnrollments > MAX_BOOTCAMPS) {
            return Mono.error(new BusinessException(TechnicalMessage.MAX_BOOTCAMPS_EXCEEDED));
        }

        return Mono.just(currentEnrollments);
    }

    private boolean hasInvalidBootcampData(List<BootcampValidationItem> bootcamps) {
        return bootcamps.stream().anyMatch(bootcamp -> bootcamp.releaseDate() == null
                || bootcamp.duration() == null
                || bootcamp.duration() <= 0);
    }

    private boolean hasOverlap(List<BootcampValidationItem> existingBootcamps,
                               List<BootcampValidationItem> requestedBootcamps) {
        List<BootcampValidationItem> allBootcamps = new ArrayList<>(existingBootcamps);
        allBootcamps.addAll(requestedBootcamps);

        for (int i = 0; i < allBootcamps.size(); i++) {
            for (int j = i + 1; j < allBootcamps.size(); j++) {
                if (overlaps(allBootcamps.get(i), allBootcamps.get(j))) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean overlaps(BootcampValidationItem first, BootcampValidationItem second) {
        LocalDate firstStart = first.releaseDate();
        LocalDate secondStart = second.releaseDate();

        LocalDate firstEnd = firstStart.plusDays(first.duration() - 1L);
        LocalDate secondEnd = secondStart.plusDays(second.duration() - 1L);

        return !firstStart.isAfter(secondEnd) && !secondStart.isAfter(firstEnd);
    }

    private Mono<List<UserBootcamp>> saveEnrollments(Long userId, List<BootcampValidationItem> requestedBootcamps) {
        List<UserBootcamp> userBootcamps = requestedBootcamps.stream()
                .map(bootcamp -> new UserBootcamp(null, userId, bootcamp.id(), LocalDateTime.now(ZoneOffset.UTC)))
                .collect(Collectors.toList());

        return userBootcampPersistencePort.saveAll(userBootcamps)
                .collectList();
    }

        private void sendReportsAsync(Long userId, List<BootcampValidationItem> bootcamps) {
            userPersistencePort.findById(userId)
                .flatMap(user -> Flux.fromIterable(bootcamps)
                    .flatMap(bootcamp -> reportRegistrationGateway.sendRegistrationReport(
                        bootcamp.id(),
                        user.name(),
                        user.email()))
                    .then())
                .doOnError(error -> log.error("Error enviando reporte de inscripción para userId {}", userId, error))
                .onErrorResume(error -> Mono.empty())
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe();
        }
}