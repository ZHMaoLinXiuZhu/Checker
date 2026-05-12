@echo off
REM ============================================================
REM  COBOL MOVE文 型チェックツール ビルド・実行スクリプト
REM ============================================================
setlocal

set BASEDIR=%~dp0
set SRC_DIR=%BASEDIR%src\main\java
set OUT_DIR=%BASEDIR%build\classes
set SAMPLE_DIR=%BASEDIR%sample

REM ビルド
echo [BUILD] コンパイル中...
if not exist "%OUT_DIR%" mkdir "%OUT_DIR%"

javac -source 1.8 -target 1.8 -encoding UTF-8 -d "%OUT_DIR%" ^
    "%SRC_DIR%\cobolcheck\DataType.java" ^
    "%SRC_DIR%\cobolcheck\CobolDataItem.java" ^
    "%SRC_DIR%\cobolcheck\MoveStatement.java" ^
    "%SRC_DIR%\cobolcheck\CheckResult.java" ^
    "%SRC_DIR%\cobolcheck\CobolParser.java" ^
    "%SRC_DIR%\cobolcheck\MoveChecker.java" ^
    "%SRC_DIR%\cobolcheck\Main.java"

if %ERRORLEVEL% neq 0 (
    echo [ERROR] コンパイルに失敗しました。
    exit /b 1
)
echo [BUILD] コンパイル完了

REM サンプル実行
echo.
echo [RUN] サンプルCOBOLファイルをチェック中...
echo.

java -cp "%OUT_DIR%" cobolcheck.Main "%SAMPLE_DIR%\SAMPLE01.cbl" UTF-8

echo.
echo [DONE] 完了
endlocal
