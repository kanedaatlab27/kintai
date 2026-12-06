package com.example.kintai;

/** 管理者日次申請：稼働者ごとの承認待ち件数 */
public class WorkerPending {
    private final User user;
    private final long pendingCount;

    public WorkerPending(User user, long pendingCount) {
        this.user = user;
        this.pendingCount = pendingCount;
    }

    public User getUser() { return user; }
    public long getPendingCount() { return pendingCount; }
}
