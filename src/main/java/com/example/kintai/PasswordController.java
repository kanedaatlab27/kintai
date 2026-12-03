package com.example.kintai;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class PasswordController {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public PasswordController(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @GetMapping("/settings/password")
    public String form() {
        return "password";
    }

    @PostMapping("/settings/password")
    public String change(@RequestParam String currentPassword,
                         @RequestParam String newPassword,
                         @RequestParam String confirmPassword,
                         Model model) {
        User sessionUser = SecurityUtils.requireCurrentUser();
        User user = users.findById(sessionUser.getId()).orElseThrow();

        if (!encoder.matches(currentPassword, user.getPassword())) {
            model.addAttribute("error", "現在のパスワードが違います");
            return "password";
        }
        if (newPassword == null || newPassword.length() < 6) {
            model.addAttribute("error", "新しいパスワードは6文字以上にしてください");
            return "password";
        }
        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("error", "確認用パスワードが一致しません");
            return "password";
        }

        user.setPassword(encoder.encode(newPassword));
        users.save(user);
        // セッション内の UserDetails も更新
        sessionUser.setPassword(user.getPassword());
        model.addAttribute("success", "パスワードを変更しました");
        return "password";
    }
}
