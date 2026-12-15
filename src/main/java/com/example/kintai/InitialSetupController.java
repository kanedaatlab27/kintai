package com.example.kintai;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;

@Controller
public class InitialSetupController {
    private final UserInviteRepository invites;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public InitialSetupController(UserInviteRepository invites, UserRepository users, PasswordEncoder encoder) {
        this.invites = invites;
        this.users = users;
        this.encoder = encoder;
    }

    @GetMapping("/initial-setup")
    public String form(@RequestParam(required = false) String token, Model model) {
        UserInvite invite = findUsable(token);
        if (invite == null) {
            model.addAttribute("invalid", true);
            return "initial-setup";
        }
        model.addAttribute("token", invite.getToken());
        model.addAttribute("email", invite.getEmail());
        model.addAttribute("supervisors", Supervisor.values());
        return "initial-setup";
    }

    @Transactional
    @PostMapping("/initial-setup")
    public String setup(@RequestParam String token,
                        @RequestParam String loginId,
                        @RequestParam String displayName,
                        @RequestParam String password,
                        @RequestParam String confirmPassword,
                        @RequestParam(required = false) Supervisor supervisor,
                        @RequestParam String emergencyRelation,
                        @RequestParam String emergencyPhone,
                        Model model) {
        UserInvite invite = findUsable(token);
        if (invite == null) {
            model.addAttribute("invalid", true);
            return "initial-setup";
        }

        String id = loginId.trim();
        String name = displayName.trim();
        String relation = emergencyRelation == null ? "" : emergencyRelation.trim();
        String phone = emergencyPhone == null ? "" : emergencyPhone.trim();

        model.addAttribute("token", invite.getToken());
        model.addAttribute("email", invite.getEmail());
        model.addAttribute("loginId", id);
        model.addAttribute("displayName", name);
        model.addAttribute("supervisor", supervisor);
        model.addAttribute("emergencyRelation", relation);
        model.addAttribute("emergencyPhone", phone);
        model.addAttribute("supervisors", Supervisor.values());

        if (id.length() < 3) {
            model.addAttribute("error", "ユーザーIDは3文字以上にしてください");
            return "initial-setup";
        }
        if (name.isEmpty()) {
            model.addAttribute("error", "名前を入力してください");
            return "initial-setup";
        }
        if (users.existsByLoginId(id)) {
            model.addAttribute("error", "そのユーザーIDは既に使われています");
            return "initial-setup";
        }
        if (supervisor == null) {
            model.addAttribute("error", "担当者を選んでください");
            return "initial-setup";
        }
        if (relation.isEmpty()) {
            model.addAttribute("error", "緊急連絡先の続柄を入力してください");
            return "initial-setup";
        }
        if (phone.isEmpty()) {
            model.addAttribute("error", "緊急連絡先の電話番号を入力してください");
            return "initial-setup";
        }
        if (password == null || password.length() < 6) {
            model.addAttribute("error", "パスワードは6文字以上にしてください");
            return "initial-setup";
        }
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "確認用パスワードが一致しません");
            return "initial-setup";
        }

        User user = new User();
        user.setLoginId(id);
        user.setDisplayName(name);
        user.setEmail(invite.getEmail());
        user.setPassword(encoder.encode(password));
        user.setRole(Role.WORKER);
        user.setSupervisor(supervisor);
        user.setEmergencyRelation(relation);
        user.setEmergencyPhone(phone);
        users.save(user);

        int marked = invites.markUsedIfUsable(invite.getToken(), AppTime.now(), AppTime.now());
        if (marked != 1) {
            throw new IllegalStateException("招待URLは既に使用済みか、無効です");
        }

        return "redirect:/login?setup";
    }

    private UserInvite findUsable(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        return invites.findByToken(token).filter(UserInvite::isUsable).orElse(null);
    }
}
