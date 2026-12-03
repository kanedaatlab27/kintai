package com.example.kintai;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class InviteMailService {
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String from;

    public InviteMailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                             @Value("${app.mail.from:${spring.mail.username:}}") String from) {
        this.mailSenderProvider = mailSenderProvider;
        this.from = from;
    }

    /** メール送信できたら true。SMTP未設定・送信失敗時は false（招待URL自体は有効）。 */
    public boolean sendInvite(String email, String inviteUrl) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            return false;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            if (from != null && !from.isBlank()) {
                message.setFrom(from);
            }
            message.setTo(email);
            message.setSubject("勤怠システム 初期設定のご案内");
            message.setText("""
                    勤怠システムへの招待です。
                    下記URLから初期設定（ユーザーID・名前・パスワードの登録）を行ってください。

                    %s

                    ※ URLの有効期限は72時間です。
                    """.formatted(inviteUrl));
            sender.send(message);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
