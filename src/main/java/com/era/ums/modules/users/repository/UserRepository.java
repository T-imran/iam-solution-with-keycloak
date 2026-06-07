/*
LEGACY LOCAL-DB USER REPOSITORY (inactive)

package com.era.ums.modules.users.repository;

import com.era.ums.modules.users.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByUsernameAndIdNot(String username, Long id);
    boolean existsByEmailAndIdNot(String email, Long id);
    Optional<User> findByKeycloakId(String keycloakId);
    List<User> findAllByOrderByCreatedAtDescIdDesc();
}
*/
