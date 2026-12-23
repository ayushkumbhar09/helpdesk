package com.ayushkumbhar.helpdesk.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.exception.ConflictException;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class UserServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final UserService userService = new UserService(userRepository);

    @Test
    void adminCanPromoteAnotherUser() {
        User user = new User("Asha", "asha@example.com", "hash", Role.USER, Instant.now());
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));

        assertThat(userService.changeRole(2L, Role.AGENT, 1L).role()).isEqualTo(Role.AGENT);
    }

    @Test
    void adminCanDeactivateOthersButNotThemselves() {
        User user = new User("Asha", "asha@example.com", "hash", Role.USER, Instant.now());
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));

        assertThat(userService.changeActive(2L, false, 1L).active()).isFalse();
        assertThatThrownBy(() -> userService.changeActive(1L, false, 1L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void adminCannotChangeOwnRole() {
        assertThatThrownBy(() -> userService.changeRole(1L, Role.USER, 1L))
                .isInstanceOf(ConflictException.class);
    }
}
