package com.extbrowser.lite;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.Base64;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.ConsoleMessage;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    private static final String HOME_URL = "https://extbrowser.local/";
    private static final String PREFS_NAME = "extbrowser_lite_prefs";
    private static final String KEY_DOWNLOADS = "downloads";
    private static final String KEY_BOOKMARKS = "bookmarks";
    private static final String KEY_HISTORY = "history";
    private static final String KEY_SAVED_TABS = "saved_tabs";
    private static final String KEY_SAVED_TAB_INDEX = "saved_tab_index";
    private static final String KEY_DESKTOP = "desktop_mode";
    private static final String KEY_STRIP_WV = "strip_wv_ua";
    private static final String KEY_LAST_JS = "last_js";
    private static final String KEY_SEEN_HOSTS = "seen_cookie_hosts";
    private static final String KEY_DT_REMOTE_DEBUG = "dt_remote_debug";
    private static final String KEY_DT_FLOATING_BTN = "dt_floating_btn";
    private static final String KEY_DT_PRESERVE_LOG = "dt_preserve_log";
    private static final String KEY_DT_HOOK_NET = "dt_hook_net";

    private static final String DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    private static final int MAX_SEEN_URLS = 400;
    private static final int MAX_SEEN_HOSTS = 120;
    private static final int MAX_CONSOLE_LOGS = 250;
    private static final int MAX_NETWORK_LOGS = 200;
    private static final int MAX_NETWORK_RENDER = 100;
    private static final int MAX_DOM_PREVIEW = 60000;
    private static final int MAX_HISTORY_ITEMS = 300;
    private static final int MAX_SAVED_TABS = 20;

    private static final Set<String> MULTI_PART_TLDS = new HashSet<>(Arrays.asList(
            "co.id", "ac.id", "or.id", "web.id", "go.id", "sch.id", "my.id", "biz.id", "net.id",
            "co.uk", "org.uk", "ac.uk", "gov.uk",
            "com.au", "net.au", "org.au",
            "co.jp", "ne.jp", "or.jp",
            "com.br", "com.sg", "co.nz", "co.in", "com.my", "com.ph",
            "co.kr", "co.th", "com.tw", "com.hk", "com.mx", "co.za", "com.tr"
    ));

    private static final String[] SESSION_KEYWORDS = new String[]{
            "sess", "sid", "session", "token", "auth", "jwt", "login", "logged",
            "user", "account", "uid", "remember", "credential", "oauth", "access",
            "refresh", "id_token", "csrf", "xsrf", "laravel", "ci_session",
            "wordpress_", "wp-settings", "connect.sid", "phpsessid", "jsessionid",
            "aspsessionid", "asp.net", "rack.session", "django"
    };

    private static final int REQ_FILE_CHOOSER = 1001;
    private static final int REQ_STORAGE_PERM = 1002;
    private static final int REQ_NOTIF_PERM = 1003;

    private static final int MENU_COOKIES = 1;
    private static final int MENU_DEVTOOLS = 2;
    private static final int MENU_DT_FLOAT = 3;
    private static final int MENU_DOWNLOADS = 4;
    private static final int MENU_DESKTOP = 5;
    private static final int MENU_STRIP_WV = 6;
    private static final int MENU_BOOKMARK_ADD = 7;
    private static final int MENU_BOOKMARKS = 8;
    private static final int MENU_RUN_JS = 9;
    private static final int MENU_COPY_URL = 10;
    private static final int MENU_SHARE = 11;
    private static final int MENU_CLEAR_CACHE = 12;
    private static final int MENU_CLEAR_COOKIES = 13;
    private static final int MENU_HISTORY = 14;

    private static final String DEVTOOLS_NET_HOOK_JS =
            "(function(){"
            + "if(window.__extDtHooked)return;window.__extDtHooked=true;"
            + "function safeStr(v){try{if(v==null)return '';if(typeof v==='string')return v.slice(0,4000);"
            + "if(typeof URLSearchParams!=='undefined'&&v instanceof URLSearchParams)return v.toString().slice(0,4000);"
            + "return String(v).slice(0,4000);}catch(e){return '';}}"
            + "function hdrMap(h){var o={};try{if(!h)return o;if(h.forEach){h.forEach(function(v,k){o[k]=v;});}"
            + "else if(Array.isArray(h)){h.forEach(function(p){if(p&&p.length>=2)o[p[0]]=p[1];});}"
            + "else if(typeof h==='object'){Object.keys(h).forEach(function(k){o[k]=String(h[k]);});}}catch(e){}return o;}"
            + "function send(obj){try{if(window.AndroidDevTools&&window.AndroidDevTools.logNetwork){"
            + "window.AndroidDevTools.logNetwork(JSON.stringify(obj));}}catch(e){}}"
            + "if(window.fetch){var origFetch=window.fetch;"
            + "window.fetch=function(input,init){"
            + "var url=(typeof input==='string')?input:(input&&input.url?input.url:'');"
            + "var method=(init&&init.method)?init.method:(input&&input.method?input.method:'GET');"
            + "var reqH=hdrMap((init&&init.headers)||(input&&input.headers));"
            + "var reqB=safeStr(init&&init.body);var t0=Date.now();"
            + "return origFetch.apply(this,arguments).then(function(res){"
            + "var dur=Date.now()-t0;var resH=hdrMap(res.headers);var ct=(resH['content-type']||resH['Content-Type']||'');"
            + "try{var cl=res.clone();cl.text().then(function(txt){"
            + "send({source:'FETCH',method:method,url:String(url),status:res.status,durationMs:dur,type:ct,"
            + "reqHeaders:reqH,reqBody:reqB,resHeaders:resH,resBody:(txt||'').slice(0,8000)});"
            + "}).catch(function(){send({source:'FETCH',method:method,url:String(url),status:res.status,durationMs:dur,type:ct,"
            + "reqHeaders:reqH,reqBody:reqB,resHeaders:resH,resBody:''});});}catch(e){"
            + "send({source:'FETCH',method:method,url:String(url),status:res.status,durationMs:dur,type:ct,"
            + "reqHeaders:reqH,reqBody:reqB,resHeaders:resH,resBody:''});}return res;"
            + "}).catch(function(err){send({source:'FETCH',method:method,url:String(url),status:-1,durationMs:Date.now()-t0,"
            + "type:'error',reqHeaders:reqH,reqBody:reqB,resHeaders:{},resBody:String(err)});throw err;});};}"
            + "var origOpen=XMLHttpRequest.prototype.open;var origSend=XMLHttpRequest.prototype.send;"
            + "var origHdr=XMLHttpRequest.prototype.setRequestHeader;"
            + "XMLHttpRequest.prototype.open=function(m,u){this.__dt={method:m||'GET',url:String(u||''),reqH:{},t0:0};return origOpen.apply(this,arguments);};"
            + "XMLHttpRequest.prototype.setRequestHeader=function(k,v){try{if(this.__dt)this.__dt.reqH[k]=v;}catch(e){}return origHdr.apply(this,arguments);};"
            + "XMLHttpRequest.prototype.send=function(body){var self=this;if(self.__dt){self.__dt.t0=Date.now();self.__dt.reqB=safeStr(body);"
            + "self.addEventListener('loadend',function(){try{var d=self.__dt;var raw=self.getAllResponseHeaders()||'';"
            + "var resH={};raw.split(/\\r?\\n/).forEach(function(ln){var i=ln.indexOf(':');if(i>0)resH[ln.slice(0,i).trim()]=ln.slice(i+1).trim();});"
            + "var rb='';try{if(!self.responseType||self.responseType==='text')rb=(self.responseText||'').slice(0,8000);}catch(e){}"
            + "send({source:'XHR',method:d.method,url:d.url,status:self.status||-1,durationMs:Date.now()-d.t0,"
            + "type:resH['content-type']||resH['Content-Type']||'',reqHeaders:d.reqH,reqBody:d.reqB,resHeaders:resH,resBody:rb});}catch(e){}});}"
            + "return origSend.apply(this,arguments);};})();";

    private FrameLayout rootLayout;
    private EditText urlBar;
    private ImageButton btnReload;
    private ImageButton btnBack;
    private ImageButton btnForward;
    private ProgressBar progressBar;
    private FrameLayout webContainer;
    private FrameLayout fullscreenContainer;
    private TextView tabCountText;
    private TextView floatingDevBtn;

    private final List<TabItem> tabs = new ArrayList<>();
    private final Set<String> seenCookieUrls = Collections.synchronizedSet(new LinkedHashSet<String>());
    private final Set<String> seenHosts = Collections.synchronizedSet(new LinkedHashSet<String>());
    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    private TabItem currentTab;
    private String mobileUserAgent = "";
    private boolean desktopMode = false;
    private boolean stripWv = false;

    // DevTools state
    private boolean remoteDebuggingEnabled = false;
    private boolean floatingDevBtnEnabled = false;
    private boolean preserveLog = true;
    private volatile boolean devtoolsHookEnabled = false;
    private volatile boolean devtoolsRecordNetwork = true;
    private int lastDevToolsTab = 0; // 0=Console, 1=Network, 2=Elements, 3=Storage, 4=Info
    private int lastConsoleFilter = 0; // 0=All, 1=Error, 2=Warn, 3=Log
    private int lastStorageMode = 0; // 0=localStorage, 1=sessionStorage, 2=Cookies
    private String lastNetworkFilter = "";
    private String lastSelectorQuery = "";
    private Runnable activeConsoleRefresh;
    private Runnable activeNetworkRefresh;
    private boolean consoleRefreshQueued = false;
    private boolean networkRefreshQueued = false;

    private ValueCallback<Uri[]> fileUploadCallback;
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;

    private PendingDownload pendingDownload;
    private volatile boolean allowBlobCallback = false;
    private SharedPreferences prefs;

    private static class TabItem {
        WebView webView;
        String url = HOME_URL;
        String title = "Tab Baru";
        boolean isLoading = false;
        int progress = 0;
        final List<ConsoleEntry> consoleLogs = new ArrayList<>();
        final List<NetworkEntry> networkLogs = new ArrayList<>();
    }

    private static class ConsoleEntry {
        String level;
        String message;
        String source;
        int line;
        String time;
    }

    private static class NetworkEntry {
        String source; // REQ, FETCH, XHR
        String method;
        String url;
        int status; // 0 = passive intercept, -1 = network error
        long durationMs;
        String type;
        String time;
        Map<String, String> reqHeaders;
        String reqBody;
        Map<String, String> resHeaders;
        String resBody;
    }

    private static class PendingDownload {
        String url;
        String fileName;
        String mimeType;
        String userAgent;
        String referer;
        byte[] rawBytes;
    }

    private static class CookieRecord {
        String name;
        String value;
        String domain;
        String sourceUrl;
    }

    private static class CookieBundle {
        String url;
        String host;
        String rootDomain;
        String userAgent;
        String cfClearance = "";
        String cfBm = "";
        int totalCount;
        int scannedUrlsCount;
        boolean scanAllDomains;
        String headerFormat = "";
        String jsonCookiesFormat = "[]";
        String bundleJsonFormat = "{}";
        String summaryTextFormat = "";
        List<String> sessionCookieNames = new ArrayList<>();
        List<String> otherCookieDomains = new ArrayList<>();
    }

    private final BroadcastReceiver downloadReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (!DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction())) {
                return;
            }
            long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
            if (id <= 0 || !hasDownloadId(id)) {
                return;
            }
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (dm == null) return;
            Cursor cursor = null;
            try {
                DownloadManager.Query q = new DownloadManager.Query().setFilterById(id);
                cursor = dm.query(q);
                if (cursor != null && cursor.moveToFirst()) {
                    int statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS);
                    int titleIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TITLE);
                    int status = statusIdx >= 0 ? cursor.getInt(statusIdx) : -1;
                    String title = titleIdx >= 0 ? cursor.getString(titleIdx) : "file";
                    if (status == DownloadManager.STATUS_SUCCESSFUL) {
                        toast("Download selesai: " + title);
                    } else if (status == DownloadManager.STATUS_FAILED) {
                        toast("Download gagal: " + title);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (cursor != null) cursor.close();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setupSystemBars();

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        desktopMode = prefs.getBoolean(KEY_DESKTOP, false);
        stripWv = prefs.getBoolean(KEY_STRIP_WV, false);
        remoteDebuggingEnabled = prefs.getBoolean(KEY_DT_REMOTE_DEBUG, false);
        floatingDevBtnEnabled = prefs.getBoolean(KEY_DT_FLOATING_BTN, false);
        preserveLog = prefs.getBoolean(KEY_DT_PRESERVE_LOG, true);
        devtoolsHookEnabled = prefs.getBoolean(KEY_DT_HOOK_NET, false);
        applyRemoteDebuggingState();
        loadSeenHosts();

        rootLayout = findViewById(R.id.rootLayout);
        urlBar = findViewById(R.id.urlBar);
        btnReload = findViewById(R.id.btnReload);
        ImageButton btnMenu = findViewById(R.id.btnMenu);
        progressBar = findViewById(R.id.progressBar);
        webContainer = findViewById(R.id.webContainer);
        fullscreenContainer = findViewById(R.id.fullscreenContainer);
        btnBack = findViewById(R.id.btnBack);
        btnForward = findViewById(R.id.btnForward);
        ImageButton btnHome = findViewById(R.id.btnHome);
        ImageButton btnDownload = findViewById(R.id.btnDownload);
        ImageButton btnCookie = findViewById(R.id.btnCookie);
        FrameLayout btnTabs = findViewById(R.id.btnTabs);
        tabCountText = findViewById(R.id.tabCountText);

        setupFloatingDevToolsButton();
        CookieManager.getInstance().setAcceptCookie(true);

        IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(downloadReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(downloadReceiver, filter);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF_PERM);
        }

        urlBar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN)) {
                navigateFromInput(urlBar.getText().toString());
                hideKeyboard();
                urlBar.clearFocus();
                return true;
            }
            return false;
        });

        urlBar.setOnFocusChangeListener((v, hasFocus) -> {
            if (currentTab == null) return;
            if (hasFocus) {
                if (HOME_URL.equals(currentTab.url)) {
                    urlBar.setText("");
                } else {
                    urlBar.setText(currentTab.url);
                    urlBar.selectAll();
                }
            } else {
                updateUrlBar(currentTab.url);
            }
        });

        btnReload.setOnClickListener(v -> {
            if (currentTab == null) return;
            if (currentTab.isLoading) {
                currentTab.webView.stopLoading();
            } else if (HOME_URL.equals(currentTab.url)) {
                loadHomePage(currentTab);
            } else {
                currentTab.webView.reload();
            }
        });

        btnMenu.setOnClickListener(this::showMainMenu);

        btnBack.setOnClickListener(v -> {
            if (currentTab != null && currentTab.webView.canGoBack()) {
                currentTab.webView.goBack();
            }
        });

        btnForward.setOnClickListener(v -> {
            if (currentTab != null && currentTab.webView.canGoForward()) {
                currentTab.webView.goForward();
            }
        });

        btnHome.setOnClickListener(v -> {
            if (currentTab != null) loadHomePage(currentTab);
        });

        btnDownload.setOnClickListener(v -> showDownloadsDialog());
        btnCookie.setOnClickListener(v -> showCookiesDialog());
        btnTabs.setOnClickListener(v -> showTabsDialog());

        String startUrl = extractIntentUrl(getIntent());
        restoreTabSession(startUrl);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String url = extractIntentUrl(intent);
        if (url != null) {
            createTab(url, true);
        }
    }

    private String extractIntentUrl(Intent intent) {
        if (intent != null && Intent.ACTION_VIEW.equals(intent.getAction()) && intent.getData() != null) {
            String data = intent.getDataString();
            if (data != null && (data.startsWith("http://") || data.startsWith("https://"))) {
                return data;
            }
        }
        return null;
    }

    private void setupSystemBars() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    private void applyRemoteDebuggingState() {
        try {
            WebView.setWebContentsDebuggingEnabled(remoteDebuggingEnabled);
        } catch (Throwable ignored) {
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupFloatingDevToolsButton() {
        TextView btn = new TextView(this);
        btn.setText("DT");
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(12f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#CC1A73E8"));
        bg.setStroke(dp(1), Color.parseColor("#88FFFFFF"));
        btn.setBackground(bg);
        btn.setElevation(dp(4));

        int size = dp(44);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size);
        lp.gravity = Gravity.BOTTOM | Gravity.END;
        lp.bottomMargin = dp(64);
        lp.rightMargin = dp(12);

        btn.setOnTouchListener(new View.OnTouchListener() {
            private float startRawX;
            private float startRawY;
            private float startX;
            private float startY;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startRawX = event.getRawX();
                        startRawY = event.getRawY();
                        startX = v.getX();
                        startY = v.getY();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - startRawX;
                        float dy = event.getRawY() - startRawY;
                        if (Math.abs(dx) > dp(8) || Math.abs(dy) > dp(8)) {
                            moved = true;
                        }
                        if (moved && rootLayout != null) {
                            float maxX = Math.max(0, rootLayout.getWidth() - v.getWidth());
                            float maxY = Math.max(0, rootLayout.getHeight() - v.getHeight());
                            float nx = Math.max(0, Math.min(maxX, startX + dx));
                            float ny = Math.max(0, Math.min(maxY, startY + dy));
                            v.setX(nx);
                            v.setY(ny);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) {
                            showDevToolsDialog();
                        }
                        return true;
                    default:
                        return false;
                }
            }
        });

        floatingDevBtn = btn;
        floatingDevBtn.setVisibility(floatingDevBtnEnabled ? View.VISIBLE : View.GONE);
        if (rootLayout != null) {
            rootLayout.addView(floatingDevBtn, lp);
        }
    }

    private void updateFloatingDevBtnVisibility() {
        if (floatingDevBtn != null) {
            floatingDevBtn.setVisibility(floatingDevBtnEnabled ? View.VISIBLE : View.GONE);
        }
    }

    // ==================== LIFECYCLE & SESSION ====================

    @Override
    protected void onPause() {
        super.onPause();
        saveTabSession();
        saveSeenHosts();
        try {
            CookieManager.getInstance().flush();
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        saveTabSession();
        saveSeenHosts();
        try {
            unregisterReceiver(downloadReceiver);
        } catch (Exception ignored) {
        }
        activeConsoleRefresh = null;
        activeNetworkRefresh = null;
        for (TabItem t : tabs) {
            try {
                t.webView.stopLoading();
                t.webView.removeAllViews();
                t.webView.destroy();
            } catch (Throwable ignored) {
            }
        }
        tabs.clear();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (customView != null) {
            hideCustomView();
            return;
        }
        if (currentTab != null && currentTab.webView.canGoBack()) {
            currentTab.webView.goBack();
            return;
        }
        if (tabs.size() > 1 && currentTab != null) {
            closeTab(currentTab);
            return;
        }
        saveTabSession();
        super.onBackPressed();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE_CHOOSER) {
            Uri[] results = null;
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int count = data.getClipData().getItemCount();
                    results = new Uri[count];
                    for (int i = 0; i < count; i++) {
                        results[i] = data.getClipData().getItemAt(i).getUri();
                    }
                } else if (data.getData() != null) {
                    results = new Uri[]{data.getData()};
                }
            }
            if (fileUploadCallback != null) {
                fileUploadCallback.onReceiveValue(results);
                fileUploadCallback = null;
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE_PERM) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (pendingDownload != null) {
                    PendingDownload pd = pendingDownload;
                    pendingDownload = null;
                    if (pd.rawBytes != null) {
                        saveBytesToDownloads(pd.fileName, pd.mimeType, pd.rawBytes);
                    } else if (pd.url != null) {
                        enqueueDownload(pd.url, pd.userAgent, pd.referer, pd.fileName, pd.mimeType);
                    }
                }
            } else {
                pendingDownload = null;
                toast("Izin penyimpanan ditolak.");
            }
        }
    }

    private void saveTabSession() {
        if (prefs == null) return;
        try {
            JSONArray arr = new JSONArray();
            int activeIdx = 0;
            for (int i = 0; i < tabs.size(); i++) {
                TabItem t = tabs.get(i);
                JSONObject o = new JSONObject();
                o.put("url", t.url == null ? HOME_URL : t.url);
                o.put("title", t.title == null ? "Tab Baru" : t.title);
                arr.put(o);
                if (t == currentTab) activeIdx = i;
            }
            prefs.edit()
                    .putString(KEY_SAVED_TABS, arr.toString())
                    .putInt(KEY_SAVED_TAB_INDEX, activeIdx)
                    .apply();
        } catch (Exception ignored) {
        }
    }

    private void restoreTabSession(String startUrl) {
        boolean restored = false;
        try {
            String raw = prefs.getString(KEY_SAVED_TABS, "[]");
            int savedIndex = prefs.getInt(KEY_SAVED_TAB_INDEX, 0);
            JSONArray arr = new JSONArray(raw);
            int limit = Math.min(arr.length(), MAX_SAVED_TABS);
            for (int i = 0; i < limit; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String u = o.optString("url", HOME_URL);
                String t = o.optString("title", "Tab Baru");
                TabItem tab = createTab(u, false);
                tab.title = t;
                restored = true;
            }
            if (restored) {
                int idx = Math.max(0, Math.min(tabs.size() - 1, savedIndex));
                switchTab(tabs.get(idx));
            }
        } catch (Exception ignored) {
        }
        if (!restored) {
            createTab(startUrl != null ? startUrl : HOME_URL, true);
        } else if (startUrl != null) {
            createTab(startUrl, true);
        }
    }

    // ==================== TAB MANAGEMENT ====================

    private TabItem createTab(String initialUrl, boolean makeActive) {
        TabItem tab = new TabItem();
        tab.url = (initialUrl == null || initialUrl.trim().isEmpty()) ? HOME_URL : initialUrl;
        tab.title = HOME_URL.equals(tab.url) ? "Beranda" : "Memuat...";
        tab.webView = buildWebView(tab);
        tabs.add(tab);
        updateTabCount();

        if (HOME_URL.equals(tab.url)) {
            loadHomePage(tab);
        } else {
            tab.webView.loadUrl(tab.url);
        }

        if (makeActive) {
            switchTab(tab);
        }
        saveTabSession();
        return tab;
    }

    private void switchTab(TabItem tab) {
        if (tab == null) return;
        currentTab = tab;
        webContainer.removeAllViews();
        ViewGroup parent = (ViewGroup) tab.webView.getParent();
        if (parent != null) parent.removeView(tab.webView);
        webContainer.addView(tab.webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        updateUrlBar(tab.url);
        updateNavButtons();
        progressBar.setProgress(tab.progress);
        progressBar.setVisibility(tab.isLoading ? View.VISIBLE : View.GONE);
        updateReloadIcon(tab.isLoading);
        updateTabCount();
        saveTabSession();
    }

    private void closeTab(TabItem tab) {
        if (tab == null) return;
        int idx = tabs.indexOf(tab);
        if (idx < 0) return;

        tabs.remove(idx);
        try {
            tab.webView.stopLoading();
            tab.webView.removeAllViews();
            tab.webView.destroy();
        } catch (Throwable ignored) {
        }

        if (tabs.isEmpty()) {
            createTab(HOME_URL, true);
            return;
        }
        if (tab == currentTab) {
            int nextIdx = Math.max(0, Math.min(tabs.size() - 1, idx));
            switchTab(tabs.get(nextIdx));
        } else {
            updateTabCount();
            saveTabSession();
        }
    }

    private void updateTabCount() {
        if (tabCountText != null) {
            tabCountText.setText(String.valueOf(tabs.size()));
        }
    }

    private void updateNavButtons() {
        if (currentTab == null) return;
        boolean canBack = currentTab.webView.canGoBack();
        boolean canFwd = currentTab.webView.canGoForward();
        btnBack.setEnabled(canBack);
        btnBack.setAlpha(canBack ? 1.0f : 0.35f);
        btnForward.setEnabled(canFwd);
        btnForward.setAlpha(canFwd ? 1.0f : 0.35f);
    }

    private void updateReloadIcon(boolean loading) {
        if (btnReload != null) {
            btnReload.setImageResource(loading
                    ? android.R.drawable.ic_menu_close_clear_cancel
                    : android.R.drawable.ic_menu_rotate);
        }
    }

    private void updateUrlBar(String url) {
        if (urlBar == null || urlBar.hasFocus()) return;
        if (url == null || HOME_URL.equals(url)) {
            urlBar.setText("");
        } else {
            urlBar.setText(url);
        }
    }

    // ==================== WEBVIEW SETUP ====================

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private WebView buildWebView(final TabItem tab) {
        WebView wv = new WebView(this);
        WebSettings s = wv.getSettings();
        if (mobileUserAgent == null || mobileUserAgent.isEmpty()) {
            mobileUserAgent = s.getUserAgentString();
        }
        applyUserAgentToSettings(s);

        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setSupportMultipleWindows(true);
        s.setSupportZoom(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true);

        wv.addJavascriptInterface(new BlobDownloaderBridge(), "AndroidBlobDownloader");
        wv.addJavascriptInterface(new DevToolsJsBridge(tab), "AndroidDevTools");

        wv.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
            String referer = (tab.url != null && !HOME_URL.equals(tab.url)) ? tab.url : null;
            String fileName = URLUtil.guessFileName(url, contentDisposition, mimeType);
            if (url == null) return;
            if (url.startsWith("data:")) {
                handleDataUrlDownload(url, fileName, mimeType);
            } else if (url.startsWith("blob:")) {
                triggerBlobDownload(wv, url, fileName, mimeType);
            } else {
                enqueueDownload(url, userAgent, referer, fileName, mimeType);
            }
        });

        wv.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                return handleOverrideUrl(view, uri != null ? uri.toString() : null);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleOverrideUrl(view, url);
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (request != null && request.getUrl() != null) {
                    String reqUrl = request.getUrl().toString();
                    recordSeenUrl(reqUrl);
                    if (devtoolsRecordNetwork && reqUrl.startsWith("http")) {
                        NetworkEntry entry = new NetworkEntry();
                        entry.source = "REQ";
                        entry.method = request.getMethod() != null ? request.getMethod() : "GET";
                        entry.url = reqUrl;
                        entry.status = 0;
                        entry.durationMs = 0;
                        entry.type = guessResourceType(reqUrl, request.getRequestHeaders());
                        entry.time = nowTime();
                        entry.reqHeaders = request.getRequestHeaders() != null
                                ? new LinkedHashMap<>(request.getRequestHeaders())
                                : new LinkedHashMap<>();
                        entry.reqBody = "";
                        entry.resHeaders = new LinkedHashMap<>();
                        entry.resBody = "";
                        addNetworkEntry(tab, entry);
                    }
                }
                return super.shouldInterceptRequest(view, request);
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                if (!preserveLog) {
                    synchronized (tab.consoleLogs) {
                        tab.consoleLogs.clear();
                    }
                    synchronized (tab.networkLogs) {
                        tab.networkLogs.clear();
                    }
                }
                tab.url = url != null ? url : HOME_URL;
                tab.isLoading = true;
                tab.progress = 10;
                recordSeenUrl(tab.url);
                if (tab == currentTab) {
                    updateUrlBar(tab.url);
                    progressBar.setVisibility(View.VISIBLE);
                    progressBar.setProgress(10);
                    updateReloadIcon(true);
                    updateNavButtons();
                }
                if (devtoolsHookEnabled && tab.url.startsWith("http")) {
                    injectDevToolsNetHook(view);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                tab.url = url != null ? url : HOME_URL;
                tab.isLoading = false;
                tab.progress = 100;
                String title = view.getTitle();
                if (title != null && !title.trim().isEmpty()) {
                    tab.title = title;
                } else if (HOME_URL.equals(tab.url)) {
                    tab.title = "Beranda";
                } else {
                    tab.title = extractHost(tab.url);
                }
                recordSeenUrl(tab.url);
                if (tab.url.startsWith("http") && !HOME_URL.equals(tab.url)) {
                    addHistoryEntry(tab.title, tab.url);
                }
                try {
                    CookieManager.getInstance().flush();
                } catch (Throwable ignored) {
                }
                if (devtoolsHookEnabled && tab.url.startsWith("http")) {
                    injectDevToolsNetHook(view);
                }
                if (tab == currentTab) {
                    updateUrlBar(tab.url);
                    progressBar.setVisibility(View.GONE);
                    updateReloadIcon(false);
                    updateNavButtons();
                }
                saveTabSession();
            }
        });

        wv.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                tab.progress = newProgress;
                tab.isLoading = newProgress < 100;
                if (tab == currentTab) {
                    progressBar.setProgress(newProgress);
                    progressBar.setVisibility(newProgress < 100 ? View.VISIBLE : View.GONE);
                    updateReloadIcon(newProgress < 100);
                }
            }

            @Override
            public void onReceivedTitle(WebView view, String title) {
                if (title != null && !title.trim().isEmpty()) {
                    tab.title = title;
                    saveTabSession();
                }
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage cm) {
                if (cm != null) {
                    ConsoleEntry entry = new ConsoleEntry();
                    entry.level = cm.messageLevel() != null ? cm.messageLevel().name() : "LOG";
                    entry.message = cm.message() != null ? cm.message() : "";
                    entry.source = cm.sourceId() != null ? cm.sourceId() : "";
                    entry.line = cm.lineNumber();
                    entry.time = nowTime();
                    synchronized (tab.consoleLogs) {
                        tab.consoleLogs.add(entry);
                        while (tab.consoleLogs.size() > MAX_CONSOLE_LOGS) {
                            tab.consoleLogs.remove(0);
                        }
                    }
                    scheduleConsoleRefresh();
                }
                return true;
            }

            @Override
            public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(extractHost(url))
                        .setMessage(message)
                        .setPositiveButton("OK", (d, w) -> result.confirm())
                        .setOnCancelListener(d -> result.cancel())
                        .show();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(extractHost(url))
                        .setMessage(message)
                        .setPositiveButton("OK", (d, w) -> result.confirm())
                        .setNegativeButton("Batal", (d, w) -> result.cancel())
                        .setOnCancelListener(d -> result.cancel())
                        .show();
                return true;
            }

            @Override
            public boolean onJsPrompt(WebView view, String url, String message,
                                      String defaultValue, JsPromptResult result) {
                EditText input = new EditText(MainActivity.this);
                input.setText(defaultValue);
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(extractHost(url))
                        .setMessage(message)
                        .setView(input)
                        .setPositiveButton("OK", (d, w) -> result.confirm(input.getText().toString()))
                        .setNegativeButton("Batal", (d, w) -> result.cancel())
                        .setOnCancelListener(d -> result.cancel())
                        .show();
                return true;
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
                TabItem newTab = createTab(HOME_URL, true);
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(newTab.webView);
                resultMsg.sendToTarget();
                return true;
            }

            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback,
                                             FileChooserParams fileChooserParams) {
                if (fileUploadCallback != null) {
                    fileUploadCallback.onReceiveValue(null);
                }
                fileUploadCallback = filePathCallback;
                Intent intent;
                try {
                    intent = fileChooserParams.createIntent();
                    intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                } catch (Exception e) {
                    intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                }
                try {
                    startActivityForResult(intent, REQ_FILE_CHOOSER);
                } catch (ActivityNotFoundException e) {
                    fileUploadCallback = null;
                    toast("Tidak ada aplikasi pemilih file.");
                    return false;
                }
                return true;
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customView = view;
                customViewCallback = callback;
                fullscreenContainer.removeAllViews();
                fullscreenContainer.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                fullscreenContainer.setVisibility(View.VISIBLE);
            }

            @Override
            public void onHideCustomView() {
                hideCustomView();
            }
        });

        return wv;
    }

    private void hideCustomView() {
        if (customView == null) return;
        fullscreenContainer.setVisibility(View.GONE);
        fullscreenContainer.removeAllViews();
        if (customViewCallback != null) {
            customViewCallback.onCustomViewHidden();
        }
        customView = null;
        customViewCallback = null;
    }

    private boolean handleOverrideUrl(WebView view, String url) {
        if (url == null || url.isEmpty()) return false;
        if (url.startsWith("http://") || url.startsWith("https://")
                || url.startsWith("about:") || url.startsWith("file:")
                || url.startsWith("data:") || url.startsWith("blob:")) {
            if (url.startsWith("https://extbrowser.local/")) {
                if (currentTab != null) loadHomePage(currentTab);
                return true;
            }
            return false;
        }
        try {
            Intent intent;
            if (url.startsWith("intent://")) {
                intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                String fallback = intent.getStringExtra("browser_fallback_url");
                if (intent.resolveActivity(getPackageManager()) != null) {
                    startActivity(intent);
                    return true;
                } else if (fallback != null) {
                    view.loadUrl(fallback);
                    return true;
                }
                return true;
            } else {
                intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                startActivity(intent);
                return true;
            }
        } catch (Exception e) {
            toast("Skema link tidak didukung di perangkat ini.");
            return true;
        }
    }

    private void applyUserAgentToSettings(WebSettings s) {
        if (desktopMode) {
            s.setUserAgentString(DESKTOP_UA);
        } else {
            String ua = mobileUserAgent == null ? "" : mobileUserAgent;
            if (stripWv) {
                ua = ua.replace("; wv", "").replace(";wv", "");
            }
            s.setUserAgentString(ua);
        }
    }

    private void applyUserAgentAllTabs() {
        for (TabItem t : tabs) {
            applyUserAgentToSettings(t.webView.getSettings());
        }
        if (currentTab != null && !HOME_URL.equals(currentTab.url)) {
            currentTab.webView.reload();
        }
    }

    private void injectDevToolsNetHook(WebView wv) {
        try {
            wv.evaluateJavascript(DEVTOOLS_NET_HOOK_JS, null);
        } catch (Throwable ignored) {
        }
    }

    private void navigateFromInput(String raw) {
        if (currentTab == null) return;
        String input = raw == null ? "" : raw.trim();
        if (input.isEmpty()) {
            loadHomePage(currentTab);
            return;
        }
        String target;
        if (input.startsWith("http://") || input.startsWith("https://")
                || input.startsWith("file://") || input.startsWith("about:")) {
            target = input;
        } else if (input.startsWith("javascript:")) {
            String js = input.substring("javascript:".length());
            currentTab.webView.evaluateJavascript(js, res -> toast("JS selesai"));
            return;
        } else if (!input.contains(" ") && input.contains(".") && !input.startsWith(".")) {
            target = "https://" + input;
        } else {
            try {
                target = "https://www.google.com/search?q=" + URLEncoder.encode(input, "UTF-8");
            } catch (Exception e) {
                target = "https://www.google.com/search?q=" + input.replace(" ", "+");
            }
        }
        currentTab.webView.loadUrl(target);
    }

    private void loadHomePage(TabItem tab) {
        if (tab == null) return;
        tab.url = HOME_URL;
        tab.title = "Beranda";
        String html = "<!DOCTYPE html><html><head>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<title>ExtBrowser Lite</title>"
                + "<style>"
                + "body{margin:0;font-family:-apple-system,Roboto,sans-serif;background:#f5f7fb;color:#1f2937;"
                + "display:flex;flex-direction:column;align-items:center;padding:48px 18px;}"
                + ".logo{font-size:28px;font-weight:800;color:#1a73e8;letter-spacing:-0.5px;margin-bottom:6px;}"
                + ".sub{font-size:13px;color:#6b7280;margin-bottom:26px;}"
                + "form{width:100%;max-width:460px;display:flex;gap:8px;margin-bottom:28px;}"
                + "input{flex:1;padding:13px 16px;border-radius:24px;border:1px solid #d1d5db;font-size:15px;outline:none;background:#fff;}"
                + "button{padding:12px 18px;border:none;border-radius:24px;background:#1a73e8;color:#fff;font-weight:600;font-size:14px;}"
                + ".grid{width:100%;max-width:460px;display:grid;grid-template-columns:repeat(4,1fr);gap:12px;}"
                + ".card{background:#fff;border-radius:14px;padding:14px 6px;text-align:center;text-decoration:none;"
                + "color:#1f2937;font-size:12px;font-weight:600;box-shadow:0 1px 4px rgba(0,0,0,0.08);}"
                + ".dot{width:34px;height:34px;border-radius:50%;margin:0 auto 8px;display:flex;align-items:center;"
                + "justify-content:center;color:#fff;font-weight:700;font-size:15px;}"
                + "</style></head><body>"
                + "<div class='logo'>ExtBrowser Lite</div>"
                + "<div class='sub'>DevTools &bull; Cookie &bull; History &bull; Session</div>"
                + "<form onsubmit=\"var q=document.getElementById('q').value.trim();if(!q)return false;"
                + "if(/^https?:\\/\\//i.test(q))location.href=q;"
                + "else if(q.indexOf(' ')===-1&&q.indexOf('.')>0)location.href='https://'+q;"
                + "else location.href='https://www.google.com/search?q='+encodeURIComponent(q);return false;\">"
                + "<input id='q' type='text' placeholder='Cari atau ketik URL...'>"
                + "<button type='submit'>Go</button></form>"
                + "<div class='grid'>"
                + "<a class='card' href='https://www.google.com'><div class='dot' style='background:#4285f4'>G</div>Google</a>"
                + "<a class='card' href='https://www.youtube.com'><div class='dot' style='background:#ff0000'>Y</div>YouTube</a>"
                + "<a class='card' href='https://github.com'><div class='dot' style='background:#24292f'>GH</div>GitHub</a>"
                + "<a class='card' href='https://stackoverflow.com'><div class='dot' style='background:#f48024'>SO</div>Stack</a>"
                + "</div></body></html>";
        tab.webView.loadDataWithBaseURL(HOME_URL, html, "text/html", "UTF-8", null);
        if (tab == currentTab) {
            updateUrlBar(HOME_URL);
        }
    }

    // ==================== MAIN MENU ====================

    private void showMainMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        Menu m = popup.getMenu();
        m.add(0, MENU_COOKIES, 0, "Cookie & cf_clearance");
        m.add(0, MENU_DEVTOOLS, 1, "DevTools");
        MenuItem floatItem = m.add(0, MENU_DT_FLOAT, 2, "Tombol DT Melayang");
        floatItem.setCheckable(true).setChecked(floatingDevBtnEnabled);
        m.add(0, MENU_HISTORY, 3, "History");
        m.add(0, MENU_DOWNLOADS, 4, "Download");
        m.add(0, MENU_BOOKMARK_ADD, 5, "Tambah Bookmark");
        m.add(0, MENU_BOOKMARKS, 6, "Daftar Bookmark");
        MenuItem desktopItem = m.add(0, MENU_DESKTOP, 7, "Mode Desktop");
        desktopItem.setCheckable(true).setChecked(desktopMode);
        MenuItem stripItem = m.add(0, MENU_STRIP_WV, 8, "Hapus \"; wv\" dari UA");
        stripItem.setCheckable(true).setChecked(stripWv);
        m.add(0, MENU_RUN_JS, 9, "Jalankan JavaScript");
        m.add(0, MENU_COPY_URL, 10, "Salin URL");
        m.add(0, MENU_SHARE, 11, "Bagikan URL");
        m.add(0, MENU_CLEAR_CACHE, 12, "Bersihkan Cache");
        m.add(0, MENU_CLEAR_COOKIES, 13, "Hapus Semua Cookie");

        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case MENU_COOKIES:
                    showCookiesDialog();
                    return true;
                case MENU_DEVTOOLS:
                    showDevToolsDialog();
                    return true;
                case MENU_DT_FLOAT:
                    floatingDevBtnEnabled = !floatingDevBtnEnabled;
                    prefs.edit().putBoolean(KEY_DT_FLOATING_BTN, floatingDevBtnEnabled).apply();
                    updateFloatingDevBtnVisibility();
                    toast("Tombol DT melayang: " + (floatingDevBtnEnabled ? "AKTIF" : "MATI"));
                    return true;
                case MENU_HISTORY:
                    showHistoryDialog();
                    return true;
                case MENU_DOWNLOADS:
                    showDownloadsDialog();
                    return true;
                case MENU_DESKTOP:
                    desktopMode = !desktopMode;
                    prefs.edit().putBoolean(KEY_DESKTOP, desktopMode).apply();
                    applyUserAgentAllTabs();
                    toast("Mode Desktop: " + (desktopMode ? "AKTIF" : "MATI"));
                    return true;
                case MENU_STRIP_WV:
                    stripWv = !stripWv;
                    prefs.edit().putBoolean(KEY_STRIP_WV, stripWv).apply();
                    applyUserAgentAllTabs();
                    toast("Hapus \"; wv\": " + (stripWv ? "AKTIF" : "MATI"));
                    return true;
                case MENU_BOOKMARK_ADD:
                    addCurrentBookmark();
                    return true;
                case MENU_BOOKMARKS:
                    showBookmarksDialog();
                    return true;
                case MENU_RUN_JS:
                    showRunJsDialog();
                    return true;
                case MENU_COPY_URL:
                    if (currentTab != null) {
                        copyToClipboard("URL", currentTab.url);
                        toast("URL disalin.");
                    }
                    return true;
                case MENU_SHARE:
                    if (currentTab != null && !HOME_URL.equals(currentTab.url)) {
                        Intent share = new Intent(Intent.ACTION_SEND);
                        share.setType("text/plain");
                        share.putExtra(Intent.EXTRA_TEXT, currentTab.url);
                        startActivity(Intent.createChooser(share, "Bagikan URL"));
                    }
                    return true;
                case MENU_CLEAR_CACHE:
                    if (currentTab != null) {
                        currentTab.webView.clearCache(true);
                        toast("Cache dibersihkan.");
                    }
                    return true;
                case MENU_CLEAR_COOKIES:
                    new AlertDialog.Builder(this)
                            .setTitle("Hapus Semua Cookie?")
                            .setMessage("Semua sesi login situs di browser ini akan keluar.")
                            .setPositiveButton("Hapus", (d, w) -> {
                                CookieManager.getInstance().removeAllCookies(null);
                                CookieManager.getInstance().flush();
                                seenCookieUrls.clear();
                                seenHosts.clear();
                                saveSeenHosts();
                                toast("Semua cookie dihapus.");
                            })
                            .setNegativeButton("Batal", null)
                            .show();
                    return true;
                default:
                    return false;
            }
        });
        popup.show();
    }

    // ==================== TABS DIALOG ====================

    private void showTabsDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(14), dp(10), dp(14), dp(6));

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Tab (" + tabs.size() + ")")
                .setView(container)
                .setPositiveButton("Tab Baru", (d, w) -> createTab(HOME_URL, true))
                .setNeutralButton("Tutup Lain", (d, w) -> {
                    if (currentTab == null) return;
                    TabItem keep = currentTab;
                    List<TabItem> toClose = new ArrayList<>();
                    for (TabItem t : tabs) {
                        if (t != keep) toClose.add(t);
                    }
                    for (TabItem t : toClose) closeTab(t);
                })
                .setNegativeButton("Tutup", null)
                .create();

        for (int i = 0; i < tabs.size(); i++) {
            final TabItem t = tabs.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(8), dp(6), dp(8));

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(8));
            bg.setColor(t == currentTab ? Color.parseColor("#E8F0FE") : Color.parseColor("#F6F8FA"));
            bg.setStroke(dp(1), t == currentTab ? Color.parseColor("#1A73E8") : Color.parseColor("#E0E4E8"));
            row.setBackground(bg);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            TextView tvTitle = new TextView(this);
            tvTitle.setText((t == currentTab ? "● " : "") + (t.title != null ? t.title : "Tab"));
            tvTitle.setTextSize(14f);
            tvTitle.setTypeface(Typeface.DEFAULT, t == currentTab ? Typeface.BOLD : Typeface.NORMAL);
            tvTitle.setTextColor(Color.parseColor("#1F2937"));
            tvTitle.setSingleLine(true);

            TextView tvUrl = new TextView(this);
            tvUrl.setText(t.url);
            tvUrl.setTextSize(11f);
            tvUrl.setTextColor(Color.parseColor("#6B7280"));
            tvUrl.setSingleLine(true);

            info.addView(tvTitle);
            info.addView(tvUrl);
            row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Button btnClose = makeSmallButton("X", "#D93025");
            btnClose.setOnClickListener(v -> {
                closeTab(t);
                dialog.dismiss();
                if (!tabs.isEmpty()) showTabsDialog();
            });
            row.addView(btnClose, marginStart(dp(6)));

            row.setOnClickListener(v -> {
                switchTab(t);
                dialog.dismiss();
            });

            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(6);
            list.addView(row, rlp);
        }

        container.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, tabs.size() > 5 ? dp(360) : ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.show();
    }

    // ==================== HISTORY ====================

    private void addHistoryEntry(String title, String url) {
        if (prefs == null || url == null || url.isEmpty() || HOME_URL.equals(url)) return;
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            JSONArray next = new JSONArray();
            JSONObject obj = new JSONObject();
            obj.put("title", (title == null || title.trim().isEmpty()) ? extractHost(url) : title.trim());
            obj.put("url", url);
            obj.put("time", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()));
            next.put(obj);

            for (int i = 0; i < arr.length() && next.length() < MAX_HISTORY_ITEMS; i++) {
                JSONObject old = arr.optJSONObject(i);
                if (old == null) continue;
                if (url.equals(old.optString("url", "")) && i == 0) continue;
                next.put(old);
            }
            prefs.edit().putString(KEY_HISTORY, next.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private void showHistoryDialog() {
        JSONArray arr;
        try {
            arr = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
        } catch (Exception e) {
            arr = new JSONArray();
        }
        final JSONArray historyArr = arr;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(8), dp(12), dp(6));

        EditText search = new EditText(this);
        search.setHint("Cari riwayat...");
        search.setSingleLine(true);
        root.addView(search);

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(320)));

        LinearLayout exportRow = new LinearLayout(this);
        exportRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnExpTxt = makeSmallButton("Export TXT", "#1A73E8");
        Button btnExpJson = makeSmallButton("Export JSON", "#0F9D58");
        Button btnClear = makeSmallButton("Hapus Semua", "#D93025");
        exportRow.addView(btnExpTxt);
        exportRow.addView(btnExpJson, marginStart(dp(6)));
        exportRow.addView(btnClear, marginStart(dp(6)));
        root.addView(exportRow, marginTop(dp(8)));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("History (" + historyArr.length() + ")")
                .setView(root)
                .setNegativeButton("Tutup", null)
                .create();

        final Runnable[] render = new Runnable[1];
        render[0] = () -> {
            list.removeAllViews();
            String q = search.getText().toString().trim().toLowerCase(Locale.US);
            int shown = 0;
            for (int i = 0; i < historyArr.length(); i++) {
                JSONObject o = historyArr.optJSONObject(i);
                if (o == null) continue;
                String title = o.optString("title", "");
                String url = o.optString("url", "");
                String time = o.optString("time", "");
                if (!q.isEmpty()
                        && !title.toLowerCase(Locale.US).contains(q)
                        && !url.toLowerCase(Locale.US).contains(q)) {
                    continue;
                }
                shown++;
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(dp(8), dp(6), dp(8), dp(6));
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(6));
                bg.setColor(Color.parseColor("#F8F9FA"));
                row.setBackground(bg);

                TextView t1 = new TextView(this);
                t1.setText(title.isEmpty() ? extractHost(url) : title);
                t1.setTextSize(13f);
                t1.setTypeface(Typeface.DEFAULT_BOLD);
                t1.setTextColor(Color.parseColor("#1F2937"));
                t1.setSingleLine(true);

                TextView t2 = new TextView(this);
                t2.setText(time + " • " + url);
                t2.setTextSize(11f);
                t2.setTextColor(Color.parseColor("#6B7280"));
                t2.setSingleLine(true);

                row.addView(t1);
                row.addView(t2);
                row.setOnClickListener(v -> {
                    if (currentTab != null) currentTab.webView.loadUrl(url);
                    dialog.dismiss();
                });
                row.setOnLongClickListener(v -> {
                    copyToClipboard("URL", url);
                    toast("URL disalin.");
                    return true;
                });

                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = dp(4);
                list.addView(row, rlp);
            }
            if (shown == 0) {
                TextView empty = new TextView(this);
                empty.setText("Belum ada riwayat cocok.");
                empty.setPadding(dp(8), dp(16), dp(8), dp(16));
                empty.setTextColor(Color.GRAY);
                list.addView(empty);
            }
        };

        search.addTextChangedListener(simpleWatcher(render[0]));
        btnExpTxt.setOnClickListener(v -> {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < historyArr.length(); i++) {
                JSONObject o = historyArr.optJSONObject(i);
                if (o == null) continue;
                sb.append("[").append(o.optString("time", "")).append("] ")
                        .append(o.optString("title", "")).append("\n")
                        .append(o.optString("url", "")).append("\n\n");
            }
            saveTextExport("extbrowser_history_" + fileStamp() + ".txt", "text/plain", sb.toString());
        });
        btnExpJson.setOnClickListener(v -> {
            try {
                saveTextExport("extbrowser_history_" + fileStamp() + ".json",
                        "application/json", historyArr.toString(2));
            } catch (Exception e) {
                saveTextExport("extbrowser_history_" + fileStamp() + ".json",
                        "application/json", historyArr.toString());
            }
        });
        btnClear.setOnClickListener(v -> {
            prefs.edit().putString(KEY_HISTORY, "[]").apply();
            toast("History dihapus.");
            dialog.dismiss();
        });

        render[0].run();
        dialog.show();
    }

    // ==================== BOOKMARKS & JS ====================

    private void addCurrentBookmark() {
        if (currentTab == null || HOME_URL.equals(currentTab.url)) {
            toast("Buka halaman web dulu.");
            return;
        }
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_BOOKMARKS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null && currentTab.url.equals(o.optString("url", ""))) {
                    toast("Sudah ada di bookmark.");
                    return;
                }
            }
            JSONObject item = new JSONObject();
            item.put("title", currentTab.title != null ? currentTab.title : extractHost(currentTab.url));
            item.put("url", currentTab.url);
            arr.put(item);
            prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply();
            toast("Bookmark ditambahkan.");
        } catch (Exception e) {
            toast("Gagal menyimpan bookmark.");
        }
    }

    private void showBookmarksDialog() {
        JSONArray arr;
        try {
            arr = new JSONArray(prefs.getString(KEY_BOOKMARKS, "[]"));
        } catch (Exception e) {
            arr = new JSONArray();
        }
        if (arr.length() == 0) {
            toast("Belum ada bookmark.");
            return;
        }
        String[] labels = new String[arr.length()];
        final String[] urls = new String[arr.length()];
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            String title = o != null ? o.optString("title", "Bookmark") : "Bookmark";
            String url = o != null ? o.optString("url", "") : "";
            labels[i] = title + "\n" + url;
            urls[i] = url;
        }
        new AlertDialog.Builder(this)
                .setTitle("Bookmark (" + arr.length() + ")")
                .setItems(labels, (d, which) -> {
                    if (currentTab != null && !urls[which].isEmpty()) {
                        currentTab.webView.loadUrl(urls[which]);
                    }
                })
                .setNeutralButton("Hapus Semua", (d, w) -> {
                    prefs.edit().putString(KEY_BOOKMARKS, "[]").apply();
                    toast("Bookmark dikosongkan.");
                })
                .setNegativeButton("Tutup", null)
                .show();
    }

    private void showRunJsDialog() {
        if (currentTab == null) return;
        EditText input = new EditText(this);
        input.setHint("document.title");
        input.setTypeface(Typeface.MONOSPACE);
        input.setTextSize(12f);
        input.setMinLines(4);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setText(prefs.getString(KEY_LAST_JS, ""));

        new AlertDialog.Builder(this)
                .setTitle("Jalankan JavaScript")
                .setView(input)
                .setPositiveButton("Jalankan", (d, w) -> {
                    String js = input.getText().toString();
                    prefs.edit().putString(KEY_LAST_JS, js).apply();
                    currentTab.webView.evaluateJavascript(js, value -> new AlertDialog.Builder(this)
                            .setTitle("Hasil JS")
                            .setMessage(String.valueOf(value))
                            .setPositiveButton("Salin", (d2, w2) -> copyToClipboard("JS", String.valueOf(value)))
                            .setNegativeButton("Tutup", null)
                            .show());
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    // ==================== DOWNLOADS ====================

    private void enqueueDownload(String url, String userAgent, String referer,
                                 String fileName, String mimeType) {
        if (url == null || url.isEmpty()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            PendingDownload pd = new PendingDownload();
            pd.url = url;
            pd.userAgent = userAgent;
            pd.referer = referer;
            pd.fileName = fileName;
            pd.mimeType = mimeType;
            pendingDownload = pd;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_STORAGE_PERM);
            return;
        }
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            String safeName = sanitizeFileName(fileName);
            req.setTitle(safeName);
            req.setDescription("Mengunduh via ExtBrowser Lite");
            if (mimeType != null && !mimeType.isEmpty()) {
                req.setMimeType(mimeType);
            }
            String cookie = CookieManager.getInstance().getCookie(url);
            if (cookie != null && !cookie.isEmpty()) {
                req.addRequestHeader("Cookie", cookie);
            }
            if (userAgent != null && !userAgent.isEmpty()) {
                req.addRequestHeader("User-Agent", userAgent);
            }
            if (referer != null && !referer.isEmpty()) {
                req.addRequestHeader("Referer", referer);
            }
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName);

            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (dm != null) {
                long id = dm.enqueue(req);
                saveDownloadRecord(id, safeName, url, mimeType);
                toast("Mulai download: " + safeName);
            }
        } catch (Exception e) {
            toast("Gagal download: " + e.getMessage());
        }
    }

    private void handleDataUrlDownload(String dataUrl, String fileName, String mimeType) {
        try {
            int comma = dataUrl.indexOf(',');
            if (comma < 0) return;
            String meta = dataUrl.substring(5, comma);
            String body = dataUrl.substring(comma + 1);
            boolean isBase64 = meta.contains(";base64");
            String detectedMime = mimeType;
            if ((detectedMime == null || detectedMime.isEmpty()) && meta.contains(";")) {
                detectedMime = meta.substring(0, meta.indexOf(';'));
            }
            byte[] bytes = isBase64
                    ? Base64.decode(body, Base64.DEFAULT)
                    : URLDecoder.decode(body, "UTF-8").getBytes(StandardCharsets.UTF_8);
            saveBytesToDownloads(fileName, detectedMime, bytes);
        } catch (Exception e) {
            toast("Gagal menyimpan data URL: " + e.getMessage());
        }
    }

    private void triggerBlobDownload(WebView wv, String blobUrl, String fileName, String mimeType) {
        allowBlobCallback = true;
        String safeName = sanitizeFileName(fileName).replace("'", "");
        String safeMime = (mimeType == null ? "application/octet-stream" : mimeType).replace("'", "");
        String js = "(function(){fetch('" + blobUrl.replace("'", "\\'") + "')"
                + ".then(function(r){return r.blob();})"
                + ".then(function(b){var fr=new FileReader();fr.onloadend=function(){"
                + "if(window.AndroidBlobDownloader){window.AndroidBlobDownloader.saveBase64File("
                + "fr.result,'" + safeName + "','" + safeMime + "');}};fr.readAsDataURL(b);})"
                + ".catch(function(e){console.error('Blob download gagal: '+e);});})();";
        wv.evaluateJavascript(js, null);
    }

    private class BlobDownloaderBridge {
        @JavascriptInterface
        public void saveBase64File(String dataUrl, String fileName, String mimeType) {
            if (!allowBlobCallback) return;
            allowBlobCallback = false;
            try {
                int comma = dataUrl.indexOf(',');
                if (comma < 0) return;
                byte[] bytes = Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT);
                runOnUiThread(() -> saveBytesToDownloads(fileName, mimeType, bytes));
            } catch (Exception e) {
                runOnUiThread(() -> toast("Blob download gagal: " + e.getMessage()));
            }
        }
    }

    private void saveTextExport(String fileName, String mimeType, String text) {
        byte[] bytes = (text == null ? "" : text).getBytes(StandardCharsets.UTF_8);
        saveBytesToDownloads(fileName, mimeType, bytes);
    }

    private void saveBytesToDownloads(String fileName, String mimeType, byte[] bytes) {
        String safeName = sanitizeFileName(fileName);
        String safeMime = (mimeType == null || mimeType.isEmpty()) ? "application/octet-stream" : mimeType;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            PendingDownload pd = new PendingDownload();
            pd.fileName = safeName;
            pd.mimeType = safeMime;
            pd.rawBytes = bytes;
            pendingDownload = pd;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_STORAGE_PERM);
            return;
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentResolver cr = getContentResolver();
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, safeName);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, safeMime);
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) throw new IllegalStateException("MediaStore URI null");
                OutputStream os = cr.openOutputStream(uri);
                if (os == null) throw new IllegalStateException("OutputStream null");
                os.write(bytes);
                os.flush();
                os.close();
                cv.clear();
                cv.put(MediaStore.MediaColumns.IS_PENDING, 0);
                cr.update(uri, cv, null, null);
            } else {
                File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                if (!dir.exists()) dir.mkdirs();
                File out = new File(dir, safeName);
                FileOutputStream fos = new FileOutputStream(out);
                fos.write(bytes);
                fos.flush();
                fos.close();
                MediaScannerConnection.scanFile(this, new String[]{out.getAbsolutePath()},
                        new String[]{safeMime}, null);
            }
            saveDownloadRecord(-System.currentTimeMillis(), safeName, "local://export", safeMime);
            toast("Tersimpan di Download: " + safeName);
        } catch (Exception e) {
            toast("Gagal simpan file: " + e.getMessage());
        }
    }

    private void saveDownloadRecord(long id, String name, String url, String mime) {
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_DOWNLOADS, "[]"));
            JSONArray next = new JSONArray();
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("name", name);
            o.put("url", url == null ? "" : url);
            o.put("mime", mime == null ? "" : mime);
            o.put("time", nowTime());
            next.put(o);
            for (int i = 0; i < arr.length() && i < 80; i++) {
                next.put(arr.get(i));
            }
            prefs.edit().putString(KEY_DOWNLOADS, next.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private boolean hasDownloadId(long id) {
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_DOWNLOADS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null && o.optLong("id", -1L) == id) return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private void showDownloadsDialog() {
        JSONArray arr;
        try {
            arr = new JSONArray(prefs.getString(KEY_DOWNLOADS, "[]"));
        } catch (Exception e) {
            arr = new JSONArray();
        }
        String[] labels = new String[Math.max(1, arr.length())];
        if (arr.length() == 0) {
            labels[0] = "Belum ada riwayat download.";
        } else {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                labels[i] = (o != null ? o.optString("name", "file") : "file")
                        + "\n" + (o != null ? o.optString("time", "") : "")
                        + " • " + (o != null ? o.optString("url", "") : "");
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Download (" + arr.length() + ")")
                .setItems(labels, (d, which) -> openDownloadsApp())
                .setPositiveButton("Buka Download", (d, w) -> openDownloadsApp())
                .setNeutralButton("Hapus Log", (d, w) -> {
                    prefs.edit().putString(KEY_DOWNLOADS, "[]").apply();
                    toast("Log download dikosongkan.");
                })
                .setNegativeButton("Tutup", null)
                .show();
    }

    private void openDownloadsApp() {
        try {
            startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));
        } catch (Exception e) {
            toast("Folder Download tidak bisa dibuka langsung.");
        }
    }

    // ==================== COOKIES & CF_CLEARANCE ====================

    private void loadSeenHosts() {
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_SEEN_HOSTS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                String h = arr.optString(i, "");
                if (!h.isEmpty()) seenHosts.add(h);
            }
        } catch (Exception ignored) {
        }
    }

    private void saveSeenHosts() {
        if (prefs == null) return;
        try {
            JSONArray arr = new JSONArray();
            synchronized (seenHosts) {
                for (String h : seenHosts) arr.put(h);
            }
            prefs.edit().putString(KEY_SEEN_HOSTS, arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private void recordSeenUrl(String url) {
        if (url == null || (!url.startsWith("http://") && !url.startsWith("https://"))) return;
        if (HOME_URL.equals(url)) return;
        synchronized (seenCookieUrls) {
            seenCookieUrls.add(url);
            while (seenCookieUrls.size() > MAX_SEEN_URLS) {
                Iterator<String> it = seenCookieUrls.iterator();
                if (it.hasNext()) {
                    it.next();
                    it.remove();
                } else {
                    break;
                }
            }
        }
        String host = extractHost(url);
        if (!host.isEmpty()) {
            synchronized (seenHosts) {
                seenHosts.add(host);
                while (seenHosts.size() > MAX_SEEN_HOSTS) {
                    Iterator<String> it = seenHosts.iterator();
                    if (it.hasNext()) {
                        it.next();
                        it.remove();
                    } else {
                        break;
                    }
                }
            }
        }
    }

    private void showCookiesDialog() {
        if (currentTab == null) return;
        final String targetUrl = HOME_URL.equals(currentTab.url) ? "" : currentTab.url;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(8), dp(12), dp(6));

        CheckBox cbAll = new CheckBox(this);
        cbAll.setText("Scan semua domain yang pernah dikunjungi");
        root.addView(cbAll);

        HorizontalScrollView modeScroll = new HorizontalScrollView(this);
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        Button bHeader = makeSmallButton("Header", "#1A73E8");
        Button bJson = makeSmallButton("JSON", "#5F6368");
        Button bBundle = makeSmallButton("Bundle", "#5F6368");
        Button bSummary = makeSmallButton("Ringkas", "#5F6368");
        modeRow.addView(bHeader);
        modeRow.addView(bJson, marginStart(dp(6)));
        modeRow.addView(bBundle, marginStart(dp(6)));
        modeRow.addView(bSummary, marginStart(dp(6)));
        modeScroll.addView(modeRow);
        root.addView(modeScroll, marginTop(dp(6)));

        ScrollView outScroll = new ScrollView(this);
        TextView outView = new TextView(this);
        outView.setTypeface(Typeface.MONOSPACE);
        outView.setTextSize(11f);
        outView.setTextIsSelectable(true);
        outView.setTextColor(Color.parseColor("#1F2937"));
        outView.setPadding(dp(8), dp(8), dp(8), dp(8));
        GradientDrawable outBg = new GradientDrawable();
        outBg.setCornerRadius(dp(6));
        outBg.setColor(Color.parseColor("#F1F5F9"));
        outView.setBackground(outBg);
        outScroll.addView(outView);
        root.addView(outScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(290)));

        final int[] fmt = {0};
        final CookieBundle[] bundleHolder = {collectCookieBundle(targetUrl, false)};

        Runnable refresh = () -> {
            CookieBundle b = bundleHolder[0];
            if (fmt[0] == 0) outView.setText(b.headerFormat);
            else if (fmt[0] == 1) outView.setText(b.jsonCookiesFormat);
            else if (fmt[0] == 2) outView.setText(b.bundleJsonFormat);
            else outView.setText(b.summaryTextFormat);
            bHeader.setBackgroundColor(Color.parseColor(fmt[0] == 0 ? "#1A73E8" : "#5F6368"));
            bJson.setBackgroundColor(Color.parseColor(fmt[0] == 1 ? "#1A73E8" : "#5F6368"));
            bBundle.setBackgroundColor(Color.parseColor(fmt[0] == 2 ? "#1A73E8" : "#5F6368"));
            bSummary.setBackgroundColor(Color.parseColor(fmt[0] == 3 ? "#1A73E8" : "#5F6368"));
        };

        cbAll.setOnCheckedChangeListener((buttonView, isChecked) -> {
            bundleHolder[0] = collectCookieBundle(targetUrl, isChecked);
            refresh.run();
        });
        bHeader.setOnClickListener(v -> { fmt[0] = 0; refresh.run(); });
        bJson.setOnClickListener(v -> { fmt[0] = 1; refresh.run(); });
        bBundle.setOnClickListener(v -> { fmt[0] = 2; refresh.run(); });
        bSummary.setOnClickListener(v -> { fmt[0] = 3; refresh.run(); });

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnCopyCf = makeSmallButton("Salin cf_clearance", "#E37400");
        Button btnExport = makeSmallButton("Export TXT", "#0F9D58");
        actionRow.addView(btnCopyCf);
        actionRow.addView(btnExport, marginStart(dp(6)));
        root.addView(actionRow, marginTop(dp(8)));

        btnCopyCf.setOnClickListener(v -> {
            String cf = bundleHolder[0].cfClearance;
            if (cf == null || cf.isEmpty()) {
                toast("cf_clearance tidak ditemukan.");
            } else {
                copyToClipboard("cf_clearance", cf);
                toast("cf_clearance disalin.");
            }
        });
        btnExport.setOnClickListener(v -> {
            String content = outView.getText().toString();
            String ext = (fmt[0] == 1 || fmt[0] == 2) ? ".json" : ".txt";
            String mime = ext.equals(".json") ? "application/json" : "text/plain";
            saveTextExport("cookies_" + fileStamp() + ext, mime, content);
        });

        refresh.run();

        new AlertDialog.Builder(this)
                .setTitle("Cookie & cf_clearance (" + bundleHolder[0].totalCount + ")")
                .setView(root)
                .setPositiveButton("Salin Tampilan", (d, w) -> {
                    copyToClipboard("Cookies", outView.getText().toString());
                    toast("Disalin ke clipboard.");
                })
                .setNegativeButton("Tutup", null)
                .show();
    }

    private CookieBundle collectCookieBundle(String pageUrl, boolean scanAllDomains) {
        CookieBundle bundle = new CookieBundle();
        bundle.url = pageUrl == null ? "" : pageUrl;
        bundle.host = extractHost(bundle.url);
        bundle.rootDomain = getRootDomain(bundle.host);
        bundle.userAgent = currentTab != null ? currentTab.webView.getSettings().getUserAgentString() : mobileUserAgent;
        bundle.scanAllDomains = scanAllDomains;

        Set<String> urlsToScan = new LinkedHashSet<>();
        if (!bundle.url.isEmpty()) {
            urlsToScan.add(bundle.url);
            if (!bundle.host.isEmpty()) {
                urlsToScan.add("https://" + bundle.host + "/");
                urlsToScan.add("http://" + bundle.host + "/");
            }
            if (!bundle.rootDomain.isEmpty() && !bundle.rootDomain.equals(bundle.host)) {
                urlsToScan.add("https://" + bundle.rootDomain + "/");
                urlsToScan.add("https://www." + bundle.rootDomain + "/");
            }
        }
        synchronized (seenCookieUrls) {
            for (String u : seenCookieUrls) {
                String h = extractHost(u);
                if (scanAllDomains || (!bundle.rootDomain.isEmpty() && getRootDomain(h).equals(bundle.rootDomain))) {
                    urlsToScan.add(u);
                }
            }
        }
        if (scanAllDomains) {
            synchronized (seenHosts) {
                for (String h : seenHosts) {
                    urlsToScan.add("https://" + h + "/");
                }
            }
        }

        CookieManager cm = CookieManager.getInstance();
        Map<String, CookieRecord> records = new LinkedHashMap<>();
        Set<String> otherDomains = new LinkedHashSet<>();

        for (String u : urlsToScan) {
            String raw = null;
            try {
                raw = cm.getCookie(u);
            } catch (Throwable ignored) {
            }
            if (raw == null || raw.trim().isEmpty()) continue;
            String dHost = extractHost(u);
            String[] parts = raw.split(";");
            for (String p : parts) {
                String trimmed = p.trim();
                int eq = trimmed.indexOf('=');
                if (eq <= 0) continue;
                String name = trimmed.substring(0, eq).trim();
                String val = trimmed.substring(eq + 1).trim();
                String key = scanAllDomains ? (dHost + "|" + name) : name;
                if (!records.containsKey(key)) {
                    CookieRecord cr = new CookieRecord();
                    cr.name = name;
                    cr.value = val;
                    cr.domain = dHost;
                    cr.sourceUrl = u;
                    records.put(key, cr);
                }
                if ("cf_clearance".equals(name)) bundle.cfClearance = val;
                if ("__cf_bm".equals(name)) bundle.cfBm = val;
                if (isSessionCookieName(name) && !bundle.sessionCookieNames.contains(name)) {
                    bundle.sessionCookieNames.add(name);
                }
                if (!bundle.rootDomain.isEmpty() && !getRootDomain(dHost).equals(bundle.rootDomain)) {
                    otherDomains.add(dHost);
                }
            }
        }

        bundle.scannedUrlsCount = urlsToScan.size();
        bundle.totalCount = records.size();
        bundle.otherCookieDomains.addAll(otherDomains);

        StringBuilder header = new StringBuilder();
        JSONArray jsonArr = new JSONArray();
        for (CookieRecord cr : records.values()) {
            if (header.length() > 0) header.append("; ");
            header.append(cr.name).append("=").append(cr.value);
            try {
                JSONObject o = new JSONObject();
                o.put("name", cr.name);
                o.put("value", cr.value);
                o.put("domain", cr.domain);
                o.put("sourceUrl", cr.sourceUrl);
                jsonArr.put(o);
            } catch (Exception ignored) {
            }
        }
        bundle.headerFormat = header.toString();
        try {
            bundle.jsonCookiesFormat = jsonArr.toString(2);
        } catch (Exception e) {
            bundle.jsonCookiesFormat = jsonArr.toString();
        }

        try {
            JSONObject full = new JSONObject();
            full.put("url", bundle.url);
            full.put("host", bundle.host);
            full.put("rootDomain", bundle.rootDomain);
            full.put("userAgent", bundle.userAgent);
            full.put("cf_clearance", bundle.cfClearance);
            full.put("__cf_bm", bundle.cfBm);
            full.put("cookieHeader", bundle.headerFormat);
            full.put("count", bundle.totalCount);
            full.put("cookies", jsonArr);
            bundle.bundleJsonFormat = full.toString(2);
        } catch (Exception ignored) {
        }

        StringBuilder sum = new StringBuilder();
        sum.append("URL: ").append(bundle.url).append("\n");
        sum.append("Host: ").append(bundle.host).append(" (root: ").append(bundle.rootDomain).append(")\n");
        sum.append("Scanned URL: ").append(bundle.scannedUrlsCount).append("\n");
        sum.append("Total Cookie: ").append(bundle.totalCount).append("\n");
        sum.append("cf_clearance: ").append(bundle.cfClearance.isEmpty() ? "(tidak ada)" : bundle.cfClearance).append("\n");
        sum.append("__cf_bm: ").append(bundle.cfBm.isEmpty() ? "(tidak ada)" : bundle.cfBm).append("\n");
        sum.append("User-Agent: ").append(bundle.userAgent).append("\n\n");
        sum.append("Session Cookie Keys: ").append(bundle.sessionCookieNames.toString()).append("\n");
        if (!bundle.otherCookieDomains.isEmpty()) {
            sum.append("Domain Lain: ").append(bundle.otherCookieDomains.toString()).append("\n");
        }
        bundle.summaryTextFormat = sum.toString();
        return bundle;
    }

    private boolean isSessionCookieName(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase(Locale.US);
        for (String kw : SESSION_KEYWORDS) {
            if (lower.contains(kw)) return true;
        }
        return false;
    }

    private String getRootDomain(String host) {
        if (host == null || host.isEmpty()) return "";
        String[] parts = host.toLowerCase(Locale.US).split("\\.");
        if (parts.length <= 2) return host;
        String lastTwo = parts[parts.length - 2] + "." + parts[parts.length - 1];
        if (MULTI_PART_TLDS.contains(lastTwo) && parts.length >= 3) {
            return parts[parts.length - 3] + "." + lastTwo;
        }
        return lastTwo;
    }

    private String extractHost(String url) {
        if (url == null || url.isEmpty()) return "";
        try {
            Uri u = Uri.parse(url);
            String h = u.getHost();
            return h == null ? "" : h.toLowerCase(Locale.US);
        } catch (Exception e) {
            return "";
        }
    }

    // ==================== DEVTOOLS ====================

    private class DevToolsJsBridge {
        private final TabItem ownerTab;

        DevToolsJsBridge(TabItem tab) {
            this.ownerTab = tab;
        }

        @JavascriptInterface
        public void logNetwork(String jsonStr) {
            if (!devtoolsRecordNetwork || !devtoolsHookEnabled || jsonStr == null) return;
            try {
                JSONObject o = new JSONObject(jsonStr);
                NetworkEntry entry = new NetworkEntry();
                entry.source = o.optString("source", "FETCH");
                entry.method = o.optString("method", "GET").toUpperCase(Locale.US);
                entry.url = o.optString("url", "");
                entry.status = o.optInt("status", 0);
                entry.durationMs = o.optLong("durationMs", 0L);
                entry.type = o.optString("type", "");
                entry.time = nowTime();
                entry.reqHeaders = jsonObjToMap(o.optJSONObject("reqHeaders"));
                entry.reqBody = o.optString("reqBody", "");
                entry.resHeaders = jsonObjToMap(o.optJSONObject("resHeaders"));
                entry.resBody = o.optString("resBody", "");
                addNetworkEntry(ownerTab, entry);
            } catch (Exception ignored) {
            }
        }
    }

    private Map<String, String> jsonObjToMap(JSONObject obj) {
        Map<String, String> map = new LinkedHashMap<>();
        if (obj == null) return map;
        Iterator<String> keys = obj.keys();
        while (keys.hasNext()) {
            String k = keys.next();
            map.put(k, obj.optString(k, ""));
        }
        return map;
    }

    private void addNetworkEntry(TabItem tab, NetworkEntry entry) {
        if (tab == null || entry == null) return;
        synchronized (tab.networkLogs) {
            tab.networkLogs.add(entry);
            while (tab.networkLogs.size() > MAX_NETWORK_LOGS) {
                tab.networkLogs.remove(0);
            }
        }
        scheduleNetworkRefresh();
    }

    private void scheduleConsoleRefresh() {
        if (activeConsoleRefresh == null || consoleRefreshQueued) return;
        consoleRefreshQueued = true;
        uiHandler.postDelayed(() -> {
            consoleRefreshQueued = false;
            if (activeConsoleRefresh != null) activeConsoleRefresh.run();
        }, 250);
    }

    private void scheduleNetworkRefresh() {
        if (activeNetworkRefresh == null || networkRefreshQueued) return;
        networkRefreshQueued = true;
        uiHandler.postDelayed(() -> {
            networkRefreshQueued = false;
            if (activeNetworkRefresh != null) activeNetworkRefresh.run();
        }, 300);
    }

    private String guessResourceType(String url, Map<String, String> headers) {
        String accept = "";
        if (headers != null) {
            for (Map.Entry<String, String> e : headers.entrySet()) {
                if ("accept".equalsIgnoreCase(e.getKey())) {
                    accept = e.getValue() == null ? "" : e.getValue().toLowerCase(Locale.US);
                    break;
                }
            }
        }
        String u = url.toLowerCase(Locale.US);
        if (u.contains(".js") || accept.contains("javascript")) return "js";
        if (u.contains(".css") || accept.contains("text/css")) return "css";
        if (u.matches(".*\\.(png|jpg|jpeg|gif|webp|svg|ico)(\\?.*)?$") || accept.contains("image/")) return "img";
        if (u.contains(".json") || accept.contains("application/json")) return "json";
        if (accept.contains("text/html")) return "doc";
        return "other";
    }

    private void showDevToolsDialog() {
        if (currentTab == null) return;
        final TabItem tab = currentTab;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(10), dp(8), dp(10), dp(6));

        HorizontalScrollView tabBarScroll = new HorizontalScrollView(this);
        LinearLayout tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        String[] tabTitles = {"Console", "Network", "Elements", "Storage", "Info"};
        Button[] tabBtns = new Button[tabTitles.length];
        for (int i = 0; i < tabTitles.length; i++) {
            tabBtns[i] = makeSmallButton(tabTitles[i], "#5F6368");
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
            if (i > 0) lp.leftMargin = dp(6);
            tabBar.addView(tabBtns[i], lp);
        }
        tabBarScroll.addView(tabBar);
        root.addView(tabBarScroll);

        FrameLayout content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(360)));

        Runnable[] renderTab = new Runnable[1];
        renderTab[0] = () -> {
            activeConsoleRefresh = null;
            activeNetworkRefresh = null;
            content.removeAllViews();
            for (int i = 0; i < tabBtns.length; i++) {
                tabBtns[i].setBackgroundColor(Color.parseColor(i == lastDevToolsTab ? "#1A73E8" : "#5F6368"));
            }
            if (lastDevToolsTab == 0) content.addView(buildConsolePanel(tab));
            else if (lastDevToolsTab == 1) content.addView(buildNetworkPanel(tab));
            else if (lastDevToolsTab == 2) content.addView(buildElementsPanel(tab));
            else if (lastDevToolsTab == 3) content.addView(buildStoragePanel(tab));
            else content.addView(buildInfoPanel(tab));
        };

        for (int i = 0; i < tabBtns.length; i++) {
            final int idx = i;
            tabBtns[i].setOnClickListener(v -> {
                lastDevToolsTab = idx;
                renderTab[0].run();
            });
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("DevTools — " + extractHost(tab.url))
                .setView(root)
                .setNegativeButton("Tutup", null)
                .create();
        dialog.setOnDismissListener(d -> {
            activeConsoleRefresh = null;
            activeNetworkRefresh = null;
        });

        renderTab[0].run();
        dialog.show();
    }

    private View buildConsolePanel(TabItem tab) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels = {"All", "Error", "Warn", "Log"};
        Button[] fBtns = new Button[4];
        for (int i = 0; i < 4; i++) {
            fBtns[i] = makeSmallButton(labels[i], "#5F6368");
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            if (i > 0) lp.leftMargin = dp(4);
            bar.addView(fBtns[i], lp);
        }
        Button btnClear = makeSmallButton("Clear", "#D93025");
        Button btnExport = makeSmallButton("Export", "#0F9D58");
        bar.addView(btnClear, marginStart(dp(6)));
        bar.addView(btnExport, marginStart(dp(4)));

        HorizontalScrollView barScroll = new HorizontalScrollView(this);
        barScroll.addView(bar);
        panel.addView(barScroll, marginTop(dp(6)));

        ScrollView scroll = new ScrollView(this);
        TextView logView = new TextView(this);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextSize(11f);
        logView.setTextIsSelectable(true);
        logView.setPadding(dp(8), dp(8), dp(8), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(6));
        bg.setColor(Color.parseColor("#111827"));
        logView.setBackground(bg);
        scroll.addView(logView);
        panel.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        EditText jsInput = new EditText(this);
        jsInput.setHint("Eksekusi JS...");
        jsInput.setTypeface(Typeface.MONOSPACE);
        jsInput.setTextSize(12f);
        jsInput.setSingleLine(true);
        Button btnRun = makeSmallButton("Run", "#1A73E8");
        inputRow.addView(jsInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        inputRow.addView(btnRun, marginStart(dp(6)));
        panel.addView(inputRow, marginTop(dp(4)));

        Runnable refresh = () -> {
            for (int i = 0; i < 4; i++) {
                fBtns[i].setBackgroundColor(Color.parseColor(i == lastConsoleFilter ? "#1A73E8" : "#5F6368"));
            }
            SpannableStringBuilder ssb = new SpannableStringBuilder();
            synchronized (tab.consoleLogs) {
                for (ConsoleEntry e : tab.consoleLogs) {
                    boolean isErr = "ERROR".equalsIgnoreCase(e.level);
                    boolean isWarn = "WARNING".equalsIgnoreCase(e.level);
                    if (lastConsoleFilter == 1 && !isErr) continue;
                    if (lastConsoleFilter == 2 && !isWarn) continue;
                    if (lastConsoleFilter == 3 && (isErr || isWarn)) continue;
                    int start = ssb.length();
                    ssb.append("[").append(e.time).append(" ").append(e.level).append("] ")
                            .append(e.message);
                    if (e.source != null && !e.source.isEmpty()) {
                        ssb.append(" (").append(shortSource(e.source)).append(":").append(String.valueOf(e.line)).append(")");
                    }
                    ssb.append("\n");
                    int color = isErr ? Color.parseColor("#F87171")
                            : isWarn ? Color.parseColor("#FBBF24")
                            : Color.parseColor("#E5E7EB");
                    ssb.setSpan(new ForegroundColorSpan(color), start, ssb.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
            if (ssb.length() == 0) {
                ssb.append("(Belum ada log konsol)");
                ssb.setSpan(new ForegroundColorSpan(Color.GRAY), 0, ssb.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            logView.setText(ssb);
        };

        for (int i = 0; i < 4; i++) {
            final int f = i;
            fBtns[i].setOnClickListener(v -> {
                lastConsoleFilter = f;
                refresh.run();
            });
        }
        btnClear.setOnClickListener(v -> {
            synchronized (tab.consoleLogs) {
                tab.consoleLogs.clear();
            }
            refresh.run();
        });
        btnExport.setOnClickListener(v -> exportConsoleLogs(tab));
        btnRun.setOnClickListener(v -> {
            String cmd = jsInput.getText().toString().trim();
            if (cmd.isEmpty()) return;
            jsInput.setText("");
            tab.webView.evaluateJavascript(cmd, res -> {
                ConsoleEntry e = new ConsoleEntry();
                e.level = "LOG";
                e.message = "> " + cmd + "\n< " + res;
                e.source = "eval";
                e.line = 0;
                e.time = nowTime();
                synchronized (tab.consoleLogs) {
                    tab.consoleLogs.add(e);
                }
                refresh.run();
            });
        });

        activeConsoleRefresh = refresh;
        refresh.run();
        return panel;
    }

    private void exportConsoleLogs(TabItem tab) {
        StringBuilder sb = new StringBuilder();
        synchronized (tab.consoleLogs) {
            for (ConsoleEntry e : tab.consoleLogs) {
                sb.append("[").append(e.time).append("] ").append(e.level).append(": ")
                        .append(e.message).append(" (").append(e.source).append(":").append(e.line).append(")\n");
            }
        }
        saveTextExport("console_" + fileStamp() + ".txt", "text/plain", sb.toString());
    }

    private View buildNetworkPanel(TabItem tab) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        EditText filterEt = new EditText(this);
        filterEt.setHint("Filter URL / method...");
        filterEt.setText(lastNetworkFilter);
        filterEt.setSingleLine(true);
        filterEt.setTextSize(12f);
        Button btnClear = makeSmallButton("Clear", "#D93025");
        Button btnExport = makeSmallButton("JSON", "#0F9D58");
        top.addView(filterEt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(btnClear, marginStart(dp(4)));
        top.addView(btnExport, marginStart(dp(4)));
        panel.addView(top, marginTop(dp(4)));

        LinearLayout toggles = new LinearLayout(this);
        toggles.setOrientation(LinearLayout.HORIZONTAL);
        CheckBox cbRec = new CheckBox(this);
        cbRec.setText("Record");
        cbRec.setChecked(devtoolsRecordNetwork);
        CheckBox cbHook = new CheckBox(this);
        cbHook.setText("Hook Fetch/XHR");
        cbHook.setChecked(devtoolsHookEnabled);
        toggles.addView(cbRec);
        toggles.addView(cbHook, marginStart(dp(8)));
        panel.addView(toggles);

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        panel.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Runnable refresh = () -> {
            list.removeAllViews();
            String q = filterEt.getText().toString().trim().toLowerCase(Locale.US);
            lastNetworkFilter = q;
            List<NetworkEntry> snap;
            synchronized (tab.networkLogs) {
                snap = new ArrayList<>(tab.networkLogs);
            }
            int rendered = 0;
            for (int i = snap.size() - 1; i >= 0 && rendered < MAX_NETWORK_RENDER; i--) {
                final NetworkEntry e = snap.get(i);
                if (!q.isEmpty()
                        && !e.url.toLowerCase(Locale.US).contains(q)
                        && !e.method.toLowerCase(Locale.US).contains(q)
                        && !String.valueOf(e.status).contains(q)) {
                    continue;
                }
                rendered++;
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(dp(8), dp(6), dp(8), dp(6));
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(6));
                bg.setColor(Color.parseColor("#F1F5F9"));
                row.setBackground(bg);

                String statusTxt = e.status == 0 ? "REQ" : (e.status == -1 ? "ERR" : String.valueOf(e.status));
                TextView h = new TextView(this);
                h.setText(e.source + " • " + e.method + " • " + statusTxt
                        + (e.durationMs > 0 ? " • " + e.durationMs + "ms" : "")
                        + " • " + e.time);
                h.setTextSize(11f);
                h.setTypeface(Typeface.DEFAULT_BOLD);
                h.setTextColor(e.status >= 400 || e.status == -1
                        ? Color.parseColor("#D93025")
                        : Color.parseColor("#1A73E8"));

                TextView u = new TextView(this);
                u.setText(e.url);
                u.setTextSize(11f);
                u.setTypeface(Typeface.MONOSPACE);
                u.setTextColor(Color.parseColor("#1F2937"));
                u.setMaxLines(2);

                row.addView(h);
                row.addView(u);
                row.setOnClickListener(v -> showNetworkDetailDialog(e));

                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = dp(4);
                list.addView(row, rlp);
            }
            if (rendered == 0) {
                TextView empty = new TextView(this);
                empty.setText("Belum ada request tercatat.");
                empty.setTextColor(Color.GRAY);
                empty.setPadding(dp(8), dp(16), dp(8), dp(16));
                list.addView(empty);
            }
        };

        filterEt.addTextChangedListener(simpleWatcher(refresh));
        cbRec.setOnCheckedChangeListener((b, v) -> devtoolsRecordNetwork = v);
        cbHook.setOnCheckedChangeListener((b, v) -> {
            devtoolsHookEnabled = v;
            prefs.edit().putBoolean(KEY_DT_HOOK_NET, v).apply();
            if (v && tab.url.startsWith("http")) {
                injectDevToolsNetHook(tab.webView);
                toast("Hook Fetch/XHR diinjeksikan.");
            }
        });
        btnClear.setOnClickListener(v -> {
            synchronized (tab.networkLogs) {
                tab.networkLogs.clear();
            }
            refresh.run();
        });
        btnExport.setOnClickListener(v -> exportNetworkLogs(tab));

        activeNetworkRefresh = refresh;
        refresh.run();
        return panel;
    }

    private void showNetworkDetailDialog(NetworkEntry e) {
        StringBuilder sb = new StringBuilder();
        sb.append("Source: ").append(e.source).append("\n");
        sb.append("Method: ").append(e.method).append("\n");
        sb.append("Status: ").append(e.status).append(" (").append(e.durationMs).append(" ms)\n");
        sb.append("Type: ").append(e.type).append("\n");
        sb.append("URL: ").append(e.url).append("\n\n");
        sb.append("--- Request Headers ---\n").append(formatMap(e.reqHeaders)).append("\n");
        if (e.reqBody != null && !e.reqBody.isEmpty()) {
            sb.append("--- Request Body ---\n").append(e.reqBody).append("\n\n");
        }
        if (e.resHeaders != null && !e.resHeaders.isEmpty()) {
            sb.append("--- Response Headers ---\n").append(formatMap(e.resHeaders)).append("\n");
        }
        if (e.resBody != null && !e.resBody.isEmpty()) {
            sb.append("--- Response Body ---\n").append(e.resBody).append("\n");
        }

        ScrollView sv = new ScrollView(this);
        TextView tv = new TextView(this);
        tv.setText(sb.toString());
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(11f);
        tv.setTextIsSelectable(true);
        tv.setPadding(dp(12), dp(8), dp(12), dp(8));
        sv.addView(tv);

        new AlertDialog.Builder(this)
                .setTitle("Detail Request")
                .setView(sv)
                .setPositiveButton("Salin cURL", (d, w) -> {
                    copyToClipboard("cURL", buildCurlCommand(e));
                    toast("cURL disalin.");
                })
                .setNeutralButton("Salin URL", (d, w) -> {
                    copyToClipboard("URL", e.url);
                    toast("URL disalin.");
                })
                .setNegativeButton("Tutup", null)
                .show();
    }

    private String buildCurlCommand(NetworkEntry e) {
        StringBuilder sb = new StringBuilder("curl -X ");
        sb.append(e.method == null ? "GET" : e.method).append(" '")
                .append(escapeSingleQuotes(e.url)).append("'");
        if (e.reqHeaders != null) {
            for (Map.Entry<String, String> h : e.reqHeaders.entrySet()) {
                sb.append(" -H '").append(escapeSingleQuotes(h.getKey() + ": " + h.getValue())).append("'");
            }
        }
        if (e.reqBody != null && !e.reqBody.isEmpty()) {
            sb.append(" --data '").append(escapeSingleQuotes(e.reqBody)).append("'");
        }
        return sb.toString();
    }

    private void exportNetworkLogs(TabItem tab) {
        JSONArray arr = new JSONArray();
        synchronized (tab.networkLogs) {
            for (NetworkEntry e : tab.networkLogs) {
                try {
                    JSONObject o = new JSONObject();
                    o.put("source", e.source);
                    o.put("method", e.method);
                    o.put("url", e.url);
                    o.put("status", e.status);
                    o.put("durationMs", e.durationMs);
                    o.put("type", e.type);
                    o.put("time", e.time);
                    o.put("reqHeaders", new JSONObject(e.reqHeaders != null ? e.reqHeaders : Collections.<String, String>emptyMap()));
                    o.put("reqBody", e.reqBody == null ? "" : e.reqBody);
                    o.put("resHeaders", new JSONObject(e.resHeaders != null ? e.resHeaders : Collections.<String, String>emptyMap()));
                    o.put("resBody", e.resBody == null ? "" : e.resBody);
                    arr.put(o);
                } catch (Exception ignored) {
                }
            }
        }
        try {
            saveTextExport("network_" + fileStamp() + ".json", "application/json", arr.toString(2));
        } catch (Exception e) {
            saveTextExport("network_" + fileStamp() + ".json", "application/json", arr.toString());
        }
    }

    private View buildElementsPanel(TabItem tab) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        EditText selInput = new EditText(this);
        selInput.setHint("CSS selector (kosong = full DOM)");
        selInput.setText(lastSelectorQuery);
        selInput.setSingleLine(true);
        selInput.setTextSize(12f);
        Button btnQuery = makeSmallButton("Ambil", "#1A73E8");
        Button btnCopy = makeSmallButton("Salin", "#5F6368");
        Button btnExp = makeSmallButton("TXT", "#0F9D58");
        top.addView(selInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(btnQuery, marginStart(dp(4)));
        top.addView(btnCopy, marginStart(dp(4)));
        top.addView(btnExp, marginStart(dp(4)));
        panel.addView(top, marginTop(dp(4)));

        ScrollView scroll = new ScrollView(this);
        TextView tv = new TextView(this);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(11f);
        tv.setTextIsSelectable(true);
        tv.setPadding(dp(8), dp(8), dp(8), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(6));
        bg.setColor(Color.parseColor("#F1F5F9"));
        tv.setBackground(bg);
        scroll.addView(tv);
        panel.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Runnable loadDom = () -> {
            String sel = selInput.getText().toString().trim();
            lastSelectorQuery = sel;
            String js;
            if (sel.isEmpty()) {
                js = "document.documentElement.outerHTML.slice(0," + MAX_DOM_PREVIEW + ")";
            } else {
                String esc = sel.replace("\\", "\\\\").replace("'", "\\'");
                js = "(function(){var els=document.querySelectorAll('" + esc + "');"
                        + "var out='Match: '+els.length+'\\n\\n';"
                        + "for(var i=0;i<Math.min(els.length,30);i++){out+='['+i+'] '+els[i].outerHTML.slice(0,2000)+'\\n\\n';}"
                        + "return out;})()";
            }
            tv.setText("Mengambil DOM...");
            tab.webView.evaluateJavascript(js, res -> tv.setText(unquoteJsonString(res)));
        };

        btnQuery.setOnClickListener(v -> loadDom.run());
        btnCopy.setOnClickListener(v -> {
            copyToClipboard("DOM", tv.getText().toString());
            toast("DOM disalin.");
        });
        btnExp.setOnClickListener(v -> saveTextExport("dom_" + fileStamp() + ".txt",
                "text/plain", tv.getText().toString()));
        loadDom.run();
        return panel;
    }

    private View buildStoragePanel(TabItem tab) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);

        LinearLayout modes = new LinearLayout(this);
        modes.setOrientation(LinearLayout.HORIZONTAL);
        Button bLocal = makeSmallButton("localStorage", "#5F6368");
        Button bSess = makeSmallButton("sessionStorage", "#5F6368");
        Button bCook = makeSmallButton("Cookies", "#5F6368");
        Button bCopy = makeSmallButton("Salin", "#0F9D58");
        modes.addView(bLocal);
        modes.addView(bSess, marginStart(dp(4)));
        modes.addView(bCook, marginStart(dp(4)));
        modes.addView(bCopy, marginStart(dp(4)));
        HorizontalScrollView mScroll = new HorizontalScrollView(this);
        mScroll.addView(modes);
        panel.addView(mScroll, marginTop(dp(4)));

        ScrollView scroll = new ScrollView(this);
        TextView tv = new TextView(this);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(11f);
        tv.setTextIsSelectable(true);
        tv.setPadding(dp(8), dp(8), dp(8), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(6));
        bg.setColor(Color.parseColor("#F1F5F9"));
        tv.setBackground(bg);
        scroll.addView(tv);
        panel.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Runnable refresh = () -> {
            bLocal.setBackgroundColor(Color.parseColor(lastStorageMode == 0 ? "#1A73E8" : "#5F6368"));
            bSess.setBackgroundColor(Color.parseColor(lastStorageMode == 1 ? "#1A73E8" : "#5F6368"));
            bCook.setBackgroundColor(Color.parseColor(lastStorageMode == 2 ? "#1A73E8" : "#5F6368"));
            if (lastStorageMode == 2) {
                CookieBundle b = collectCookieBundle(tab.url, false);
                tv.setText(b.jsonCookiesFormat);
            } else {
                String store = lastStorageMode == 0 ? "localStorage" : "sessionStorage";
                String js = "(function(){try{var o={};for(var i=0;i<" + store + ".length;i++){"
                        + "var k=" + store + ".key(i);o[k]=" + store + ".getItem(k);}"
                        + "return JSON.stringify(o,null,2);}catch(e){return 'Error: '+e;}})()";
                tab.webView.evaluateJavascript(js, res -> tv.setText(unquoteJsonString(res)));
            }
        };

        bLocal.setOnClickListener(v -> { lastStorageMode = 0; refresh.run(); });
        bSess.setOnClickListener(v -> { lastStorageMode = 1; refresh.run(); });
        bCook.setOnClickListener(v -> { lastStorageMode = 2; refresh.run(); });
        bCopy.setOnClickListener(v -> {
            copyToClipboard("Storage", tv.getText().toString());
            toast("Storage disalin.");
        });

        refresh.run();
        return panel;
    }

    private View buildInfoPanel(TabItem tab) {
        ScrollView scroll = new ScrollView(this);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(4), dp(6), dp(4), dp(6));

        CheckBox cbRemote = new CheckBox(this);
        cbRemote.setText("Remote Debugging (chrome://inspect)");
        cbRemote.setChecked(remoteDebuggingEnabled);
        cbRemote.setOnCheckedChangeListener((b, v) -> {
            remoteDebuggingEnabled = v;
            prefs.edit().putBoolean(KEY_DT_REMOTE_DEBUG, v).apply();
            applyRemoteDebuggingState();
            toast("Remote debugging: " + (v ? "AKTIF" : "MATI"));
        });

        CheckBox cbFloat = new CheckBox(this);
        cbFloat.setText("Tombol DT Melayang");
        cbFloat.setChecked(floatingDevBtnEnabled);
        cbFloat.setOnCheckedChangeListener((b, v) -> {
            floatingDevBtnEnabled = v;
            prefs.edit().putBoolean(KEY_DT_FLOATING_BTN, v).apply();
            updateFloatingDevBtnVisibility();
        });

        CheckBox cbPreserve = new CheckBox(this);
        cbPreserve.setText("Preserve Log saat reload");
        cbPreserve.setChecked(preserveLog);
        cbPreserve.setOnCheckedChangeListener((b, v) -> {
            preserveLog = v;
            prefs.edit().putBoolean(KEY_DT_PRESERVE_LOG, v).apply();
        });

        CheckBox cbHook = new CheckBox(this);
        cbHook.setText("Hook Fetch/XHR (Active Capture)");
        cbHook.setChecked(devtoolsHookEnabled);
        cbHook.setOnCheckedChangeListener((b, v) -> {
            devtoolsHookEnabled = v;
            prefs.edit().putBoolean(KEY_DT_HOOK_NET, v).apply();
            if (v && tab.url.startsWith("http")) injectDevToolsNetHook(tab.webView);
        });

        panel.addView(cbRemote);
        panel.addView(cbFloat);
        panel.addView(cbPreserve);
        panel.addView(cbHook);

        CookieBundle cb = collectCookieBundle(HOME_URL.equals(tab.url) ? "" : tab.url, false);
        TextView info = new TextView(this);
        info.setTypeface(Typeface.MONOSPACE);
        info.setTextSize(11f);
        info.setTextIsSelectable(true);
        info.setPadding(dp(8), dp(10), dp(8), dp(8));
        info.setText("URL: " + tab.url + "\n"
                + "Title: " + tab.title + "\n"
                + "Desktop Mode: " + desktopMode + "\n"
                + "Strip '; wv': " + stripWv + "\n"
                + "Cookies: " + cb.totalCount + "\n"
                + "cf_clearance: " + (cb.cfClearance.isEmpty() ? "(tidak ada)" : "ADA") + "\n"
                + "Console Logs: " + tab.consoleLogs.size() + "\n"
                + "Network Logs: " + tab.networkLogs.size() + "\n"
                + "User-Agent:\n" + tab.webView.getSettings().getUserAgentString());
        panel.addView(info);

        Button btnCopyUa = makeSmallButton("Salin User-Agent", "#1A73E8");
        btnCopyUa.setOnClickListener(v -> {
            copyToClipboard("User-Agent", tab.webView.getSettings().getUserAgentString());
            toast("User-Agent disalin.");
        });
        panel.addView(btnCopyUa, marginTop(dp(6)));

        scroll.addView(panel);
        return scroll;
    }

    // ==================== HELPERS ====================

    private Button makeSmallButton(String text, String hexColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(11f);
        b.setAllCaps(false);
        b.setPadding(dp(10), dp(4), dp(10), dp(4));
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setBackgroundColor(Color.parseColor(hexColor));
        return b;
    }

    private LinearLayout.LayoutParams marginStart(int px) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = px;
        return lp;
    }

    private LinearLayout.LayoutParams marginTop(int px) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = px;
        return lp;
    }

    private TextWatcher simpleWatcher(Runnable onChange) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { onChange.run(); }
        };
    }

    private String unquoteJsonString(String raw) {
        if (raw == null || "null".equals(raw)) return "(null)";
        try {
            return new JSONArray("[" + raw + "]").getString(0);
        } catch (Exception e) {
            return raw;
        }
    }

    private String formatMap(Map<String, String> map) {
        if (map == null || map.isEmpty()) return "(kosong)\n";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : map.entrySet()) {
            sb.append(e.getKey()).append(": ").append(e.getValue()).append("\n");
        }
        return sb.toString();
    }

    private String escapeSingleQuotes(String s) {
        return s == null ? "" : s.replace("'", "'\"'\"'");
    }

    private String shortSource(String src) {
        if (src == null) return "";
        int slash = src.lastIndexOf('/');
        return slash >= 0 && slash < src.length() - 1 ? src.substring(slash + 1) : src;
    }

    private String sanitizeFileName(String name) {
        String n = (name == null || name.trim().isEmpty()) ? ("file_" + fileStamp()) : name.trim();
        n = n.replaceAll("[\\\\/:*?\"<>|]", "_");
        if (n.length() > 120) n = n.substring(n.length() - 120);
        return n;
    }

    private String nowTime() {
        return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
    }

    private String fileStamp() {
        return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
    }

    private void copyToClipboard(String label, String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text == null ? "" : text));
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        View v = getCurrentFocus();
        if (imm != null && v != null) {
            imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
