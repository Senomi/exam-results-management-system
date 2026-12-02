package edu.university.sis.exam.repository;

import edu.university.sis.exam.entity.User;
import edu.university.sis.exam.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByRegistrationNumberIgnoreCase(String registrationNumber);
    List<User> findByRole(Role role);
    boolean existsByUsername(String username);
}
