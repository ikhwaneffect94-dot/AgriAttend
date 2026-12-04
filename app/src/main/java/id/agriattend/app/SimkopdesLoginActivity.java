package id.agriattend.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** SIMKOPDES manager portal. Remote pages never receive AgriAttend's AndroidBridge. */
public class SimkopdesLoginActivity extends Activity {
    public static final String EXTRA_START_TAB = "simkopdes_start_tab";
    public static final String EXTRA_OPEN_BACKDATE = "simkopdes_open_backdate";
    public static final String TAB_LOGIN = "login";
    public static final String TAB_ATTENDANCE = "attendance";
    private static final String LOGIN_URL = "https://simkopdes.go.id/masuk";
    private static final String ATTENDANCE_URL = "https://simkopdes.go.id/pendamping/program-pendamping/absensi";
    private static final String OFFICIAL_HOST = "simkopdes.go.id";
    private WebView webView;
    private TextView loginTab;
    private TextView attendanceTab;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(247, 250, 248));
        setContentView(root);
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(16), dp(12), dp(16), dp(10));
        header.setBackgroundColor(Color.WHITE);
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));
        TextView title = new TextView(this);
        title.setText("SIMKOPDES · Manajer KDKMP");
        title.setTextColor(Color.rgb(16, 42, 36));
        title.setTextSize(17);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText("Login dan presensi resmi · Bukti offline & backdate");
        subtitle.setTextColor(Color.rgb(105, 122, 112));
        subtitle.setTextSize(11);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(3);
        header.addView(subtitle, subtitleParams);
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(dp(10), dp(8), dp(10), dp(8));
        tabs.setBackgroundColor(Color.WHITE);
        root.addView(tabs, new LinearLayout.LayoutParams(-1, -2));
        loginTab = makeTab("MASUK", true);
        attendanceTab = makeTab("ABSEN", false);
        TextView backdateTab = makeTab("BUKTI / BACKDATE", false);
        tabs.addView(loginTab, tabParams());
        tabs.addView(attendanceTab, tabParams());
        tabs.addView(backdateTab, tabParams());
        View separator = new View(this);
        separator.setBackgroundColor(Color.rgb(230, 237, 232));
        root.addView(separator, new LinearLayout.LayoutParams(-1, dp(1)));
        webView = new WebView(this);
        root.addView(webView, new LinearLayout.LayoutParams(-1, 0, 1f));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            cm.setAcceptThirdPartyCookies(webView, true);
        }
        // No JavascriptInterface is exposed to the SIMKOPDES website.
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return routeNavigation(request.getUrl());
            }
            @SuppressWarnings("deprecation")
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return routeNavigation(Uri.parse(url));
            }
        });
        loginTab.setOnClickListener(v -> loadTab(TAB_LOGIN));
        attendanceTab.setOnClickListener(v -> loadTab(TAB_ATTENDANCE));
        backdateTab.setOnClickListener(v -> returnToBackdate());
        String startTab = getIntent().getStringExtra(EXTRA_START_TAB);
        loadTab(TAB_ATTENDANCE.equals(startTab) ? TAB_ATTENDANCE : TAB_LOGIN);
    }
    private TextView makeTab(String label, boolean selected) {
        TextView tab = new TextView(this);
        tab.setText(label);
        tab.setTextSize(10);
        tab.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        tab.setGravity(Gravity.CENTER);
        tab.setPadding(dp(7), dp(12), dp(7), dp(12));
        styleTab(tab, selected);
        return tab;
    }
    private LinearLayout.LayoutParams tabParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMargins(dp(4), 0, dp(4), 0);
        return p;
    }
    private void styleTab(TextView tab, boolean selected) {
        tab.setTextColor(selected ? Color.WHITE : Color.rgb(47, 86, 65));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(selected ? Color.rgb(24, 113, 73) : Color.rgb(239, 246, 241));
        bg.setCornerRadius(dp(9));
        tab.setBackground(bg);
    }
    private void selectTab(boolean attendance) {
        styleTab(loginTab, !attendance);
        styleTab(attendanceTab, attendance);
    }
    private void loadTab(String tab) {
        if (webView == null) return;
        if (TAB_ATTENDANCE.equals(tab)) {
            selectTab(true);
            webView.loadUrl(ATTENDANCE_URL);
        } else {
            selectTab(false);
            webView.loadUrl(LOGIN_URL);
        }
    }
    private void returnToBackdate() {
        CookieManager.getInstance().flush();
        Intent result = new Intent();
        result.putExtra(EXTRA_OPEN_BACKDATE, true);
        setResult(RESULT_OK, result);
        finish();
    }
    private boolean routeNavigation(Uri uri) {
        String scheme = uri.getScheme() == null ? "" : uri.getScheme();
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
        boolean official = OFFICIAL_HOST.equals(host) || host.endsWith("." + OFFICIAL_HOST);
        if ("https".equalsIgnoreCase(scheme) && official) return false;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Tautan tidak dapat dibuka.", Toast.LENGTH_SHORT).show();
        }
        return true;
    }
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else finish();
    }
    @Override
    protected void onPause() {
        CookieManager.getInstance().flush();
        super.onPause();
    }
    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
