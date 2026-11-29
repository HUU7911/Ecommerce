package com.huumod.ecommerce.identity.service;

import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import com.huumod.ecommerce.identity.dto.request.PermissionRequest;
import com.huumod.ecommerce.identity.dto.response.PermissionResponse;
import com.huumod.ecommerce.identity.entity.Permission;
import com.huumod.ecommerce.identity.mapper.PermissionMapper;
import com.huumod.ecommerce.identity.repository.PermissionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PermissionServiceTest {

    private static final String PERMISSION_NAME = "READ_ORDER";

    @Mock private PermissionMapper permissionMapper;
    @Mock private PermissionRepository permissionRepository;

    @InjectMocks
    private PermissionService permissionService;

    // ---------- createPermission ----------

    @Test
    void createPermission_WithNewName_ShouldSaveAndReturnResponse() {
        PermissionRequest request = mock(PermissionRequest.class);
        Permission permission = mock(Permission.class);
        Permission saved = mock(Permission.class);
        PermissionResponse expected = mock(PermissionResponse.class);

        when(request.getName()).thenReturn(PERMISSION_NAME);
        when(permissionRepository.existsByName(PERMISSION_NAME)).thenReturn(false);
        when(permissionMapper.toPermission(request)).thenReturn(permission);
        when(permissionRepository.save(permission)).thenReturn(saved);
        when(permissionMapper.toPermissionResponse(saved)).thenReturn(expected);

        PermissionResponse result = permissionService.createPermission(request);

        assertThat(result).isSameAs(expected);
        verify(permissionRepository).save(permission);
    }

    @Test
    void createPermission_WhenNameExists_ShouldThrowAndNotSave() {
        PermissionRequest request = mock(PermissionRequest.class);
        when(request.getName()).thenReturn(PERMISSION_NAME);
        when(permissionRepository.existsByName(PERMISSION_NAME)).thenReturn(true);

        assertThatThrownBy(() -> permissionService.createPermission(request))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.UNAUTHENTICATED);

        verify(permissionRepository, never()).save(any());
        verifyNoInteractions(permissionMapper);
    }

    // ---------- findAll ----------

    @Test
    void findAll_ShouldMapAllPermissions() {
        Permission p1 = mock(Permission.class);
        Permission p2 = mock(Permission.class);
        PermissionResponse r1 = mock(PermissionResponse.class);
        PermissionResponse r2 = mock(PermissionResponse.class);

        when(permissionRepository.findAll()).thenReturn(List.of(p1, p2));
        when(permissionMapper.toPermissionResponse(p1)).thenReturn(r1);
        when(permissionMapper.toPermissionResponse(p2)).thenReturn(r2);

        assertThat(permissionService.findAll()).containsExactly(r1, r2);
    }

    @Test
    void findAll_WhenNoPermissions_ShouldReturnEmptyList() {
        when(permissionRepository.findAll()).thenReturn(List.of());

        assertThat(permissionService.findAll()).isEmpty();
        verifyNoInteractions(permissionMapper);
    }
}