package cobolcheck;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * COBOL MOVE文 型チェックツール Swing UI。
 */
public class MainUI extends JFrame {

    private static final String[] CHARSET_OPTIONS = {"MS932", "UTF-8", "Shift_JIS", "EUC-JP", "ISO-2022-JP"};
    private static final String[] COBOL_EXTENSIONS = {".cbl", ".cob", ".cobol", ".CBL", ".COB", ".COBOL"};

    // --- 入力エリア ---
    private JTextField targetPathField;
    private JComboBox<String> charsetCombo;

    // --- データ項目テーブル ---
    private DefaultTableModel dataItemTableModel;
    private JTable dataItemTable;
    private JLabel dataItemCountLabel;

    // --- MOVE文テーブル ---
    private DefaultTableModel moveTableModel;
    private JTable moveTable;
    private JLabel moveCountLabel;

    // --- チェック結果テーブル ---
    private DefaultTableModel resultTableModel;
    private JTable resultTable;
    private JLabel resultCountLabel;

    // --- サマリ ---
    private JLabel summaryLabel;

    // --- ログ ---
    private JTextArea logArea;

    public MainUI() {
        super("COBOL MOVE文 型チェックツール");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        initComponents();
        setMinimumSize(new Dimension(900, 700));
        setSize(1100, 800);
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        JPanel mainPanel = new JPanel(new BorderLayout(5, 5));
        mainPanel.setBorder(new EmptyBorder(8, 8, 8, 8));

        // === 上部: 入力パネル ===
        mainPanel.add(createInputPanel(), BorderLayout.NORTH);

        // === 中央: タブパネル ===
        mainPanel.add(createTabPanel(), BorderLayout.CENTER);

        setContentPane(mainPanel);
    }

    /**
     * 入力パネル（ファイル選択、文字コード、実行ボタン）
     */
    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "チェック対象",
                TitledBorder.LEFT, TitledBorder.TOP));

        // ファイルパス行
        JPanel pathRow = new JPanel(new BorderLayout(5, 0));
        pathRow.add(new JLabel("ファイル/フォルダ: "), BorderLayout.WEST);
        targetPathField = new JTextField();
        targetPathField.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        pathRow.add(targetPathField, BorderLayout.CENTER);

        JPanel pathButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 0));
        JButton fileBtn = new JButton("ファイル...");
        fileBtn.addActionListener(this::onSelectFile);
        JButton dirBtn = new JButton("フォルダ...");
        dirBtn.addActionListener(this::onSelectDirectory);
        pathButtons.add(fileBtn);
        pathButtons.add(dirBtn);
        pathRow.add(pathButtons, BorderLayout.EAST);

        // オプション行
        JPanel optionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        optionRow.add(new JLabel("文字コード:"));
        charsetCombo = new JComboBox<>(CHARSET_OPTIONS);
        charsetCombo.setEditable(true);
        optionRow.add(charsetCombo);

        JButton runBtn = new JButton("  チェック実行  ") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isPressed() ? new Color(0, 80, 170) :
                            getModel().isRollover() ? new Color(0, 120, 230) :
                            new Color(0, 100, 210));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        runBtn.setFont(runBtn.getFont().deriveFont(Font.BOLD, 14f));
        runBtn.setOpaque(false);
        runBtn.setContentAreaFilled(false);
        runBtn.setBorderPainted(false);
        runBtn.setForeground(Color.WHITE);
        runBtn.setFocusPainted(false);
        runBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        runBtn.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        runBtn.addActionListener(this::onRunCheck);
        optionRow.add(Box.createHorizontalStrut(20));
        optionRow.add(runBtn);

        JButton exportBtn = new JButton("結果を保存...");
        exportBtn.addActionListener(this::onExportResult);
        optionRow.add(exportBtn);

        JButton clearBtn = new JButton("クリア");
        clearBtn.addActionListener(e -> clearAll());
        optionRow.add(clearBtn);

        JPanel top = new JPanel(new BorderLayout());
        top.add(pathRow, BorderLayout.NORTH);
        top.add(optionRow, BorderLayout.SOUTH);
        panel.add(top, BorderLayout.CENTER);

        return panel;
    }

    /**
     * タブパネル（チェック結果、データ項目、MOVE文、ログ）
     */
    private JTabbedPane createTabPanel() {
        JTabbedPane tabs = new JTabbedPane();

        // タブ1: チェック結果
        tabs.addTab("チェック結果", createResultPanel());

        // タブ2: データ項目定義
        tabs.addTab("データ項目定義", createDataItemPanel());

        // タブ3: MOVE文一覧
        tabs.addTab("MOVE文一覧", createMovePanel());

        // タブ4: ログ
        tabs.addTab("ログ", createLogPanel());

        return tabs;
    }

    /**
     * チェック結果パネル
     */
    private JPanel createResultPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(new EmptyBorder(5, 5, 5, 5));

        // サマリラベル
        summaryLabel = new JLabel("チェック未実行");
        summaryLabel.setFont(summaryLabel.getFont().deriveFont(Font.BOLD, 14f));
        summaryLabel.setBorder(new EmptyBorder(5, 5, 5, 5));
        panel.add(summaryLabel, BorderLayout.NORTH);

        // 結果テーブル
        String[] resultCols = {"", "ファイル", "行", "送り側", "送り側型", "受け側", "受け側型", "メッセージ", "MOVE文"};
        resultTableModel = new DefaultTableModel(resultCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        resultTable = new JTable(resultTableModel);
        resultTable.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        resultTable.setRowHeight(22);
        resultTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        resultTable.getColumnModel().getColumn(0).setPreferredWidth(30);  // No.
        resultTable.getColumnModel().getColumn(1).setPreferredWidth(180); // ファイル
        resultTable.getColumnModel().getColumn(2).setPreferredWidth(50);  // 行
        resultTable.getColumnModel().getColumn(3).setPreferredWidth(130); // 送り側
        resultTable.getColumnModel().getColumn(4).setPreferredWidth(100); // 送り側型
        resultTable.getColumnModel().getColumn(5).setPreferredWidth(130); // 受け側
        resultTable.getColumnModel().getColumn(6).setPreferredWidth(100); // 受け側型
        resultTable.getColumnModel().getColumn(7).setPreferredWidth(250); // メッセージ
        resultTable.getColumnModel().getColumn(8).setPreferredWidth(300); // MOVE文

        // エラー行の色付け
        resultTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(new Color(255, 230, 230));
                }
                return c;
            }
        });

        JScrollPane sp = new JScrollPane(resultTable,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        panel.add(sp, BorderLayout.CENTER);

        resultCountLabel = new JLabel("0 件");
        resultCountLabel.setBorder(new EmptyBorder(3, 5, 3, 5));
        panel.add(resultCountLabel, BorderLayout.SOUTH);

        return panel;
    }

    /**
     * データ項目定義パネル
     */
    private JPanel createDataItemPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(new EmptyBorder(5, 5, 5, 5));

        String[] cols = {"", "ファイル", "行", "レベル", "項目名", "PIC句", "データ型"};
        dataItemTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        dataItemTable = new JTable(dataItemTableModel);
        dataItemTable.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        dataItemTable.setRowHeight(22);
        dataItemTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        dataItemTable.getColumnModel().getColumn(0).setPreferredWidth(40);  // No.
        dataItemTable.getColumnModel().getColumn(1).setPreferredWidth(200); // ファイル
        dataItemTable.getColumnModel().getColumn(2).setPreferredWidth(50);  // 行
        dataItemTable.getColumnModel().getColumn(3).setPreferredWidth(60);  // レベル
        dataItemTable.getColumnModel().getColumn(4).setPreferredWidth(200); // 項目名
        dataItemTable.getColumnModel().getColumn(5).setPreferredWidth(180); // PIC句
        dataItemTable.getColumnModel().getColumn(6).setPreferredWidth(120); // データ型

        // データ型ごとに色分け
        dataItemTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    String typeVal = (String) table.getModel().getValueAt(row, 6);
                    if (typeVal != null) {
                        if (typeVal.contains("COMP-3")) {
                            c.setBackground(new Color(255, 240, 220));
                        } else if (typeVal.contains("COMP")) {
                            c.setBackground(new Color(255, 255, 210));
                        } else if (typeVal.contains("DISPLAY")) {
                            c.setBackground(new Color(230, 255, 230));
                        } else {
                            c.setBackground(new Color(230, 240, 255));
                        }
                    } else {
                        c.setBackground(Color.WHITE);
                    }
                }
                return c;
            }
        });

        JScrollPane sp = new JScrollPane(dataItemTable,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        panel.add(sp, BorderLayout.CENTER);

        dataItemCountLabel = new JLabel("0 件");
        dataItemCountLabel.setBorder(new EmptyBorder(3, 5, 3, 5));
        panel.add(dataItemCountLabel, BorderLayout.SOUTH);

        return panel;
    }

    /**
     * MOVE文一覧パネル
     */
    private JPanel createMovePanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(new EmptyBorder(5, 5, 5, 5));

        String[] cols = {"", "ファイル", "行", "送り側", "受け側", "MOVE文"};
        moveTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        moveTable = new JTable(moveTableModel);
        moveTable.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        moveTable.setRowHeight(22);
        moveTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        moveTable.getColumnModel().getColumn(0).setPreferredWidth(40);  // No.
        moveTable.getColumnModel().getColumn(1).setPreferredWidth(200); // ファイル
        moveTable.getColumnModel().getColumn(2).setPreferredWidth(50);  // 行
        moveTable.getColumnModel().getColumn(3).setPreferredWidth(180); // 送り側
        moveTable.getColumnModel().getColumn(4).setPreferredWidth(250); // 受け側
        moveTable.getColumnModel().getColumn(5).setPreferredWidth(400); // MOVE文

        JScrollPane sp = new JScrollPane(moveTable,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        panel.add(sp, BorderLayout.CENTER);

        moveCountLabel = new JLabel("0 件");
        moveCountLabel.setBorder(new EmptyBorder(3, 5, 3, 5));
        panel.add(moveCountLabel, BorderLayout.SOUTH);

        return panel;
    }

    /**
     * ログパネル
     */
    private JPanel createLogPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(new EmptyBorder(5, 5, 5, 5));

        logArea = new JTextArea();
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setEditable(false);
        logArea.setLineWrap(false);
        JScrollPane sp = new JScrollPane(logArea);
        panel.add(sp, BorderLayout.CENTER);

        return panel;
    }

    // ========== イベントハンドラ ==========

    private void onSelectFile(ActionEvent e) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("COBOLファイルを選択");
        chooser.setFileFilter(new FileNameExtensionFilter("COBOLファイル (*.cbl, *.cob, *.cobol)", "cbl", "cob", "cobol"));
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        if (!targetPathField.getText().isEmpty()) {
            chooser.setCurrentDirectory(Paths.get(targetPathField.getText()).getParent().toFile());
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            targetPathField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void onSelectDirectory(ActionEvent e) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("フォルダを選択");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (!targetPathField.getText().isEmpty()) {
            chooser.setCurrentDirectory(Paths.get(targetPathField.getText()).toFile());
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            targetPathField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void onRunCheck(ActionEvent e) {
        String targetPath = targetPathField.getText().trim();
        if (targetPath.isEmpty()) {
            JOptionPane.showMessageDialog(this, "チェック対象のファイルまたはフォルダを指定してください。",
                    "入力エラー", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Path target = Paths.get(targetPath);
        if (!Files.exists(target)) {
            JOptionPane.showMessageDialog(this, "指定されたパスが存在しません:\n" + targetPath,
                    "入力エラー", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String charsetName = (String) charsetCombo.getSelectedItem();
        Charset charset;
        try {
            charset = Charset.forName(charsetName);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "不正な文字コードです: " + charsetName,
                    "入力エラー", JOptionPane.ERROR_MESSAGE);
            return;
        }

        clearAll();
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        // バックグラウンドで実行
        SwingWorker<Void, String> worker = new SwingWorker<Void, String>() {
            int totalFiles = 0;
            int errorFiles = 0;
            int totalErrors = 0;
            int totalDataItems = 0;
            int totalMoves = 0;

            @Override
            protected Void doInBackground() {
                List<Path> cobolFiles = new ArrayList<>();
                if (Files.isDirectory(target)) {
                    collectCobolFiles(target, cobolFiles);
                } else {
                    cobolFiles.add(target);
                }

                if (cobolFiles.isEmpty()) {
                    publish("チェック対象のCOBOLファイルが見つかりませんでした。");
                    return null;
                }

                publish("==========================================================");
                publish("  COBOL MOVE文 型チェック開始");
                publish("  対象: " + targetPath);
                publish("  文字コード: " + charsetName);
                publish("==========================================================");
                publish("");

                for (Path file : cobolFiles) {
                    totalFiles++;
                    try {
                        processFile(file, charset);
                    } catch (IOException ex) {
                        publish("[エラー] ファイル読み込み失敗: " + file);
                        publish("  原因: " + ex.getMessage());
                    }
                }

                publish("");
                publish("==========================================================");
                publish("  チェックサマリ");
                publish("  チェックファイル数 : " + totalFiles);
                publish("  エラーファイル数   : " + errorFiles);
                publish("  エラー総数         : " + totalErrors);
                publish("==========================================================");

                return null;
            }

            private void processFile(Path file, Charset cs) throws IOException {
                String fileName = file.getFileName().toString();
                publish("----------------------------------------------------------");
                publish("ファイル: " + file.toAbsolutePath());
                publish("----------------------------------------------------------");

                CobolParser parser = new CobolParser(cs);
                parser.parse(file);

                // 文字コードフォールバック通知
                Charset usedCs = parser.getUsedCharset();
                if (usedCs != null && !usedCs.equals(cs)) {
                    publish("  [注意] 指定文字コード(" + cs.name() + ")で読み込めなかったため、"
                            + usedCs.name() + "で読み込みました。");
                }

                // データ項目定義の登録
                Map<String, CobolDataItem> dataItems = parser.getDataItems();
                int itemNo = totalDataItems;
                for (CobolDataItem item : dataItems.values()) {
                    itemNo++;
                    final int no = itemNo;
                    final CobolDataItem di = item;
                    SwingUtilities.invokeLater(() -> {
                        dataItemTableModel.addRow(new Object[]{
                                no, fileName, di.getLineNumber(),
                                String.format("%02d", di.getLevel()),
                                di.getName(),
                                di.getPicture() != null ? di.getPicture() : "(なし)",
                                di.getDataType().getDisplayName()
                        });
                    });
                    publish("  [データ項目] " + item);
                }
                totalDataItems = itemNo;

                // MOVE文の登録
                List<MoveStatement> moves = parser.getMoveStatements();
                int moveNo = totalMoves;
                for (MoveStatement stmt : moves) {
                    moveNo++;
                    final int no = moveNo;
                    final MoveStatement ms = stmt;
                    SwingUtilities.invokeLater(() -> {
                        moveTableModel.addRow(new Object[]{
                                no, fileName, ms.getLineNumber(),
                                ms.getSourceField(),
                                String.join(", ", ms.getDestinationFields()),
                                ms.getOriginalText()
                        });
                    });
                }
                totalMoves = moveNo;

                // チェック実行
                MoveChecker checker = new MoveChecker(parser);
                List<CheckResult> results = checker.checkAll();

                if (results.isEmpty()) {
                    publish("  [チェック結果] 問題なし");
                } else {
                    errorFiles++;
                    totalErrors += results.size();
                    int errNo = totalErrors - results.size();
                    for (CheckResult result : results) {
                        errNo++;
                        final int no = errNo;
                        final CheckResult cr = result;
                        SwingUtilities.invokeLater(() -> {
                            resultTableModel.addRow(new Object[]{
                                    no, fileName, cr.getLineNumber(),
                                    cr.getSourceField(),
                                    cr.getSourceType().getDisplayName(),
                                    cr.getDestinationField(),
                                    cr.getDestinationType().getDisplayName(),
                                    cr.getMessage(),
                                    cr.getOriginalText()
                            });
                        });
                        publish("  [エラー] " + result);
                    }
                }
                publish("");
            }

            @Override
            protected void process(List<String> chunks) {
                for (String msg : chunks) {
                    logArea.append(msg + "\n");
                }
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                dataItemCountLabel.setText(totalDataItems + " 件");
                moveCountLabel.setText(totalMoves + " 件");
                resultCountLabel.setText(totalErrors + " 件");

                if (totalErrors > 0) {
                    summaryLabel.setText(String.format(
                            "チェック完了 — ファイル:%d件  エラーファイル:%d件  エラー総数:%d件",
                            totalFiles, errorFiles, totalErrors));
                    summaryLabel.setForeground(new Color(200, 0, 0));
                } else {
                    summaryLabel.setText(String.format(
                            "チェック完了 — ファイル:%d件  問題なし", totalFiles));
                    summaryLabel.setForeground(new Color(0, 128, 0));
                }
            }
        };

        worker.execute();
    }

    private void onExportResult(ActionEvent e) {
        if (resultTableModel.getRowCount() == 0 && dataItemTableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "出力するデータがありません。先にチェックを実行してください。",
                    "情報", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("結果を保存");
        chooser.setFileFilter(new FileNameExtensionFilter("テキストファイル (*.txt)", "txt"));
        chooser.setSelectedFile(new java.io.File("check_result.txt"));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (PrintWriter pw = new PrintWriter(
                    Files.newBufferedWriter(chooser.getSelectedFile().toPath(),
                            Charset.forName("UTF-8")))) {
                pw.println(logArea.getText());
                pw.flush();
                JOptionPane.showMessageDialog(this,
                        "結果を保存しました:\n" + chooser.getSelectedFile().getAbsolutePath(),
                        "保存完了", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                        "保存に失敗しました:\n" + ex.getMessage(),
                        "エラー", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void clearAll() {
        dataItemTableModel.setRowCount(0);
        moveTableModel.setRowCount(0);
        resultTableModel.setRowCount(0);
        logArea.setText("");
        summaryLabel.setText("チェック未実行");
        summaryLabel.setForeground(Color.BLACK);
        dataItemCountLabel.setText("0 件");
        moveCountLabel.setText("0 件");
        resultCountLabel.setText("0 件");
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
            // skip
        }
    }

    // ========== メイン ==========

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // fallback to default
        }
        SwingUtilities.invokeLater(() -> {
            MainUI ui = new MainUI();
            ui.setVisible(true);
        });
    }
}
