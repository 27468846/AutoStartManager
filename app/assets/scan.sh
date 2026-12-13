#!/system/bin/sh
# 扫所有注册了开机广播的组件，输出 pkg/comp
ACT="android.intent.action.BOOT_COMPLETED android.intent.action.LOCKED_BOOT_COMPLETED android.intent.action.QUICKBOOT_POWERON com.htc.intent.action.QUICKBOOT_POWERON"
T=/data/local/tmp/as_scan.out
:>"$T"
for a in $ACT; do
  cmd package query-receivers --brief -a "$a" 2>/dev/null | awk '{c=$1;sub(/^[ \t]+/,"",c);if(c~/^[A-Za-z][A-Za-z0-9_.]*\//)print c}' >> "$T"
done
if [ ! -s "$T" ]; then
dumpsys package 2>/dev/null | awk -v a="$ACT" '
BEGIN{n=split(a,W," ");for(i=1;i<=n;i++)w[W[i]]=1}
/^[ \t]*Receiver Resolver Table:/{r=1;next}
r&&/^[ \t]*(Activity|Service|Provider) Resolver Table:/{r=0}
r&&/^[ \t]*(Permissions|Packages):/{r=0}
r&&/:$/&&!/ filter /{x=$1;sub(/:$/,"",x);next}
r&&/ filter /&&x!=""&&(x in w){c=($1~/^[0-9a-f]+$/)?$2:$1;if(c~/[/]/)print c}' >> "$T"
fi
if [ ! -s "$T" ]; then
pm list packages -3 2>/dev/null | sed 's/^package://' | while read -r p; do
  dumpsys package "$p" 2>/dev/null | awk -v a="$ACT" '
  BEGIN{n=split(a,W," ");for(i=1;i<=n;i++)w[W[i]]=1}
  /^[ \t]*Receiver Resolver Table:/{r=1;next}
  r&&/^[ \t]*(Activity|Service|Provider) Resolver Table:/{r=0}
  r&&/^[ \t]*(Permissions|Packages):/{r=0}
  r&&/:$/&&!/ filter /{x=$1;sub(/:$/,"",x);next}
  r&&/ filter /&&x!=""&&(x in w){c=($1~/^[0-9a-f]+$/)?$2:$1;if(c~/[/]/)print c}'
done >> "$T"
fi
sort -u "$T" 2>/dev/null
echo "__END__"
