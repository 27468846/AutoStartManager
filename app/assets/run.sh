#!/system/bin/sh
# 列当前所有进程名（去 :suffix、去重）
ps -A 2>/dev/null | tail -n +2 | awk '{print $NF}' | sed 's/:.*//' | sort -u
