package com.ticket.user.service;

import com.ticket.common.exception.BusinessException;
import com.ticket.common.exception.ErrorCode;
import com.ticket.user.domain.User;
import com.ticket.user.domain.UserRole;
import com.ticket.user.dto.request.LoginRequest;
import com.ticket.user.dto.request.SignupRequest;
import com.ticket.user.dto.response.LoginResponse;
import com.ticket.user.dto.response.UserResponse;
import com.ticket.user.jwt.JwtProperties;
import com.ticket.user.jwt.JwtTokenProvider;
import com.ticket.user.jwt.JwtTokenStore;
import com.ticket.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtTokenStore tokenStore;

    private PasswordEncoder passwordEncoder;
    private JwtTokenProvider tokenProvider;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        JwtProperties properties = new JwtProperties(
                "ticket-service-secret-key-must-be-at-least-256-bits-long",
                900000L,
                604800000L
        );
        tokenProvider = new JwtTokenProvider(properties);
        authService = new AuthService(userRepository, passwordEncoder, tokenProvider, tokenStore);
    }

    @Test
    @DisplayName("회원가입 성공")
    void signup_success() {
        SignupRequest request = new SignupRequest("testuser", "password123", "test@test.com");
        given(userRepository.existsByUsername("testuser")).willReturn(false);
        given(userRepository.existsByEmail("test@test.com")).willReturn(false);
        given(userRepository.save(any(User.class))).willAnswer(inv -> {
            User u = inv.getArgument(0);
            return User.builder()
                    .username(u.getUsername())
                    .password(u.getPassword())
                    .email(u.getEmail())
                    .role(UserRole.USER)
                    .build();
        });

        UserResponse response = authService.signup(request);

        assertThat(response.username()).isEqualTo("testuser");
        assertThat(response.role()).isEqualTo("USER");
    }

    @Test
    @DisplayName("중복 사용자명으로 회원가입 시 예외 발생")
    void signup_duplicateUsername() {
        SignupRequest request = new SignupRequest("testuser", "password123", "test@test.com");
        given(userRepository.existsByUsername("testuser")).willReturn(true);

        assertThatThrownBy(() -> authService.signup(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                        .isEqualTo(ErrorCode.DUPLICATE_USERNAME));
    }

    @Test
    @DisplayName("로그인 성공 시 토큰 발급")
    void login_success() {
        String rawPassword = "password123";
        User user = User.builder()
                .username("testuser")
                .password(passwordEncoder.encode(rawPassword))
                .email("test@test.com")
                .role(UserRole.USER)
                .build();

        given(userRepository.findByUsername("testuser")).willReturn(Optional.of(user));

        LoginResponse response = authService.login(new LoginRequest("testuser", rawPassword));

        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.username()).isEqualTo("testuser");
    }

    @Test
    @DisplayName("잘못된 비밀번호로 로그인 시 예외 발생")
    void login_wrongPassword() {
        User user = User.builder()
                .username("testuser")
                .password(passwordEncoder.encode("password123"))
                .email("test@test.com")
                .role(UserRole.USER)
                .build();

        given(userRepository.findByUsername("testuser")).willReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("testuser", "wrongpassword")))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_PASSWORD));
    }

    @Test
    @DisplayName("존재하지 않는 사용자로 로그인 시 예외 발생")
    void login_userNotFound() {
        given(userRepository.findByUsername(anyString())).willReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nouser", "password123")))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
                        .isEqualTo(ErrorCode.USER_NOT_FOUND));
    }
}
