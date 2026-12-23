package com.ayushkumbhar.helpdesk.service;

import com.ayushkumbhar.helpdesk.dto.PageResponse;
import com.ayushkumbhar.helpdesk.dto.PersonResponse;
import com.ayushkumbhar.helpdesk.dto.UserResponse;
import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.exception.ConflictException;
import com.ayushkumbhar.helpdesk.exception.ResourceNotFoundException;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserResponse findById(Long id) {
        return UserResponse.from(getUser(id));
    }

    public PageResponse<UserResponse> findAll(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("id"));
        return PageResponse.from(userRepository.findAll(pageRequest).map(UserResponse::from));
    }

    /** The people a ticket can be assigned to. */
    public List<PersonResponse> findAgents() {
        return userRepository.findByActiveTrueAndRoleInOrderByFullNameAsc(List.of(Role.AGENT, Role.ADMIN)).stream()
                .map(PersonResponse::from)
                .toList();
    }

    /** The user is a managed entity, so JPA saves the change when the transaction commits. */
    @Transactional
    public UserResponse changeRole(Long userId, Role newRole, Long currentAdminId) {
        if (userId.equals(currentAdminId)) {
            throw new ConflictException("You cannot change your own role");
        }
        User user = getUser(userId);
        user.changeRole(newRole);
        return UserResponse.from(user);
    }

    /** A deactivated user cannot sign in. Tickets and comments stay, because they are history. */
    @Transactional
    public UserResponse changeActive(Long userId, boolean active, Long currentAdminId) {
        if (userId.equals(currentAdminId)) {
            throw new ConflictException("You cannot deactivate your own account");
        }
        User user = getUser(userId);
        user.setActive(active);
        return UserResponse.from(user);
    }

    private User getUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
