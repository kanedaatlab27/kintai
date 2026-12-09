package com.example.kintai;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public DataInitializer(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        seed("admin", "admin123", "管理者", Role.ADMIN, null, null, null);
        seed("yamada", "yamada123", "山田太郎", Role.WORKER, Supervisor.TAKI, "父", "090-1111-2222");
        // 試しに鈴木花子を金田担当へ
        seed("suzuki", "suzuki123", "鈴木花子", Role.WORKER, Supervisor.KANEDA, "母", "090-3333-4444");
        // 既存ユーザーがいる場合も金田へ寄せる
        users.findByLoginId("suzuki").ifPresent(u -> {
            if (u.getRole() == Role.WORKER) {
                u.setSupervisor(Supervisor.KANEDA);
                if (u.getEmergencyRelation() == null || u.getEmergencyRelation().isBlank()) {
                    u.setEmergencyRelation("母");
                }
                if (u.getEmergencyPhone() == null || u.getEmergencyPhone().isBlank()) {
                    u.setEmergencyPhone("090-3333-4444");
                }
                users.save(u);
            }
        });
    }

    private void seed(String loginId, String rawPassword, String displayName, Role role,
                      Supervisor supervisor, String emergencyRelation, String emergencyPhone) {
        if (users.existsByLoginId(loginId)) {
            return;
        }
        User u = new User();
        u.setLoginId(loginId);
        u.setPassword(encoder.encode(rawPassword));
        u.setDisplayName(displayName);
        u.setRole(role);
        u.setSupervisor(supervisor);
        u.setEmergencyRelation(emergencyRelation);
        u.setEmergencyPhone(emergencyPhone);
        users.save(u);
    }
}
