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
        createTab(startUrl != null ? startUrl : HOME_URL, true);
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
        int insertIdx = Math.max(0, rootLayout.getChildCount() - 1);
        rootLayout.addView(btn, insertIdx, lp);
        updateFloatingDevBtnVisibility();
    }

    private void updateFloatingDevBtnVisibility() {
        if (floatingDevBtn != null) {
            floatingDevBtn.setVisibility(floatingDevBtnEnabled && customView == null ? View.VISIBLE : View.GONE);
        }
    }

    private String computeEffectiveUserAgent() {
        if (desktopMode) {
            return DESKTOP_UA;
        }
        if (stripWv && !mobileUserAgent.isEmpty()) {
            return mobileUserAgent
                    .replace("; wv)", ")")
                    .replace("; wv;", ";")
                    .replace("Version/4.0 ", "");
        }
        return mobileUserAgent;
    }

    private void applyUserAgentToAllTabs() {
        String ua = computeEffectiveUserAgent();
        for (TabItem t : tabs) {
            t.webView.getSettings().setUserAgentString(ua);
        }
    }

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private TabItem createTab(String initialUrl, boolean switchTo) {
        TabItem tab = new TabItem();
        WebView wv = new WebView(this);
        wv.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setSupportMultipleWindows(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);

        if (mobileUserAgent.isEmpty()) {
            mobileUserAgent = s.getUserAgentString();
        }
        s.setUserAgentString(computeEffectiveUserAgent());

        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true);
        wv.addJavascriptInterface(new BlobDownloaderBridge(), "AndroidDownloader");
        wv.addJavascriptInterface(new DevToolsBridge(tab), "AndroidDevTools");

        wv.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String url = uri.toString();
                String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.US);

                if (scheme.equals("http") || scheme.equals("https")) {
                    recordCookieUrl(url, true);
                    return false;
                }
                if (scheme.equals("about") || scheme.equals("data") || scheme.equals("blob")) {
                    return false;
                }
                if (scheme.equals("intent")) {
                    try {
                        Intent intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                        try {
                            startActivity(intent);
                        } catch (ActivityNotFoundException e) {
                            String fallback = intent.getStringExtra("browser_fallback_url");
                            if (fallback != null && (fallback.startsWith("http://") || fallback.startsWith("https://"))) {
                                view.loadUrl(fallback);
                            }
                        }
                    } catch (Exception ignored) {
                    }
                    return true;
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (Exception ignored) {
                    toast("Tidak ada aplikasi untuk membuka tautan ini");
                }
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (request != null && request.getUrl() != null) {
                    String reqUrl = request.getUrl().toString();
                    recordCookieUrl(reqUrl, false);
                    if (devtoolsRecordNetwork && (reqUrl.startsWith("http://") || reqUrl.startsWith("https://"))
                            && !reqUrl.startsWith(HOME_URL)) {
                        NetworkEntry entry = new NetworkEntry();
                        entry.source = "REQ";
                        entry.method = request.getMethod() == null ? "GET" : request.getMethod().toUpperCase(Locale.US);
                        entry.url = reqUrl;
                        entry.status = 0;
                        entry.durationMs = -1L;
                        entry.type = guessResourceType(reqUrl, request.isForMainFrame());
                        entry.time = nowTimeShort();
                        Map<String, String> hdrs = request.getRequestHeaders();
                        entry.reqHeaders = hdrs == null ? new LinkedHashMap<>() : new LinkedHashMap<>(hdrs);
                        entry.reqBody = "";
                        entry.resHeaders = null;
                        entry.resBody = "";
                        addNetworkEntry(tab, entry);
                    }
                }
                return null;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                if (!preserveLog && url != null && !HOME_URL.equals(url)) {
                    synchronized (tab.consoleLogs) {
                        tab.consoleLogs.clear();
                    }
                    synchronized (tab.networkLogs) {
                        tab.networkLogs.clear();
                    }
                }
                tab.url = url;
                tab.isLoading = true;
                tab.progress = 10;
                recordCookieUrl(url, true);
                if (devtoolsHookEnabled && url != null && !HOME_URL.equals(url)
                        && (url.startsWith("http://") || url.startsWith("https://"))) {
                    injectNetworkHook(view);
                }
                if (tab == currentTab) {
                    updateToolbarState();
                    if (!urlBar.hasFocus()) {
                        updateUrlBar(url);
                    }
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                tab.url = url;
                tab.isLoading = false;
                tab.progress = 100;
                recordCookieUrl(url, true);
                if (devtoolsHookEnabled && url != null && !HOME_URL.equals(url)
                        && (url.startsWith("http://") || url.startsWith("https://"))) {
                    injectNetworkHook(view);
                }
                String t = view.getTitle();
                if (HOME_URL.equals(url)) {
                    tab.title = "Beranda";
                } else if (t != null && !t.trim().isEmpty()) {
                    tab.title = t;
                }
                CookieManager.getInstance().flush();
                if (tab == currentTab) {
                    updateToolbarState();
                    if (!urlBar.hasFocus()) {
                        updateUrlBar(url);
                    }
                }
            }
        });

        wv.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage cm) {
                if (cm != null) {
                    String lvl = cm.messageLevel() == null ? "LOG" : cm.messageLevel().name();
                    addConsoleEntry(tab, lvl, cm.message(), cm.sourceId(), cm.lineNumber());
                }
                return false;
            }

            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                tab.progress = newProgress;
                tab.isLoading = newProgress < 100;
                if (tab == currentTab) {
                    if (newProgress >= 100) {
                        progressBar.setVisibility(View.GONE);
                        btnReload.setImageResource(R.drawable.ic_refresh);
                    } else {
                        progressBar.setVisibility(View.VISIBLE);
                        progressBar.setProgress(Math.max(newProgress, 5));
                        btnReload.setImageResource(R.drawable.ic_close);
                    }
                }
            }

            @Override
            public void onReceivedTitle(WebView view, String title) {
                if (!HOME_URL.equals(tab.url) && title != null && !title.trim().isEmpty()) {
                    tab.title = title;
                }
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
                TabItem newTab = createTab(null, true);
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(newTab.webView);
                resultMsg.sendToTarget();
                return true;
            }

            @Override
            public void onCloseWindow(WebView window) {
                for (int i = 0; i < tabs.size(); i++) {
                    if (tabs.get(i).webView == window) {
                        closeTab(i);
                        break;
                    }
                }
            }

            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback,
                                             FileChooserParams fileChooserParams) {
                if (fileUploadCallback != null) {
                    fileUploadCallback.onReceiveValue(null);
                }
                fileUploadCallback = filePathCallback;
                try {
                    Intent chooser = fileChooserParams.createIntent();
                    startActivityForResult(chooser, REQ_FILE_CHOOSER);
                } catch (Exception e) {
                    try {
                        Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
                        fallback.addCategory(Intent.CATEGORY_OPENABLE);
                        fallback.setType("*/*");
                        startActivityForResult(Intent.createChooser(fallback, "Pilih file"), REQ_FILE_CHOOSER);
                    } catch (Exception ex) {
                        fileUploadCallback = null;
                        toast("Gagal membuka pemilih file");
                        return false;
                    }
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
                fullscreenContainer.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
                fullscreenContainer.setVisibility(View.VISIBLE);
                updateFloatingDevBtnVisibility();
            }

            @Override
            public void onHideCustomView() {
                hideFullscreenView();
            }

            @Override
            public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(getHostOrDefault(url))
                        .setMessage(message)
                        .setPositiveButton("OK", (d, w) -> result.confirm())
                        .setOnCancelListener(d -> result.cancel())
                        .show();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(getHostOrDefault(url))
                        .setMessage(message)
                        .setPositiveButton("OK", (d, w) -> result.confirm())
                        .setNegativeButton("Batal", (d, w) -> result.cancel())
                        .setOnCancelListener(d -> result.cancel())
                        .show();
                return true;
            }

            @Override
            public boolean onJsPrompt(WebView view, String url, String message, String defaultValue, JsPromptResult result) {
                EditText input = new EditText(MainActivity.this);
                input.setText(defaultValue == null ? "" : defaultValue);
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(getHostOrDefault(url))
                        .setMessage(message)
                        .setView(input)
                        .setPositiveButton("OK", (d, w) -> result.confirm(input.getText().toString()))
                        .setNegativeButton("Batal", (d, w) -> result.cancel())
                        .setOnCancelListener(d -> result.cancel())
                        .show();
                return true;
            }
        });

        wv.setDownloadListener((url, userAgent, contentDisposition, mimetype, contentLength) ->
                promptDownload(url, userAgent, contentDisposition, mimetype, contentLength, wv.getUrl()));

        tab.webView = wv;
        tabs.add(tab);
        webContainer.addView(wv);
        wv.setVisibility(View.GONE);

        if (switchTo || currentTab == null) {
            switchTab(tab);
        } else {
            updateTabCounter();
        }

        if (initialUrl != null) {
            if (HOME_URL.equals(initialUrl)) {
                loadHomePage(tab);
            } else {
                wv.loadUrl(initialUrl);
            }
        }
        return tab;
    }

    private void switchTab(TabItem target) {
        for (TabItem t : tabs) {
            t.webView.setVisibility(t == target ? View.VISIBLE : View.GONE);
        }
        currentTab = target;
        updateTabCounter();
        updateUrlBar(target.url);
        updateToolbarState();
    }

    private void closeTab(int index) {
        if (index < 0 || index >= tabs.size()) return;
        TabItem removed = tabs.get(index);
        if (tabs.size() == 1) {
            loadHomePage(removed);
            removed.webView.clearHistory();
            return;
        }
        tabs.remove(index);
        webContainer.removeView(removed.webView);
        removed.webView.destroy();
        if (removed == currentTab) {
            int nextIndex = Math.min(index, tabs.size() - 1);
            switchTab(tabs.get(nextIndex));
        } else {
            updateTabCounter();
        }
    }

    private void updateTabCounter() {
        tabCountText.setText(String.valueOf(tabs.size()));
    }

    private void updateUrlBar(String url) {
        if (url == null || HOME_URL.equals(url) || "about:blank".equals(url)) {
            urlBar.setText("");
        } else {
            urlBar.setText(url);
        }
    }

    private void updateToolbarState() {
        if (currentTab == null) return;
        boolean canBack = currentTab.webView.canGoBack();
        boolean canForward = currentTab.webView.canGoForward();
        btnBack.setEnabled(canBack);
        btnBack.setAlpha(canBack ? 1.0f : 0.35f);
        btnForward.setEnabled(canForward);
        btnForward.setAlpha(canForward ? 1.0f : 0.35f);

        if (currentTab.isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            progressBar.setProgress(Math.max(currentTab.progress, 5));
            btnReload.setImageResource(R.drawable.ic_close);
        } else {
            progressBar.setVisibility(View.GONE);
            btnReload.setImageResource(R.drawable.ic_refresh);
        }
    }

    private void navigateFromInput(String raw) {
        if (currentTab == null) return;
        String input = raw == null ? "" : raw.trim();
        if (input.isEmpty()) {
            loadHomePage(currentTab);
            return;
        }
        String lower = input.toLowerCase(Locale.US);
        String target;
        if (lower.startsWith("http://") || lower.startsWith("https://")
                || lower.startsWith("about:") || lower.startsWith("data:")) {
            target = input;
        } else if (lower.startsWith("javascript:")) {
            String code = input.substring("javascript:".length());
            runJavaScriptOnCurrentTab(code);
            return;
        } else if (!input.contains(" ") && input.contains(".")) {
            target = "https://" + input;
        } else {
            try {
                target = "https://www.google.com/search?q=" + URLEncoder.encode(input, "UTF-8");
            } catch (Exception e) {
                target = "https://www.google.com";
            }
        }
        currentTab.webView.loadUrl(target);
    }

    private void loadHomePage(TabItem tab) {
        tab.url = HOME_URL;
        tab.title = "Beranda";
        tab.isLoading = false;
        StringBuilder bmHtml = new StringBuilder();
        JSONArray bookmarks = loadJsonArray(KEY_BOOKMARKS);
        for (int i = 0; i < bookmarks.length(); i++) {
            JSONObject obj = bookmarks.optJSONObject(i);
            if (obj == null) continue;
            String title = escapeHtml(obj.optString("title", "Link"));
            String url = escapeHtml(obj.optString("url", ""));
            if (!url.isEmpty()) {
                bmHtml.append("<a class='chip' href='").append(url).append("'>").append(title).append("</a>");
            }
        }
        if (bmHtml.length() == 0) {
            bmHtml.append("<a class='chip' href='https://www.google.com'>Google</a>");
            bmHtml.append("<a class='chip' href='https://github.com'>GitHub</a>");
            bmHtml.append("<a class='chip' href='https://www.youtube.com'>YouTube</a>");
        }

        String html = "<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>"
                + "body{font-family:sans-serif;margin:0;padding:36px 20px;background:#fff;color:#202124;text-align:center}"
                + "h1{font-size:22px;font-weight:700;margin:8px 0 4px;color:#1a73e8}"
                + "p{font-size:12px;color:#5f6368;margin:0 0 22px}"
                + "form{display:flex;gap:8px;max-width:440px;margin:0 auto 24px}"
                + "input{flex:1;padding:11px 14px;border:1px solid #dadce0;border-radius:22px;font-size:14px;outline:none}"
                + "button{padding:0 18px;border:none;border-radius:22px;background:#1a73e8;color:#fff;font-size:14px;font-weight:600}"
                + ".chips{display:flex;flex-wrap:wrap;justify-content:center;gap:8px;max-width:440px;margin:0 auto}"
                + ".chip{display:inline-block;padding:8px 14px;border-radius:18px;background:#f1f3f4;color:#202124;text-decoration:none;font-size:13px}"
                + ".note{margin-top:28px;font-size:11px;color:#80868b}"
                + "</style></head><body>"
                + "<h1>ExtBrowser Lite</h1>"
                + "<p>WebView ringan &bull; Download &bull; UA/CF/Cookies &bull; DevTools</p>"
                + "<form action='https://www.google.com/search' method='GET'>"
                + "<input name='q' placeholder='Cari di Google...' autocomplete='off'>"
                + "<button type='submit'>Cari</button></form>"
                + "<div class='chips'>" + bmHtml + "</div>"
                + "<div class='note'>Ketuk ikon kue untuk UA/CF/Cookies, atau menu &#8942; &rarr; DevTools.</div>"
                + "</body></html>";

        tab.webView.loadDataWithBaseURL(HOME_URL, html, "text/html", "UTF-8", null);
        if (tab == currentTab) {
            updateUrlBar(HOME_URL);
            updateToolbarState();
        }
    }

    private void showMainMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        Menu m = menu.getMenu();
        m.add(0, MENU_COOKIES, 0, "Get UA + CF + Cookies");
        m.add(0, MENU_DEVTOOLS, 1, "DevTools (Console / Network / DOM)");
        MenuItem floatItem = m.add(0, MENU_DT_FLOAT, 2, "Tombol Mengambang DT");
        floatItem.setCheckable(true);
        floatItem.setChecked(floatingDevBtnEnabled);
        m.add(0, MENU_DOWNLOADS, 3, "Daftar Download");
        MenuItem desktopItem = m.add(0, MENU_DESKTOP, 4, "Mode Desktop");
        desktopItem.setCheckable(true);
        desktopItem.setChecked(desktopMode);
        MenuItem stripWvItem = m.add(0, MENU_STRIP_WV, 5, "Hapus \"; wv\" dari UA");
        stripWvItem.setCheckable(true);
        stripWvItem.setChecked(stripWv);
        m.add(0, MENU_BOOKMARK_ADD, 6, "Bookmark halaman ini");
        m.add(0, MENU_BOOKMARKS, 7, "Daftar Bookmark");
        m.add(0, MENU_RUN_JS, 8, "Jalankan JS (UserScript)");
        m.add(0, MENU_COPY_URL, 9, "Salin URL");
        m.add(0, MENU_SHARE, 10, "Bagikan URL");
        m.add(0, MENU_CLEAR_CACHE, 11, "Bersihkan Cache & History");
        m.add(0, MENU_CLEAR_COOKIES, 12, "Hapus Semua Cookie");

        menu.setOnMenuItemClickListener(item -> {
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
                    toast(floatingDevBtnEnabled ? "Tombol DT aktif (bisa digeser)" : "Tombol DT disembunyikan");
                    return true;
                case MENU_DOWNLOADS:
                    showDownloadsDialog();
                    return true;
                case MENU_DESKTOP:
                    toggleDesktopMode();
                    return true;
                case MENU_STRIP_WV:
                    toggleStripWv();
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
                    copyCurrentUrl();
                    return true;
                case MENU_SHARE:
                    shareCurrentUrl();
                    return true;
                case MENU_CLEAR_CACHE:
                    clearCacheAndHistory();
                    return true;
                case MENU_CLEAR_COOKIES:
                    clearAllCookies();
                    return true;
                default:
                    return false;
            }
        });
        menu.show();
    }

    private void toggleDesktopMode() {
        desktopMode = !desktopMode;
        prefs.edit().putBoolean(KEY_DESKTOP, desktopMode).apply();
        applyUserAgentToAllTabs();
        if (currentTab != null && !HOME_URL.equals(currentTab.url)) {
            currentTab.webView.reload();
        }
        toast(desktopMode ? "Mode Desktop aktif" : "Mode Mobile aktif");
    }

    private void toggleStripWv() {
        stripWv = !stripWv;
        prefs.edit().putBoolean(KEY_STRIP_WV, stripWv).apply();
        applyUserAgentToAllTabs();
        if (currentTab != null && !HOME_URL.equals(currentTab.url)) {
            currentTab.webView.reload();
        }
        toast(stripWv
                ? "UA tanpa \"; wv\" aktif — selesaikan ulang challenge CF jika perlu"
                : "UA WebView bawaan aktif");
    }

    // ==================== DEVTOOLS ====================

    private void addConsoleEntry(TabItem tab, String level, String message, String source, int line) {
        ConsoleEntry e = new ConsoleEntry();
        e.level = level == null ? "LOG" : level.toUpperCase(Locale.US);
        e.message = message == null ? "" : message;
        e.source = source == null ? "" : source;
        e.line = line;
        e.time = nowTimeShort();
        synchronized (tab.consoleLogs) {
            tab.consoleLogs.add(e);
            if (tab.consoleLogs.size() > MAX_CONSOLE_LOGS) {
                tab.consoleLogs.remove(0);
            }
        }
        if (tab == currentTab && activeConsoleRefresh != null && !consoleRefreshQueued) {
            consoleRefreshQueued = true;
            uiHandler.postDelayed(() -> {
                consoleRefreshQueued = false;
                if (activeConsoleRefresh != null) {
                    activeConsoleRefresh.run();
                }
            }, 250);
        }
    }

    private void addNetworkEntry(TabItem tab, NetworkEntry entry) {
        synchronized (tab.networkLogs) {
            tab.networkLogs.add(entry);
            if (tab.networkLogs.size() > MAX_NETWORK_LOGS) {
                tab.networkLogs.remove(0);
            }
        }
        if (tab == currentTab && activeNetworkRefresh != null && !networkRefreshQueued) {
            networkRefreshQueued = true;
            uiHandler.postDelayed(() -> {
                networkRefreshQueued = false;
                if (activeNetworkRefresh != null) {
                    activeNetworkRefresh.run();
                }
            }, 400);
        }
    }

    private class DevToolsBridge {
        private final TabItem ownerTab;

        DevToolsBridge(TabItem tab) {
            this.ownerTab = tab;
        }

        @JavascriptInterface
        public void logNetwork(String jsonPayload) {
            if (!devtoolsHookEnabled || !devtoolsRecordNetwork || jsonPayload == null || jsonPayload.isEmpty()) {
                return;
            }
            try {
                JSONObject o = new JSONObject(jsonPayload);
                String url = truncate(o.optString("url", ""), 2000);
                if (url.isEmpty() || url.startsWith(HOME_URL)) return;

                NetworkEntry entry = new NetworkEntry();
                entry.source = truncate(o.optString("source", "FETCH"), 12);
                entry.method = truncate(o.optString("method", "GET").toUpperCase(Locale.US), 16);
                entry.url = url;
                entry.status = o.optInt("status", 0);
                entry.durationMs = o.optLong("duration", -1L);
                entry.type = entry.source;
                entry.time = nowTimeShort();
                entry.reqHeaders = jsonToHeaderMap(o.optJSONObject("reqHeaders"));
                entry.reqBody = truncate(o.optString("reqBody", ""), 4000);
                entry.resHeaders = jsonToHeaderMap(o.optJSONObject("resHeaders"));
                entry.resBody = truncate(o.optString("resBody", ""), 8000);
                addNetworkEntry(ownerTab, entry);
            } catch (Exception ignored) {
            }
        }
    }

    private Map<String, String> jsonToHeaderMap(JSONObject obj) {
        Map<String, String> map = new LinkedHashMap<>();
        if (obj == null) return map;
        Iterator<String> keys = obj.keys();
        while (keys.hasNext()) {
            String k = keys.next();
            map.put(k, truncate(obj.optString(k, ""), 1000));
        }
        return map;
    }

    private void injectNetworkHook(WebView wv) {
        if (wv == null) return;
        wv.evaluateJavascript(buildNetworkHookJs(), null);
    }

    private String buildNetworkHookJs() {
        return "(function(){"
                + "if(window.__extDtHooked)return;"
                + "window.__extDtHooked=true;"
                + "function absUrl(u){try{return new URL(String(u||''),location.href).href;}catch(e){return String(u||'');}}"
                + "function trunc(s,n){s=s==null?'':String(s);return s.length>n?s.slice(0,n)+'\\n...[dipotong]':s;}"
                + "function hdrObj(h){var o={};try{if(h&&h.forEach){h.forEach(function(v,k){o[k]=v;});}else if(Array.isArray(h)){for(var i=0;i<h.length;i++){o[h[i][0]]=h[i][1];}}else if(h&&typeof h==='object'){for(var k in h){if(Object.prototype.hasOwnProperty.call(h,k))o[k]=h[k];}}}catch(e){}return o;}"
                + "function bodyStr(b){try{if(b==null)return '';if(typeof b==='string')return trunc(b,4000);if(typeof URLSearchParams!=='undefined'&&b instanceof URLSearchParams)return trunc(b.toString(),4000);if(typeof FormData!=='undefined'&&b instanceof FormData){var p=[];b.forEach(function(v,k){p.push(k+'='+(typeof v==='string'?v:'[File]'));});return trunc(p.join('&'),4000);}return '['+(b.constructor&&b.constructor.name||'Body')+']';}catch(e){return '';}}"
                + "function isTextMime(ct){if(!ct)return true;ct=ct.toLowerCase();return ct.indexOf('json')>=0||ct.indexOf('text')>=0||ct.indexOf('xml')>=0||ct.indexOf('javascript')>=0||ct.indexOf('x-www-form-urlencoded')>=0;}"
                + "function emit(d){try{if(window.AndroidDevTools&&window.AndroidDevTools.logNetwork)window.AndroidDevTools.logNetwork(JSON.stringify(d));}catch(e){}}"
                + "if(window.fetch){var origFetch=window.fetch;"
                + "window.fetch=function(input,init){"
                + "var t0=Date.now();var url='';var method='GET';var reqH={};var reqB='';"
                + "try{url=absUrl(typeof input==='string'?input:(input&&input.url?input.url:String(input)));"
                + "method=(init&&init.method)||(input&&input.method)||'GET';"
                + "reqH=Object.assign({},hdrObj(input&&input.headers),hdrObj(init&&init.headers));"
                + "if(init&&init.body!=null)reqB=bodyStr(init.body);}catch(e){}"
                + "return origFetch.apply(this,arguments).then(function(res){"
                + "try{var dur=Date.now()-t0;var resH=hdrObj(res.headers);var ct=resH['content-type']||resH['Content-Type']||'';"
                + "if(isTextMime(ct)){res.clone().text().then(function(txt){"
                + "emit({source:'FETCH',method:String(method).toUpperCase(),url:url,status:res.status,duration:dur,reqHeaders:reqH,reqBody:reqB,resHeaders:resH,resBody:trunc(txt,8000)});"
                + "}).catch(function(){"
                + "emit({source:'FETCH',method:String(method).toUpperCase(),url:url,status:res.status,duration:dur,reqHeaders:reqH,reqBody:reqB,resHeaders:resH,resBody:''});"
                + "});}else{"
                + "emit({source:'FETCH',method:String(method).toUpperCase(),url:url,status:res.status,duration:dur,reqHeaders:reqH,reqBody:reqB,resHeaders:resH,resBody:'[binary: '+ct+']'});}"
                + "}catch(e){}return res;},function(err){"
                + "try{emit({source:'FETCH',method:String(method).toUpperCase(),url:url,status:-1,duration:Date.now()-t0,reqHeaders:reqH,reqBody:reqB,resHeaders:{},resBody:'ERROR: '+(err&&err.message?err.message:String(err))});}catch(e){}"
                + "throw err;});};}"
                + "if(window.XMLHttpRequest){var xo=XMLHttpRequest.prototype.open;var xs=XMLHttpRequest.prototype.send;var xh=XMLHttpRequest.prototype.setRequestHeader;"
                + "XMLHttpRequest.prototype.open=function(m,u){this.__dt={method:String(m||'GET').toUpperCase(),url:absUrl(u),reqH:{},t0:0};return xo.apply(this,arguments);};"
                + "XMLHttpRequest.prototype.setRequestHeader=function(k,v){try{if(this.__dt)this.__dt.reqH[k]=v;}catch(e){}return xh.apply(this,arguments);};"
                + "XMLHttpRequest.prototype.send=function(body){var self=this;var meta=self.__dt;"
                + "if(meta){meta.t0=Date.now();meta.reqBody=bodyStr(body);"
                + "self.addEventListener('loadend',function(){try{var dur=Date.now()-meta.t0;var rawH=self.getAllResponseHeaders()||'';var resH={};"
                + "rawH.trim().split(/[\\r\\n]+/).forEach(function(line){var idx=line.indexOf(':');if(idx>0)resH[line.slice(0,idx).trim().toLowerCase()]=line.slice(idx+1).trim();});"
                + "var ct=resH['content-type']||'';var rb='';"
                + "if((!self.responseType||self.responseType==='text')&&isTextMime(ct)){rb=trunc(self.responseText||'',8000);}"
                + "else if(self.responseType==='json'){try{rb=trunc(JSON.stringify(self.response),8000);}catch(e){rb='[json]';}}"
                + "else{rb='[responseType: '+(self.responseType||ct)+']';}"
                + "emit({source:'XHR',method:meta.method,url:self.responseURL||meta.url,status:self.status,duration:dur,reqHeaders:meta.reqH,reqBody:meta.reqBody,resHeaders:resH,resBody:rb});"
                + "}catch(e){}});}"
                + "return xs.apply(this,arguments);};}"
                + "})();";
    }

    private void showDevToolsDialog() {
        if (currentTab == null) return;
        final TabItem tab = currentTab;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#1E1E1E"));
        root.setPadding(dp(8), dp(8), dp(8), dp(6));

        // Top tab bar
        HorizontalScrollView tabScroll = new HorizontalScrollView(this);
        tabScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabScroll.addView(tabRow);
        root.addView(tabScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final Button tabConsole = makeDarkButton("Console");
        final Button tabNetwork = makeDarkButton("Network");
        final Button tabElements = makeDarkButton("Elements");
        final Button tabStorage = makeDarkButton("Storage");
        final Button tabInfo = makeDarkButton("Info");
        Button[] tabBtns = new Button[]{tabConsole, tabNetwork, tabElements, tabStorage, tabInfo};
        for (Button b : tabBtns) {
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
            blp.rightMargin = dp(4);
            tabRow.addView(b, blp);
        }

        final View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#3C4043"));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        dlp.topMargin = dp(4);
        dlp.bottomMargin = dp(6);
        root.addView(divider, dlp);

        final FrameLayout contentArea = new FrameLayout(this);
        root.addView(contentArea, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        final Runnable updateTabLabels = () -> {
            int errCount = 0;
            synchronized (tab.consoleLogs) {
                for (ConsoleEntry c : tab.consoleLogs) {
                    if ("ERROR".equals(c.level)) errCount++;
                }
            }
            int netCount;
            synchronized (tab.networkLogs) {
                netCount = tab.networkLogs.size();
            }
            tabConsole.setText(errCount > 0 ? "Console (" + errCount + "!)" : "Console");
            tabNetwork.setText("Network (" + netCount + ")");
            for (int i = 0; i < tabBtns.length; i++) {
                boolean active = (i == lastDevToolsTab);
                tabBtns[i].setBackgroundColor(Color.parseColor(active ? "#1A73E8" : "#2D2F31"));
                tabBtns[i].setTextColor(Color.parseColor(active ? "#FFFFFF" : "#C4C7C5"));
            }
        };

        final Runnable[] renderTabHolder = new Runnable[1];
        renderTabHolder[0] = () -> {
            activeConsoleRefresh = null;
            activeNetworkRefresh = null;
            contentArea.removeAllViews();
            updateTabLabels.run();
            switch (lastDevToolsTab) {
                case 0:
                    contentArea.addView(buildConsolePanel(tab, updateTabLabels));
                    break;
                case 1:
                    contentArea.addView(buildNetworkPanel(tab, updateTabLabels));
                    break;
                case 2:
                    contentArea.addView(buildElementsPanel(tab));
                    break;
                case 3:
                    contentArea.addView(buildStoragePanel(tab));
                    break;
                default:
                    contentArea.addView(buildInfoPanel(tab));
                    break;
            }
        };

        for (int i = 0; i < tabBtns.length; i++) {
            final int idx = i;
            tabBtns[i].setOnClickListener(v -> {
                lastDevToolsTab = idx;
                renderTabHolder[0].run();
            });
        }

        renderTabHolder[0].run();

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("DevTools — " + getHostOrDefault(tab.url))
                .setView(root)
                .setNegativeButton("Tutup", null)
                .create();

        dialog.setOnDismissListener(d -> {
            activeConsoleRefresh = null;
            activeNetworkRefresh = null;
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            int targetH = Math.round(getResources().getDisplayMetrics().heightPixels * 0.85f);
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, targetH);
        }
    }

    private View buildConsolePanel(TabItem tab, Runnable updateTabLabels) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);

        HorizontalScrollView filterScroll = new HorizontalScrollView(this);
        filterScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        filterScroll.addView(bar);

        final Button bAll = makeDarkButton("Semua");
        final Button bErr = makeDarkButton("Error");
        final Button bWarn = makeDarkButton("Warn");
        final Button bLog = makeDarkButton("Log");
        final Button bCopy = makeDarkButton("Salin");
        final Button bClear = makeDarkButton("Hapus");
        for (Button b : new Button[]{bAll, bErr, bWarn, bLog, bCopy, bClear}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            lp.rightMargin = dp(4);
            bar.addView(b, lp);
        }
        panel.addView(filterScroll);

        final ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#141517"));
        final TextView logView = new TextView(this);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextSize(10.5f);
        logView.setTextIsSelectable(true);
        logView.setTextColor(Color.parseColor("#E8EAED"));
        logView.setPadding(dp(8), dp(8), dp(8), dp(8));
        scroll.addView(logView);

        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.topMargin = dp(6);
        slp.bottomMargin = dp(6);
        panel.addView(scroll, slp);

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        EditText jsInput = new EditText(this);
        jsInput.setHint("Eksekusi JS... (mis. document.title)");
        jsInput.setHintTextColor(Color.parseColor("#9AA0A6"));
        jsInput.setTextColor(Color.parseColor("#FFFFFF"));
        jsInput.setBackgroundColor(Color.parseColor("#2D2F31"));
        jsInput.setTypeface(Typeface.MONOSPACE);
        jsInput.setTextSize(11.5f);
        jsInput.setSingleLine(true);
        jsInput.setPadding(dp(8), dp(6), dp(8), dp(6));
        Button btnRun = makeDarkButton("Run");
        btnRun.setBackgroundColor(Color.parseColor("#1A73E8"));
        btnRun.setTextColor(Color.WHITE);
        inputRow.addView(jsInput, new LinearLayout.LayoutParams(0, dp(38), 1f));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(38));
        rlp.leftMargin = dp(4);
        inputRow.addView(btnRun, rlp);
        panel.addView(inputRow);

        final Runnable refresh = () -> {
            Button[] fBtns = new Button[]{bAll, bErr, bWarn, bLog};
            for (int i = 0; i < fBtns.length; i++) {
                boolean active = (i == lastConsoleFilter);
                fBtns[i].setBackgroundColor(Color.parseColor(active ? "#3C4043" : "#2D2F31"));
                fBtns[i].setTextColor(Color.parseColor(active ? "#8AB4F8" : "#C4C7C5"));
            }

            List<ConsoleEntry> snap;
            synchronized (tab.consoleLogs) {
                snap = new ArrayList<>(tab.consoleLogs);
            }

            SpannableStringBuilder ssb = new SpannableStringBuilder();
            for (ConsoleEntry c : snap) {
                if (lastConsoleFilter == 1 && !"ERROR".equals(c.level)) continue;
                if (lastConsoleFilter == 2 && !"WARNING".equals(c.level)) continue;
                if (lastConsoleFilter == 3 && !("LOG".equals(c.level) || "INFO".equals(c.level)
                        || "TIP".equals(c.level) || "DEBUG".equals(c.level)
                        || "CMD".equals(c.level) || "RES".equals(c.level))) {
                    continue;
                }
                int start = ssb.length();
                String tag = formatConsoleTag(c.level);
                ssb.append(c.time).append(' ').append(tag).append(' ').append(c.message);
                if (c.source != null && !c.source.isEmpty() && !"CMD".equals(c.level) && !"RES".equals(c.level)) {
                    String shortSrc = c.source;
                    int sl = shortSrc.lastIndexOf('/');
                    if (sl >= 0 && sl < shortSrc.length() - 1) shortSrc = shortSrc.substring(sl + 1);
                    if (shortSrc.length() > 30) shortSrc = shortSrc.substring(0, 30) + "…";
                    ssb.append("  (").append(shortSrc).append(':').append(String.valueOf(c.line)).append(')');
                }
                ssb.append('\n');
                int color = consoleLevelColor(c.level);
                ssb.setSpan(new ForegroundColorSpan(color), start, ssb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if (ssb.length() == 0) {
                ssb.append("(belum ada log console)");
            }
            logView.setText(ssb);
            scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
            updateTabLabels.run();
        };

        activeConsoleRefresh = refresh;

        bAll.setOnClickListener(v -> { lastConsoleFilter = 0; refresh.run(); });
        bErr.setOnClickListener(v -> { lastConsoleFilter = 1; refresh.run(); });
        bWarn.setOnClickListener(v -> { lastConsoleFilter = 2; refresh.run(); });
        bLog.setOnClickListener(v -> { lastConsoleFilter = 3; refresh.run(); });
        bClear.setOnClickListener(v -> {
            synchronized (tab.consoleLogs) {
                tab.consoleLogs.clear();
            }
            refresh.run();
        });
        bCopy.setOnClickListener(v -> {
            copyToClipboard("Console Log", logView.getText().toString());
            toast("Log console disalin");
        });

        btnRun.setOnClickListener(v -> {
            String code = jsInput.getText().toString().trim();
            if (code.isEmpty()) return;
            addConsoleEntry(tab, "CMD", "> " + code, "", 0);
            jsInput.setText("");
            tab.webView.evaluateJavascript(code, res -> {
                addConsoleEntry(tab, "RES", "← " + (res == null ? "undefined" : res), "", 0);
                refresh.run();
            });
            refresh.run();
        });

        refresh.run();
        return panel;
    }

    private View buildNetworkPanel(TabItem tab, Runnable updateTabLabels) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);

        EditText filterInput = new EditText(this);
        filterInput.setHint("Filter URL / method / status...");
        filterInput.setHintTextColor(Color.parseColor("#9AA0A6"));
        filterInput.setTextColor(Color.WHITE);
        filterInput.setBackgroundColor(Color.parseColor("#2D2F31"));
        filterInput.setTextSize(11.5f);
        filterInput.setSingleLine(true);
        filterInput.setPadding(dp(8), dp(6), dp(8), dp(6));
        filterInput.setText(lastNetworkFilter);
        panel.addView(filterInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));

        HorizontalScrollView actScroll = new HorizontalScrollView(this);
        actScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout actBar = new LinearLayout(this);
        actBar.setOrientation(LinearLayout.HORIZONTAL);
        actScroll.addView(actBar);

        final Button bRec = makeDarkButton(devtoolsRecordNetwork ? "● Rec" : "❚❚ Pause");
        final Button bHook = makeDarkButton(devtoolsHookEnabled ? "Hook ON" : "Hook OFF");
        final Button bRefresh = makeDarkButton("Refresh");
        final Button bCopyAll = makeDarkButton("Salin");
        final Button bClear = makeDarkButton("Hapus");
        for (Button b : new Button[]{bRec, bHook, bRefresh, bCopyAll, bClear}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            lp.rightMargin = dp(4);
            actBar.addView(b, lp);
        }
        LinearLayout.LayoutParams ablp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ablp.topMargin = dp(4);
        ablp.bottomMargin = dp(4);
        panel.addView(actScroll, ablp);

        TextView noteView = new TextView(this);
        noteView.setTextSize(10f);
        noteView.setTextColor(Color.parseColor("#9AA0A6"));
        noteView.setText("Ketuk item untuk detail & Salin cURL. Hook fetch/XHR mati bawaan agar aman dari CF.");
        panel.addView(noteView);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#141517"));
        final LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listBox);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.topMargin = dp(4);
        panel.addView(scroll, slp);

        final Runnable refresh = () -> {
            bRec.setText(devtoolsRecordNetwork ? "● Rec" : "❚❚ Pause");
            bRec.setTextColor(Color.parseColor(devtoolsRecordNetwork ? "#81C995" : "#FDD663"));
            bHook.setText(devtoolsHookEnabled ? "Hook ON" : "Hook OFF");
            bHook.setBackgroundColor(Color.parseColor(devtoolsHookEnabled ? "#1E4D2B" : "#2D2F31"));
            bHook.setTextColor(Color.parseColor(devtoolsHookEnabled ? "#81C995" : "#C4C7C5"));

            listBox.removeAllViews();
            List<NetworkEntry> snap;
            synchronized (tab.networkLogs) {
                snap = new ArrayList<>(tab.networkLogs);
            }
            String q = lastNetworkFilter == null ? "" : lastNetworkFilter.trim().toLowerCase(Locale.US);
            int shown = 0;
            for (int i = snap.size() - 1; i >= 0 && shown < MAX_NETWORK_RENDER; i--) {
                final NetworkEntry e = snap.get(i);
                String hay = (e.method + " " + e.url + " " + e.status + " " + e.source).toLowerCase(Locale.US);
                if (!q.isEmpty() && !hay.contains(q)) continue;
                shown++;

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(dp(8), dp(6), dp(8), dp(6));
                row.setOnClickListener(v -> showNetworkDetailDialog(e));

                TextView top = new TextView(this);
                top.setTypeface(Typeface.MONOSPACE);
                top.setTextSize(10.5f);
                String statusStr = e.status > 0 ? String.valueOf(e.status) : (e.status == -1 ? "ERR" : "---");
                String durStr = e.durationMs >= 0 ? " " + e.durationMs + "ms" : "";
                top.setText(e.time + " [" + e.source + "] " + e.method + " " + statusStr + durStr);
                if (e.status >= 400 || e.status == -1) {
                    top.setTextColor(Color.parseColor("#F28B82"));
                } else if (e.status >= 300) {
                    top.setTextColor(Color.parseColor("#FDD663"));
                } else if (e.status >= 200) {
                    top.setTextColor(Color.parseColor("#81C995"));
                } else {
                    top.setTextColor(Color.parseColor("#8AB4F8"));
                }

                TextView sub = new TextView(this);
                sub.setTypeface(Typeface.MONOSPACE);
                sub.setTextSize(10f);
                sub.setTextColor(Color.parseColor("#E8EAED"));
                sub.setSingleLine(true);
                sub.setText(e.url);

                row.addView(top);
                row.addView(sub);
                listBox.addView(row);

                View sep = new View(this);
                sep.setBackgroundColor(Color.parseColor("#2A2B2E"));
                listBox.addView(sep, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            }
            if (shown == 0) {
                TextView empty = new TextView(this);
                empty.setText("(belum ada request yang cocok)");
                empty.setTextColor(Color.parseColor("#9AA0A6"));
                empty.setTextSize(11f);
                empty.setPadding(dp(10), dp(12), dp(10), dp(12));
                listBox.addView(empty);
            }
            updateTabLabels.run();
        };

        activeNetworkRefresh = refresh;

        filterInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                lastNetworkFilter = s == null ? "" : s.toString();
                refresh.run();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        bRec.setOnClickListener(v -> {
            devtoolsRecordNetwork = !devtoolsRecordNetwork;
            refresh.run();
        });
        bHook.setOnClickListener(v -> {
            devtoolsHookEnabled = !devtoolsHookEnabled;
            prefs.edit().putBoolean(KEY_DT_HOOK_NET, devtoolsHookEnabled).apply();
            if (devtoolsHookEnabled) {
                injectNetworkHook(tab.webView);
                toast("Hook fetch/XHR aktif (reload jika request awal belum tertangkap)");
            } else {
                toast("Hook dimatikan (reload halaman untuk bersih total)");
            }
            refresh.run();
        });
        bRefresh.setOnClickListener(v -> refresh.run());
        bClear.setOnClickListener(v -> {
            synchronized (tab.networkLogs) {
                tab.networkLogs.clear();
            }
            refresh.run();
        });
        bCopyAll.setOnClickListener(v -> {
            StringBuilder sb = new StringBuilder();
            synchronized (tab.networkLogs) {
                for (NetworkEntry e : tab.networkLogs) {
                    String st = e.status > 0 ? String.valueOf(e.status) : (e.status == -1 ? "ERR" : "---");
                    sb.append(e.time).append(" [").append(e.source).append("] ")
                            .append(e.method).append(' ').append(st).append(' ').append(e.url).append('\n');
                }
            }
            copyToClipboard("Network Log", sb.toString());
            toast("Daftar network disalin");
        });

        refresh.run();
        return panel;
    }

    private void showNetworkDetailDialog(NetworkEntry e) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== REQUEST ===\n");
        sb.append("URL: ").append(e.url).append('\n');
        sb.append("Method: ").append(e.method).append("  |  Source: ").append(e.source)
                .append("  |  Type: ").append(e.type == null ? "-" : e.type).append('\n');
        sb.append("Time: ").append(e.time);
        if (e.status > 0) sb.append("  |  Status: ").append(e.status);
        else if (e.status == -1) sb.append("  |  Status: ERROR");
        if (e.durationMs >= 0) sb.append("  |  Duration: ").append(e.durationMs).append("ms");
        sb.append("\n\n--- Request Headers ---\n");
        sb.append(formatHeaderMap(e.reqHeaders));
        if (e.reqBody != null && !e.reqBody.isEmpty()) {
            sb.append("\n--- Request Body ---\n").append(e.reqBody).append('\n');
        }
        if (e.resHeaders != null && !e.resHeaders.isEmpty()) {
            sb.append("\n--- Response Headers ---\n").append(formatHeaderMap(e.resHeaders));
        }
        if (e.resBody != null && !e.resBody.isEmpty()) {
            sb.append("\n--- Response Body ---\n").append(e.resBody).append('\n');
        }
        if ("REQ".equals(e.source)) {
            sb.append("\n(Catatan: mode pasif tidak menampilkan status/response body. Aktifkan \"Hook ON\" di tab Network untuk menangkap fetch/XHR lengkap.)");
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#141517"));
        TextView tv = new TextView(this);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(10.5f);
        tv.setTextIsSelectable(true);
        tv.setTextColor(Color.parseColor("#E8EAED"));
        tv.setPadding(dp(12), dp(10), dp(12), dp(10));
        tv.setText(sb.toString());
        scroll.addView(tv);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(e.method + " " + getHostOrDefault(e.url))
                .setView(scroll)
                .setPositiveButton("Salin cURL", (d, w) -> {
                    copyToClipboard("cURL", buildCurlCommand(e));
                    toast("Perintah cURL disalin");
                })
                .setNeutralButton("Salin URL", (d, w) -> {
                    copyToClipboard("URL", e.url);
                    toast("URL disalin");
                });

        if (e.resBody != null && !e.resBody.isEmpty()) {
            builder.setNegativeButton("Simpan Resp", (d, w) -> {
                String safeHost = sanitizeFileName(getHostOrDefault(e.url));
                String fname = "resp_" + safeHost + "_" + System.currentTimeMillis() + ".txt";
                saveRawDownloadWithPermCheck(fname, "text/plain",
                        e.resBody.getBytes(StandardCharsets.UTF_8), e.url);
            });
        } else {
            builder.setNegativeButton("Tutup", null);
        }
        builder.show();
    }

    private View buildElementsPanel(TabItem tab) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);

        HorizontalScrollView btnScroll = new HorizontalScrollView(this);
        btnScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnScroll.addView(btnRow);

        Button bHtml = makeDarkButton("HTML");
        Button bForms = makeDarkButton("Forms");
        Button bLinks = makeDarkButton("Links");
        Button bScripts = makeDarkButton("Scripts");
        Button bMeta = makeDarkButton("Meta");
        Button bSave = makeDarkButton("Simpan .html");
        Button bCopy = makeDarkButton("Salin");
        for (Button b : new Button[]{bHtml, bForms, bLinks, bScripts, bMeta, bSave, bCopy}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            lp.rightMargin = dp(4);
            btnRow.addView(b, lp);
        }
        panel.addView(btnScroll);

        LinearLayout selRow = new LinearLayout(this);
        selRow.setOrientation(LinearLayout.HORIZONTAL);
        EditText selInput = new EditText(this);
        selInput.setHint("CSS selector (mis. form, meta, input[name])");
        selInput.setHintTextColor(Color.parseColor("#9AA0A6"));
        selInput.setTextColor(Color.WHITE);
        selInput.setBackgroundColor(Color.parseColor("#2D2F31"));
        selInput.setTypeface(Typeface.MONOSPACE);
        selInput.setTextSize(11f);
        selInput.setSingleLine(true);
        selInput.setPadding(dp(8), dp(6), dp(8), dp(6));
        selInput.setText(lastSelectorQuery);
        Button bQuery = makeDarkButton("Cari");
        bQuery.setBackgroundColor(Color.parseColor("#1A73E8"));
        bQuery.setTextColor(Color.WHITE);
        selRow.addView(selInput, new LinearLayout.LayoutParams(0, dp(36), 1f));
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        qlp.leftMargin = dp(4);
        selRow.addView(bQuery, qlp);
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srlp.topMargin = dp(6);
        srlp.bottomMargin = dp(6);
        panel.addView(selRow, srlp);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#141517"));
        final TextView out = new TextView(this);
        out.setTypeface(Typeface.MONOSPACE);
        out.setTextSize(10.5f);
        out.setTextIsSelectable(true);
        out.setTextColor(Color.parseColor("#E8EAED"));
        out.setPadding(dp(8), dp(8), dp(8), dp(8));
        out.setText("Memuat DOM...");
        scroll.addView(out);
        panel.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        final Runnable loadHtml = () -> tab.webView.evaluateJavascript(
                "document.documentElement ? document.documentElement.outerHTML : ''",
                raw -> {
                    String html = decodeJsString(raw);
                    if (html.length() > MAX_DOM_PREVIEW) {
                        out.setText(html.substring(0, MAX_DOM_PREVIEW)
                                + "\n\n...[dipotong dari " + html.length()
                                + " karakter. Ketuk 'Simpan .html' untuk file penuh]");
                    } else {
                        out.setText(html.isEmpty() ? "(DOM kosong)" : html);
                    }
                });

        bHtml.setOnClickListener(v -> loadHtml.run());
        bForms.setOnClickListener(v -> tab.webView.evaluateJavascript(
                "(function(){var fs=document.forms;if(!fs.length)return '(tidak ada form)';var o=[];"
                        + "for(var i=0;i<fs.length;i++){var f=fs[i];o.push('FORM #'+(i+1)+' ['+(f.method||'GET').toUpperCase()+'] '+f.action);"
                        + "var els=f.querySelectorAll('input,select,textarea,button');"
                        + "for(var j=0;j<els.length;j++){var e=els[j];o.push('  - '+e.tagName.toLowerCase()+' name='+(e.name||'-')+' type='+(e.type||'-')+' id='+(e.id||'-'));}}"
                        + "return o.join('\\n');})()",
                raw -> out.setText(decodeJsString(raw))));
        bLinks.setOnClickListener(v -> tab.webView.evaluateJavascript(
                "(function(){var as=document.querySelectorAll('a[href]');var o=['Total link: '+as.length];"
                        + "for(var i=0;i<Math.min(as.length,150);i++){o.push((i+1)+'. '+as[i].href);}"
                        + "return o.join('\\n');})()",
                raw -> out.setText(decodeJsString(raw))));
        bScripts.setOnClickListener(v -> tab.webView.evaluateJavascript(
                "(function(){var sc=document.scripts;var o=[];var inl=0;"
                        + "for(var i=0;i<sc.length;i++){if(sc[i].src)o.push('[EXT] '+sc[i].src);else inl++;}"
                        + "o.unshift('Total script: '+sc.length+' (inline: '+inl+')');return o.join('\\n');})()",
                raw -> out.setText(decodeJsString(raw))));
        bMeta.setOnClickListener(v -> tab.webView.evaluateJavascript(
                "(function(){var ms=document.querySelectorAll('meta');var o=[];"
                        + "for(var i=0;i<ms.length;i++){o.push(ms[i].outerHTML);}return o.length?o.join('\\n'):'(tidak ada meta)';})()",
                raw -> out.setText(decodeJsString(raw))));
        bQuery.setOnClickListener(v -> {
            String sel = selInput.getText().toString().trim();
            lastSelectorQuery = sel;
            if (sel.isEmpty()) return;
            String js = "(function(){try{var els=document.querySelectorAll(" + JSONObject.quote(sel) + ");"
                    + "var o=['Match: '+els.length];"
                    + "for(var i=0;i<Math.min(els.length,80);i++){var h=els[i].outerHTML;o.push('--- ['+(i+1)+'] ---\\n'+(h.length>1500?h.slice(0,1500)+'...':h));}"
                    + "return o.join('\\n');}catch(e){return 'Selector error: '+e.message;}})()";
            tab.webView.evaluateJavascript(js, raw -> out.setText(decodeJsString(raw)));
        });
        bSave.setOnClickListener(v -> tab.webView.evaluateJavascript(
                "document.documentElement ? document.documentElement.outerHTML : ''",
                raw -> {
                    String html = decodeJsString(raw);
                    if (html.isEmpty()) {
                        toast("DOM kosong");
                        return;
                    }
                    String safeHost = sanitizeFileName(getHostOrDefault(tab.url));
                    String fname = "dom_" + safeHost + "_" + System.currentTimeMillis() + ".html";
                    saveRawDownloadWithPermCheck(fname, "text/html",
                            html.getBytes(StandardCharsets.UTF_8), tab.url);
                }));
        bCopy.setOnClickListener(v -> {
            copyToClipboard("DOM", out.getText().toString());
            toast("Isi panel Elements disalin");
        });

        loadHtml.run();
        return panel;
    }

    private View buildStoragePanel(TabItem tab) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);

        HorizontalScrollView btnScroll = new HorizontalScrollView(this);
        btnScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        btnScroll.addView(bar);

        final Button bLs = makeDarkButton("localStorage");
        final Button bSs = makeDarkButton("sessionStorage");
        final Button bCk = makeDarkButton("Cookies");
        final Button bBundle = makeDarkButton("UA+CF+Cookie");
        final Button bSet = makeDarkButton("+ Set");
        final Button bCopy = makeDarkButton("Salin");
        final Button bClear = makeDarkButton("Hapus LS/SS");
        for (Button b : new Button[]{bLs, bSs, bCk, bBundle, bSet, bCopy, bClear}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            lp.rightMargin = dp(4);
            bar.addView(b, lp);
        }
        panel.addView(btnScroll);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#141517"));
        final TextView out = new TextView(this);
        out.setTypeface(Typeface.MONOSPACE);
        out.setTextSize(10.5f);
        out.setTextIsSelectable(true);
        out.setTextColor(Color.parseColor("#E8EAED"));
        out.setPadding(dp(8), dp(8), dp(8), dp(8));
        scroll.addView(out);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.topMargin = dp(6);
        panel.addView(scroll, slp);

        final Runnable refresh = () -> {
            Button[] modeBtns = new Button[]{bLs, bSs, bCk};
            for (int i = 0; i < modeBtns.length; i++) {
                boolean active = (i == lastStorageMode);
                modeBtns[i].setBackgroundColor(Color.parseColor(active ? "#3C4043" : "#2D2F31"));
                modeBtns[i].setTextColor(Color.parseColor(active ? "#8AB4F8" : "#C4C7C5"));
            }
            if (lastStorageMode == 0 || lastStorageMode == 1) {
                String storeName = lastStorageMode == 0 ? "localStorage" : "sessionStorage";
                String js = "(function(){try{var s=" + storeName + ";var o={};"
                        + "for(var i=0;i<s.length;i++){var k=s.key(i);o[k]=s.getItem(k);}"
                        + "return JSON.stringify(o,null,2);}catch(e){return 'Error: '+e.message;}})()";
                tab.webView.evaluateJavascript(js, raw -> {
                    String txt = decodeJsString(raw);
                    out.setText(txt.isEmpty() || "{}".equals(txt) ? "(" + storeName + " kosong)" : txt);
                });
            } else {
                CookieManager.getInstance().flush();
                String nativeCk = safeGetCookie(CookieManager.getInstance(), tab.url);
                tab.webView.evaluateJavascript("document.cookie", raw -> {
                    String docCk = decodeJsString(raw);
                    out.setText("=== CookieManager (termasuk HttpOnly) ===\n"
                            + (nativeCk == null || nativeCk.isEmpty() ? "(kosong)" : nativeCk)
                            + "\n\n=== document.cookie ===\n"
                            + (docCk.isEmpty() ? "(kosong)" : docCk));
                });
            }
        };

        bLs.setOnClickListener(v -> { lastStorageMode = 0; refresh.run(); });
        bSs.setOnClickListener(v -> { lastStorageMode = 1; refresh.run(); });
        bCk.setOnClickListener(v -> { lastStorageMode = 2; refresh.run(); });
        bBundle.setOnClickListener(v -> showCookiesDialog());
        bCopy.setOnClickListener(v -> {
            copyToClipboard("Storage", out.getText().toString());
            toast("Isi storage disalin");
        });
        bSet.setOnClickListener(v -> {
            LinearLayout form = new LinearLayout(this);
            form.setOrientation(LinearLayout.VERTICAL);
            form.setPadding(dp(16), dp(8), dp(16), dp(4));
            EditText keyEt = new EditText(this);
            keyEt.setHint("Key");
            EditText valEt = new EditText(this);
            valEt.setHint("Value");
            form.addView(keyEt);
            form.addView(valEt);
            String storeName = lastStorageMode == 1 ? "sessionStorage" : "localStorage";
            new AlertDialog.Builder(this)
                    .setTitle("Set " + storeName)
                    .setView(form)
                    .setPositiveButton("Simpan", (d, w) -> {
                        String k = keyEt.getText().toString();
                        String val = valEt.getText().toString();
                        if (k.isEmpty()) return;
                        String js = storeName + ".setItem(" + JSONObject.quote(k) + "," + JSONObject.quote(val) + ")";
                        tab.webView.evaluateJavascript(js, r -> {
                            toast(storeName + " diperbarui");
                            refresh.run();
                        });
                    })
                    .setNegativeButton("Batal", null)
                    .show();
        });
        bClear.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Hapus Storage?")
                .setMessage("Bersihkan localStorage & sessionStorage di situs ini?")
                .setPositiveButton("Hapus", (d, w) -> tab.webView.evaluateJavascript(
                        "(function(){try{localStorage.clear();sessionStorage.clear();}catch(e){}})()",
                        r -> {
                            toast("localStorage & sessionStorage dihapus");
                            refresh.run();
                        }))
                .setNegativeButton("Batal", null)
                .show());

        refresh.run();
        return panel;
    }

    private View buildInfoPanel(TabItem tab) {
        ScrollView scroll = new ScrollView(this);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(4), dp(4), dp(4), dp(8));
        scroll.addView(panel);

        CheckBox cbRemote = new CheckBox(this);
        cbRemote.setText("Remote Debugging (chrome://inspect via ADB)");
        cbRemote.setTextColor(Color.WHITE);
        cbRemote.setTextSize(12f);
        cbRemote.setChecked(remoteDebuggingEnabled);
        cbRemote.setOnCheckedChangeListener((bv, checked) -> {
            remoteDebuggingEnabled = checked;
            prefs.edit().putBoolean(KEY_DT_REMOTE_DEBUG, checked).apply();
            applyRemoteDebuggingState();
            toast(checked ? "Remote debugging aktif" : "Remote debugging nonaktif");
        });
        panel.addView(cbRemote);

        CheckBox cbFloat = new CheckBox(this);
        cbFloat.setText("Tombol mengambang DevTools (DT)");
        cbFloat.setTextColor(Color.WHITE);
        cbFloat.setTextSize(12f);
        cbFloat.setChecked(floatingDevBtnEnabled);
        cbFloat.setOnCheckedChangeListener((bv, checked) -> {
            floatingDevBtnEnabled = checked;
            prefs.edit().putBoolean(KEY_DT_FLOATING_BTN, checked).apply();
            updateFloatingDevBtnVisibility();
        });
        panel.addView(cbFloat);

        CheckBox cbPreserve = new CheckBox(this);
        cbPreserve.setText("Preserve Log (simpan Console & Network saat redirect/reload)");
        cbPreserve.setTextColor(Color.WHITE);
        cbPreserve.setTextSize(12f);
        cbPreserve.setChecked(preserveLog);
        cbPreserve.setOnCheckedChangeListener((bv, checked) -> {
            preserveLog = checked;
            prefs.edit().putBoolean(KEY_DT_PRESERVE_LOG, checked).apply();
        });
        panel.addView(cbPreserve);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(0, dp(6), 0, dp(8));
        Button bCopyInfo = makeDarkButton("Salin Info");
        Button bExportLogs = makeDarkButton("Simpan Log .txt");
        Button bReload = makeDarkButton("Reload");
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(34), 1f);
        blp.rightMargin = dp(4);
        btnRow.addView(bCopyInfo, blp);
        btnRow.addView(bExportLogs, blp);
        btnRow.addView(bReload, new LinearLayout.LayoutParams(0, dp(34), 1f));
        panel.addView(btnRow);

        final TextView infoView = new TextView(this);
        infoView.setTypeface(Typeface.MONOSPACE);
        infoView.setTextSize(10.5f);
        infoView.setTextIsSelectable(true);
        infoView.setBackgroundColor(Color.parseColor("#141517"));
        infoView.setTextColor(Color.parseColor("#E8EAED"));
        infoView.setPadding(dp(10), dp(10), dp(10), dp(10));
        infoView.setText("Mengambil info...");
        panel.addView(infoView);

        String ua = tab.webView.getSettings().getUserAgentString();
        String ck = safeGetCookie(CookieManager.getInstance(), tab.url);
        boolean hasCf = ck != null && ck.contains("cf_clearance=");
        int ckCount = (ck == null || ck.trim().isEmpty()) ? 0 : ck.split(";").length;

        String js = "(function(){try{return JSON.stringify({"
                + "href:location.href,"
                + "title:document.title,"
                + "referrer:document.referrer,"
                + "platform:navigator.platform,"
                + "language:navigator.language,"
                + "webdriver:navigator.webdriver,"
                + "viewport:window.innerWidth+'x'+window.innerHeight,"
                + "screen:screen.width+'x'+screen.height,"
                + "dpr:window.devicePixelRatio,"
                + "cookiesLen:document.cookie.length,"
                + "online:navigator.onLine"
                + "});}catch(e){return '{}';}})()";

        tab.webView.evaluateJavascript(js, raw -> {
            StringBuilder sb = new StringBuilder();
            sb.append("URL: ").append(tab.url).append('\n');
            sb.append("Host: ").append(getHostOrDefault(tab.url)).append('\n');
            sb.append("Mode: ").append(desktopMode ? "Desktop" : (stripWv ? "Mobile (tanpa ; wv)" : "Mobile (WebView bawaan)")).append('\n');
            sb.append("User-Agent:\n").append(ua).append("\n\n");
            sb.append("cf_clearance (URL aktif): ").append(hasCf ? "ADA" : "TIDAK ADA").append('\n');
            sb.append("Jumlah cookie (URL aktif): ").append(ckCount).append('\n');
            sb.append("Hook fetch/XHR: ").append(devtoolsHookEnabled ? "ON" : "OFF").append('\n');
            sb.append("Remote debug: ").append(remoteDebuggingEnabled ? "ON" : "OFF").append("\n\n");
            try {
                JSONObject o = new JSONObject(decodeJsString(raw));
                sb.append("Title: ").append(o.optString("title")).append('\n');
                sb.append("Referrer: ").append(o.optString("referrer")).append('\n');
                sb.append("Platform: ").append(o.optString("platform")).append('\n');
                sb.append("Language: ").append(o.optString("language")).append('\n');
                sb.append("navigator.webdriver: ").append(o.opt("webdriver")).append('\n');
                sb.append("Viewport: ").append(o.optString("viewport"))
                        .append("  |  Screen: ").append(o.optString("screen"))
                        .append("  |  DPR: ").append(o.optString("dpr")).append('\n');
                sb.append("document.cookie len: ").append(o.optInt("cookiesLen")).append('\n');
                sb.append("Online: ").append(o.optBoolean("online"));
            } catch (Exception ignored) {
            }
            infoView.setText(sb.toString());
        });

        bCopyInfo.setOnClickListener(v -> {
            copyToClipboard("DevTools Info", infoView.getText().toString());
            toast("Info disalin");
        });
        bReload.setOnClickListener(v -> {
            tab.webView.reload();
            toast("Memuat ulang halaman...");
        });
        bExportLogs.setOnClickListener(v -> {
            StringBuilder exp = new StringBuilder();
            exp.append("=== INFO ===\n").append(infoView.getText().toString()).append("\n\n");
            exp.append("=== CONSOLE ===\n");
            synchronized (tab.consoleLogs) {
                for (ConsoleEntry c : tab.consoleLogs) {
                    exp.append(c.time).append(' ').append(formatConsoleTag(c.level))
                            .append(' ').append(c.message).append('\n');
                }
            }
            exp.append("\n=== NETWORK ===\n");
            synchronized (tab.networkLogs) {
                for (NetworkEntry e : tab.networkLogs) {
                    String st = e.status > 0 ? String.valueOf(e.status) : (e.status == -1 ? "ERR" : "---");
                    exp.append(e.time).append(" [").append(e.source).append("] ")
                            .append(e.method).append(' ').append(st).append(' ').append(e.url).append('\n');
                }
            }
            String safeHost = sanitizeFileName(getHostOrDefault(tab.url));
            String fname = "devtools_" + safeHost + "_" + System.currentTimeMillis() + ".txt";
            saveRawDownloadWithPermCheck(fname, "text/plain",
                    exp.toString().getBytes(StandardCharsets.UTF_8), tab.url);
        });

        return scroll;
    }

    private Button makeDarkButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(11f);
        b.setTextColor(Color.parseColor("#E8EAED"));
        b.setBackgroundColor(Color.parseColor("#2D2F31"));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(10), dp(4), dp(10), dp(4));
        return b;
    }

    private String formatConsoleTag(String level) {
        if ("ERROR".equals(level)) return "[ERR]";
        if ("WARNING".equals(level)) return "[WARN]";
        if ("CMD".equals(level)) return "[CMD]";
        if ("RES".equals(level)) return "[RES]";
        return "[" + level + "]";
    }

    private int consoleLevelColor(String level) {
        if ("ERROR".equals(level)) return Color.parseColor("#F28B82");
        if ("WARNING".equals(level)) return Color.parseColor("#FDD663");
        if ("CMD".equals(level)) return Color.parseColor("#8AB4F8");
        if ("RES".equals(level)) return Color.parseColor("#81C995");
        return Color.parseColor("#E8EAED");
    }

    private String formatHeaderMap(Map<String, String> map) {
        if (map == null || map.isEmpty()) return "(tidak ada)\n";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> h : map.entrySet()) {
            sb.append(h.getKey()).append(": ").append(h.getValue()).append('\n');
        }
        return sb.toString();
    }

    private String buildCurlCommand(NetworkEntry e) {
        StringBuilder sb = new StringBuilder();
        sb.append("curl -X ").append(e.method).append(' ').append(shellQuote(e.url));
        boolean hasUa = false;
        boolean hasCookie = false;
        if (e.reqHeaders != null) {
            for (Map.Entry<String, String> h : e.reqHeaders.entrySet()) {
                String k = h.getKey();
                String v = h.getValue();
                if (k == null || v == null) continue;
                String lk = k.toLowerCase(Locale.US);
                if (lk.equals("user-agent")) hasUa = true;
                if (lk.equals("cookie")) hasCookie = true;
                if (lk.equals("content-length") || lk.equals("host")) continue;
                sb.append(" \\\n  -H ").append(shellQuote(k + ": " + v));
            }
        }
        if (!hasUa) {
            String ua = currentTab != null
                    ? currentTab.webView.getSettings().getUserAgentString()
                    : computeEffectiveUserAgent();
            if (ua != null && !ua.isEmpty()) {
                sb.append(" \\\n  -H ").append(shellQuote("User-Agent: " + ua));
            }
        }
        if (!hasCookie) {
            String ck = safeGetCookie(CookieManager.getInstance(), e.url);
            if (ck != null && !ck.isEmpty()) {
                sb.append(" \\\n  -H ").append(shellQuote("Cookie: " + ck));
            }
        }
        if (e.reqBody != null && !e.reqBody.isEmpty() && !e.reqBody.startsWith("[")) {
            sb.append(" \\\n  --data-raw ").append(shellQuote(e.reqBody));
        }
        return sb.toString();
    }

    private String shellQuote(String s) {
        if (s == null) return "''";
        return "'" + s.replace("'", "'\\''") + "'";
    }

    private String guessResourceType(String url, boolean isMainFrame) {
        if (isMainFrame) return "DOC";
        String lower = url.toLowerCase(Locale.US);
        int q = lower.indexOf('?');
        if (q >= 0) lower = lower.substring(0, q);
        if (lower.endsWith(".js") || lower.endsWith(".mjs")) return "JS";
        if (lower.endsWith(".css")) return "CSS";
        if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                || lower.endsWith(".gif") || lower.endsWith(".webp") || lower.endsWith(".svg")
                || lower.endsWith(".ico") || lower.endsWith(".avif")) return "IMG";
        if (lower.endsWith(".woff") || lower.endsWith(".woff2") || lower.endsWith(".ttf")) return "FONT";
        if (lower.contains("/api/") || lower.endsWith(".json") || lower.contains("/cdn-cgi/")) return "API";
        return "RES";
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return "";
        if (s.length() <= maxLen) return s;
        return s.substring(0, maxLen) + "\n...[dipotong]";
    }

    private String nowTimeShort() {
        return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
    }

    // ==================== BOOKMARKS & TABS ====================

    private void addCurrentBookmark() {
        if (currentTab == null || HOME_URL.equals(currentTab.url)) {
            toast("Buka situs web dulu untuk ditambahkan ke bookmark");
            return;
        }
        JSONArray arr = loadJsonArray(KEY_BOOKMARKS);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject obj = arr.optJSONObject(i);
            if (obj != null && currentTab.url.equals(obj.optString("url"))) {
                toast("Sudah ada di bookmark");
                return;
            }
        }
        try {
            JSONObject obj = new JSONObject();
            obj.put("title", currentTab.title);
            obj.put("url", currentTab.url);
            arr.put(obj);
            prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply();
            toast("Bookmark disimpan");
        } catch (Exception e) {
            toast("Gagal menyimpan bookmark");
        }
    }

    private void showBookmarksDialog() {
        JSONArray arr = loadJsonArray(KEY_BOOKMARKS);
        if (arr.length() == 0) {
            toast("Belum ada bookmark tersimpan");
            return;
        }
        String[] labels = new String[arr.length()];
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            labels[i] = o != null ? o.optString("title", o.optString("url")) : "Link";
        }
        new AlertDialog.Builder(this)
                .setTitle("Daftar Bookmark (" + arr.length() + ")")
                .setItems(labels, (d, which) -> {
                    JSONObject o = arr.optJSONObject(which);
                    if (o != null && currentTab != null) {
                        currentTab.webView.loadUrl(o.optString("url"));
                    }
                })
                .setNeutralButton("Hapus Semua", (d, w) -> {
                    prefs.edit().remove(KEY_BOOKMARKS).apply();
                    toast("Bookmark dihapus");
                })
                .setNegativeButton("Tutup", null)
                .show();
    }

    private void showTabsDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(12);
        container.setPadding(pad, dp(8), pad, dp(4));

        AlertDialog[] holder = new AlertDialog[1];

        for (int i = 0; i < tabs.size(); i++) {
            final int index = i;
            final TabItem t = tabs.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(dp(8), dp(8), dp(4), dp(8));
            if (t == currentTab) {
                row.setBackgroundColor(Color.parseColor("#E8F0FE"));
            }

            TextView label = new TextView(this);
            String title = t.title == null || t.title.trim().isEmpty() ? t.url : t.title;
            label.setText((i + 1) + ". " + title);
            label.setTextSize(14f);
            label.setSingleLine(true);
            label.setTextColor(Color.parseColor("#202124"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            label.setLayoutParams(lp);
            label.setOnClickListener(v -> {
                switchTab(t);
                if (holder[0] != null) holder[0].dismiss();
            });

            Button close = new Button(this);
            close.setText("✕");
            close.setTextSize(12f);
            close.setMinimumWidth(dp(40));
            close.setMinWidth(dp(40));
            close.setOnClickListener(v -> {
                closeTab(index);
                if (holder[0] != null) holder[0].dismiss();
                showTabsDialog();
            });

            row.addView(label);
            row.addView(close);
            container.addView(row);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(container);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Tab Terbuka (" + tabs.size() + ")")
                .setView(scroll)
                .setPositiveButton("+ Tab Baru", (d, w) -> createTab(HOME_URL, true))
                .setNeutralButton("Tutup Lainnya", (d, w) -> {
                    for (int i = tabs.size() - 1; i >= 0; i--) {
                        if (tabs.get(i) != currentTab) {
                            TabItem rm = tabs.remove(i);
                            webContainer.removeView(rm.webView);
                            rm.webView.destroy();
                        }
                    }
                    updateTabCounter();
                })
                .setNegativeButton("Tutup", null)
                .create();
        holder[0] = dialog;
        dialog.show();
    }

    // ==================== RECORD & EXTRACT UA + CF + SESSION COOKIES ====================

    private void recordCookieUrl(String rawUrl, boolean force) {
        if (rawUrl == null || rawUrl.isEmpty()) return;
        try {
            Uri uri = Uri.parse(rawUrl);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.US);
            if (!"http".equals(scheme) && !"https".equals(scheme)) return;
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.US);
            if (host.isEmpty() || "extbrowser.local".equals(host)) return;

            addBounded(seenHosts, host, MAX_SEEN_HOSTS, force);
            addBounded(seenCookieUrls, "https://" + host + "/", MAX_SEEN_URLS, force);
            if ("http".equals(scheme)) {
                addBounded(seenCookieUrls, "http://" + host + "/", MAX_SEEN_URLS, force);
            }

            String path = uri.getEncodedPath();
            if (path != null && path.length() > 1 && !isStaticAssetPath(path)) {
                String cleanPath = path.endsWith("/") ? path : path.substring(0, path.lastIndexOf('/') + 1);
                if (!cleanPath.isEmpty() && !"/".equals(cleanPath)) {
                    addBounded(seenCookieUrls, scheme + "://" + host + cleanPath, MAX_SEEN_URLS, force);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void addBounded(Set<String> set, String value, int maxSize, boolean force) {
        if (value == null || value.isEmpty()) return;
        synchronized (set) {
            if (set.contains(value)) return;
            if (set.size() >= maxSize) {
                if (!force) return;
                Iterator<String> it = set.iterator();
                if (it.hasNext()) {
                    it.next();
                    it.remove();
                }
            }
            set.add(value);
        }
    }

    private boolean isStaticAssetPath(String path) {
        String lower = path.toLowerCase(Locale.US);
        if (lower.contains("/cdn-cgi/")) return false;
        String[] exts = new String[]{
                ".png", ".jpg", ".jpeg", ".gif", ".webp", ".svg", ".ico",
                ".css", ".js", ".woff", ".woff2", ".ttf", ".otf",
                ".mp4", ".webm", ".mp3", ".m4a", ".avif"
        };
        for (String ext : exts) {
            if (lower.endsWith(ext)) return true;
        }
        return false;
    }

    private void loadSeenHosts() {
        JSONArray arr = loadJsonArray(KEY_SEEN_HOSTS);
        for (int i = 0; i < arr.length(); i++) {
            String host = arr.optString(i, "").trim().toLowerCase(Locale.US);
            if (!host.isEmpty() && !"extbrowser.local".equals(host)) {
                addBounded(seenHosts, host, MAX_SEEN_HOSTS, true);
                addBounded(seenCookieUrls, "https://" + host + "/", MAX_SEEN_URLS, true);
            }
        }
    }

    private void saveSeenHosts() {
        JSONArray arr = new JSONArray();
        synchronized (seenHosts) {
            for (String h : seenHosts) {
                arr.put(h);
            }
        }
        prefs.edit().putString(KEY_SEEN_HOSTS, arr.toString()).apply();
    }

    private String extractRootDomain(String host) {
        if (host == null || host.isEmpty()) return "";
        String lower = host.toLowerCase(Locale.US);
        if ("localhost".equals(lower) || lower.contains(":") || lower.matches("^\\d{1,3}(\\.\\d{1,3}){3}$")) {
            return lower;
        }
        String[] parts = lower.split("\\.");
        if (parts.length <= 2) return lower;
        String lastTwo = parts[parts.length - 2] + "." + parts[parts.length - 1];
        if (parts.length >= 3 && MULTI_PART_TLDS.contains(lastTwo)) {
            return parts[parts.length - 3] + "." + lastTwo;
        }
        return lastTwo;
    }

    private boolean isSessionCookieName(String name) {
        if (name == null || name.isEmpty()) return false;
        String lower = name.toLowerCase(Locale.US);
        if (lower.equals("cf_clearance") || lower.equals("__cf_bm")
                || lower.equals("_cfuvid") || lower.startsWith("cf_chl")) {
            return false;
        }
        for (String kw : SESSION_KEYWORDS) {
            if (lower.contains(kw)) return true;
        }
        return false;
    }

    private void showCookiesDialog() {
        if (currentTab == null || HOME_URL.equals(currentTab.url) || currentTab.url.startsWith("about:")) {
            toast("Buka sebuah situs web terlebih dahulu");
            return;
        }
        final String pageUrl = currentTab.url;
        final String activeUa = currentTab.webView.getSettings().getUserAgentString();
        CookieManager.getInstance().flush();
        recordCookieUrl(pageUrl, true);

        currentTab.webView.evaluateJavascript("document.cookie", jsResult -> {
            if (isFinishing() || isDestroyed()) return;
            String jsCookieRaw = decodeJsString(jsResult);
            CookieBundle initialBundle = buildCookieBundle(pageUrl, jsCookieRaw, activeUa, false);
            displayCookiesBundleDialog(pageUrl, jsCookieRaw, activeUa, initialBundle);
        });
    }

    private String decodeJsString(String raw) {
        if (raw == null || raw.isEmpty() || "null".equals(raw)) return "";
        try {
            return new JSONArray("[" + raw + "]").optString(0, "");
        } catch (Exception e) {
            return "";
        }
    }

    private CookieBundle buildCookieBundle(String pageUrl, String jsCookieRaw,
                                           String userAgent, boolean scanAllDomains) {
        CookieManager cm = CookieManager.getInstance();
        cm.flush();

        String baseHost = safeHost(pageUrl);
        String rootDomain = extractRootDomain(baseHost);

        LinkedHashSet<String> candidates = new LinkedHashSet<>();
        candidates.add(pageUrl);
        if (pageUrl.startsWith("http://")) {
            candidates.add("https://" + pageUrl.substring("http://".length()));
        }

        try {
            Uri u = Uri.parse(pageUrl);
            String path = u.getEncodedPath();
            if (path != null && path.length() > 1 && !baseHost.isEmpty()) {
                String[] segs = path.split("/");
                StringBuilder built = new StringBuilder();
                for (String seg : segs) {
                    if (seg.isEmpty()) continue;
                    built.append('/').append(seg);
                    candidates.add("https://" + baseHost + built + "/");
                }
            }
        } catch (Exception ignored) {
        }

        if (!baseHost.isEmpty()) {
            candidates.add("https://" + baseHost + "/");
            candidates.add("http://" + baseHost + "/");
        }
        if (!rootDomain.isEmpty()) {
            candidates.add("https://" + rootDomain + "/");
            candidates.add("https://www." + rootDomain + "/");
            candidates.add("http://" + rootDomain + "/");
            candidates.add("http://www." + rootDomain + "/");
        }

        List<String> snapshotUrls;
        synchronized (seenCookieUrls) {
            snapshotUrls = new ArrayList<>(seenCookieUrls);
        }

        LinkedHashSet<String> otherHostsWithCookies = new LinkedHashSet<>();
        for (String recorded : snapshotUrls) {
            String recHost = safeHost(recorded);
            if (recHost.isEmpty()) continue;
            boolean sameSite = !rootDomain.isEmpty()
                    && (recHost.equals(rootDomain) || recHost.endsWith("." + rootDomain));
            if (sameSite || scanAllDomains) {
                candidates.add(recorded);
            } else if (!otherHostsWithCookies.contains(recHost)) {
                String peek = safeGetCookie(cm, "https://" + recHost + "/");
                if (peek != null && !peek.trim().isEmpty()) {
                    otherHostsWithCookies.add(recHost);
                }
            }
        }

        LinkedHashMap<String, String> headerMap = new LinkedHashMap<>();
        LinkedHashMap<String, CookieRecord> detailMap = new LinkedHashMap<>();

        for (String cand : candidates) {
            String raw = safeGetCookie(cm, cand);
            if (raw == null || raw.trim().isEmpty()) continue;
            String dom = safeHost(cand);
            mergeCookieString(raw, dom, cand, headerMap, detailMap);
        }

        if (jsCookieRaw != null && !jsCookieRaw.trim().isEmpty()) {
            mergeCookieString(jsCookieRaw, baseHost, pageUrl + "#document.cookie", headerMap, detailMap);
        }

        CookieBundle bundle = new CookieBundle();
        bundle.url = pageUrl;
        bundle.host = baseHost;
        bundle.rootDomain = rootDomain;
        bundle.userAgent = userAgent == null ? "" : userAgent;
        bundle.scannedUrlsCount = candidates.size();
        bundle.scanAllDomains = scanAllDomains;
        bundle.totalCount = headerMap.size();
        bundle.otherCookieDomains.addAll(otherHostsWithCookies);

        StringBuilder headerBuilder = new StringBuilder();
        JSONObject cfObj = new JSONObject();
        JSONObject sessionObj = new JSONObject();
        StringBuilder sessionInline = new StringBuilder();

        for (Map.Entry<String, String> entry : headerMap.entrySet()) {
            String k = entry.getKey();
            String v = entry.getValue();
            if (headerBuilder.length() > 0) headerBuilder.append("; ");
            headerBuilder.append(k).append('=').append(v);

            String lk = k.toLowerCase(Locale.US);
            if (lk.equals("cf_clearance")) {
                bundle.cfClearance = v;
                tryPut(cfObj, k, v);
            } else if (lk.equals("__cf_bm")) {
                bundle.cfBm = v;
                tryPut(cfObj, k, v);
            } else if (lk.equals("_cfuvid") || lk.startsWith("cf_chl")) {
                tryPut(cfObj, k, v);
            } else if (isSessionCookieName(k)) {
                bundle.sessionCookieNames.add(k);
                tryPut(sessionObj, k, v);
                if (sessionInline.length() > 0) sessionInline.append("; ");
                sessionInline.append(k).append('=').append(v);
            }
        }
        bundle.headerFormat = headerBuilder.toString();

        JSONArray cookiesArr = new JSONArray();
        for (CookieRecord rec : detailMap.values()) {
            try {
                JSONObject o = new JSONObject();
                o.put("name", rec.name);
                o.put("value", rec.value);
                o.put("domain", rec.domain);
                o.put("source_url", rec.sourceUrl);
                cookiesArr.put(o);
            } catch (Exception ignored) {
            }
        }
        try {
            bundle.jsonCookiesFormat = cookiesArr.toString(2);
        } catch (Exception e) {
            bundle.jsonCookiesFormat = cookiesArr.toString();
        }

        try {
            JSONObject root = new JSONObject();
            root.put("url", bundle.url);
            root.put("host", bundle.host);
            root.put("root_domain", bundle.rootDomain);
            root.put("captured_at", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(new Date()));
            root.put("user_agent", bundle.userAgent);
            root.put("has_cf_clearance", !bundle.cfClearance.isEmpty());
            root.put("cf_clearance", bundle.cfClearance);
            root.put("cf_cookies", cfObj);
            root.put("session_cookies", sessionObj);
            root.put("cookie_count", bundle.totalCount);
            root.put("scanned_urls_count", bundle.scannedUrlsCount);
            root.put("scan_all_domains", bundle.scanAllDomains);
            root.put("cookie_header", bundle.headerFormat);
            root.put("cookies", cookiesArr);
            if (!bundle.otherCookieDomains.isEmpty()) {
                JSONArray others = new JSONArray();
                for (String h : bundle.otherCookieDomains) others.put(h);
                root.put("other_cookie_domains", others);
            }
            bundle.bundleJsonFormat = root.toString(2);
        } catch (Exception e) {
            bundle.bundleJsonFormat = "{}";
        }

        StringBuilder summary = new StringBuilder();
        summary.append("URL: ").append(bundle.url).append('\n');
        summary.append("HOST: ").append(bundle.host)
                .append(" (root: ").append(bundle.rootDomain).append(")\n");
        summary.append("USER_AGENT: ").append(bundle.userAgent).append('\n');
        summary.append("CF_CLEARANCE: ")
                .append(bundle.cfClearance.isEmpty() ? "(BELUM ADA)" : bundle.cfClearance).append('\n');
        if (!bundle.cfBm.isEmpty()) {
            summary.append("__CF_BM: ").append(bundle.cfBm).append('\n');
        }
        summary.append("SESSION_COOKIES: ")
                .append(sessionInline.length() == 0 ? "(tidak terdeteksi)" : sessionInline.toString()).append('\n');
        summary.append("COOKIE: ")
                .append(bundle.headerFormat.isEmpty() ? "(kosong)" : bundle.headerFormat);
        bundle.summaryTextFormat = summary.toString();

        return bundle;
    }

    private String safeGetCookie(CookieManager cm, String url) {
        try {
            return cm.getCookie(url);
        } catch (Exception e) {
            return null;
        }
    }

    private void mergeCookieString(String raw, String domain, String sourceUrl,
                                   Map<String, String> headerMap,
                                   Map<String, CookieRecord> detailMap) {
        String[] parts = raw.split(";");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;
            int eq = trimmed.indexOf('=');
            String name = (eq >= 0 ? trimmed.substring(0, eq) : trimmed).trim();
            String value = eq >= 0 ? trimmed.substring(eq + 1).trim() : "";
            if (name.isEmpty()) continue;

            if (!headerMap.containsKey(name) || (headerMap.get(name).isEmpty() && !value.isEmpty())) {
                headerMap.put(name, value);
            }
            String detailKey = name + "|" + value;
            if (!detailMap.containsKey(detailKey)) {
                CookieRecord rec = new CookieRecord();
                rec.name = name;
                rec.value = value;
                rec.domain = domain;
                rec.sourceUrl = sourceUrl;
                detailMap.put(detailKey, rec);
            }
        }
    }

    private void tryPut(JSONObject obj, String key, String value) {
        try {
            obj.put(key, value);
        } catch (Exception ignored) {
        }
    }

    private void displayCookiesBundleDialog(String pageUrl, String jsCookieRaw,
                                            String activeUa, CookieBundle initialBundle) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(14), dp(8), dp(14), dp(4));

        TextView statusView = new TextView(this);
        statusView.setTextSize(11.5f);
        statusView.setTextColor(Color.parseColor("#202124"));
        layout.addView(statusView);

        CheckBox cbAllDomains = new CheckBox(this);
        cbAllDomains.setText("Scan semua domain di sesi ini");
        cbAllDomains.setTextSize(12f);
        layout.addView(cbAllDomains);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        Button btnLengkap = makeSmallTabButton("Lengkap");
        Button btnRingkas = makeSmallTabButton("Ringkas");
        row1.addView(btnLengkap, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row1.addView(btnRingkas, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        layout.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        Button btnHeader = makeSmallTabButton("Header");
        Button btnJson = makeSmallTabButton("JSON");
        row2.addView(btnHeader, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row2.addView(btnJson, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        layout.addView(row2);

        ScrollView scroll = new ScrollView(this);
        TextView outputView = new TextView(this);
        outputView.setTextIsSelectable(true);
        outputView.setTypeface(Typeface.MONOSPACE);
        outputView.setTextSize(10.5f);
        outputView.setBackgroundColor(Color.parseColor("#F5F5F5"));
        outputView.setTextColor(Color.parseColor("#202124"));
        outputView.setPadding(dp(10), dp(10), dp(10), dp(10));
        scroll.addView(outputView);
        layout.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(240)));

        final int[] mode = {0};
        final CookieBundle[] current = {initialBundle};

        final Runnable refreshUi = () -> {
            CookieBundle b = current[0];
            StringBuilder st = new StringBuilder();
            st.append(b.host).append(" • ").append(b.totalCount).append(" cookie (")
                    .append(b.scannedUrlsCount).append(" URL dipindai)\n");
            st.append("cf_clearance: ").append(b.cfClearance.isEmpty() ? "✗ BELUM ADA" : "✓ ADA");
            if (!b.cfBm.isEmpty()) st.append("  •  __cf_bm: ✓ ADA");
            st.append('\n');
            st.append("Sesi/Auth: ").append(b.sessionCookieNames.isEmpty()
                    ? "-" : joinList(b.sessionCookieNames, ", "));
            if (!b.scanAllDomains && !b.otherCookieDomains.isEmpty()) {
                st.append("\nInfo: ada cookie di ").append(b.otherCookieDomains.size())
                        .append(" domain lain (centang kotak di bawah).");
            }
            statusView.setText(st.toString());

            btnLengkap.setAlpha(mode[0] == 0 ? 1.0f : 0.55f);
            btnRingkas.setAlpha(mode[0] == 1 ? 1.0f : 0.55f);
            btnHeader.setAlpha(mode[0] == 2 ? 1.0f : 0.55f);
            btnJson.setAlpha(mode[0] == 3 ? 1.0f : 0.55f);

            switch (mode[0]) {
                case 0:
                    outputView.setText(b.bundleJsonFormat);
                    break;
                case 1:
                    outputView.setText(b.summaryTextFormat);
                    break;
                case 2:
                    outputView.setText(b.headerFormat.isEmpty() ? "(tidak ada cookie)" : b.headerFormat);
                    break;
                default:
                    outputView.setText(b.jsonCookiesFormat);
                    break;
            }
        };

        btnLengkap.setOnClickListener(v -> { mode[0] = 0; refreshUi.run(); });
        btnRingkas.setOnClickListener(v -> { mode[0] = 1; refreshUi.run(); });
        btnHeader.setOnClickListener(v -> { mode[0] = 2; refreshUi.run(); });
        btnJson.setOnClickListener(v -> { mode[0] = 3; refreshUi.run(); });
        cbAllDomains.setOnCheckedChangeListener((buttonView, isChecked) -> {
            current[0] = buildCookieBundle(pageUrl, jsCookieRaw, activeUa, isChecked);
            refreshUi.run();
        });

        refreshUi.run();

        new AlertDialog.Builder(this)
                .setTitle("UA + CF + Cookies")
                .setView(layout)
                .setPositiveButton("Salin", (d, w) -> {
                    CookieBundle b = current[0];
                    String label;
                    String content;
                    switch (mode[0]) {
                        case 0:
                            label = "Lengkap";
                            content = b.bundleJsonFormat;
                            break;
                        case 1:
                            label = "Ringkas";
                            content = b.summaryTextFormat;
                            break;
                        case 2:
                            label = "Header";
                            content = b.headerFormat;
                            break;
                        default:
                            label = "JSON";
                            content = b.jsonCookiesFormat;
                            break;
                    }
                    copyToClipboard("ExtBrowser " + label, content);
                    toast("Data (" + label + ") disalin");
                })
                .setNeutralButton("Simpan File", (d, w) -> {
                    CookieBundle b = current[0];
                    String safeHost = sanitizeFileName(b.host.isEmpty() ? "site" : b.host);
                    String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
                    String ext;
                    String mime;
                    String content;
                    if (mode[0] == 0) {
                        ext = ".json";
                        mime = "application/json";
                        content = b.bundleJsonFormat;
                    } else if (mode[0] == 1) {
                        ext = ".txt";
                        mime = "text/plain";
                        content = b.summaryTextFormat;
                    } else if (mode[0] == 2) {
                        ext = ".txt";
                        mime = "text/plain";
                        content = b.headerFormat;
                    } else {
                        ext = ".json";
                        mime = "application/json";
                        content = b.jsonCookiesFormat;
                    }
                    String fileName = "session_" + safeHost + "_" + stamp + ext;
                    saveRawDownloadWithPermCheck(fileName, mime, content.getBytes(StandardCharsets.UTF_8), pageUrl);
                })
                .setNegativeButton("Tutup", null)
                .show();
    }

    private Button makeSmallTabButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(12f);
        b.setMinHeight(dp(34));
        b.setMinimumHeight(dp(34));
        b.setPadding(dp(4), dp(2), dp(4), dp(2));
        return b;
    }

    private String joinList(List<String> items, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    // ==================== RUN JS ====================

    private void showRunJsDialog() {
        if (currentTab == null) return;
        EditText input = new EditText(this);
        input.setHint("Masukkan JavaScript...");
        input.setTypeface(Typeface.MONOSPACE);
        input.setTextSize(12f);
        input.setMinLines(4);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setText(prefs.getString(KEY_LAST_JS, ""));

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(16), dp(8), dp(16), dp(4));
        wrap.addView(input);

        new AlertDialog.Builder(this)
                .setTitle("Jalankan JS (UserScript)")
                .setView(wrap)
                .setPositiveButton("Jalankan", (d, w) -> {
                    String js = input.getText().toString();
                    prefs.edit().putString(KEY_LAST_JS, js).apply();
                    runJavaScriptOnCurrentTab(js);
                })
                .setNeutralButton("Bersihkan", (d, w) -> prefs.edit().remove(KEY_LAST_JS).apply())
                .setNegativeButton("Tutup", null)
                .show();
    }

    private void runJavaScriptOnCurrentTab(String js) {
        if (currentTab == null || js == null || js.trim().isEmpty()) return;
        currentTab.webView.evaluateJavascript(js, value -> {
            if (value == null || "null".equals(value)) {
                toast("JS dijalankan");
                return;
            }
            TextView tv = new TextView(this);
            tv.setText(value);
            tv.setTextIsSelectable(true);
            tv.setTypeface(Typeface.MONOSPACE);
            tv.setTextSize(12f);
            tv.setPadding(dp(16), dp(12), dp(16), dp(12));
            new AlertDialog.Builder(this)
                    .setTitle("Hasil JS")
                    .setView(tv)
                    .setPositiveButton("Salin", (d, w) -> {
                        copyToClipboard("JS Result", value);
                        toast("Hasil disalin");
                    })
                    .setNegativeButton("Tutup", null)
                    .show();
        });
    }

    // ==================== DOWNLOAD MANAGER ====================

    private void promptDownload(String url, String userAgent, String contentDisposition,
                                String mimeType, long contentLength, String referer) {
        if (url == null || url.isEmpty()) return;
        String suggestedName = resolveFileName(url, contentDisposition, mimeType);
        String sizeInfo = contentLength > 0 ? formatBytes(contentLength) : "Ukuran belum diketahui";

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(10), dp(16), dp(4));

        TextView info = new TextView(this);
        info.setText(getHostOrDefault(url) + " • " + sizeInfo);
        info.setTextSize(12f);
        info.setTextColor(Color.parseColor("#5F6368"));
        layout.addView(info);

        EditText nameInput = new EditText(this);
        nameInput.setSingleLine(true);
        nameInput.setText(suggestedName);
        layout.addView(nameInput);

        new AlertDialog.Builder(this)
                .setTitle("Download File?")
                .setView(layout)
                .setPositiveButton("Download", (d, w) -> {
                    String finalName = sanitizeFileName(nameInput.getText().toString().trim());
                    if (finalName.isEmpty()) finalName = suggestedName;
                    startDownload(url, finalName, mimeType, userAgent, referer);
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void startDownload(String url, String fileName, String mimeType,
                               String userAgent, String referer) {
        if (url.startsWith("data:")) {
            try {
                byte[] bytes = decodeDataUrl(url);
                saveRawDownloadWithPermCheck(fileName, mimeType, bytes, url);
            } catch (Exception e) {
                toast("Gagal memproses data URL");
            }
            return;
        }
        if (url.startsWith("blob:")) {
            if (currentTab == null) return;
            if (needsLegacyStoragePerm()) {
                PendingDownload pd = new PendingDownload();
                pd.url = url;
                pd.fileName = fileName;
                pd.mimeType = mimeType;
                pendingDownload = pd;
                requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_STORAGE_PERM);
                return;
            }
            triggerBlobDownload(currentTab.webView, url, fileName, mimeType);
            return;
        }

        if (needsLegacyStoragePerm()) {
            PendingDownload pd = new PendingDownload();
            pd.url = url;
            pd.fileName = fileName;
            pd.mimeType = mimeType;
            pd.userAgent = userAgent;
            pd.referer = referer;
            pendingDownload = pd;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_STORAGE_PERM);
            return;
        }

        enqueueSystemDownload(url, fileName, mimeType, userAgent, referer);
    }

    private void triggerBlobDownload(WebView wv, String blobUrl, String fileName, String mimeType) {
        allowBlobCallback = true;
        String safeMime = mimeType == null ? "application/octet-stream" : mimeType;
        String js = "(function(){"
                + "var x=new XMLHttpRequest();"
                + "x.open('GET'," + JSONObject.quote(blobUrl) + ",true);"
                + "x.responseType='blob';"
                + "x.onload=function(){"
                + "if(this.status===200||this.status===0){"
                + "var r=new FileReader();"
                + "r.onloadend=function(){AndroidDownloader.saveBase64(r.result,"
                + JSONObject.quote(fileName) + "," + JSONObject.quote(safeMime) + ");};"
                + "r.readAsDataURL(this.response);"
                + "}else{AndroidDownloader.onError('HTTP '+this.status);}};"
                + "x.onerror=function(){AndroidDownloader.onError('Gagal membaca blob');};"
                + "x.send();})();";
        wv.evaluateJavascript(js, null);
    }

    private class BlobDownloaderBridge {
        @JavascriptInterface
        public void saveBase64(String dataUrl, String fileName, String mimeType) {
            if (!allowBlobCallback) return;
            allowBlobCallback = false;
            try {
                byte[] bytes = decodeDataUrl(dataUrl);
                String safeName = sanitizeFileName(fileName);
                String uriStr = writeBytesToDownloads(safeName, mimeType, bytes);
                recordDownload(safeName, -1L, uriStr, mimeType, "blob:");
                runOnUiThread(() -> toast("Tersimpan di Download: " + safeName));
            } catch (Exception e) {
                runOnUiThread(() -> toast("Gagal menyimpan blob: " + e.getMessage()));
            }
        }

        @JavascriptInterface
        public void onError(String message) {
            allowBlobCallback = false;
            runOnUiThread(() -> toast("Gagal download blob: " + message));
        }
    }

    private void saveRawDownloadWithPermCheck(String fileName, String mimeType, byte[] bytes, String sourceUrl) {
        if (needsLegacyStoragePerm()) {
            PendingDownload pd = new PendingDownload();
            pd.url = sourceUrl;
            pd.fileName = fileName;
            pd.mimeType = mimeType;
            pd.rawBytes = bytes;
            pendingDownload = pd;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_STORAGE_PERM);
            return;
        }
        try {
            String uriStr = writeBytesToDownloads(fileName, mimeType, bytes);
            recordDownload(fileName, -1L, uriStr, mimeType, sourceUrl);
            toast("Tersimpan di Download: " + fileName);
        } catch (Exception e) {
            toast("Gagal menyimpan file: " + e.getMessage());
        }
    }

    private void enqueueSystemDownload(String url, String fileName, String mimeType,
                                       String userAgent, String referer) {
        try {
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (dm == null) {
                toast("DownloadManager tidak tersedia");
                return;
            }
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            String safeMime = (mimeType != null && !mimeType.trim().isEmpty())
                    ? mimeType : "application/octet-stream";
            req.setMimeType(safeMime);
            req.setTitle(fileName);
            req.setDescription("Mengunduh dari " + getHostOrDefault(url));
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);

            String cookies = CookieManager.getInstance().getCookie(url);
            if (cookies != null && !cookies.isEmpty()) {
                req.addRequestHeader("Cookie", cookies);
            }
            if (userAgent != null && !userAgent.isEmpty()) {
                req.addRequestHeader("User-Agent", userAgent);
            }
            if (referer != null && !referer.isEmpty() && !HOME_URL.equals(referer)) {
                req.addRequestHeader("Referer", referer);
            }

            long id = dm.enqueue(req);
            recordDownload(fileName, id, "", safeMime, url);
            toast("Mengunduh: " + fileName);
        } catch (Exception e) {
            toast("Gagal memulai download: " + e.getMessage());
        }
    }

    private String writeBytesToDownloads(String fileName, String mimeType, byte[] bytes) throws Exception {
        String safeMime = (mimeType == null || mimeType.trim().isEmpty()) ? "application/octet-stream" : mimeType;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver cr = getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
            values.put(MediaStore.Downloads.MIME_TYPE, safeMime);
            values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            values.put(MediaStore.Downloads.IS_PENDING, 1);

            Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IllegalStateException("MediaStore URI null");
            try (OutputStream os = cr.openOutputStream(uri)) {
                if (os == null) throw new IllegalStateException("OutputStream null");
                os.write(bytes);
                os.flush();
            }
            values.clear();
            values.put(MediaStore.Downloads.IS_PENDING, 0);
            cr.update(uri, values, null, null);
            return uri.toString();
        } else {
            File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException("Folder Download tidak bisa dibuat");
            }
            File out = new File(dir, fileName);
            int counter = 1;
            int dot = fileName.lastIndexOf('.');
            String base = dot > 0 ? fileName.substring(0, dot) : fileName;
            String ext = dot > 0 ? fileName.substring(dot) : "";
            while (out.exists()) {
                out = new File(dir, base + "(" + counter + ")" + ext);
                counter++;
            }
            try (FileOutputStream fos = new FileOutputStream(out)) {
                fos.write(bytes);
                fos.flush();
            }
            MediaScannerConnection.scanFile(this, new String[]{out.getAbsolutePath()},
                    new String[]{safeMime}, null);
            return Uri.fromFile(out).toString();
        }
    }

    private void recordDownload(String name, long id, String uriStr, String mime, String url) {
        try {
            JSONArray old = loadJsonArray(KEY_DOWNLOADS);
            JSONArray updated = new JSONArray();
            JSONObject obj = new JSONObject();
            obj.put("name", name);
            obj.put("id", id);
            obj.put("uri", uriStr == null ? "" : uriStr);
            obj.put("mime", mime == null ? "*/*" : mime);
            obj.put("url", url == null ? "" : url);
            obj.put("time", new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date()));
            updated.put(obj);
            for (int i = 0; i < Math.min(old.length(), 49); i++) {
                updated.put(old.get(i));
            }
            prefs.edit().putString(KEY_DOWNLOADS, updated.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private boolean hasDownloadId(long id) {
        JSONArray arr = loadJsonArray(KEY_DOWNLOADS);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && o.optLong("id", -1L) == id) return true;
        }
        return false;
    }

    private void showDownloadsDialog() {
        JSONArray arr = loadJsonArray(KEY_DOWNLOADS);
        if (arr.length() == 0) {
            new AlertDialog.Builder(this)
                    .setTitle("Daftar Download")
                    .setMessage("Belum ada file yang diunduh.")
                    .setPositiveButton("Buka Folder", (d, w) -> openSystemDownloads())
                    .setNegativeButton("Tutup", null)
                    .show();
            return;
        }
        String[] labels = new String[arr.length()];
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) {
                labels[i] = "File";
            } else {
                labels[i] = o.optString("name", "File") + " (" + o.optString("time", "") + ")";
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Daftar Download (" + arr.length() + ")")
                .setItems(labels, (d, which) -> openDownloadedEntry(arr.optJSONObject(which)))
                .setPositiveButton("Buka Folder", (d, w) -> openSystemDownloads())
                .setNeutralButton("Hapus Riwayat", (d, w) -> {
                    prefs.edit().remove(KEY_DOWNLOADS).apply();
                    toast("Riwayat download dibersihkan");
                })
                .setNegativeButton("Tutup", null)
                .show();
    }

    private void openDownloadedEntry(JSONObject obj) {
        if (obj == null) return;
        long id = obj.optLong("id", -1L);
        String uriStr = obj.optString("uri", "");
        String mime = obj.optString("mime", "*/*");
        Uri fileUri = null;
        if (id > 0) {
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (dm != null) {
                fileUri = dm.getUriForDownloadedFile(id);
            }
        } else if (!uriStr.isEmpty()) {
            fileUri = Uri.parse(uriStr);
        }
        if (fileUri == null) {
            openSystemDownloads();
            return;
        }
        try {
            Intent view = new Intent(Intent.ACTION_VIEW);
            view.setDataAndType(fileUri, mime.isEmpty() ? "*/*" : mime);
            view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(view);
        } catch (Exception e) {
            openSystemDownloads();
        }
    }

    private void openSystemDownloads() {
        try {
            startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));
        } catch (Exception e) {
            toast("Buka File Manager di folder Download");
        }
    }

    private boolean needsLegacyStoragePerm() {
        return Build.VERSION.SDK_INT <= Build.VERSION_CODES.P
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE_PERM) {
            PendingDownload pd = pendingDownload;
            pendingDownload = null;
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED && pd != null) {
                if (pd.rawBytes != null) {
                    saveRawDownloadWithPermCheck(pd.fileName, pd.mimeType, pd.rawBytes, pd.url);
                } else if (pd.url != null && pd.url.startsWith("blob:") && currentTab != null) {
                    triggerBlobDownload(currentTab.webView, pd.url, pd.fileName, pd.mimeType);
                } else if (pd.url != null) {
                    enqueueSystemDownload(pd.url, pd.fileName, pd.mimeType, pd.userAgent, pd.referer);
                }
            } else if (pd != null) {
                toast("Izin penyimpanan diperlukan untuk menyimpan file");
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE_CHOOSER && fileUploadCallback != null) {
            Uri[] results = null;
            if (resultCode == RESULT_OK && data != null) {
                ClipData clip = data.getClipData();
                if (clip != null && clip.getItemCount() > 0) {
                    results = new Uri[clip.getItemCount()];
                    for (int i = 0; i < clip.getItemCount(); i++) {
                        results[i] = clip.getItemAt(i).getUri();
                    }
                } else {
                    results = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
                }
            }
            fileUploadCallback.onReceiveValue(results);
            fileUploadCallback = null;
        }
    }

    private void copyCurrentUrl() {
        if (currentTab == null || HOME_URL.equals(currentTab.url)) return;
        copyToClipboard("URL", currentTab.url);
        toast("URL disalin");
    }

    private void shareCurrentUrl() {
        if (currentTab == null || HOME_URL.equals(currentTab.url)) return;
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_TEXT, currentTab.url);
        startActivity(Intent.createChooser(share, "Bagikan URL"));
    }

    private void clearCacheAndHistory() {
        for (TabItem t : tabs) {
            t.webView.clearCache(true);
            t.webView.clearHistory();
        }
        updateToolbarState();
        toast("Cache & history dibersihkan");
    }

    private void clearAllCookies() {
        CookieManager.getInstance().removeAllCookies(value -> {
            CookieManager.getInstance().flush();
            synchronized (seenCookieUrls) {
                seenCookieUrls.clear();
            }
            synchronized (seenHosts) {
                seenHosts.clear();
            }
            prefs.edit().remove(KEY_SEEN_HOSTS).apply();
            toast("Semua cookie dihapus");
        });
    }

    private void hideFullscreenView() {
        if (customView == null) return;
        fullscreenContainer.removeView(customView);
        fullscreenContainer.setVisibility(View.GONE);
        customView = null;
        if (customViewCallback != null) {
            customViewCallback.onCustomViewHidden();
            customViewCallback = null;
        }
        updateFloatingDevBtnVisibility();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (customView != null) {
            hideFullscreenView();
            return;
        }
        if (currentTab != null && currentTab.webView.canGoBack()) {
            currentTab.webView.goBack();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
        saveSeenHosts();
    }

    @Override
    protected void onDestroy() {
        activeConsoleRefresh = null;
        activeNetworkRefresh = null;
        uiHandler.removeCallbacksAndMessages(null);
        saveSeenHosts();
        try {
            unregisterReceiver(downloadReceiver);
        } catch (Exception ignored) {
        }
        for (TabItem t : tabs) {
            t.webView.destroy();
        }
        tabs.clear();
        super.onDestroy();
    }

    private byte[] decodeDataUrl(String dataUrl) throws Exception {
        int comma = dataUrl.indexOf(',');
        if (comma < 0) throw new IllegalArgumentException("Data URL tidak valid");
        String meta = dataUrl.substring(5, comma);
        String payload = dataUrl.substring(comma + 1);
        if (meta.contains(";base64")) {
            return Base64.decode(payload, Base64.DEFAULT);
        }
        return URLDecoder.decode(payload, "UTF-8").getBytes(StandardCharsets.UTF_8);
    }

    private String resolveFileName(String url, String contentDisposition, String mimeType) {
        if (contentDisposition != null) {
            Matcher star = Pattern.compile("filename\\*=UTF-8''([^;]+)", Pattern.CASE_INSENSITIVE)
                    .matcher(contentDisposition);
            if (star.find()) {
                try {
                    return sanitizeFileName(URLDecoder.decode(star.group(1).trim(), "UTF-8"));
                } catch (Exception ignored) {
                }
            }
        }
        if (url.startsWith("data:") || url.startsWith("blob:")) {
            return "download_" + System.currentTimeMillis() + guessExt(mimeType);
        }
        return sanitizeFileName(URLUtil.guessFileName(url, contentDisposition, mimeType));
    }

    private String guessExt(String mimeType) {
        if (mimeType == null) return ".bin";
        if (mimeType.contains("json")) return ".json";
        if (mimeType.contains("text/plain")) return ".txt";
        if (mimeType.contains("pdf")) return ".pdf";
        if (mimeType.contains("png")) return ".png";
        if (mimeType.contains("jpeg")) return ".jpg";
        if (mimeType.contains("zip")) return ".zip";
        return ".bin";
    }

    private String sanitizeFileName(String name) {
        if (name == null || name.trim().isEmpty()) return "download.bin";
        return name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
    }

    private String safeHost(String url) {
        try {
            String host = Uri.parse(url).getHost();
            return host == null ? "" : host.toLowerCase(Locale.US);
        } catch (Exception e) {
            return "";
        }
    }

    private String getHostOrDefault(String url) {
        String h = safeHost(url);
        return h.isEmpty() ? "Halaman" : h;
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private String escapeHtml(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private JSONArray loadJsonArray(String key) {
        try {
            return new JSONArray(prefs.getString(key, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private void copyToClipboard(String label, String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && getCurrentFocus() != null) {
            imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
