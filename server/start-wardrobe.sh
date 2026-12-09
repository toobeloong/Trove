#!/data/data/com.termux/files/usr/bin/sh
# Termux:Boot 开机自启脚本 —— Trove 服务器
# 放置位置: ~/.termux/boot/start-wardrobe.sh

termux-wake-lock
cd /data/data/com.termux/files/home || exit 1
nohup python /data/data/com.termux/files/home/app.py >> /data/data/com.termux/files/home/wardrobe.log 2>&1 &
