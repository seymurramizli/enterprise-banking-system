package com.banking.auth.service;

import com.banking.common.repository.UserRepository;
import com.banking.common.dto.AuthResponse;
import com.banking.common.dto.LoginRequest;
import com.banking.common.dto.RegisterRequest;
import com.banking.common.dto.RefreshTokenRequest;
import com.banking.common.enums.AuditResult;
import com.banking.common.enums.UserRole;
import com.banking.common.model.RefreshToken;
import com.banking.common.model.User;
import com.banking.common.security.JwtUtils;
import com.banking.common.security.UserDetailsImpl;
import com.banking.common.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder encoder;
    private final JwtUtils jwtUtils;
    private final LoginAttemptService loginAttemptService;
    private final RefreshTokenService refreshTokenService;
    private final AuditService auditService;

    public AuthResponse register(RegisterRequest signUpRequest) {
        if (userRepository.existsByUsername(signUpRequest.getUsername())) {
            throw new RuntimeException("Error: Username is already taken!");
        }

        if (userRepository.existsByEmail(signUpRequest.getEmail())) {
            throw new RuntimeException("Error: Email is already in use!");
        }

        // Create new user's account
        User user = User.builder()
                .username(signUpRequest.getUsername())
                .email(signUpRequest.getEmail())
                .password(encoder.encode(signUpRequest.getPassword()))
                .roles(new HashSet<>(Set.of(UserRole.CUSTOMER))) // Default role
                .build();

        User savedUser = userRepository.save(user);

        // Create refresh token for the new user
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(savedUser.getId());

        return new AuthResponse(
                null, // No token on registration
                refreshToken.getToken(), // Return the refresh token
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getEmail(),
                savedUser.getRoles().stream().map(Enum::name).collect(Collectors.toList())
        );
    }

    public AuthResponse login(LoginRequest loginRequest) {
        String username = loginRequest.getUsername();
        // Check if user is blocked due to too many failed attempts
        if (loginAttemptService.isBlocked(username)) {
            auditService.logLogin(username, AuditResult.FAILURE,
                    Map.of("reason", "USER_BLOCKED", "message", "User temporarily locked"));
            throw new RuntimeException("User is temporarily locked due to multiple failed login attempts.");
        }

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, loginRequest.getPassword()));
            // Reset failed attempts on successful login
            loginAttemptService.loginSucceeded(username);

            // Log successful login
            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
            auditService.logLogin(username, AuditResult.SUCCESS,
                    Map.of("userId", userDetails.getId().toString(), "roles", userDetails.getAuthorities().toString()));
        } catch (BadCredentialsException e) {
            // Increment failed attempts
            loginAttemptService.loginFailed(username);
            auditService.logLogin(username, AuditResult.FAILURE,
                    Map.of("reason", "INVALID_CREDENTIALS", "message", "Invalid email or password"));
            throw new RuntimeException("Invalid email or password.");
        }

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = jwtUtils.generateJwtToken(authentication);

        // Get user details to create refresh token
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(userDetails.getId());

        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        return new AuthResponse(jwt,
                refreshToken.getToken(), // Return the actual refresh token
                userDetails.getId(),
                userDetails.getUsername(),
                userDetails.getEmail(),
                roles);
    }

    public AuthResponse refreshToken(RefreshTokenRequest request) {
        // Extract and validate the refresh token
        String requestRefreshToken = request.getRefreshToken();

        // Verify and get the refresh token (checks status and expiration)
        RefreshToken refreshToken = refreshTokenService.verifyRefreshToken(requestRefreshToken);

        // Get user details from the refresh token
        User user = refreshToken.getUser();

        // ROTATE THE REFRESH TOKEN: Mark old as rotated and create new one
        RefreshToken newRefreshToken = refreshTokenService.rotateRefreshToken(refreshToken);

        // Create authentication object
        UserDetailsImpl userDetails = UserDetailsImpl.build(user);
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);

        // Generate new access token
        String newAccessToken = jwtUtils.generateJwtToken(authentication);

        return new AuthResponse(
                newAccessToken,
                newRefreshToken.getToken(), // Return the NEW refresh token
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRoles().stream()
                        .map(Enum::name)
                        .collect(Collectors.toList())
        );
    }
}