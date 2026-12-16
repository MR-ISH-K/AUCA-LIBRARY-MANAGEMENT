package rw.ac.auca.library.repository;

import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByStudentNumber(String studentNumber);
    long countByRole(Role role);
    List<User> findAllByOrderByFullNameAsc();
    List<User> findByRoleOrderByFullNameAsc(Role role);
}
