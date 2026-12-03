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
        seed("admin", "admin123", "管理者", Role.ADMIN);
        seed("yamada", "yamada123", "山田太郎", Role.WORKER);
        seed("suzuki", "suzuki123", "鈴木花子", Role.WORKER);
    }

    private void seed(String loginId, String rawPassword, String displayName, Role role) {
        if (users.existsByLoginId(loginId)) {
            return;
        }
        User u = new User();
        u.setLoginId(loginId);
        u.setPassword(encoder.encode(rawPassword));
        u.setDisplayName(displayName);
        u.setRole(role);
        users.save(u);
    }
}
