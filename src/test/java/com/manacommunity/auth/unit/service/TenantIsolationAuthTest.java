package com.manacommunity.auth.unit.service;

import com.manacommunity.auth.kyc.entity.KycVerificationRequest;
import com.manacommunity.auth.kyc.repository.KycVerificationRequestRepository;
import com.manacommunity.auth.kyc.service.KycApiClient;
import com.manacommunity.auth.kyc.service.KycIdNumberProtector;
import com.manacommunity.auth.kyc.service.KycVerificationService;
import com.manacommunity.auth.privacy.*;
import com.manacommunity.auth.repository.RoleRepository;
import com.manacommunity.auth.service.impl.RolePermissionServiceImpl;
import com.manacommunity.auth.user.repository.FamilyMemberRepository;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.model.Community;
import com.manacommunity.common.repository.RolePermissionRepository;
import com.manacommunity.common.security.AuditService;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.repository.AppUserRepository;
import com.manacommunity.common.user.repository.UserSessionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantIsolationAuthTest {

    @Mock RoleRepository roleRepo;
    @Mock RolePermissionRepository rolePermissionRepo;
    @Mock AppUserRepository appUserRepo;
    @Mock AuditService auditService;
    @Mock KycVerificationRequestRepository kycRepo;
    @Mock KycApiClient kycApiClient;
    @Mock KycIdNumberProtector idProtector;
    @Mock DataDeletionRequestRepository deletionRepo;
    @Mock FamilyMemberRepository familyMemberRepo;
    @Mock UserSessionRepository sessionRepo;
    @Mock UserPrivacySettingsRepository privacySettingsRepo;
    @Mock PrivacyAuditService privacyAuditService;

    @Test
    void rolePermissionAndKycAndDeletionRejectCrossCommunityMutations() {
        AppUser userInComm2 = AppUser.builder()
                .id(55L)
                .community(Community.builder().id(200L).name("C2").type("APARTMENT").active(true).build())
                .build();
        when(appUserRepo.findById(55L)).thenReturn(Optional.of(userInComm2));
        RolePermissionServiceImpl permSvc = new RolePermissionServiceImpl(roleRepo, rolePermissionRepo, appUserRepo, auditService);
        assertThatThrownBy(() -> permSvc.updateUserPermissions(55L, "MEMBER", List.of("View Feed"), 100L))
                .isInstanceOf(UnauthorizedActionException.class);

        KycVerificationRequest kyc = KycVerificationRequest.builder()
                .id(77L).residentId(55L).communityId(200L).status("PENDING").build();
        when(kycRepo.findById(77L)).thenReturn(Optional.of(kyc));
        KycVerificationService kycSvc = new KycVerificationService(kycRepo, kycApiClient, idProtector, appUserRepo);
        assertThatThrownBy(() -> kycSvc.approveManualKyc(77L, 1L, 100L, false))
                .isInstanceOf(UnauthorizedActionException.class);
        assertThatThrownBy(() -> kycSvc.verifyAadhaarOtp(77L, "123456", 99L, 200L, false))
                .isInstanceOf(UnauthorizedActionException.class);

        AppUser platformAdminInSameComm = AppUser.builder()
                .id(66L)
                .role("SUPER_ADMIN")
                .community(Community.builder().id(100L).name("C1").type("APARTMENT").active(true).build())
                .build();
        when(appUserRepo.findById(66L)).thenReturn(Optional.of(platformAdminInSameComm));
        KycVerificationRequest platformAdminKyc = KycVerificationRequest.builder()
                .id(78L).residentId(66L).communityId(100L).status("PENDING").build();
        when(kycRepo.findById(78L)).thenReturn(Optional.of(platformAdminKyc));
        assertThatThrownBy(() -> kycSvc.approveManualKyc(78L, 1L, 100L, false))
                .isInstanceOf(UnauthorizedActionException.class);
        assertThatThrownBy(() -> kycSvc.rejectKyc(78L, 1L, "nope", 100L, false))
                .isInstanceOf(UnauthorizedActionException.class);

        DataDeletionRequest del = DataDeletionRequest.builder()
                .id(88L).userId(55L).communityId(200L).status(DataDeletionRequest.DeletionStatus.PENDING).build();
        when(deletionRepo.findById(88L)).thenReturn(Optional.of(del));
        DataDeletionService delSvc = new DataDeletionService(
                deletionRepo, appUserRepo, familyMemberRepo, sessionRepo, privacySettingsRepo, privacyAuditService, auditService);
        assertThatThrownBy(() -> delSvc.processDeletion(88L, 1L, "ok", 100L, false))
                .isInstanceOf(UnauthorizedActionException.class);
    }
}
