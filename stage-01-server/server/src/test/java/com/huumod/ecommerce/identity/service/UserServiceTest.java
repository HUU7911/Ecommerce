package com.huumod.ecommerce.identity.service;

import com.huumod.ecommerce.contract.PageResponse;
import com.huumod.ecommerce.contract.constant.RoleDefine;
import com.huumod.ecommerce.contract.event.NotificationEvent;
import com.huumod.ecommerce.contract.exception.AppException;
import com.huumod.ecommerce.contract.exception.ErrorCode;
import com.huumod.ecommerce.identity.dto.request.UserCreationRequest;
import com.huumod.ecommerce.identity.dto.request.UserUpdateRequest;
import com.huumod.ecommerce.identity.dto.response.UserResponse;
import com.huumod.ecommerce.identity.entity.Role;
import com.huumod.ecommerce.identity.entity.User;
import com.huumod.ecommerce.identity.mapper.UserMapper;
import com.huumod.ecommerce.identity.repository.RoleRepository;
import com.huumod.ecommerce.identity.repository.UserRepository;
import com.huumod.ecommerce.profile.dto.request.ProfileCreationRequest;
import com.huumod.ecommerce.profile.service.ProfileService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final String USER_ID = "user-1";
    private static final String EMAIL = "a@huumod.com";
    private static final String TOPIC = "user-created";

    @Mock private UserMapper userMapper;
    @Mock private ProfileService profileService;
    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private KafkaTemplate<String, NotificationEvent> kafkaTemplate;

    @InjectMocks
    private UserService userService;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    // ---------- helpers ----------

    private void authenticateAs(String userId) {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(userId, null));
    }

    private UserCreationRequest creationRequest() {
        return UserCreationRequest.builder()
                .email(EMAIL)
                .password("raw-pass")
                .build();
    }

    private User newUser() {
        return User.builder()
                .id(USER_ID)
                .username("huu")
                .firstName("Huu")
                .lastName("Mod")
                .email(EMAIL)
                .birthDate(LocalDate.of(2000, 1, 1))
                .build();
    }

    /**
     * Stub các bước chạy TRƯỚC khi gửi Kafka (luôn được dùng khi tạo user thành công).
     * Không stub toUserResponse vì test Kafka lỗi không chạy tới bước đó.
     */
    private void stubCreationSteps(RoleDefine roleDefine, Optional<Role> role) {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        when(userMapper.toUser(any(UserCreationRequest.class))).thenReturn(newUser());
        when(passwordEncoder.encode("raw-pass")).thenReturn("encoded-pass");
        when(roleRepository.findById(roleDefine.name())).thenReturn(role);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private UserResponse stubResponse() {
        UserResponse response = mock(UserResponse.class);
        when(userMapper.toUserResponse(any(User.class))).thenReturn(response);
        return response;
    }

    // ---------- createUser ----------

    @Test
    void createUser_WithNewEmail_ShouldSaveUserWithUserRoleAndEncodedPassword() {
        Role role = mock(Role.class);
        stubCreationSteps(RoleDefine.USER, Optional.of(role));
        UserResponse expected = stubResponse();

        UserResponse result = userService.createUser(creationRequest());

        assertThat(result).isSameAs(expected);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getPassword()).isEqualTo("encoded-pass");
        assertThat(saved.getRoles()).containsExactly(role);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getModifiedAt()).isNotNull();
    }

    @Test
    void createUser_ShouldCreateProfileAndPublishKafkaEvent() {
        stubCreationSteps(RoleDefine.USER, Optional.of(mock(Role.class)));
        stubResponse();

        userService.createUser(creationRequest());

        ArgumentCaptor<ProfileCreationRequest> profileCaptor =
                ArgumentCaptor.forClass(ProfileCreationRequest.class);
        verify(profileService).createProfile(profileCaptor.capture());
        assertThat(profileCaptor.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(profileCaptor.getValue().getEmail()).isEqualTo(EMAIL);

        ArgumentCaptor<NotificationEvent> eventCaptor =
                ArgumentCaptor.forClass(NotificationEvent.class);
        verify(kafkaTemplate).send(eq(TOPIC), eventCaptor.capture());
        assertThat(eventCaptor.getValue().getRecipient()).isEqualTo(EMAIL);
        assertThat(eventCaptor.getValue().getChanel()).isEqualTo("EMAIL");
    }

    @Test
    void createUser_WhenRoleNotFound_ShouldSaveUserWithEmptyRoles() {
        stubCreationSteps(RoleDefine.USER, Optional.empty());
        stubResponse();

        userService.createUser(creationRequest());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getRoles()).isEmpty();
    }

    @Test
    void createUser_WhenEmailExists_ShouldThrowUserExists() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(creationRequest()))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.USER_EXISTS);

        verify(userRepository, never()).save(any());
        verifyNoInteractions(profileService, kafkaTemplate);
    }

    @Test
    void createUser_WhenKafkaFails_ShouldThrowEmailNotSend() {
        stubCreationSteps(RoleDefine.USER, Optional.of(mock(Role.class)));
        when(kafkaTemplate.send(eq(TOPIC), any(NotificationEvent.class)))
                .thenThrow(new RuntimeException("kafka down"));

        assertThatThrownBy(() -> userService.createUser(creationRequest()))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMAIL_NOT_SEND);
    }

    // ---------- internalCreateUser ----------

    @Test
    void internalCreateUser_WithNewEmail_ShouldAssignStaffRole() {
        Role staff = mock(Role.class);
        stubCreationSteps(RoleDefine.STAFF, Optional.of(staff));
        UserResponse expected = stubResponse();

        UserResponse result = userService.internalCreateUser(creationRequest());

        assertThat(result).isSameAs(expected);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getRoles()).containsExactly(staff);
        verify(roleRepository, never()).findById(RoleDefine.USER.name());
        verify(profileService).createProfile(any(ProfileCreationRequest.class));
        verify(kafkaTemplate).send(eq(TOPIC), any(NotificationEvent.class));
    }

    @Test
    void internalCreateUser_WhenEmailExists_ShouldThrowUserExists() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> userService.internalCreateUser(creationRequest()))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.USER_EXISTS);

        verify(userRepository, never()).save(any());
        verifyNoInteractions(profileService, kafkaTemplate);
    }

    @Test
    void internalCreateUser_WhenKafkaFails_ShouldThrowEmailNotSend() {
        stubCreationSteps(RoleDefine.STAFF, Optional.of(mock(Role.class)));
        when(kafkaTemplate.send(eq(TOPIC), any(NotificationEvent.class)))
                .thenThrow(new RuntimeException("kafka down"));

        assertThatThrownBy(() -> userService.internalCreateUser(creationRequest()))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMAIL_NOT_SEND);
    }

    // ---------- updateUser ----------

    @Test
    void updateUser_WhenUserExists_ShouldUpdateAndSave() {
        authenticateAs(USER_ID);
        User user = newUser();
        UserUpdateRequest request = mock(UserUpdateRequest.class);
        UserResponse expected = mock(UserResponse.class);

        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toUserResponse(user)).thenReturn(expected);

        UserResponse result = userService.updateUser(request);

        assertThat(result).isSameAs(expected);
        assertThat(user.getModifiedAt()).isNotNull();

        InOrder order = inOrder(userMapper, userRepository);
        order.verify(userMapper).updateUser(user, request);
        order.verify(userRepository).save(user);
    }

    @Test
    void updateUser_WhenUserNotFound_ShouldThrowUserNotFound() {
        authenticateAs(USER_ID);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateUser(mock(UserUpdateRequest.class)))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.USER_NOT_FOUND);

        verify(userRepository, never()).save(any());
    }

    @Test
    void updateUser_WithoutAuthentication_ShouldThrowNullPointerException() {
        assertThatThrownBy(() -> userService.updateUser(mock(UserUpdateRequest.class)))
                .isInstanceOf(NullPointerException.class);

        verifyNoInteractions(userRepository);
    }

    // ---------- getAllUsers ----------

    @Test
    void getAllUsers_ShouldMapPageAndSortByModifiedAtDescending() {
        User user = newUser();
        UserResponse response = mock(UserResponse.class);
        when(userRepository.findAll(any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<User>(List.of(user), inv.getArgument(0), 25));
        when(userMapper.toUserResponse(user)).thenReturn(response);

        PageResponse<UserResponse> result = userService.getAllUsers(2, 10);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(userRepository).findAll(captor.capture());
        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(1);   // page 2 -> index 1
        assertThat(pageable.getPageSize()).isEqualTo(10);
        Sort.Order order = pageable.getSort().getOrderFor("modifiedAt");
        assertThat(order).isNotNull();
        assertThat(order.getDirection()).isEqualTo(Sort.Direction.DESC);

        assertThat(result.getCurrentPage()).isEqualTo(2);
        assertThat(result.getPageSize()).isEqualTo(10);
        assertThat(result.getTotalPages()).isEqualTo(3);
        assertThat(result.getTotalElements()).isEqualTo(25);
        assertThat(result.getData()).containsExactly(response);
    }

    @Test
    void getAllUsers_WhenNoUsers_ShouldReturnEmptyData() {
        when(userRepository.findAll(any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<User>(List.of(), inv.getArgument(0), 0));

        PageResponse<UserResponse> result = userService.getAllUsers(1, 10);

        assertThat(result.getData()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
        verifyNoInteractions(userMapper);
    }

    // ---------- getMyInfor ----------

    @Test
    void getMyInfor_WhenUserExists_ShouldReturnResponse() {
        authenticateAs(USER_ID);
        User user = newUser();
        UserResponse expected = mock(UserResponse.class);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userMapper.toUserResponse(user)).thenReturn(expected);

        assertThat(userService.getMyInfor()).isSameAs(expected);
    }

    @Test
    void getMyInfor_WhenUserNotFound_ShouldThrowUserNotFound() {
        authenticateAs(USER_ID);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getMyInfor())
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.USER_NOT_FOUND);

        verifyNoInteractions(userMapper);
    }

    // ---------- deleteUserById ----------

    @Test
    void deleteUserById_ShouldDeleteUserThenProfile() {
        userService.deleteUserById(USER_ID);

        InOrder order = inOrder(userRepository, profileService);
        order.verify(userRepository).deleteById(USER_ID);
        order.verify(profileService).deleteProfile(USER_ID);
    }
}