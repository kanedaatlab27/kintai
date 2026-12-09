package com.example.kintai;

/** 管理者の日次申請で選ぶ担当者 */
public enum Supervisor {
    TAKI("滝"),
    MITA("三田"),
    TORII("鳥居"),
    KAWAHARA("川原"),
    ITO("伊藤"),
    ICHIKAWA("市川"),
    KANEDA("金田");

    private final String label;

    Supervisor(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
