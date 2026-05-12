package cobolcheck;

import java.util.ArrayList;
import java.util.List;

/**
 * MOVE文の送り側と受け側のデータ型互換性をチェックするクラス。
 *
 * チェックルール:
 *   9(9)         ⇔ X       → OK  (数字DISPLAY型と英数字型は互換)
 *   9(9) COMP    ⇔ X       → NG  (バイナリ数字型と英数字型は非互換)
 *   9(9) COMP-3  ⇔ X       → NG  (パック10進型と英数字型は非互換)
 *   集団項目                → X型として扱う
 *   部分参照                → X型として扱う
 */
public class MoveChecker {

    private final CobolParser parser;

    public MoveChecker(CobolParser parser) {
        this.parser = parser;
    }

    /**
     * 全MOVE文をチェックし、結果リストを返す。
     */
    public List<CheckResult> checkAll() {
        List<CheckResult> results = new ArrayList<>();

        for (MoveStatement stmt : parser.getMoveStatements()) {
            String source = stmt.getSourceField();
            DataType sourceType = parser.resolveFieldType(source);

            for (String dest : stmt.getDestinationFields()) {
                DataType destType = parser.resolveFieldType(dest);
                CheckResult result = checkCompatibility(
                        stmt.getLineNumber(), source, sourceType, dest, destType, stmt.getOriginalText());
                if (result != null) {
                    results.add(result);
                }
            }
        }
        return results;
    }

    /**
     * 送り側と受け側のデータ型互換性をチェックする。
     * 非互換の場合はCheckResultを返し、問題なければnullを返す。
     */
    private CheckResult checkCompatibility(int lineNumber,
                                           String sourceField, DataType sourceType,
                                           String destField, DataType destType,
                                           String originalText) {
        // どちらかがUNKNOWNの場合はチェックスキップ
        if (sourceType == DataType.UNKNOWN || destType == DataType.UNKNOWN) {
            return null;
        }

        // 同じ型同士は常にOK
        if (sourceType == destType) {
            return null;
        }

        // 数字型同士 (DISPLAY, COMP, COMP-3) はOK
        if (sourceType.isNumeric() && destType.isNumeric()) {
            return null;
        }

        // 英数字型と数字DISPLAY型はOK
        if (sourceType == DataType.ALPHANUMERIC && destType == DataType.NUMERIC_DISPLAY) {
            return null;
        }
        if (sourceType == DataType.NUMERIC_DISPLAY && destType == DataType.ALPHANUMERIC) {
            return null;
        }

        // 英数字型 ⇔ 内部数字型 (COMP, COMP-3) はNG
        if ((sourceType == DataType.ALPHANUMERIC && destType.isInternalNumeric())
                || (sourceType.isInternalNumeric() && destType == DataType.ALPHANUMERIC)) {
            String message = String.format(
                    "内部数字型(%s)と英数字型の間のMOVEは不正です",
                    sourceType.isInternalNumeric() ? sourceType.getDisplayName() : destType.getDisplayName());
            return new CheckResult(
                    CheckResult.Severity.ERROR,
                    lineNumber,
                    sourceField, sourceType,
                    destField, destType,
                    message,
                    originalText);
        }

        return null;
    }
}
