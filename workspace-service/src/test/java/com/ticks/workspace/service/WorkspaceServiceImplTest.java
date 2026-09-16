package com.ticks.workspace.service;

import com.ticks.workspace.dto.request.WorkspaceRequestDto;
import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;
import com.ticks.workspace.dto.response.WorkspaceInviteResponseDto;
import com.ticks.workspace.dto.response.WorkspaceMemberResponseDto;
import com.ticks.workspace.dto.response.WorkspaceMemberRoleResponseDto;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.entity.RoleEntity;
import com.ticks.workspace.entity.WorkspaceEntity;
import com.ticks.workspace.entity.WorkspaceMemberEntity;
import com.ticks.workspace.enums.WorkspaceRole;
import com.ticks.workspace.exception.ConflictException;
import com.ticks.workspace.exception.ForbiddenException;
import com.ticks.workspace.exception.NotFoundException;
import com.ticks.workspace.gateway.authservice.AuthServiceClient;
import com.ticks.workspace.gateway.authservice.dto.response.UserResponse;
import com.ticks.workspace.mapper.WorkspaceMapper;
import com.ticks.workspace.repository.RoleRepository;
import com.ticks.workspace.repository.WorkspaceMemberRepository;
import com.ticks.workspace.repository.WorkspaceRepository;
import com.ticks.workspace.service.impl.WorkspaceServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkspaceServiceImplTest {

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMapper workspaceMapper;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    @Mock
    private WorkspaceEventPublisher workspaceEventPublisher;

    @Mock
    private AuthServiceClient authServiceClient;

    @Mock
    private DefaultChannelProvisioner defaultChannelProvisioner;

    private WorkspaceServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new WorkspaceServiceImpl(
                workspaceRepository, workspaceMapper, roleRepository,
                workspaceMemberRepository, workspaceEventPublisher, authServiceClient, defaultChannelProvisioner
        );
    }

    @Test
    void createSavesWorkspaceAndReturnsResponse() {
        UUID userId = UUID.randomUUID();
        WorkspaceRequestDto request = new WorkspaceRequestDto("My Team", "icon.png");
        String slug = "my-team";
        RoleEntity ownerRole = new RoleEntity(UUID.randomUUID(), "OWNER", "Owner role", false);
        WorkspaceEntity workspace = new WorkspaceEntity("My Team", slug, "icon.png", "INV123", userId);
        WorkspaceEntity saved = new WorkspaceEntity("My Team", slug, "icon.png", "INV123", userId);
        WorkspaceResponseDto expected = new WorkspaceResponseDto(
                UUID.randomUUID(), "My Team", slug, "icon.png", "INV123",
                userId, userId, 1, LocalDateTime.now(), LocalDateTime.now()
        );

        when(workspaceRepository.existsBySlugAndCreatedBy(slug, userId)).thenReturn(false);
        when(roleRepository.findByNameIgnoreCase(WorkspaceRole.OWNER.name())).thenReturn(Optional.of(ownerRole));
        when(workspaceRepository.save(any(WorkspaceEntity.class))).thenReturn(saved);
        when(workspaceMemberRepository.countByWorkspaceIdAndIsActiveTrue(saved.getId())).thenReturn(1L);
        when(workspaceMapper.toResponse(saved, 1)).thenReturn(expected);

        WorkspaceResponseDto result = service.create(request, userId);

        assertThat(result).isSameAs(expected);
        verify(defaultChannelProvisioner).request(saved.getId(), userId);
        verify(workspaceEventPublisher).publishMemberJoined(expected, userId, userId);
    }

    @Test
    void createThrowsWhenSlugAlreadyExists() {
        UUID userId = UUID.randomUUID();
        WorkspaceRequestDto request = new WorkspaceRequestDto("My Team", null);

        when(workspaceRepository.existsBySlugAndCreatedBy("my-team", userId)).thenReturn(true);

        assertThatThrownBy(() -> service.create(request, userId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("error.workspace.already_exists");
    }

    @Test
    void findAllByUserReturnsMappedList() {
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(UUID.randomUUID(), userId);
        WorkspaceResponseDto dto = new WorkspaceResponseDto(
                workspace.getId(), "Team", "team", null, "CODE", userId, userId, 1, null, null
        );

        when(workspaceRepository.findAllActiveByUser(userId)).thenReturn(List.of(workspace));
        when(workspaceMemberRepository.countByWorkspaceIdAndIsActiveTrue(workspace.getId())).thenReturn(1L);
        when(workspaceMapper.toResponse(workspace, 1)).thenReturn(dto);

        List<WorkspaceResponseDto> result = service.findAllByUser(userId);

        assertThat(result).containsExactly(dto);
    }

    @Test
    void findByIdReturnsResponseWhenUserIsMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);
        WorkspaceResponseDto expected = new WorkspaceResponseDto(
                workspaceId, "Team", "team", null, "CODE", userId, userId, 1, null, null
        );

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.countByWorkspaceIdAndIsActiveTrue(workspaceId)).thenReturn(1L);
        when(workspaceMapper.toResponse(workspace, 1)).thenReturn(expected);

        WorkspaceResponseDto result = service.findById(workspaceId, userId);

        assertThat(result).isSameAs(expected);
    }

    @Test
    void findByIdThrowsWhenWorkspaceNotFound() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(workspaceId, userId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("error.workspace.not_found");
    }

    @Test
    void findByIdThrowsWhenUserNotMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, ownerId);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, userId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(workspaceId, userId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.workspace.access_denied");
    }

    @Test
    void updateAppliesNameChangeAndReturnsResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceUpdateRequestDto request = new WorkspaceUpdateRequestDto("New Name", null);
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);
        WorkspaceResponseDto expected = new WorkspaceResponseDto(
                workspaceId, "New Name", "new-name", null, "CODE", userId, userId, 1, null, null
        );

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceRepository.existsBySlugAndCreatedBy("new-name", userId)).thenReturn(false);
        when(workspaceRepository.save(workspace)).thenReturn(workspace);
        when(workspaceMemberRepository.countByWorkspaceIdAndIsActiveTrue(workspaceId)).thenReturn(1L);
        when(workspaceMapper.toResponse(workspace, 1)).thenReturn(expected);

        WorkspaceResponseDto result = service.update(workspaceId, request, userId);

        assertThat(result).isSameAs(expected);
        assertThat(workspace.getName()).isEqualTo("New Name");
    }

    @Test
    void updateThrowsWhenUserNotCreator() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceUpdateRequestDto request = new WorkspaceUpdateRequestDto("New Name", null);
        WorkspaceEntity workspace = workspaceWithId(workspaceId, creatorId);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));

        assertThatThrownBy(() -> service.update(workspaceId, request, userId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.workspace.edit_forbidden");
    }

    @Test
    void updateThrowsWhenNewNameSlugAlreadyExists() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceUpdateRequestDto request = new WorkspaceUpdateRequestDto("New Name", null);
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceRepository.existsBySlugAndCreatedBy("new-name", userId)).thenReturn(true);

        assertThatThrownBy(() -> service.update(workspaceId, request, userId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("error.workspace.already_exists");
    }

    @Test
    void deleteSoftDeletesWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));

        service.delete(workspaceId, userId);

        assertThat(workspace.isDeleted()).isTrue();
        verify(workspaceRepository).save(workspace);
    }

    @Test
    void deleteThrowsWhenUserNotCreator() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, creatorId);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));

        assertThatThrownBy(() -> service.delete(workspaceId, userId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.workspace.delete_forbidden");
    }

    @Test
    void getMemberRoleReturnsOwnerWhenUserIsCreator() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));

        WorkspaceMemberRoleResponseDto result = service.getMemberRole(workspaceId, userId);

        assertThat(result.role()).isEqualTo("OWNER");
    }

    @Test
    void getMemberRoleReturnsRoleWhenUserIsMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, ownerId);
        RoleEntity role = new RoleEntity(UUID.randomUUID(), "MEMBER", "Member role", true);
        WorkspaceMemberEntity member = memberEntity(workspace, userId, role);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, userId))
                .thenReturn(Optional.of(member));

        WorkspaceMemberRoleResponseDto result = service.getMemberRole(workspaceId, userId);

        assertThat(result.role()).isEqualTo("MEMBER");
    }

    @Test
    void getMemberRoleThrows403WhenUserIsNotMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, ownerId);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, userId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMemberRole(workspaceId, userId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.workspace.access_denied");
    }

    @Test
    void getMemberRoleThrows404WhenWorkspaceNotFound() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMemberRole(workspaceId, userId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("error.workspace.not_found");
    }

    @Test
    void findByInviteCodeReturnsWorkspaceInfo() {
        String code = "ABC123";
        WorkspaceEntity workspace = workspaceWithId(UUID.randomUUID(), UUID.randomUUID());

        when(workspaceRepository.findActiveByInviteCode(code)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.countByWorkspaceIdAndIsActiveTrue(workspace.getId())).thenReturn(3L);

        WorkspaceInviteResponseDto result = service.findByInviteCode(code);

        assertThat(result.id()).isEqualTo(workspace.getId());
        assertThat(result.name()).isEqualTo(workspace.getName());
        assertThat(result.memberCount()).isEqualTo(3);
    }

    @Test
    void findByInviteCodeThrowsWhenCodeNotFound() {
        String code = "INVALID";

        when(workspaceRepository.findActiveByInviteCode(code)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByInviteCode(code))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("error.workspace.invite_not_found");
    }

    @Test
    void joinWorkspaceCreatesMembershipAndReturnsResponse() {
        String code = "ABC123";
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, UUID.randomUUID());
        RoleEntity memberRole = new RoleEntity(UUID.randomUUID(), "MEMBER", "Member role", true);
        WorkspaceEntity saved = workspaceWithId(workspaceId, UUID.randomUUID());
        WorkspaceResponseDto expected = new WorkspaceResponseDto(
                workspaceId, "Team", "team", null, code, UUID.randomUUID(), UUID.randomUUID(), 2, null, null
        );

        when(workspaceRepository.findActiveByInviteCode(code)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, userId))
                .thenReturn(Optional.empty());
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId))
                .thenReturn(Optional.empty());
        when(roleRepository.findByNameIgnoreCase(WorkspaceRole.MEMBER.name())).thenReturn(Optional.of(memberRole));
        when(workspaceRepository.save(any(WorkspaceEntity.class))).thenReturn(saved);
        when(workspaceMemberRepository.countByWorkspaceIdAndIsActiveTrue(saved.getId())).thenReturn(2L);
        when(workspaceMapper.toResponse(saved, 2)).thenReturn(expected);

        WorkspaceResponseDto result = service.joinWorkspace(code, userId);

        assertThat(result).isSameAs(expected);
    }

    @Test
    void joinWorkspaceThrowsWhenAlreadyMember() {
        String code = "ABC123";
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, UUID.randomUUID());

        when(workspaceRepository.findActiveByInviteCode(code)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, userId))
                .thenReturn(Optional.of(memberEntity(workspace, userId, new RoleEntity())));

        assertThatThrownBy(() -> service.joinWorkspace(code, userId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("error.workspace.already_member");
    }

    @Test
    void joinWorkspaceThrowsWhenMemberWasRemoved() {
        String code = "ABC123";
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, UUID.randomUUID());
        WorkspaceMemberEntity inactiveMember = memberEntity(workspace, userId, new RoleEntity());
        inactiveMember.deactivate();

        when(workspaceRepository.findActiveByInviteCode(code)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, userId))
                .thenReturn(Optional.empty());
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId))
                .thenReturn(Optional.of(inactiveMember));

        assertThatThrownBy(() -> service.joinWorkspace(code, userId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("error.workspace.member_was_removed");
    }

    @Test
    void regenerateInviteCodeChangesCodeAndReturnsIt() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceRepository.existsByInviteCode(any())).thenReturn(false);

        String result = service.regenerateInviteCode(workspaceId, userId);

        assertThat(result).isNotBlank();
        assertThat(result).hasSize(8);
        verify(workspaceRepository).save(workspace);
    }

    @Test
    void regenerateInviteCodeThrowsWhenUserNotAdminOrOwner() {
        UUID workspaceId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, ownerId);
        RoleEntity memberRole = new RoleEntity(UUID.randomUUID(), "MEMBER", "Member role", true);
        WorkspaceMemberEntity member = memberEntity(workspace, userId, memberRole);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, userId))
                .thenReturn(Optional.of(member));

        assertThatThrownBy(() -> service.regenerateInviteCode(workspaceId, userId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.workspace.insufficient_role");
    }

    @Test
    void findMembersReturnsListWithUserData() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID memberUserId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);
        RoleEntity role = new RoleEntity(UUID.randomUUID(), "MEMBER", "Member role", true);
        WorkspaceMemberEntity member = memberEntity(workspace, memberUserId, role);
        UserResponse userResponse = new UserResponse(memberUserId, "johndoe", "john@test.com", "John Doe", null, null, null, null);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findActiveMembersByWorkspaceId(workspaceId)).thenReturn(List.of(member));
        when(authServiceClient.getUsersBatch(List.of(memberUserId))).thenReturn(Map.of(memberUserId, userResponse));

        List<WorkspaceMemberResponseDto> result = service.findMembers(workspaceId, userId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).userId()).isEqualTo(memberUserId);
        assertThat(result.get(0).username()).isEqualTo("johndoe");
        assertThat(result.get(0).roleName()).isEqualTo("MEMBER");
    }

    @Test
    void removeMemberDeactivatesMembership() {
        UUID workspaceId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);
        RoleEntity role = new RoleEntity(UUID.randomUUID(), "MEMBER", "Member role", true);
        WorkspaceMemberEntity member = memberEntity(workspace, targetUserId, role);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, targetUserId))
                .thenReturn(Optional.of(member));

        service.removeMember(workspaceId, targetUserId, userId);

        assertThat(member.getIsActive()).isFalse();
        verify(workspaceMemberRepository).save(member);
    }

    @Test
    void removeMemberThrowsWhenTargetIsOwner() {
        UUID workspaceId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID adminUserId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, ownerId);
        RoleEntity adminRole = new RoleEntity(UUID.randomUUID(), "ADMIN", "Admin role", false);
        WorkspaceMemberEntity adminMember = memberEntity(workspace, adminUserId, adminRole);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, adminUserId))
                .thenReturn(Optional.of(adminMember));

        assertThatThrownBy(() -> service.removeMember(workspaceId, ownerId, adminUserId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("error.workspace.cannot_remove_owner");
    }

    @Test
    void updateMemberRoleChangesRoleAndReturnsResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);
        RoleEntity currentRole = new RoleEntity(UUID.randomUUID(), "MEMBER", "Member role", true);
        WorkspaceMemberEntity member = memberEntity(workspace, targetUserId, currentRole);
        RoleEntity newRole = new RoleEntity(UUID.randomUUID(), "ADMIN", "Admin role", false);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, targetUserId))
                .thenReturn(Optional.of(member));
        when(roleRepository.findByNameIgnoreCase("ADMIN")).thenReturn(Optional.of(newRole));

        WorkspaceMemberRoleResponseDto result = service.updateMemberRole(workspaceId, targetUserId, "ADMIN", userId);

        assertThat(result.role()).isEqualTo("ADMIN");
        verify(workspaceMemberRepository).save(member);
    }

    @Test
    void updateMemberRoleThrowsWhenTargetIsOwner() {
        UUID workspaceId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID adminUserId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, ownerId);
        RoleEntity adminRole = new RoleEntity(UUID.randomUUID(), "ADMIN", "Admin role", false);
        WorkspaceMemberEntity adminMember = memberEntity(workspace, adminUserId, adminRole);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, adminUserId))
                .thenReturn(Optional.of(adminMember));

        assertThatThrownBy(() -> service.updateMemberRole(workspaceId, ownerId, "ADMIN", adminUserId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("error.workspace.cannot_modify_owner");
    }

    @Test
    void reactivateMemberActivatesAndAssignsDefaultRole() {
        UUID workspaceId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);
        RoleEntity oldRole = new RoleEntity(UUID.randomUUID(), "MEMBER", "Member role", true);
        WorkspaceMemberEntity member = memberEntity(workspace, targetUserId, oldRole);
        member.deactivate();
        RoleEntity memberRole = new RoleEntity(UUID.randomUUID(), "MEMBER", "Member role", true);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, targetUserId))
                .thenReturn(Optional.of(member));
        when(roleRepository.findByNameIgnoreCase(WorkspaceRole.MEMBER.name())).thenReturn(Optional.of(memberRole));

        service.reactivateMember(workspaceId, targetUserId, userId);

        assertThat(member.getIsActive()).isTrue();
        verify(workspaceMemberRepository).save(member);
    }

    @Test
    void reactivateMemberThrowsWhenAlreadyActive() {
        UUID workspaceId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);
        RoleEntity role = new RoleEntity(UUID.randomUUID(), "MEMBER", "Member role", true);
        WorkspaceMemberEntity member = memberEntity(workspace, targetUserId, role);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, targetUserId))
                .thenReturn(Optional.of(member));

        assertThatThrownBy(() -> service.reactivateMember(workspaceId, targetUserId, userId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("error.workspace.already_member");
    }

    private WorkspaceEntity workspaceWithId(UUID id, UUID ownerId) {
        WorkspaceEntity workspace = new WorkspaceEntity("Team", "team", null, "CODE", ownerId) {
            @Override
            public UUID getId() { return id; }
        };
        return workspace;
    }

    private WorkspaceMemberEntity memberEntity(WorkspaceEntity workspace, UUID userId, RoleEntity role) {
        return new WorkspaceMemberEntity(workspace, userId, role);
    }
}
