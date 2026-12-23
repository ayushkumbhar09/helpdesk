package com.ayushkumbhar.helpdesk.service;

import com.ayushkumbhar.helpdesk.dto.LoginRequest;
import com.ayushkumbhar.helpdesk.dto.RegisterRequest;
import com.ayushkumbhar.helpdesk.dto.TokenResponse;
import com.ayushkumbhar.helpdesk.dto.UserResponse;
import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.exception.ConflictException;
import com.ayushkumbhar.helpdesk.exception.InvalidCredentialsException;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import com.ayushkumbhar.helpdesk.security.LoginAttemptLimiter;
import com.ayushkumbhar.helpdesk.security.TokenService;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final LoginAttemptLimiter attemptLimiter;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, TokenService tokenService,
                       LoginAttemptLimiter attemptLimiter) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.attemptLimiter = attemptLimiter;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User(request.fullName().strip(), email,
                passwordEncoder.encode(request.password()), Role.USER, Instant.now());
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request, String clientAddress) {
        String email = normalize(request.email());
        String attemptKey = email + "|" + clientAddress;
        Instant now = Instant.now();
        attemptLimiter.check(attemptKey, now);

        Optional<User> user = userRepository.findByEmail(email)
                .filter(User::isActive)
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()));
        if (user.isEmpty()) {
            attemptLimiter.recordFailure(attemptKey, now);
            throw new InvalidCredentialsException();
        }
        attemptLimiter.clear(attemptKey);
        return tokenService.createToken(user.get().getId(), user.get().getRole());
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
