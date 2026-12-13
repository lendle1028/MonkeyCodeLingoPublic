#!/bin/bash

APP_NAME="CodeLingo"

# 1. 使用 pgrep 尋找 PID (-f 代表比對完整指令列)
PID=$(pgrep -f "$APP_NAME")

# 2. 判斷是否找到 PID
if [ -z "$PID" ]; then
    echo "⚠️ 找不到名為 $APP_NAME 的服務，它可能已經停止了。"
else
    echo "🛑 找到 $APP_NAME (PID: $PID)，正在送出關閉訊號..."

    # 3. 使用正常的 kill (SIGTERM)，讓 Spring Boot 可以優雅關機 (關閉資料庫連線等)
    kill $PID

    echo "✅ 關閉指令已送出！"
fi