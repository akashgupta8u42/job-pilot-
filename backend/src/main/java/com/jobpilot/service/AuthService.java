package com.jobpilot.service;

import com.jobpilot.dto.auth.AuthResponse;
import com.jobpilot.dto.auth.LoginRequest;
import com.jobpilot.dto.auth.RefreshTokenRequest;
import com.jobpilot.dto.auth.RegisterRequest;
import com.jobpilot.dto.auth.TokenResponse;
import com.jobpilot.dto.auth.UserProfileResponse;
import com.jobpilot.security.UserPrincipal;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    TokenResponse refreshToken(RefreshTokenRequest request);
    void logout(UserPrincipal currentUser);
    UserProfileResponse getCurrentUserProfile(UserPrincipal currentUser);
}
