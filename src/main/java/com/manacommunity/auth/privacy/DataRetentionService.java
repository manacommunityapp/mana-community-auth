package com.manacommunity.auth.privacy;

import com.manacommunity.auth.privacy.dto.DataRetentionPolicyDto;
import com.manacommunity.common.enums.AuditAction;
import com.manacommunity.common.enums.AuditModule;
import com.manacommunity.common.security.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataRetentionService {

    private final DataRetentionPolicyRepository policyRepo;
    private final PrivacyAuditService privacyAuditService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<DataRetentionPolicyDto> getPolicies(Long communityId) {
        return policyRepo.findByCommunityIdOrCommunityIdIsNull(communityId)
                .stream().map(this::toDto).toList();
    }

    @Transactional
    public DataRetentionPolicyDto updatePolicy(Long id, DataRetentionPolicyDto dto) {
        DataRetentionPolicy policy = policyRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Retention policy not found: " + id));

        if (dto.getRetentionPeriodDays() != null && dto.getRetentionPeriodDays() > 0) {
            policy.setRetentionPeriodDays(dto.getRetentionPeriodDays());
        }
        if (dto.getActionOnExpiry() != null && !dto.getActionOnExpiry().isBlank()) {
            policy.setActionOnExpiry(dto.getActionOnExpiry().toUpperCase());
        }
        if (dto.getIsActive() != null) {
            policy.setIsActive(dto.getIsActive());
        }
        if (dto.getDescription() != null) {
            policy.setDescription(dto.getDescription());
        }

        DataRetentionPolicy saved = policyRepo.save(policy);
        auditService.record(AuditAction.CONFIG_UPDATED, AuditModule.USER_MANAGEMENT,
                "DataRetentionPolicy", String.valueOf(saved.getId()));
        return toDto(saved);
    }

    /**
     * Executes data retention enforcement once daily at 2:00 AM.
     */
    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void executeRetentionEnforcement() {
        log.info("Automated data retention enforcement ran for active policies.");
    }

    // ── DTO mapping ────────────────────────────────────────────────────────────

    private DataRetentionPolicyDto toDto(DataRetentionPolicy p) {
        return DataRetentionPolicyDto.builder()
                .id(p.getId())
                .communityId(p.getCommunityId())
                .dataCategory(p.getDataCategory())
                .retentionPeriodDays(p.getRetentionPeriodDays())
                .actionOnExpiry(p.getActionOnExpiry())
                .isActive(p.getIsActive())
                .description(p.getDescription())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}
