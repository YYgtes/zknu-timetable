package com.zknu.timetable;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.ValueCallback;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * 周师课表
 * 本地离线课表 + 教务系统内嵌登录（登录后可一键同步课表、查成绩/考试/评教）。
 */
public class MainActivity extends Activity {

    private static final String SCHOOL_HOME = "https://jwgl.zknu.edu.cn/";
    private static final String PREFS = "zknu_timetable";
    private static final String KEY_DATA = "schedule_json";

    private LinearLayout root;
    private FrameLayout stage;
    private View toolbar;
    private TextView titleView;

    private WebView localWeb;
    private WebView schoolWeb;

    private SharedPreferences sp;
    private boolean schoolMode = false;
    private String pendingMenu = null;

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sp = getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        setupWindow();

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F4F5F7"));

        toolbar = buildToolbar();
        toolbar.setVisibility(View.GONE);

        stage = new FrameLayout(this);

        localWeb = buildWebView();
        localWeb.addJavascriptInterface(new Bridge(), "Android");
        localWeb.loadUrl("file:///android_asset/index.html");
        stage.addView(localWeb, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
        root.addView(stage, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private void setupWindow() {
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.parseColor("#1F6FEB"));
    }

    private View buildToolbar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Color.parseColor("#1F6FEB"));
        bar.setPadding(dp(4), 0, dp(8), 0);

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextColor(Color.WHITE);
        back.setTextSize(30);
        back.setGravity(Gravity.CENTER);
        back.setPadding(dp(12), 0, dp(12), dp(2));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { closeSchool(); }
        });
        bar.addView(back, new LinearLayout.LayoutParams(dp(48), ViewGroup.LayoutParams.MATCH_PARENT));

        titleView = new TextView(this);
        titleView.setText("教务系统 · 周口师范学院");
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(15);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setSingleLine(true);
        bar.addView(titleView, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView close = new TextView(this);
        close.setText("完成");
        close.setTextColor(Color.WHITE);
        close.setTextSize(14);
        close.setPadding(dp(12), dp(10), dp(8), dp(10));
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { closeSchool(); }
        });
        bar.addView(close);
        return bar;
    }

    private WebView buildWebView() {
        WebView wv = new WebView(this);
        wv.setBackgroundColor(Color.parseColor("#F4F5F7"));
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setUseWideViewPort(false);
        s.setLoadWithOverviewMode(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setSupportZoom(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (Build.VERSION.SDK_INT >= 21) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
            CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true);
        }
        CookieManager.getInstance().setAcceptCookie(true);
        wv.setWebChromeClient(new WebChromeClient());
        wv.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                view.loadUrl(url);
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (view == schoolWeb) onSchoolPageFinished(url);
            }
        });
        return wv;
    }

    /* ---------- 教务系统 ---------- */

    private void openSchoolMode(String menu) {
        pendingMenu = (menu == null || menu.length() == 0) ? null : menu;
        if (schoolWeb == null) {
            schoolWeb = buildWebView();
            schoolWeb.addJavascriptInterface(new Bridge(), "Android");
            stage.addView(schoolWeb, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            schoolWeb.loadUrl(SCHOOL_HOME);
        } else {
            if (pendingMenu != null) runMenuClick(pendingMenu);
        }
        schoolMode = true;
        localWeb.setVisibility(View.GONE);
        schoolWeb.setVisibility(View.VISIBLE);
        toolbar.setVisibility(View.VISIBLE);
    }

    private void closeSchool() {
        schoolMode = false;
        if (schoolWeb != null) schoolWeb.setVisibility(View.GONE);
        localWeb.setVisibility(View.VISIBLE);
        toolbar.setVisibility(View.GONE);
    }

    private void onSchoolPageFinished(String url) {
        if (url == null) return;
        if (url.contains("homes.action")) {
            String script = readAsset("sync.js") + "\n" + readAsset("inject.js");
            schoolWeb.evaluateJavascript(script, null);
            if (pendingMenu != null) {
                runMenuClick(pendingMenu);
                pendingMenu = null;
            }
        }
    }

    private void runMenuClick(final String label) {
        if (schoolWeb == null) return;
        String js = "(function(){var t=" + javaQuote(label) + ";var n=0;"
                + "var t1=setInterval(function(){n++;if(n>40){clearInterval(t1);return;}"
                + "var els=document.querySelectorAll('li');"
                + "for(var i=0;i<els.length;i++){if(els[i].innerText&&els[i].innerText.trim()===t){els[i].click();clearInterval(t1);return;}}"
                + "},250);})()";
        schoolWeb.evaluateJavascript(js, null);
    }

    /** 在已登录的教务系统页面里同步课表 */
    private void doSync() {
        if (schoolWeb == null || !schoolMode) {
            toast("请先打开教务系统并登录，登录后点右下角「同步课表到App」");
            openSchoolMode(null);
            return;
        }
        String url = schoolWeb.getUrl();
        if (url != null && url.contains("login")) {
            toast("请先在教务系统里登录，登录后再点「一键更新课表」");
            return;
        }
        String js = readAsset("sync.js")
                + "\n(function(){try{var r=zknuSyncSchedule();Android.saveSchedule(JSON.stringify(r));}"
                + "catch(e){Android.syncFailed('同步失败：'+e);}return '1';})()";
        schoolWeb.evaluateJavascript(js, null);
    }

    /* ---------- 文件 ---------- */

    private String readAsset(String name) {
        try {
            InputStream in = getAssets().open(name);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return new String(out.toByteArray(), "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    private static String javaQuote(String s) {
        if (s == null) return "''";
        return "'" + s.replace("\\", "\\\\").replace("'", "\\'") + "'";
    }

    private void toast(final String msg) {
        runOnUiThread(new Runnable() {
            public void run() {
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    /* ---------- 与网页交互 ---------- */

    private class Bridge {

        @JavascriptInterface
        public String getSchedule() {
            return sp.getString(KEY_DATA, "");
        }

        @JavascriptInterface
        public void saveSchedule(final String json) {
            if (json == null) return;
            String body = json;
            // 允许传入 {ok:true,...} 结构的同步结果
            boolean ok = body.indexOf("\"ok\":false") < 0 && body.indexOf("\"courses\"") >= 0;
            if (!ok) {
                String msg = "同步失败";
                int i = body.indexOf("\"msg\":\"");
                if (i >= 0) {
                    int j = body.indexOf("\"", i + 7);
                    if (j > i) msg = body.substring(i + 7, j);
                }
                toast(msg);
                return;
            }
            sp.edit().putString(KEY_DATA, body).apply();
            final int count = countCourses(body);
            runOnUiThread(new Runnable() {
                public void run() {
                    try {
                        localWeb.evaluateJavascript(
                                "window.onScheduleUpdated && window.onScheduleUpdated(" + jsString(json) + ")",
                                null);
                    } catch (Throwable ignored) {
                    }
                    toast("课表已更新：" + count + " 条记录");
                    closeSchool();
                }
            });
        }

        @JavascriptInterface
        public void syncFailed(final String msg) {
            toast(msg == null ? "同步失败" : msg);
        }

        @JavascriptInterface
        public void openSchool(final String menu) {
            runOnUiThread(new Runnable() {
                public void run() { openSchoolMode(menu); }
            });
        }

        @JavascriptInterface
        public void syncNow() {
            runOnUiThread(new Runnable() {
                public void run() { doSync(); }
            });
        }

        @JavascriptInterface
        public void clearData() {
            sp.edit().remove(KEY_DATA).apply();
        }

        @JavascriptInterface
        public void toast(final String msg) {
            MainActivity.this.toast(msg);
        }

        @JavascriptInterface
        public String version() {
            return "1.1";
        }
    }

    private static int countCourses(String json) {
        int c = 0, i = 0;
        while ((i = json.indexOf("\"entries\"", i + 1)) > 0) c++;
        return c;
    }

    private static String jsString(String s) {
        StringBuilder sb = new StringBuilder("'");
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\' || ch == '\'') sb.append('\\');
            if (ch == '\n') { sb.append("\\n"); continue; }
            if (ch == '\r') continue;
            sb.append(ch);
        }
        return sb.append("'").toString();
    }

    /* ---------- 返回键 ---------- */

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (schoolMode) {
                if (schoolWeb != null && schoolWeb.canGoBack()) {
                    schoolWeb.goBack();
                } else {
                    closeSchool();
                }
                return true;
            }
            final String js = "(function(){var s=document.getElementById('sheet');"
                    + "if(s&&s.classList.contains('show')){s.classList.remove('show');"
                    + "document.getElementById('mask').classList.remove('show');return '1';}return '0';})()";
            localWeb.evaluateJavascript(js, new ValueCallback<String>() {
                @Override
                public void onReceiveValue(String value) {
                    boolean handled = value != null && value.indexOf("1") >= 0;
                    if (handled) return;
                    if (localWeb.canGoBack()) {
                        localWeb.goBack();
                    } else {
                        finish();
                    }
                }
            });
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
