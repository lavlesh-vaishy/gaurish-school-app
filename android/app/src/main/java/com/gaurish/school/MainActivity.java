package com.gaurish.school;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.WindowManager;
import android.webkit.*;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;

public class MainActivity extends Activity {
  static final String HOME = "https://lavlesh-vaishy.github.io/gaurish-school-app/";
  WebView web;
  ValueCallback<Uri[]> fileCb;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    // Block screenshots and screen recording
    getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
    web = new WebView(this);
    setContentView(web);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setDatabaseEnabled(true);
    s.setMediaPlaybackRequiresUserGesture(false);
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
  @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); web.saveState(b); }
  @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
