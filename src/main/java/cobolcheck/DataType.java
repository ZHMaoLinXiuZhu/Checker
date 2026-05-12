package cobolcheck;

/**
 * COBOLデータ項目のデータ型を表す列挙型。
 */
public enum DataType {

    /** 英数字型 (PIC X, PIC A, 集団項目, 部分参照) */
    ALPHANUMERIC("英数字"),

    /** 数字表示型 (PIC 9, USAGE DISPLAY) */
    NUMERIC_DISPLAY("数字(DISPLAY)"),

    /** 数字バイナリ型 (PIC 9 COMP / COMP-4 / BINARY) */
    NUMERIC_COMP("数字(COMP)"),

    /** 数字パック10進型 (PIC 9 COMP-3 / PACKED-DECIMAL) */
    NUMERIC_COMP3("数字(COMP-3)"),

    /** 不明 (定義が見つからない場合) */
    UNKNOWN("不明");

    private final String displayName;

    DataType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * 内部数字型かどうかを判定する (COMP または COMP-3)。
     */
    public boolean isInternalNumeric() {
        return this == NUMERIC_COMP || this == NUMERIC_COMP3;
    }

    /**
     * 数字型かどうかを判定する。
     */
    public boolean isNumeric() {
        return this == NUMERIC_DISPLAY || this == NUMERIC_COMP || this == NUMERIC_COMP3;
    }
}
