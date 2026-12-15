package com.example.kintai;

import jakarta.persistence.*;

@Entity
@Table(name = "app_users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String loginId;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String displayName;

    /** 招待時のメール（稼働者）。ログインIDとは別 */
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    /** 担当者（稼働者のみ。管理者日次申請の絞り込みに使う） */
    @Enumerated(EnumType.STRING)
    private Supervisor supervisor;

    /** 緊急連絡先：続柄 */
    private String emergencyRelation;

    /** 緊急連絡先：電話番号 */
    private String emergencyPhone;

    public Long getId() { return id; }
    public String getLoginId() { return loginId; }
    public void setLoginId(String loginId) { this.loginId = loginId; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public Supervisor getSupervisor() { return supervisor; }
    public void setSupervisor(Supervisor supervisor) { this.supervisor = supervisor; }
    public String getEmergencyRelation() { return emergencyRelation; }
    public void setEmergencyRelation(String emergencyRelation) { this.emergencyRelation = emergencyRelation; }
    public String getEmergencyPhone() { return emergencyPhone; }
    public void setEmergencyPhone(String emergencyPhone) { this.emergencyPhone = emergencyPhone; }

    public boolean hasEmergencyContact() {
        return emergencyRelation != null && !emergencyRelation.isBlank()
                && emergencyPhone != null && !emergencyPhone.isBlank();
    }
}
