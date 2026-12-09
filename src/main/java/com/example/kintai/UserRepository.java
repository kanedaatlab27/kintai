package com.example.kintai;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByLoginId(String loginId);
    boolean existsByLoginId(String loginId);
    List<User> findByRoleOrderByDisplayNameAsc(Role role);
    List<User> findByRoleAndSupervisorOrderByDisplayNameAsc(Role role, Supervisor supervisor);
}
