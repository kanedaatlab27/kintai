package com.example.kintai;

/** 管理者日次申請：担当者ごとの承認待ち件数 */
public class SupervisorPending {
    private final Supervisor supervisor;
    private final long pendingCount;

    public SupervisorPending(Supervisor supervisor, long pendingCount) {
        this.supervisor = supervisor;
        this.pendingCount = pendingCount;
    }

    public Supervisor getSupervisor() { return supervisor; }
    public long getPendingCount() { return pendingCount; }
}
