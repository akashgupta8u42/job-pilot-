package com.jobpilot.service;

import com.jobpilot.dto.auth.AuthResponse;
import com.jobpilot.dto.auth.LoginRequest;
import com.jobpilot.dto.auth.RefreshTokenRequest;
import com.jobpilot.dto.auth.RegisterRequest;
import com.jobpilot.dto.auth.TokenResponse;
import com.jobpilot.dto.auth.UserProfileResponse;
import com.jobpilot.exception.DuplicateResourceException;
import com.jobpilot.exception.InvalidTokenException;
import com.jobpilot.exception.ResourceNotFoundException;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.JwtTokenProvider;
import com.jobpilot.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @Mock
    private SetOperations<String, Object> setOperations;

    @InjectMocks
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshExpirationMs", 604800000L);
    }

    @Test
    @DisplayName("Should successfully register new user")
    void shouldRegisterNewUser() {
        RegisterRequest request = new RegisterRequest("jane.doe@example.com", "SecurePass123!", "Jane", "Doe");
        User savedUser = User.builder()
                .email("jane.doe@example.com")
                .passwordHash("encodedPassword")
                .firstName("Jane")
                .lastName("Doe")
                .role(Role.ROLE_USER)
                .build();
        ReflectionTestUtils.setField(savedUser, "id", UUID.randomUUID());

        when(userRepository.existsByEmail("jane.doe@example.com")).thenReturn(false);
        when(passwordEncoder.encode("SecurePass123!")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(jwtTokenProvider.generateAccessToken(eq(savedUser.getId()), eq("jane.doe@example.com"), eq("ROLE_USER")))
                .thenReturn("sample.jwt.token");
        when(jwtTokenProvider.getAccessExpirationMs()).thenReturn(900000L);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(redisTemplate.opsForSet()).thenReturn(setOperations);

        AuthResponse response = authService.register(request);

        assertThat(response).isNotNull();
        assertThat(response.accessToken()).isEqualTo("sample.jwt.token");
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.user().email()).isEqualTo("jane.doe@example.com");
        assertThat(response.user().firstName()).isEqualTo("Jane");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Should throw DuplicateResourceException when registering existing email")
    void shouldThrowWhenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest("existing@example.com", "Password123!", "Existing", "User");
        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("Should successfully login user with valid credentials")
    void shouldLoginSuccessfully() {
        LoginRequest request = new LoginRequest("jane.doe@example.com", "SecurePass123!");
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(userId, "jane.doe@example.com", "encodedPassword", Role.ROLE_USER, Collections.emptyList());
        Authentication authentication = mock(Authentication.class);
        User user = User.builder()
                .email("jane.doe@example.com")
                .passwordHash("encodedPassword")
                .firstName("Jane")
                .lastName("Doe")
                .role(Role.ROLE_USER)
                .build();
        ReflectionTestUtils.setField(user, "id", userId);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(principal);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(jwtTokenProvider.generateAccessToken(principal)).thenReturn("sample.jwt.token");
        when(jwtTokenProvider.getAccessExpirationMs()).thenReturn(900000L);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(redisTemplate.opsForSet()).thenReturn(setOperations);

        AuthResponse response = authService.login(request);

        assertThat(response).isNotNull();
        assertThat(response.accessToken()).isEqualTo("sample.jwt.token");
        assertThat(response.user().email()).isEqualTo("jane.doe@example.com");
    }

    @Test
    @DisplayName("Should successfully refresh token with rotation")
    void shouldRefreshTokenSuccessfully() {
        String oldRefreshToken = UUID.randomUUID().toString();
        UUID userId = UUID.randomUUID();
        RefreshTokenRequest request = new RefreshTokenRequest(oldRefreshToken);
        User user = User.builder()
                .email("jane.doe@example.com")
                .firstName("Jane")
                .lastName("Doe")
                .role(Role.ROLE_USER)
                .build();
        ReflectionTestUtils.setField(user, "id", userId);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("refresh_token:" + oldRefreshToken)).thenReturn(userId.toString());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(jwtTokenProvider.generateAccessToken(userId, "jane.doe@example.com", "ROLE_USER"))
                .thenReturn("new.jwt.token");
        when(jwtTokenProvider.getAccessExpirationMs()).thenReturn(900000L);

        TokenResponse response = authService.refreshToken(request);

        assertThat(response).isNotNull();
        assertThat(response.accessToken()).isEqualTo("new.jwt.token");
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.refreshToken()).isNotEqualTo(oldRefreshToken);
        verify(redisTemplate).delete("refresh_token:" + oldRefreshToken);
    }

    @Test
    @DisplayName("Should throw InvalidTokenException for invalid or expired refresh token")
    void shouldThrowForInvalidRefreshToken() {
        RefreshTokenRequest request = new RefreshTokenRequest("non-existent-token");
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("refresh_token:non-existent-token")).thenReturn(null);

        assertThatThrownBy(() -> authService.refreshToken(request))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("Invalid or expired refresh token");
    }

    @Test
    @DisplayName("Should revoke tokens on logout")
    void shouldRevokeTokensOnLogout() {
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(userId, "jane@example.com", "pw", Role.ROLE_USER, Collections.emptyList());
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.members("user_tokens:" + userId)).thenReturn(Set.of("token-1", "token-2"));

        authService.logout(principal);

        verify(redisTemplate).delete("refresh_token:token-1");
        verify(redisTemplate).delete("refresh_token:token-2");
        verify(redisTemplate).delete("user_tokens:" + userId);
    }

    @Test
    @DisplayName("Should get current user profile")
    void shouldGetCurrentUserProfile() {
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(userId, "jane@example.com", "pw", Role.ROLE_USER, Collections.emptyList());
        User user = User.builder()
                .email("jane@example.com")
                .firstName("Jane")
                .lastName("Doe")
                .role(Role.ROLE_USER)
                .build();
        ReflectionTestUtils.setField(user, "id", userId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        UserProfileResponse response = authService.getCurrentUserProfile(principal);

        assertThat(response).isNotNull();
        assertThat(response.email()).isEqualTo("jane@example.com");
        assertThat(response.firstName()).isEqualTo("Jane");
    }
}
