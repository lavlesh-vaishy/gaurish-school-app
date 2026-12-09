package com.gaurish.school;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.WindowManager;
import android.view.WindowInsets;
import android.graphics.Insets;
import android.window.OnBackInvokedDispatcher;
import android.webkit.*;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import com.google.firebase.messaging.FirebaseMessaging;

public class MainActivity extends Activity {
  static final String HOME = "https://lavlesh-vaishy.github.io/gaurish-school-app/";
  WebView web;
  ValueCallback<Uri[]> fileCb;
  PermissionRequest pendingReq;
  String geoOrigin;
  GeolocationPermissions.Callback geoCb;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    // Block screenshots and screen recording
    getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
    web = new WebView(this);
    setContentView(web);
    // Android 15+ draws edge-to-edge: keep the page clear of status/navigation bars and keyboard
    if (Build.VERSION.SDK_INT >= 30) {
      web.setOnApplyWindowInsetsListener((v, ins) -> {
        Insets i = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime() | WindowInsets.Type.displayCutout());
        v.setPadding(i.left, i.top, i.right, i.bottom);
        return ins;
      });
    }
    if (Build.VERSION.SDK_INT >= 33) {
      getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> { if (web.canGoBack()) web.goBack(); else finish(); });
    }
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setDatabaseEnabled(true);
    s.setMediaPlaybackRequiresUserGesture(false);
    s.setGeolocationEnabled(true);
    s.setUserAgentString(s.getUserAgentString() + " GaurishApp");
    web.setLongClickable(false);
    web.setOnLongClickListener(v -> true);
    web.addJavascriptInterface(new Bridge(), "AndroidApp");
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        Uri u = r.getUrl();
        if (u.toString().startsWith(HOME) || u.getHost() != null && u.getHost().endsWith("firebaseapp.com")) return false;
        try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) {}
        return true;
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public void onPermissionRequest(final PermissionRequest req) {
        runOnUiThread(() -> {
          if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            pendingReq = req; requestPermissions(new String[]{Manifest.permission.CAMERA}, 11);
          } else req.grant(req.getResources());
        });
      }
      @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback cb) {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
          geoOrigin = origin; geoCb = cb; requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 12);
        } else cb.invoke(origin, true, false);
      }
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (fileCb != null) fileCb.onReceiveValue(null);
        fileCb = cb;
        try { startActivityForResult(p.createIntent(), 7); } catch (Exception e) { fileCb = null; return false; }
        return true;
      }
    });
    web.setDownloadListener((url, ua, cd, mime, len) -> {
      if (url.startsWith("blob:")) {
        web.evaluateJavascript("(async()=>{const b=await (await fetch('" + url + "')).blob();const r=new FileReader();r.onload=()=>AndroidApp.save(r.result," + "'" + (mime == null ? "application/pdf" : mime) + "');r.readAsDataURL(b)})()", null);
      } else if (url.startsWith("data:")) {
        new Bridge().save(url, mime);
      } else {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception e) {}
      }
    });
    if (b != null) web.restoreState(b); else web.loadUrl(HOME);
    makeChannel(this);
    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
      requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 13);
    try { FirebaseMessaging.getInstance().subscribeToTopic("all"); } catch (Exception e) {}
  }

  static void makeChannel(Context c) {
    if (Build.VERSION.SDK_INT >= 26) {
      NotificationChannel ch = new NotificationChannel("notices", "School Notices", NotificationManager.IMPORTANCE_HIGH);
      ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(ch);
    }
  }

  class Bridge {
    @JavascriptInterface public void save(String dataUrl, String mime) {
      try {
        String b64 = dataUrl.substring(dataUrl.indexOf(',') + 1);
        String ext = mime != null && mime.contains("pdf") ? ".pdf" : mime != null && mime.contains("png") ? ".png" : ".jpg";
        File f = new File(getCacheDir(), "gaurish-" + System.currentTimeMillis() + ext);
        FileOutputStream o = new FileOutputStream(f); o.write(Base64.decode(b64, Base64.DEFAULT)); o.close();
        Uri u = FileProvider.getUriForFile(MainActivity.this, "com.gaurish.school.files", f);
        Intent i = new Intent(Intent.ACTION_VIEW); i.setDataAndType(u, ext.equals(".pdf") ? "application/pdf" : "image/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        runOnUiThread(() -> { try { startActivity(Intent.createChooser(i, "Open / Save")); } catch (Exception e) { Toast.makeText(MainActivity.this, "No app to open file", Toast.LENGTH_SHORT).show(); } });
      } catch (Exception e) {
        runOnUiThread(() -> Toast.makeText(MainActivity.this, "Download failed", Toast.LENGTH_SHORT).show());
      }
    }
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req == 7 && fileCb != null) { fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data)); fileCb = null; }
    else super.onActivityResult(req, res, data);
  }
  @Override public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
    boolean ok = res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED;
    if (req == 11 && pendingReq != null) { if (ok) pendingReq.grant(pendingReq.getResources()); else pendingReq.deny(); pendingReq = null; }
    if (req == 12 && geoCb != null) { geoCb.invoke(geoOrigin, ok, false); geoCb = null; }
  }
  @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); web.saveState(b); }
  @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
