package cc.eu.zhfl.time;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {
    public static final String HOME_URL = "https://zhfl.eu.cc";
    public static final String VERSION_URL =
            "https://raw.githubusercontent.com/xiaoddong/world-clock/main/android/version.json";
    public static final String APK_URL =
            "https://zhfl.eu.cc/world-clock.apk";
    private WebView webView;
    private long pendingDownloadId = -1;

    private final BroadcastReceiver downloadReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
            if (id != pendingDownloadId) {
                return;
            }
            pendingDownloadId = -1;
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            // Only install when the download really succeeded; a failed or
            // truncated download must never reach the package installer.
            DownloadManager.Query query = new DownloadManager.Query();
            query.setFilterById(id);
            android.database.Cursor cursor = null;
            int status = DownloadManager.STATUS_FAILED;
            try {
                cursor = dm.query(query);
                if (cursor != null && cursor.moveToFirst()) {
                    status = cursor.getInt(cursor.getColumnIndex(
                            DownloadManager.COLUMN_STATUS));
                }
            } catch (Exception ignored) {
            } finally {
                if (cursor != null) {
                    cursor.close();
                }
            }
            if (status != DownloadManager.STATUS_SUCCESSFUL) {
                Toast.makeText(MainActivity.this, "下载失败，请检查网络后重试",
                        Toast.LENGTH_LONG).show();
                return;
            }
            Uri uri = dm.getUriForDownloadedFile(id);
            if (uri == null) {
                Toast.makeText(MainActivity.this, "下载失败，请重试", Toast.LENGTH_LONG).show();
                return;
            }
            Intent install = new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(uri, "application/vnd.android.package-archive");
            install.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                startActivity(install);
            } catch (Exception e) {
                Toast.makeText(MainActivity.this, "无法打开安装包", Toast.LENGTH_LONG).show();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        try {
            IntentFilter filter =
                    new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(downloadReceiver, filter,
                        Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(downloadReceiver, filter);
            }
        } catch (Exception ignored) {
            // Receiver registration must never kill startup; without it the
            // update download simply won't auto-prompt install.
        }
        webView = findViewById(R.id.webview);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            s.setUserAgentString(s.getUserAgentString() + " WorldClockApp/" + pi.versionName);
        } catch (Exception ignored) {
        }
        webView.addJavascriptInterface(new WebAppInterface(), "WorldClockApp");
        webView.setWebViewClient(new WebViewClient());
        if (savedInstanceState == null) {
            webView.loadUrl(HOME_URL);
        }
    }

    @Override
    protected void onDestroy() {
        try {
            unregisterReceiver(downloadReceiver);
        } catch (Exception ignored) {
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    private int currentVersionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    private String currentVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    private void startDownload() {
        if (!getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(this)
                    .setTitle("需要开启安装权限")
                    .setMessage("请在设置中允许本应用安装未知应用，然后再检查更新。")
                    .setPositiveButton("去设置", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            Intent intent = new Intent(
                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:" + getPackageName()));
                            startActivity(intent);
                        }
                    })
                    .setNegativeButton("取消", null)
                    .show();
            return;
        }
        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(APK_URL));
        request.setTitle("世界时钟更新");
        request.setDescription("正在下载新版本安装包");
        request.setMimeType("application/vnd.android.package-archive");
        request.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        request.setDestinationInExternalFilesDir(
                this, Environment.DIRECTORY_DOWNLOADS, "world-clock-update.apk");
        DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        pendingDownloadId = dm.enqueue(request);
        Toast.makeText(this, "开始下载新版本，下载完成后会自动提示安装", Toast.LENGTH_LONG).show();
    }

    private void checkForUpdateInternal() {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(VERSION_URL).openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.connect();
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new Exception("HTTP " + conn.getResponseCode());
            }
            InputStream in = conn.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            JSONObject json = new JSONObject(sb.toString());
            final int latestCode = json.optInt("versionCode", 0);
            final String latestName = json.optString("versionName", "");
            final String notes = json.optString("notes", "");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (latestCode <= 0) {
                        Toast.makeText(MainActivity.this,
                                "检查更新失败，请检查网络后重试", Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (latestCode > currentVersionCode()) {
                        String message = "发现新版本 v" + latestName
                                + "（当前 v" + currentVersionName() + "）"
                                + (notes.length() > 0 ? "\n\n" + notes : "")
                                + "\n\n是否现在更新？";
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("发现新版本")
                                .setMessage(message)
                                .setPositiveButton("更新", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        startDownload();
                                    }
                                })
                                .setNegativeButton("不更新", null)
                                .show();
                    } else {
                        Toast.makeText(MainActivity.this,
                                "当前已是最新版本 v" + currentVersionName(),
                                Toast.LENGTH_LONG).show();
                    }
                }
            });
        } catch (final Exception e) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(MainActivity.this,
                            "检查更新失败，请检查网络后重试", Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private class WebAppInterface {
        @JavascriptInterface
        public void checkForUpdate() {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    checkForUpdateInternal();
                }
            }).start();
        }
    }
}
