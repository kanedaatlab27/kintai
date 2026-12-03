package com.example.kintai;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserInviteRepository extends JpaRepository<UserInvite, Long> {
    Optional<UserInvite> findByToken(String token);
    List<UserInvite> findAllByOrderByCreatedAtDesc();
    void deleteByEmailAndUsedAtIsNull(String email);
}
