package cobolcheck;

import java.util.List;

/**
 * COBOL MOVE文を表すクラス。
 */
public class MoveStatement {

    private final String sourceField;
    private final List<String> destinationFields;
    private final int lineNumber;
    private final String originalText;

    public MoveStatement(String sourceField, List<String> destinationFields,
                         int lineNumber, String originalText) {
        this.sourceField = sourceField;
        this.destinationFields = destinationFields;
        this.lineNumber = lineNumber;
        this.originalText = originalText;
    }

    public String getSourceField() {
        return sourceField;
    }

    public List<String> getDestinationFields() {
        return destinationFields;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public String getOriginalText() {
        return originalText;
    }

    @Override
    public String toString() {
        return String.format("[行:%d] %s", lineNumber, originalText);
    }
}
