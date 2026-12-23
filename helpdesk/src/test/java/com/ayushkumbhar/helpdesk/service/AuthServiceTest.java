package com.ayushkumbhar.helpdesk.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ayushkumbhar.helpdesk.dto.LoginRequest;
import com.ayushkumbhar.helpdesk.dto.RegisterRequest;
import com.ayushkumbhar.helpdesk.dto.TokenResponse;
import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.exception.ConflictException;
import com.ayushkumbhar.helpdesk.exception.InvalidCredentialsException;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import com.ayushkumbhar.helpdesk.exception.TooManyRequestsException;
import com.ayushkumbhar.helpdesk.security.LoginAttemptLimiter;
import com.ayushkumbhar.helpdesk.security.TokenService;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private static final String PASSWORD = "correct-password";

    private final UserRepository userRepository = mock(UserRepository.class);
    private final TokenService tokenService = mock(TokenService.class);
    private final PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    private final AuthService authService = new AuthService(
            userRepository, encoder, tokenService, new LoginAttemptLimiter());

    @Test
    void registerNormalizesEmailHashesPasswordAndCreatesPlainUser() {
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        authService.register(new RegisterRequest("Asha", " Asha@Example.com ", PASSWORD));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("asha@example.com");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(encoder.matches(PASSWORD, saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void registerRejectsAnExistingEmail() {
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("Asha", "asha@example.com", PASSWORD)))
                .isInstanceOf(ConflictException.class);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void loginReturnsATokenForTheRightPassword() {
        TokenResponse token = new TokenResponse("abc", "Bearer", 1800);
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user()));
        when(tokenService.createToken(any(), any())).thenReturn(token);

        assertThat(authService.login(new LoginRequest("ASHA@example.com", PASSWORD), "10.0.0.1")).isSameAs(token);
    }

    @Test
    void wrongPasswordAndUnknownEmailFailTheSameWay() {
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user()));

        assertThatThrownBy(() -> authService.login(new LoginRequest("asha@example.com", "wrong-password"), "10.0.0.1"))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@example.com", PASSWORD), "10.0.0.1"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void repeatedFailuresBlockThatAddressOnly() {
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user()));
        when(tokenService.createToken(any(), any())).thenReturn(new TokenResponse("abc", "Bearer", 1800));
        LoginRequest wrong = new LoginRequest("asha@example.com", "wrong-password");
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThatThrownBy(() -> authService.login(wrong, "10.0.0.1"))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        LoginRequest right = new LoginRequest("asha@example.com", PASSWORD);
        assertThatThrownBy(() -> authService.login(right, "10.0.0.1")).isInstanceOf(TooManyRequestsException.class);
        assertThat(authService.login(right, "10.0.0.2").accessToken()).isEqualTo("abc");
    }

    private User user() {
        return new User("Asha", "asha@example.com", encoder.encode(PASSWORD), Role.USER, Instant.now());
    }
}
