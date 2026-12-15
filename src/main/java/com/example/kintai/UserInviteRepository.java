package com.example.kintai;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserInviteRepository extends JpaRepository<UserInvite, Long> {
    Optional<UserInvite> findByToken(String token);
    List<UserInvite> findAllByOrderByCreatedAtDesc();
    void deleteByEmailAndUsedAtIsNull(String email);

    /** 未使用かつ期限内なら使用済みにする。更新件数1のときだけ成功 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update UserInvite i
               set i.usedAt = :usedAt
             where i.token = :token
               and i.usedAt is null
               and i.expiresAt > :now
            """)
    int markUsedIfUsable(@Param("token") String token,
                         @Param("usedAt") LocalDateTime usedAt,
                         @Param("now") LocalDateTime now);
}
