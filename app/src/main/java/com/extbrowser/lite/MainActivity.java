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
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Message;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.Base64;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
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
    private static final String DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    private static final int MAX_SEEN_URLS = 400;
    private static final int MAX_SEEN_HOSTS = 120;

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
    private static final int MENU_DOWNLOADS = 2;
    private static final int MENU_DESKTOP = 3;
    private static final int MENU_STRIP_WV = 4;
    private static final int MENU_BOOKMARK_ADD = 5;
    private static final int MENU_BOOKMARKS = 6;
    private static final int MENU_RUN_JS = 7;
    private static final int MENU_COPY_URL = 8;
    private static final int MENU_SHARE = 9;
    private static final int MENU_CLEAR_CACHE = 10;
    private static final int MENU_CLEAR_COOKIES = 11;

    private EditText urlBar;
    private ImageButton btnReload;
    private ImageButton btnBack;
    private ImageButton btnForward;
    private ProgressBar progressBar;
    private FrameLayout webContainer;
    private FrameLayout fullscreenContainer;
    private TextView tabCountText;

    private final List<TabItem> tabs = new ArrayList<>();
    private final Set<String> seenCookieUrls = Collections.synchronizedSet(new LinkedHashSet<String>());
    private final Set<String> seenHosts = Collections.synchronizedSet(new LinkedHashSet<String>());

    private TabItem currentTab;
    private String mobileUserAgent = "";
    private boolean desktopMode = false;
    private boolean stripWv = false;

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
        loadSeenHosts();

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
                    recordCookieUrl(request.getUrl().toString(), false);
                }
                return null;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                tab.url = url;
                tab.isLoading = true;
                tab.progress = 10;
                recordCookieUrl(url, true);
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
                + "<p>WebView ringan &bull; Download &bull; UA + CF + Cookies</p>"
                + "<form action='https://www.google.com/search' method='GET'>"
                + "<input name='q' placeholder='Cari di Google...' autocomplete='off'>"
                + "<button type='submit'>Cari</button></form>"
                + "<div class='chips'>" + bmHtml + "</div>"
                + "<div class='note'>Ketuk ikon kue di bawah untuk menyalin UA, cf_clearance, dan cookie sesi.</div>"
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
        m.add(0, MENU_DOWNLOADS, 1, "Daftar Download");
        MenuItem desktopItem = m.add(0, MENU_DESKTOP, 2, "Mode Desktop");
        desktopItem.setCheckable(true);
        desktopItem.setChecked(desktopMode);
        MenuItem stripWvItem = m.add(0, MENU_STRIP_WV, 3, "Hapus \"; wv\" dari UA");
        stripWvItem.setCheckable(true);
        stripWvItem.setChecked(stripWv);
        m.add(0, MENU_BOOKMARK_ADD, 4, "Bookmark halaman ini");
        m.add(0, MENU_BOOKMARKS, 5, "Daftar Bookmark");
        m.add(0, MENU_RUN_JS, 6, "Jalankan JS (UserScript)");
        m.add(0, MENU_COPY_URL, 7, "Salin URL");
        m.add(0, MENU_SHARE, 8, "Bagikan URL");
        m.add(0, MENU_CLEAR_CACHE, 9, "Bersihkan Cache & History");
        m.add(0, MENU_CLEAR_COOKIES, 10, "Hapus Semua Cookie");

        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case MENU_COOKIES:
                    showCookiesDialog();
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

        // Tambah parent path URL aktif (menangkap cookie Path=/api, /auth, dsb.)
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

        // 0=Lengkap, 1=Ringkas, 2=Header, 3=JSON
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

        btnLengkap.setOnClickListener(v -> {
            mode[0] = 0;
            refreshUi.run();
        });
        btnRingkas.setOnClickListener(v -> {
            mode[0] = 1;
            refreshUi.run();
        });
        btnHeader.setOnClickListener(v -> {
            mode[0] = 2;
            refreshUi.run();
        });
        btnJson.setOnClickListener(v -> {
            mode[0] = 3;
            refreshUi.run();
        });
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
