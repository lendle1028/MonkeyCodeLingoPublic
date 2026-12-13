#!/bin/bash

# --- 1. 設定基本變數 ---
APP_NAME="CodeLingo"
JAR_FILE="CodeLingo-2026.1.jar"
LOG_FILE="output.log"

# --- 2. 安全地讀取 .env 檔案 ---
if [ -f .env ]; then
    # set -a 會讓接下來載入的所有變數自動被 export 到環境中
    set -a
    source .env
    set +a
    echo "✅ 已成功載入 .env 檔案"
else
    echo "⚠️ 警告：找不到 .env 檔案，將嘗試使用系統現有環境變數"
fi

# --- 3. 自動判斷是否已經在 nohup 模式 ---
if [ "$1" != "bg" ]; then
    echo "🚀 正在背景啟動 $APP_NAME..."
    nohup "$0" bg > "$LOG_FILE" 2>&1 &
    echo "🎉 啟動訊號已送出！請輸入 'tail -f $LOG_FILE' 觀看啟動日誌。"
    exit 0
fi

# --- 4. 真正執行的指令 ---
exec -a "$APP_NAME" java -jar "$JAR_FILE"