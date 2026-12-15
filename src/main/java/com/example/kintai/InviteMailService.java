package com.example.kintai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class InviteMailService {
    private static final Logger log = LoggerFactory.getLogger(InviteMailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String from;

    public InviteMailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                             @Value("${app.mail.from:${spring.mail.username:}}") String from) {
        this.mailSenderProvider = mailSenderProvider;
        this.from = from;
    }

    public boolean isConfigured() {
        return mailSenderProvider.getIfAvailable() != null
                && from != null && !from.isBlank();
    }

    /** メール送信できたら true。SMTP未設定・送信失敗時は false（招待URL自体は有効）。 */
    public boolean sendInvite(String email, String inviteUrl) {
        if (!isConfigured()) {
            log.warn("招待メール未送信: SMTP または app.mail.from が未設定です");
            return false;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(email);
            message.setSubject("【勤怠システム】初期設定のご案内");
            message.setText(buildInviteBody(email, inviteUrl));
            sender.send(message);
            log.info("招待メールを送信しました: {}", email);
            return true;
        } catch (Exception e) {
            log.error("招待メール送信に失敗しました: {}", email, e);
            return false;
        }
    }

    /** 招待メールの定型文 */
    public static String buildInviteBody(String email, String inviteUrl) {
        return """
                %s 様

                勤怠システムへご招待いたします。
                下記のURLより、初回の初期設定をお願いいたします。

                ────────────────
                ■ 初期設定URL
                %s
                ────────────────

                【設定していただく内容】
                ・ユーザーID（ログインID）
                ・表示名
                ・パスワード

                【注意事項】
                ・URLの有効期限は発行から72時間です
                ・期限切れの場合は、管理者へ再招待をご依頼ください
                ・このメールに心当たりがない場合は、破棄してください

                設定完了後は、ログイン画面からユーザーIDとパスワードでご利用いただけます。

                ────────────────
                勤怠システム
                """.formatted(email, inviteUrl);
    }
}
