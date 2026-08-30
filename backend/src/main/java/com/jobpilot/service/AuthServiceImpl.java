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
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);
    private static final String REFRESH_TOKEN_KEY_PREFIX = "refresh_token:";
    private static final String USER_TOKENS_KEY_PREFIX = "user_tokens:";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;
    private final RedisTemplate<String, Object> redisTemplate;

    @Value("${jobpilot.jwt.refresh-expiration-ms:604800000}")
    private long refreshExpirationMs;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("An account with email " + normalizedEmail + " already exists");
        }

        User user = User.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .role(Role.ROLE_USER)
                .build();

        User savedUser = userRepository.save(user);
        log.info("Registered new user with id: {}", savedUser.getId());

        String accessToken = jwtTokenProvider.generateAccessToken(
                savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getRole().name()
        );

        String refreshToken = generateAndSaveRefreshToken(savedUser.getId());

        return new AuthResponse(
                accessToken,
                refreshToken,
                jwtTokenProvider.getAccessExpirationMs() / 1000,
                UserProfileResponse.fromEntity(savedUser)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userPrincipal.getId()));

        String accessToken = jwtTokenProvider.generateAccessToken(userPrincipal);
        String refreshToken = generateAndSaveRefreshToken(user.getId());

        log.info("User {} logged in successfully", user.getEmail());

        return new AuthResponse(
                accessToken,
                refreshToken,
                jwtTokenProvider.getAccessExpirationMs() / 1000,
                UserProfileResponse.fromEntity(user)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public TokenResponse refreshToken(RefreshTokenRequest request) {
        String oldRefreshToken = request.refreshToken().trim();
        String tokenKey = REFRESH_TOKEN_KEY_PREFIX + oldRefreshToken;

        Object storedUserIdObj = redisTemplate.opsForValue().get(tokenKey);
        if (storedUserIdObj == null) {
            throw new InvalidTokenException("Invalid or expired refresh token");
        }

        UUID userId = UUID.fromString(storedUserIdObj.toString());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found for refresh token"));

        // Invalidate old refresh token (token rotation)
        redisTemplate.delete(tokenKey);
        redisTemplate.opsForSet().remove(USER_TOKENS_KEY_PREFIX + userId, oldRefreshToken);

        // Generate new token pair
        String newAccessToken = jwtTokenProvider.generateAccessToken(
                user.getId(),
                user.getEmail(),
                user.getRole().name()
        );
        String newRefreshToken = generateAndSaveRefreshToken(user.getId());

        log.info("Rotated refresh token for user id: {}", userId);

        return new TokenResponse(
                newAccessToken,
                newRefreshToken,
                jwtTokenProvider.getAccessExpirationMs() / 1000
        );
    }

    @Override
    public void logout(UserPrincipal currentUser) {
        if (currentUser != null && currentUser.getId() != null) {
            UUID userId = currentUser.getId();
            String userTokensKey = USER_TOKENS_KEY_PREFIX + userId;
            Set<Object> activeTokens = redisTemplate.opsForSet().members(userTokensKey);

            if (activeTokens != null && !activeTokens.isEmpty()) {
                for (Object token : activeTokens) {
                    redisTemplate.delete(REFRESH_TOKEN_KEY_PREFIX + token.toString());
                }
            }
            redisTemplate.delete(userTokensKey);
            log.info("Revoked all refresh tokens on logout for user id: {}", userId);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUserProfile(UserPrincipal currentUser) {
        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + currentUser.getId()));

        return UserProfileResponse.fromEntity(user);
    }

    private String generateAndSaveRefreshToken(UUID userId) {
        String refreshToken = UUID.randomUUID().toString();
        String tokenKey = REFRESH_TOKEN_KEY_PREFIX + refreshToken;
        String userTokensKey = USER_TOKENS_KEY_PREFIX + userId;

        Duration ttl = Duration.ofMillis(refreshExpirationMs);
        redisTemplate.opsForValue().set(tokenKey, userId.toString(), ttl);
        redisTemplate.opsForSet().add(userTokensKey, refreshToken);
        redisTemplate.expire(userTokensKey, ttl);

        return refreshToken;
    }
}
