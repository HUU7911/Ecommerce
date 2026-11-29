package com.huumod.ecommerce.identity.service;

import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import com.huumod.ecommerce.identity.dto.request.RoleRequest;
import com.huumod.ecommerce.identity.dto.request.RoleUpdateRequest;
import com.huumod.ecommerce.identity.dto.response.RoleResponse;
import com.huumod.ecommerce.identity.entity.Permission;
import com.huumod.ecommerce.identity.entity.Role;
import com.huumod.ecommerce.identity.mapper.RoleMapper;
import com.huumod.ecommerce.identity.repository.PermissionRepository;
import com.huumod.ecommerce.identity.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    private static final String ROLE_NAME = "MANAGER";

    @Mock private RoleMapper roleMapper;
    @Mock private RoleRepository roleRepository;
    @Mock private PermissionRepository permissionRepository;

    @InjectMocks
    private RoleService roleService;

    // ---------- createRole ----------

    @Test
    void createRole_WithNewName_ShouldAttachPermissionsAndSave() {
        RoleRequest request = mock(RoleRequest.class);
        Role role = mock(Role.class);
        Role saved = mock(Role.class);
        RoleResponse expected = mock(RoleResponse.class);
        Permission permission = mock(Permission.class);

        when(request.getName()).thenReturn(ROLE_NAME);
        when(request.getPermissions()).thenReturn(Set.of("READ"));
        when(roleRepository.existsByName(ROLE_NAME)).thenReturn(false);
        when(roleMapper.toRole(request)).thenReturn(role);
        when(permissionRepository.findAllById(Set.of("READ"))).thenReturn(List.of(permission));
        when(roleRepository.save(role)).thenReturn(saved);
        when(roleMapper.toRoleResponse(saved)).thenReturn(expected);

        RoleResponse result = roleService.createRole(request);

        assertThat(result).isSameAs(expected);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<Permission>> captor = ArgumentCaptor.forClass(Set.class);
        verify(role).setPermissions(captor.capture());
        assertThat(captor.getValue()).containsExactly(permission);
    }

    @Test
    void createRole_WhenNoPermissionsFound_ShouldSaveWithEmptySet() {
        RoleRequest request = mock(RoleRequest.class);
        Role role = mock(Role.class);

        when(request.getName()).thenReturn(ROLE_NAME);
        when(request.getPermissions()).thenReturn(Set.of("UNKNOWN"));
        when(roleRepository.existsByName(ROLE_NAME)).thenReturn(false);
        when(roleMapper.toRole(request)).thenReturn(role);
        when(permissionRepository.findAllById(Set.of("UNKNOWN"))).thenReturn(List.of());
        when(roleRepository.save(role)).thenReturn(role);

        roleService.createRole(request);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<Permission>> captor = ArgumentCaptor.forClass(Set.class);
        verify(role).setPermissions(captor.capture());
        assertThat(captor.getValue()).isEmpty();
    }

    @Test
    void createRole_WhenNameExists_ShouldThrowAndNotSave() {
        RoleRequest request = mock(RoleRequest.class);
        when(request.getName()).thenReturn(ROLE_NAME);
        when(roleRepository.existsByName(ROLE_NAME)).thenReturn(true);

        assertThatThrownBy(() -> roleService.createRole(request))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.UNAUTHENTICATED);

        verify(roleRepository, never()).save(any());
        verifyNoInteractions(roleMapper, permissionRepository);
    }

    // ---------- updateRole ----------

    @Test
    void updateRole_WhenRoleExists_ShouldUpdateAttachPermissionsAndSave() {
        RoleUpdateRequest request = mock(RoleUpdateRequest.class);
        Role role = mock(Role.class);
        Role saved = mock(Role.class);
        RoleResponse expected = mock(RoleResponse.class);
        Permission permission = mock(Permission.class);

        when(request.getPermissions()).thenReturn(Set.of("WRITE"));
        when(roleRepository.findById(ROLE_NAME)).thenReturn(Optional.of(role));
        when(permissionRepository.findAllById(Set.of("WRITE"))).thenReturn(List.of(permission));
        when(roleRepository.save(role)).thenReturn(saved);
        when(roleMapper.toRoleResponse(saved)).thenReturn(expected);

        RoleResponse result = roleService.updateRole(ROLE_NAME, request);

        assertThat(result).isSameAs(expected);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<Permission>> captor = ArgumentCaptor.forClass(Set.class);
        verify(role).setPermissions(captor.capture());
        assertThat(captor.getValue()).containsExactly(permission);

        InOrder order = inOrder(roleMapper, roleRepository);
        order.verify(roleMapper).updateRole(role, request);
        order.verify(roleRepository).save(role);
    }

    @Test
    void updateRole_WhenRoleNotFound_ShouldThrowAndNotSave() {
        RoleUpdateRequest request = mock(RoleUpdateRequest.class);
        when(roleRepository.findById(ROLE_NAME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roleService.updateRole(ROLE_NAME, request))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.UNAUTHENTICATED);

        verify(roleRepository, never()).save(any());
        verifyNoInteractions(roleMapper, permissionRepository);
    }

    // ---------- findAll ----------

    @Test
    void findAll_ShouldMapAllRoles() {
        Role r1 = mock(Role.class);
        Role r2 = mock(Role.class);
        RoleResponse resp1 = mock(RoleResponse.class);
        RoleResponse resp2 = mock(RoleResponse.class);

        when(roleRepository.findAll()).thenReturn(List.of(r1, r2));
        when(roleMapper.toRoleResponse(r1)).thenReturn(resp1);
        when(roleMapper.toRoleResponse(r2)).thenReturn(resp2);

        assertThat(roleService.findAll()).containsExactly(resp1, resp2);
    }

    @Test
    void findAll_WhenNoRoles_ShouldReturnEmptyList() {
        when(roleRepository.findAll()).thenReturn(List.of());

        assertThat(roleService.findAll()).isEmpty();
        verifyNoInteractions(roleMapper);
    }
}