       IDENTIFICATION DIVISION.
       PROGRAM-ID. SAMPLE01.
      *
       ENVIRONMENT DIVISION.
      *
       DATA DIVISION.
       WORKING-STORAGE SECTION.
      *
      * --- 英数字型項目 ---
       01  WS-NAME             PIC X(20).
       01  WS-ADDRESS          PIC X(50).
       01  WS-SHORT-TEXT       PIC X(5).
       01  WS-LONG-TEXT        PIC X(100).
      *
      * --- 数字DISPLAY型 (様々な長さ) ---
       01  WS-NUM-DISPLAY      PIC 9(9).
       01  WS-NUM-SIGNED       PIC S9(9).
       01  WS-NUM-DECIMAL      PIC 9(5)V99.
       01  WS-EDIT-NUM         PIC Z,ZZZ,ZZ9.
       01  WS-NUM-SHORT        PIC 9(5).
       01  WS-NUM-LONG         PIC 9(18).
       01  WS-NUM-3            PIC 9(3).
       01  WS-NUM-S5V2         PIC S9(5)V99.
      *
      * --- 数字COMP型 (様々な長さ) ---
       01  WS-NUM-COMP         PIC 9(9) COMP.
       01  WS-NUM-BINARY       PIC S9(9) USAGE BINARY.
       01  WS-COMP-SHORT       PIC 9(5) COMP.
       01  WS-COMP-LONG        PIC 9(18) COMP.
       01  WS-COMP-3D          PIC 9(3) COMP.
       01  WS-COMP4-SIGNED     PIC S9(9)V99 COMP-4.
      *
      * --- 数字COMP-3型 (様々な長さ) ---
       01  WS-NUM-COMP3        PIC 9(9) COMP-3.
       01  WS-NUM-PACKED       PIC S9(7)V99 PACKED-DECIMAL.
       01  WS-COMP3-SHORT      PIC 9(5) COMP-3.
       01  WS-COMP3-LONG       PIC 9(18) COMP-3.
       01  WS-COMP3-3          PIC 9(3) COMP-3.
      *
      * --- 集団項目 (X型として扱う) ---
       01  WS-GROUP-ITEM.
           05  WS-SUB-NAME     PIC X(10).
           05  WS-SUB-CODE     PIC 9(5).
      *
      * --- 複数行にまたがるデータ定義 ---
       01  WS-MULTI-LINE-DEF
               PIC S9(15)V99
               COMP-3.
       01  WS-MULTI-PIC
               PIC X(80).
      *
       01  WS-TEMP             PIC X(30).
      *
       PROCEDURE DIVISION.
       MAIN-PROCESS.
      *
      * =============================================
      * === OK パターン ===
      * =============================================
      *
      * 9(9) -> X : OK
           MOVE WS-NUM-DISPLAY TO WS-NAME.
      * X -> 9(9) : OK
           MOVE WS-NAME TO WS-NUM-DISPLAY.
      * 数字DISPLAY -> 数字DISPLAY : OK
           MOVE WS-NUM-DISPLAY TO WS-NUM-SIGNED.
      * 数字COMP -> 数字COMP-3 : OK (数字同士)
           MOVE WS-NUM-COMP TO WS-NUM-COMP3.
      * 数字COMP-3 -> 数字DISPLAY : OK (数字同士)
           MOVE WS-NUM-COMP3 TO WS-NUM-DISPLAY.
      * 集団項目(=X型) -> X : OK
           MOVE WS-GROUP-ITEM TO WS-NAME.
      * リテラル文字列 -> X : OK
           MOVE 'HELLO' TO WS-NAME.
      * 数値リテラル -> 9(9) : OK
           MOVE 100 TO WS-NUM-DISPLAY.
      * SPACES -> X : OK
           MOVE SPACES TO WS-NAME.
      * ZEROS -> 9(9) : OK
           MOVE ZEROS TO WS-NUM-DISPLAY.
      * 部分参照(=X型) -> X : OK
           MOVE WS-NAME(1:5) TO WS-TEMP.
      *
      * --- 長さ違い 数字DISPLAY同士 : OK ---
      * 9(5) -> 9(18) : OK
           MOVE WS-NUM-SHORT TO WS-NUM-LONG.
      * 9(18) -> 9(3) : OK
           MOVE WS-NUM-LONG TO WS-NUM-3.
      * 9(5) -> 9(9) : OK
           MOVE WS-NUM-SHORT TO WS-NUM-DISPLAY.
      *
      * --- 長さ違い 数字COMP同士 : OK ---
      * 9(5) COMP -> 9(18) COMP : OK
           MOVE WS-COMP-SHORT TO WS-COMP-LONG.
      * 9(18) COMP -> 9(3) COMP : OK
           MOVE WS-COMP-LONG TO WS-COMP-3D.
      *
      * --- 長さ違い COMP-3同士 : OK ---
      * 9(5) COMP-3 -> 9(18) COMP-3 : OK
           MOVE WS-COMP3-SHORT TO WS-COMP3-LONG.
      * 9(18) COMP-3 -> 9(3) COMP-3 : OK
           MOVE WS-COMP3-LONG TO WS-COMP3-3.
      *
      * --- 型種類違い 数字同士 : OK ---
      * 9(5) COMP -> 9(18) COMP-3 : OK
           MOVE WS-COMP-SHORT TO WS-COMP3-LONG.
      * 9(18) COMP-3 -> 9(3) COMP : OK
           MOVE WS-COMP3-LONG TO WS-COMP-3D.
      * 9(5) COMP -> 9(9) DISPLAY : OK
           MOVE WS-COMP-SHORT TO WS-NUM-DISPLAY.
      *
      * --- 長さ違い 9(n) DISPLAY -> X : OK ---
      * 9(5) -> X : OK
           MOVE WS-NUM-SHORT TO WS-NAME.
      * 9(18) -> X : OK
           MOVE WS-NUM-LONG TO WS-LONG-TEXT.
      * 9(3) -> X : OK
           MOVE WS-NUM-3 TO WS-SHORT-TEXT.
      *
      * --- 複数行MOVE文 OK ---
      * 改行あり 9(5) -> 9(18) : OK
           MOVE WS-NUM-SHORT
               TO WS-NUM-LONG.
      * 改行あり DISPLAY -> DISPLAY 複数送り先 : OK
           MOVE WS-NUM-SHORT
               TO WS-NUM-LONG
                  WS-NUM-3
                  WS-NUM-DISPLAY.
      *
      * =============================================
      * === NG パターン ===
      * =============================================
      *
      * 9(9) COMP -> X : NG
           MOVE WS-NUM-COMP TO WS-NAME.
      * X -> 9(9) COMP : NG
           MOVE WS-NAME TO WS-NUM-COMP.
      * 9(9) COMP-3 -> X : NG
           MOVE WS-NUM-COMP3 TO WS-NAME.
      * X -> 9(9) COMP-3 : NG
           MOVE WS-NAME TO WS-NUM-COMP3.
      * 9(9) COMP -> X (複数送り先) : NG
           MOVE WS-NUM-COMP TO WS-NAME WS-ADDRESS.
      * 集団項目(=X型) -> COMP : NG
           MOVE WS-GROUP-ITEM TO WS-NUM-COMP.
      * 部分参照(=X型) -> COMP-3 : NG
           MOVE WS-NAME(1:5) TO WS-NUM-COMP3.
      *
      * --- 長さ違い COMP -> X : NG ---
      * 9(5) COMP -> X : NG
           MOVE WS-COMP-SHORT TO WS-NAME.
      * 9(18) COMP -> X : NG
           MOVE WS-COMP-LONG TO WS-LONG-TEXT.
      * 9(3) COMP -> X(5) : NG
           MOVE WS-COMP-3D TO WS-SHORT-TEXT.
      *
      * --- 長さ違い COMP-3 -> X : NG ---
      * 9(5) COMP-3 -> X : NG
           MOVE WS-COMP3-SHORT TO WS-NAME.
      * 9(18) COMP-3 -> X : NG
           MOVE WS-COMP3-LONG TO WS-LONG-TEXT.
      * 9(3) COMP-3 -> X(5) : NG
           MOVE WS-COMP3-3 TO WS-SHORT-TEXT.
      *
      * --- X -> 長さ違い COMP : NG ---
      * X -> 9(5) COMP : NG
           MOVE WS-NAME TO WS-COMP-SHORT.
      * X -> 9(18) COMP : NG
           MOVE WS-LONG-TEXT TO WS-COMP-LONG.
      *
      * --- X -> 長さ違い COMP-3 : NG ---
      * X -> 9(5) COMP-3 : NG
           MOVE WS-NAME TO WS-COMP3-SHORT.
      * X -> 9(18) COMP-3 : NG
           MOVE WS-LONG-TEXT TO WS-COMP3-LONG.
      *
      * --- 複数行MOVE文 NG ---
      * 改行あり COMP -> X : NG
           MOVE WS-COMP-LONG
               TO WS-NAME.
      * 改行あり X -> COMP-3 複数送り先 : NG (2件)
           MOVE WS-NAME
               TO WS-COMP3-SHORT
                  WS-COMP3-LONG.
      * 改行あり COMP -> X と 数字DISPLAY 混在 : NG (X分のみ)
           MOVE WS-COMP-SHORT
               TO WS-NAME
                  WS-NUM-DISPLAY.
      * 複数行データ定義項目(COMP-3) -> X : NG
           MOVE WS-MULTI-LINE-DEF TO WS-LONG-TEXT.
      * X -> 複数行データ定義項目(COMP-3) : NG
           MOVE WS-MULTI-PIC TO WS-MULTI-LINE-DEF.
      *
           STOP RUN.
