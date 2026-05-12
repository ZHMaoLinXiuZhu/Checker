package cobolcheck;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * COBOLソースファイルを解析し、データ項目定義とMOVE文を抽出するパーサー。
 */
public class CobolParser {

    // データ項目定義のパターン (レベル番号 項目名 PIC句 USAGE句 を抽出)
    private static final Pattern DATA_ITEM_PATTERN = Pattern.compile(
            "^\\s*(\\d{1,2})\\s+([A-Za-z0-9][A-Za-z0-9-]*)\\s*(.*?)\\s*\\.\\s*$",
            Pattern.CASE_INSENSITIVE);

    // PIC/PICTURE句のパターン
    private static final Pattern PIC_PATTERN = Pattern.compile(
            "(?:PIC|PICTURE)\\s+IS\\s+([^\\s.]+)|(?:PIC|PICTURE)\\s+([^\\s.]+)",
            Pattern.CASE_INSENSITIVE);

    // USAGE句のパターン
    private static final Pattern USAGE_PATTERN = Pattern.compile(
            "(?:USAGE\\s+IS\\s+|USAGE\\s+)?(COMP-3|COMPUTATIONAL-3|PACKED-DECIMAL|COMP-4|COMPUTATIONAL-4|COMP|COMPUTATIONAL|BINARY|DISPLAY)",
            Pattern.CASE_INSENSITIVE);

    // MOVE文のパターン
    private static final Pattern MOVE_PATTERN = Pattern.compile(
            "^\\s*MOVE\\s+(.+?)\\s+TO\\s+(.+?)\\s*\\.?\\s*$",
            Pattern.CASE_INSENSITIVE);

    // COBOL固定形式のカラム位置
    private static final int INDICATOR_COLUMN = 6; // 0-based, column 7
    private static final int CODE_START_COLUMN = 7; // 0-based, column 8
    private static final int CODE_END_COLUMN = 72;  // 0-based, column 73

    private final Map<String, CobolDataItem> dataItems = new LinkedHashMap<>();
    private final List<MoveStatement> moveStatements = new ArrayList<>();
    private final Charset charset;

    public CobolParser(Charset charset) {
        this.charset = charset;
    }

    public CobolParser() {
        this(Charset.defaultCharset());
    }

    /** 実際に使用された文字コード。 */
    private Charset usedCharset;

    /**
     * COBOLソースファイルを解析する。
     * 指定文字コードで読み込み失敗した場合、UTF-8 → MS932 → ISO-8859-1 の順でフォールバックする。
     */
    public void parse(Path filePath) throws IOException {
        List<String> rawLines = readLinesWithFallback(filePath);
        List<String> processedLines = preprocessLines(rawLines);
        parseDataItems(processedLines, rawLines);
        parseMoveStatements(processedLines, rawLines);
    }

    /**
     * 指定文字コードで読み込みを試み、失敗時はフォールバックする。
     */
    private List<String> readLinesWithFallback(Path filePath) throws IOException {
        // まず指定された文字コードで試行
        try {
            List<String> lines = Files.readAllLines(filePath, charset);
            usedCharset = charset;
            return lines;
        } catch (CharacterCodingException e) {
            // フォールバック
        }

        // フォールバック候補
        String[] fallbacks = {"UTF-8", "MS932", "Shift_JIS", "ISO-8859-1"};
        for (String csName : fallbacks) {
            try {
                Charset fallbackCs = Charset.forName(csName);
                if (fallbackCs.equals(charset)) continue; // 既に試した
                List<String> lines = Files.readAllLines(filePath, fallbackCs);
                usedCharset = fallbackCs;
                return lines;
            } catch (CharacterCodingException e2) {
                // 次の候補へ
            }
        }

        // 全て失敗した場合はISO-8859-1（バイト透過）で強制読み込み
        usedCharset = Charset.forName("ISO-8859-1");
        return Files.readAllLines(filePath, usedCharset);
    }

    /**
     * 実際に使用された文字コードを返す。
     */
    public Charset getUsedCharset() {
        return usedCharset;
    }

    /**
     * 前処理：固定形式のカラム処理、コメント除去、継続行の結合を行う。
     */
    private List<String> preprocessLines(List<String> rawLines) {
        List<String> result = new ArrayList<>();
        boolean isFixedFormat = detectFixedFormat(rawLines);

        for (int i = 0; i < rawLines.size(); i++) {
            String line = rawLines.get(i);

            if (isFixedFormat) {
                // 固定形式の処理
                if (line.length() <= INDICATOR_COLUMN) {
                    result.add("");
                    continue;
                }
                char indicator = line.charAt(INDICATOR_COLUMN);
                if (indicator == '*' || indicator == '/' || indicator == 'D' || indicator == 'd') {
                    result.add(""); // コメント行
                    continue;
                }
                int endCol = Math.min(line.length(), CODE_END_COLUMN);
                String codePart = line.substring(CODE_START_COLUMN, endCol);

                if (indicator == '-') {
                    // 継続行: 前の行に結合
                    if (!result.isEmpty()) {
                        int lastIdx = result.size() - 1;
                        String prevLine = result.get(lastIdx);
                        // 継続行の先頭空白を除去して結合
                        result.set(lastIdx, prevLine + codePart.replaceFirst("^\\s+", ""));
                    } else {
                        result.add(codePart);
                    }
                    continue;
                }
                result.add(codePart);
            } else {
                // 自由形式の処理
                String trimmed = line.trim();
                if (trimmed.startsWith("*>") || trimmed.isEmpty()) {
                    result.add("");
                    continue;
                }
                result.add(trimmed);
            }
        }
        return result;
    }

    /**
     * 固定形式かどうかを判定する（単純なヒューリスティック）。
     */
    private boolean detectFixedFormat(List<String> lines) {
        int fixedCount = 0;
        int totalChecked = 0;
        for (String line : lines) {
            if (line.length() >= 7 && totalChecked < 50) {
                // シーケンス番号カラム（1-6）が数字または空白かチェック
                String seqArea = line.substring(0, 6);
                if (seqArea.matches("^[0-9 ]{6}$")) {
                    fixedCount++;
                }
                totalChecked++;
            }
        }
        return totalChecked > 0 && (double) fixedCount / totalChecked > 0.5;
    }

    /**
     * データ項目定義を解析する。
     */
    private void parseDataItems(List<String> processedLines, List<String> rawLines) {
        boolean inDataDivision = false;
        boolean inProcedureDivision = false;

        // 複数行にまたがるデータ項目定義を結合するためのバッファ
        StringBuilder buffer = new StringBuilder();
        int startLineNum = 0;

        for (int i = 0; i < processedLines.size(); i++) {
            String line = processedLines.get(i).trim();
            if (line.isEmpty()) continue;

            String upperLine = line.toUpperCase();

            if (upperLine.contains("DATA DIVISION")) {
                inDataDivision = true;
                continue;
            }
            if (upperLine.contains("PROCEDURE DIVISION")) {
                inDataDivision = false;
                inProcedureDivision = true;
                // バッファに残ったものを処理
                if (buffer.length() > 0) {
                    processDataItemLine(buffer.toString(), startLineNum);
                    buffer.setLength(0);
                }
                continue;
            }

            if (inDataDivision) {
                if (upperLine.startsWith("01 ") || upperLine.startsWith("01\t")
                        || upperLine.matches("^\\d{1,2}\\s+.*")) {
                    // 新しいデータ項目の開始 — 前のバッファを処理
                    if (buffer.length() > 0) {
                        processDataItemLine(buffer.toString(), startLineNum);
                        buffer.setLength(0);
                    }
                    startLineNum = i + 1; // 1-based行番号
                }

                if (buffer.length() > 0) {
                    buffer.append(" ");
                }
                buffer.append(line);

                // ピリオドで終了したら処理
                if (line.endsWith(".")) {
                    processDataItemLine(buffer.toString(), startLineNum);
                    buffer.setLength(0);
                }
            }
        }
        // 残りのバッファを処理
        if (buffer.length() > 0) {
            processDataItemLine(buffer.toString(), startLineNum);
        }
    }

    /**
     * 1つのデータ項目定義行を解析してdataItemsマップに登録する。
     */
    private void processDataItemLine(String line, int lineNumber) {
        Matcher matcher = DATA_ITEM_PATTERN.matcher(line);
        if (!matcher.matches()) {
            return;
        }

        int level;
        try {
            level = Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException e) {
            return;
        }

        // レベル66, 88は対象外
        if (level == 66 || level == 88) {
            return;
        }

        String name = matcher.group(2).toUpperCase();
        String rest = matcher.group(3);

        // FILLER項目はスキップ
        if ("FILLER".equals(name)) {
            return;
        }

        // PIC句の抽出
        String picture = null;
        Matcher picMatcher = PIC_PATTERN.matcher(rest);
        if (picMatcher.find()) {
            picture = picMatcher.group(1) != null ? picMatcher.group(1) : picMatcher.group(2);
        }

        // USAGE句の抽出
        String usage = null;
        Matcher usageMatcher = USAGE_PATTERN.matcher(rest);
        if (usageMatcher.find()) {
            usage = usageMatcher.group(1).toUpperCase();
        }

        // データ型の決定
        DataType dataType = determineDataType(level, picture, usage);

        CobolDataItem item = new CobolDataItem(level, name, picture, dataType, lineNumber);
        dataItems.put(name, item);
    }

    /**
     * PIC句とUSAGE句からデータ型を決定する。
     */
    private DataType determineDataType(int level, String picture, String usage) {
        // PIC句がない場合 → 集団項目 → 英数字型
        if (picture == null || picture.isEmpty()) {
            return DataType.ALPHANUMERIC;
        }

        String upperPic = picture.toUpperCase();

        // PIC句が英数字型 (X, A, B, またはそれらの組み合わせ) かどうか
        boolean isAlphanumericPic = isAlphanumericPicture(upperPic);

        if (isAlphanumericPic) {
            return DataType.ALPHANUMERIC;
        }

        // 数字型PIC (9, S9, V, P などを含む)
        if (usage != null) {
            switch (usage) {
                case "COMP-3":
                case "COMPUTATIONAL-3":
                case "PACKED-DECIMAL":
                    return DataType.NUMERIC_COMP3;
                case "COMP":
                case "COMP-4":
                case "COMPUTATIONAL":
                case "COMPUTATIONAL-4":
                case "BINARY":
                    return DataType.NUMERIC_COMP;
                case "DISPLAY":
                    return DataType.NUMERIC_DISPLAY;
                default:
                    break;
            }
        }

        // USAGE指定なし → DISPLAY
        return DataType.NUMERIC_DISPLAY;
    }

    /**
     * PIC句が英数字型かどうかを判定する。
     */
    private boolean isAlphanumericPicture(String picture) {
        // 数字関連文字 (9, S, V, P) を含むかチェック
        // X, A, B のみなら英数字型
        String cleaned = picture.replaceAll("[()0-9]", "");
        for (char c : cleaned.toCharArray()) {
            if (c == '9' || c == 'S' || c == 'V' || c == 'P' || c == '+' || c == '-'
                    || c == 'Z' || c == '*' || c == '$') {
                return false;
            }
        }
        return cleaned.contains("X") || cleaned.contains("A") || cleaned.contains("B")
                || cleaned.contains("N");
    }

    /**
     * MOVE文を解析する。
     */
    private void parseMoveStatements(List<String> processedLines, List<String> rawLines) {
        boolean inProcedureDivision = false;

        // 複数行にまたがるMOVE文を結合するためのバッファ
        StringBuilder buffer = new StringBuilder();
        int startLineNum = 0;

        for (int i = 0; i < processedLines.size(); i++) {
            String line = processedLines.get(i).trim();
            if (line.isEmpty()) continue;

            String upperLine = line.toUpperCase();

            if (upperLine.contains("PROCEDURE DIVISION")) {
                inProcedureDivision = true;
                continue;
            }

            if (!inProcedureDivision) continue;

            // MOVE文の開始を検出
            if (upperLine.startsWith("MOVE ") || upperLine.startsWith("MOVE\t")) {
                if (buffer.length() > 0) {
                    // 前のバッファを処理（ピリオドなしで終わっていた場合）
                    processMoveStatement(buffer.toString(), startLineNum);
                    buffer.setLength(0);
                }
                startLineNum = i + 1; // 1-based
            }

            if (buffer.length() > 0 || upperLine.startsWith("MOVE ") || upperLine.startsWith("MOVE\t")) {
                if (buffer.length() > 0) {
                    buffer.append(" ");
                }
                buffer.append(line);

                // ピリオドで終了
                if (line.endsWith(".")) {
                    processMoveStatement(buffer.toString(), startLineNum);
                    buffer.setLength(0);
                }
            }
        }

        if (buffer.length() > 0) {
            processMoveStatement(buffer.toString(), startLineNum);
        }
    }

    /**
     * 1つのMOVE文を解析してmoveStatementsリストに追加する。
     */
    private void processMoveStatement(String line, int lineNumber) {
        // 末尾のピリオドを除去
        String cleanLine = line.replaceAll("\\.$", "").trim();

        Matcher matcher = MOVE_PATTERN.matcher(cleanLine + ".");
        if (!matcher.matches()) {
            return;
        }

        String sourceRaw = matcher.group(1).trim();
        String destRaw = matcher.group(2).trim();
        // 末尾ピリオド除去
        if (destRaw.endsWith(".")) {
            destRaw = destRaw.substring(0, destRaw.length() - 1).trim();
        }

        // MOVE CORRESPONDING / MOVE CORR は対象外
        if (sourceRaw.toUpperCase().startsWith("CORRESPONDING")
                || sourceRaw.toUpperCase().startsWith("CORR ")) {
            return;
        }

        // 送り先は空白区切りで複数指定可能
        List<String> destinations = splitDestinations(destRaw);

        MoveStatement stmt = new MoveStatement(sourceRaw, destinations, lineNumber, line.trim());
        moveStatements.add(stmt);
    }

    /**
     * MOVE文の送り先フィールドを分割する。
     * "WS-A WS-B WS-C" → ["WS-A", "WS-B", "WS-C"]
     * 部分参照 "WS-A(1:5)" も考慮する。
     */
    private List<String> splitDestinations(String destRaw) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int parenDepth = 0;

        for (int i = 0; i < destRaw.length(); i++) {
            char c = destRaw.charAt(i);
            if (c == '(') {
                parenDepth++;
                current.append(c);
            } else if (c == ')') {
                parenDepth--;
                current.append(c);
            } else if ((c == ' ' || c == '\t') && parenDepth == 0) {
                String token = current.toString().trim();
                if (!token.isEmpty()) {
                    result.add(token);
                }
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        String last = current.toString().trim();
        if (!last.isEmpty()) {
            result.add(last);
        }
        return result;
    }

    /**
     * フィールド名からデータ型を解決する。
     * 部分参照やリテラル、表意定数も考慮する。
     */
    public DataType resolveFieldType(String fieldRef) {
        if (fieldRef == null || fieldRef.isEmpty()) {
            return DataType.UNKNOWN;
        }

        String upper = fieldRef.toUpperCase().trim();

        // 表意定数の判定
        if ("SPACES".equals(upper) || "SPACE".equals(upper)
                || "HIGH-VALUES".equals(upper) || "HIGH-VALUE".equals(upper)
                || "LOW-VALUES".equals(upper) || "LOW-VALUE".equals(upper)
                || "QUOTE".equals(upper) || "QUOTES".equals(upper)
                || "ALL".equals(upper.split("\\s+")[0])) {
            return DataType.ALPHANUMERIC;
        }
        if ("ZEROS".equals(upper) || "ZEROES".equals(upper) || "ZERO".equals(upper)) {
            return DataType.NUMERIC_DISPLAY;
        }

        // 文字列リテラル ('...') の判定
        if (upper.startsWith("'") || upper.startsWith("\"")) {
            return DataType.ALPHANUMERIC;
        }

        // 数値リテラルの判定
        if (upper.matches("^[+-]?\\d+(\\.\\d+)?$")) {
            return DataType.NUMERIC_DISPLAY;
        }

        // 部分参照の判定 (例: WS-FIELD(1:5))
        if (upper.contains("(") && upper.contains(":")) {
            return DataType.ALPHANUMERIC;
        }

        // 添え字付きの場合、フィールド名部分を取り出す (例: WS-TABLE(IDX))
        String baseName = upper;
        if (upper.contains("(")) {
            baseName = upper.substring(0, upper.indexOf('(')).trim();
        }

        // OF/IN句がある場合 (例: WS-FIELD OF WS-GROUP)
        if (baseName.contains(" OF ") || baseName.contains(" IN ")) {
            String[] parts = baseName.split("\\s+(?:OF|IN)\\s+");
            baseName = parts[0].trim();
        }

        // データ項目定義から型を取得
        CobolDataItem item = dataItems.get(baseName);
        if (item != null) {
            return item.getDataType();
        }

        return DataType.UNKNOWN;
    }

    public Map<String, CobolDataItem> getDataItems() {
        return dataItems;
    }

    public List<MoveStatement> getMoveStatements() {
        return moveStatements;
    }
}
