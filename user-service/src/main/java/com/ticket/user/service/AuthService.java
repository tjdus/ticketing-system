package com.ticket.user.service;

import com.ticket.common.exception.BusinessException;
import com.ticket.common.exception.ErrorCode;
import com.ticket.user.domain.User;
import com.ticket.user.domain.UserRole;
import com.ticket.user.dto.request.LoginRequest;
import com.ticket.user.dto.request.SignupRequest;
import com.ticket.user.dto.response.LoginResponse;
import com.ticket.user.dto.response.UserResponse;
import com.ticket.user.jwt.JwtTokenProvider;
import com.ticket.user.jwt.JwtTokenStore;
import com.ticket.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final JwtTokenStore tokenStore;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtTokenProvider tokenProvider, JwtTokenStore tokenStore) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.tokenStore = tokenStore;
    }

    @Transactional
    public UserResponse signup(SignupRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new BusinessException(ErrorCode.DUPLICATE_USERNAME);
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        User user = User.builder()
                .username(request.username())
                .password(passwordEncoder.encode(request.password()))
                .email(request.email())
                .role(UserRole.USER)
                .build();

        return UserResponse.from(userRepository.save(user));
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_PASSWORD);
        }

        String accessToken = tokenProvider.createAccessToken(user.getId(), user.getUsername(), user.getRole().name());
        String refreshToken = tokenProvider.createRefreshToken(user.getId());
        tokenStore.saveRefreshToken(user.getId(), refreshToken);

        return new LoginResponse(accessToken, refreshToken, user.getId(), user.getUsername(), user.getRole().name());
    }

    public LoginResponse refresh(String refreshToken) {
        Long userId = tokenProvider.getUserId(refreshToken);

        String storedToken = tokenStore.getRefreshToken(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN));

        if (!storedToken.equals(refreshToken)) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        String newAccessToken = tokenProvider.createAccessToken(user.getId(), user.getUsername(), user.getRole().name());
        String newRefreshToken = tokenProvider.createRefreshToken(user.getId());
        tokenStore.saveRefreshToken(user.getId(), newRefreshToken);

        return new LoginResponse(newAccessToken, newRefreshToken, user.getId(), user.getUsername(), user.getRole().name());
    }

    public void logout(Long userId) {
        tokenStore.deleteRefreshToken(userId);
    }

    public UserResponse getUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        return UserResponse.from(user);
    }
}
