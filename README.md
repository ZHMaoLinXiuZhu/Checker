# COBOL MOVE文 型チェックツール

COBOLソースコードのMOVE文における、送り側と受け側のデータ型互換性をチェックするツールです。

## チェックルール

| 送り側 → 受け側 | 結果 | 説明 |
|---|---|---|
| `9(9)` ⇔ `X` | **OK** | 数字DISPLAY型と英数字型は互換 |
| `9(9) COMP` ⇔ `X` | **NG** | バイナリ数字型と英数字型は非互換 |
| `9(9) COMP-3` ⇔ `X` | **NG** | パック10進型と英数字型は非互換 |
| 数字型 ⇔ 数字型 | **OK** | 数字型同士は互換 |
| 集団項目 | - | X型（英数字型）として扱う |
| 部分参照 | - | X型（英数字型）として扱う |

## データ型分類

| 型 | PIC句例 | USAGE |
|---|---|---|
| 英数字型 (ALPHANUMERIC) | `PIC X(20)`, `PIC A(10)` | DISPLAY (既定) |
| 数字DISPLAY型 | `PIC 9(9)`, `PIC S9(5)V99` | DISPLAY (既定) |
| 数字COMP型 | `PIC 9(9) COMP` | COMP / COMP-4 / BINARY |
| 数字COMP-3型 | `PIC 9(9) COMP-3` | COMP-3 / PACKED-DECIMAL |

## 動作環境

- Java 8 以上

## ビルド方法

```bat
build.bat
```

## 使い方

```bat
REM 単一ファイルのチェック
java -cp build\classes cobolcheck.Main <COBOLファイル> [文字コード] [出力ファイル]

REM ディレクトリ内の全COBOLファイルをチェック
java -cp build\classes cobolcheck.Main <ディレクトリ> [文字コード] [出力ファイル]
```

### 引数

| 引数 | 必須 | 説明 |
|---|---|---|
| 第1引数 | ○ | チェック対象のCOBOLファイルパスまたはディレクトリパス |
| 第2引数 | × | 文字コード（省略時: MS932） |
| 第3引数 | × | 結果出力ファイルパス（省略時: 標準出力） |

### 実行例

```bat
REM サンプルファイルのチェック（標準出力）
java -cp build\classes cobolcheck.Main sample\SAMPLE01.cbl UTF-8

REM ディレクトリチェック（結果をファイル出力）
java -cp build\classes cobolcheck.Main C:\cobol\src MS932 result.txt
```

## 対応するCOBOL形式

- 固定形式 (カラム1-6: シーケンス番号、カラム7: 標識、カラム8-72: コード)
- 自由形式

## プロジェクト構成

```
CobolCheck/
├── src/main/java/cobolcheck/
│   ├── Main.java           ... メインクラス
│   ├── CobolParser.java    ... COBOLソースパーサー
│   ├── MoveChecker.java    ... MOVE文チェッカー
│   ├── DataType.java       ... データ型列挙型
│   ├── CobolDataItem.java  ... データ項目モデル
│   ├── MoveStatement.java  ... MOVE文モデル
│   └── CheckResult.java    ... チェック結果モデル
├── sample/
│   └── SAMPLE01.cbl        ... サンプルCOBOLファイル
├── build.bat               ... ビルド・実行スクリプト
└── README.md               ... このファイル
```
