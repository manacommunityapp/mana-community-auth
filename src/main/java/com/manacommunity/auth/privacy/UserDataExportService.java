package com.manacommunity.auth.privacy;

import com.manacommunity.common.exception.ResourceNotFoundException;
import com.manacommunity.auth.privacy.dto.UserDataExportDto;
import com.manacommunity.auth.privacy.dto.UserPrivacySettingsDto;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.repository.AppUserRepository;
import com.manacommunity.auth.user.repository.FamilyMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserDataExportService {

    private final AppUserRepository userRepo;
    private final FamilyMemberRepository familyMemberRepo;
    private final UserPrivacySettingsService privacySettingsService;
    private final PrivacyAuditService privacyAuditService;

    @Transactional(readOnly = true)
    public UserDataExportDto exportUserData(Long userId) {
        AppUser user = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        UserPrivacySettingsDto privacySettings = privacySettingsService.getSettings(userId);

        // Family members
        List<UserDataExportDto.FamilyMemberExportItem> familyList = familyMemberRepo
                .findByUserIdOrderByCreatedAtAsc(userId)
                .stream().map(f -> UserDataExportDto.FamilyMemberExportItem.builder()
                        .id(f.getId())
                        .name(f.getName())
                        .relation(f.getRelation())
                        .age(f.getAge())
                        .gender(f.getGender())
                        .phone(f.getPhone())
                        .email(f.getEmail())
                        .bloodGroup(f.getBloodGroup())
                        .gothram(f.getGothram())
                        .build())
                .toList();

        // Visitor passes and marketplace orders are empty in auth domain
        List<UserDataExportDto.VisitorPassExportItem> visitorList = Collections.emptyList();
        List<UserDataExportDto.MarketplaceOrderExportItem> orderList = Collections.emptyList();

        // Audit the data export
        privacyAuditService.record(
                "EXPORT_PERSONAL_DATA",
                "USER",
                String.valueOf(userId),
                user.getCommunity() != null ? user.getCommunity().getId() : null,
                "User requested personal data export"
        );

        return UserDataExportDto.builder()
                .userId(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .gender(user.getGender())
                .dateOfBirth(user.getDateOfBirth())
                .flatNo(user.getFlatNo())
                .block(user.getBlock())
                .tower(user.getTower())
                .occupancyStatus(user.getOccupancyStatus())
                .accountCreatedAt(user.getCreatedAt())
                .privacySettings(privacySettings)
                .familyMembers(familyList)
                .visitorPasses(visitorList)
                .marketplaceOrders(orderList)
                .build();
    }
}
