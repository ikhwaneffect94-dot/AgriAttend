package id.agriattend.app;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.MediaStore;
import android.os.Build;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.GeolocationPermissions;
import android.webkit.MimeTypeMap;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.ValueCallback;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.util.LinkedHashSet;

/** SIMKOPDES manager portal. Remote pages never receive AgriAttend's AndroidBridge. */
public class SimkopdesLoginActivity extends Activity {
    public static final String EXTRA_START_TAB = "simkopdes_start_tab";
    public static final String EXTRA_OPEN_BACKDATE = "simkopdes_open_backdate";
    public static final String TAB_LOGIN = "login";
    public static final String TAB_ATTENDANCE = "attendance";
    private static final String LOGIN_URL = "https://simkopdes.go.id/masuk";
    private static final String ATTENDANCE_URL = "https://simkopdes.go.id/pendamping/program-pendamping/absensi";
    private static final String OFFICIAL_HOST = "simkopdes.go.id";
    private static final int REQUEST_LOCATION = 5201;
    private static final int REQUEST_CAMERA = 5202;
    private static final int REQUEST_FILE = 5203;
    private WebView webView;
    private TextView loginTab;
    private TextView attendanceTab;
    private GeolocationPermissions.Callback pendingGeoCallback;
    private String pendingGeoOrigin;
    private ValueCallback<Uri[]> fileChooserCallback;
    private Uri pendingCameraUri;
    private File pendingCameraFile;
    private PermissionRequest pendingCameraPermissionRequest;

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
        cleanupOldCameraFiles();
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setGeolocationEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            cm.setAcceptThirdPartyCookies(webView, true);
        }
        // No JavascriptInterface is exposed to the SIMKOPDES website.
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                if (!isOfficialOrigin(origin)) { callback.invoke(origin, false, false); return; }
                if (hasLocationPermission()) { callback.invoke(origin, true, false); return; }
                if (pendingGeoCallback != null) pendingGeoCallback.invoke(pendingGeoOrigin, false, false);
                pendingGeoOrigin = origin; pendingGeoCallback = callback;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                    requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQUEST_LOCATION);
                else resolvePendingGeoPermission(true);
            }
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileChooserCallback != null) fileChooserCallback.onReceiveValue(null);
                discardPendingCameraCapture(); fileChooserCallback = callback;
                Intent picker = createContentPickerIntent(params);
                Intent chooser = Intent.createChooser(picker, acceptsImageFiles(params) ? "Ambil foto atau pilih dari galeri" : "Pilih lampiran");
                if (acceptsImageFiles(params)) {
                    Intent camera = createCameraCaptureIntent();
                    if (camera != null) chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{camera});
                }
                try { startActivityForResult(chooser, REQUEST_FILE); }
                catch (Exception e) {
                    fileChooserCallback = null; discardPendingCameraCapture();
                    Toast.makeText(SimkopdesLoginActivity.this, "Tidak dapat membuka kamera/galeri: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    return false;
                }
                return true;
            }
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                if (request == null || !isOfficialOrigin(request.getOrigin().toString()) || !requestsVideoCapture(request)) {
                    if (request != null) request.deny();
                    return;
                }
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    request.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE}); return;
                }
                if (pendingCameraPermissionRequest != null) pendingCameraPermissionRequest.deny();
                pendingCameraPermissionRequest = request;
                requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA);
            }
            @Override public void onPermissionRequestCanceled(PermissionRequest request) {
                if (pendingCameraPermissionRequest == request) pendingCameraPermissionRequest = null;
            }
        });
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
    private Intent createContentPickerIntent(WebChromeClient.FileChooserParams params) {
        Intent picker = new Intent(Intent.ACTION_GET_CONTENT); picker.addCategory(Intent.CATEGORY_OPENABLE);
        String[] types = acceptedMimeTypes(params);
        if (types.length == 1) picker.setType(types[0]);
        else { picker.setType("*/*"); picker.putExtra(Intent.EXTRA_MIME_TYPES, types); }
        if (params != null && params.getMode() == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) picker.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        return picker;
    }
    private String[] acceptedMimeTypes(WebChromeClient.FileChooserParams params) {
        LinkedHashSet<String> types = new LinkedHashSet<>();
        if (params != null && params.getAcceptTypes() != null) for (String raw : params.getAcceptTypes()) {
            if (raw == null) continue;
            String value = raw.trim().toLowerCase(); if (value.isEmpty()) continue;
            if (value.startsWith(".")) { String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(value.substring(1)); if (mime != null) types.add(mime); }
            else if (value.contains("/")) types.add(value);
        }
        if (types.isEmpty()) types.add("*/*"); return types.toArray(new String[0]);
    }
    private boolean acceptsImageFiles(WebChromeClient.FileChooserParams params) {
        for (String type : acceptedMimeTypes(params)) if ("*/*".equals(type) || type.startsWith("image/")) return true;
        return false;
    }
    private Intent createCameraCaptureIntent() {
        Intent camera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE); if (camera.resolveActivity(getPackageManager()) == null) return null;
        try {
            File dir = new File(getCacheDir(), "simkopdes-camera");
            if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("Folder kamera sementara tidak dapat dibuat.");
            pendingCameraFile = new File(dir, "simkopdes_" + System.currentTimeMillis() + ".jpg");
            if (!pendingCameraFile.createNewFile()) throw new IllegalStateException("File foto sementara tidak dapat dibuat.");
            pendingCameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", pendingCameraFile);
            camera.putExtra(MediaStore.EXTRA_OUTPUT, pendingCameraUri);
            camera.setClipData(ClipData.newUri(getContentResolver(), "Foto SIMKOPDES", pendingCameraUri));
            camera.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            return camera;
        } catch (Exception e) { discardPendingCameraCapture(); Toast.makeText(this, "Kamera tidak dapat disiapkan: " + e.getMessage(), Toast.LENGTH_LONG).show(); return null; }
    }
    private void discardPendingCameraCapture() {
        if (pendingCameraFile != null && pendingCameraFile.exists()) pendingCameraFile.delete();
        pendingCameraFile=null; pendingCameraUri=null;
    }
    private void cleanupOldCameraFiles() {
        File dir=new File(getCacheDir(),"simkopdes-camera"); File[] old=dir.listFiles(); if(old==null)return;
        long cutoff=System.currentTimeMillis()-86400000L; for(File file:old)if(file.isFile()&&file.lastModified()<cutoff)file.delete();
    }
    private boolean requestsVideoCapture(PermissionRequest request) {
        for(String resource:request.getResources())if(PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource))return true;
        return false;
    }
    private void resolvePendingCameraPermission(boolean granted) {
        PermissionRequest request=pendingCameraPermissionRequest; pendingCameraPermissionRequest=null; if(request==null)return;
        if(granted&&isOfficialOrigin(request.getOrigin().toString())&&requestsVideoCapture(request))
            request.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
        else {request.deny();Toast.makeText(this,"Izin kamera belum diberikan untuk SIMKOPDES.",Toast.LENGTH_LONG).show();}
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data); if(requestCode!=REQUEST_FILE)return;
        Uri[] results=null; boolean cameraSelected=false;
        if(resultCode==RESULT_OK) {
            if(data!=null&&data.getClipData()!=null) {
                int count=data.getClipData().getItemCount();results=new Uri[count];
                for(int i=0;i<count;i++)results[i]=data.getClipData().getItemAt(i).getUri();
            } else if(data!=null&&data.getData()!=null)results=new Uri[]{data.getData()};
            else if(pendingCameraUri!=null&&pendingCameraFile!=null) {
                if(pendingCameraFile.length()==0&&data!=null&&data.getExtras()!=null) {
                    Object thumb=data.getExtras().get("data");
                    if(thumb instanceof Bitmap)try(FileOutputStream out=new FileOutputStream(pendingCameraFile)){((Bitmap)thumb).compress(Bitmap.CompressFormat.JPEG,92,out);out.flush();}catch(Exception ignored){}
                }
                if(pendingCameraFile.exists()&&pendingCameraFile.length()>0){results=new Uri[]{pendingCameraUri};cameraSelected=true;}
            }
        }
        if(cameraSelected){pendingCameraFile=null;pendingCameraUri=null;}else discardPendingCameraCapture();
        if(fileChooserCallback!=null){fileChooserCallback.onReceiveValue(results);fileChooserCallback=null;}
    }

    private boolean isOfficialOrigin(String origin) {
        Uri uri = Uri.parse(origin);
        String scheme = uri.getScheme() == null ? "" : uri.getScheme();
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
        return "https".equalsIgnoreCase(scheme) &&
                (OFFICIAL_HOST.equals(host) || host.endsWith("." + OFFICIAL_HOST));
    }

    private boolean hasLocationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void resolvePendingGeoPermission(boolean granted) {
        if (pendingGeoCallback == null) return;
        GeolocationPermissions.Callback callback = pendingGeoCallback;
        String origin = pendingGeoOrigin;
        pendingGeoCallback = null;
        pendingGeoOrigin = null;
        callback.invoke(origin, granted, false);
        if (!granted) {
            Toast.makeText(this, "Izin lokasi belum diberikan. Aktifkan Lokasi Tepat untuk presensi SIMKOPDES.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION) resolvePendingGeoPermission(hasLocationPermission());
        else if (requestCode == REQUEST_CAMERA) resolvePendingCameraPermission(Build.VERSION.SDK_INT < Build.VERSION_CODES.M || checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED);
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
        resolvePendingGeoPermission(false);
        if(pendingCameraPermissionRequest!=null){pendingCameraPermissionRequest.deny();pendingCameraPermissionRequest=null;}
        if(fileChooserCallback!=null){fileChooserCallback.onReceiveValue(null);fileChooserCallback=null;}
        discardPendingCameraCapture();
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
