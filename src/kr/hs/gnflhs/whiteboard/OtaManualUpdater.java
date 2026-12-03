package kr.hs.gnflhs.whiteboard;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.Dialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * GNFL NOTE - OTA 핫패치 내부 수동 업데이트 다이얼로그
 *
 * Base APK의 UpdateBootstrap 버전에 관계없이(v2.0.0 구형 베이스 APK 포함)
 * '메뉴 → 업데이트' 클릭 시 NoSuchMethodError 없이 안전하게 동작합니다.
 */
public class OtaManualUpdater {
    private static final String TAG = "OtaManualUpdater";
    private static final String OTA_DIR_NAME = "gnfl_ota";
    private static final String ACTIVE_META_NAME = "active_patch.json";
    private static final String VERSION_JSON_URL =
            "https://raw.githubusercontent.com/devoursky-dot/gnflnote/main/ota/version.json";

    public static void showManualUpdateDialog(final Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        final Handler ui = new Handler(Looper.getMainLooper());
        ui.post(new Runnable() {
            @Override
            public void run() {
                try {
                    final int activeVer = UpdateBootstrap.getActivePatchVersion();
                    final String activeName = UpdateBootstrap.getActivePatchName();
                    final String activeDate = readActiveBuildDate(activity.getApplicationContext());
                    final String dateSuffix = activeDate.isEmpty() ? "" : ("  (" + activeDate + ")");

                    final Dialog dlg = new Dialog(activity);
                    dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
                    dlg.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(activity);
                    card.setOrientation(LinearLayout.VERTICAL);
                    card.setPadding(dp(activity, 22), dp(activity, 20), dp(activity, 22), dp(activity, 18));
                    GradientDrawable bg = new GradientDrawable();
                    bg.setColor(Color.WHITE);
                    bg.setCornerRadius(dp(activity, 14));
                    bg.setStroke(dp(activity, 1), Color.parseColor("#E2E8F0"));
                    card.setBackground(bg);

                    TextView title = new TextView(activity);
                    title.setText("🔄 GNFLNOTE 업데이트");
                    title.setTextColor(Color.parseColor("#0F172A"));
                    title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
                    title.setTypeface(Typeface.DEFAULT_BOLD);
                    card.addView(title);

                    TextView curInfo = new TextView(activity);
                    curInfo.setText("현재 버전: v" + activeName + dateSuffix);
                    curInfo.setTextColor(Color.parseColor("#334155"));
                    curInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                    curInfo.setTypeface(Typeface.DEFAULT_BOLD);
                    LinearLayout.LayoutParams curLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    curLp.topMargin = dp(activity, 12);
                    card.addView(curInfo, curLp);

                    final TextView statusTxt = new TextView(activity);
                    statusTxt.setText("GitHub에서 최신 배포본을 확인하는 중...");
                    statusTxt.setTextColor(Color.parseColor("#64748B"));
                    statusTxt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                    statusTxt.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                    GradientDrawable stBg = new GradientDrawable();
                    stBg.setColor(Color.parseColor("#F8FAFC"));
                    stBg.setCornerRadius(dp(activity, 8));
                    stBg.setStroke(dp(activity, 1), Color.parseColor("#E2E8F0"));
                    statusTxt.setBackground(stBg);
                    LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    stLp.topMargin = dp(activity, 10);
                    stLp.bottomMargin = dp(activity, 16);
                    card.addView(statusTxt, stLp);

                    LinearLayout btnRow = new LinearLayout(activity);
                    btnRow.setOrientation(LinearLayout.HORIZONTAL);
                    btnRow.setGravity(Gravity.END);

                    final TextView btnClose = new TextView(activity);
                    btnClose.setText("닫기");
                    btnClose.setTextColor(Color.parseColor("#475569"));
                    btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                    btnClose.setGravity(Gravity.CENTER);
                    btnClose.setPadding(dp(activity, 18), dp(activity, 10), dp(activity, 18), dp(activity, 10));
                    GradientDrawable closeBg = new GradientDrawable();
                    closeBg.setColor(Color.parseColor("#F1F5F9"));
                    closeBg.setCornerRadius(dp(activity, 8));
                    btnClose.setBackground(closeBg);
                    btnClose.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            dlg.dismiss();
                        }
                    });
                    btnRow.addView(btnClose);

                    final TextView btnUpdate = new TextView(activity);
                    btnUpdate.setText("지금 업데이트 및 재시작");
                    btnUpdate.setTextColor(Color.WHITE);
                    btnUpdate.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                    btnUpdate.setTypeface(Typeface.DEFAULT_BOLD);
                    btnUpdate.setGravity(Gravity.CENTER);
                    btnUpdate.setPadding(dp(activity, 18), dp(activity, 10), dp(activity, 18), dp(activity, 10));
                    GradientDrawable updBg = new GradientDrawable();
                    updBg.setColor(Color.parseColor("#00B589"));
                    updBg.setCornerRadius(dp(activity, 8));
                    btnUpdate.setBackground(updBg);
                    btnUpdate.setVisibility(View.GONE);
                    LinearLayout.LayoutParams updLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    updLp.leftMargin = dp(activity, 10);
                    btnRow.addView(btnUpdate, updLp);

                    card.addView(btnRow, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                    dlg.setContentView(card, new ViewGroup.LayoutParams(dp(activity, 370), ViewGroup.LayoutParams.WRAP_CONTENT));
                    if (dlg.getWindow() != null) {
                        dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                    }
                    dlg.show();

                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                byte[] metaBytes = httpGetBytes(VERSION_JSON_URL + "?t=" + System.currentTimeMillis(), 8000);
                                if (metaBytes == null || metaBytes.length == 0) {
                                    ui.post(new Runnable() {
                                        @Override
                                        public void run() {
                                            statusTxt.setText("⚠️ GitHub 서버에 연결할 수 없습니다.\n인터넷 연결 상태를 확인해 주세요.");
                                        }
                                    });
                                    return;
                                }
                                final JSONObject remote = new JSONObject(new String(metaBytes, StandardCharsets.UTF_8));
                                final int remoteVer = remote.optInt("patchVersion", 0);
                                final String remoteName = remote.optString("patchName", String.valueOf(remoteVer));
                                final String remoteDate = remote.optString("buildDate", "-");
                                final int minBase = remote.optInt("minBaseVersionCode", 0);
                                final String notes = remote.optString("releaseNotes", "");
                                final int sizeKb = Math.max(1, remote.optInt("sizeBytes", 0) / 1024);

                                ui.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (remoteVer <= activeVer) {
                                            statusTxt.setText("✅ 이미 최신 버전입니다.\n최신 배포본: v" + remoteName + " (" + remoteDate + ")");
                                            statusTxt.setTextColor(Color.parseColor("#065F46"));
                                        } else if (minBase > UpdateBootstrap.BASE_VERSION_CODE) {
                                            statusTxt.setText("📦 새 앱 설치 파일(APK)이 필요합니다.\n최신: v" + remoteName + " (" + remoteDate + ")");
                                        } else {
                                            String info = "🆕 새 업데이트: v" + remoteName + " (" + remoteDate + ") · " + sizeKb + " KB";
                                            if (!notes.isEmpty()) info += "\n• " + notes;
                                            statusTxt.setText(info);
                                            statusTxt.setTextColor(Color.parseColor("#0F172A"));
                                            btnUpdate.setVisibility(View.VISIBLE);
                                            btnUpdate.setOnClickListener(new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    btnUpdate.setEnabled(false);
                                                    btnUpdate.setText("다운로드 중...");
                                                    statusTxt.setText("⬇️ v" + remoteName + " (" + sizeKb + " KB) 다운로드 및 검증 중...");
                                                    new Thread(new Runnable() {
                                                        @Override
                                                        public void run() {
                                                            final boolean ok = downloadAndInstallPatch(activity.getApplicationContext(), remote);
                                                            ui.post(new Runnable() {
                                                                @Override
                                                                public void run() {
                                                                    if (ok) {
                                                                        statusTxt.setText("✅ 다운로드 완료! 앱을 자동으로 재시작합니다...");
                                                                        try { dlg.dismiss(); } catch (Throwable ignored) {}
                                                                        restartAppCleanly(activity);
                                                                    } else {
                                                                        btnUpdate.setEnabled(true);
                                                                        btnUpdate.setText("다시 시도");
                                                                        statusTxt.setText("⚠️ 다운로드 또는 무결성 검증에 실패했습니다.");
                                                                    }
                                                                }
                                                            });
                                                        }
                                                    }, "GnflManualOtaDownload").start();
                                                }
                                            });
                                        }
                                    }
                                });
                            } catch (final Throwable t) {
                                ui.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        statusTxt.setText("⚠️ 업데이트 확인 오류: " + t.getMessage());
                                    }
                                });
                            }
                        }
                    }, "GnflManualOtaCheck").start();
                } catch (Throwable t) {
                    Log.e(TAG, "showManualUpdateDialog failed", t);
                }
            }
        });
    }

    private static String readActiveBuildDate(Context appCtx) {
        try {
            File metaFile = new File(new File(appCtx.getFilesDir(), OTA_DIR_NAME), ACTIVE_META_NAME);
            if (!metaFile.exists()) return "";
            JSONObject meta = new JSONObject(readTextFile(metaFile));
            return meta.optString("buildDate", "");
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static boolean downloadAndInstallPatch(Context appCtx, JSONObject remote) {
        try {
            int remoteVer = remote.optInt("patchVersion", 0);
            String remoteName = remote.optString("patchName", String.valueOf(remoteVer));
            String remoteDate = remote.optString("buildDate", "");
            int minBase = remote.optInt("minBaseVersionCode", 0);
            String dexUrl = remote.optString("dexUrl", "");
            String expectedSha = remote.optString("sha256", "");
            if (dexUrl.isEmpty() || expectedSha.isEmpty()) return false;

            byte[] dexBytes = httpGetBytes(dexUrl + "?t=" + System.currentTimeMillis(), 15000);
            if (dexBytes == null || dexBytes.length < 1024) return false;

            File otaDir = new File(appCtx.getFilesDir(), OTA_DIR_NAME);
            if (!otaDir.exists()) otaDir.mkdirs();

            File tmpFile = new File(otaDir, "tmp_patch_" + remoteVer + ".dex");
            FileOutputStream fos = new FileOutputStream(tmpFile);
            try {
                fos.write(dexBytes);
                fos.flush();
            } finally {
                try { fos.close(); } catch (Throwable ignored) {}
            }

            String actualSha = computeSha256(tmpFile);
            if (!expectedSha.equalsIgnoreCase(actualSha)) {
                Log.e(TAG, "SHA-256 mismatch: expected=" + expectedSha + " actual=" + actualSha);
                tmpFile.delete();
                return false;
            }

            String finalDexName = "gnfl_patch_" + remoteVer + ".dex";
            File finalDex = new File(otaDir, finalDexName);
            if (finalDex.exists()) {
                finalDex.setWritable(true);
                finalDex.delete();
            }
            if (!tmpFile.renameTo(finalDex)) {
                tmpFile.delete();
                return false;
            }
            finalDex.setReadOnly();

            JSONObject activeMeta = new JSONObject();
            activeMeta.put("patchVersion", remoteVer);
            activeMeta.put("patchName", remoteName);
            activeMeta.put("buildDate", remoteDate);
            activeMeta.put("minBaseVersionCode", minBase);
            activeMeta.put("dexFile", finalDexName);
            activeMeta.put("sha256", actualSha);
            activeMeta.put("justUpdated", false);
            writeTextFile(new File(otaDir, ACTIVE_META_NAME), activeMeta.toString());

            File[] files = otaDir.listFiles();
            if (files != null) {
                for (File f : files) {
                    String n = f.getName();
                    if (n.startsWith("gnfl_patch_") && n.endsWith(".dex") && !n.equals(finalDexName)) {
                        f.setWritable(true);
                        f.delete();
                    }
                }
            }
            Log.i(TAG, "Manual OTA downloaded & verified: v" + remoteName + " (" + dexBytes.length + " bytes)");
            return true;
        } catch (Throwable t) {
            Log.e(TAG, "downloadAndInstallPatch failed", t);
            return false;
        }
    }

    private static void restartAppCleanly(final Activity activity) {
        try {
            Context appCtx = activity.getApplicationContext();
            Intent launch = new Intent(appCtx, activity.getClass());
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            int flags = PendingIntent.FLAG_CANCEL_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getActivity(appCtx, 0x7A01, launch, flags);
            AlarmManager am = (AlarmManager) appCtx.getSystemService(Context.ALARM_SERVICE);
            if (am != null) {
                am.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 450L, pi);
            }
            try { activity.finishAffinity(); } catch (Throwable ignored) { activity.finish(); }
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    android.os.Process.killProcess(android.os.Process.myPid());
                    System.exit(0);
                }
            }, 120L);
        } catch (Throwable t) {
            Log.e(TAG, "restartAppCleanly failed", t);
        }
    }

    private static byte[] httpGetBytes(String urlStr, int timeoutMs) {
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setRequestMethod("GET");
            conn.setUseCaches(false);
            conn.setRequestProperty("Cache-Control", "no-cache");
            conn.setRequestProperty("User-Agent", "GNFLNOTE-OTA/2.0");
            int code = conn.getResponseCode();
            if (code != 200) return null;
            in = conn.getInputStream();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                baos.write(buf, 0, n);
            }
            return baos.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
            try { if (conn != null) conn.disconnect(); } catch (Throwable ignored) {}
        }
    }

    private static String computeSha256(File file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        FileInputStream fis = new FileInputStream(file);
        try {
            byte[] buf = new byte[8192];
            int n;
            while ((n = fis.read(buf)) != -1) {
                md.update(buf, 0, n);
            }
        } finally {
            try { fis.close(); } catch (Throwable ignored) {}
        }
        byte[] digest = md.digest();
        StringBuilder sb = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            sb.append(String.format("%02x", b & 0xFF));
        }
        return sb.toString();
    }

    private static String readTextFile(File f) throws Exception {
        FileInputStream fis = new FileInputStream(f);
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[2048];
            int n;
            while ((n = fis.read(buf)) != -1) {
                baos.write(buf, 0, n);
            }
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            try { fis.close(); } catch (Throwable ignored) {}
        }
    }

    private static void writeTextFile(File f, String text) throws Exception {
        FileOutputStream fos = new FileOutputStream(f);
        try {
            fos.write(text.getBytes(StandardCharsets.UTF_8));
            fos.flush();
        } finally {
            try { fos.close(); } catch (Throwable ignored) {}
        }
    }

    private static int dp(Context ctx, int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.getResources().getDisplayMetrics());
    }
}
