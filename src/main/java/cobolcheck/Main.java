package cobolcheck;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * COBOL MOVE文 型チェックツール メインクラス。
 *
 * 使い方:
 *   java cobolcheck.Main <COBOLファイルまたはディレクトリ> [文字コード] [出力ファイル]
 *
 * 引数:
 *   第1引数: チェック対象のCOBOLファイルパスまたはディレクトリパス (必須)
 *   第2引数: 文字コード (省略時: MS932)
 *   第3引数: 結果出力ファイルパス (省略時: 標準出力)
 */
public class Main {

    private static final String DEFAULT_CHARSET = "MS932";
    private static final String[] COBOL_EXTENSIONS = {".cbl", ".cob", ".cobol", ".CBL", ".COB", ".COBOL"};

    public static void main(String[] args) {
        if (args.length < 1) {
            printUsage();
            System.exit(1);
        }

        String targetPath = args[0];
        String charsetName = args.length >= 2 ? args[1] : DEFAULT_CHARSET;
        String outputPath = args.length >= 3 ? args[2] : null;

        Charset charset;
        try {
            charset = Charset.forName(charsetName);
        } catch (Exception e) {
            System.err.println("エラー: 不正な文字コード: " + charsetName);
            System.exit(1);
            return;
        }

        Path target = Paths.get(targetPath);
        if (!Files.exists(target)) {
            System.err.println("エラー: ファイルまたはディレクトリが存在しません: " + targetPath);
            System.exit(1);
            return;
        }

        // チェック対象ファイルの収集
        List<Path> cobolFiles = new ArrayList<>();
        if (Files.isDirectory(target)) {
            collectCobolFiles(target, cobolFiles);
        } else {
            cobolFiles.add(target);
        }

        if (cobolFiles.isEmpty()) {
            System.out.println("チェック対象のCOBOLファイルが見つかりませんでした。");
            return;
        }

        // 出力先の決定
        PrintWriter writer;
        boolean fileOutput = false;
        try {
            if (outputPath != null) {
                writer = new PrintWriter(Files.newBufferedWriter(Paths.get(outputPath), charset));
                fileOutput = true;
            } else {
                writer = new PrintWriter(System.out, true);
            }
        } catch (IOException e) {
            System.err.println("エラー: 出力ファイルを開けません: " + outputPath);
            System.exit(1);
            return;
        }

        try {
            int totalErrors = 0;
            int totalFiles = 0;
            int errorFiles = 0;

            writer.println("==========================================================");
            writer.println("  COBOL MOVE文 型チェックレポート");
            writer.println("==========================================================");
            writer.println();

            for (Path file : cobolFiles) {
                totalFiles++;
                try {
                    List<CheckResult> results = checkFile(file, charset, writer);
                    if (!results.isEmpty()) {
                        errorFiles++;
                        totalErrors += results.size();
                    }
                } catch (IOException e) {
                    writer.println("[エラー] ファイル読み込み失敗: " + file);
                    writer.println("  原因: " + e.getMessage());
                    writer.println();
                }
            }

            // サマリ出力
            writer.println("==========================================================");
            writer.println("  チェックサマリ");
            writer.println("==========================================================");
            writer.println("  チェックファイル数 : " + totalFiles);
            writer.println("  エラーファイル数   : " + errorFiles);
            writer.println("  エラー総数         : " + totalErrors);
            writer.println("==========================================================");

            writer.flush();
        } finally {
            if (fileOutput) {
                writer.close();
            }
        }
    }

    /**
     * 1ファイルをチェックし、結果を出力する。
     */
    private static List<CheckResult> checkFile(Path file, Charset charset, PrintWriter writer)
            throws IOException {
        writer.println("----------------------------------------------------------");
        writer.println("ファイル: " + file.toAbsolutePath());
        writer.println("----------------------------------------------------------");

        CobolParser parser = new CobolParser(charset);
        parser.parse(file);

        // データ項目定義一覧の出力
        Map<String, CobolDataItem> dataItems = parser.getDataItems();
        writer.println("  [データ項目定義] " + dataItems.size() + "件");
        for (CobolDataItem item : dataItems.values()) {
            writer.println("    " + item);
        }
        writer.println();

        // MOVE文一覧の出力
        List<MoveStatement> moves = parser.getMoveStatements();
        writer.println("  [MOVE文] " + moves.size() + "件");
        for (MoveStatement stmt : moves) {
            writer.println("    " + stmt);
        }
        writer.println();

        // チェック実行
        MoveChecker checker = new MoveChecker(parser);
        List<CheckResult> results = checker.checkAll();

        if (results.isEmpty()) {
            writer.println("  [チェック結果] 問題なし");
        } else {
            writer.println("  [チェック結果] " + results.size() + "件のエラー");
            for (CheckResult result : results) {
                writer.println("    " + result);
                writer.println("      MOVE文: " + result.getOriginalText());
            }
        }
        writer.println();

        return results;
    }

    /**
     * ディレクトリからCOBOLファイルを再帰的に収集する。
     */
    private static void collectCobolFiles(Path dir, List<Path> result) {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path entry : stream) {
                if (Files.isDirectory(entry)) {
                    collectCobolFiles(entry, result);
                } else {
                    String name = entry.getFileName().toString();
                    for (String ext : COBOL_EXTENSIONS) {
                        if (name.endsWith(ext)) {
                            result.add(entry);
                            break;
                        }
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("警告: ディレクトリ読み込みエラー: " + dir + " - " + e.getMessage());
        }
    }

    private static void printUsage() {
        System.out.println("COBOL MOVE文 型チェックツール");
        System.out.println();
        System.out.println("使い方:");
        System.out.println("  java cobolcheck.Main <COBOLファイルまたはディレクトリ> [文字コード] [出力ファイル]");
        System.out.println();
        System.out.println("引数:");
        System.out.println("  第1引数: チェック対象のCOBOLファイルパスまたはディレクトリパス (必須)");
        System.out.println("  第2引数: 文字コード (省略時: MS932)");
        System.out.println("  第3引数: 結果出力ファイルパス (省略時: 標準出力)");
        System.out.println();
        System.out.println("チェックルール:");
        System.out.println("  9(9)         ⇔ X       → OK  (数字DISPLAY型と英数字型)");
        System.out.println("  9(9) COMP    ⇔ X       → NG  (バイナリ数字型と英数字型)");
        System.out.println("  9(9) COMP-3  ⇔ X       → NG  (パック10進型と英数字型)");
        System.out.println("  集団項目     →            X型として扱う");
        System.out.println("  部分参照     →            X型として扱う");
    }
}
