#!/system/bin/sh
# 开关自启动：off <pkg> <comp...> / on <pkg> <comp...>
m="$1"
p="$2"
shift 2
if [ "$m" = off ]; then
  cmd appops set "$p" BOOT_COMPLETED ignore >/dev/null 2>&1
  for c in "$@"; do pm disable --user 0 "$c" >/dev/null 2>&1; done
  am force-stop "$p" >/dev/null 2>&1
else
  cmd appops set "$p" BOOT_COMPLETED default >/dev/null 2>&1
  pm enable --user 0 "$p" >/dev/null 2>&1
  for c in "$@"; do pm enable --user 0 "$c" >/dev/null 2>&1; done
fi
echo OK
