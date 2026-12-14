package com.as.autostart;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    static final String[] PRESET = {
        "com.chaozh.iReaderNubia", "com.duitang.main", "com.xayah.databackup.premium",
        "idm.internet.download.manager.plus", "cn.zte.aftersale", "com.android.aftersaleservice",
        "com.zte.analytics", "com.zte.cn.zteshare", "zte.com.market",
        "com.zte.mifavor.weather", "com.zte.smarthome", "com.zte.mifavor.variablewidget",
        "com.nubia.touping", "com.nubia.healthy", "cn.nubia.filebrowser",
        "com.google.android.projection.gearhead"
    };

    static final String[] PRESET_MI = {
        "com.xiaomi.market", "com.xiaomi.mipicks", "com.xiaomi.vipaccount",
        "com.miui.cloudservice", "com.miui.cloudbackup", "com.miui.miservice",
        "com.miui.voiceassist", "com.xiaomi.aireco", "com.miui.greenguard",
        "com.miui.hybrid", "com.xiaomi.mirror", "com.xiaomi.gamecenter.sdk.service",
        "com.android.updater", "com.mi.crashcatcher",
        "com.miui.video", "com.miui.player", "com.miui.weather2",
        "idm.internet.download.manager.plus"
    };

    static boolean isMi() {
        String m = (android.os.Build.MANUFACTURER + " " + android.os.Build.BRAND).toLowerCase();
        return m.contains("xiaomi") || m.contains("redmi") || m.contains("poco");
    }

    static String[] preset() {
        return isMi() ? PRESET_MI : PRESET;
    }

    static String presetName() {
        return isMi() ? "小米/HyperOS" : "努比亚";
    }

    static final String[] BLOCK_LOCKED = {"com.zte.floatassist", "com.zte.linkspeedup", "com.zte.aliveupdate"};

    static final String[] LOCK_EXACT = {
        "android", "android.ext.services",
        "com.android.systemui", "com.android.phone", "com.android.settings", "com.android.shell",
        "com.android.permissioncontroller", "com.android.providers.telephony",
        "com.android.providers.contacts", "com.android.providers.calendar",
        "com.android.providers.downloads", "com.android.providers.media.module",
        "com.android.packageinstaller", "com.android.mtp", "com.android.nfc", "com.android.ons",
        "com.android.stk", "com.android.cellbroadcastreceiver.module", "com.android.emergency",
        "com.android.messaging", "com.android.contacts", "com.android.calendar",
        "com.android.devicelockcontroller", "com.android.dynsystem",
        "com.android.imsserviceentitlement", "com.android.managedprovisioning",
        "com.android.healthconnect.controller", "com.android.rkpdapp", "com.android.traceur",
        "com.android.settings.intelligence", "com.android.mipop",
        "com.nubia.gpu.drivers", "cn.nubia.gpu.drivers", "com.dts.dtsxultra",
        "com.google.android.gms", "com.google.android.onetimeinitializer",
        "com.redteamobile.virtual.softsim",
        "com.sohu.inputmethod.sogou.nubia",
        "zte.com.cn.alarmclock",
        "com.zte.neopush", "com.zte.dbneopush", "com.zte.zdm", "com.zte.zdmdaemon",
        "com.zte.thermald", "com.zte.thermalbridge", "com.zte.powersavemode",
        "com.zte.mfvkeyguard", "com.zte.zgesture", "com.zte.faceverify",
        "com.ztefingerprint.service", "com.zte.cn.doubleapp", "com.zte.device.state",
        "com.zte.distservice.servicemanager", "com.zte.halo.app", "com.zte.heartyservice",
        "com.zte.heartyservice.strategy", "com.zte.emode", "com.zte.retrieve",
        "com.zte.voiceassist.wakeup",
        "com.zte.floatassist", "com.zte.linkspeedup", "com.zte.aliveupdate"
    };

    static final String[] LOCK_PREFIX = {"com.qualcomm.", "com.qti.", "vendor.qti."};

    static final String[] WARN = {
        "com.tencent.mm", "com.tencent.mobileqq", "com.eg.android.AlipayGphone",
        "com.sankuai.meituan", "org.telegram.messenger.web"
    };

    static boolean isLocked(String pkg) {
        for (String p : LOCK_EXACT) if (p.equals(pkg)) return true;
        for (String p : LOCK_PREFIX) if (pkg.startsWith(p)) return true;
        return false;
    }

    static boolean isWarn(String pkg) {
        for (String p : WARN) if (p.equals(pkg)) return true;
        return false;
    }

    static class Item {
        String pkg, label;
        boolean sys, off, busy, locked;
        ArrayList<String> comps = new ArrayList<>();
    }

    static class BItem {
        String pkg, label, state;
    }

    static class RunItem {
        String pkg, label;
        boolean checked;
    }

    final ArrayList<Item> all = new ArrayList<>();
    final ArrayList<Item> shown = new ArrayList<>();
    final ArrayList<BItem> ball = new ArrayList<>();
    final ArrayList<BItem> bshown = new ArrayList<>();
    final ArrayList<RunItem> runall = new ArrayList<>();
    final ArrayList<RunItem> runshown = new ArrayList<>();
    final LinkedHashMap<String, ArrayList<String>> offMap = new LinkedHashMap<>();

    ListView list;
    Adapter adapter;
    TextView tip, title, tab1, tab2, tab3;
    EditText search;
    Button bRefresh, bAuto, bReset, bShow;
    LinearLayout actionRow;

    File dir, offFile;
    Root root;
    ExecutorService ex;
    boolean ready, batteryReady;
    int procCount;
    String lastCost = "";
    int mode = 0;
    boolean showLocked;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        dir = getFilesDir();
        offFile = new File(dir, "off.txt");
        root = new Root();
        ex = Executors.newSingleThreadExecutor();
        loadOffFile();
        buildUi();
        new Thread(new Runnable() {
            public void run() {
                final boolean ok = root.open();
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (!ok) tip.setText("没拿到 root，先给本应用授权超级用户");
                    }
                });
                if (!ok) return;
                copyAsset("scan.sh");
                copyAsset("apply.sh");
                copyAsset("battery.sh");
                copyAsset("run.sh");
                root.run("chmod 700 '" + dir + "/scan.sh' '" + dir + "/apply.sh' '" + dir + "/battery.sh' '" + dir + "/run.sh'");
                loadList();
                autoFirst();
            }
        }).start();
    }

    void copyAsset(String name) {
        File f = new File(dir, name);
        try {
            InputStream in = getAssets().open(name);
            OutputStream out = new FileOutputStream(f);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.close();
            in.close();
        } catch (Exception ignored) {
        }
    }

    int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    GradientDrawable round(int color, int r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(r);
        return g;
    }

    void buildUi() {
        LinearLayout root1 = new LinearLayout(this);
        root1.setOrientation(LinearLayout.VERTICAL);
        root1.setBackgroundColor(0xFF10141B);
        int sb = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (sb > 0) root1.setPadding(0, getResources().getDimensionPixelSize(sb), 0, 0);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(dp(16), dp(12), dp(16), 0);

        title = new TextView(this);
        title.setText("自启动管理");
        title.setTextSize(22);
        title.setTextColor(0xFFFFFFFF);
        title.setTypeface(null, 1);
        LinearLayout titleBar = new LinearLayout(this);
        titleBar.setOrientation(LinearLayout.HORIZONTAL);
        titleBar.setGravity(Gravity.CENTER_VERTICAL);
        titleBar.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        bRefresh = mkBtn("刷新", 0xFF243040);
        LinearLayout.LayoutParams rlpBtn = new LinearLayout.LayoutParams(dp(64), dp(34));
        titleBar.addView(bRefresh, rlpBtn);
        head.addView(titleBar);

        tip = new TextView(this);
        tip.setText("正在扫描…");
        tip.setTextSize(12);
        tip.setTextColor(0xFF8A94A6);
        tip.setPadding(0, dp(4), 0, dp(10));
        head.addView(tip);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tab1 = mkTab("自启动管理");
        tab2 = mkTab("运行中");
        tab3 = mkTab("后台策略");
        tabs.addView(tab1, new LinearLayout.LayoutParams(0, dp(38), 1f));
        LinearLayout.LayoutParams tlp2 = new LinearLayout.LayoutParams(0, dp(38), 1f);
        tlp2.leftMargin = dp(8);
        tabs.addView(tab2, tlp2);
        LinearLayout.LayoutParams tlp3 = new LinearLayout.LayoutParams(0, dp(38), 1f);
        tlp3.leftMargin = dp(8);
        tabs.addView(tab3, tlp3);
        head.addView(tabs);

        actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        bAuto = mkBtn("推荐屏蔽", 0xFF1F5FA8);
        bReset = mkBtn("全部还原", 0xFF3A2A2A);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        blp.topMargin = dp(10);
        actionRow.addView(bAuto, blp);
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(0, dp(44), 1f);
        blp2.topMargin = dp(10);
        blp2.leftMargin = dp(8);
        actionRow.addView(bReset, blp2);
        bShow = mkBtn("显示隐藏", 0xFF243040);
        LinearLayout.LayoutParams blp3 = new LinearLayout.LayoutParams(0, dp(44), 1f);
        blp3.topMargin = dp(10);
        blp3.leftMargin = dp(8);
        actionRow.addView(bShow, blp3);
        head.addView(actionRow);

        search = new EditText(this);
        search.setHint("搜索应用名或包名");
        search.setHintTextColor(0xFF6B7484);
        search.setTextColor(0xFFE6EAF2);
        search.setTextSize(14);
        search.setSingleLine(true);
        search.setBackground(round(0xFF1A212C, dp(10)));
        search.setPadding(dp(12), dp(6), dp(12), dp(6));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(10);
        head.addView(search, slp);

        root1.addView(head);

        list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setPadding(dp(10), dp(6), dp(10), dp(10));
        list.setClipToPadding(false);
        adapter = new Adapter();
        list.setAdapter(adapter);
        root1.addView(list, new LinearLayout.LayoutParams(-1, 0, 1f));

        setContentView(root1);
        selectTab(0);

        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { filter(s.toString()); }
            public void afterTextChanged(Editable s) {}
        });

        tab1.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { selectTab(0); }
        });
        tab2.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { selectTab(1); }
        });
        tab3.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { selectTab(2); }
        });

        bRefresh.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (mode == 0) {
                    if (!ready) return;
                    tip.setText("正在扫描…");
                    new Thread(new Runnable() {
                        public void run() { loadList(); }
                    }).start();
                } else if (mode == 1) {
                    tip.setText("正在读取运行中应用…");
                    new Thread(new Runnable() {
                        public void run() { loadRunning(); }
                    }).start();
                } else {
                    tip.setText("正在读取后台策略…");
                    new Thread(new Runnable() {
                        public void run() { loadBattery(); }
                    }).start();
                }
            }
        });

        bAuto.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (mode == 0) autoBlock();
                else if (mode == 1) stopSelected();
                else batchBattery("opt");
            }
        });

        bReset.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (mode == 0) resetAll();
                else if (mode == 1) selectAll();
                else batchBattery("res");
            }
        });

        bShow.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (mode == 2) {
                    enableAll();
                    return;
                }
                showLocked = !showLocked;
                bShow.setText(showLocked ? "收起隐藏" : "显示隐藏");
                filter(search.getText().toString());
                updateTip();
            }
        });
    }

    void selectTab(int m) {
        mode = m;
        tab1.setBackground(round(m == 0 ? 0xFF1F5FA8 : 0xFF1A212C, dp(19)));
        tab2.setBackground(round(m == 1 ? 0xFF1F5FA8 : 0xFF1A212C, dp(19)));
        tab3.setBackground(round(m == 2 ? 0xFF1F5FA8 : 0xFF1A212C, dp(19)));
        tab1.setTextColor(m == 0 ? 0xFFFFFFFF : 0xFF8A94A6);
        tab2.setTextColor(m == 1 ? 0xFFFFFFFF : 0xFF8A94A6);
        tab3.setTextColor(m == 2 ? 0xFFFFFFFF : 0xFF8A94A6);
        actionRow.setVisibility(View.VISIBLE);
        title.setText(m == 0 ? "自启动管理" : m == 1 ? "运行中应用" : "后台策略");
        bShow.setVisibility(m == 1 ? View.GONE : View.VISIBLE);
        bShow.setText(m == 2 ? "全部解禁" : (showLocked ? "收起隐藏" : "显示隐藏"));
        if (m == 0) {
            bAuto.setText("推荐屏蔽");
            bReset.setText("全部还原");
            bReset.setBackground(round(0xFF3A2A2A, dp(12)));
        } else if (m == 1) {
            bAuto.setText("停止所选");
            bReset.setText("全选");
            bReset.setBackground(round(0xFF243040, dp(12)));
        } else {
            bAuto.setText("全部智能");
            bReset.setText("全部受限");
            bReset.setBackground(round(0xFF3A2A2A, dp(12)));
        }
        filter(search.getText().toString());
        if (m == 0) {
            updateTip();
        } else if (m == 1) {
            tip.setText("正在读取运行中应用…");
            new Thread(new Runnable() {
                public void run() { loadRunning(); }
            }).start();
        } else {
            if (!ready) {
                new Thread(new Runnable() {
                    public void run() { loadList(); }
                }).start();
            }
            tip.setText("正在读取后台策略…");
            new Thread(new Runnable() {
                public void run() { loadBattery(); }
            }).start();
        }
    }

    TextView mkTab(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(14);
        v.setGravity(Gravity.CENTER);
        v.setBackground(round(0xFF1A212C, dp(19)));
        v.setTextColor(0xFF8A94A6);
        return v;
    }

    Button mkBtn(String t, int bg) {
        Button b1 = new Button(this);
        b1.setText(t);
        b1.setTextSize(14);
        b1.setTextColor(0xFFFFFFFF);
        b1.setAllCaps(false);
        b1.setPadding(0, 0, 0, 0);
        b1.setBackground(round(bg, dp(10)));
        return b1;
    }

    void loadOffFile() {
        offMap.clear();
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(offFile)));
            String l;
            while ((l = r.readLine()) != null) {
                int i = l.indexOf('|');
                if (i <= 0) continue;
                ArrayList<String> cs = new ArrayList<>();
                String rest = l.substring(i + 1);
                if (rest.length() > 0) Collections.addAll(cs, rest.split(","));
                offMap.put(l.substring(0, i), cs);
            }
            r.close();
        } catch (Exception ignored) {
        }
    }

    void saveOffFile() {
        try {
            OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(offFile));
            for (Map.Entry<String, ArrayList<String>> e : offMap.entrySet()) {
                StringBuilder sb = new StringBuilder(e.getKey()).append('|');
                ArrayList<String> cs = e.getValue();
                for (int i = 0; i < cs.size(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(cs.get(i));
                }
                w.write(sb.toString());
                w.write("\n");
            }
            w.close();
        } catch (Exception ignored) {
        }
    }

    void loadList() {
        String out = root.run("sh '" + dir + "/scan.sh'");
        LinkedHashMap<String, ArrayList<String>> m = new LinkedHashMap<>();
        for (String line : out.split("\n")) {
            line = line.trim();
            int i = line.indexOf('/');
            if (i <= 0) continue;
            String pkg = line.substring(0, i);
            if (!pkg.matches("[A-Za-z][A-Za-z0-9_.]*")) continue;
            ArrayList<String> cs = m.get(pkg);
            if (cs == null) {
                cs = new ArrayList<>();
                m.put(pkg, cs);
            }
            if (!cs.contains(line)) cs.add(line);
        }
        PackageManager pm = getPackageManager();
        ArrayList<Item> res = new ArrayList<>();
        for (Map.Entry<String, ArrayList<String>> e : m.entrySet()) {
            String pkg = e.getKey();
            Item it = new Item();
            it.pkg = pkg;
            it.comps = e.getValue();
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS);
                it.label = pm.getApplicationLabel(ai).toString();
                it.sys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            } catch (Exception ex2) {
                it.label = pkg;
            }
            it.off = offMap.containsKey(pkg);
            it.locked = isLocked(pkg);
            res.add(it);
        }
        for (String pkg : offMap.keySet()) {
            if (m.containsKey(pkg)) continue;
            Item it = new Item();
            it.pkg = pkg;
            it.off = true;
            it.comps = new ArrayList<>(offMap.get(pkg));
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS);
                it.label = pm.getApplicationLabel(ai).toString();
                it.sys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            } catch (Exception e2) {
                it.label = pkg;
            }
            it.locked = isLocked(pkg);
            res.add(it);
        }
        Collections.sort(res, new Comparator<Item>() {
            public int compare(Item a, Item b) {
                if (a.sys != b.sys) return a.sys ? 1 : -1;
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        synchronized (all) {
            all.clear();
            all.addAll(res);
        }
        ensureLocked3();
        ready = true;
        runOnUiThread(new Runnable() {
            public void run() {
                if (mode == 0) filter(search.getText().toString());
                updateTip();
            }
        });
    }

    void ensureLocked3() {
        boolean ch = false;
        for (String p : BLOCK_LOCKED) {
            Item it = null;
            synchronized (all) {
                for (Item x : all) if (x.pkg.equals(p)) { it = x; break; }
            }
            ArrayList<String> cs = it == null ? new ArrayList<String>() : it.comps;
            StringBuilder sb = new StringBuilder("sh '").append(dir).append("/apply.sh' off ").append(q(p));
            for (String c : cs) sb.append(' ').append(q(c));
            root.run(sb.toString());
            if (!offMap.containsKey(p)) {
                offMap.put(p, new ArrayList<>(cs));
                ch = true;
            }
            if (it != null && !it.off) { it.off = true; ch = true; }
        }
        if (ch) saveOffFile();
    }

    void loadBattery() {
        String out = root.run("sh '" + dir + "/battery.sh'");
        PackageManager pm = getPackageManager();
        HashSet<String> launchable = new HashSet<>();
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> ris = pm.queryIntentActivities(i, PackageManager.MATCH_DISABLED_COMPONENTS);
            for (ResolveInfo ri : ris) launchable.add(ri.activityInfo.packageName);
        } catch (Exception ignored) {
        }
        ArrayList<BItem> res = new ArrayList<>();
        HashSet<String> seen = new HashSet<>();
        for (String line : out.split("\n")) {
            line = line.trim();
            if (line.length() == 0) continue;
            String[] f = line.split("\t");
            if (f.length < 2) continue;
            String pkg = f[0];
            String st = f[1];
            if (!pkg.matches("[A-Za-z][A-Za-z0-9_.]*")) continue;
            if (pkg.equals(getPackageName())) continue;
            if (!seen.add(pkg)) continue;
            boolean dis = "dis".equals(st);
            if (!launchable.contains(pkg) && !dis) continue;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS | PackageManager.MATCH_UNINSTALLED_PACKAGES);
                if (!dis && (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
            } catch (Exception e) {
                if (!dis) continue;
            }
            BItem bi = new BItem();
            bi.pkg = pkg;
            bi.state = st;
            try {
                bi.label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS)).toString();
            } catch (Exception e) {
                bi.label = pkg;
            }
            res.add(bi);
        }
        Collections.sort(res, new Comparator<BItem>() {
            public int compare(BItem a, BItem b) { return a.label.compareToIgnoreCase(b.label); }
        });
        synchronized (ball) {
            ball.clear();
            ball.addAll(res);
        }
        batteryReady = true;
        runOnUiThread(new Runnable() {
            public void run() {
                if (mode == 2) filter(search.getText().toString());
                updateTip();
            }
        });
    }

    void updateTip() {
        if (mode == 0) {
            int total, off, hide = 0;
            synchronized (all) {
                total = all.size();
                for (Item it : all) if (it.locked) hide++;
            }
            off = offMap.size();
            tip.setText(total + " 个应用会开机自启 · 已关 " + off + " 个 · 隐藏锁定 " + hide + " 个");
        } else if (mode == 2) {
            int un = 0, opt = 0, res = 0, dis = 0;
            synchronized (ball) {
                for (BItem b : ball) {
                    if ("un".equals(b.state)) un++;
                    else if ("res".equals(b.state)) res++;
                    else if ("dis".equals(b.state)) dis++;
                    else opt++;
                }
            }
            tip.setText(ball.size() + " 个第三方应用 · 无限制 " + un + " · 智能 " + opt + " · 受限 " + res + " · 禁用 " + dis);
        }
    }

    void loadRunning() {
        long t0 = System.currentTimeMillis();
        String out = root.run("sh '" + dir + "/run.sh'");
        HashSet<String> live = new HashSet<>();
        for (String line : out.split("\n")) {
            String t = line.trim();
            if (t.length() > 0) live.add(t);
        }
        procCount = live.size();
        String tp = root.run("pm list packages -3 2>/dev/null | sed 's/^package://'");
        PackageManager pm = getPackageManager();
        ArrayList<RunItem> res = new ArrayList<>();
        for (String line : tp.split("\n")) {
            String pkg = line.trim();
            if (!pkg.matches("[A-Za-z][A-Za-z0-9_.]*")) continue;
            if (pkg.equals(getPackageName())) continue;
            if (!live.contains(pkg) && !(pkg.length() > 15 && live.contains(pkg.substring(0, 15)))) continue;
            if (isSystemish(pm, pkg)) continue;
            RunItem r = new RunItem();
            r.pkg = pkg;
            try {
                r.label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS)).toString();
            } catch (Exception e) {
                r.label = pkg;
            }
            res.add(r);
        }
        Collections.sort(res, new Comparator<RunItem>() {
            public int compare(RunItem a, RunItem b) { return a.label.compareToIgnoreCase(b.label); }
        });
        synchronized (runall) {
            runall.clear();
            runall.addAll(res);
        }
        lastCost = ((System.currentTimeMillis() - t0) / 1000.0) + "s";
        runOnUiThread(new Runnable() {
            public void run() {
                filter(search.getText().toString());
                updateRunTip();
                if (procCount == 0) tip.setText("没抓到任何进程，检查 root 是否正常");
            }
        });
    }

    boolean isSystemish(PackageManager pm, String pkg) {
        String[] bad = {"com.zte.", "cn.zte.", "com.nubia.", "cn.nubia.", "com.android.",
                "com.google.", "com.qualcomm.", "com.qti.", "vendor.", "android."};
        for (String b : bad) if (pkg.startsWith(b)) return true;
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS);
            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) return true;
            if ((ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0) return true;
        } catch (Exception e) {
            return true;
        }
        return false;
    }

    int checkedCount() {
        int c = 0;
        synchronized (runall) {
            for (RunItem r : runall) if (r.checked) c++;
        }
        return c;
    }

    void updateRunTip() {
        int n = runall.size();
        int c = checkedCount();
        tip.setText(n + " 个应用正在运行" + (c > 0 ? " · 已选 " + c : "") + " · " + procCount + " 进程 · " + lastCost);
        bAuto.setText(c > 0 ? "停止所选(" + c + ")" : "停止所选");
    }

    void selectAll() {
        final boolean allOn = checkedCount() < runall.size();
        synchronized (runall) {
            for (RunItem r : runall) r.checked = allOn;
        }
        adapter.notifyDataSetChanged();
        updateRunTip();
    }

    void stopSelected() {
        ArrayList<String> pk = new ArrayList<>();
        synchronized (runall) {
            for (RunItem r : runall) if (r.checked) pk.add(r.pkg);
        }
        if (pk.isEmpty()) {
            Toast.makeText(this, "先勾选要停止的应用", Toast.LENGTH_SHORT).show();
            return;
        }
        final ArrayList<String> fpk = pk;
        tip.setText("正在停止 " + fpk.size() + " 个…");
        ex.execute(new Runnable() {
            public void run() {
                StringBuilder sb = new StringBuilder();
                for (String p : fpk) sb.append("am force-stop ").append(p).append("\n");
                root.run(sb.toString());
                runOnUiThread(new Runnable() {
                    public void run() {
                        Toast.makeText(MainActivity.this, "已停止 " + fpk.size() + " 个", Toast.LENGTH_SHORT).show();
                    }
                });
                loadRunning();
            }
        });
    }

    void filter(String q) {
        q = q == null ? "" : q.trim().toLowerCase();
        if (mode == 0) {
            shown.clear();
            synchronized (all) {
                for (Item it : all) {
                    if (it.locked && !showLocked) continue;
                    if (q.length() == 0 || it.label.toLowerCase().contains(q) || it.pkg.contains(q)) shown.add(it);
                }
            }
        } else if (mode == 1) {
            runshown.clear();
            synchronized (runall) {
                for (RunItem r : runall) {
                    if (q.length() == 0 || r.label.toLowerCase().contains(q) || r.pkg.contains(q)) runshown.add(r);
                }
            }
        } else {
            bshown.clear();
            synchronized (ball) {
                for (BItem b : ball) {
                    if (q.length() == 0 || b.label.toLowerCase().contains(q) || b.pkg.contains(q)) bshown.add(b);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    void setOff(final Item it, final boolean off) {
        if (it.busy) return;
        it.busy = true;
        adapter.notifyDataSetChanged();
        ex.execute(new Runnable() {
            public void run() {
                StringBuilder sb = new StringBuilder("sh '").append(dir).append("/apply.sh' ");
                sb.append(off ? "off " : "on ").append(q(it.pkg));
                ArrayList<String> cs = it.comps;
                if (!off && cs.isEmpty()) {
                    ArrayList<String> saved = offMap.get(it.pkg);
                    if (saved != null) cs = saved;
                }
                for (String c : cs) sb.append(' ').append(q(c));
                root.run(sb.toString());
                if (off) offMap.put(it.pkg, new ArrayList<>(it.comps));
                else offMap.remove(it.pkg);
                saveOffFile();
                it.off = off;
                it.busy = false;
                runOnUiThread(new Runnable() {
                    public void run() {
                        adapter.notifyDataSetChanged();
                        updateTip();
                    }
                });
            }
        });
    }

    void enableAll() {
        final int cnt;
        synchronized (ball) {
            int c = 0;
            for (BItem b : ball) if ("dis".equals(b.state)) c++;
            cnt = c;
        }
        new AlertDialog.Builder(this)
            .setTitle("解除全部禁用？")
            .setMessage(cnt > 0 ? "列表里 " + cnt + " 个被禁用的应用会恢复（pm enable），appops 与 standby bucket 一并回到默认。"
                    : "列表里没看到禁用项，将直接把系统里所有被禁用的第三方应用恢复。")
            .setPositiveButton("解禁", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) { batchBattery("enall"); }
            })
            .setNegativeButton("取消", null)
            .show();
    }

    void batchBattery(final String st) {
        if ("enall".equals(st)) {
            tip.setText("正在解除全部禁用…");
            ex.execute(new Runnable() {
                public void run() {
                    root.run("sh '" + dir + "/battery.sh' enall");
                    runOnUiThread(new Runnable() {
                        public void run() {
                            Toast.makeText(MainActivity.this, "已解除全部禁用", Toast.LENGTH_SHORT).show();
                        }
                    });
                    loadBattery();
                }
            });
            return;
        }
        final ArrayList<String> pk = new ArrayList<>();
        synchronized (ball) {
            for (BItem b : ball) pk.add(b.pkg);
        }
        if (pk.isEmpty()) {
            Toast.makeText(this, "列表为空，先刷新", Toast.LENGTH_SHORT).show();
            return;
        }
        tip.setText("正在批量设置 " + pk.size() + " 个 → " + stateName(st) + "…");
        ex.execute(new Runnable() {
            public void run() {
                StringBuilder sb = new StringBuilder();
                for (String p : pk) sb.append("sh '").append(dir).append("/battery.sh' set ").append(p).append(' ').append(st).append("\n");
                root.run(sb.toString());
                runOnUiThread(new Runnable() {
                    public void run() {
                        Toast.makeText(MainActivity.this, "已设置 " + pk.size() + " 个", Toast.LENGTH_SHORT).show();
                    }
                });
                loadBattery();
            }
        });
    }

    void setBattery(final BItem it, final String st) {
        it.state = st;
        adapter.notifyDataSetChanged();
        ex.execute(new Runnable() {
            public void run() {
                root.run("sh '" + dir + "/battery.sh' set " + q(it.pkg) + " " + st);
                loadBattery();
                runOnUiThread(new Runnable() {
                    public void run() {
                        updateTip();
                        Toast.makeText(MainActivity.this, it.label + " → " + stateName(st), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    static String stateName(String s) {
        if ("un".equals(s)) return "无限制";
        if ("res".equals(s)) return "受限";
        if ("dis".equals(s)) return "禁用";
        if ("ena".equals(s)) return "解禁";
        return "智能";
    }

    static int stateColor(String s) {
        if ("un".equals(s)) return 0xFF4CD07D;
        if ("res".equals(s)) return 0xFFFF9F5A;
        if ("dis".equals(s)) return 0xFFE0605C;
        return 0xFF6FA8FF;
    }

    void batteryDialog(final BItem it) {
        boolean off = "dis".equals(it.state);
        final String[] names = {"无限制（可后台常驻）", "智能（系统自动优化）", "受限（持久禁后台 + 立即停止）",
                off ? "解禁（恢复默认，可再次启动）" : "禁用（彻底不让它运行）"};
        final String[] keys = {"un", "opt", "res", off ? "ena" : "dis"};
        int cur = 1;
        if ("un".equals(it.state)) cur = 0;
        if ("res".equals(it.state)) cur = 2;
        if (off) cur = 3;
        new AlertDialog.Builder(this)
            .setTitle(it.label)
            .setSingleChoiceItems(names, cur, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int which) {
                    d.dismiss();
                    if ("dis".equals(keys[which])) confirmDisable(it);
                    else setBattery(it, keys[which]);
                }
            })
            .setNegativeButton("取消", null)
            .show();
    }

    void confirmDisable(final BItem it) {
        new AlertDialog.Builder(this)
            .setTitle("禁用 " + it.label + "？")
            .setMessage("禁用后桌面图标消失、通知收不到、任何广播都拉不起来。\n恢复：在本页点它选「解禁」，或点上方「全部解禁」。")
            .setPositiveButton("禁用", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    setBattery(it, "dis");
                }
            })
            .setNegativeButton("取消", null)
            .show();
    }

    String q(String s) {
        return "'" + s.replace("'", "") + "'";
    }

    void autoFirst() {
        if (getPreferences(0).getBoolean("did_auto", false)) return;
        final ArrayList<Item> target = new ArrayList<>();
        synchronized (all) {
            for (Item it : all) {
                if (it.off) continue;
                boolean hit = false;
                for (String p : preset()) if (p.equals(it.pkg)) { hit = true; break; }
                if (!hit) for (String p : BLOCK_LOCKED) if (p.equals(it.pkg)) { hit = true; break; }
                if (hit) target.add(it);
            }
        }
        if (target.isEmpty()) {
            getPreferences(0).edit().putBoolean("did_auto", true).commit();
            return;
        }
        for (Item it : target) {
            StringBuilder sb = new StringBuilder("sh '").append(dir).append("/apply.sh' off ").append(q(it.pkg));
            for (String c : it.comps) sb.append(' ').append(q(c));
            root.run(sb.toString());
            offMap.put(it.pkg, new ArrayList<>(it.comps));
            it.off = true;
        }
        saveOffFile();
        getPreferences(0).edit().putBoolean("did_auto", true).commit();
        runOnUiThread(new Runnable() {
            public void run() {
                adapter.notifyDataSetChanged();
                updateTip();
                Toast.makeText(MainActivity.this, presetName() + " 名单自动屏蔽 " + target.size() + " 个", Toast.LENGTH_LONG).show();
            }
        });
    }

    void autoBlock() {
        if (!ready) return;
        final ArrayList<Item> target = new ArrayList<>();
        synchronized (all) {
            for (Item it : all) {
                if (it.off || it.locked) continue;
                for (String p : preset()) {
                    if (p.equals(it.pkg)) {
                        target.add(it);
                        break;
                    }
                }
            }
        }
        if (target.isEmpty()) {
            Toast.makeText(this, presetName() + " 推荐名单里的应用都已关闭", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "按" + presetName() + "名单屏蔽 " + target.size() + " 个…", Toast.LENGTH_SHORT).show();
        ex.execute(new Runnable() {
            public void run() {
                for (Item it : target) {
                    StringBuilder sb = new StringBuilder("sh '").append(dir).append("/apply.sh' off ").append(q(it.pkg));
                    for (String c : it.comps) sb.append(' ').append(q(c));
                    root.run(sb.toString());
                    offMap.put(it.pkg, new ArrayList<>(it.comps));
                    it.off = true;
                    runOnUiThread(new Runnable() {
                        public void run() { adapter.notifyDataSetChanged(); }
                    });
                }
                saveOffFile();
                runOnUiThread(new Runnable() {
                    public void run() {
                        updateTip();
                        Toast.makeText(MainActivity.this, "完成", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    void resetAll() {
        final ArrayList<Map.Entry<String, ArrayList<String>>> snap = new ArrayList<>();
        for (Map.Entry<String, ArrayList<String>> e : offMap.entrySet())
            if (!isLocked(e.getKey())) snap.add(e);
        if (snap.isEmpty()) {
            Toast.makeText(this, "没有需要还原的", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "正在还原…", Toast.LENGTH_SHORT).show();
        ex.execute(new Runnable() {
            public void run() {
                for (Map.Entry<String, ArrayList<String>> e : snap) {
                    StringBuilder sb = new StringBuilder("sh '").append(dir).append("/apply.sh' on ").append(q(e.getKey()));
                    for (String c : e.getValue()) sb.append(' ').append(q(c));
                    root.run(sb.toString());
                    offMap.remove(e.getKey());
                }
                saveOffFile();
                synchronized (all) {
                    for (Item it : all) it.off = offMap.containsKey(it.pkg);
                }
                runOnUiThread(new Runnable() {
                    public void run() {
                        adapter.notifyDataSetChanged();
                        updateTip();
                        Toast.makeText(MainActivity.this, "已还原（锁定项保持不变）", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    class Adapter extends BaseAdapter {
        public int getCount() { return mode == 0 ? shown.size() : mode == 1 ? runshown.size() : bshown.size(); }

        public Object getItem(int i) { return mode == 0 ? shown.get(i) : mode == 1 ? runshown.get(i) : bshown.get(i); }

        public long getItemId(int i) { return i; }

        public int getViewTypeCount() { return 3; }

        public int getItemViewType(int i) { return mode; }

        public View getView(int pos, View cv, ViewGroup parent) {
            if (mode == 0) return rowSelf(pos, cv);
            if (mode == 1) return rowRun(pos, cv);
            return rowBattery(pos, cv);
        }

        View rowSelf(int pos, View cv) {
            LinearLayout row;
            CheckBox cb;
            TextView l1, l2;
            Object[] tag = null;
            if (cv != null && cv.getTag() instanceof Object[]) {
                Object[] t0 = (Object[]) cv.getTag();
                if (t0.length == 4 && "s".equals(t0[3])) tag = t0;
            }
            if (tag == null) {
                row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackground(round(0xFF161C25, dp(12)));
                row.setPadding(dp(12), dp(10), dp(12), dp(10));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                rlp.bottomMargin = dp(6);
                row.setLayoutParams(rlp);
                cb = new CheckBox(MainActivity.this);
                cb.setClickable(false);
                cb.setFocusable(false);
                row.addView(cb, new LinearLayout.LayoutParams(-2, -2));
                LinearLayout texts = new LinearLayout(MainActivity.this);
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.setPadding(dp(8), 0, 0, 0);
                l1 = new TextView(MainActivity.this);
                l1.setTextSize(15);
                l1.setTextColor(0xFFE6EAF2);
                l2 = new TextView(MainActivity.this);
                l2.setTextSize(11);
                l2.setTextColor(0xFF7C8798);
                texts.addView(l1);
                texts.addView(l2);
                row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
                row.setTag(new Object[]{cb, l1, l2, "s"});
            } else {
                row = (LinearLayout) cv;
                cb = (CheckBox) tag[0];
                l1 = (TextView) tag[1];
                l2 = (TextView) tag[2];
            }
            final Item it = shown.get(pos);
            cb.setChecked(it.off);
            cb.setEnabled(!it.locked);
            l1.setText(it.label);
            l1.setTextColor(it.locked ? 0xFF6B7484 : 0xFFE6EAF2);
            String sub = it.pkg + " · " + it.comps.size() + " 个开机接收器";
            if (it.comps.isEmpty() && it.off) sub = it.pkg + " · 已屏蔽（扫描不可见）";
            if (it.locked) sub = "[已锁定] " + sub;
            else if (it.sys) sub = "[系统] " + sub;
            if (it.busy) sub = "处理中… " + sub;
            l2.setText(sub);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (it.locked) {
                        Toast.makeText(MainActivity.this, it.label + " 属系统关键应用，已锁定不可操作", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!it.off && isWarn(it.pkg)) {
                        new AlertDialog.Builder(MainActivity.this)
                            .setTitle("确定要关闭？")
                            .setMessage(it.label + " 关闭后将不再后台常驻，可能收不到消息推送。")
                            .setPositiveButton("关闭", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d, int w) { setOff(it, true); }
                            })
                            .setNegativeButton("取消", null)
                            .show();
                        return;
                    }
                    setOff(it, !it.off);
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    try {
                        Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        i.setData(Uri.parse("package:" + it.pkg));
                        startActivity(i);
                    } catch (Exception ignored) {
                    }
                    return true;
                }
            });
            return row;
        }

        View rowBattery(int pos, View cv) {
            LinearLayout row;
            TextView l1, l2, chip;
            Object[] tag = null;
            if (cv != null && cv.getTag() instanceof Object[]) {
                Object[] t0 = (Object[]) cv.getTag();
                if (t0.length == 4 && "b".equals(t0[3])) tag = t0;
            }
            if (tag == null) {
                row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackground(round(0xFF161C25, dp(12)));
                row.setPadding(dp(12), dp(10), dp(12), dp(10));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                rlp.bottomMargin = dp(6);
                row.setLayoutParams(rlp);
                LinearLayout texts = new LinearLayout(MainActivity.this);
                texts.setOrientation(LinearLayout.VERTICAL);
                l1 = new TextView(MainActivity.this);
                l1.setTextSize(15);
                l1.setTextColor(0xFFE6EAF2);
                l2 = new TextView(MainActivity.this);
                l2.setTextSize(11);
                l2.setTextColor(0xFF7C8798);
                texts.addView(l1);
                texts.addView(l2);
                row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
                chip = new TextView(MainActivity.this);
                chip.setTextSize(12);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(dp(10), dp(5), dp(10), dp(5));
                row.addView(chip, new LinearLayout.LayoutParams(-2, -2));
                row.setTag(new Object[]{l1, l2, chip, "b"});
            } else {
                row = (LinearLayout) cv;
                l1 = (TextView) tag[0];
                l2 = (TextView) tag[1];
                chip = (TextView) tag[2];
            }
            final BItem it = bshown.get(pos);
            l1.setText(it.label);
            l2.setText(it.pkg);
            chip.setText(stateName(it.state));
            chip.setTextColor(0xFF10141B);
            chip.setBackground(round(stateColor(it.state), dp(12)));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { batteryDialog(it); }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    try {
                        Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        i.setData(Uri.parse("package:" + it.pkg));
                        startActivity(i);
                    } catch (Exception ignored) {
                    }
                    return true;
                }
            });
            return row;
        }

        View rowRun(int pos, View cv) {
            LinearLayout row;
            CheckBox cb;
            TextView l1, l2;
            Object[] tag = null;
            if (cv != null && cv.getTag() instanceof Object[]) {
                Object[] t0 = (Object[]) cv.getTag();
                if (t0.length == 4 && "r".equals(t0[3])) tag = t0;
            }
            if (tag == null) {
                row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackground(round(0xFF161C25, dp(12)));
                row.setPadding(dp(12), dp(10), dp(12), dp(10));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                rlp.bottomMargin = dp(6);
                row.setLayoutParams(rlp);
                cb = new CheckBox(MainActivity.this);
                cb.setClickable(false);
                cb.setFocusable(false);
                row.addView(cb, new LinearLayout.LayoutParams(-2, -2));
                LinearLayout texts = new LinearLayout(MainActivity.this);
                texts.setOrientation(LinearLayout.VERTICAL);
                l1 = new TextView(MainActivity.this);
                l1.setTextSize(15);
                l1.setTextColor(0xFFE6EAF2);
                l2 = new TextView(MainActivity.this);
                l2.setTextSize(11);
                l2.setTextColor(0xFF7C8798);
                texts.addView(l1);
                texts.addView(l2);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
                tlp.leftMargin = dp(8);
                row.addView(texts, tlp);
                row.setTag(new Object[]{l1, l2, cb, "r"});
            } else {
                row = (LinearLayout) cv;
                l1 = (TextView) tag[0];
                l2 = (TextView) tag[1];
                cb = (CheckBox) tag[2];
            }
            final RunItem it = runshown.get(pos);
            l1.setText(it.label);
            l2.setText(it.pkg);
            cb.setChecked(it.checked);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    it.checked = !it.checked;
                    adapter.notifyDataSetChanged();
                    updateRunTip();
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    try {
                        Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        i.setData(Uri.parse("package:" + it.pkg));
                        startActivity(i);
                    } catch (Exception ignored) {
                    }
                    return true;
                }
            });
            return row;
        }
    }

    static class Root {
        Process p;
        OutputStreamWriter w;
        BufferedReader r;

        synchronized boolean open() {
            try {
                p = new ProcessBuilder("su").redirectErrorStream(true).start();
                w = new OutputStreamWriter(p.getOutputStream());
                r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String t = run("id -u");
                return t.contains("0");
            } catch (Exception e) {
                return false;
            }
        }

        synchronized String run(String cmd) {
            if (w == null) return "";
            try {
                String mark = "__END_" + System.nanoTime() + "__";
                w.write(cmd + "\n");
                w.write("echo " + mark + "\n");
                w.flush();
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = r.readLine()) != null) {
                    l = l.replace("\r", "");
                    if (l.equals(mark)) break;
                    sb.append(l).append('\n');
                }
                return sb.toString();
            } catch (Exception e) {
                return "";
            }
        }
    }
}