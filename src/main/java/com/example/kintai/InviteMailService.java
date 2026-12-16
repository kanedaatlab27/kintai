package com.example.kintai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;
import java.util.Properties;

@Service
public class InviteMailService {
    private static final Logger log = LoggerFactory.getLogger(InviteMailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final Environment env;
    private volatile JavaMailSender fallbackSender;

    public InviteMailService(ObjectProvider<JavaMailSender> mailSenderProvider, Environment env) {
        this.mailSenderProvider = mailSenderProvider;
        this.env = env;
    }

    public boolean isConfigured() {
        return sender() != null && !fromAddress().isBlank();
    }

    /** メール送信できたら true。SMTP未設定・送信失敗時は false（招待URL自体は有効）。 */
    public boolean sendInvite(String email, String inviteUrl) {
        JavaMailSender sender = sender();
        String from = fromAddress();
        if (sender == null || from.isBlank()) {
            log.warn("招待メール未送信: {}", missingReason());
            return false;
        }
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

    @EventListener(ApplicationReadyEvent.class)
    public void logMailStatus() {
        if (isConfigured()) {
            log.info("招待メール: 設定済み（from={}, host={}）", fromAddress(), host());
        } else {
            log.warn("招待メール: 未設定 — {}", missingReason());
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

    private JavaMailSender sender() {
        JavaMailSender existing = mailSenderProvider.getIfAvailable();
        if (existing != null) {
            return existing;
        }
        String host = host();
        if (host.isBlank()) {
            return null;
        }
        JavaMailSender fallback = fallbackSender;
        if (fallback == null) {
            synchronized (this) {
                if (fallbackSender == null) {
                    fallbackSender = buildSender(host);
                }
                fallback = fallbackSender;
            }
        }
        return fallback;
    }

    private JavaMailSenderImpl buildSender(String host) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(host);
        sender.setPort(port());
        sender.setUsername(firstNonBlank(
                env.getProperty("spring.mail.username"),
                env.getProperty("SPRING_MAIL_USERNAME")));
        sender.setPassword(firstNonBlank(
                env.getProperty("spring.mail.password"),
                env.getProperty("SPRING_MAIL_PASSWORD")));
        Properties props = sender.getJavaMailProperties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        return sender;
    }

    private String fromAddress() {
        return firstNonBlank(
                env.getProperty("app.mail.from"),
                env.getProperty("APP_MAIL_FROM"));
    }

    private String host() {
        return firstNonBlank(
                env.getProperty("spring.mail.host"),
                env.getProperty("SPRING_MAIL_HOST"));
    }

    private int port() {
        String raw = firstNonBlank(
                env.getProperty("spring.mail.port"),
                env.getProperty("SPRING_MAIL_PORT"));
        if (raw.isBlank()) {
            return 587;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return 587;
        }
    }

    private String missingReason() {
        StringBuilder reason = new StringBuilder();
        if (host().isBlank()) {
            reason.append("SPRING_MAIL_HOST がありません。");
        }
        if (fromAddress().isBlank()) {
            reason.append("APP_MAIL_FROM がありません。");
        }
        if (sender() == null && !host().isBlank()) {
            reason.append("メール送信部品を作れませんでした。");
        }
        if (reason.isEmpty()) {
            return "SMTP設定を確認してください";
        }
        return reason.toString();
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return "";
    }
}
