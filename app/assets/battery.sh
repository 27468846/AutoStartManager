#!/system/bin/sh
D=$(dumpsys deviceidle whitelist 2>/dev/null)
NL='
'
G="$NL$(pm list packages -d 2>/dev/null | sed 's/^package://')$NL"
if [ "$1" = enall ]; then
  n=0
  for p in $(pm list packages -3 -d 2>/dev/null | sed 's/^package://'); do
    pm enable --user 0 "$p" >/dev/null 2>&1
    n=$((n+1))
  done
  echo "OK $n"
  exit 0
fi
if [ "$1" = set ]; then
  p="$2"
  s="$3"
  case "$s" in
  un|opt|res|"") pm enable --user 0 "$p" >/dev/null 2>&1 ;; esac
  case "$s" in
  dis)
    cmd deviceidle whitelist "-$p" >/dev/null 2>&1
    cmd appops set "$p" RUN_IN_BACKGROUND default >/dev/null 2>&1
    cmd appops set "$p" RUN_ANY_IN_BACKGROUND default >/dev/null 2>&1
    cmd appops set "$p" START_FOREGROUND default >/dev/null 2>&1
    cmd appops set "$p" BOOT_COMPLETED default >/dev/null 2>&1
    am set-standby-bucket "$p" active >/dev/null 2>&1
    pm disable-user --user 0 "$p" >/dev/null 2>&1
    am force-stop "$p" >/dev/null 2>&1
    ;;
  ena)
    pm enable --user 0 "$p" >/dev/null 2>&1
    cmd deviceidle whitelist "-$p" >/dev/null 2>&1
    cmd appops set "$p" RUN_IN_BACKGROUND default >/dev/null 2>&1
    cmd appops set "$p" RUN_ANY_IN_BACKGROUND default >/dev/null 2>&1
    cmd appops set "$p" START_FOREGROUND default >/dev/null 2>&1
    cmd appops set "$p" BOOT_COMPLETED default >/dev/null 2>&1
    am set-standby-bucket "$p" active >/dev/null 2>&1
    ;;
  un)
    cmd deviceidle whitelist "+$p" >/dev/null 2>&1
    cmd appops set "$p" RUN_IN_BACKGROUND allow >/dev/null 2>&1
    cmd appops set "$p" RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1
    cmd appops set "$p" START_FOREGROUND allow >/dev/null 2>&1
    cmd appops set "$p" BOOT_COMPLETED allow >/dev/null 2>&1
    am set-standby-bucket "$p" active >/dev/null 2>&1
    ;;
  res)
    cmd deviceidle whitelist "-$p" >/dev/null 2>&1
    cmd appops set "$p" RUN_IN_BACKGROUND ignore >/dev/null 2>&1
    cmd appops set "$p" RUN_ANY_IN_BACKGROUND ignore >/dev/null 2>&1
    cmd appops set "$p" START_FOREGROUND ignore >/dev/null 2>&1
    cmd appops set "$p" BOOT_COMPLETED ignore >/dev/null 2>&1
    am set-standby-bucket "$p" restricted >/dev/null 2>&1
    am force-stop "$p" >/dev/null 2>&1
    ;;
  *)
    cmd deviceidle whitelist "-$p" >/dev/null 2>&1
    cmd appops set "$p" RUN_IN_BACKGROUND default >/dev/null 2>&1
    cmd appops set "$p" RUN_ANY_IN_BACKGROUND default >/dev/null 2>&1
    cmd appops set "$p" START_FOREGROUND default >/dev/null 2>&1
    cmd appops set "$p" BOOT_COMPLETED default >/dev/null 2>&1
    am set-standby-bucket "$p" active >/dev/null 2>&1
    ;;
  esac
  echo OK
  exit 0
fi
for p in $(pm list packages -3 2>/dev/null | sed 's/^package://'; printf '%s\n' $(pm list packages -d 2>/dev/null | sed 's/^package://')); do
  case "$G" in
  *"$NL$p$NL"*) printf '%s\tdis\n' "$p"; continue ;;
  esac
  s=opt
  case "$D" in
  *",$p,"*) s=un ;;
  esac
  if [ "$s" != un ]; then
    b=$(am get-standby-bucket "$p" 2>/dev/null | tr -d '\r' | awk '{print $NF}')
    case "$b" in
    40|45|50|rare|restricted|never) s=res ;;
    5|exempted) s=un ;;
    esac
  fi
  if [ "$s" = opt ]; then
    o=$(cmd appops get "$p" RUN_IN_BACKGROUND 2>/dev/null | tr -d '\r')
    case "$o" in
    *ignore*) s=res ;;
    esac
  fi
  printf '%s\t%s\n' "$p" "$s"
done
