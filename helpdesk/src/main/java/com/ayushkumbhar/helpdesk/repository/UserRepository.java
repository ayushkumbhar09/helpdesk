package com.ayushkumbhar.helpdesk.repository;

import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.entity.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    List<User> findByActiveTrueAndRoleInOrderByFullNameAsc(Collection<Role> roles);
}
