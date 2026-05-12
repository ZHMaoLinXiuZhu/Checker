package cobolcheck;

/**
 * MOVE文チェック結果を表すクラス。
 */
public class CheckResult {

    public enum Severity {
        ERROR("エラー"),
        WARNING("警告");

        private final String displayName;

        Severity(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    private final Severity severity;
    private final int lineNumber;
    private final String sourceField;
    private final DataType sourceType;
    private final String destinationField;
    private final DataType destinationType;
    private final String message;
    private final String originalText;

    public CheckResult(Severity severity, int lineNumber,
                       String sourceField, DataType sourceType,
                       String destinationField, DataType destinationType,
                       String message, String originalText) {
        this.severity = severity;
        this.lineNumber = lineNumber;
        this.sourceField = sourceField;
        this.sourceType = sourceType;
        this.destinationField = destinationField;
        this.destinationType = destinationType;
        this.message = message;
        this.originalText = originalText;
    }

    public Severity getSeverity() {
        return severity;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public String getSourceField() {
        return sourceField;
    }

    public DataType getSourceType() {
        return sourceType;
    }

    public String getDestinationField() {
        return destinationField;
    }

    public DataType getDestinationType() {
        return destinationType;
    }

    public String getMessage() {
        return message;
    }

    public String getOriginalText() {
        return originalText;
    }

    @Override
    public String toString() {
        return String.format("[%s] 行:%d %s -> %s : 送り側=%s(%s), 受け側=%s(%s) : %s",
                severity.getDisplayName(),
                lineNumber,
                sourceField, destinationField,
                sourceType.getDisplayName(), sourceField,
                destinationType.getDisplayName(), destinationField,
                message);
    }
}
