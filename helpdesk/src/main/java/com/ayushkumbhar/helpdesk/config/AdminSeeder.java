package com.ayushkumbhar.helpdesk.config;

import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Registration only creates USER accounts, so the first admin has to come from configuration. */
@Component
@ConditionalOnProperty("app.admin.email")
public class AdminSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public AdminSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       @Value("${app.admin.email}") String email,
                       @Value("${app.admin.password}") String password) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!userRepository.existsByRole(Role.ADMIN)) {
            userRepository.save(new User(
                    "Helpdesk Admin", email, passwordEncoder.encode(password), Role.ADMIN, Instant.now()));
        }
    }
}
