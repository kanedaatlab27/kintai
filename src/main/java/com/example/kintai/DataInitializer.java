package com.example.kintai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** 管理者は常に用意。デモ稼働者は app.seed-demo-data=true のときだけ。 */
@Component
public class DataInitializer implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final boolean seedDemoData;

    public DataInitializer(UserRepository users,
                           PasswordEncoder encoder,
                           @Value("${app.seed-demo-data:false}") boolean seedDemoData) {
        this.users = users;
        this.encoder = encoder;
        this.seedDemoData = seedDemoData;
    }

    @Override
    public void run(String... args) {
        ensureAdmin();
        if (seedDemoData) {
            seed("yamada", "yamada123", "山田太郎", Role.WORKER, Supervisor.TAKI, "父", "090-1111-2222");
            seed("suzuki", "suzuki123", "鈴木花子", Role.WORKER, Supervisor.KANEDA, "母", "090-3333-4444");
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
    }

    /** 本番・ローカル共通: admin / svlab1000 */
    private void ensureAdmin() {
        users.findByLoginId("admin").ifPresentOrElse(u -> {
            u.setPassword(encoder.encode("svlab1000"));
            u.setRole(Role.ADMIN);
            u.setDisplayName("管理者");
            users.save(u);
        }, () -> seed("admin", "svlab1000", "管理者", Role.ADMIN, null, null, null));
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
