# GNFLPDF (v1.0.4) — 전체 소스코드 전문 (Complete Source Code)

> 마스터 매뉴얼: [AI_DEVELOPER_MANUAL.md](../AI_DEVELOPER_MANUAL.md) | 패키지명: `kr.hs.gnflhs.gnflpdf`

## 목차 (File Inventory)

- `AndroidManifest.xml` (51 lines)
- `build.ps1` (81 lines)
- `publish_ota.ps1` (80 lines)
- `ota/version.json` (9 lines)
- `res/drawable/ic_fit_page.xml` (19 lines)
- `res/drawable/ic_fit_width.xml` (13 lines)
- `res/drawable/ic_lasso_tool.xml` (22 lines)
- `src/com/seewo/easinote/accelerator/base/CvtRenderNativeInterface.java` (75 lines)
- `src/kr/hs/gnflhs/gnflpdf/ApkFileProvider.java` (64 lines)
- `src/kr/hs/gnflhs/gnflpdf/ColorPickerDialog.java` (333 lines)
- `src/kr/hs/gnflhs/gnflpdf/DominantColor.java` (36 lines)
- `src/kr/hs/gnflhs/gnflpdf/GithubUpdateManager.java` (360 lines)
- `src/kr/hs/gnflhs/gnflpdf/HardwareInkAccelerator.java` (395 lines)
- `src/kr/hs/gnflhs/gnflpdf/InkMathHelper.java` (187 lines)
- `src/kr/hs/gnflhs/gnflpdf/InkShapeRecognizer.java` (717 lines)
- `src/kr/hs/gnflhs/gnflpdf/MainActivity.java` (1562 lines)
- `src/kr/hs/gnflhs/gnflpdf/PdfBrowserDialog.java` (443 lines)
- `src/kr/hs/gnflhs/gnflpdf/PdfCacheManager.java` (685 lines)
- `src/kr/hs/gnflhs/gnflpdf/PdfLinkQrManager.java` (696 lines)
- `src/kr/hs/gnflhs/gnflpdf/PdfPageSelectorDialog.java` (593 lines)
- `src/kr/hs/gnflhs/gnflpdf/PdfPicker.java` (26 lines)
- `src/kr/hs/gnflhs/gnflpdf/RecentPdfDialog.java` (402 lines)
- `src/kr/hs/gnflhs/gnflpdf/ScrollPdfSurfaceView.java` (2519 lines)

---

## `AndroidManifest.xml` (51 lines)

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="kr.hs.gnflhs.gnflpdf"
    android:versionCode="104"
    android:versionName="1.0.4">

    <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="28" />

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />

    <application
        android:label="GNFLPDF"
        android:icon="@drawable/ic_launcher"
        android:largeHeap="true"
        android:hardwareAccelerated="true"
        android:extractNativeLibs="true"
        android:requestLegacyExternalStorage="true"
        android:theme="@android:style/Theme.NoTitleBar.Fullscreen">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:resizeableActivity="false"
            android:screenOrientation="landscape"
            android:configChanges="orientation|screenSize|keyboardHidden|smallestScreenSize|screenLayout">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
            <intent-filter>
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.BROWSABLE" />
                <data android:scheme="file" />
                <data android:scheme="content" />
                <data android:mimeType="application/pdf" />
            </intent-filter>
        </activity>

        <provider
            android:name=".ApkFileProvider"
            android:authorities="kr.hs.gnflhs.gnflpdf.apkprovider"
            android:exported="false"
            android:grantUriPermissions="true" />

    </application>
</manifest>
```

## `build.ps1` (81 lines)

```powershell
$ErrorActionPreference = "Stop"

$ROOT = if ($PSScriptRoot) { $PSScriptRoot } else { "C:\Work\GNFLPDF" }
$BUILD = "$ROOT\build"
$SDK = "C:\Users\Notebook\AppData\Local\Android\Sdk"
$BT = "$SDK\build-tools\36.0.0"
$ANDROID_JAR = "$SDK\platforms\android-36.1\android.jar"
$JDK = "C:\Program Files\Android\Android Studio\jbr\bin"
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = "$JDK;$env:PATH"
$KEYSTORE = if (Test-Path "$ROOT\keystore\release.keystore") { "$ROOT\keystore\release.keystore" } else { "C:\work\PEN\release.keystore" }

$AAPT2 = "$BT\aapt2.exe"
$D8 = "$BT\d8.bat"
$ZIPALIGN = "$BT\zipalign.exe"
$APKSIGNER = "$BT\apksigner.bat"
$JAVAC = "$JDK\javac.exe"

if (Test-Path $BUILD) { Remove-Item -Recurse -Force $BUILD }
New-Item -ItemType Directory -Force -Path "$BUILD\res_flat", "$BUILD\gen", "$BUILD\classes", "$BUILD\dex" | Out-Null

Write-Host "[1/5] aapt2 compile & link..."
& $AAPT2 compile --dir "$ROOT\res" -o "$BUILD\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

& $AAPT2 link -I $ANDROID_JAR --manifest "$ROOT\AndroidManifest.xml" -R "$BUILD\res.zip" --java "$BUILD\gen" -o "$BUILD\base.apk"
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

Write-Host "[2/5] javac..."
$javaFiles = @(Get-ChildItem "$ROOT\src" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })
$genFiles = @(Get-ChildItem "$BUILD\gen" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })
$allJava = $javaFiles + $genFiles

$jars = @(Get-ChildItem "$ROOT\libs" -Filter "*.jar" -ErrorAction SilentlyContinue | ForEach-Object { $_.FullName })
$cp = $ANDROID_JAR
if ($jars.Count -gt 0) { $cp = $cp + ";" + ($jars -join ";") }

& $JAVAC -source 11 -target 11 -encoding UTF-8 -classpath $cp -d "$BUILD\classes" @allJava
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "[3/5] d8..."
$classFiles = @(Get-ChildItem "$BUILD\classes" -Recurse -Filter "*.class" | ForEach-Object { $_.FullName })
$d8Args = @("--lib", $ANDROID_JAR, "--min-api", "24", "--output", "$BUILD\dex") + $classFiles + $jars
& $D8 @d8Args
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Write-Host "[4/5] packaging APK (classes.dex + lib/armeabi-v7a/*.so)..."
python -c "
import os, zipfile

base_apk = r'$BUILD\base.apk'
out_apk = r'$BUILD\unsigned.apk'
dex_dir = r'$BUILD\dex'
lib_dir = r'$ROOT\lib'

with zipfile.ZipFile(base_apk, 'r') as zin, zipfile.ZipFile(out_apk, 'w') as zout:
    for item in zin.infolist():
        data = zin.read(item.filename)
        comp = zipfile.ZIP_STORED if item.filename == 'resources.arsc' else zipfile.ZIP_DEFLATED
        zout.writestr(item, data, compress_type=comp)
    for fn in sorted(os.listdir(dex_dir)):
        if fn.endswith('.dex'):
            zout.write(os.path.join(dex_dir, fn), fn, compress_type=zipfile.ZIP_DEFLATED)
    for root, _, files in os.walk(lib_dir):
        for fn in sorted(files):
            full = os.path.join(root, fn)
            rel = 'lib/' + os.path.relpath(full, lib_dir).replace('\\\\', '/')
            zout.write(full, rel, compress_type=zipfile.ZIP_STORED)
print('Packed unsigned.apk successfully')
"
if ($LASTEXITCODE -ne 0) { throw "APK packaging failed" }

Write-Host "[5/5] zipalign & apksigner..."
& $ZIPALIGN -p -f 4 "$BUILD\unsigned.apk" "$BUILD\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

& $APKSIGNER sign --ks $KEYSTORE --ks-pass pass:gnflhs1234 --ks-key-alias whiteboard --key-pass pass:gnflhs1234 --out "$ROOT\GNFLPDF.apk" "$BUILD\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner failed" }

$sz = [math]::Round((Get-Item "$ROOT\GNFLPDF.apk").Length / 1MB, 2)
Write-Host "BUILD SUCCESS: $ROOT\GNFLPDF.apk ($sz MB)"
```

## `publish_ota.ps1` (80 lines)

```powershell
param(
    [string]$ReleaseNotes = "GNFLPDF 정식 릴리즈 (0.21ms 순정 하드웨어 가속, 480p->4K 가변 렌더링, GNFLNOTE 툴바, 페이지 미리보기, 3GB LRU 캐시/PIN 잠금, GitHub 자동 업데이트)"
)

$ErrorActionPreference = "Stop"
$ROOT = if ($PSScriptRoot) { $PSScriptRoot } else { "C:\Work\GNFLPDF" }
$REPO_URL = "https://github.com/devoursky-dot/gnflnote.git"
$STAGE = "$env:TEMP\gnflnote_gnflpdf_stage"

Write-Host "=== [1/4] Building GNFLPDF.apk ==="
powershell -ExecutionPolicy Bypass -File "$ROOT\build.ps1"
if ($LASTEXITCODE -ne 0) { throw "Build failed" }

$apkPath = "$ROOT\GNFLPDF.apk"
if (!(Test-Path $apkPath)) { throw "GNFLPDF.apk not found" }

# Read versionCode & versionName from AndroidManifest.xml
$manifest = Get-Content "$ROOT\AndroidManifest.xml" -Raw -Encoding UTF8
$vCode = [int]([regex]::Match($manifest, 'android:versionCode="(\d+)"').Groups[1].Value)
$vName = [regex]::Match($manifest, 'android:versionName="([^"]+)"').Groups[1].Value
$sha = (Get-FileHash -Path $apkPath -Algorithm SHA256).Hash.ToLower()
$size = (Get-Item $apkPath).Length
$buildDate = (Get-Date).ToString("yyyy-MM-dd HH:mm")

Write-Host "=== [2/4] Generating ota/version.json (v$vName / code $vCode) ==="
New-Item -ItemType Directory -Force -Path "$ROOT\ota" | Out-Null
Copy-Item $apkPath "$ROOT\ota\GNFLPDF.apk" -Force

$jsonObj = [ordered]@{
    versionCode  = $vCode
    versionName  = $vName
    buildDate    = $buildDate
    apkUrl       = "https://raw.githubusercontent.com/devoursky-dot/gnflnote/main/gnflpdf/ota/GNFLPDF.apk"
    sha256       = $sha
    sizeBytes    = $size
    releaseNotes = $ReleaseNotes
}
$jsonText = $jsonObj | ConvertTo-Json -Depth 4
[System.IO.File]::WriteAllText("$ROOT\ota\version.json", $jsonText, (New-Object System.Text.UTF8Encoding($false)))
Write-Host $jsonText

Write-Host "=== [3/4] Syncing gnflpdf/ to gnflnote repo ==="
if (Test-Path $STAGE) { Remove-Item -Recurse -Force $STAGE }
git clone --depth 1 $REPO_URL $STAGE
if ($LASTEXITCODE -ne 0) { throw "git clone failed" }

$dst = "$STAGE\gnflpdf"
if (Test-Path $dst) { Remove-Item -Recurse -Force $dst }
New-Item -ItemType Directory -Force -Path "$dst\src", "$dst\res", "$dst\ota", "$dst\libs", "$dst\lib", "$dst\keystore" | Out-Null

Copy-Item "$ROOT\src\*" "$dst\src" -Recurse -Force
Copy-Item "$ROOT\res\*" "$dst\res" -Recurse -Force
Copy-Item "$ROOT\libs\*" "$dst\libs" -Recurse -Force
Copy-Item "$ROOT\lib\*" "$dst\lib" -Recurse -Force
if (Test-Path "$ROOT\keystore\release.keystore") {
    Copy-Item "$ROOT\keystore\release.keystore" "$dst\keystore\release.keystore" -Force
}
Copy-Item "$ROOT\AndroidManifest.xml" "$dst\AndroidManifest.xml" -Force
Copy-Item "$ROOT\build.ps1" "$dst\build.ps1" -Force
Copy-Item "$ROOT\publish_ota.ps1" "$dst\publish_ota.ps1" -Force
Copy-Item "$ROOT\ota\version.json" "$dst\ota\version.json" -Force
Copy-Item "$ROOT\ota\GNFLPDF.apk" "$dst\ota\GNFLPDF.apk" -Force

Write-Host "=== [4/4] Committing and pushing to GitHub (main) ==="
Push-Location $STAGE
try {
    git add gnflpdf
    git add -f gnflpdf/ota/GNFLPDF.apk gnflpdf/libs gnflpdf/lib gnflpdf/keystore
    $status = git status --porcelain gnflpdf
    if ($status) {
        git commit -m "Release GNFLPDF v$vName (code $vCode) with GitHub OTA updater"
        git push origin main
        if ($LASTEXITCODE -ne 0) { throw "git push failed" }
        Write-Host "PUSH SUCCESS: https://github.com/devoursky-dot/gnflnote/tree/main/gnflpdf"
    } else {
        Write-Host "No changes to commit."
    }
} finally {
    Pop-Location
}
```

## `ota/version.json` (9 lines)

```json
{
    "versionCode":  104,
    "versionName":  "1.0.4",
    "buildDate":  "2026-12-03 20:37",
    "apkUrl":  "https://raw.githubusercontent.com/devoursky-dot/gnflnote/main/gnflpdf/ota/GNFLPDF.apk",
    "sha256":  "08736429cb9ac1fa6c4170dc66d9810b8a2af96ab42892df576a3e3d2cf3f0a4",
    "sizeBytes":  16965411,
    "releaseNotes":  "앱 실행 시 자동 업데이트 알림 팝업 제거 (메뉴 -\u003e 업데이트 확인에서 수동 업데이트만 지원)"
}
```

## `res/drawable/ic_fit_page.xml` (19 lines)

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="28dp"
    android:height="28dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#00000000"
        android:pathData="M6,3 L18,3 L18,21 L6,21 Z"
        android:strokeWidth="1.9"
        android:strokeColor="#00A884"
        android:strokeLineJoin="round" />
    <path
        android:fillColor="#00000000"
        android:pathData="M12,7 L12,17 M9.8,9.2 L12,7 L14.2,9.2 M9.8,14.8 L12,17 L14.2,14.8"
        android:strokeWidth="1.9"
        android:strokeColor="#00A884"
        android:strokeLineCap="round"
        android:strokeLineJoin="round" />
</vector>
```

## `res/drawable/ic_fit_width.xml` (13 lines)

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="28dp"
    android:height="28dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#00000000"
        android:pathData="M4,5 L4,19 M20,5 L20,19 M8,12 L16,12 M10.5,9.5 L8,12 L10.5,14.5 M13.5,9.5 L16,12 L13.5,14.5"
        android:strokeWidth="2"
        android:strokeColor="#1890FF"
        android:strokeLineCap="round"
        android:strokeLineJoin="round" />
</vector>
```

## `res/drawable/ic_lasso_tool.xml` (22 lines)

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="28dp"
    android:height="28dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#00000000"
        android:pathData="M12,4 C16.5,4 20,6.8 20,10.5 C20,14.2 16.5,17 12,17 C7.5,17 4,14.2 4,10.5 C4,6.8 7.5,4 12,4 Z"
        android:strokeWidth="2"
        android:strokeColor="#334155"
        android:strokeLineCap="round"
        android:strokeLineJoin="round" />
    <path
        android:fillColor="#00000000"
        android:pathData="M9.5,16.8 C9.5,18.8 11.2,20.2 13,20.2 C14.5,20.2 15.5,19.4 15.8,18.4"
        android:strokeWidth="2"
        android:strokeColor="#334155"
        android:strokeLineCap="round" />
    <path
        android:fillColor="#334155"
        android:pathData="M9.5,16.8 m-1.6,0 a1.6,1.6 0 1,0 3.2,0 a1.6,1.6 0 1,0 -3.2,0" />
</vector>
```

## `src/com/seewo/easinote/accelerator/base/CvtRenderNativeInterface.java` (75 lines)

```java
package com.seewo.easinote.accelerator.base;

import android.graphics.Bitmap;
import android.graphics.Rect;
import java.util.List;

/**
 * Exact JNI bridge matching libaccelerator_base.so exported symbols.
 * Package and class name MUST remain com.seewo.easinote.accelerator.base.CvtRenderNativeInterface.
 */
public class CvtRenderNativeInterface {
    public static void a(Rect dirtyRect, boolean sync) {
        render(0, dirtyRect, sync);
    }

    public static native void clean(Rect rect);

    public static native void destroy(int instanceHash);

    public static native void enableHalfScreenMode(boolean enable);

    public static native boolean enableRender(boolean enable);

    public static native void finishRender();

    public static native boolean init(
            String engineName,
            boolean isScreenFreeze,
            boolean isDebug,
            int fbWidth,
            int fbHeight,
            int players,
            String regTool,
            int instanceHash);

    public static native void initEraserMode(int width, int height);

    public static native void lock();

    public static native void prepareToRender();

    public static native void reIndexLayer(int oldIndex, int newIndex);

    public static native boolean recycleLayer(int layerIndex);

    public static native boolean removePagerEyeCareLayer();

    public static native void render(int layerIndex, Rect dirtyRect, boolean sync);

    public static native void renderEraser(Rect lastRect, Rect curRect);

    public static native void setConnectType(int type);

    public static native void setDRMConntectorID(int id);

    public static native void setDRMCrtcID(int id);

    public static native void setEnableTransparentMode(boolean enable);

    public static native void setEraserMode(boolean enable, int width, int height);

    public static native void setFBAddr(long addr);

    public static native void setForbidRenderLocation(List<Rect> rects);

    public static native boolean setLayer(int layerIndex, int left, int top, Bitmap bitmap);

    public static native boolean setLayerRenderBounds(int layerIndex, Rect bounds);

    public static native boolean setPagerEyeCareLayer(Bitmap bitmap, boolean enable, int alpha);

    public static native void setRenderBounds(Rect bounds);

    public static native void unlock();
}
```

## `src/kr/hs/gnflhs/gnflpdf/ApkFileProvider.java` (64 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Lightweight zero-dependency ContentProvider to serve downloaded OTA APK files
 * safely to Android's PackageInstaller on Android 7.0+.
 */
public class ApkFileProvider extends ContentProvider {
    public static final String AUTHORITY = "kr.hs.gnflhs.gnflpdf.apkprovider";

    public static Uri getApkUri() {
        return Uri.parse("content://" + AUTHORITY + "/ota/GNFLPDF_update.apk");
    }

    private File resolveApkFile() {
        if (getContext() == null) return null;
        File dir = new File(getContext().getCacheDir(), "ota");
        return new File(dir, "GNFLPDF_update.apk");
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File f = resolveApkFile();
        if (f == null || !f.exists()) {
            throw new FileNotFoundException("OTA APK not found");
        }
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        File f = resolveApkFile();
        String[] cols = new String[] { OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE };
        MatrixCursor mc = new MatrixCursor(cols);
        if (f != null && f.exists()) {
            mc.addRow(new Object[] { f.getName(), f.length() });
        }
        return mc;
    }

    @Override
    public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
```

## `src/kr/hs/gnflhs/gnflpdf/ColorPickerDialog.java` (333 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ComposeShader;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 전자칠판 대화면 전용 HSV 커스텀 색상 피커
 * - 상단: 2D 채도(S) x 명도(V) 터치 팔레트
 * - 중단: 무지개 색상(Hue) 스펙트럼 슬라이더
 * - 하단: 교육용 추천 프리셋 12색 + 선택 색상 미리보기 & 적용
 */
public class ColorPickerDialog {

    public interface OnColorSelectedListener {
        void onColorSelected(int color);
        void onCancelled();
    }

    private static final int[] PRESETS = new int[] {
            0xFF0F172A, 0xFF475569, 0xFFEF4444, 0xFFF97316,
            0xFFFACC15, 0xFF22C55E, 0xFF06B6D4, 0xFF2563EB,
            0xFF7C3AED, 0xFFEC4899, 0xFF92400E, 0xFFFFFFFF
    };

    private final Activity mActivity;
    private final OnColorSelectedListener mListener;
    private final float[] mHsv = new float[] { 210f, 0.85f, 0.85f };
    private boolean mApplied = false;

    private Dialog mDialog;
    private SatValBoxView mSatValView;
    private HueBarView mHueBarView;
    private View mPreviewSwatch;
    private TextView mHexLabel;

    public ColorPickerDialog(Activity activity, int initialColor, OnColorSelectedListener listener) {
        mActivity = activity;
        mListener = listener;
        Color.colorToHSV(initialColor | 0xFF000000, mHsv);
    }

    public void show() {
        if (mActivity == null || mActivity.isFinishing()) return;

        mDialog = new Dialog(mActivity, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen);
        mDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        mDialog.setCanceledOnTouchOutside(true);
        mDialog.setOnDismissListener(d -> {
            if (!mApplied && mListener != null) mListener.onCancelled();
        });

        FrameLayout backdrop = new FrameLayout(mActivity);
        backdrop.setBackgroundColor(0x990F172A);
        backdrop.setOnClickListener(v -> mDialog.dismiss());

        LinearLayout card = new LinearLayout(mActivity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        card.setPadding(dp(22), dp(18), dp(22), dp(18));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.WHITE);
        cardBg.setCornerRadius(dp(20));
        cardBg.setStroke(dp(1), Color.parseColor("#CBD5E1"));
        card.setBackground(cardBg);
        card.setElevation(dp(16));

        // 헤더
        LinearLayout header = new LinearLayout(mActivity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(mActivity);
        title.setText("🎨 펜 색상 선택");
        title.setTextColor(Color.parseColor("#0F172A"));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        mPreviewSwatch = new View(mActivity);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(dp(44), dp(28));
        swLp.rightMargin = dp(8);
        header.addView(mPreviewSwatch, swLp);

        mHexLabel = new TextView(mActivity);
        mHexLabel.setTextColor(Color.parseColor("#475569"));
        mHexLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        mHexLabel.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        header.addView(mHexLabel);

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(12);
        card.addView(header, hlp);

        // 2D 채도/명도 박스
        mSatValView = new SatValBoxView(mActivity);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(dp(380), dp(210));
        svLp.bottomMargin = dp(12);
        card.addView(mSatValView, svLp);

        // 무지개 색상(Hue) 바
        mHueBarView = new HueBarView(mActivity);
        LinearLayout.LayoutParams hbLp = new LinearLayout.LayoutParams(dp(380), dp(34));
        hbLp.bottomMargin = dp(14);
        card.addView(mHueBarView, hbLp);

        // 추천 프리셋 12색 (2줄 x 6개)
        TextView presetTitle = new TextView(mActivity);
        presetTitle.setText("추천 색상");
        presetTitle.setTextColor(Color.parseColor("#64748B"));
        presetTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        presetTitle.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams ptlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ptlp.bottomMargin = dp(6);
        card.addView(presetTitle, ptlp);

        for (int row = 0; row < 2; row++) {
            LinearLayout pRow = new LinearLayout(mActivity);
            pRow.setOrientation(LinearLayout.HORIZONTAL);
            pRow.setGravity(Gravity.CENTER_VERTICAL);
            for (int col = 0; col < 6; col++) {
                final int presetColor = PRESETS[row * 6 + col];
                View dot = new View(mActivity);
                GradientDrawable gd = new GradientDrawable();
                gd.setShape(GradientDrawable.OVAL);
                gd.setColor(presetColor);
                gd.setStroke(dp(1), Color.parseColor("#CBD5E1"));
                dot.setBackground(gd);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(36), dp(36));
                dlp.setMargins(dp(6), dp(4), dp(6), dp(4));
                dot.setOnClickListener(v -> {
                    Color.colorToHSV(presetColor, mHsv);
                    syncViews();
                });
                pRow.addView(dot, dlp);
            }
            LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            prlp.gravity = Gravity.CENTER_HORIZONTAL;
            card.addView(pRow, prlp);
        }

        // 하단 취소/적용 버튼
        LinearLayout footer = new LinearLayout(mActivity);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.END);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = dp(16);

        Button btnCancel = new Button(mActivity);
        btnCancel.setText("취소");
        btnCancel.setAllCaps(false);
        btnCancel.setTextColor(Color.parseColor("#475569"));
        btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        btnCancel.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable cBg = new GradientDrawable();
        cBg.setColor(Color.parseColor("#F1F5F9"));
        cBg.setCornerRadius(dp(10));
        btnCancel.setBackground(cBg);
        btnCancel.setOnClickListener(v -> mDialog.dismiss());
        footer.addView(btnCancel, new LinearLayout.LayoutParams(dp(92), dp(42)));

        Button btnOk = new Button(mActivity);
        btnOk.setText("적용");
        btnOk.setAllCaps(false);
        btnOk.setTextColor(Color.WHITE);
        btnOk.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        btnOk.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable oBg = new GradientDrawable();
        oBg.setColor(Color.parseColor("#00A884"));
        oBg.setCornerRadius(dp(10));
        btnOk.setBackground(oBg);
        btnOk.setOnClickListener(v -> {
            mApplied = true;
            int picked = Color.HSVToColor(0xFF, mHsv);
            mDialog.dismiss();
            if (mListener != null) mListener.onColorSelected(picked);
        });
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(dp(116), dp(42));
        olp.leftMargin = dp(10);
        footer.addView(btnOk, olp);

        card.addView(footer, flp);

        backdrop.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        mDialog.setContentView(backdrop);
        syncViews();
        mDialog.show();
    }

    private void syncViews() {
        int c = Color.HSVToColor(0xFF, mHsv);
        if (mPreviewSwatch != null) {
            GradientDrawable gd = new GradientDrawable();
            gd.setColor(c);
            gd.setCornerRadius(dp(8));
            gd.setStroke(dp(1), Color.parseColor("#CBD5E1"));
            mPreviewSwatch.setBackground(gd);
        }
        if (mHexLabel != null) {
            mHexLabel.setText(String.format("#%06X", (c & 0xFFFFFF)));
        }
        if (mSatValView != null) mSatValView.invalidate();
        if (mHueBarView != null) mHueBarView.invalidate();
    }

    private class SatValBoxView extends View {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mRect = new RectF();

        SatValBoxView(Context ctx) {
            super(ctx);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            mRingPaint.setStyle(Paint.Style.STROKE);
            mRingPaint.setStrokeWidth(dp(3));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            mRect.set(0, 0, w, h);

            int hueColor = Color.HSVToColor(new float[] { mHsv[0], 1f, 1f });
            Shader satShader = new LinearGradient(0, 0, w, 0, Color.WHITE, hueColor, Shader.TileMode.CLAMP);
            Shader valShader = new LinearGradient(0, 0, 0, h, Color.WHITE, Color.BLACK, Shader.TileMode.CLAMP);
            mPaint.setShader(new ComposeShader(satShader, valShader, PorterDuff.Mode.MULTIPLY));
            canvas.drawRoundRect(mRect, dp(12), dp(12), mPaint);

            float cx = mHsv[1] * w;
            float cy = (1f - mHsv[2]) * h;
            mRingPaint.setColor(Color.WHITE);
            canvas.drawCircle(cx, cy, dp(10), mRingPaint);
            mRingPaint.setColor(0xAA0F172A);
            mRingPaint.setStrokeWidth(dp(1.5f));
            canvas.drawCircle(cx, cy, dp(11.5f), mRingPaint);
            mRingPaint.setStrokeWidth(dp(3));
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            int act = ev.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE) {
                float w = Math.max(1f, getWidth());
                float h = Math.max(1f, getHeight());
                mHsv[1] = Math.max(0f, Math.min(1f, ev.getX() / w));
                mHsv[2] = Math.max(0f, Math.min(1f, 1f - ev.getY() / h));
                syncViews();
                return true;
            }
            return true;
        }
    }

    private class HueBarView extends View {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mThumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mRect = new RectF();
        private final int[] mSpectrum = new int[] {
                0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF,
                0xFF0000FF, 0xFFFF00FF, 0xFFFF0000
        };

        HueBarView(Context ctx) {
            super(ctx);
            mThumbPaint.setStyle(Paint.Style.STROKE);
            mThumbPaint.setStrokeWidth(dp(3));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float pad = dp(6);
            mRect.set(pad, dp(4), w - pad, h - dp(4));
            mPaint.setShader(new LinearGradient(mRect.left, 0, mRect.right, 0, mSpectrum, null, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(mRect, dp(12), dp(12), mPaint);

            float cx = mRect.left + (mHsv[0] / 360f) * mRect.width();
            mThumbPaint.setColor(Color.WHITE);
            canvas.drawCircle(cx, h * 0.5f, dp(12), mThumbPaint);
            mThumbPaint.setColor(0xAA0F172A);
            mThumbPaint.setStrokeWidth(dp(1.5f));
            canvas.drawCircle(cx, h * 0.5f, dp(13.5f), mThumbPaint);
            mThumbPaint.setStrokeWidth(dp(3));
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            int act = ev.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE) {
                float pad = dp(6);
                float usable = Math.max(1f, getWidth() - pad * 2f);
                float frac = Math.max(0f, Math.min(1f, (ev.getX() - pad) / usable));
                mHsv[0] = frac * 359.5f;
                syncViews();
                return true;
            }
            return true;
        }
    }

    private int dp(float v) {
        return Math.round(v * mActivity.getResources().getDisplayMetrics().density);
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/DominantColor.java` (36 lines)

```java
package kr.hs.gnflhs.gnflpdf;

/**
 * Sampling color histogram for dark/white/page backgrounds.
 * 4-bit RGB bins prevent anti-aliasing and JPEG/PDF pixel noise from
 * making an almost uniform area appear to have many unrelated colors.
 * The maximum memory use is fixed at ~64 KiB regardless of image size.
 */
final class DominantColor {
    private final int[] counts = new int[4096];
    private final int[] sumR = new int[4096];
    private final int[] sumG = new int[4096];
    private final int[] sumB = new int[4096];
    private int bestBin = -1;
    private int bestCount;

    void add(int color) {
        // Ignore transparent pixels outside the selected original content.
        if (((color >>> 24) & 255) < 240) return;
        int r = (color >>> 16) & 255;
        int g = (color >>> 8) & 255;
        int b = color & 255;
        int bin = ((r >>> 4) << 8) | ((g >>> 4) << 4) | (b >>> 4);
        int count = ++counts[bin];
        sumR[bin] += r; sumG[bin] += g; sumB[bin] += b;
        if (count > bestCount) { bestCount = count; bestBin = bin; }
    }

    int result(int fallback) {
        if (bestBin < 0 || bestCount == 0) return fallback | 0xFF000000;
        int r = sumR[bestBin] / bestCount;
        int g = sumG[bestBin] / bestCount;
        int b = sumB[bestBin] / bestCount;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/GithubUpdateManager.java` (360 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * GNFLPDF GitHub 자동 업데이트 관리자
 * - https://raw.githubusercontent.com/devoursky-dot/gnflnote/main/gnflpdf/ota/version.json 확인
 * - 새 버전 발견 시 APK 다운로드 + SHA-256 무결성 검증 + 안드로이드 원터치 설치
 */
public final class GithubUpdateManager {
    private static final String TAG = "GNFLPDF_OTA";
    public static final String VERSION_JSON_URL =
            "https://raw.githubusercontent.com/devoursky-dot/gnflnote/main/gnflpdf/ota/version.json";

    public interface OverlayHooks {
        void onSuspendOverlay();
        void onRestoreOverlay();
    }

    private GithubUpdateManager() {}

    public static int getCurrentVersionCode(Activity act) {
        try {
            PackageInfo pi = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
            return pi.versionCode;
        } catch (Throwable t) {
            return 100;
        }
    }

    public static String getCurrentVersionName(Activity act) {
        try {
            PackageInfo pi = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
            return (pi.versionName != null && !pi.versionName.isEmpty()) ? pi.versionName : "1.0.0";
        } catch (Throwable t) {
            return "1.0.0";
        }
    }

    public static void checkForUpdateAsync(final Activity act, final boolean manualCheck,
                                           final OverlayHooks hooks) {
        if (act == null || act.isFinishing()) return;
        final Handler ui = new Handler(Looper.getMainLooper());
        final int curCode = getCurrentVersionCode(act);
        final String curName = getCurrentVersionName(act);

        if (manualCheck) {
            Toast.makeText(act, "GitHub에서 최신 버전을 확인하는 중...", Toast.LENGTH_SHORT).show();
        }

        new Thread(() -> {
            try {
                byte[] raw = httpGetBytes(VERSION_JSON_URL + "?t=" + System.currentTimeMillis(), 8000);
                if (raw == null || raw.length == 0) {
                    throw new RuntimeException("서버 응답이 비어 있습니다.");
                }
                String jsonStr = new String(raw, StandardCharsets.UTF_8).trim();
                if (jsonStr.startsWith("\uFEFF")) jsonStr = jsonStr.substring(1);
                JSONObject obj = new JSONObject(jsonStr);

                final int remoteCode = obj.optInt("versionCode", 0);
                final String remoteName = obj.optString("versionName", "?");
                final String buildDate = obj.optString("buildDate", "");
                final String apkUrl = obj.optString("apkUrl", "");
                final String sha256 = obj.optString("sha256", "");
                final long sizeBytes = obj.optLong("sizeBytes", 0L);
                final String notes = obj.optString("releaseNotes", "");

                Log.i(TAG, "OTA check: local=" + curCode + " (" + curName + "), remote=" + remoteCode + " (" + remoteName + ")");

                ui.post(() -> {
                    if (act.isFinishing()) return;
                    if (remoteCode > curCode && !apkUrl.isEmpty()) {
                        if (hooks != null) hooks.onSuspendOverlay();
                        StringBuilder msg = new StringBuilder();
                        msg.append("현재 버전: v").append(curName).append("\n");
                        msg.append("최신 버전: v").append(remoteName);
                        if (!buildDate.isEmpty()) msg.append(" (").append(buildDate).append(")");
                        msg.append("\n");
                        if (sizeBytes > 0) {
                            msg.append("용량: ").append(PdfCacheManager.formatSize(sizeBytes)).append("\n");
                        }
                        if (!notes.isEmpty()) {
                            msg.append("\n변경사항:\n").append(notes);
                        }
                        AlertDialog d = new AlertDialog.Builder(act)
                                .setTitle("🔄 GNFLPDF 새 버전 업데이트")
                                .setMessage(msg.toString())
                                .setPositiveButton("지금 업데이트", (dialog, which) ->
                                        downloadAndInstallApk(act, apkUrl, sha256, sizeBytes, hooks))
                                .setNegativeButton("나중에", null)
                                .create();
                        d.setOnDismissListener(dialog -> {
                            if (hooks != null) hooks.onRestoreOverlay();
                        });
                        d.show();
                    } else if (manualCheck) {
                        if (hooks != null) hooks.onSuspendOverlay();
                        AlertDialog d = new AlertDialog.Builder(act)
                                .setTitle("✅ 최신 버전입니다")
                                .setMessage("현재 설치된 GNFLPDF v" + curName + " 이(가) 최신 버전입니다."
                                        + (buildDate.isEmpty() ? "" : ("\n빌드 일시: " + buildDate)))
                                .setPositiveButton("확인", null)
                                .create();
                        d.setOnDismissListener(dialog -> {
                            if (hooks != null) hooks.onRestoreOverlay();
                        });
                        d.show();
                    }
                });
            } catch (Throwable t) {
                Log.w(TAG, "OTA check failed: " + t.getMessage());
                if (manualCheck) {
                    ui.post(() -> {
                        if (act.isFinishing()) return;
                        if (hooks != null) hooks.onSuspendOverlay();
                        AlertDialog d = new AlertDialog.Builder(act)
                                .setTitle("업데이트 확인 실패")
                                .setMessage("GitHub 업데이트 정보를 가져올 수 없습니다.\n네트워크 연결을 확인해 주세요.\n\n(" + t.getMessage() + ")")
                                .setPositiveButton("확인", null)
                                .create();
                        d.setOnDismissListener(dialog -> {
                            if (hooks != null) hooks.onRestoreOverlay();
                        });
                        d.show();
                    });
                }
            }
        }, "GnflPdfOtaCheck").start();
    }

    private static void downloadAndInstallApk(final Activity act, final String apkUrl,
                                              final String expectedSha256, final long expectedBytes,
                                              final OverlayHooks hooks) {
        if (act == null || act.isFinishing()) return;
        if (hooks != null) hooks.onSuspendOverlay();

        // Android 8.0+ 출처를 알 수 없는 앱 설치 권한 확인
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                if (!act.getPackageManager().canRequestPackageInstalls()) {
                    new AlertDialog.Builder(act)
                            .setTitle("앱 설치 권한 필요")
                            .setMessage("GNFLPDF 자동 업데이트 설치를 위해 '이 출처 허용'을 켜 주세요.\n허용 후 다시 '업데이트 확인'을 눌러 설치를 진행할 수 있습니다.")
                            .setPositiveButton("설정으로 이동", (d, w) -> {
                                try {
                                    Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                            Uri.parse("package:" + act.getPackageName()));
                                    act.startActivity(intent);
                                } catch (Throwable ignored) {}
                            })
                            .setNegativeButton("취소", (d, w) -> {
                                if (hooks != null) hooks.onRestoreOverlay();
                            })
                            .show();
                    return;
                }
            } catch (Throwable ignored) {}
        }

        final Handler ui = new Handler(Looper.getMainLooper());
        float dens = act.getResources().getDisplayMetrics().density;
        int pad = Math.round(22 * dens);

        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);

        final TextView statusTv = new TextView(act);
        statusTv.setText("업데이트 파일 다운로드 준비 중...");
        statusTv.setTextColor(Color.parseColor("#0F172A"));
        statusTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        box.addView(statusTv);

        final ProgressBar pb = new ProgressBar(act, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(0);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = Math.round(14 * dens);
        box.addView(pb, plp);

        final boolean[] cancelled = new boolean[] { false };
        final AlertDialog progressDlg = new AlertDialog.Builder(act)
                .setTitle("⬇️ GNFLPDF 업데이트 다운로드")
                .setView(box)
                .setCancelable(false)
                .setNegativeButton("취소", (d, w) -> cancelled[0] = true)
                .create();
        progressDlg.show();

        new Thread(() -> {
            File outDir = new File(act.getCacheDir(), "ota");
            if (!outDir.exists()) outDir.mkdirs();
            File tmpFile = new File(outDir, "GNFLPDF_update.tmp");
            File apkFile = new File(outDir, "GNFLPDF_update.apk");

            HttpURLConnection conn = null;
            InputStream in = null;
            FileOutputStream fos = null;
            try {
                URL url = new URL(apkUrl + (apkUrl.contains("?") ? "&" : "?") + "t=" + System.currentTimeMillis());
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(20000);
                conn.setInstanceFollowRedirects(true);
                conn.connect();
                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    throw new RuntimeException("HTTP " + code);
                }

                long total = conn.getContentLengthLong();
                if (total <= 0) total = expectedBytes;
                final long totalFinal = total;

                in = new BufferedInputStream(conn.getInputStream(), 65536);
                fos = new FileOutputStream(tmpFile);
                MessageDigest md = MessageDigest.getInstance("SHA-256");

                byte[] buf = new byte[32768];
                long downloaded = 0L;
                long lastUiMs = 0L;
                int n;
                while ((n = in.read(buf)) != -1) {
                    if (cancelled[0]) {
                        throw new RuntimeException("사용자가 다운로드를 취소했습니다.");
                    }
                    fos.write(buf, 0, n);
                    md.update(buf, 0, n);
                    downloaded += n;

                    long now = System.currentTimeMillis();
                    if (now - lastUiMs >= 100L) {
                        lastUiMs = now;
                        final long dl = downloaded;
                        final int pct = (totalFinal > 0) ? (int) Math.min(100, (dl * 100L) / totalFinal) : 0;
                        ui.post(() -> {
                            pb.setProgress(pct);
                            statusTv.setText(String.format(Locale.US, "다운로드 중... %d%% (%s / %s)",
                                    pct, PdfCacheManager.formatSize(dl),
                                    totalFinal > 0 ? PdfCacheManager.formatSize(totalFinal) : "?"));
                        });
                    }
                }
                fos.flush();
                fos.close();
                fos = null;

                String actualSha = bytesToHex(md.digest());
                if (expectedSha256 != null && !expectedSha256.trim().isEmpty()
                        && !expectedSha256.trim().equalsIgnoreCase(actualSha)) {
                    throw new RuntimeException("SHA-256 무결성 검증 실패");
                }

                if (apkFile.exists()) apkFile.delete();
                if (!tmpFile.renameTo(apkFile)) {
                    throw new RuntimeException("APK 파일 저장 실패");
                }

                ui.post(() -> {
                    try { progressDlg.dismiss(); } catch (Throwable ignored) {}
                    launchApkInstaller(act);
                });
            } catch (Throwable t) {
                try { if (tmpFile.exists()) tmpFile.delete(); } catch (Throwable ignored) {}
                ui.post(() -> {
                    try { progressDlg.dismiss(); } catch (Throwable ignored) {}
                    if (!cancelled[0]) {
                        Toast.makeText(act, "업데이트 다운로드 실패: " + t.getMessage(), Toast.LENGTH_LONG).show();
                    }
                    if (hooks != null) hooks.onRestoreOverlay();
                });
            } finally {
                try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
                try { if (in != null) in.close(); } catch (Throwable ignored) {}
                if (conn != null) conn.disconnect();
            }
        }, "GnflPdfOtaDownload").start();
    }

    private static void launchApkInstaller(Activity act) {
        try {
            Uri apkUri = ApkFileProvider.getApkUri();
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            act.startActivity(intent);
        } catch (Throwable t) {
            Toast.makeText(act, "설치 화면을 열 수 없습니다: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static byte[] httpGetBytes(String urlStr, int timeoutMs) throws Exception {
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("Cache-Control", "no-cache");
            conn.connect();
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new RuntimeException("HTTP " + code);
            }
            in = new BufferedInputStream(conn.getInputStream());
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                baos.write(buf, 0, n);
            }
            return baos.toByteArray();
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
            if (conn != null) conn.disconnect();
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.US, "%02x", b & 0xFF));
        }
        return sb.toString();
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/HardwareInkAccelerator.java` (395 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.Log;

import com.seewo.easinote.accelerator.base.CvtRenderNativeInterface;

/**
 * 10ms Hardware DRM Front-Buffer Ink Accelerator using Seewo/Amlogic libaccelerator_base.so.
 * Draws live ink segments directly to the hardware OSD[1] overlay plane (0.21ms flush),
 * bypassing SurfaceFlinger/VSync, with flash-free keep-alive overlay management.
 */
public class HardwareInkAccelerator {
    private static final String TAG = "GNFLPDF_ACC";

    private static boolean sLibLoaded = false;
    private static boolean sLibLoadFailed = false;

    private int fbWidth = 3840;
    private int fbHeight = 2160;
    private float viewToFbScaleX = 1.0f;
    private float viewToFbScaleY = 1.0f;
    private float viewOffsetX = 0f;
    private float viewOffsetY = 0f;
    private final int instanceId = System.identityHashCode(this);
    private final Paint scaledPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Path liveQuadPath = new Path();
    private static final PorterDuffXfermode SRC_MODE = new PorterDuffXfermode(PorterDuff.Mode.SRC);

    private boolean initialized = false;
    private boolean renderEnabled = false;
    private boolean preparing = false;

    private Bitmap overlayBitmap;
    private Canvas overlayCanvas;
    private final Rect fullRect = new Rect();
    private final Rect dirtyRect = new Rect();
    private final RectF tempBounds = new RectF();
    private final Rect accumulatedDirty = new Rect();
    private boolean hasOverlayContent = false;

    private long lastFlushMicros = 0L;
    private long totalFlushCount = 0L;

    public static boolean ensureLibraryLoaded() {
        if (sLibLoaded) return true;
        if (sLibLoadFailed) return false;
        try {
            System.loadLibrary("c++_shared");
        } catch (Throwable t) {
            Log.w(TAG, "c++_shared preload warning: " + t.getMessage());
        }
        try {
            System.loadLibrary("mtal");
        } catch (Throwable t) {
            Log.w(TAG, "mtal preload warning: " + t.getMessage());
        }
        try {
            System.loadLibrary("accelerator_base");
            sLibLoaded = true;
            Log.i(TAG, "libaccelerator_base.so loaded successfully!");
            return true;
        } catch (Throwable t) {
            sLibLoadFailed = true;
            Log.e(TAG, "Failed to load libaccelerator_base.so: " + t.getMessage(), t);
            return false;
        }
    }

    public void setViewMapping(int viewScreenX, int viewScreenY, int realDisplayW, int realDisplayH) {
        if (realDisplayW > 0 && realDisplayH > 0) {
            viewToFbScaleX = (float) fbWidth / (float) realDisplayW;
            viewToFbScaleY = (float) fbHeight / (float) realDisplayH;
            viewOffsetX = viewScreenX * viewToFbScaleX;
            viewOffsetY = viewScreenY * viewToFbScaleY;
            Log.i(TAG, "View->FB mapping: scale=(" + viewToFbScaleX + "," + viewToFbScaleY
                    + ") offset=(" + viewOffsetX + "," + viewOffsetY + ")");
        }
    }

    public boolean init(int width, int height) {
        if (initialized && width == fbWidth && height == fbHeight) {
            return true;
        }
        if (initialized) {
            destroy();
        }
        if (!ensureLibraryLoaded()) {
            return false;
        }
        fbWidth = width;
        fbHeight = height;
        fullRect.set(0, 0, fbWidth, fbHeight);
        try {
            long t0 = System.nanoTime();
            boolean ok = CvtRenderNativeInterface.init(
                    "amlogic",
                    false, // isScreenFreeze
                    false, // isDebug (keep logs quiet in production)
                    fbWidth,
                    fbHeight,
                    1,     // players
                    null,  // regTool
                    instanceId
            );
            long ms = (System.nanoTime() - t0) / 1_000_000L;
            Log.i(TAG, "CvtRenderNativeInterface.init(" + fbWidth + "x" + fbHeight + ") -> " + ok + " (" + ms + "ms)");
            if (!ok) {
                return false;
            }

            overlayBitmap = Bitmap.createBitmap(fbWidth, fbHeight, Bitmap.Config.ARGB_8888);
            overlayBitmap.eraseColor(Color.TRANSPARENT);
            overlayCanvas = new Canvas(overlayBitmap);

            CvtRenderNativeInterface.setEnableTransparentMode(true);
            boolean layerOk = CvtRenderNativeInterface.setLayer(0, 0, 0, overlayBitmap);
            boolean boundsOk = CvtRenderNativeInterface.setLayerRenderBounds(0, fullRect);
            CvtRenderNativeInterface.setRenderBounds(fullRect);
            boolean enableOk = CvtRenderNativeInterface.enableRender(true);

            Log.i(TAG, "setLayer=" + layerOk + " setLayerRenderBounds=" + boundsOk + " enableRender=" + enableOk);

            initialized = true;
            renderEnabled = enableOk;
            preparing = false;
            hasOverlayContent = false;
            accumulatedDirty.setEmpty();
            return true;
        } catch (Throwable t) {
            Log.e(TAG, "HardwareInkAccelerator init exception", t);
            destroy();
            return false;
        }
    }

    public boolean isAvailable() {
        return initialized && overlayBitmap != null && !overlayBitmap.isRecycled();
    }

    public boolean hasOverlayContent() {
        return hasOverlayContent;
    }

    public long getLastFlushMicros() {
        return lastFlushMicros;
    }

    public long getTotalFlushCount() {
        return totalFlushCount;
    }

    /**
     * Activates hardware OSD[1] plane once for pen/highlighter writing.
     * Staying in prepared state across consecutive strokes avoids OSD enable/disable flash!
     */
    public void beginStroke() {
        if (!isAvailable()) return;
        try {
            if (!renderEnabled) {
                renderEnabled = CvtRenderNativeInterface.enableRender(true);
            }
            if (!preparing) {
                CvtRenderNativeInterface.prepareToRender();
                preparing = true;
            }
        } catch (Throwable t) {
            Log.w(TAG, "beginStroke error: " + t.getMessage());
        }
    }

    public void drawSegmentAndFlush(float x0, float y0, float x1, float y1, Paint paint) {
        drawSegmentAndFlush(x0, y0, x1, y1, paint, false);
    }

    /**
     * Draws a single ink segment onto the hardware overlay bitmap and flushes ONLY the dirty rect
     * directly to the hardware DRM front-buffer (~0.2ms).
     */
    public void drawSegmentAndFlush(float x0, float y0, float x1, float y1, Paint paint, boolean isHighlighter) {
        if (!isAvailable()) return;
        if (!preparing) {
            beginStroke();
        }
        try {
            float fx0 = x0 * viewToFbScaleX + viewOffsetX;
            float fy0 = y0 * viewToFbScaleY + viewOffsetY;
            float fx1 = x1 * viewToFbScaleX + viewOffsetX;
            float fy1 = y1 * viewToFbScaleY + viewOffsetY;
            scaledPaint.set(paint);
            scaledPaint.setStrokeWidth(paint.getStrokeWidth() * viewToFbScaleX);
            if (isHighlighter) {
                // SRC mode prevents overlapping semi-transparent segments from darkening at joints
                scaledPaint.setXfermode(SRC_MODE);
            } else {
                scaledPaint.setXfermode(null);
            }

            overlayCanvas.drawLine(fx0, fy0, fx1, fy1, scaledPaint);
            int pad = (int) Math.ceil(scaledPaint.getStrokeWidth() * 0.75f) + 8;
            int left = Math.max(0, (int) Math.floor(Math.min(fx0, fx1)) - pad);
            int top = Math.max(0, (int) Math.floor(Math.min(fy0, fy1)) - pad);
            int right = Math.min(fbWidth, (int) Math.ceil(Math.max(fx0, fx1)) + pad);
            int bottom = Math.min(fbHeight, (int) Math.ceil(Math.max(fy0, fy1)) + pad);
            if (right > left && bottom > top) {
                dirtyRect.set(left, top, right, bottom);
                accumulatedDirty.union(dirtyRect);
                hasOverlayContent = true;

                long t0 = System.nanoTime();
                CvtRenderNativeInterface.render(0, dirtyRect, false);
                lastFlushMicros = (System.nanoTime() - t0) / 1000L;
                totalFlushCount++;
            }
        } catch (Throwable t) {
            Log.w(TAG, "drawSegmentAndFlush error: " + t.getMessage());
        }
    }

    /**
     * Draws a smooth quadratic Bezier curve segment (start -> ctrl -> end) directly onto
     * the hardware OSD[1] overlay bitmap and flushes ONLY its tight bounding rect (~0.25ms).
     * Matches final GPU Path quadTo math 1:1 for zero rough-to-smooth jump!
     */
    public void drawQuadSegmentAndFlush(float startX, float startY, float ctrlX, float ctrlY,
                                        float endX, float endY, Paint paint, boolean isHighlighter) {
        if (!isAvailable()) return;
        if (!preparing) {
            beginStroke();
        }
        try {
            float fsx = startX * viewToFbScaleX + viewOffsetX;
            float fsy = startY * viewToFbScaleY + viewOffsetY;
            float fcx = ctrlX * viewToFbScaleX + viewOffsetX;
            float fcy = ctrlY * viewToFbScaleY + viewOffsetY;
            float fex = endX * viewToFbScaleX + viewOffsetX;
            float fey = endY * viewToFbScaleY + viewOffsetY;

            scaledPaint.set(paint);
            scaledPaint.setFlags(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
            scaledPaint.setStyle(Paint.Style.STROKE);
            scaledPaint.setStrokeJoin(Paint.Join.ROUND);
            scaledPaint.setStrokeWidth(paint.getStrokeWidth() * viewToFbScaleX);
            if (isHighlighter) {
                scaledPaint.setXfermode(SRC_MODE);
            } else {
                scaledPaint.setXfermode(null);
            }

            liveQuadPath.reset();
            liveQuadPath.moveTo(fsx, fsy);
            liveQuadPath.quadTo(fcx, fcy, fex, fey);
            overlayCanvas.drawPath(liveQuadPath, scaledPaint);

            float minX = Math.min(fsx, Math.min(fcx, fex));
            float minY = Math.min(fsy, Math.min(fcy, fey));
            float maxX = Math.max(fsx, Math.max(fcx, fex));
            float maxY = Math.max(fsy, Math.max(fcy, fey));
            int pad = (int) Math.ceil(scaledPaint.getStrokeWidth() * 0.75f) + 8;
            int left = Math.max(0, (int) Math.floor(minX) - pad);
            int top = Math.max(0, (int) Math.floor(minY) - pad);
            int right = Math.min(fbWidth, (int) Math.ceil(maxX) + pad);
            int bottom = Math.min(fbHeight, (int) Math.ceil(maxY) + pad);
            if (right > left && bottom > top) {
                dirtyRect.set(left, top, right, bottom);
                accumulatedDirty.union(dirtyRect);
                hasOverlayContent = true;

                long t0 = System.nanoTime();
                CvtRenderNativeInterface.render(0, dirtyRect, false);
                lastFlushMicros = (System.nanoTime() - t0) / 1000L;
                totalFlushCount++;
            }
        } catch (Throwable t) {
            Log.w(TAG, "drawQuadSegmentAndFlush error: " + t.getMessage());
        }
    }

    /**
     * Clears the transparent ink pixels on OSD[1] WITHOUT calling finishRender() or toggling OSD[1].
     * Call this after the underlying SurfaceView/View has presented the committed stroke (~350-500ms idle)
     * so the handoff is 100% invisible with ZERO screen flash!
     */
    public void clearOverlayKeepActive() {
        if (!isAvailable()) return;
        if (!hasOverlayContent) return;
        try {
            if (overlayCanvas != null) {
                overlayCanvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
            }
            if (!accumulatedDirty.isEmpty()) {
                CvtRenderNativeInterface.clean(accumulatedDirty);
            } else {
                CvtRenderNativeInterface.clean(null);
            }
            accumulatedDirty.setEmpty();
            hasOverlayContent = false;
        } catch (Throwable t) {
            Log.w(TAG, "clearOverlayKeepActive error: " + t.getMessage());
        }
    }

    /**
     * Full-screen OSD[1] clear WITHOUT calling finishRender() (used on SmartPen snap so zero
     * residual hand-drawn ink pixels remain anywhere on the overlay).
     */
    public void clearOverlayAllKeepActive() {
        if (!isAvailable()) return;
        try {
            if (overlayCanvas != null) {
                overlayCanvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
            }
            CvtRenderNativeInterface.clean(null);
            accumulatedDirty.setEmpty();
            hasOverlayContent = false;
        } catch (Throwable t) {
            Log.w(TAG, "clearOverlayAllKeepActive error: " + t.getMessage());
        }
    }

    /**
     * Fully clears and suspends the hardware OSD[1] overlay plane.
     * Call ONLY when switching away from Pen/Highlighter (to Move/Scroll/Eraser/Lasso/Select),
     * opening a modal dialog, or in Activity.onPause().
     */
    public void suspendOverlay() {
        if (!initialized) return;
        try {
            if (hasOverlayContent) {
                if (overlayCanvas != null) {
                    overlayCanvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
                }
                if (!accumulatedDirty.isEmpty()) {
                    CvtRenderNativeInterface.clean(accumulatedDirty);
                } else {
                    CvtRenderNativeInterface.clean(null);
                }
                accumulatedDirty.setEmpty();
                hasOverlayContent = false;
            }
            if (preparing) {
                CvtRenderNativeInterface.finishRender();
                preparing = false;
            }
            if (renderEnabled) {
                CvtRenderNativeInterface.enableRender(false);
                renderEnabled = false;
            }
        } catch (Throwable t) {
            Log.w(TAG, "suspendOverlay error: " + t.getMessage());
        }
    }

    public void setRenderEnabled(boolean enable) {
        if (!initialized) return;
        if (!enable) {
            suspendOverlay();
        } else {
            try {
                if (!renderEnabled) {
                    renderEnabled = CvtRenderNativeInterface.enableRender(true);
                }
            } catch (Throwable t) {
                Log.w(TAG, "setRenderEnabled(true) error: " + t.getMessage());
            }
        }
    }

    public void destroy() {
        if (initialized) {
            try {
                suspendOverlay();
                CvtRenderNativeInterface.destroy(instanceId);
            } catch (Throwable t) {
                Log.w(TAG, "destroy error: " + t.getMessage());
            }
            initialized = false;
            renderEnabled = false;
            preparing = false;
        }
        if (overlayBitmap != null && !overlayBitmap.isRecycled()) {
            overlayBitmap.recycle();
        }
        overlayBitmap = null;
        overlayCanvas = null;
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/InkMathHelper.java` (187 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PointF;
import android.util.SparseIntArray;
import java.util.List;

public final class InkMathHelper {
    private InkMathHelper() {}

    public static Path buildVolumePreservingSpline(float[] raw, int count, List<PointF> outPoints) {
        Path output = new Path();
        if (count <= 0 || raw == null) return output;
        if (count <= 2) {
            output.moveTo(raw[0], raw[1]);
            outPoints.add(new PointF(raw[0], raw[1]));
            for (int i = 1; i < count; i++) {
                output.lineTo(raw[i * 2], raw[i * 2 + 1]);
                outPoints.add(new PointF(raw[i * 2], raw[i * 2 + 1]));
            }
            return output;
        }

        // 1단계: 전체 아크 길이 계산
        float[] cumLen = new float[count];
        cumLen[0] = 0f;
        for (int i = 1; i < count; i++) {
            float dx = raw[i * 2] - raw[(i - 1) * 2];
            float dy = raw[i * 2 + 1] - raw[(i - 1) * 2 + 1];
            cumLen[i] = cumLen[i - 1] + (float) Math.hypot(dx, dy);
        }
        float totalLen = cumLen[count - 1];
        if (totalLen < 10.0f) {
            output.moveTo(raw[0], raw[1]);
            output.lineTo(raw[(count - 1) * 2], raw[(count - 1) * 2 + 1]);
            outPoints.add(new PointF(raw[0], raw[1]));
            outPoints.add(new PointF(raw[(count - 1) * 2], raw[(count - 1) * 2 + 1]));
            return output;
        }

        // 핵심 제어점 리샘플링 (6 ~ 18개, 간격 약 38px)
        int numCtrl = Math.max(6, Math.min(18, (int) (totalLen / 38.0f) + 1));
        float[] cx = new float[numCtrl];
        float[] cy = new float[numCtrl];

        cx[0] = raw[0];
        cy[0] = raw[1];
        cx[numCtrl - 1] = raw[(count - 1) * 2];
        cy[numCtrl - 1] = raw[(count - 1) * 2 + 1];

        int seg = 0;
        for (int k = 1; k < numCtrl - 1; k++) {
            float target = totalLen * k / (numCtrl - 1);
            while (seg < count - 2 && cumLen[seg + 1] < target) {
                seg++;
            }
            float segLen = cumLen[seg + 1] - cumLen[seg];
            float t = (segLen > 1e-4f) ? (target - cumLen[seg]) / segLen : 0f;
            cx[k] = raw[seg * 2] + (raw[(seg + 1) * 2] - raw[seg * 2]) * t;
            cy[k] = raw[seg * 2 + 1] + (raw[(seg + 1) * 2 + 1] - raw[seg * 2 + 1]) * t;
        }

        // 2단계: Taubin λ|μ 수축 방지 스무딩 (10회 반복)
        // λ=+0.45로 잔떨림 제거 후 μ=-0.47로 진폭(볼록함) 복원 -> 궤적이 절대 줄어들지 않음!
        final float lambda = 0.45f;
        final float mu = -0.47f;
        float[] tx = new float[numCtrl];
        float[] ty = new float[numCtrl];

        for (int pass = 0; pass < 10; pass++) {
            // Pass A: λ 스무딩
            tx[0] = cx[0]; ty[0] = cy[0];
            tx[numCtrl - 1] = cx[numCtrl - 1]; ty[numCtrl - 1] = cy[numCtrl - 1];
            for (int k = 1; k < numCtrl - 1; k++) {
                float avgX = 0.5f * (cx[k - 1] + cx[k + 1]);
                float avgY = 0.5f * (cy[k - 1] + cy[k + 1]);
                tx[k] = cx[k] + lambda * (avgX - cx[k]);
                ty[k] = cy[k] + lambda * (avgY - cy[k]);
            }
            // Pass B: μ 팽창 복원
            cx[0] = tx[0]; cy[0] = ty[0];
            cx[numCtrl - 1] = tx[numCtrl - 1]; cy[numCtrl - 1] = ty[numCtrl - 1];
            for (int k = 1; k < numCtrl - 1; k++) {
                float avgX = 0.5f * (tx[k - 1] + tx[k + 1]);
                float avgY = 0.5f * (ty[k - 1] + ty[k + 1]);
                cx[k] = tx[k] + mu * (avgX - tx[k]);
                cy[k] = ty[k] + mu * (avgY - ty[k]);
            }
        }

        // 3단계: Catmull-Rom 큐빅 스플라인 평가 (제어점을 매끄럽게 통과하여 궤적 크기 보존!)
        output.moveTo(cx[0], cy[0]);
        outPoints.add(new PointF(cx[0], cy[0]));

        final int stepsPerSeg = 8;
        for (int i = 0; i < numCtrl - 1; i++) {
            int i0 = Math.max(0, i - 1);
            int i1 = i;
            int i2 = i + 1;
            int i3 = Math.min(numCtrl - 1, i + 2);

            float p0x = cx[i0], p0y = cy[i0];
            float p1x = cx[i1], p1y = cy[i1];
            float p2x = cx[i2], p2y = cy[i2];
            float p3x = cx[i3], p3y = cy[i3];

            for (int s = 1; s <= stepsPerSeg; s++) {
                float t = (float) s / stepsPerSeg;
                float t2 = t * t;
                float t3 = t2 * t;

                float evalX = 0.5f * (
                        (2.0f * p1x) +
                        (-p0x + p2x) * t +
                        (2.0f * p0x - 5.0f * p1x + 4.0f * p2x - p3x) * t2 +
                        (-p0x + 3.0f * p1x - 3.0f * p2x + p3x) * t3
                );
                float evalY = 0.5f * (
                        (2.0f * p1y) +
                        (-p0y + p2y) * t +
                        (2.0f * p0y - 5.0f * p1y + 4.0f * p2y - p3y) * t2 +
                        (-p0y + 3.0f * p1y - 3.0f * p2y + p3y) * t3
                );
                output.lineTo(evalX, evalY);
                outPoints.add(new PointF(evalX, evalY));
            }
        }
        return output;
    }

    public static int extractDominantColor(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();

        SparseIntArray counts = new SparseIntArray();
        int step = Math.max(1, (int) Math.sqrt((w * h) / 25000.0)); // 최대 ~2.5만 픽셀 고속 샘플링 (0B 추가 할당)

        int bestKey = -1;
        int bestCount = 0;

        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                int c = bmp.getPixel(x, y);
                if ((c >>> 24) < 200) continue; // 올가미 외부 투명 픽셀 제외

                int r5 = (Color.red(c) >> 3) & 0x1F;
                int g5 = (Color.green(c) >> 3) & 0x1F;
                int b5 = (Color.blue(c) >> 3) & 0x1F;
                int key = (r5 << 10) | (g5 << 5) | b5;

                int cnt = counts.get(key, 0) + 1;
                counts.put(key, cnt);
                if (cnt > bestCount) {
                    bestCount = cnt;
                    bestKey = key;
                }
            }
        }

        if (bestKey < 0) return Color.WHITE;

        // 최빈 버킷에 속하는 픽셀들의 정확한 평균 RGB 계산 (오차 없는 자연스러운 배경색)
        long sumR = 0, sumG = 0, sumB = 0;
        int matchCount = 0;
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                int c = bmp.getPixel(x, y);
                if ((c >>> 24) < 200) continue;
                int r5 = (Color.red(c) >> 3) & 0x1F;
                int g5 = (Color.green(c) >> 3) & 0x1F;
                int b5 = (Color.blue(c) >> 3) & 0x1F;
                int key = (r5 << 10) | (g5 << 5) | b5;
                if (key == bestKey) {
                    sumR += Color.red(c);
                    sumG += Color.green(c);
                    sumB += Color.blue(c);
                    matchCount++;
                }
            }
        }

        if (matchCount <= 0) return Color.WHITE;
        return Color.rgb((int) (sumR / matchCount), (int) (sumG / matchCount), (int) (sumB / matchCount));
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/InkShapeRecognizer.java` (717 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import java.util.ArrayList;
import java.util.List;

/**
 * GNFL NOTE V2.0 - 보정펜 공통 도형 판별기 (원 / 타원 / 삼각형 / 사각형 / 직선).
 * Android 의존성이 없는 순수 기하 연산.
 * - PCA 주축 피팅 기반 원/타원 자동 타협 보정 (종횡비 <= 1.25 원, > 1.25 타원, ±12° 수평/수직 스냅)
 * - 꼭짓점(꺾임) 검출 기반 삼각형(3꼭짓점) 및 사각형(4꼭짓점) 판별 지원
 * - 사각형은 직각에 가까우면 반듯한 직사각형(수평/수직 정렬 포함),
 *   사다리꼴/평행사변형처럼 의도적으로 꺾은 경우 4개 꼭짓점 그대로 유지
 */
final class InkShapeRecognizer {
    enum Kind { CIRCLE, ELLIPSE, TRIANGLE, RECTANGLE }

    private static final float CIRCLE_ELLIPSE_ASPECT_THRESHOLD = 1.25f;
    private static final float MAX_ELLIPSE_ASPECT = 5.5f;
    private static final double ELLIPSE_AXIS_SNAP_DEG = 12.0;

    static final class Shape {
        final Kind kind;
        final float centerX, centerY, radius;
        final float radiusX, radiusY, angleRad;
        final float[] corners; // 다각형 꼭짓점 [x0, y0, x1, y1, ...]
        final float confidence;

        private Shape(Kind type, float cx, float cy, float r, float[] vertices, float score) {
            kind = type;
            centerX = cx;
            centerY = cy;
            radius = r;
            radiusX = r;
            radiusY = r;
            angleRad = 0f;
            corners = vertices;
            confidence = score;
        }

        private Shape(Kind type, float cx, float cy, float rx, float ry, float angle, float score) {
            kind = type;
            centerX = cx;
            centerY = cy;
            radius = (rx + ry) * 0.5f;
            radiusX = rx;
            radiusY = ry;
            angleRad = angle;
            corners = null;
            confidence = score;
        }
    }

    private static final class EllipseFit {
        float cx, cy, rx, ry, angleRad;
        float aspect, normError, perimeterRatio;
        boolean valid;
    }

    private static final float PI = (float) Math.PI;
    private InkShapeRecognizer() { }

    static Shape detectClosed(float[] xy, int count, float scale) {
        if (xy == null || count < 9 || scale <= 0) return null;

        float sx = xy[0], sy = xy[1];
        float minX = sx, maxX = sx, minY = sy, maxY = sy;
        float length = 0f;
        int farthest = 0;
        float farthestSq = 0f;
        for (int i = 0; i < count; i++) {
            float x = xy[i * 2], y = xy[i * 2 + 1];
            minX = Math.min(minX, x); maxX = Math.max(maxX, x);
            minY = Math.min(minY, y); maxY = Math.max(maxY, y);
            float fromStart = (x - sx) * (x - sx) + (y - sy) * (y - sy);
            if (fromStart > farthestSq) { farthestSq = fromStart; farthest = i; }
            if (i > 0) length += (float) Math.hypot(x - xy[(i - 1) * 2], y - xy[(i - 1) * 2 + 1]);
        }

        float width = maxX - minX, height = maxY - minY;
        float shortSide = Math.min(width, height);
        float diag = (float) Math.hypot(width, height);
        float farthestDistance = (float) Math.sqrt(farthestSq);

        // 작은 숫자 0, 괄호, 첨자, 손가락 흔들림을 도형으로 오인하지 않는다.
        if (shortSide * scale < 42f || farthestDistance * scale < 64f || length * scale < 160f) return null;

        float ex = xy[(count - 1) * 2], ey = xy[(count - 1) * 2 + 1];
        float closure = (float) Math.hypot(ex - sx, ey - sy) * scale;
        float closureTolerance = Math.max(24f, Math.min(95f, shortSide * scale * 0.28f));
        if (closure > closureTolerance) return null;

        // 1. 원(Circle) / 타원(Ellipse) 후보 평가 (PCA 주축 피팅 + 원/타원 자동 타협)
        float fx = xy[farthest * 2], fy = xy[farthest * 2 + 1];
        float cx = (sx + fx) * 0.5f, cy = (sy + fy) * 0.5f;
        float radius = farthestDistance * 0.5f;
        float circleError = 0f;
        for (int i = 0; i < count; i++) {
            float x = xy[i * 2], y = xy[i * 2 + 1];
            circleError += (float) Math.abs(Math.hypot(x - cx, y - cy) - radius);
        }
        circleError = circleError / count / Math.max(1f, radius);
        float circlePerimeter = 2f * PI * radius;
        float circleRatio = length / Math.max(1f, circlePerimeter);

        EllipseFit efit = fitEllipseInternal(xy, count, length);
        boolean curveOk = false;
        boolean curveIsEllipse = false;
        float curveError = Float.POSITIVE_INFINITY;
        float curveCx = cx, curveCy = cy, curveR = radius;

        if (efit.valid && efit.ry * scale >= 18f && efit.aspect <= MAX_ELLIPSE_ASPECT
                && efit.perimeterRatio >= 0.73f && efit.perimeterRatio <= 1.45f) {
            if (efit.aspect <= CIRCLE_ELLIPSE_ASPECT_THRESHOLD) {
                // 장단축 비율이 1.25 이하: 사용자가 원을 의도한 것으로 타협 -> 정원(Circle)으로 보정
                boolean strictCircle = circleError <= 0.115f && circleRatio >= 0.73f && circleRatio <= 1.43f;
                if (strictCircle || efit.normError <= 0.125f) {
                    curveOk = true;
                    curveIsEllipse = false;
                    curveCx = efit.cx;
                    curveCy = efit.cy;
                    curveR = (efit.rx + efit.ry) * 0.5f;
                    curveError = Math.min(circleError, efit.normError);
                }
            } else if (efit.normError <= 0.125f) {
                // 장단축 비율이 1.25 초과 ~ 5.5 이하: 의도적 타원(Ellipse)으로 보정
                curveOk = true;
                curveIsEllipse = true;
                curveError = efit.normError;
            }
        } else if (circleError <= 0.115f && circleRatio >= 0.73f && circleRatio <= 1.43f
                && Math.max(width, height) / Math.max(1f, shortSide) <= CIRCLE_ELLIPSE_ASPECT_THRESHOLD) {
            curveOk = true;
            curveIsEllipse = false;
            curveError = circleError;
        }

        // 2. 꺾임(꼭짓점) 기반 삼각형 / 사각형 후보 검출
        float[] triCorners = null;
        float triError = Float.POSITIVE_INFINITY;
        float[] quadCorners = null;
        float quadError = Float.POSITIVE_INFINITY;

        float[] epsRatios = new float[] { 0.048f, 0.062f, 0.078f, 0.095f };
        for (float epsRatio : epsRatios) {
            float[] verts = extractClosedPolygonVertices(xy, count, diag * epsRatio, shortSide);
            if (verts == null) continue;
            int n = verts.length / 2;
            if (n == 3) {
                float err = evaluatePolygonFit(xy, count, verts, shortSide, length);
                if (err < triError && hasDistinctCorners(verts, 145f, 2)) {
                    triError = err;
                    triCorners = verts;
                }
            } else if (n == 4) {
                if (isConvexQuad(verts)) {
                    float err = evaluatePolygonFit(xy, count, verts, shortSide, length);
                    if (err < quadError && hasDistinctCorners(verts, 148f, 3)) {
                        quadError = err;
                        quadCorners = verts;
                    }
                }
            }
        }

        // 3. 기존 회전 직사각형 피팅 후보 (꼭짓점이 약간 둥글게 그려진 직사각형 보조)
        float rotRectError = Float.POSITIVE_INFINITY;
        float[] rotRectCorners = null;
        for (int a = 0; a < 18; a++) {
            double angle = a * Math.PI / 36.0;
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            float lowU = Float.POSITIVE_INFINITY, highU = Float.NEGATIVE_INFINITY;
            float lowV = Float.POSITIVE_INFINITY, highV = Float.NEGATIVE_INFINITY;
            for (int i = 0; i < count; i++) {
                float x = xy[i * 2], y = xy[i * 2 + 1];
                float u = x * cos + y * sin, v = -x * sin + y * cos;
                lowU = Math.min(lowU, u); highU = Math.max(highU, u);
                lowV = Math.min(lowV, v); highV = Math.max(highV, v);
            }
            float du = highU - lowU, dv = highV - lowV;
            if (Math.min(du, dv) * scale < 42f || Math.max(du, dv) / Math.max(1f, Math.min(du, dv)) > 7f) continue;
            float perimeter = 2f * (du + dv);
            if (length / perimeter < 0.75f || length / perimeter > 1.46f) continue;

            int stride = Math.max(3, count / 26);
            int aligned = 0, observed = 0;
            for (int i = stride; i < count - stride; i += Math.max(1, stride / 2)) {
                float tx = xy[(i + stride) * 2] - xy[(i - stride) * 2];
                float ty = xy[(i + stride) * 2 + 1] - xy[(i - stride) * 2 + 1];
                float tlen = (float) Math.hypot(tx, ty);
                if (tlen < 1f) continue;
                float uDir = (tx * cos + ty * sin) / tlen;
                float vDir = (-tx * sin + ty * cos) / tlen;
                if (Math.max(Math.abs(uDir), Math.abs(vDir)) >= 0.94f) aligned++;
                observed++;
            }
            if (observed < 8 || aligned < observed * 0.56f) continue;

            float error = 0f;
            int[] edges = new int[4];
            for (int i = 0; i < count; i++) {
                float x = xy[i * 2], y = xy[i * 2 + 1];
                float u = x * cos + y * sin, v = -x * sin + y * cos;
                float d0 = u - lowU, d1 = highU - u, d2 = v - lowV, d3 = highV - v;
                float d = Math.min(Math.min(d0, d1), Math.min(d2, d3));
                error += d;
                float tolerance = Math.min(du, dv) * 0.10f;
                if (d <= tolerance) {
                    if (d == d0) edges[0]++; else if (d == d1) edges[1]++;
                    else if (d == d2) edges[2]++; else edges[3]++;
                }
            }
            if (edges[0] < 3 || edges[1] < 3 || edges[2] < 3 || edges[3] < 3) continue;
            error /= count * Math.min(du, dv);
            if (error < rotRectError) {
                rotRectError = error;
                rotRectCorners = new float[8];
                float[] us = { lowU, highU, highU, lowU };
                float[] vs = { lowV, lowV, highV, highV };
                for (int j = 0; j < 4; j++) {
                    rotRectCorners[j * 2] = us[j] * cos - vs[j] * sin;
                    rotRectCorners[j * 2 + 1] = us[j] * sin + vs[j] * cos;
                }
            }
        }

        // 4. 사각형 최종 후보 정리:
        //    - 직각에 가까운 사각형이면 깔끔한 직사각형(수평/수직 정렬)으로 보정
        //    - 사다리꼴/평행사변형 등 의도적 비직각 사각형이면 4꼭짓점 그대로 유지
        float bestRectError = Float.POSITIVE_INFINITY;
        float[] bestRectCorners = null;
        if (quadCorners != null && quadError <= 0.082f) {
            if (isNearlyRightAngledQuad(quadCorners) && rotRectCorners != null && rotRectError <= 0.095f) {
                bestRectCorners = snapRectToAxisIfClose(rotRectCorners);
                bestRectError = Math.min(quadError, rotRectError);
            } else if (isNearlyRightAngledQuad(quadCorners)) {
                bestRectCorners = regularizeToRectangle(quadCorners);
                bestRectError = quadError;
            } else {
                bestRectCorners = alignPolygonBaselineIfClose(quadCorners, 10.0f);
                bestRectError = quadError;
            }
        } else if (rotRectCorners != null && rotRectError <= 0.082f) {
            bestRectCorners = snapRectToAxisIfClose(rotRectCorners);
            bestRectError = rotRectError;
        }

        boolean triOk = (triCorners != null && triError <= 0.082f);
        boolean rectOk = (bestRectCorners != null && bestRectError <= 0.085f);

        // 5. 원/타원 vs 삼각형 vs 사각형 경쟁 판정
        if (triOk && (!rectOk || triError <= bestRectError * 0.96f) && (!curveOk || triError <= curveError * 1.05f)) {
            return new Shape(Kind.TRIANGLE, 0, 0, 0, alignPolygonBaselineIfClose(triCorners, 10.0f), triError);
        }
        if (rectOk && (!curveOk || bestRectError <= curveError * 0.98f)) {
            return new Shape(Kind.RECTANGLE, 0, 0, 0, bestRectCorners, bestRectError);
        }
        if (curveOk) {
            if (curveIsEllipse) {
                return new Shape(Kind.ELLIPSE, efit.cx, efit.cy, efit.rx, efit.ry, efit.angleRad, curveError);
            }
            return new Shape(Kind.CIRCLE, curveCx, curveCy, curveR, null, curveError);
        }
        return null;
    }

    /**
     * 닫힌 궤적이 detectClosed() 임계값에 미세하게 못 미칠 때의 보조 원/타원 추정기.
     * PCA 주축 피팅으로 종횡비 <= 1.25는 원, 1.25 초과 ~ 5.5 이하는 타원으로 판별합니다.
     */
    static Shape fitFallbackCircleOrEllipse(float[] xy, int count) {
        if (xy == null || count < 8) return null;
        float length = 0f;
        for (int i = 1; i < count; i++) {
            length += (float) Math.hypot(xy[i * 2] - xy[(i - 1) * 2], xy[i * 2 + 1] - xy[(i - 1) * 2 + 1]);
        }
        EllipseFit efit = fitEllipseInternal(xy, count, length);
        if (!efit.valid || efit.ry < 15f) return null;
        if (efit.aspect > CIRCLE_ELLIPSE_ASPECT_THRESHOLD && efit.aspect <= MAX_ELLIPSE_ASPECT) {
            return new Shape(Kind.ELLIPSE, efit.cx, efit.cy, efit.rx, efit.ry, efit.angleRad, efit.normError);
        }
        float r = (efit.rx + efit.ry) * 0.5f;
        if (r < 15f) return null;
        return new Shape(Kind.CIRCLE, efit.cx, efit.cy, r, null, efit.normError);
    }

    /**
     * 선분 길이 가중 PCA(주성분 분석)로 타원의 중심, 장축/단축 반지름, 회전각을 피팅합니다.
     * - 멈춤 구간의 중복 점 뭉침에 영향을 받지 않도록 선분 길이 가중치를 적용
     * - 회전각이 수평(0°)/수직(90°)에서 ±12° 이내이면 반듯하게 스냅, 그 이상은 의도된 기울기 보존
     */
    private static EllipseFit fitEllipseInternal(float[] xy, int count, float length) {
        EllipseFit out = new EllipseFit();
        if (xy == null || count < 6) return out;

        double sumW = 0.0, mx = 0.0, my = 0.0;
        for (int i = 1; i < count; i++) {
            double x0 = xy[(i - 1) * 2], y0 = xy[(i - 1) * 2 + 1];
            double x1 = xy[i * 2], y1 = xy[i * 2 + 1];
            double w = Math.hypot(x1 - x0, y1 - y0);
            if (w < 1e-4) continue;
            mx += 0.5 * (x0 + x1) * w;
            my += 0.5 * (y0 + y1) * w;
            sumW += w;
        }
        if (sumW < 1.0) return out;
        mx /= sumW;
        my /= sumW;

        double sxx = 0.0, syy = 0.0, sxy = 0.0;
        for (int i = 1; i < count; i++) {
            double x0 = xy[(i - 1) * 2], y0 = xy[(i - 1) * 2 + 1];
            double x1 = xy[i * 2], y1 = xy[i * 2 + 1];
            double w = Math.hypot(x1 - x0, y1 - y0);
            if (w < 1e-4) continue;
            double dx = 0.5 * (x0 + x1) - mx;
            double dy = 0.5 * (y0 + y1) - my;
            sxx += w * dx * dx;
            syy += w * dy * dy;
            sxy += w * dx * dy;
        }

        double theta = 0.5 * Math.atan2(2.0 * sxy, sxx - syy);
        double deg = Math.toDegrees(theta);
        if (Math.abs(deg) <= ELLIPSE_AXIS_SNAP_DEG) {
            theta = 0.0;
        } else if (Math.abs(Math.abs(deg) - 90.0) <= ELLIPSE_AXIS_SNAP_DEG) {
            theta = (deg >= 0.0) ? (Math.PI * 0.5) : (-Math.PI * 0.5);
        }

        double cos = Math.cos(theta), sin = Math.sin(theta);
        double minU = Double.POSITIVE_INFINITY, maxU = Double.NEGATIVE_INFINITY;
        double minV = Double.POSITIVE_INFINITY, maxV = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < count; i++) {
            double dx = xy[i * 2] - mx;
            double dy = xy[i * 2 + 1] - my;
            double u = dx * cos + dy * sin;
            double v = -dx * sin + dy * cos;
            if (u < minU) minU = u;
            if (u > maxU) maxU = u;
            if (v < minV) minV = v;
            if (v > maxV) maxV = v;
        }

        double cu = 0.5 * (minU + maxU);
        double cv = 0.5 * (minV + maxV);
        double ecx = mx + cu * cos - cv * sin;
        double ecy = my + cu * sin + cv * cos;
        double rx = 0.5 * (maxU - minU);
        double ry = 0.5 * (maxV - minV);
        if (rx < 1.0 || ry < 1.0) return out;

        if (ry > rx) {
            double tmp = rx;
            rx = ry;
            ry = tmp;
            theta += Math.PI * 0.5;
            if (theta > Math.PI * 0.5) theta -= Math.PI;
            if (theta <= -Math.PI * 0.5) theta += Math.PI;
            cos = Math.cos(theta);
            sin = Math.sin(theta);
        }

        double errSum = 0.0;
        for (int i = 1; i < count; i++) {
            double x0 = xy[(i - 1) * 2], y0 = xy[(i - 1) * 2 + 1];
            double x1 = xy[i * 2], y1 = xy[i * 2 + 1];
            double w = Math.hypot(x1 - x0, y1 - y0);
            if (w < 1e-4) continue;
            double dx = 0.5 * (x0 + x1) - ecx;
            double dy = 0.5 * (y0 + y1) - ecy;
            double u = (dx * cos + dy * sin) / rx;
            double v = (-dx * sin + dy * cos) / ry;
            double normR = Math.hypot(u, v);
            errSum += w * Math.abs(normR - 1.0);
        }

        double hSum = rx + ry;
        double ellPerim = Math.PI * (3.0 * hSum - Math.sqrt(Math.max(0.0, (3.0 * rx + ry) * (rx + 3.0 * ry))));
        out.cx = (float) ecx;
        out.cy = (float) ecy;
        out.rx = (float) rx;
        out.ry = (float) ry;
        out.angleRad = (float) theta;
        out.aspect = (float) (rx / Math.max(1.0, ry));
        out.normError = (float) (errSum / sumW);
        out.perimeterRatio = (float) (length / Math.max(1.0, ellPerim));
        out.valid = true;
        return out;
    }

    /**
     * 닫힌 궤적에서 시작점/끝점 위치(변 중간 시작 포함)에 무관하게
     * 진짜 꺾임 꼭짓점을 추출합니다.
     */
    private static float[] extractClosedPolygonVertices(float[] xy, int count, float epsilon, float shortSide) {
        if (count < 9) return null;

        // 1. 무게중심에서 가장 먼 점 idxA를 찾아 첫 분할 꼭짓점으로 설정
        float mx = 0f, my = 0f;
        for (int i = 0; i < count; i++) {
            mx += xy[i * 2];
            my += xy[i * 2 + 1];
        }
        mx /= count;
        my /= count;

        int idxA = 0;
        float maxD = -1f;
        for (int i = 0; i < count; i++) {
            float dx = xy[i * 2] - mx, dy = xy[i * 2 + 1] - my;
            float d = dx * dx + dy * dy;
            if (d > maxD) { maxD = d; idxA = i; }
        }

        // idxA에서 시작하도록 순환 배열 재정렬 (시작/끝 이음새를 꼭짓점에 고정)
        float[] ring = new float[(count + 1) * 2];
        for (int i = 0; i < count; i++) {
            int src = (idxA + i) % count;
            ring[i * 2] = xy[src * 2];
            ring[i * 2 + 1] = xy[src * 2 + 1];
        }
        ring[count * 2] = ring[0];
        ring[count * 2 + 1] = ring[1];

        // idxA에서 가장 먼 점 idxB를 찾아 두 구간(0..idxB, idxB..count)으로 나눠 RDP 적용
        int idxB = count / 2;
        maxD = -1f;
        for (int i = 1; i < count; i++) {
            float dx = ring[i * 2] - ring[0], dy = ring[i * 2 + 1] - ring[1];
            float d = dx * dx + dy * dy;
            if (d > maxD) { maxD = d; idxB = i; }
        }
        if (idxB <= 1 || idxB >= count - 1) return null;

        List<Integer> part1 = new ArrayList<Integer>();
        part1.add(0);
        rdpSub(ring, 0, idxB, epsilon, part1);
        part1.add(idxB);

        List<Integer> part2 = new ArrayList<Integer>();
        part2.add(idxB);
        rdpSub(ring, idxB, count, epsilon, part2);
        part2.add(count);

        List<float[]> verts = new ArrayList<float[]>();
        for (int i = 0; i < part1.size(); i++) {
            int idx = part1.get(i);
            verts.add(new float[] { ring[idx * 2], ring[idx * 2 + 1] });
        }
        // part2의 첫 점(idxB)과 끝 점(count==0)은 중복이므로 제외
        for (int i = 1; i < part2.size() - 1; i++) {
            int idx = part2.get(i);
            verts.add(new float[] { ring[idx * 2], ring[idx * 2 + 1] });
        }

        // 근접 중복 점 및 일직선에 가까운(내각 > 152도) 점 반복 제거
        float minEdge = Math.max(18f, shortSide * 0.16f);
        boolean changed = true;
        int guard = 0;
        while (changed && verts.size() >= 3 && guard++ < 16) {
            changed = false;
            int n = verts.size();
            for (int i = 0; i < n; i++) {
                float[] prev = verts.get((i - 1 + n) % n);
                float[] cur = verts.get(i);
                float[] next = verts.get((i + 1) % n);
                float dPrev = (float) Math.hypot(cur[0] - prev[0], cur[1] - prev[1]);
                float dNext = (float) Math.hypot(next[0] - cur[0], next[1] - cur[1]);
                if (dPrev < minEdge || dNext < minEdge) {
                    verts.remove(i);
                    changed = true;
                    break;
                }
                float angleDeg = interiorAngleDeg(prev, cur, next);
                if (angleDeg > 152f) {
                    verts.remove(i);
                    changed = true;
                    break;
                }
            }
        }

        if (verts.size() < 3 || verts.size() > 4) return null;
        float[] out = new float[verts.size() * 2];
        for (int i = 0; i < verts.size(); i++) {
            out[i * 2] = verts.get(i)[0];
            out[i * 2 + 1] = verts.get(i)[1];
        }
        return out;
    }

    private static void rdpSub(float[] pts, int start, int end, float epsilon, List<Integer> out) {
        if (end <= start + 1) return;
        float ax = pts[start * 2], ay = pts[start * 2 + 1];
        float bx = pts[end * 2], by = pts[end * 2 + 1];
        float maxDist = -1f;
        int maxIdx = -1;
        for (int i = start + 1; i < end; i++) {
            float d = pointToSegmentDist(pts[i * 2], pts[i * 2 + 1], ax, ay, bx, by);
            if (d > maxDist) {
                maxDist = d;
                maxIdx = i;
            }
        }
        if (maxIdx != -1 && maxDist > epsilon) {
            rdpSub(pts, start, maxIdx, epsilon, out);
            out.add(maxIdx);
            rdpSub(pts, maxIdx, end, epsilon, out);
        }
    }

    private static float evaluatePolygonFit(float[] xy, int count, float[] verts, float shortSide, float strokeLen) {
        int n = verts.length / 2;
        float polyPerim = 0f;
        for (int j = 0; j < n; j++) {
            int nxt = (j + 1) % n;
            float sideLen = (float) Math.hypot(verts[nxt * 2] - verts[j * 2], verts[nxt * 2 + 1] - verts[j * 2 + 1]);
            if (sideLen < shortSide * 0.22f) return Float.POSITIVE_INFINITY;
            polyPerim += sideLen;
        }
        float perimRatio = strokeLen / Math.max(1f, polyPerim);
        if (perimRatio < 0.76f || perimRatio > 1.42f) return Float.POSITIVE_INFINITY;

        int[] edgeHits = new int[n];
        float totalDist = 0f;
        float hitTol = Math.max(12f, shortSide * 0.12f);
        for (int i = 0; i < count; i++) {
            float px = xy[i * 2], py = xy[i * 2 + 1];
            float bestD = Float.POSITIVE_INFINITY;
            int bestEdge = 0;
            for (int j = 0; j < n; j++) {
                int nxt = (j + 1) % n;
                float d = pointToSegmentDist(px, py, verts[j * 2], verts[j * 2 + 1], verts[nxt * 2], verts[nxt * 2 + 1]);
                if (d < bestD) {
                    bestD = d;
                    bestEdge = j;
                }
            }
            totalDist += bestD;
            if (bestD <= hitTol) {
                edgeHits[bestEdge]++;
            }
        }
        for (int j = 0; j < n; j++) {
            if (edgeHits[j] < 2) return Float.POSITIVE_INFINITY;
        }
        return totalDist / (count * Math.max(1f, shortSide));
    }

    private static boolean hasDistinctCorners(float[] verts, float maxAngleDeg, int minSharpCount) {
        int n = verts.length / 2;
        int sharp = 0;
        for (int i = 0; i < n; i++) {
            float[] prev = new float[] { verts[((i - 1 + n) % n) * 2], verts[((i - 1 + n) % n) * 2 + 1] };
            float[] cur = new float[] { verts[i * 2], verts[i * 2 + 1] };
            float[] next = new float[] { verts[((i + 1) % n) * 2], verts[((i + 1) % n) * 2 + 1] };
            float ang = interiorAngleDeg(prev, cur, next);
            if (ang <= maxAngleDeg && ang >= 18f) sharp++;
        }
        return sharp >= minSharpCount;
    }

    private static boolean isConvexQuad(float[] v) {
        if (v == null || v.length != 8) return false;
        float sign = 0f;
        for (int i = 0; i < 4; i++) {
            int i1 = (i + 1) % 4;
            int i2 = (i + 2) % 4;
            float dx1 = v[i1 * 2] - v[i * 2], dy1 = v[i1 * 2 + 1] - v[i * 2 + 1];
            float dx2 = v[i2 * 2] - v[i1 * 2], dy2 = v[i2 * 2 + 1] - v[i1 * 2 + 1];
            float cross = dx1 * dy2 - dy1 * dx2;
            if (Math.abs(cross) < 1e-2f) return false;
            if (sign == 0f) sign = cross;
            else if (sign * cross < 0f) return false;
        }
        return true;
    }

    private static boolean isNearlyRightAngledQuad(float[] v) {
        if (v == null || v.length != 8) return false;
        for (int i = 0; i < 4; i++) {
            float[] prev = new float[] { v[((i + 3) % 4) * 2], v[((i + 3) % 4) * 2 + 1] };
            float[] cur = new float[] { v[i * 2], v[i * 2 + 1] };
            float[] next = new float[] { v[((i + 1) % 4) * 2], v[((i + 1) % 4) * 2 + 1] };
            float ang = interiorAngleDeg(prev, cur, next);
            if (ang < 68f || ang > 112f) return false;
        }
        return true;
    }

    private static float[] regularizeToRectangle(float[] v) {
        float dx = v[2] - v[0], dy = v[3] - v[1];
        double angle = Math.atan2(dy, dx);
        double deg = Math.toDegrees(angle);
        // 수평/수직 기준선과 10도 이내면 똑바로 세워 정렬, 10도 초과로 일부러 기울여 그리면 그 각도 유지
        double snappedDeg = Math.round(deg / 90.0) * 90.0;
        if (Math.abs(deg - snappedDeg) <= 10.0) {
            angle = Math.toRadians(snappedDeg);
        }
        float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
        float minU = Float.POSITIVE_INFINITY, maxU = Float.NEGATIVE_INFINITY;
        float minV = Float.POSITIVE_INFINITY, maxV = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < 4; i++) {
            float x = v[i * 2], y = v[i * 2 + 1];
            float u = x * cos + y * sin;
            float w = -x * sin + y * cos;
            minU = Math.min(minU, u); maxU = Math.max(maxU, u);
            minV = Math.min(minV, w); maxV = Math.max(maxV, w);
        }
        float[] out = new float[8];
        float[] us = { minU, maxU, maxU, minU };
        float[] vs = { minV, minV, maxV, maxV };
        for (int i = 0; i < 4; i++) {
            out[i * 2] = us[i] * cos - vs[i] * sin;
            out[i * 2 + 1] = us[i] * sin + vs[i] * cos;
        }
        return out;
    }

    /**
     * 삼각형/일반 사각형의 기준변이 수평(0°) 또는 수직(90°)과 snapDeg(±10°) 이내로 가까우면
     * 무게중심 기준으로 회전해 똑바로 세워줍니다.
     * 모든 변이 기준선에서 10°를 넘게 일부러 비스듬히 그려진 경우 원래 각도를 그대로 유지합니다.
     */
    private static float[] alignPolygonBaselineIfClose(float[] v, float snapDeg) {
        if (v == null || v.length < 6) return v;
        int n = v.length / 2;
        double bestAbsDelta = Double.POSITIVE_INFINITY;
        double bestDeltaRad = 0.0;
        for (int i = 0; i < n; i++) {
            int nxt = (i + 1) % n;
            double dx = v[nxt * 2] - v[i * 2];
            double dy = v[nxt * 2 + 1] - v[i * 2 + 1];
            double deg = Math.toDegrees(Math.atan2(dy, dx));
            double nearestAxis = Math.round(deg / 90.0) * 90.0;
            double delta = nearestAxis - deg;
            double absDelta = Math.abs(delta);
            if (absDelta < bestAbsDelta) {
                bestAbsDelta = absDelta;
                bestDeltaRad = Math.toRadians(delta);
            }
        }
        if (bestAbsDelta > snapDeg) {
            return v; // 일부러 각지게 기울여 그린 도형 -> 원래 각도 보존
        }

        float cx = 0f, cy = 0f;
        for (int i = 0; i < n; i++) {
            cx += v[i * 2];
            cy += v[i * 2 + 1];
        }
        cx /= n;
        cy /= n;

        float cos = (float) Math.cos(bestDeltaRad);
        float sin = (float) Math.sin(bestDeltaRad);
        float[] out = new float[v.length];
        for (int i = 0; i < n; i++) {
            float rx = v[i * 2] - cx;
            float ry = v[i * 2 + 1] - cy;
            out[i * 2] = cx + rx * cos - ry * sin;
            out[i * 2 + 1] = cy + rx * sin + ry * cos;
        }
        return out;
    }

    private static float[] snapRectToAxisIfClose(float[] v) {
        return regularizeToRectangle(v);
    }

    private static float interiorAngleDeg(float[] prev, float[] cur, float[] next) {
        float ax = prev[0] - cur[0], ay = prev[1] - cur[1];
        float bx = next[0] - cur[0], by = next[1] - cur[1];
        float la = (float) Math.hypot(ax, ay);
        float lb = (float) Math.hypot(bx, by);
        if (la < 1e-3f || lb < 1e-3f) return 180f;
        float dot = (ax * bx + ay * by) / (la * lb);
        dot = Math.max(-1f, Math.min(1f, dot));
        return (float) Math.toDegrees(Math.acos(dot));
    }

    private static float pointToSegmentDist(float px, float py, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        float lenSq = dx * dx + dy * dy;
        if (lenSq < 1e-4f) return (float) Math.hypot(px - ax, py - ay);
        float t = ((px - ax) * dx + (py - ay) * dy) / lenSq;
        if (t < 0f) t = 0f;
        else if (t > 1f) t = 1f;
        float projX = ax + t * dx;
        float projY = ay + t * dy;
        return (float) Math.hypot(px - projX, py - projY);
    }

    /** 충분히 길고 구부러짐이 적은 획만 직선으로 판정한다. */
    static boolean looksStraight(float[] xy, int count, float scale) {
        if (xy == null || count < 4) return false;
        float x0 = xy[0], y0 = xy[1];
        float x1 = xy[(count - 1) * 2], y1 = xy[(count - 1) * 2 + 1];
        float dx = x1 - x0, dy = y1 - y0;
        float span = (float) Math.hypot(dx, dy);
        if (span * scale < 88f) return false;
        float pathLength = 0f, totalError = 0f, maxError = 0f;
        int stride = Math.max(2, count / 32), previous = 0;
        for (int i = 1; i < count; i++) {
            float x = xy[i * 2], y = xy[i * 2 + 1];
            if (i == count - 1 || i - previous >= stride) {
                pathLength += (float) Math.hypot(x - xy[previous * 2], y - xy[previous * 2 + 1]);
                previous = i;
            }
            float distance = Math.abs(dx * (y - y0) - dy * (x - x0)) / span;
            totalError += distance;
            maxError = Math.max(maxError, distance);
        }
        return pathLength / span <= 1.12f && maxError / span <= 0.085f
                && totalError / (count - 1) / span <= 0.035f;
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/MainActivity.java` (1562 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Point;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.List;

/**
 * GNFLPDF — 완전 독립형 초고속 세로 스크롤 PDF 판서 앱 (GNFLNOTE 수준 툴바 + 순정 0.21ms 하드웨어 가속)
 */
public class MainActivity extends Activity {
    private static final String TAG = "GNFLPDF";
    private static final int REQ_OPEN_PDF = 2001;
    private static final int REQ_STORAGE_PERM = 2002;

    private static final int[] PALETTE = new int[] {
            0xFF111827, // 검정
            0xFFDC2626, // 빨강
            0xFFEA580C, // 주황
            0xFF15803D, // 초록
            0xFF1D4ED8, // 파랑
            0xFF6D28D9, // 보라
            0xFFDB2777  // 분홍
    };
    private static final float[] PEN_WIDTH_PRESETS = new float[] { 4f, 8f, 12f, 18f, 26f };
    private static final float[] HL_WIDTH_PRESETS = new float[] { 20f, 28f, 38f, 50f, 64f };
    private static final float PEN_MIN_PX = 3f, PEN_MAX_PX = 32f;
    private static final float HL_MIN_PX = 16f, HL_MAX_PX = 72f;
    private static final float[] ERASER_PRESETS = new float[] { 26f, 42f, 72f };
    private static final String[] ERASER_LABELS = new String[] { "소", "중", "대" };

    private static final int[] MARGIN_BG_COLORS = new int[] {
            0xFFF1F5F9, // 연회색 (기본)
            0xFFFFFFFF, // 순백
            0xFFFAF8F0, // 연미색
            0xFF1E293B  // 다크
    };
    private static final String[] MARGIN_BG_NAMES = new String[] {
            "밝은 연회색 (기본)", "순백 화이트", "따뜻한 연미색", "다크 칠판"
    };

    private HardwareInkAccelerator mAccelerator;
    private ScrollPdfSurfaceView mSurfaceView;
    private LinearLayout mWelcomeOverlay;
    private LinearLayout mBottomToolbar;
    private PopupWindow mActivePopup;

    private int mSelectedColorIdx = 0; // -1이면 커스텀 색상 선택됨
    private int mCustomColor = 0xFF0891B2; // 기본 청록 커스텀 슬롯
    private boolean mHasCustomColor = false;
    private float mCurrentPenWidthPx = 8f;
    private float mCurrentHlWidthPx = 36f;
    private int mEraserPresetIdx = 1; // 기본 중(42px)
    private int mMarginBgIdx = 0;
    private boolean mHasPdfLoaded = false;

    // 아이콘 + 라벨 툴바 버튼
    private ToolItem mBtnMenu, mBtnPdfOpen, mBtnLasso;
    private ToolItem mBtnSelect, mBtnPen, mBtnHighlighter, mBtnEraser, mBtnClean, mBtnMove;
    private ToolItem mBtnFitW, mBtnFitP, mBtnUndo, mBtnRedo;
    private ToolItem mBtnPre, mBtnNext;
    private TextView mTxtPageNum;
    private final View[] mColorDots = new View[PALETTE.length];
    private TextView mCustomColorBtn;

    private static class ToolItem {
        final LinearLayout container;
        final ImageView icon;
        final TextView label;

        ToolItem(LinearLayout container, ImageView icon, TextView label) {
            this.container = container;
            this.icon = icon;
            this.label = label;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        mAccelerator = new HardwareInkAccelerator();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(MARGIN_BG_COLORS[mMarginBgIdx]);

        mSurfaceView = new ScrollPdfSurfaceView(this);
        mSurfaceView.setHardwareAccelerator(mAccelerator);
        mSurfaceView.setPenColor(getActivePenColor());
        mSurfaceView.setPenWidthPx(mCurrentPenWidthPx);
        mSurfaceView.setHighlighterWidthPx(mCurrentHlWidthPx);
        mSurfaceView.setEraserBaseRadiusPx(ERASER_PRESETS[mEraserPresetIdx]);
        mSurfaceView.setHighlighter(false);
        mSurfaceView.setSmartPenEnabled(true);
        mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.MOVE);
        mSurfaceView.setHostCallback(new ScrollPdfSurfaceView.HostCallback() {
            @Override
            public void onFocusModeChanged(boolean active) {
                refreshToolbarVisuals();
            }

            @Override
            public void onPageChanged(int currentPage, int totalPages) {
                updatePageNavUI(currentPage, totalPages);
                if (mSurfaceView != null) {
                    PdfCacheManager.saveLastPageIndex(
                            MainActivity.this, mSurfaceView.getDisplayName(),
                            mSurfaceView.getLocalPdfPath(), currentPage);
                }
            }

            @Override
            public void onToolAutoChanged(ScrollPdfSurfaceView.ToolMode newMode) {
                refreshToolbarVisuals();
            }

            @Override
            public void onHistoryChanged(boolean canUndo, boolean canRedo) {
                updateUndoRedoIcons(canUndo, canRedo);
            }
        });
        root.addView(mSurfaceView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mWelcomeOverlay = buildWelcomeOverlay();
        root.addView(mWelcomeOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mBottomToolbar = buildBottomToolbar();
        FrameLayout.LayoutParams tbLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        tbLp.setMargins(dp(14), 0, dp(14), dp(10));
        root.addView(mBottomToolbar, tbLp);

        setContentView(root);
        hideSystemUi();
        requestStoragePermissionIfNeeded();

        mSurfaceView.post(new Runnable() {
            @Override
            public void run() {
                initHardwareAccelerator();
            }
        });

        refreshToolbarVisuals();
        updateUndoRedoIcons(false, false);
        handleIncomingIntent(getIntent());
    }

    private final GithubUpdateManager.OverlayHooks mOtaOverlayHooks = new GithubUpdateManager.OverlayHooks() {
        @Override
        public void onSuspendOverlay() {
            if (mSurfaceView != null) mSurfaceView.suspendHardwareOverlay();
        }

        @Override
        public void onRestoreOverlay() {
            restoreOverlayIfPenMode();
        }
    };

    private void initHardwareAccelerator() {
        if (mAccelerator == null || mSurfaceView == null) return;
        boolean ok = mAccelerator.init(3840, 2160);
        Point realSize = new Point();
        getWindowManager().getDefaultDisplay().getRealSize(realSize);
        int[] loc = new int[2];
        mSurfaceView.getLocationOnScreen(loc);
        mAccelerator.setViewMapping(loc[0], loc[1], realSize.x, realSize.y);
        if (!mHasPdfLoaded || mSurfaceView.getToolMode() != ScrollPdfSurfaceView.ToolMode.PEN) {
            mAccelerator.suspendOverlay();
        }
        Log.i(TAG, "Hardware accelerator ready=" + ok + " realDisplay=" + realSize.x + "x" + realSize.y);
    }

    private void requestStoragePermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[] {
                        android.Manifest.permission.READ_EXTERNAL_STORAGE,
                        android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                }, REQ_STORAGE_PERM);
            }
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        String extraPath = intent.getStringExtra("pdf_path");
        if (extraPath != null && !extraPath.isEmpty() && new File(extraPath).exists()) {
            File f = new File(extraPath);
            openPdfDocument(f.getAbsolutePath(), null, f.getName());
            return;
        }
        Uri data = intent.getData();
        if (data != null) {
            String name = resolveDisplayName(data);
            String path = "file".equalsIgnoreCase(data.getScheme()) ? data.getPath() : null;
            openPdfDocument(path, data, name);
        }
    }

    private void openPdfDocument(final String filePath, final Uri uri, final String displayName) {
        openPdfDocument(filePath, uri, displayName, true);
    }

    private void openPdfDocument(final String filePath, final Uri uri, final String displayName,
                                 final boolean showSaveCacheCheckbox) {
        if (mSurfaceView == null) return;
        dismissActivePopup();
        mSurfaceView.suspendHardwareOverlay();
        int lastPage = Math.max(0, PdfCacheManager.getLastPageIndex(this, displayName, filePath));
        new PdfPageSelectorDialog(this, filePath, uri, displayName, lastPage, showSaveCacheCheckbox,
                new PdfPageSelectorDialog.OnPageConfirmedListener() {
                    @Override
                    public void onPageConfirmed(int pageIndex, boolean saveToCache) {
                        openPdfDocumentAtPage(filePath, uri, displayName, pageIndex, saveToCache);
                    }

                    @Override
                    public void onCancelled() {
                        restoreOverlayIfPenMode();
                    }
                }).show();
    }

    private void openPdfDocumentAtPage(String filePath, Uri uri, String displayName,
                                       int startPage, boolean saveToCache) {
        if (mSurfaceView == null) return;
        dismissActivePopup();
        mSurfaceView.suspendHardwareOverlay();
        mHasPdfLoaded = true;
        if (mWelcomeOverlay != null) {
            mWelcomeOverlay.setVisibility(View.GONE);
        }
        // 사용자가 체크한 경우에만 최근 연 PDF 캐시(최대 3GB, LRU 자동 정리)에 저장
        if (saveToCache) {
            if (filePath != null && !filePath.isEmpty()) {
                File f = new File(filePath);
                if (f.exists()) PdfCacheManager.cacheFromFileAsync(this, f, displayName, null);
            } else if (uri != null) {
                PdfCacheManager.cacheFromUriAsync(this, uri, displayName, null);
            }
            Toast.makeText(this, "최근 파일 캐시에 저장됩니다.", Toast.LENGTH_SHORT).show();
        }
        mSurfaceView.openPdf(this, filePath, uri, displayName, Math.max(0, startPage));
        mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.PEN);
        refreshToolbarVisuals();
        updateUndoRedoIcons(false, false);
    }

    private void openPdfBrowser() {
        dismissActivePopup();
        if (mSurfaceView != null) mSurfaceView.suspendHardwareOverlay();
        PdfBrowserDialog browser = new PdfBrowserDialog(this, new PdfBrowserDialog.OnPdfSelectedListener() {
            @Override
            public void onPdfSelected(File file) {
                if (file != null && file.exists()) {
                    openPdfDocument(file.getAbsolutePath(), null, file.getName());
                }
            }

            @Override
            public void onOpenSystemPicker() {
                launchSystemPdfPicker();
            }
        });
        browser.show();
    }

    private void launchSystemPdfPicker() {
        dismissActivePopup();
        if (mSurfaceView != null) mSurfaceView.suspendHardwareOverlay();
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(intent, REQ_OPEN_PDF);
        } catch (Throwable t) {
            Toast.makeText(this, "파일 선택기를 열 수 없습니다.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_OPEN_PDF && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                try {
                    getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Throwable ignored) {}
                String name = resolveDisplayName(uri);
                openPdfDocument(null, uri, name);
            }
        }
    }

    private String resolveDisplayName(Uri uri) {
        if (uri == null) return "문서.pdf";
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            String p = uri.getPath();
            if (p != null) return new File(p).getName();
        }
        Cursor c = null;
        try {
            c = getContentResolver().query(uri, new String[] { OpenableColumns.DISPLAY_NAME }, null, null, null);
            if (c != null && c.moveToFirst()) {
                String n = c.getString(0);
                if (n != null && !n.isEmpty()) return n;
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) try { c.close(); } catch (Throwable ignored) {}
        }
        String last = uri.getLastPathSegment();
        return (last != null && !last.isEmpty()) ? last : "문서.pdf";
    }

    private void hideSystemUi() {
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
        restoreOverlayIfPenMode();
    }

    @Override
    protected void onPause() {
        super.onPause();
        dismissActivePopup();
        if (mSurfaceView != null) {
            mSurfaceView.suspendHardwareOverlay();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        dismissActivePopup();
        if (mSurfaceView != null) {
            try { mSurfaceView.closePdf(); } catch (Throwable ignored) {}
        }
        if (mAccelerator != null) {
            mAccelerator.destroy();
        }
    }

    @Override
    public void onBackPressed() {
        if (mActivePopup != null && mActivePopup.isShowing()) {
            dismissActivePopup();
            return;
        }
        if (mSurfaceView != null && mSurfaceView.isFocusActive()) {
            handleLassoToggle();
            return;
        }
        confirmAndExit();
    }

    private void dismissActivePopup() {
        if (mActivePopup != null) {
            try {
                if (mActivePopup.isShowing()) mActivePopup.dismiss();
            } catch (Throwable ignored) {}
            mActivePopup = null;
        }
    }

    // ─── 초기 안내 화면 ───────────────────────────────────────────────
    private LinearLayout buildWelcomeOverlay() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER);
        wrap.setBackgroundColor(Color.parseColor("#F1F5F9"));
        wrap.setClickable(true);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(44), dp(36), dp(44), dp(36));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.WHITE);
        cardBg.setCornerRadius(dp(24));
        cardBg.setStroke(dp(1), Color.parseColor("#CBD5E1"));
        card.setBackground(cardBg);
        card.setElevation(dp(12));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_launcher);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(64), dp(64));
        logoLp.bottomMargin = dp(12);
        card.addView(logo, logoLp);

        TextView title = new TextView(this);
        title.setText("GNFLPDF");
        title.setGravity(Gravity.CENTER);
        title.setTextColor(Color.parseColor("#0F172A"));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView sub = new TextView(this);
        sub.setText("초고속 4K 하드웨어 가속 세로 스크롤 PDF 판서");
        sub.setTextColor(Color.parseColor("#475569"));
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(6);
        subLp.bottomMargin = dp(24);
        card.addView(sub, subLp);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.CENTER);

        Button openBtn = new Button(this);
        openBtn.setText("📂  PDF 파일 열기");
        openBtn.setAllCaps(false);
        openBtn.setTextColor(Color.WHITE);
        openBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        openBtn.setTypeface(Typeface.DEFAULT_BOLD);
        openBtn.setPadding(dp(28), dp(13), dp(28), dp(13));
        GradientDrawable openBg = new GradientDrawable();
        openBg.setColor(Color.parseColor("#00A884"));
        openBg.setCornerRadius(dp(14));
        openBtn.setBackground(openBg);
        openBtn.setOnClickListener(v -> openPdfBrowser());
        btnRow.addView(openBtn);

        Button recentBtn = new Button(this);
        recentBtn.setText("🕘  최근 연 PDF");
        recentBtn.setAllCaps(false);
        recentBtn.setTextColor(Color.parseColor("#0F172A"));
        recentBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        recentBtn.setTypeface(Typeface.DEFAULT_BOLD);
        recentBtn.setPadding(dp(24), dp(13), dp(24), dp(13));
        GradientDrawable recBg = new GradientDrawable();
        recBg.setColor(Color.parseColor("#E2E8F0"));
        recBg.setCornerRadius(dp(14));
        recentBtn.setBackground(recBg);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.leftMargin = dp(12);
        recentBtn.setOnClickListener(v -> showRecentPdfDialog());
        btnRow.addView(recentBtn, rlp);

        card.addView(btnRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrap.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return wrap;
    }

    // ─── GNFLNOTE 수준 3단 플로팅 독 툴바 ────────────────────────────
    private LinearLayout buildBottomToolbar() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        // 1. 좌측 카드: 메뉴 / PDF 열기 / 올가미
        LinearLayout leftCard = createToolbarCard();

        mBtnMenu = createIconToolItem("메뉴", R.drawable.explore_edu_toolbar_menu);
        mBtnMenu.container.setOnClickListener(v -> showMainMenuPopup(mBtnMenu.container));
        leftCard.addView(mBtnMenu.container);

        mBtnPdfOpen = createIconToolItem("페이지", R.drawable.explore_edu_toolbar_list);
        mBtnPdfOpen.container.setOnClickListener(v -> showPageJumpDialog());
        leftCard.addView(mBtnPdfOpen.container);

        mBtnLasso = createIconToolItem("올가미", R.drawable.ic_lasso_tool);
        mBtnLasso.container.setOnClickListener(v -> handleLassoToggle());
        leftCard.addView(mBtnLasso.container);

        row.addView(leftCard);
        row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        // 2. 중앙 메인 카드: 선택 / 쓰기 / 형광펜 / 지우개 / 삭제 / 이동 | 7색 | 폭맞춤 / 쪽맞춤 | 실행취소 / 되돌리기
        LinearLayout centerCard = createToolbarCard();

        mBtnSelect = createIconToolItem("선택", R.drawable.explore_edu_toolbar_selection_normal);
        mBtnSelect.container.setOnClickListener(v -> {
            dismissActivePopup();
            if (mSurfaceView != null) mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.SELECT);
            refreshToolbarVisuals();
        });
        centerCard.addView(mBtnSelect.container);

        mBtnPen = createIconToolItem("쓰기", R.drawable.explore_edu_toolbar_pencil_normal);
        mBtnPen.container.setOnClickListener(v -> {
            if (mSurfaceView == null) return;
            boolean alreadyPen = (mSurfaceView.getToolMode() == ScrollPdfSurfaceView.ToolMode.PEN
                    && !mSurfaceView.isHighlighter());
            if (alreadyPen) {
                showPenSettingsPopup(mBtnPen.container);
            } else {
                dismissActivePopup();
                mSurfaceView.setHighlighter(false);
                mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.PEN);
                refreshToolbarVisuals();
            }
        });
        centerCard.addView(mBtnPen.container);

        mBtnHighlighter = createIconToolItem("형광펜", R.drawable.explore_edu_pen_highlight_normal);
        mBtnHighlighter.container.setOnClickListener(v -> {
            if (mSurfaceView == null) return;
            boolean alreadyHl = (mSurfaceView.getToolMode() == ScrollPdfSurfaceView.ToolMode.PEN
                    && mSurfaceView.isHighlighter());
            if (alreadyHl) {
                showPenSettingsPopup(mBtnHighlighter.container);
            } else {
                dismissActivePopup();
                mSurfaceView.setHighlighter(true);
                mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.PEN);
                refreshToolbarVisuals();
            }
        });
        centerCard.addView(mBtnHighlighter.container);

        mBtnEraser = createIconToolItem("지우개", R.drawable.explore_edu_toolbar_eraser_normal);
        mBtnEraser.container.setOnClickListener(v -> {
            if (mSurfaceView == null) return;
            if (mSurfaceView.getToolMode() == ScrollPdfSurfaceView.ToolMode.ERASER) {
                showEraserSettingsPopup(mBtnEraser.container);
            } else {
                dismissActivePopup();
                mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.ERASER);
                refreshToolbarVisuals();
            }
        });
        centerCard.addView(mBtnEraser.container);

        mBtnClean = createIconToolItem("삭제", R.drawable.explore_edu_toolbar_clear);
        mBtnClean.container.setOnClickListener(v -> handleCleanClick());
        centerCard.addView(mBtnClean.container);

        mBtnMove = createIconToolItem("이동", R.drawable.explore_edu_toolbar_roam_normal);
        mBtnMove.container.setOnClickListener(v -> {
            dismissActivePopup();
            if (mSurfaceView != null) mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.MOVE);
            refreshToolbarVisuals();
        });
        centerCard.addView(mBtnMove.container);

        centerCard.addView(createDivider());

        // GNFLNOTE 7색 퀵 팔레트
        int dotSize = dp(27);
        int dotGap = dp(3);
        for (int i = 0; i < PALETTE.length; i++) {
            final int idx = i;
            View dot = new View(this);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dotSize, dotSize);
            dlp.setMargins(dotGap, 0, dotGap, 0);
            dot.setOnClickListener(v -> {
                dismissActivePopup();
                mSelectedColorIdx = idx;
                if (mSurfaceView != null) {
                    mSurfaceView.setPenColor(PALETTE[idx]);
                    if (mSurfaceView.getToolMode() != ScrollPdfSurfaceView.ToolMode.PEN) {
                        mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.PEN);
                    }
                }
                refreshToolbarVisuals();
            });
            centerCard.addView(dot, dlp);
            mColorDots[i] = dot;
        }

        // 커스텀 색상 피커 버튼 (+)
        mCustomColorBtn = new TextView(this);
        mCustomColorBtn.setText("+");
        mCustomColorBtn.setGravity(Gravity.CENTER);
        mCustomColorBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        mCustomColorBtn.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams cclp = new LinearLayout.LayoutParams(dotSize, dotSize);
        cclp.setMargins(dotGap + dp(2), 0, dotGap, 0);
        mCustomColorBtn.setOnClickListener(v -> {
            dismissActivePopup();
            if (mHasCustomColor && mSelectedColorIdx != -1) {
                // 이미 고른 커스텀 색상이 있으면 1탭으로 즉시 전환 (다시 탭하면 피커 열기)
                mSelectedColorIdx = -1;
                applyActivePenColor();
            } else {
                openCustomColorPicker();
            }
        });
        mCustomColorBtn.setOnLongClickListener(v -> {
            dismissActivePopup();
            openCustomColorPicker();
            return true;
        });
        centerCard.addView(mCustomColorBtn, cclp);

        centerCard.addView(createDivider());

        mBtnFitW = createIconToolItem("폭맞춤", R.drawable.ic_fit_width);
        mBtnFitW.container.setOnClickListener(v -> {
            dismissActivePopup();
            if (mSurfaceView != null) {
                mSurfaceView.clearHardwareOverlayNow();
                mSurfaceView.fitWidth();
            }
        });
        centerCard.addView(mBtnFitW.container);

        mBtnFitP = createIconToolItem("쪽맞춤", R.drawable.ic_fit_page);
        mBtnFitP.container.setOnClickListener(v -> {
            dismissActivePopup();
            if (mSurfaceView != null) {
                mSurfaceView.clearHardwareOverlayNow();
                mSurfaceView.fitPage();
            }
        });
        centerCard.addView(mBtnFitP.container);

        centerCard.addView(createDivider());

        mBtnUndo = createIconToolItem("실행취소", R.drawable.explore_edu_toolbar_undo_disable);
        mBtnUndo.container.setOnClickListener(v -> {
            if (mSurfaceView != null && !mSurfaceView.undo()) {
                Toast.makeText(this, "되돌릴 판서가 없습니다.", Toast.LENGTH_SHORT).show();
            }
        });
        centerCard.addView(mBtnUndo.container);

        mBtnRedo = createIconToolItem("되돌리기", R.drawable.explore_edu_toolbar_redo_disable);
        mBtnRedo.container.setOnClickListener(v -> {
            if (mSurfaceView != null && !mSurfaceView.redo()) {
                Toast.makeText(this, "다시 실행할 판서가 없습니다.", Toast.LENGTH_SHORT).show();
            }
        });
        centerCard.addView(mBtnRedo.container);

        row.addView(centerCard);
        row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        // 3. 우측 페이지 카드: 이전쪽 / 1/344 / 다음쪽
        LinearLayout rightCard = createToolbarCard();

        mBtnPre = createIconToolItem("이전쪽", R.drawable.explore_edu_toolbar_prev_page_disable);
        mBtnPre.container.setOnClickListener(v -> {
            dismissActivePopup();
            if (mSurfaceView != null) {
                mSurfaceView.clearHardwareOverlayNow();
                int c = mSurfaceView.getCurrentPageIndex();
                if (c > 0) mSurfaceView.jumpToPage(c - 1);
            }
        });
        rightCard.addView(mBtnPre.container);

        mTxtPageNum = new TextView(this);
        mTxtPageNum.setText("0 / 0");
        mTxtPageNum.setTextColor(Color.parseColor("#0F172A"));
        mTxtPageNum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        mTxtPageNum.setTypeface(Typeface.DEFAULT_BOLD);
        mTxtPageNum.setGravity(Gravity.CENTER);
        mTxtPageNum.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable pageBg = new GradientDrawable();
        pageBg.setColor(Color.parseColor("#F1F5F9"));
        pageBg.setCornerRadius(dp(10));
        mTxtPageNum.setBackground(pageBg);
        mTxtPageNum.setOnClickListener(v -> showPageJumpDialog());
        rightCard.addView(mTxtPageNum);

        mBtnNext = createIconToolItem("다음쪽", R.drawable.explore_edu_toolbar_next_page_disable);
        mBtnNext.container.setOnClickListener(v -> {
            dismissActivePopup();
            if (mSurfaceView != null) {
                mSurfaceView.clearHardwareOverlayNow();
                int c = mSurfaceView.getCurrentPageIndex();
                if (c < mSurfaceView.getPageCount() - 1) mSurfaceView.jumpToPage(c + 1);
            }
        });
        rightCard.addView(mBtnNext.container);

        row.addView(rightCard);
        return row;
    }

    private int getActivePenColor() {
        if (mSelectedColorIdx >= 0 && mSelectedColorIdx < PALETTE.length) {
            return PALETTE[mSelectedColorIdx];
        }
        return mCustomColor;
    }

    private void applyActivePenColor() {
        if (mSurfaceView != null) {
            mSurfaceView.setPenColor(getActivePenColor());
            if (mSurfaceView.getToolMode() != ScrollPdfSurfaceView.ToolMode.PEN) {
                mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.PEN);
            }
        }
        refreshToolbarVisuals();
    }

    private void openCustomColorPicker() {
        dismissActivePopup();
        if (mSurfaceView != null) mSurfaceView.suspendHardwareOverlay();
        new ColorPickerDialog(this, getActivePenColor(), new ColorPickerDialog.OnColorSelectedListener() {
            @Override
            public void onColorSelected(int color) {
                mCustomColor = color;
                mHasCustomColor = true;
                mSelectedColorIdx = -1;
                applyActivePenColor();
                restoreOverlayIfPenMode();
            }

            @Override
            public void onCancelled() {
                restoreOverlayIfPenMode();
            }
        }).show();
    }

    // ─── GNFLNOTE 스타일 펜 설정 팝업 (1:1 굵기 + 막대 슬라이더 + 색상 피커) ──
    private void showPenSettingsPopup(View anchor) {
        if (mActivePopup != null && mActivePopup.isShowing()) {
            dismissActivePopup();
            return;
        }
        if (mSurfaceView != null) mSurfaceView.suspendHardwareOverlay();

        final LinearLayout panel = createPopupCard();
        panel.setPadding(dp(18), dp(14), dp(18), dp(16));

        final boolean isHl = (mSurfaceView != null && mSurfaceView.isHighlighter());
        final boolean isSmart = (mSurfaceView != null && mSurfaceView.isSmartPenEnabled());
        final float minW = isHl ? HL_MIN_PX : PEN_MIN_PX;
        final float maxW = isHl ? HL_MAX_PX : PEN_MAX_PX;
        final float[] presets = isHl ? HL_WIDTH_PRESETS : PEN_WIDTH_PRESETS;
        final float curW = isHl ? mCurrentHlWidthPx : mCurrentPenWidthPx;
        final int activeColor = getActivePenColor();

        // 1행: 일반펜 / 형광펜 | 도형보정 | 색상 피커
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        ToolItem pNormal = createIconToolItem("일반펜",
                !isHl ? R.drawable.explore_edu_pen_pencil_selected : R.drawable.explore_edu_pen_pencil_normal);
        styleToolHighlight(pNormal, !isHl);
        pNormal.container.setOnClickListener(v -> {
            if (mSurfaceView != null) {
                mSurfaceView.setHighlighter(false);
                mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.PEN);
            }
            refreshToolbarVisuals();
            dismissActivePopup();
            showPenSettingsPopup(anchor);
        });
        topRow.addView(pNormal.container);

        ToolItem pHl = createIconToolItem("형광펜",
                isHl ? R.drawable.explore_edu_pen_highlight_selected : R.drawable.explore_edu_pen_highlight_normal);
        styleToolHighlight(pHl, isHl);
        pHl.container.setOnClickListener(v -> {
            if (mSurfaceView != null) {
                mSurfaceView.setHighlighter(true);
                mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.PEN);
            }
            refreshToolbarVisuals();
            dismissActivePopup();
            showPenSettingsPopup(anchor);
        });
        topRow.addView(pHl.container);

        topRow.addView(createDivider());

        ToolItem pSmart = createIconToolItem(isSmart ? "도형보정 ON" : "도형보정 OFF",
                isSmart ? R.drawable.explore_edu_pen_smart_selected : R.drawable.explore_edu_pen_smart_normal);
        styleToolHighlight(pSmart, isSmart);
        pSmart.container.setOnClickListener(v -> {
            if (mSurfaceView != null) {
                boolean next = !mSurfaceView.isSmartPenEnabled();
                mSurfaceView.setSmartPenEnabled(next);
                Toast.makeText(this, next ? "스마트펜 도형 보정 켜짐" : "스마트펜 도형 보정 꺼짐", Toast.LENGTH_SHORT).show();
            }
            dismissActivePopup();
        });
        topRow.addView(pSmart.container);

        Button colorPickBtn = new Button(this);
        colorPickBtn.setText("🎨 색상");
        colorPickBtn.setAllCaps(false);
        colorPickBtn.setTextColor(Color.parseColor("#0F172A"));
        colorPickBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        colorPickBtn.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable cpBg = new GradientDrawable();
        cpBg.setColor(Color.parseColor("#F1F5F9"));
        cpBg.setCornerRadius(dp(10));
        cpBg.setStroke(dp(1), Color.parseColor("#CBD5E1"));
        colorPickBtn.setBackground(cpBg);
        colorPickBtn.setPadding(dp(10), dp(6), dp(10), dp(6));
        LinearLayout.LayoutParams cplp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(40));
        cplp.leftMargin = dp(8);
        colorPickBtn.setOnClickListener(v -> openCustomColorPicker());
        topRow.addView(colorPickBtn, cplp);

        panel.addView(topRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 2행: 실제 1:1 두께 실시간 선 미리보기 + 굵기 라벨
        final TextView wTitle = new TextView(this);
        wTitle.setText((isHl ? "형광펜 굵기: " : "쓰기펜 굵기: ") + Math.round(curW) + "px");
        wTitle.setTextColor(Color.parseColor("#475569"));
        wTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        wTitle.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams wtLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wtLp.topMargin = dp(12);
        wtLp.bottomMargin = dp(4);
        panel.addView(wTitle, wtLp);

        final float[] liveWidthHolder = new float[] { curW };
        final View livePreview = new View(this) {
            private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override
            protected void onDraw(android.graphics.Canvas canvas) {
                float w = getWidth();
                float h = getHeight();
                p.setStyle(android.graphics.Paint.Style.STROKE);
                p.setStrokeCap(isHl ? android.graphics.Paint.Cap.SQUARE : android.graphics.Paint.Cap.ROUND);
                p.setColor(activeColor);
                p.setAlpha(isHl ? 92 : 255);
                p.setStrokeWidth(liveWidthHolder[0]);
                float pad = Math.max(dp(16), liveWidthHolder[0] * 0.6f);
                canvas.drawLine(pad, h * 0.5f, w - pad, h * 0.5f, p);
            }
        };
        GradientDrawable prevBg = new GradientDrawable();
        prevBg.setColor(Color.parseColor("#F8FAFC"));
        prevBg.setCornerRadius(dp(10));
        prevBg.setStroke(dp(1), Color.parseColor("#E2E8F0"));
        livePreview.setBackground(prevBg);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(276), dp(46));
        plp.bottomMargin = dp(8);
        panel.addView(livePreview, plp);

        // 3행: 막대 슬라이더 (SeekBar)
        final SeekBar slider = new SeekBar(this);
        slider.setMax(Math.round(maxW - minW));
        slider.setProgress(Math.max(0, Math.min(slider.getMax(), Math.round(curW - minW))));
        LinearLayout.LayoutParams sblp = new LinearLayout.LayoutParams(dp(276), ViewGroup.LayoutParams.WRAP_CONTENT);
        sblp.bottomMargin = dp(10);
        panel.addView(slider, sblp);

        // 4행: 5단계 1:1 원형 프리셋 (실제 화면 픽셀 크기 그대로 표시!)
        final FrameLayout[] presetCells = new FrameLayout[presets.length];
        LinearLayout wRow = new LinearLayout(this);
        wRow.setOrientation(LinearLayout.HORIZONTAL);
        wRow.setGravity(Gravity.CENTER_VERTICAL);
        final int boxPx = dp(46);

        final Runnable refreshPresetHighlight = () -> {
            float nowW = liveWidthHolder[0];
            for (int i = 0; i < presets.length; i++) {
                boolean match = Math.abs(presets[i] - nowW) <= (isHl ? 3.5f : 1.5f);
                GradientDrawable cBg = new GradientDrawable();
                cBg.setCornerRadius(dp(10));
                cBg.setColor(match ? Color.parseColor("#E6F7F2") : Color.parseColor("#F8FAFC"));
                cBg.setStroke(dp(match ? 2 : 1),
                        match ? Color.parseColor("#00A884") : Color.parseColor("#E2E8F0"));
                presetCells[i].setBackground(cBg);
            }
        };

        for (int i = 0; i < presets.length; i++) {
            final int idx = i;
            FrameLayout cell = new FrameLayout(this);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(boxPx, boxPx);
            clp.setMargins(dp(4), 0, dp(4), 0);

            View circle = new View(this);
            // 실제 화면 픽셀 크기(presets[i])와 1:1 일치! (큰 형광펜만 셀 안쪽에 안전하게 클램프)
            int diamPx = Math.max(4, Math.min(boxPx - dp(10), Math.round(presets[i])));
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(isHl ? ((activeColor & 0x00FFFFFF) | 0x66000000) : activeColor);
            circle.setBackground(dot);
            cell.addView(circle, new FrameLayout.LayoutParams(diamPx, diamPx, Gravity.CENTER));

            cell.setOnClickListener(v -> {
                float chosen = presets[idx];
                liveWidthHolder[0] = chosen;
                if (isHl) {
                    mCurrentHlWidthPx = chosen;
                    if (mSurfaceView != null) mSurfaceView.setHighlighterWidthPx(chosen);
                } else {
                    mCurrentPenWidthPx = chosen;
                    if (mSurfaceView != null) mSurfaceView.setPenWidthPx(chosen);
                }
                slider.setProgress(Math.max(0, Math.min(slider.getMax(), Math.round(chosen - minW))));
                wTitle.setText((isHl ? "형광펜 굵기: " : "쓰기펜 굵기: ") + Math.round(chosen) + "px");
                livePreview.invalidate();
                refreshPresetHighlight.run();
            });
            wRow.addView(cell, clp);
            presetCells[i] = cell;
        }
        refreshPresetHighlight.run();
        panel.addView(wRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                float chosen = minW + progress;
                liveWidthHolder[0] = chosen;
                if (isHl) {
                    mCurrentHlWidthPx = chosen;
                    if (mSurfaceView != null) mSurfaceView.setHighlighterWidthPx(chosen);
                } else {
                    mCurrentPenWidthPx = chosen;
                    if (mSurfaceView != null) mSurfaceView.setPenWidthPx(chosen);
                }
                wTitle.setText((isHl ? "형광펜 굵기: " : "쓰기펜 굵기: ") + Math.round(chosen) + "px");
                livePreview.invalidate();
                refreshPresetHighlight.run();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        showPopupAbove(panel, anchor);
    }

    // ─── 지우개 모드(영역 선택 / 부분 문지르기) 및 크기 팝업 ──────────
    private void showEraserSettingsPopup(View anchor) {
        if (mActivePopup != null && mActivePopup.isShowing()) {
            dismissActivePopup();
            return;
        }
        if (mSurfaceView != null) mSurfaceView.suspendHardwareOverlay();

        final boolean isArea = (mSurfaceView == null || mSurfaceView.isEraserAreaMode());
        LinearLayout panel = createPopupCard();
        panel.setPadding(dp(16), dp(12), dp(16), dp(14));

        TextView modeTitle = new TextView(this);
        modeTitle.setText("지우개 방식");
        modeTitle.setTextColor(Color.parseColor("#64748B"));
        modeTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        modeTitle.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams mtlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mtlp.bottomMargin = dp(6);
        panel.addView(modeTitle, mtlp);

        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setGravity(Gravity.CENTER_VERTICAL);

        Button btnArea = new Button(this);
        btnArea.setText("⬚ 영역 선택");
        btnArea.setAllCaps(false);
        btnArea.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        btnArea.setTypeface(Typeface.DEFAULT_BOLD);
        btnArea.setTextColor(isArea ? Color.WHITE : Color.parseColor("#334155"));
        GradientDrawable aBg = new GradientDrawable();
        aBg.setCornerRadius(dp(10));
        aBg.setColor(isArea ? Color.parseColor("#00A884") : Color.parseColor("#F1F5F9"));
        btnArea.setBackground(aBg);
        btnArea.setPadding(dp(12), dp(6), dp(12), dp(6));
        btnArea.setOnClickListener(v -> {
            if (mSurfaceView != null) mSurfaceView.setEraserAreaMode(true);
            dismissActivePopup();
            Toast.makeText(this, "영역 선택 지우개 (드래그 영역에 걸친 판서 삭제)", Toast.LENGTH_SHORT).show();
        });
        modeRow.addView(btnArea, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)));

        Button btnRub = new Button(this);
        btnRub.setText("● 부분 문지르기");
        btnRub.setAllCaps(false);
        btnRub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        btnRub.setTypeface(Typeface.DEFAULT_BOLD);
        btnRub.setTextColor(!isArea ? Color.WHITE : Color.parseColor("#334155"));
        GradientDrawable rBg = new GradientDrawable();
        rBg.setCornerRadius(dp(10));
        rBg.setColor(!isArea ? Color.parseColor("#00A884") : Color.parseColor("#F1F5F9"));
        btnRub.setBackground(rBg);
        btnRub.setPadding(dp(12), dp(6), dp(12), dp(6));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38));
        rlp.leftMargin = dp(8);
        btnRub.setOnClickListener(v -> {
            if (mSurfaceView != null) mSurfaceView.setEraserAreaMode(false);
            dismissActivePopup();
            Toast.makeText(this, "부분 문지르기 지우개", Toast.LENGTH_SHORT).show();
        });
        modeRow.addView(btnRub, rlp);
        panel.addView(modeRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (!isArea) {
            TextView title = new TextView(this);
            title.setText("부분 지우개 크기");
            title.setTextColor(Color.parseColor("#64748B"));
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = dp(10);
            tlp.bottomMargin = dp(6);
            panel.addView(title, tlp);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            for (int i = 0; i < ERASER_PRESETS.length; i++) {
                final int idx = i;
                Button b = new Button(this);
                b.setText(ERASER_LABELS[i]);
                b.setAllCaps(false);
                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                b.setTypeface(Typeface.DEFAULT_BOLD);
                b.setTextColor(i == mEraserPresetIdx ? Color.WHITE : Color.parseColor("#334155"));
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(10));
                bg.setColor(i == mEraserPresetIdx ? Color.parseColor("#00A884") : Color.parseColor("#F1F5F9"));
                b.setBackground(bg);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(54), dp(38));
                blp.setMargins(dp(4), 0, dp(4), 0);
                b.setOnClickListener(v -> {
                    mEraserPresetIdx = idx;
                    if (mSurfaceView != null) mSurfaceView.setEraserBaseRadiusPx(ERASER_PRESETS[idx]);
                    dismissActivePopup();
                });
                row.addView(b, blp);
            }
            panel.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        showPopupAbove(panel, anchor);
    }

    // ─── PDF 열기 서브 팝업 (방안 A: 새 PDF / 최근 연 PDF 캐시) ───────
    private void showPdfOpenPopup(View anchor) {
        if (mActivePopup != null && mActivePopup.isShowing()) {
            dismissActivePopup();
            return;
        }
        if (mSurfaceView != null) mSurfaceView.suspendHardwareOverlay();

        List<PdfCacheManager.CacheEntry> cached = PdfCacheManager.getRecentEntries(this);
        int count = (cached != null) ? cached.size() : 0;

        LinearLayout panel = createPopupCard();
        panel.setPadding(dp(10), dp(10), dp(10), dp(10));

        panel.addView(createMenuRow("📂  새 PDF 파일 열기 (USB / 저장소)", Color.parseColor("#0F172A"), v -> {
            dismissActivePopup();
            openPdfBrowser();
        }));

        View sep = new View(this);
        sep.setBackgroundColor(Color.parseColor("#E2E8F0"));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(260), dp(1));
        slp.setMargins(dp(12), dp(2), dp(12), dp(2));
        panel.addView(sep, slp);

        panel.addView(createMenuRow("🕘  최근 연 PDF 캐시 (" + count + "개)", Color.parseColor("#00A884"), v -> {
            dismissActivePopup();
            showRecentPdfDialog();
        }));

        showPopupAbove(panel, anchor);
    }

    // ─── 좌측 메뉴 팝업 (PDF 열기 / 최근 PDF / 배경색 / 종료) ──────────
    private void showMainMenuPopup(View anchor) {
        if (mActivePopup != null && mActivePopup.isShowing()) {
            dismissActivePopup();
            return;
        }
        if (mSurfaceView != null) mSurfaceView.suspendHardwareOverlay();

        List<PdfCacheManager.CacheEntry> cached = PdfCacheManager.getRecentEntries(this);
        int count = (cached != null) ? cached.size() : 0;

        LinearLayout panel = createPopupCard();
        panel.setPadding(dp(10), dp(10), dp(10), dp(10));

        panel.addView(createMenuRow("📂  PDF 파일 열기 (USB / 저장소)", Color.parseColor("#0F172A"), v -> {
            dismissActivePopup();
            openPdfBrowser();
        }));
        panel.addView(createMenuRow("🕘  최근 연 PDF 캐시 (" + count + "개)", Color.parseColor("#00A884"), v -> {
            dismissActivePopup();
            showRecentPdfDialog();
        }));
        panel.addView(createMenuRow("🎨  여백 배경색 변경", Color.parseColor("#0F172A"), v -> {
            dismissActivePopup();
            showMarginBgDialog();
        }));
        String verStr = GithubUpdateManager.getCurrentVersionName(this);
        panel.addView(createMenuRow("🔄  업데이트 확인 (v" + verStr + ")", Color.parseColor("#1D4ED8"), v -> {
            dismissActivePopup();
            GithubUpdateManager.checkForUpdateAsync(MainActivity.this, true, mOtaOverlayHooks);
        }));
        panel.addView(createMenuRow("🚪  GNFLPDF 종료", Color.parseColor("#DC2626"), v -> {
            dismissActivePopup();
            confirmAndExit();
        }));

        showPopupAbove(panel, anchor);
    }

    private TextView createMenuRow(String text, int color, View.OnClickListener listener) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(16), dp(12), dp(20), dp(12));
        tv.setOnClickListener(listener);
        return tv;
    }

    private void showRecentPdfDialog() {
        dismissActivePopup();
        if (mSurfaceView != null) mSurfaceView.suspendHardwareOverlay();
        new RecentPdfDialog(this, new RecentPdfDialog.Callback() {
            @Override
            public void onOpenCachedPdf(File file, String displayName) {
                if (file != null && file.exists()) {
                    // 이미 캐시에 저장된 파일이므로 저장 체크박스 생략
                    openPdfDocument(file.getAbsolutePath(), null, displayName, false);
                }
            }

            @Override
            public void onDismissed() {
                restoreOverlayIfPenMode();
            }
        }).show();
    }

    private void showMarginBgDialog() {
        if (mSurfaceView != null) mSurfaceView.suspendHardwareOverlay();
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("좌우 여백 배경색")
                .setSingleChoiceItems(MARGIN_BG_NAMES, mMarginBgIdx, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        mMarginBgIdx = which;
                        if (mSurfaceView != null) {
                            mSurfaceView.setOuterBgColor(MARGIN_BG_COLORS[which]);
                        }
                        dialog.dismiss();
                    }
                })
                .setNegativeButton("취소", null)
                .create();
        d.setOnDismissListener(dialog -> restoreOverlayIfPenMode());
        d.show();
    }

    private void showPopupAbove(LinearLayout content, View anchor) {
        content.measure(
                View.MeasureSpec.makeMeasureSpec(dp(1200), View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(dp(800), View.MeasureSpec.AT_MOST));
        int pw = content.getMeasuredWidth();
        int ph = content.getMeasuredHeight();

        PopupWindow popup = new PopupWindow(content, pw, ph, true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        popup.setElevation(dp(12));
        popup.setOnDismissListener(() -> {
            mActivePopup = null;
            restoreOverlayIfPenMode();
        });
        mActivePopup = popup;

        int[] loc = new int[2];
        anchor.getLocationOnScreen(loc);
        int x = Math.max(dp(14), loc[0] + (anchor.getWidth() - pw) / 2);
        int y = Math.max(dp(14), loc[1] - ph - dp(12));
        popup.showAtLocation(mBottomToolbar, Gravity.NO_GRAVITY, x, y);
    }

    private LinearLayout createPopupCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), Color.parseColor("#CBD5E1"));
        card.setBackground(bg);
        card.setElevation(dp(10));
        return card;
    }

    // ─── 다이얼로그 / 기능 핸들러 ─────────────────────────────────────
    private void showPageJumpDialog() {
        dismissActivePopup();
        if (mSurfaceView == null || mSurfaceView.getPageCount() <= 0) {
            openPdfBrowser();
            return;
        }
        mSurfaceView.suspendHardwareOverlay();
        new PdfPageSelectorDialog(
                this,
                mSurfaceView.getLocalPdfPath(),
                mSurfaceView.getOriginUri(),
                mSurfaceView.getDisplayName(),
                mSurfaceView.getCurrentPageIndex(),
                false,
                new PdfPageSelectorDialog.OnPageConfirmedListener() {
                    @Override
                    public void onPageConfirmed(int pageIndex, boolean saveToCache) {
                        if (mSurfaceView != null) {
                            mSurfaceView.clearHardwareOverlayNow();
                            mSurfaceView.jumpToPage(pageIndex);
                        }
                        restoreOverlayIfPenMode();
                    }

                    @Override
                    public void onCancelled() {
                        restoreOverlayIfPenMode();
                    }
                }).show();
    }

    private void confirmAndExit() {
        dismissActivePopup();
        if (mSurfaceView != null) mSurfaceView.suspendHardwareOverlay();
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("GNFLPDF 종료")
                .setMessage("GNFLPDF를 종료할까요?")
                .setPositiveButton("종료", (dialog, which) -> finish())
                .setNegativeButton("취소", null)
                .create();
        d.setOnDismissListener(dialog -> restoreOverlayIfPenMode());
        d.show();
    }

    private void handleLassoToggle() {
        dismissActivePopup();
        if (mSurfaceView == null || !mHasPdfLoaded) return;
        if (mSurfaceView.isFocusActive()) {
            if (mSurfaceView.hasFocusStrokes()) {
                mSurfaceView.suspendHardwareOverlay();
                AlertDialog d = new AlertDialog.Builder(this)
                        .setTitle("집중 풀이 종료")
                        .setMessage("풀이 판서를 지우고 원래 PDF 화면으로 돌아갈까요?")
                        .setPositiveButton("돌아가기", (dialog, which) -> {
                            if (mSurfaceView != null) mSurfaceView.exitFocusMode();
                        })
                        .setNegativeButton("취소", null)
                        .create();
                d.setOnDismissListener(dialog -> restoreOverlayIfPenMode());
                d.show();
            } else {
                mSurfaceView.exitFocusMode();
            }
            return;
        }
        if (mSurfaceView.getToolMode() == ScrollPdfSurfaceView.ToolMode.LASSO) {
            mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.MOVE);
        } else {
            mSurfaceView.setToolMode(ScrollPdfSurfaceView.ToolMode.LASSO);
            Toast.makeText(this, "✂ 집중 풀이할 문제 영역을 드래그하세요", Toast.LENGTH_SHORT).show();
        }
        refreshToolbarVisuals();
    }

    private void handleCleanClick() {
        dismissActivePopup();
        if (mSurfaceView == null || !mHasPdfLoaded) return;
        if (mSurfaceView.isFocusActive()) {
            int n = mSurfaceView.clearFocusStrokes();
            Toast.makeText(this,
                    n > 0 ? ("집중 풀이 판서 " + n + "획을 삭제했습니다.") : "삭제할 풀이 판서가 없습니다.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        mSurfaceView.suspendHardwareOverlay();
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("판서 삭제")
                .setMessage("삭제할 범위를 선택하세요.\n('현재 화면 삭제'는 현재 페이지에 걸쳐 있는 판서를 모두 지웁니다)")
                .setPositiveButton("현재 화면 삭제", (dialog, which) -> {
                    if (mSurfaceView == null) return;
                    int n = mSurfaceView.clearCurrentScreenStrokes();
                    Toast.makeText(MainActivity.this,
                            n > 0 ? ("현재 화면 판서 " + n + "획을 삭제했습니다.") : "현재 화면에 삭제할 판서가 없습니다.",
                            Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("전체 삭제", (dialog, which) -> {
                    if (mSurfaceView == null) return;
                    int n = mSurfaceView.clearAllDocumentStrokes();
                    Toast.makeText(MainActivity.this,
                            n > 0 ? ("문서 전체 판서 " + n + "획을 삭제했습니다.") : "삭제할 판서가 없습니다.",
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("취소", null)
                .create();
        d.setOnDismissListener(dialog -> restoreOverlayIfPenMode());
        d.show();
    }

    private void restoreOverlayIfPenMode() {
        if (mAccelerator != null && mSurfaceView != null
                && mHasPdfLoaded && mSurfaceView.getToolMode() == ScrollPdfSurfaceView.ToolMode.PEN) {
            mAccelerator.setRenderEnabled(true);
        }
    }

    private void updatePageNavUI(int cur, int total) {
        if (mTxtPageNum != null) mTxtPageNum.setText((cur + 1) + " / " + total);
        boolean hasPrev = cur > 0;
        boolean hasNext = cur < total - 1;
        if (mBtnPre != null) {
            mBtnPre.icon.setImageResource(hasPrev
                    ? R.drawable.explore_edu_toolbar_prev_page_normal
                    : R.drawable.explore_edu_toolbar_prev_page_disable);
            mBtnPre.container.setEnabled(hasPrev);
            mBtnPre.label.setAlpha(hasPrev ? 1f : 0.4f);
        }
        if (mBtnNext != null) {
            mBtnNext.icon.setImageResource(hasNext
                    ? R.drawable.explore_edu_toolbar_next_page_normal
                    : R.drawable.explore_edu_toolbar_next_page_disable);
            mBtnNext.container.setEnabled(hasNext);
            mBtnNext.label.setAlpha(hasNext ? 1f : 0.4f);
        }
    }

    private void updateUndoRedoIcons(boolean canUndo, boolean canRedo) {
        if (mBtnUndo != null) {
            mBtnUndo.icon.setImageResource(canUndo
                    ? R.drawable.explore_edu_toolbar_undo_normal
                    : R.drawable.explore_edu_toolbar_undo_disable);
            mBtnUndo.label.setAlpha(canUndo ? 1f : 0.4f);
        }
        if (mBtnRedo != null) {
            mBtnRedo.icon.setImageResource(canRedo
                    ? R.drawable.explore_edu_toolbar_redo_normal
                    : R.drawable.explore_edu_toolbar_redo_disable);
            mBtnRedo.label.setAlpha(canRedo ? 1f : 0.4f);
        }
    }

    private void refreshToolbarVisuals() {
        if (mSurfaceView == null) return;
        ScrollPdfSurfaceView.ToolMode m = mSurfaceView.getToolMode();
        boolean hl = mSurfaceView.isHighlighter();
        boolean focus = mSurfaceView.isFocusActive();

        boolean lassoOn = focus || m == ScrollPdfSurfaceView.ToolMode.LASSO;
        styleToolHighlight(mBtnLasso, lassoOn);
        mBtnLasso.icon.setColorFilter(lassoOn ? Color.WHITE : Color.parseColor("#334155"),
                PorterDuff.Mode.SRC_IN);

        boolean selOn = m == ScrollPdfSurfaceView.ToolMode.SELECT;
        mBtnSelect.icon.setImageResource(selOn
                ? R.drawable.explore_edu_toolbar_selection_selected
                : R.drawable.explore_edu_toolbar_selection_normal);
        styleToolHighlight(mBtnSelect, selOn);

        boolean penOn = m == ScrollPdfSurfaceView.ToolMode.PEN && !hl;
        mBtnPen.icon.setImageResource(penOn
                ? R.drawable.explore_edu_toolbar_pencil_selected
                : R.drawable.explore_edu_toolbar_pencil_normal);
        styleToolHighlight(mBtnPen, penOn);

        boolean hlOn = m == ScrollPdfSurfaceView.ToolMode.PEN && hl;
        mBtnHighlighter.icon.setImageResource(hlOn
                ? R.drawable.explore_edu_pen_highlight_selected
                : R.drawable.explore_edu_pen_highlight_normal);
        styleToolHighlight(mBtnHighlighter, hlOn);

        boolean erOn = m == ScrollPdfSurfaceView.ToolMode.ERASER;
        mBtnEraser.icon.setImageResource(erOn
                ? R.drawable.explore_edu_toolbar_eraser_selected
                : R.drawable.explore_edu_toolbar_eraser_normal);
        styleToolHighlight(mBtnEraser, erOn);

        boolean mvOn = m == ScrollPdfSurfaceView.ToolMode.MOVE;
        mBtnMove.icon.setImageResource(mvOn
                ? R.drawable.explore_edu_toolbar_roam_selected
                : R.drawable.explore_edu_toolbar_roam_normal);
        styleToolHighlight(mBtnMove, mvOn);

        for (int i = 0; i < PALETTE.length; i++) {
            View dot = mColorDots[i];
            if (dot == null) continue;
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(PALETTE[i]);
            if (i == mSelectedColorIdx) {
                gd.setStroke(dp(3), Color.parseColor("#00A884"));
            } else {
                gd.setStroke(dp(1), Color.parseColor("#CBD5E1"));
            }
            dot.setBackground(gd);
        }

        if (mCustomColorBtn != null) {
            GradientDrawable cgd = new GradientDrawable();
            cgd.setShape(GradientDrawable.OVAL);
            if (mHasCustomColor) {
                cgd.setColor(mCustomColor);
                // 밝은 색상이면 어두운 '+', 어두운 색상이면 흰색 '+'
                double lum = (0.299 * Color.red(mCustomColor)
                        + 0.587 * Color.green(mCustomColor)
                        + 0.114 * Color.blue(mCustomColor));
                mCustomColorBtn.setTextColor(lum > 165 ? Color.parseColor("#0F172A") : Color.WHITE);
                mCustomColorBtn.setText("+");
            } else {
                cgd.setColor(Color.parseColor("#F1F5F9"));
                mCustomColorBtn.setTextColor(Color.parseColor("#334155"));
                mCustomColorBtn.setText("+");
            }
            if (mSelectedColorIdx == -1) {
                cgd.setStroke(dp(3), Color.parseColor("#00A884"));
            } else {
                cgd.setStroke(dp(2), Color.parseColor("#94A3B8"));
            }
            mCustomColorBtn.setBackground(cgd);
        }
    }

    private void styleToolHighlight(ToolItem item, boolean active) {
        if (item == null) return;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(10));
        if (active) {
            bg.setColor(Color.parseColor("#00A884"));
            item.label.setTextColor(Color.WHITE);
        } else {
            bg.setColor(Color.TRANSPARENT);
            item.label.setTextColor(Color.parseColor("#334155"));
        }
        item.container.setBackground(bg);
    }

    private LinearLayout createToolbarCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(248, 255, 255, 255));
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), Color.parseColor("#CBD5E1"));
        card.setBackground(bg);
        card.setPadding(dp(8), dp(5), dp(8), dp(5));
        card.setElevation(dp(8));
        return card;
    }

    private ToolItem createIconToolItem(String labelText, int iconResId) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(9), dp(4), dp(9), dp(4));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(2), 0, dp(2), 0);
        box.setLayoutParams(lp);
        box.setMinimumWidth(dp(48));

        ImageView iv = new ImageView(this);
        iv.setImageResource(iconResId);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(26), dp(26));
        box.addView(iv, ilp);

        TextView tv = new TextView(this);
        tv.setText(labelText);
        tv.setSingleLine(true);
        tv.setTextColor(Color.parseColor("#334155"));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(2);
        box.addView(tv, tlp);

        return new ToolItem(box, iv, tv);
    }

    private View createDivider() {
        View v = new View(this);
        v.setBackgroundColor(Color.parseColor("#E2E8F0"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(1), dp(34));
        lp.setMargins(dp(6), 0, dp(6), 0);
        v.setLayoutParams(lp);
        return v;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/PdfBrowserDialog.java` (443 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 전자칠판 대화면 전용 내장 PDF 파일 탐색기.
 * 교과서, 문제집, 시험지 등 /sdcard/Download, /sdcard/Documents, USB 드라이브에
 * 저장된 PDF/PDD 문서를 빠르게 검색하여 원터치로 판서 배경에 적재한다.
 */
public class PdfBrowserDialog {

    public interface OnPdfSelectedListener {
        void onPdfSelected(File file);
        void onOpenSystemPicker();
    }

    private final Activity activity;
    private final OnPdfSelectedListener listener;
    private Dialog dialog;
    private ListView listView;
    private ProgressBar progressBar;
    private TextView emptyText;
    private EditText searchInput;

    private final List<PdfItem> allItems = new ArrayList<>();
    private final List<PdfItem> filteredItems = new ArrayList<>();
    private PdfAdapter adapter;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Thread scanThread;

    public static class PdfItem {
        public final File file;
        public final String name;
        public final String path;
        public final long size;
        public final long lastModified;

        public PdfItem(File file) {
            this.file = file;
            this.name = file.getName();
            this.path = file.getAbsolutePath();
            this.size = file.length();
            this.lastModified = file.lastModified();
        }
    }

    public PdfBrowserDialog(Activity activity, OnPdfSelectedListener listener) {
        this.activity = activity;
        this.listener = listener;
    }

    public void show() {
        if (activity == null || activity.isFinishing()) return;

        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        int dp12 = dp(12);
        int dp16 = dp(16);
        int dp20 = dp(20);

        // Root container
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(createRoundedBg(0xFF1E293B, 0xFF334155, dp(16), dp(1)));
        root.setPadding(dp20, dp20, dp20, dp16);

        // Header Title Bar
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        ImageView icon = new ImageView(activity);
        icon.setImageResource(R.drawable.ic_launcher);
        header.addView(icon, new LinearLayout.LayoutParams(dp(32), dp(32)));

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setPadding(dp12, 0, 0, 0);

        TextView txtTitle = new TextView(activity);
        txtTitle.setText("교과서 / 학습지 PDF 열기");
        txtTitle.setTextColor(Color.WHITE);
        txtTitle.setTextSize(20);
        txtTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        titleCol.addView(txtTitle);

        TextView txtSubtitle = new TextView(activity);
        txtSubtitle.setText("원하는 문서를 선택하면 칠판 배경으로 즉시 펼쳐져 판서할 수 있습니다.");
        txtSubtitle.setTextColor(0xFF94A3B8);
        txtSubtitle.setTextSize(13);
        titleCol.addView(txtSubtitle);

        header.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button btnClose = createStyledButton("✕", 0x33FFFFFF, Color.WHITE, dp(10));
        btnClose.setOnClickListener(v -> dialog.dismiss());
        header.addView(btnClose, new LinearLayout.LayoutParams(dp(42), dp(42)));

        root.addView(header);

        // Search bar
        LinearLayout searchBar = new LinearLayout(activity);
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        searchBar.setBackground(createRoundedBg(0xFF0F172A, 0xFF334155, dp(8), dp(1)));
        searchBar.setPadding(dp16, dp(8), dp16, dp(8));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchLp.setMargins(0, dp16, 0, dp12);
        searchBar.setLayoutParams(searchLp);

        searchInput = new EditText(activity);
        searchInput.setHint("문서 제목 검색 (예: 미적분, 수학, 자이스토리)...");
        searchInput.setHintTextColor(0xFF64748B);
        searchInput.setTextColor(Color.WHITE);
        searchInput.setTextSize(15);
        searchInput.setBackground(null);
        searchInput.setSingleLine(true);
        searchBar.addView(searchInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        root.addView(searchBar);

        // List & Progress view
        LinearLayout contentArea = new LinearLayout(activity);
        contentArea.setOrientation(LinearLayout.VERTICAL);
        contentArea.setGravity(Gravity.CENTER);

        progressBar = new ProgressBar(activity);
        contentArea.addView(progressBar, new LinearLayout.LayoutParams(dp(48), dp(48)));

        emptyText = new TextView(activity);
        emptyText.setText("PDF 문서를 검색하는 중...");
        emptyText.setTextColor(0xFF94A3B8);
        emptyText.setTextSize(14);
        emptyText.setPadding(0, dp12, 0, 0);
        contentArea.addView(emptyText);

        listView = new ListView(activity);
        listView.setVisibility(View.GONE);
        listView.setDivider(createDividerDrawable());
        listView.setDividerHeight(dp(1));
        listView.setSelector(createRoundedBg(0x3338BDF8, 0, dp(8), 0));
        contentArea.addView(listView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(contentArea, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Footer Action Bar
        LinearLayout footer = new LinearLayout(activity);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        footer.setPadding(0, dp12, 0, 0);

        Button btnSystemPicker = createStyledButton("📁 시스템 파일 선택기 열기", 0xFF334155, 0xFFE2E8F0, dp(8));
        btnSystemPicker.setOnClickListener(v -> {
            dialog.dismiss();
            if (listener != null) listener.onOpenSystemPicker();
        });
        footer.addView(btnSystemPicker, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));

        View spacer = new View(activity);
        footer.addView(spacer, new LinearLayout.LayoutParams(dp12, dp(1)));

        Button btnDismiss = createStyledButton("닫기", 0xFF475569, Color.WHITE, dp(8));
        btnDismiss.setOnClickListener(v -> dialog.dismiss());
        footer.addView(btnDismiss, new LinearLayout.LayoutParams(dp(80), dp(44)));

        root.addView(footer);

        // Set Dialog content and size
        int width = Math.min(dp(920), activity.getResources().getDisplayMetrics().widthPixels - dp(80));
        int height = Math.min(dp(620), activity.getResources().getDisplayMetrics().heightPixels - dp(60));
        dialog.setContentView(root, new ViewGroup.LayoutParams(width, height));
        dialog.show();

        // Setup adapter
        adapter = new PdfAdapter();
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < filteredItems.size()) {
                PdfItem item = filteredItems.get(position);
                dialog.dismiss();
                if (listener != null) {
                    listener.onPdfSelected(item.file);
                }
            }
        });

        // Search text watcher
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterItems(s != null ? s.toString() : "");
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Start background scan
        startScan();
    }

    private void filterItems(String query) {
        filteredItems.clear();
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            filteredItems.addAll(allItems);
        } else {
            for (PdfItem item : allItems) {
                if (item.name.toLowerCase(Locale.ROOT).contains(q) ||
                    item.path.toLowerCase(Locale.ROOT).contains(q)) {
                    filteredItems.add(item);
                }
            }
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        if (filteredItems.isEmpty()) {
            emptyText.setText(q.isEmpty() ? "발견된 PDF 문서가 없습니다." : "'" + query + "' 검색 결과가 없습니다.");
            emptyText.setVisibility(View.VISIBLE);
        } else {
            emptyText.setVisibility(View.GONE);
        }
    }

    private void startScan() {
        scanThread = new Thread(() -> {
            List<PdfItem> found = new ArrayList<>();
            List<File> searchDirs = new ArrayList<>();

            // 1. Primary directories
            File sdcard = Environment.getExternalStorageDirectory();
            if (sdcard != null && sdcard.exists()) {
                searchDirs.add(new File(sdcard, "Download"));
                searchDirs.add(new File(sdcard, "Documents"));
                searchDirs.add(new File(sdcard, "Note"));
                searchDirs.add(sdcard);
            }

            // 2. Storage root (for USB and external drives)
            File storage = new File("/storage");
            if (storage.exists() && storage.isDirectory()) {
                File[] subs = storage.listFiles();
                if (subs != null) {
                    for (File sub : subs) {
                        if (sub.isDirectory() && !sub.getName().equalsIgnoreCase("emulated") && !sub.getName().equalsIgnoreCase("self")) {
                            searchDirs.add(sub);
                        }
                    }
                }
            }

            // 3. Scan directories
            List<String> visitedPaths = new ArrayList<>();
            for (File dir : searchDirs) {
                scanRecursive(dir, found, visitedPaths, 0, 4);
            }

            // 4. Sort by latest modified date
            Collections.sort(found, (a, b) -> Long.compare(b.lastModified, a.lastModified));

            mainHandler.post(() -> {
                if (dialog == null || !dialog.isShowing()) return;
                allItems.clear();
                allItems.addAll(found);
                filterItems(searchInput != null ? searchInput.getText().toString() : "");

                progressBar.setVisibility(View.GONE);
                listView.setVisibility(View.VISIBLE);
                if (found.isEmpty()) {
                    emptyText.setText("발견된 PDF 문서가 없습니다. 시스템 파일 선택기를 사용해 보세요.");
                    emptyText.setVisibility(View.VISIBLE);
                } else {
                    emptyText.setVisibility(View.GONE);
                }
            });
        });
        scanThread.start();
    }

    private void scanRecursive(File dir, List<PdfItem> out, List<String> visited, int depth, int maxDepth) {
        if (dir == null || !dir.exists() || !dir.canRead() || depth > maxDepth) return;
        String absPath = dir.getAbsolutePath();
        if (visited.contains(absPath)) return;
        visited.add(absPath);

        // Ignore Android internal cache directories to save time
        String name = dir.getName();
        if (name.startsWith(".") || name.equalsIgnoreCase("cache") || name.equalsIgnoreCase("Android")) {
            return;
        }

        File[] files = dir.listFiles();
        if (files == null) return;

        for (File f : files) {
            if (f.isDirectory()) {
                scanRecursive(f, out, visited, depth + 1, maxDepth);
            } else if (f.isFile()) {
                String fname = f.getName().toLowerCase(Locale.ROOT);
                if (fname.endsWith(".pdf") || fname.endsWith(".pdd")) {
                    out.add(new PdfItem(f));
                }
            }
        }
    }

    private class PdfAdapter extends BaseAdapter {
        private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

        @Override
        public int getCount() { return filteredItems.size(); }
        @Override
        public Object getItem(int position) { return filteredItems.get(position); }
        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout row;
            if (convertView instanceof LinearLayout) {
                row = (LinearLayout) convertView;
            } else {
                row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(16), dp(12), dp(16), dp(12));

                ImageView icon = new ImageView(activity);
                icon.setImageResource(R.drawable.ic_launcher);
                icon.setId(101);
                row.addView(icon, new LinearLayout.LayoutParams(dp(28), dp(28)));

                LinearLayout col = new LinearLayout(activity);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setPadding(dp(14), 0, 0, 0);

                TextView name = new TextView(activity);
                name.setId(102);
                name.setTextColor(Color.WHITE);
                name.setTextSize(17);
                name.setTypeface(null, android.graphics.Typeface.BOLD);
                col.addView(name);

                TextView sub = new TextView(activity);
                sub.setId(103);
                sub.setTextColor(0xFF94A3B8);
                sub.setTextSize(12);
                col.addView(sub);

                row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }

            PdfItem item = filteredItems.get(position);
            TextView name = row.findViewById(102);
            TextView sub = row.findViewById(103);

            name.setText(item.name);
            String sizeStr = formatSize(item.size);
            String dateStr = dateFormat.format(new Date(item.lastModified));
            sub.setText(String.format("%s  •  %s  •  %s", sizeStr, dateStr, item.path));

            return row;
        }
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        char pre = "KMGTPE".charAt(exp - 1);
        return String.format(Locale.getDefault(), "%.1f %cB", bytes / Math.pow(1024, exp), pre);
    }

    private Button createStyledButton(String text, int bgColor, int textColor, int cornerRadiusDp) {
        Button btn = new Button(activity);
        btn.setText(text);
        btn.setTextColor(textColor);
        btn.setTextSize(14);
        btn.setTypeface(null, android.graphics.Typeface.BOLD);
        btn.setBackground(createRoundedBg(bgColor, 0, dp(cornerRadiusDp), 0));
        btn.setPadding(dp(14), 0, dp(14), 0);
        return btn;
    }

    private GradientDrawable createRoundedBg(int bgColor, int strokeColor, int cornerRadiusPx, int strokeWidthPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(cornerRadiusPx);
        if (strokeWidthPx > 0 && strokeColor != 0) {
            gd.setStroke(strokeWidthPx, strokeColor);
        }
        return gd;
    }

    private GradientDrawable createDividerDrawable() {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(0x22FFFFFF);
        gd.setSize(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        return gd;
    }

    private int dp(float value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/PdfCacheManager.java` (685 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.content.Context;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * GNFL NOTE V1.5 - 최근 PDF LRU 캐시 관리자
 *
 * - 저장 위치: context.getFilesDir()/gnfl_pdf_cache (OS 임의 삭제 방지, 앱 업그레이드 시 유지)
 * - 기본 상한: 3 GB (3072 MB)
 * - 시스템 보호: 기기 여유 공간이 2 GB 미만이면 상한을 자동으로 256 MB로 축소
 * - 용량 초과 시 가장 오래전에 열었던 파일(LRU)부터 자동 삭제
 * - PDF 파일별 최근 열었던 페이지 위치(lastPageIndex) 기억 및 복원
 */
public class PdfCacheManager {
    private static final String TAG = "PdfCacheManager";
    private static final String CACHE_DIR_NAME = "gnfl_pdf_cache";
    private static final String INDEX_FILE_NAME = "index.json";

    public static final long DEFAULT_MAX_BYTES = 3L * 1024L * 1024L * 1024L;     // 3 GB
    private static final long LOW_STORAGE_THRESHOLD = 2L * 1024L * 1024L * 1024L; // 2 GB
    private static final long LOW_STORAGE_MAX_BYTES = 256L * 1024L * 1024L;       // 256 MB

    private static final ExecutorService sExecutor = Executors.newSingleThreadExecutor();
    private static final Object sLock = new Object();
    // 메모리 캐시: 디스크 기록 직전에도 즉시 최근 페이지를 돌려주기 위함
    private static final Map<String, Integer> sLastPageByName = new HashMap<String, Integer>();
    // 세션 단위 잠금 해제 상태: 현재 열려 있는 파일 딱 1개만 유지 (다른 파일 열거나 앱 종료 시 즉시 자동 재잠금!)
    private static volatile String sUnlockedEntryId = null;

    public static final class CacheEntry {
        public final String id;
        public final String displayName;
        public final long fileSize;
        public final int pageCount;
        public long lastOpenedAt;
        public final String fingerprint;
        public int lastPageIndex;
        public String pinHash;

        public CacheEntry(String id, String displayName, long fileSize, int pageCount, long lastOpenedAt, String fingerprint, int lastPageIndex, String pinHash) {
            this.id = id;
            this.displayName = displayName;
            this.fileSize = fileSize;
            this.pageCount = pageCount;
            this.lastOpenedAt = lastOpenedAt;
            this.fingerprint = fingerprint;
            this.lastPageIndex = Math.max(0, lastPageIndex);
            this.pinHash = (pinHash != null) ? pinHash : "";
        }

        public boolean isLocked() {
            return pinHash != null && !pinHash.isEmpty();
        }
    }

    public static boolean isEntryUnlockedInSession(String entryId) {
        return entryId != null && entryId.equals(sUnlockedEntryId);
    }

    public static void markEntryUnlockedInSession(String entryId) {
        sUnlockedEntryId = entryId;
    }

    public static void clearSessionUnlock() {
        sUnlockedEntryId = null;
    }

    private static String hashPin(String entryId, String pin) {
        if (entryId == null || pin == null || pin.isEmpty()) return "";
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] dig = md.digest(("gnfl_pdf_pin_v1:" + entryId + ":" + pin).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(dig.length * 2);
            for (byte b : dig) {
                sb.append(String.format(Locale.US, "%02x", b & 0xFF));
            }
            return sb.toString();
        } catch (Throwable t) {
            return Integer.toHexString((entryId + ":" + pin).hashCode());
        }
    }

    public static boolean setEntryPin(Context context, String id, String pin4) {
        if (context == null || id == null || pin4 == null || pin4.length() != 4) return false;
        synchronized (sLock) {
            List<CacheEntry> entries = loadEntriesLocked(context);
            for (CacheEntry e : entries) {
                if (id.equals(e.id)) {
                    e.pinHash = hashPin(id, pin4);
                    saveEntriesLocked(context, entries);
                    if (id.equals(sUnlockedEntryId)) {
                        sUnlockedEntryId = null;
                    }
                    Log.i(TAG, "PIN lock enabled for PDF: " + e.displayName);
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean verifyEntryPin(Context context, String id, String pin4) {
        if (context == null || id == null || pin4 == null || pin4.length() != 4) return false;
        synchronized (sLock) {
            List<CacheEntry> entries = loadEntriesLocked(context);
            for (CacheEntry e : entries) {
                if (id.equals(e.id)) {
                    return e.isLocked() && e.pinHash.equals(hashPin(id, pin4));
                }
            }
        }
        return false;
    }

    public static boolean clearEntryPin(Context context, String id, String pin4) {
        if (context == null || id == null || pin4 == null || pin4.length() != 4) return false;
        synchronized (sLock) {
            List<CacheEntry> entries = loadEntriesLocked(context);
            for (CacheEntry e : entries) {
                if (id.equals(e.id)) {
                    if (!e.isLocked() || !e.pinHash.equals(hashPin(id, pin4))) {
                        return false;
                    }
                    e.pinHash = "";
                    saveEntriesLocked(context, entries);
                    if (id.equals(sUnlockedEntryId)) {
                        sUnlockedEntryId = null;
                    }
                    Log.i(TAG, "PIN lock cleared for PDF: " + e.displayName);
                    return true;
                }
            }
        }
        return false;
    }

    public static File getCacheDir(Context context) {
        File dir = new File(context.getFilesDir(), CACHE_DIR_NAME);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static File getEntryFile(Context context, CacheEntry entry) {
        if (context == null || entry == null || entry.id == null) return null;
        return new File(getCacheDir(context), entry.id);
    }

    public static long getEffectiveMaxBytes(Context context) {
        try {
            File dir = getCacheDir(context);
            long usable = dir.getUsableSpace();
            if (usable > 0 && usable < LOW_STORAGE_THRESHOLD) {
                return LOW_STORAGE_MAX_BYTES;
            }
        } catch (Throwable ignored) {}
        return DEFAULT_MAX_BYTES;
    }

    public static List<CacheEntry> getRecentEntries(Context context) {
        if (context == null) return Collections.emptyList();
        synchronized (sLock) {
            List<CacheEntry> entries = loadEntriesLocked(context);
            boolean dirty = pruneMissingFilesLocked(context, entries);
            sortNewestFirst(entries);
            if (dirty) {
                saveEntriesLocked(context, entries);
            }
            return new ArrayList<CacheEntry>(entries);
        }
    }

    public static long getTotalCacheBytes(Context context) {
        if (context == null) return 0L;
        synchronized (sLock) {
            List<CacheEntry> entries = loadEntriesLocked(context);
            long total = 0L;
            File dir = getCacheDir(context);
            for (CacheEntry e : entries) {
                File f = new File(dir, e.id);
                if (f.exists()) {
                    total += f.length();
                }
            }
            return total;
        }
    }

    public static void touchEntry(Context context, String id) {
        if (context == null || id == null) return;
        synchronized (sLock) {
            List<CacheEntry> entries = loadEntriesLocked(context);
            boolean changed = false;
            for (CacheEntry e : entries) {
                if (id.equals(e.id)) {
                    e.lastOpenedAt = System.currentTimeMillis();
                    changed = true;
                    break;
                }
            }
            if (changed) {
                sortNewestFirst(entries);
                saveEntriesLocked(context, entries);
            }
        }
    }

    /**
     * 해당 PDF 파일에서 마지막으로 열었던 페이지 인덱스(0-based)를 반환합니다.
     */
    public static int getLastPageIndex(Context context, String displayName, String filePath) {
        if (context == null) return 0;
        String safeName = sanitizeDisplayName(displayName);
        String targetId = extractCacheId(context, filePath);

        synchronized (sLock) {
            // 1. 메모리 캐시 우선 확인 (방금 페이지를 넘겼을 때 즉시 반영)
            if (targetId != null && sLastPageByName.containsKey("id:" + targetId)) {
                return Math.max(0, sLastPageByName.get("id:" + targetId));
            }
            if (sLastPageByName.containsKey("name:" + safeName)) {
                return Math.max(0, sLastPageByName.get("name:" + safeName));
            }

            // 2. 영구 저장된 index.json에서 조회
            List<CacheEntry> entries = loadEntriesLocked(context);
            if (targetId != null) {
                for (CacheEntry e : entries) {
                    if (targetId.equals(e.id)) {
                        return Math.max(0, e.lastPageIndex);
                    }
                }
            }
            for (CacheEntry e : entries) {
                if (safeName.equals(e.displayName)) {
                    return Math.max(0, e.lastPageIndex);
                }
            }
        }
        return 0;
    }

    /**
     * 해당 PDF 파일에서 마지막으로 보고 있거나 삽입한 페이지 인덱스(0-based)를 기억합니다.
     */
    public static void saveLastPageIndex(final Context context, final String displayName, final String filePath, final int pageIndex) {
        if (context == null || pageIndex < 0) return;
        final Context appCtx = context.getApplicationContext();
        final String safeName = sanitizeDisplayName(displayName);
        final String targetId = extractCacheId(appCtx, filePath);

        synchronized (sLock) {
            if (targetId != null) {
                sLastPageByName.put("id:" + targetId, pageIndex);
            }
            sLastPageByName.put("name:" + safeName, pageIndex);
        }

        sExecutor.execute(new Runnable() {
            @Override
            public void run() {
                synchronized (sLock) {
                    List<CacheEntry> entries = loadEntriesLocked(appCtx);
                    boolean updated = false;
                    if (targetId != null) {
                        for (CacheEntry e : entries) {
                            if (targetId.equals(e.id)) {
                                if (e.lastPageIndex != pageIndex) {
                                    e.lastPageIndex = pageIndex;
                                    updated = true;
                                }
                                break;
                            }
                        }
                    }
                    if (!updated) {
                        for (CacheEntry e : entries) {
                            if (safeName.equals(e.displayName)) {
                                if (e.lastPageIndex != pageIndex) {
                                    e.lastPageIndex = pageIndex;
                                    updated = true;
                                }
                                break;
                            }
                        }
                    }
                    if (updated) {
                        saveEntriesLocked(appCtx, entries);
                    }
                }
            }
        });
    }

    private static String extractCacheId(Context context, String filePath) {
        if (context == null || filePath == null || filePath.isEmpty()) return null;
        try {
            File f = new File(filePath);
            if (getCacheDir(context).equals(f.getParentFile())) {
                return f.getName();
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static boolean deleteEntry(Context context, String id) {
        if (context == null || id == null) return false;
        synchronized (sLock) {
            List<CacheEntry> entries = loadEntriesLocked(context);
            boolean removed = false;
            Iterator<CacheEntry> it = entries.iterator();
            while (it.hasNext()) {
                CacheEntry e = it.next();
                if (id.equals(e.id)) {
                    File f = new File(getCacheDir(context), e.id);
                    if (f.exists()) {
                        f.delete();
                    }
                    it.remove();
                    removed = true;
                    break;
                }
            }
            if (removed) {
                saveEntriesLocked(context, entries);
            }
            return removed;
        }
    }

    public static void cacheFromUriAsync(final Context context, final Uri uri, final String displayName, final Runnable onDone) {
        if (context == null || uri == null) return;
        final Context appCtx = context.getApplicationContext();
        final String safeName = sanitizeDisplayName(displayName);
        sExecutor.execute(new Runnable() {
            @Override
            public void run() {
                File tempFile = null;
                try {
                    File dir = getCacheDir(appCtx);
                    tempFile = new File(dir, "tmp_" + System.currentTimeMillis() + ".pdf");
                    InputStream in = null;
                    BufferedOutputStream out = null;
                    try {
                        in = appCtx.getContentResolver().openInputStream(uri);
                        if (in == null) return;
                        out = new BufferedOutputStream(new FileOutputStream(tempFile), 65536);
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            out.write(buf, 0, n);
                        }
                        out.flush();
                    } finally {
                        if (in != null) try { in.close(); } catch (Throwable ignored) {}
                        if (out != null) try { out.close(); } catch (Throwable ignored) {}
                    }
                    commitTempFileToCache(appCtx, tempFile, safeName);
                    tempFile = null;
                } catch (Throwable t) {
                    Log.w(TAG, "cacheFromUriAsync failed for " + safeName, t);
                } finally {
                    if (tempFile != null && tempFile.exists()) {
                        tempFile.delete();
                    }
                    if (onDone != null) {
                        try { onDone.run(); } catch (Throwable ignored) {}
                    }
                }
            }
        });
    }

    public static void cacheFromFileAsync(final Context context, final File sourceFile, final String displayName, final Runnable onDone) {
        if (context == null || sourceFile == null || !sourceFile.exists()) return;
        final Context appCtx = context.getApplicationContext();
        final String safeName = sanitizeDisplayName(displayName != null ? displayName : sourceFile.getName());
        sExecutor.execute(new Runnable() {
            @Override
            public void run() {
                File tempFile = null;
                try {
                    File dir = getCacheDir(appCtx);
                    // 이미 캐시 폴더 내의 파일이면 lastOpenedAt만 갱신
                    if (dir.equals(sourceFile.getParentFile())) {
                        touchEntry(appCtx, sourceFile.getName());
                        return;
                    }
                    tempFile = new File(dir, "tmp_" + System.currentTimeMillis() + ".pdf");
                    BufferedInputStream in = null;
                    BufferedOutputStream out = null;
                    try {
                        in = new BufferedInputStream(new FileInputStream(sourceFile), 65536);
                        out = new BufferedOutputStream(new FileOutputStream(tempFile), 65536);
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            out.write(buf, 0, n);
                        }
                        out.flush();
                    } finally {
                        if (in != null) try { in.close(); } catch (Throwable ignored) {}
                        if (out != null) try { out.close(); } catch (Throwable ignored) {}
                    }
                    commitTempFileToCache(appCtx, tempFile, safeName);
                    tempFile = null;
                } catch (Throwable t) {
                    Log.w(TAG, "cacheFromFileAsync failed for " + safeName, t);
                } finally {
                    if (tempFile != null && tempFile.exists()) {
                        tempFile.delete();
                    }
                    if (onDone != null) {
                        try { onDone.run(); } catch (Throwable ignored) {}
                    }
                }
            }
        });
    }

    private static void commitTempFileToCache(Context appCtx, File tempFile, String displayName) {
        long size = tempFile.length();
        if (size <= 0L) {
            tempFile.delete();
            return;
        }
        int pageCount = probePageCount(tempFile);
        if (pageCount <= 0) {
            // 유효하지 않은 PDF 파일은 캐시하지 않음
            tempFile.delete();
            return;
        }

        String fingerprint = displayName + "|" + size;
        long now = System.currentTimeMillis();

        synchronized (sLock) {
            File dir = getCacheDir(appCtx);
            List<CacheEntry> entries = loadEntriesLocked(appCtx);
            pruneMissingFilesLocked(appCtx, entries);

            // 동일 파일(이름+크기) 이미 캐시에 있으면 중복 저장 방지 & 최근 열람 시각만 갱신
            for (CacheEntry existing : entries) {
                if (fingerprint.equals(existing.fingerprint)) {
                    File existingFile = new File(dir, existing.id);
                    if (existingFile.exists()) {
                        existing.lastOpenedAt = now;
                        tempFile.delete();
                        sortNewestFirst(entries);
                        evictLruLocked(appCtx, entries, existing.id);
                        saveEntriesLocked(appCtx, entries);
                        Log.i(TAG, "Updated existing PDF cache entry: " + displayName + " (" + formatSize(size) + ")");
                        return;
                    }
                }
            }

            String id = "pdf_" + now + ".pdf";
            File dest = new File(dir, id);
            if (!tempFile.renameTo(dest)) {
                tempFile.delete();
                return;
            }

            int memLastPage = 0;
            Integer savedMem = sLastPageByName.get("name:" + displayName);
            if (savedMem != null && savedMem >= 0 && savedMem < pageCount) {
                memLastPage = savedMem;
            }
            CacheEntry added = new CacheEntry(id, displayName, size, pageCount, now, fingerprint, memLastPage, "");
            entries.add(0, added);
            sortNewestFirst(entries);
            evictLruLocked(appCtx, entries, id);
            cleanupOrphanFilesLocked(appCtx, entries);
            saveEntriesLocked(appCtx, entries);
            Log.i(TAG, "Cached new PDF: " + displayName + " (" + pageCount + "p, " + formatSize(size) + ")");
        }
    }

    private static void evictLruLocked(Context appCtx, List<CacheEntry> entries, String protectId) {
        long maxBytes = getEffectiveMaxBytes(appCtx);
        File dir = getCacheDir(appCtx);

        long total = 0L;
        for (CacheEntry e : entries) {
            File f = new File(dir, e.id);
            if (f.exists()) total += f.length();
        }
        if (total <= maxBytes) return;

        // 오래된 순(리스트 뒤쪽)부터 삭제하되, 방금 연 파일(protectId)은 보존
        for (int i = entries.size() - 1; i >= 0 && total > maxBytes; i--) {
            CacheEntry e = entries.get(i);
            if (protectId != null && protectId.equals(e.id)) continue;
            File f = new File(dir, e.id);
            long len = f.exists() ? f.length() : e.fileSize;
            if (f.exists()) {
                f.delete();
            }
            total -= len;
            entries.remove(i);
            Log.i(TAG, "LRU evicted old PDF cache: " + e.displayName + " (" + formatSize(len) + ")");
        }
    }

    private static void cleanupOrphanFilesLocked(Context appCtx, List<CacheEntry> entries) {
        try {
            File dir = getCacheDir(appCtx);
            Set<String> validIds = new HashSet<String>();
            validIds.add(INDEX_FILE_NAME);
            for (CacheEntry e : entries) {
                validIds.add(e.id);
            }
            File[] files = dir.listFiles();
            if (files == null) return;
            for (File f : files) {
                String name = f.getName();
                if (!validIds.contains(name) && !name.startsWith("tmp_")) {
                    f.delete();
                }
            }
        } catch (Throwable ignored) {}
    }

    private static boolean pruneMissingFilesLocked(Context appCtx, List<CacheEntry> entries) {
        boolean dirty = false;
        File dir = getCacheDir(appCtx);
        Iterator<CacheEntry> it = entries.iterator();
        while (it.hasNext()) {
            CacheEntry e = it.next();
            File f = new File(dir, e.id);
            if (!f.exists() || f.length() <= 0L) {
                it.remove();
                dirty = true;
            }
        }
        return dirty;
    }

    private static void sortNewestFirst(List<CacheEntry> entries) {
        Collections.sort(entries, new Comparator<CacheEntry>() {
            @Override
            public int compare(CacheEntry a, CacheEntry b) {
                return Long.compare(b.lastOpenedAt, a.lastOpenedAt);
            }
        });
    }

    private static List<CacheEntry> loadEntriesLocked(Context appCtx) {
        List<CacheEntry> list = new ArrayList<CacheEntry>();
        File idxFile = new File(getCacheDir(appCtx), INDEX_FILE_NAME);
        if (!idxFile.exists()) return list;
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(idxFile);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = fis.read(buf)) > 0) {
                baos.write(buf, 0, n);
            }
            String json = new String(baos.toByteArray(), StandardCharsets.UTF_8);
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("id", "");
                String name = o.optString("displayName", "PDF 문서");
                long size = o.optLong("fileSize", 0L);
                int pages = o.optInt("pageCount", 0);
                long last = o.optLong("lastOpenedAt", 0L);
                String fp = o.optString("fingerprint", name + "|" + size);
                int lastPage = o.optInt("lastPageIndex", 0);
                String pinHash = o.optString("pinHash", "");
                if (!id.isEmpty()) {
                    list.add(new CacheEntry(id, name, size, pages, last, fp, lastPage, pinHash));
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "Failed to load PDF cache index", t);
        } finally {
            if (fis != null) try { fis.close(); } catch (Throwable ignored) {}
        }
        return list;
    }

    private static void saveEntriesLocked(Context appCtx, List<CacheEntry> entries) {
        File idxFile = new File(getCacheDir(appCtx), INDEX_FILE_NAME);
        File tmpFile = new File(getCacheDir(appCtx), INDEX_FILE_NAME + ".tmp");
        FileOutputStream fos = null;
        try {
            JSONArray arr = new JSONArray();
            for (CacheEntry e : entries) {
                JSONObject o = new JSONObject();
                o.put("id", e.id);
                o.put("displayName", e.displayName);
                o.put("fileSize", e.fileSize);
                o.put("pageCount", e.pageCount);
                o.put("lastOpenedAt", e.lastOpenedAt);
                o.put("fingerprint", e.fingerprint);
                o.put("lastPageIndex", e.lastPageIndex);
                if (e.pinHash != null && !e.pinHash.isEmpty()) {
                    o.put("pinHash", e.pinHash);
                }
                arr.put(o);
            }
            byte[] bytes = arr.toString().getBytes(StandardCharsets.UTF_8);
            fos = new FileOutputStream(tmpFile);
            fos.write(bytes);
            fos.flush();
            fos.close();
            fos = null;
            if (!tmpFile.renameTo(idxFile)) {
                // Fallback direct write
                fos = new FileOutputStream(idxFile);
                fos.write(bytes);
                fos.flush();
            }
        } catch (Throwable t) {
            Log.w(TAG, "Failed to save PDF cache index", t);
        } finally {
            if (fos != null) try { fos.close(); } catch (Throwable ignored) {}
            if (tmpFile.exists()) tmpFile.delete();
        }
    }

    private static int probePageCount(File pdfFile) {
        ParcelFileDescriptor pfd = null;
        PdfRenderer renderer = null;
        try {
            pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY);
            renderer = new PdfRenderer(pfd);
            return renderer.getPageCount();
        } catch (Throwable t) {
            return 0;
        } finally {
            if (renderer != null) try { renderer.close(); } catch (Throwable ignored) {}
            if (pfd != null) try { pfd.close(); } catch (Throwable ignored) {}
        }
    }

    private static String sanitizeDisplayName(String name) {
        if (name == null || name.trim().isEmpty()) return "PDF 문서.pdf";
        return name.trim();
    }

    public static String formatSize(long bytes) {
        if (bytes < 1024L) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb);
        double gb = mb / 1024.0;
        return String.format(Locale.US, "%.2f GB", gb);
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/PdfLinkQrManager.java` (696 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapRegionDecoder;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.widget.Toast;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Inflater;

/**
 * GNFL NOTE V1.7 - PDF 하이퍼링크 & QR코드 선택 툴 탭 연결 관리자
 *
 * - '선택' 툴로 PDF 페이지(또는 올가미로 오려낸 문제 이미지) 위의 링크/QR코드를 짧게 탭하면:
 *   1) PDF 원본 내장 하이퍼링크(/Subtype /Link, /Rect, /URI) 검사
 *   2) 원본 PDF 4K 벡터 크롭(또는 이미지 크롭) 후 ZXing QRCodeReader로 QR코드 디코딩
 *   3) 링크 발견 시 "링크로 연결할까요?" 확인 팝업 표시 -> 브라우저/앱으로 즉시 연결!
 */
public class PdfLinkQrManager {
    private static final String TAG = "PdfLinkQrManager";
    private static PdfLinkQrManager sInstance;

    private final HandlerThread mWorkerThread;
    private final Handler mWorkerHandler;
    private final Handler mUiHandler = new Handler(Looper.getMainLooper());
    private volatile boolean mBusy = false;

    private static final class ImageHit {
        final PdfPicker.PdfSourceRef pdfRef; // null이면 일반/올가미 이미지
        final String imagePath;
        final Rect bounds;

        ImageHit(PdfPicker.PdfSourceRef pdfRef, String imagePath, Rect bounds) {
            this.pdfRef = pdfRef;
            this.imagePath = imagePath;
            this.bounds = bounds;
        }
    }

    private static final class PdfUriLink {
        final RectF rect; // PDF 좌표계 (좌하단 원점)
        final String uri;

        PdfUriLink(RectF rect, String uri) {
            this.rect = rect;
            this.uri = uri;
        }
    }

    // PDF 파일 경로 -> 추출된 링크 목록 캐시
    private final Map<String, List<PdfUriLink>> mLinkCache = new HashMap<String, List<PdfUriLink>>();

    public static synchronized PdfLinkQrManager getInstance() {
        if (sInstance == null) {
            sInstance = new PdfLinkQrManager();
        }
        return sInstance;
    }

    private PdfLinkQrManager() {
        mWorkerThread = new HandlerThread("PdfLinkQrWorker");
        mWorkerThread.start();
        mWorkerHandler = new Handler(mWorkerThread.getLooper());
    }

    /**
     * '선택' 툴 상태에서 칠판 위를 짧게 탭했을 때 호출됩니다.
     * PDF 하이퍼링크 또는 QR코드가 감지되면 연결 확인 팝업을 띄웁니다.
     */
    public void handleSelectTap(final Activity activity, final float screenX, final float screenY) {
        if (activity == null || mBusy) return;

        final ImageHit hit = findImageShapeAtPoint(activity, screenX, screenY);
        if (hit == null || hit.bounds.width() <= 0 || hit.bounds.height() <= 0) {
            Log.i(TAG, "Select tap (" + (int) screenX + "," + (int) screenY + "): no ImageShape under point");
            return;
        }

        final float u = (screenX - hit.bounds.left) / (float) hit.bounds.width();
        final float v = (screenY - hit.bounds.top) / (float) hit.bounds.height();
        if (u < 0f || u > 1f || v < 0f || v > 1f) return;
        Log.i(TAG, String.format("Select tap (%.0f,%.0f) -> u=%.3f, v=%.3f, pdf=%s, page=%d",
                screenX, screenY, u, v,
                (hit.pdfRef != null ? (hit.pdfRef.filePath != null ? hit.pdfRef.filePath : String.valueOf(hit.pdfRef.uri)) : "img"),
                (hit.pdfRef != null ? hit.pdfRef.pageIndex + 1 : -1)));

        runLinkQrDetection(activity, hit.pdfRef, hit.imagePath, u, v);
    }

    /**
     * V3.0 세로 스크롤 PDF 모드에서 '선택' 툴로 탭했을 때 원본 PDF 페이지의 (u, v) 좌표를 직접 검사합니다.
     */
    public void handleDirectPdfTap(final Activity activity, final String filePath, final Uri uri,
                                   final int pageIndex, final float u, final float v) {
        if (activity == null || mBusy) return;
        if (u < 0f || u > 1f || v < 0f || v > 1f) return;
        if (filePath == null && uri == null) return;
        PdfPicker.PdfSourceRef ref = new PdfPicker.PdfSourceRef(uri, filePath, pageIndex);
        runLinkQrDetection(activity, ref, null, u, v);
    }

    private void runLinkQrDetection(final Activity activity, final PdfPicker.PdfSourceRef pdfRef,
                                    final String imagePath, final float u, final float v) {
        mBusy = true;
        mWorkerHandler.post(new Runnable() {
            @Override
            public void run() {
                String foundUrl = null;
                boolean isQr = false;
                try {
                    if (pdfRef != null) {
                        // 1. PDF 내장 하이퍼링크(/URI) 우선 검사
                        foundUrl = findPdfHyperlinkAt(activity, pdfRef, u, v);
                        if (foundUrl != null) {
                            Log.i(TAG, "Matched PDF embedded hyperlink: " + foundUrl);
                        } else {
                            // 2. 원본 PDF 4K 벡터 크롭 후 QR코드 디코딩
                            foundUrl = decodeQrFromPdfSource(activity, pdfRef, u, v);
                            if (foundUrl != null) {
                                isQr = true;
                                Log.i(TAG, "Decoded QR from PDF page " + (pdfRef.pageIndex + 1) + ": " + foundUrl);
                            }
                        }
                    }

                    // 3. PDF가 아니거나(예: 올가미 스크랩 이미지) PDF 크롭 실패 시 이미지 파일 자체에서 QR 디코딩
                    if (foundUrl == null && imagePath != null && !imagePath.isEmpty()) {
                        foundUrl = decodeQrFromImageFile(imagePath, u, v);
                        if (foundUrl != null) {
                            isQr = true;
                            Log.i(TAG, "Decoded QR from ImageShape: " + foundUrl);
                        }
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "runLinkQrDetection error", t);
                } finally {
                    mBusy = false;
                }

                if (foundUrl != null && !foundUrl.trim().isEmpty()) {
                    final String target = foundUrl.trim();
                    final boolean fromQr = isQr;
                    mUiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            showLinkConfirmDialog(activity, target, fromQr);
                        }
                    });
                }
            }
        });
    }

    private ImageHit findImageShapeAtPoint(Activity activity, float x, float y) {
        try {
            Field fP4a = activity.getClass().getDeclaredField("t");
            fP4a.setAccessible(true);
            Object p4a = fP4a.get(activity);
            if (p4a == null) return null;

            Object stateHolder = p4a.getClass().getMethod("a").invoke(p4a);
            if (stateHolder == null) return null;

            Object page = stateHolder.getClass().getMethod("m0").invoke(stateHolder);
            if (page == null) return null;

            int count = (Integer) page.getClass().getMethod("size").invoke(page);
            Method mGetShape = page.getClass().getMethod("get", int.class);

            int ix = Math.round(x);
            int iy = Math.round(y);
            for (int i = count - 1; i >= 0; i--) {
                Object shape = mGetShape.invoke(page, i);
                if (shape == null) continue;
                if (!shape.getClass().getName().contains("ImageShape")) continue;

                Rect b = (Rect) shape.getClass().getMethod("getBounds").invoke(shape);
                if (b == null || !b.contains(ix, iy)) continue;

                String resPath = readStringField(shape, "mResourcePath");
                String savePath = readStringField(shape, "mSavePath");
                PdfPicker.PdfSourceRef ref = PdfPicker.findPdfSourceForPath(resPath);
                if (ref == null) ref = PdfPicker.findPdfSourceForPath(savePath);

                String bestImgPath = (resPath != null && new File(resPath).exists()) ? resPath : savePath;
                return new ImageHit(ref, bestImgPath, new Rect(b));
            }
        } catch (Throwable t) {
            Log.w(TAG, "findImageShapeAtPoint skipped: " + t.getMessage());
        }
        return null;
    }

    private static String readStringField(Object obj, String fieldName) {
        Class<?> c = obj.getClass();
        while (c != null && c != Object.class) {
            try {
                Field f = c.getDeclaredField(fieldName);
                f.setAccessible(true);
                Object val = f.get(obj);
                if (val instanceof String) return (String) val;
                return null;
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            } catch (Throwable t) {
                return null;
            }
        }
        return null;
    }

    /**
     * 원본 PDF에서 /Subtype /Link + /Rect + /URI 주석을 경량 파싱해 탭 좌표와 매칭합니다.
     */
    private String findPdfHyperlinkAt(Activity activity, PdfPicker.PdfSourceRef ref, float u, float v) {
        ParcelFileDescriptor pfd = null;
        PdfRenderer renderer = null;
        PdfRenderer.Page page = null;
        try {
            pfd = openPdfDescriptor(activity, ref);
            if (pfd == null) return null;
            renderer = new PdfRenderer(pfd);
            if (ref.pageIndex < 0 || ref.pageIndex >= renderer.getPageCount()) return null;
            page = renderer.openPage(ref.pageIndex);
            float pw = page.getWidth();
            float ph = page.getHeight();
            page.close();
            page = null;
            renderer.close();
            renderer = null;
            pfd.close();
            pfd = null;

            String cacheKey = (ref.filePath != null) ? ref.filePath : (ref.uri != null ? ref.uri.toString() : null);
            if (cacheKey == null) return null;

            List<PdfUriLink> links;
            synchronized (mLinkCache) {
                links = mLinkCache.get(cacheKey);
            }
            if (links == null) {
                links = parsePdfUriLinks(activity, ref);
                synchronized (mLinkCache) {
                    if (mLinkCache.size() > 8) mLinkCache.clear();
                    mLinkCache.put(cacheKey, links);
                }
            }
            if (links.isEmpty()) return null;

            // PDF 좌표계: 좌하단 (0, 0), 우상단 (pw, ph)
            float pdfX = u * pw;
            float pdfY = (1f - v) * ph;
            float pad = 12f;
            for (PdfUriLink link : links) {
                if (pdfX >= link.rect.left - pad && pdfX <= link.rect.right + pad
                        && pdfY >= link.rect.bottom - pad && pdfY <= link.rect.top + pad) {
                    return link.uri;
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "findPdfHyperlinkAt skipped: " + t.getMessage());
        } finally {
            try { if (page != null) page.close(); } catch (Throwable ignored) {}
            try { if (renderer != null) renderer.close(); } catch (Throwable ignored) {}
            try { if (pfd != null) pfd.close(); } catch (Throwable ignored) {}
        }
        return null;
    }

    private List<PdfUriLink> parsePdfUriLinks(Activity activity, PdfPicker.PdfSourceRef ref) {
        List<PdfUriLink> result = new ArrayList<PdfUriLink>();
        InputStream in = null;
        try {
            // 대용량 PDF에서 메모리 절약을 위해 청크(4MB) 단위로 스캔하며 /URI + /Rect 링크 사전 추출
            if (ref.filePath != null && new File(ref.filePath).exists()) {
                File f = new File(ref.filePath);
                if (f.length() > 60L * 1024L * 1024L) {
                    // 60MB 초과는 스캔 비용이 크므로 스킵 (QR 디코딩이 즉시 처리)
                    return result;
                }
                in = new FileInputStream(f);
            } else if (ref.uri != null) {
                in = activity.getContentResolver().openInputStream(ref.uri);
            }
            if (in == null) return result;

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            int total = 0;
            int limit = 25 * 1024 * 1024;
            while ((n = in.read(buf)) > 0 && total < limit) {
                baos.write(buf, 0, n);
                total += n;
            }
            byte[] fileBytes = baos.toByteArray();
            StringBuilder allText = new StringBuilder(fileBytes.length + 65536);
            allText.append(new String(fileBytes, StandardCharsets.ISO_8859_1));

            // PDF 1.5+ 압축 오브젝트 스트림(/Type /ObjStm + /FlateDecode)도 함께 압축 해제해 링크 주석 추출
            appendDecompressedObjStreams(fileBytes, allText);
            String raw = allText.toString();

            Pattern pRect = Pattern.compile("/Rect\\s*\\[\\s*([0-9.\\-]+)\\s+([0-9.\\-]+)\\s+([0-9.\\-]+)\\s+([0-9.\\-]+)\\s*\\]");
            Pattern pUri = Pattern.compile("/URI\\s*\\(([^\\)]{4,800})\\)");

            // 간접 참조 (/A 123 0 R)용 URI 맵 수집
            Map<String, String> objUriMap = new HashMap<String, String>();
            Pattern pObjUri = Pattern.compile("(\\d+)\\s+0\\s+obj\\s*<<.{0,500}?/URI\\s*\\(([^\\)]{4,800})\\)", Pattern.DOTALL);
            Matcher mObj = pObjUri.matcher(raw);
            while (mObj.find()) {
                objUriMap.put(mObj.group(1), unescapePdfString(mObj.group(2)));
            }
            Pattern pActionRef = Pattern.compile("/A\\s+(\\d+)\\s+0\\s+R");

            // 중첩 사전(/A << /S /URI /URI (...) >>)을 포함해 균형 괄호 << ... >> 단위로 모든 /Subtype /Link 추출
            Pattern pSubtypeLink = Pattern.compile("/Subtype\\s*/Link\\b");
            Matcher mSub = pSubtypeLink.matcher(raw);
            while (mSub.find()) {
                String block = extractEnclosingPdfDict(raw, mSub.start());
                if (block == null) continue;
                Matcher mr = pRect.matcher(block);
                if (!mr.find()) continue;
                float x1 = Float.parseFloat(mr.group(1));
                float y1 = Float.parseFloat(mr.group(2));
                float x2 = Float.parseFloat(mr.group(3));
                float y2 = Float.parseFloat(mr.group(4));
                RectF rect = new RectF(Math.min(x1, x2), Math.max(y1, y2), Math.max(x1, x2), Math.min(y1, y2));

                String uri = null;
                Matcher mu = pUri.matcher(block);
                if (mu.find()) {
                    uri = unescapePdfString(mu.group(1));
                } else {
                    Matcher ma = pActionRef.matcher(block);
                    if (ma.find()) {
                        uri = objUriMap.get(ma.group(1));
                    }
                }
                if (uri != null && !uri.isEmpty()) {
                    result.add(new PdfUriLink(rect, uri));
                }
            }
            Log.i(TAG, "Parsed " + result.size() + " embedded /URI links from PDF");
        } catch (Throwable t) {
            Log.w(TAG, "parsePdfUriLinks skipped: " + t.getMessage());
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
        }
        return result;
    }

    /**
     * pos를 감싸는 가장 바깥쪽 PDF 사전(<< ... >>)을 중첩 깊이까지 추적해 추출합니다.
     */
    private static String extractEnclosingPdfDict(String raw, int pos) {
        int start = -1;
        int depth = 0;
        int minSearch = Math.max(0, pos - 1200);
        for (int i = pos - 1; i >= minSearch; i--) {
            char c = raw.charAt(i);
            if (c == '>' && i > 0 && raw.charAt(i - 1) == '>') {
                depth++;
                i--;
            } else if (c == '<' && i > 0 && raw.charAt(i - 1) == '<') {
                if (depth == 0) {
                    start = i - 1;
                    break;
                }
                depth--;
                i--;
            }
        }
        if (start < 0) return null;

        int end = -1;
        depth = 0;
        int maxSearch = Math.min(raw.length() - 1, start + 2400);
        for (int i = start; i < maxSearch; i++) {
            char c = raw.charAt(i);
            if (c == '<' && raw.charAt(i + 1) == '<') {
                depth++;
                i++;
            } else if (c == '>' && raw.charAt(i + 1) == '>') {
                depth--;
                i++;
                if (depth == 0) {
                    end = i + 1;
                    break;
                }
            }
        }
        if (end <= start) return null;
        return raw.substring(start, end);
    }

    /**
     * PDF 1.5+의 /Type /ObjStm (/FlateDecode) 스트림을 해제해 텍스트 버퍼에 추가합니다.
     */
    private static void appendDecompressedObjStreams(byte[] fileBytes, StringBuilder out) {
        try {
            String raw = out.toString();
            int idx = 0;
            int count = 0;
            while (count < 40 && (idx = raw.indexOf("/ObjStm", idx)) >= 0) {
                int sIdx = raw.indexOf("stream", idx);
                if (sIdx < 0 || sIdx - idx > 500) {
                    idx += 7;
                    continue;
                }
                int dataStart = sIdx + 6;
                if (dataStart < fileBytes.length && fileBytes[dataStart] == '\r') dataStart++;
                if (dataStart < fileBytes.length && fileBytes[dataStart] == '\n') dataStart++;

                int endIdx = raw.indexOf("endstream", dataStart);
                if (endIdx < 0 || endIdx <= dataStart) {
                    idx = dataStart;
                    continue;
                }
                int dataLen = endIdx - dataStart;
                if (dataLen > 0 && dataLen < 2 * 1024 * 1024) {
                    Inflater inflater = new Inflater();
                    try {
                        inflater.setInput(fileBytes, dataStart, dataLen);
                        ByteArrayOutputStream dec = new ByteArrayOutputStream();
                        byte[] buf = new byte[16384];
                        int maxOut = 2 * 1024 * 1024;
                        while (!inflater.finished() && dec.size() < maxOut) {
                            int r = inflater.inflate(buf);
                            if (r <= 0) break;
                            dec.write(buf, 0, r);
                        }
                        if (dec.size() > 0) {
                            out.append('\n').append(new String(dec.toByteArray(), StandardCharsets.ISO_8859_1));
                        }
                    } catch (Throwable ignored) {
                    } finally {
                        inflater.end();
                    }
                }
                count++;
                idx = endIdx + 9;
            }
        } catch (Throwable ignored) {}
    }

    private static String unescapePdfString(String s) {
        if (s == null) return null;
        return s.replace("\\(", "(").replace("\\)", ")").replace("\\\\", "\\").trim();
    }

    /**
     * 원본 PDF에서 탭 위치 주변을 4K 고해상도로 크롭 렌더링하여 QR코드를 디코딩합니다.
     * (작은 문제집 QR코드도 정확히 읽도록 좁은 범위 + 넓은 범위 2단계 시도)
     */
    private String decodeQrFromPdfSource(Activity activity, PdfPicker.PdfSourceRef ref, float u, float v) {
        ParcelFileDescriptor pfd = null;
        PdfRenderer renderer = null;
        PdfRenderer.Page pdfPage = null;
        try {
            pfd = openPdfDescriptor(activity, ref);
            if (pfd == null) return null;
            renderer = new PdfRenderer(pfd);
            if (ref.pageIndex < 0 || ref.pageIndex >= renderer.getPageCount()) return null;
            pdfPage = renderer.openPage(ref.pageIndex);

            int pw = pdfPage.getWidth();
            int ph = pdfPage.getHeight();
            float cx = u * pw;
            float cy = v * ph;

            // 1차: 정밀 크롭(폭 14% -> 640px), 2차: 여유 크롭(폭 26% -> 768px)
            float[] radiiRatios = new float[] { 0.075f, 0.14f };
            int[] outSizes = new int[] { 640, 768 };

            for (int pass = 0; pass < radiiRatios.length; pass++) {
                float half = Math.max(36f, pw * radiiRatios[pass]);
                float left = Math.max(0f, cx - half);
                float top = Math.max(0f, cy - half);
                float right = Math.min(pw, cx + half);
                float bottom = Math.min(ph, cy + half);
                float cw = Math.max(1f, right - left);
                float ch = Math.max(1f, bottom - top);

                int outW = outSizes[pass];
                int outH = Math.max(1, Math.round(outW * (ch / cw)));
                Bitmap bmp = null;
                try {
                    bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
                    Canvas canvas = new Canvas(bmp);
                    canvas.drawColor(Color.WHITE);
                    Matrix m = new Matrix();
                    m.postTranslate(-left, -top);
                    m.postScale(outW / cw, outH / ch);
                    pdfPage.render(bmp, null, m, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);

                    String decoded = decodeQrBitmap(bmp);
                    if (decoded != null) return decoded;
                } finally {
                    if (bmp != null && !bmp.isRecycled()) bmp.recycle();
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "decodeQrFromPdfSource error: " + t.getMessage());
        } finally {
            try { if (pdfPage != null) pdfPage.close(); } catch (Throwable ignored) {}
            try { if (renderer != null) renderer.close(); } catch (Throwable ignored) {}
            try { if (pfd != null) pfd.close(); } catch (Throwable ignored) {}
        }
        return null;
    }

    /**
     * 올가미로 오려낸 이미지나 일반 이미지 파일에서 탭 위치 주변을 크롭해 QR코드를 디코딩합니다.
     */
    private String decodeQrFromImageFile(String imagePath, float u, float v) {
        BitmapRegionDecoder decoder = null;
        try {
            File f = new File(imagePath);
            if (!f.exists() || !f.canRead()) return null;

            BitmapFactory.Options boundsOpts = new BitmapFactory.Options();
            boundsOpts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(imagePath, boundsOpts);
            int iw = boundsOpts.outWidth;
            int ih = boundsOpts.outHeight;
            if (iw <= 0 || ih <= 0) return null;

            decoder = BitmapRegionDecoder.newInstance(imagePath, false);
            int cx = Math.round(u * iw);
            int cy = Math.round(v * ih);

            float[] radii = new float[] { 0.14f, 0.28f };
            for (float r : radii) {
                int half = Math.max(80, Math.round(Math.min(iw, ih) * r));
                int l = Math.max(0, cx - half);
                int t = Math.max(0, cy - half);
                int ri = Math.min(iw, cx + half);
                int b = Math.min(ih, cy + half);
                if (ri - l < 24 || b - t < 24) continue;

                Bitmap crop = null;
                try {
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
                    int maxDim = Math.max(ri - l, b - t);
                    if (maxDim > 1024) {
                        opts.inSampleSize = 2;
                    }
                    crop = decoder.decodeRegion(new Rect(l, t, ri, b), opts);
                    if (crop != null) {
                        String decoded = decodeQrBitmap(crop);
                        if (decoded != null) return decoded;
                    }
                } finally {
                    if (crop != null && !crop.isRecycled()) crop.recycle();
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "decodeQrFromImageFile error: " + t.getMessage());
        } finally {
            try { if (decoder != null) decoder.recycle(); } catch (Throwable ignored) {}
        }
        return null;
    }

    private String decodeQrBitmap(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return null;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int[] pixels = new int[w * h];
        bmp.getPixels(pixels, 0, w, 0, 0, w, h);

        RGBLuminanceSource source = new RGBLuminanceSource(w, h, pixels);
        Map<DecodeHintType, Object> hints = new EnumMap<DecodeHintType, Object>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");

        QRCodeReader reader = new QRCodeReader();
        try {
            Result res = reader.decode(new BinaryBitmap(new HybridBinarizer(source)), hints);
            if (res != null && res.getText() != null && !res.getText().isEmpty()) {
                return res.getText();
            }
        } catch (Throwable ignored) {
            reader.reset();
        }
        try {
            Result res = reader.decode(new BinaryBitmap(new GlobalHistogramBinarizer(source)), hints);
            if (res != null && res.getText() != null && !res.getText().isEmpty()) {
                return res.getText();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private ParcelFileDescriptor openPdfDescriptor(Activity activity, PdfPicker.PdfSourceRef ref) {
        try {
            if (ref.filePath != null && new File(ref.filePath).exists()) {
                return ParcelFileDescriptor.open(new File(ref.filePath), ParcelFileDescriptor.MODE_READ_ONLY);
            }
            if (ref.uri != null) {
                return activity.getContentResolver().openFileDescriptor(ref.uri, "r");
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private void showLinkConfirmDialog(final Activity activity, final String content, boolean fromQr) {
        if (activity == null || activity.isFinishing()) return;
        try {
            final boolean isUrl = content.startsWith("http://") || content.startsWith("https://")
                    || content.startsWith("www.") || content.startsWith("mailto:") || content.startsWith("tel:");
            final String launchUrl = content.startsWith("www.") ? ("https://" + content) : content;

            AlertDialog.Builder builder = new AlertDialog.Builder(activity);
            if (isUrl) {
                builder.setTitle(fromQr ? "📱 QR코드 링크 연결" : "🔗 PDF 링크 연결");
                builder.setMessage("해당 링크로 연결할까요?\n\n" + content);
                builder.setPositiveButton("연결하기", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(launchUrl));
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            activity.startActivity(intent);
                        } catch (Throwable t) {
                            android.widget.Toast.makeText(activity, "링크를 열 수 없습니다: " + t.getMessage(), android.widget.Toast.LENGTH_SHORT).show();
                        }
                    }
                });
                builder.setNegativeButton("취소", null);
            } else {
                builder.setTitle("📱 QR코드 내용");
                builder.setMessage(content);
                builder.setPositiveButton("복사", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                            if (cm != null) {
                                cm.setPrimaryClip(ClipData.newPlainText("QR", content));
                                android.widget.Toast.makeText(activity, "클립보드에 복사되었습니다.", android.widget.Toast.LENGTH_SHORT).show();
                            }
                        } catch (Throwable ignored) {}
                    }
                });
                builder.setNegativeButton("닫기", null);
            }
            builder.show();
        } catch (Throwable t) {
            Log.e(TAG, "showLinkConfirmDialog failed", t);
        }
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/PdfPageSelectorDialog.java` (593 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 좌측: 초고속 페이지 번호 미니 아이콘 그리드 (썸네일 디코딩 지연 0ms)
 * 우측: 선택한 페이지 즉시 고화질 미리보기
 * 하단: 확인 버튼으로 해당 페이지 바로 열기/이동
 */
public class PdfPageSelectorDialog {

    public interface OnPageConfirmedListener {
        void onPageConfirmed(int pageIndex, boolean saveToCache);
        void onCancelled();
    }

    private final Activity mActivity;
    private final String mFilePath;
    private final Uri mUri;
    private final String mDisplayName;
    private final int mInitialPage;
    private final boolean mShowSaveCacheCheckbox;
    private final OnPageConfirmedListener mListener;

    private Dialog mDialog;
    private GridView mGridView;
    private PageGridAdapter mAdapter;
    private ImageView mPreviewImage;
    private ProgressBar mPreviewLoading;
    private TextView mHeaderSub;
    private TextView mPreviewCaption;
    private Button mBtnConfirm;
    private CheckBox mChkSaveCache;
    private EditText mJumpInput;

    private ParcelFileDescriptor mPfd;
    private PdfRenderer mRenderer;
    private int mPageCount = 0;
    private int mSelectedPage = 0;
    private Bitmap mCurrentPreviewBmp;

    private HandlerThread mWorkerThread;
    private Handler mWorkerHandler;
    private final Handler mUiHandler = new Handler(Looper.getMainLooper());
    private final AtomicInteger mPreviewSeq = new AtomicInteger(0);
    private boolean mConfirmed = false;
    private boolean mClosed = false;

    public PdfPageSelectorDialog(Activity activity, String filePath, Uri uri,
                                 String displayName, int initialPage,
                                 boolean showSaveCacheCheckbox,
                                 OnPageConfirmedListener listener) {
        mActivity = activity;
        mFilePath = filePath;
        mUri = uri;
        mDisplayName = (displayName != null && !displayName.isEmpty()) ? displayName : "PDF 문서";
        mInitialPage = Math.max(0, initialPage);
        mShowSaveCacheCheckbox = showSaveCacheCheckbox;
        mListener = listener;
    }

    public void show() {
        if (mActivity == null || mActivity.isFinishing()) return;

        mWorkerThread = new HandlerThread("PdfPageSelectorWorker");
        mWorkerThread.start();
        mWorkerHandler = new Handler(mWorkerThread.getLooper());

        mDialog = new Dialog(mActivity, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen);
        mDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        mDialog.setCanceledOnTouchOutside(true);
        mDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialog) {
                cleanup();
                if (!mConfirmed && mListener != null) {
                    mListener.onCancelled();
                }
            }
        });

        FrameLayout backdrop = new FrameLayout(mActivity);
        backdrop.setBackgroundColor(0x990F172A);
        backdrop.setOnClickListener(v -> mDialog.dismiss());

        DisplayMetrics dm = mActivity.getResources().getDisplayMetrics();
        int dlgW = Math.round(dm.widthPixels * 0.84f);
        int dlgH = Math.round(dm.heightPixels * 0.82f);

        LinearLayout card = new LinearLayout(mActivity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.WHITE);
        cardBg.setCornerRadius(dp(20));
        cardBg.setStroke(dp(1), Color.parseColor("#CBD5E1"));
        card.setBackground(cardBg);
        card.setElevation(dp(16));

        // 1. 상단 헤더
        card.addView(buildHeaderBar(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(createHLine());

        // 2. 중앙 좌/우 분할 영역
        LinearLayout body = new LinearLayout(mActivity);
        body.setOrientation(LinearLayout.HORIZONTAL);
        body.setPadding(dp(18), dp(14), dp(18), dp(14));

        // 좌측: 페이지 번호 작은 아이콘 그리드 (52%)
        LinearLayout leftPane = new LinearLayout(mActivity);
        leftPane.setOrientation(LinearLayout.VERTICAL);

        TextView leftTitle = new TextView(mActivity);
        leftTitle.setText("페이지 선택");
        leftTitle.setTextColor(Color.parseColor("#475569"));
        leftTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        leftTitle.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams ltlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ltlp.bottomMargin = dp(8);
        leftPane.addView(leftTitle, ltlp);

        mGridView = new GridView(mActivity);
        mGridView.setNumColumns(6);
        mGridView.setHorizontalSpacing(dp(8));
        mGridView.setVerticalSpacing(dp(8));
        mGridView.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        mGridView.setScrollBarStyle(View.SCROLLBARS_OUTSIDE_OVERLAY);
        mAdapter = new PageGridAdapter();
        mGridView.setAdapter(mAdapter);
        leftPane.addView(mGridView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        body.addView(leftPane, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.08f));

        // 세로 구분선
        View vDiv = new View(mActivity);
        vDiv.setBackgroundColor(Color.parseColor("#E2E8F0"));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(dp(1), ViewGroup.LayoutParams.MATCH_PARENT);
        vlp.setMargins(dp(16), 0, dp(16), 0);
        body.addView(vDiv, vlp);

        // 우측: 선택한 페이지 고화질 미리보기 (48%)
        LinearLayout rightPane = new LinearLayout(mActivity);
        rightPane.setOrientation(LinearLayout.VERTICAL);
        rightPane.setGravity(Gravity.CENTER_HORIZONTAL);

        mPreviewCaption = new TextView(mActivity);
        mPreviewCaption.setText("미리보기 준비 중...");
        mPreviewCaption.setTextColor(Color.parseColor("#0F172A"));
        mPreviewCaption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        mPreviewCaption.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams pclp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pclp.bottomMargin = dp(8);
        rightPane.addView(mPreviewCaption, pclp);

        FrameLayout previewBox = new FrameLayout(mActivity);
        GradientDrawable pBg = new GradientDrawable();
        pBg.setColor(Color.parseColor("#F1F5F9"));
        pBg.setCornerRadius(dp(14));
        pBg.setStroke(dp(1), Color.parseColor("#CBD5E1"));
        previewBox.setBackground(pBg);
        previewBox.setPadding(dp(10), dp(10), dp(10), dp(10));

        mPreviewImage = new ImageView(mActivity);
        mPreviewImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        previewBox.addView(mPreviewImage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mPreviewLoading = new ProgressBar(mActivity);
        mPreviewLoading.setVisibility(View.VISIBLE);
        previewBox.addView(mPreviewLoading, new FrameLayout.LayoutParams(
                dp(40), dp(40), Gravity.CENTER));

        rightPane.addView(previewBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        body.addView(rightPane, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.0f));

        card.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // 3. 하단 확인/취소 바
        card.addView(createHLine());
        card.addView(buildFooterBar(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        backdrop.addView(card, new FrameLayout.LayoutParams(dlgW, dlgH, Gravity.CENTER));
        mDialog.setContentView(backdrop);
        mDialog.show();

        openPdfMetadataAsync();
    }

    private LinearLayout buildHeaderBar() {
        LinearLayout bar = new LinearLayout(mActivity);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(22), dp(14), dp(18), dp(14));

        LinearLayout titleCol = new LinearLayout(mActivity);
        titleCol.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(mActivity);
        title.setText(mDisplayName);
        title.setSingleLine(true);
        title.setTextColor(Color.parseColor("#0F172A"));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(title);

        mHeaderSub = new TextView(mActivity);
        mHeaderSub.setText("페이지 정보를 불러오는 중...");
        mHeaderSub.setTextColor(Color.parseColor("#64748B"));
        mHeaderSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        titleCol.addView(mHeaderSub);

        bar.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // 직접 번호 입력 점프 박스
        mJumpInput = new EditText(mActivity);
        mJumpInput.setHint("쪽 번호");
        mJumpInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        mJumpInput.setImeOptions(EditorInfo.IME_ACTION_GO);
        mJumpInput.setSingleLine(true);
        mJumpInput.setGravity(Gravity.CENTER);
        mJumpInput.setTextColor(Color.parseColor("#0F172A"));
        mJumpInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        mJumpInput.setPadding(dp(10), dp(6), dp(10), dp(6));
        GradientDrawable inBg = new GradientDrawable();
        inBg.setColor(Color.parseColor("#F8FAFC"));
        inBg.setCornerRadius(dp(10));
        inBg.setStroke(dp(1), Color.parseColor("#CBD5E1"));
        mJumpInput.setBackground(inBg);
        mJumpInput.setOnEditorActionListener((v, actionId, event) -> {
            applyJumpInput();
            return true;
        });
        bar.addView(mJumpInput, new LinearLayout.LayoutParams(dp(84), dp(38)));

        Button btnJump = new Button(mActivity);
        btnJump.setText("찾기");
        btnJump.setAllCaps(false);
        btnJump.setTextColor(Color.WHITE);
        btnJump.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        btnJump.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable jBg = new GradientDrawable();
        jBg.setColor(Color.parseColor("#334155"));
        jBg.setCornerRadius(dp(10));
        btnJump.setBackground(jBg);
        btnJump.setOnClickListener(v -> applyJumpInput());
        LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(dp(64), dp(38));
        jlp.leftMargin = dp(6);
        bar.addView(btnJump, jlp);

        Button btnX = new Button(mActivity);
        btnX.setText("✕");
        btnX.setTextColor(Color.parseColor("#64748B"));
        btnX.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        btnX.setBackgroundColor(Color.TRANSPARENT);
        btnX.setOnClickListener(v -> mDialog.dismiss());
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(dp(42), dp(38));
        xlp.leftMargin = dp(8);
        bar.addView(btnX, xlp);

        return bar;
    }

    private LinearLayout buildFooterBar() {
        LinearLayout bar = new LinearLayout(mActivity);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(20), dp(12), dp(20), dp(12));

        if (mShowSaveCacheCheckbox) {
            mChkSaveCache = new CheckBox(mActivity);
            mChkSaveCache.setText("최근 파일 캐시에 저장 (최대 3GB)");
            mChkSaveCache.setChecked(false); // 기본값 체크 해제 (공용 칠판 실수 방지)
            mChkSaveCache.setTextColor(Color.parseColor("#1E293B"));
            mChkSaveCache.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            mChkSaveCache.setTypeface(Typeface.DEFAULT_BOLD);
            bar.addView(mChkSaveCache, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        bar.addView(new View(mActivity), new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnCancel = new Button(mActivity);
        btnCancel.setText("취소");
        btnCancel.setAllCaps(false);
        btnCancel.setTextColor(Color.parseColor("#475569"));
        btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        btnCancel.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable cBg = new GradientDrawable();
        cBg.setColor(Color.parseColor("#F1F5F9"));
        cBg.setCornerRadius(dp(12));
        btnCancel.setBackground(cBg);
        btnCancel.setOnClickListener(v -> mDialog.dismiss());
        bar.addView(btnCancel, new LinearLayout.LayoutParams(dp(104), dp(44)));

        mBtnConfirm = new Button(mActivity);
        mBtnConfirm.setText("확인");
        mBtnConfirm.setAllCaps(false);
        mBtnConfirm.setTextColor(Color.WHITE);
        mBtnConfirm.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        mBtnConfirm.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable okBg = new GradientDrawable();
        okBg.setColor(Color.parseColor("#00A884"));
        okBg.setCornerRadius(dp(12));
        mBtnConfirm.setBackground(okBg);
        mBtnConfirm.setEnabled(false);
        mBtnConfirm.setOnClickListener(v -> {
            if (mPageCount <= 0) return;
            mConfirmed = true;
            int target = Math.max(0, Math.min(mPageCount - 1, mSelectedPage));
            boolean saveToCache = (mChkSaveCache != null && mChkSaveCache.isChecked());
            mDialog.dismiss();
            if (mListener != null) {
                mListener.onPageConfirmed(target, saveToCache);
            }
        });
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(dp(170), dp(44));
        olp.leftMargin = dp(12);
        bar.addView(mBtnConfirm, olp);

        return bar;
    }

    private void applyJumpInput() {
        if (mPageCount <= 0 || mJumpInput == null) return;
        String s = mJumpInput.getText().toString().trim();
        if (s.isEmpty()) return;
        try {
            int p = Integer.parseInt(s) - 1;
            p = Math.max(0, Math.min(mPageCount - 1, p));
            selectPage(p, true);
        } catch (Throwable ignored) {}
    }

    private void openPdfMetadataAsync() {
        if (mWorkerHandler == null) return;
        mWorkerHandler.post(() -> {
            try {
                ParcelFileDescriptor pfd = null;
                if (mFilePath != null && !mFilePath.isEmpty()) {
                    File f = new File(mFilePath);
                    if (f.exists()) {
                        pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
                    }
                }
                if (pfd == null && mUri != null) {
                    pfd = mActivity.getContentResolver().openFileDescriptor(mUri, "r");
                }
                if (pfd == null) {
                    mUiHandler.post(() -> {
                        Toast.makeText(mActivity, "PDF 파일을 열 수 없습니다.", Toast.LENGTH_SHORT).show();
                        if (mDialog != null && mDialog.isShowing()) mDialog.dismiss();
                    });
                    return;
                }
                PdfRenderer renderer = new PdfRenderer(pfd);
                int count = renderer.getPageCount();
                synchronized (this) {
                    if (mClosed) {
                        renderer.close();
                        pfd.close();
                        return;
                    }
                    mPfd = pfd;
                    mRenderer = renderer;
                    mPageCount = count;
                }

                final int startIdx = Math.max(0, Math.min(count - 1, mInitialPage));
                mUiHandler.post(() -> {
                    if (mClosed) return;
                    mHeaderSub.setText("총 " + count + "쪽 · 페이지를 선택해 오른쪽에서 미리보기를 확인하세요");
                    mBtnConfirm.setEnabled(count > 0);
                    mAdapter.notifyDataSetChanged();
                    selectPage(startIdx, true);
                });
            } catch (Throwable t) {
                mUiHandler.post(() -> {
                    Toast.makeText(mActivity, "PDF 열기 실패: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    if (mDialog != null && mDialog.isShowing()) mDialog.dismiss();
                });
            }
        });
    }

    private void selectPage(int pageIndex, boolean scrollGrid) {
        if (mPageCount <= 0) return;
        mSelectedPage = Math.max(0, Math.min(mPageCount - 1, pageIndex));
        mAdapter.notifyDataSetChanged();
        if (scrollGrid && mGridView != null) {
            mGridView.setSelection(Math.max(0, mSelectedPage - 6));
        }
        mPreviewCaption.setText("미리보기 · " + (mSelectedPage + 1) + " / " + mPageCount + " 쪽");
        mBtnConfirm.setText("확인 (" + (mSelectedPage + 1) + "쪽)");
        renderPreviewAsync(mSelectedPage);
    }

    private void renderPreviewAsync(final int pageIndex) {
        if (mWorkerHandler == null || mClosed) return;
        final int seq = mPreviewSeq.incrementAndGet();
        mPreviewLoading.setVisibility(View.VISIBLE);

        mWorkerHandler.post(() -> {
            if (seq != mPreviewSeq.get() || mClosed) return;
            Bitmap bmp = null;
            try {
                synchronized (this) {
                    if (mClosed || mRenderer == null || pageIndex < 0 || pageIndex >= mPageCount) return;
                    PdfRenderer.Page page = mRenderer.openPage(pageIndex);
                    int pw = Math.max(1, page.getWidth());
                    int ph = Math.max(1, page.getHeight());
                    int targetW = 1000;
                    int targetH = Math.max(1, Math.round(targetW * ((float) ph / (float) pw)));
                    if (targetH > 1400) {
                        targetH = 1400;
                        targetW = Math.max(1, Math.round(targetH * ((float) pw / (float) ph)));
                    }
                    bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(bmp);
                    c.drawColor(Color.WHITE);
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    page.close();
                }
            } catch (Throwable t) {
                if (bmp != null && !bmp.isRecycled()) bmp.recycle();
                bmp = null;
            }

            final Bitmap ready = bmp;
            mUiHandler.post(() -> {
                if (mClosed || seq != mPreviewSeq.get()) {
                    if (ready != null && !ready.isRecycled()) ready.recycle();
                    return;
                }
                mPreviewLoading.setVisibility(View.GONE);
                if (ready != null) {
                    mPreviewImage.setImageBitmap(ready);
                    if (mCurrentPreviewBmp != null && !mCurrentPreviewBmp.isRecycled()) {
                        mCurrentPreviewBmp.recycle();
                    }
                    mCurrentPreviewBmp = ready;
                }
            });
        });
    }

    private void cleanup() {
        mPreviewSeq.incrementAndGet();
        synchronized (this) {
            mClosed = true;
            try { if (mRenderer != null) mRenderer.close(); } catch (Throwable ignored) {}
            try { if (mPfd != null) mPfd.close(); } catch (Throwable ignored) {}
            mRenderer = null;
            mPfd = null;
        }
        if (mWorkerThread != null) {
            mWorkerThread.quitSafely();
            mWorkerThread = null;
            mWorkerHandler = null;
        }
        if (mPreviewImage != null) {
            mPreviewImage.setImageDrawable(null);
        }
        if (mCurrentPreviewBmp != null && !mCurrentPreviewBmp.isRecycled()) {
            mCurrentPreviewBmp.recycle();
            mCurrentPreviewBmp = null;
        }
    }

    private class PageGridAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return mPageCount;
        }

        @Override
        public Object getItem(int position) {
            return position;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(final int position, View convertView, ViewGroup parent) {
            LinearLayout cell;
            ImageView icon;
            TextView numTv;
            if (convertView == null) {
                cell = new LinearLayout(mActivity);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                cell.setPadding(dp(6), dp(10), dp(6), dp(10));

                icon = new ImageView(mActivity);
                icon.setImageResource(R.drawable.explore_edu_menu_pdf);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                cell.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));

                numTv = new TextView(mActivity);
                numTv.setSingleLine(true);
                numTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                numTv.setTypeface(Typeface.DEFAULT_BOLD);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                tlp.topMargin = dp(4);
                cell.addView(numTv, tlp);

                cell.setTag(new View[] { icon, numTv });
            } else {
                cell = (LinearLayout) convertView;
                View[] h = (View[]) cell.getTag();
                icon = (ImageView) h[0];
                numTv = (TextView) h[1];
            }

            boolean selected = (position == mSelectedPage);
            numTv.setText(String.valueOf(position + 1));

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(12));
            if (selected) {
                bg.setColor(Color.parseColor("#00A884"));
                bg.setStroke(dp(2), Color.parseColor("#047857"));
                numTv.setTextColor(Color.WHITE);
                icon.setColorFilter(Color.WHITE, android.graphics.PorterDuff.Mode.SRC_IN);
            } else {
                bg.setColor(Color.parseColor("#F8FAFC"));
                bg.setStroke(dp(1), Color.parseColor("#E2E8F0"));
                numTv.setTextColor(Color.parseColor("#1E293B"));
                icon.clearColorFilter();
            }
            cell.setBackground(bg);

            cell.setOnClickListener(v -> selectPage(position, false));
            return cell;
        }
    }

    private View createHLine() {
        View v = new View(mActivity);
        v.setBackgroundColor(Color.parseColor("#E2E8F0"));
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        return v;
    }

    private int dp(int v) {
        return Math.round(v * mActivity.getResources().getDisplayMetrics().density);
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/PdfPicker.java` (26 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.net.Uri;

/**
 * Lightweight PdfSourceRef container used by PdfLinkQrManager.
 */
public final class PdfPicker {
    private PdfPicker() {}

    public static final class PdfSourceRef {
        public final Uri uri;
        public final String filePath;
        public final int pageIndex;

        public PdfSourceRef(Uri uri, String filePath, int pageIndex) {
            this.uri = uri;
            this.filePath = filePath;
            this.pageIndex = pageIndex;
        }
    }

    public static PdfSourceRef findPdfSourceForPath(String path) {
        return null;
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/RecentPdfDialog.java` (402 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 최근 연 PDF 캐시 관리 다이얼로그
 * - 최대 3GB 캐시 사용량 표시 (초과 시 잠금 파일 포함 가장 오래된 파일부터 자동 삭제)
 * - 짧게 탭: 열기 (PIN 잠금 파일은 4자리 PIN 확인)
 * - 꾹 누르기: 캐시에서 삭제 / 4자리 PIN 잠금 설정·해제
 */
public class RecentPdfDialog {

    public interface Callback {
        void onOpenCachedPdf(File file, String displayName);
        void onDismissed();
    }

    private final Activity mActivity;
    private final Callback mCallback;
    private Dialog mDialog;
    private TextView mUsageText;
    private TextView mEmptyText;
    private ListView mListView;
    private final List<PdfCacheManager.CacheEntry> mEntries = new ArrayList<>();
    private EntryAdapter mAdapter;
    private final SimpleDateFormat mDateFmt = new SimpleDateFormat("MM/dd HH:mm", Locale.KOREA);

    public RecentPdfDialog(Activity activity, Callback callback) {
        mActivity = activity;
        mCallback = callback;
    }

    public void show() {
        if (mActivity == null || mActivity.isFinishing()) return;

        mDialog = new Dialog(mActivity, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen);
        mDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        mDialog.setCanceledOnTouchOutside(true);
        mDialog.setOnDismissListener(d -> {
            if (mCallback != null) mCallback.onDismissed();
        });

        FrameLayout backdrop = new FrameLayout(mActivity);
        backdrop.setBackgroundColor(0x990F172A);
        backdrop.setOnClickListener(v -> mDialog.dismiss());

        DisplayMetrics dm = mActivity.getResources().getDisplayMetrics();
        int dlgW = Math.round(dm.widthPixels * 0.62f);
        int dlgH = Math.round(dm.heightPixels * 0.74f);

        LinearLayout card = new LinearLayout(mActivity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.WHITE);
        cardBg.setCornerRadius(dp(20));
        cardBg.setStroke(dp(1), Color.parseColor("#CBD5E1"));
        card.setBackground(cardBg);
        card.setElevation(dp(16));

        // 헤더
        LinearLayout header = new LinearLayout(mActivity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(22), dp(16), dp(16), dp(12));

        LinearLayout titleCol = new LinearLayout(mActivity);
        titleCol.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(mActivity);
        title.setText("최근 연 PDF 캐시");
        title.setTextColor(Color.parseColor("#0F172A"));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(title);

        mUsageText = new TextView(mActivity);
        mUsageText.setTextColor(Color.parseColor("#475569"));
        mUsageText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = dp(3);
        titleCol.addView(mUsageText, ulp);

        TextView hint = new TextView(mActivity);
        hint.setText("짧게 탭: 열기  ·  꾹 누르기: 삭제 또는 PIN 잠금 설정");
        hint.setTextColor(Color.parseColor("#00A884"));
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        hint.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(3);
        titleCol.addView(hint, hlp);

        header.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button btnClose = new Button(mActivity);
        btnClose.setText("✕");
        btnClose.setTextColor(Color.parseColor("#64748B"));
        btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        btnClose.setBackgroundColor(Color.TRANSPARENT);
        btnClose.setOnClickListener(v -> mDialog.dismiss());
        header.addView(btnClose, new LinearLayout.LayoutParams(dp(44), dp(44)));

        card.addView(header);
        card.addView(createHLine());

        // 목록 영역
        FrameLayout listWrap = new FrameLayout(mActivity);
        listWrap.setPadding(dp(14), dp(10), dp(14), dp(10));

        mListView = new ListView(mActivity);
        mListView.setDivider(null);
        mListView.setDividerHeight(dp(8));
        mAdapter = new EntryAdapter();
        mListView.setAdapter(mAdapter);
        mListView.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= mEntries.size()) return;
            handleOpenEntry(mEntries.get(position));
        });
        mListView.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= mEntries.size()) return true;
            showLongPressMenu(mEntries.get(position));
            return true;
        });
        listWrap.addView(mListView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mEmptyText = new TextView(mActivity);
        mEmptyText.setText("저장된 PDF 캐시가 없습니다.\n파일을 열 때 '최근 파일 캐시에 저장'을 체크하면 여기에 보관됩니다.");
        mEmptyText.setGravity(Gravity.CENTER);
        mEmptyText.setTextColor(Color.parseColor("#64748B"));
        mEmptyText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        mEmptyText.setVisibility(View.GONE);
        listWrap.addView(mEmptyText, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        card.addView(listWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        backdrop.addView(card, new FrameLayout.LayoutParams(dlgW, dlgH, Gravity.CENTER));
        mDialog.setContentView(backdrop);
        refreshEntries();
        mDialog.show();
    }

    private void refreshEntries() {
        mEntries.clear();
        List<PdfCacheManager.CacheEntry> list = PdfCacheManager.getRecentEntries(mActivity);
        if (list != null) mEntries.addAll(list);

        long used = PdfCacheManager.getTotalCacheBytes(mActivity);
        long max = PdfCacheManager.getEffectiveMaxBytes(mActivity);
        mUsageText.setText("캐시 사용량: " + PdfCacheManager.formatSize(used)
                + " / " + PdfCacheManager.formatSize(max)
                + " (초과 시 잠금 포함 오래된 순 자동 삭제)");

        mEmptyText.setVisibility(mEntries.isEmpty() ? View.VISIBLE : View.GONE);
        mListView.setVisibility(mEntries.isEmpty() ? View.GONE : View.VISIBLE);
        if (mAdapter != null) mAdapter.notifyDataSetChanged();
    }

    private static boolean isLocked(PdfCacheManager.CacheEntry e) {
        return e != null && e.pinHash != null && !e.pinHash.isEmpty();
    }

    private void handleOpenEntry(final PdfCacheManager.CacheEntry entry) {
        final File f = PdfCacheManager.getEntryFile(mActivity, entry);
        if (f == null || !f.exists()) {
            Toast.makeText(mActivity, "캐시 파일을 찾을 수 없습니다.", Toast.LENGTH_SHORT).show();
            refreshEntries();
            return;
        }
        if (isLocked(entry) && !PdfCacheManager.isEntryUnlockedInSession(entry.id)) {
            showPinPrompt("🔒 잠금된 PDF 열기", "4자리 PIN 번호를 입력하세요.", pin -> {
                if (PdfCacheManager.verifyEntryPin(mActivity, entry.id, pin)) {
                    PdfCacheManager.markEntryUnlockedInSession(entry.id);
                    PdfCacheManager.touchEntry(mActivity, entry.id);
                    mDialog.dismiss();
                    if (mCallback != null) mCallback.onOpenCachedPdf(f, entry.displayName);
                } else {
                    Toast.makeText(mActivity, "PIN 번호가 일치하지 않습니다.", Toast.LENGTH_SHORT).show();
                }
            });
            return;
        }
        PdfCacheManager.touchEntry(mActivity, entry.id);
        mDialog.dismiss();
        if (mCallback != null) mCallback.onOpenCachedPdf(f, entry.displayName);
    }

    private void showLongPressMenu(final PdfCacheManager.CacheEntry entry) {
        String lockItem = isLocked(entry) ? "🔓 PIN 잠금 해제" : "🔒 PIN 잠금 설정 (4자리)";
        String[] actions = new String[] { lockItem, "🗑 캐시에서 삭제" };

        new AlertDialog.Builder(mActivity)
                .setTitle(entry.displayName)
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) {
                        if (isLocked(entry)) {
                            showPinPrompt("🔓 PIN 잠금 해제", "현재 4자리 PIN 번호를 입력하세요.", pin -> {
                                if (PdfCacheManager.clearEntryPin(mActivity, entry.id, pin)) {
                                    Toast.makeText(mActivity, "PIN 잠금이 해제되었습니다.", Toast.LENGTH_SHORT).show();
                                    refreshEntries();
                                } else {
                                    Toast.makeText(mActivity, "PIN 번호가 일치하지 않습니다.", Toast.LENGTH_SHORT).show();
                                }
                            });
                        } else {
                            showPinPrompt("🔒 PIN 잠금 설정", "설정할 4자리 숫자 PIN을 입력하세요.\n(3GB 초과 시 오래된 파일은 자동 삭제됩니다)", pin -> {
                                if (PdfCacheManager.setEntryPin(mActivity, entry.id, pin)) {
                                    Toast.makeText(mActivity, "PIN 잠금이 설정되었습니다.", Toast.LENGTH_SHORT).show();
                                    refreshEntries();
                                } else {
                                    Toast.makeText(mActivity, "4자리 숫자를 입력해 주세요.", Toast.LENGTH_SHORT).show();
                                }
                            });
                        }
                    } else if (which == 1) {
                        confirmDeleteEntry(entry);
                    }
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private void confirmDeleteEntry(final PdfCacheManager.CacheEntry entry) {
        new AlertDialog.Builder(mActivity)
                .setTitle("캐시에서 삭제")
                .setMessage("'" + entry.displayName + "' 파일을 최근 캐시 목록에서 삭제할까요?")
                .setPositiveButton("삭제", (d, w) -> {
                    PdfCacheManager.deleteEntry(mActivity, entry.id);
                    Toast.makeText(mActivity, "캐시에서 삭제했습니다.", Toast.LENGTH_SHORT).show();
                    refreshEntries();
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private interface PinSubmitListener {
        void onPinSubmitted(String pin);
    }

    private void showPinPrompt(String title, String message, final PinSubmitListener listener) {
        final EditText input = new EditText(mActivity);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setFilters(new InputFilter[] { new InputFilter.LengthFilter(4) });
        input.setHint("4자리 숫자");
        input.setGravity(Gravity.CENTER);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);

        new AlertDialog.Builder(mActivity)
                .setTitle(title)
                .setMessage(message)
                .setView(input)
                .setPositiveButton("확인", (d, w) -> {
                    String pin = input.getText().toString().trim();
                    if (pin.length() != 4) {
                        Toast.makeText(mActivity, "4자리 숫자를 입력해 주세요.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (listener != null) listener.onPinSubmitted(pin);
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private class EntryAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return mEntries.size();
        }

        @Override
        public Object getItem(int position) {
            return mEntries.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout row;
            ImageView icon;
            TextView nameTv;
            TextView metaTv;
            TextView lockBadge;

            if (convertView == null) {
                row = new LinearLayout(mActivity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(14), dp(12), dp(14), dp(12));
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(Color.parseColor("#F8FAFC"));
                bg.setCornerRadius(dp(12));
                bg.setStroke(dp(1), Color.parseColor("#E2E8F0"));
                row.setBackground(bg);

                icon = new ImageView(mActivity);
                icon.setImageResource(R.drawable.explore_edu_menu_pdf);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(30), dp(30));
                ilp.rightMargin = dp(12);
                row.addView(icon, ilp);

                LinearLayout col = new LinearLayout(mActivity);
                col.setOrientation(LinearLayout.VERTICAL);

                nameTv = new TextView(mActivity);
                nameTv.setSingleLine(true);
                nameTv.setTextColor(Color.parseColor("#0F172A"));
                nameTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
                nameTv.setTypeface(Typeface.DEFAULT_BOLD);
                col.addView(nameTv);

                metaTv = new TextView(mActivity);
                metaTv.setSingleLine(true);
                metaTv.setTextColor(Color.parseColor("#64748B"));
                metaTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                mlp.topMargin = dp(2);
                col.addView(metaTv, mlp);

                row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                lockBadge = new TextView(mActivity);
                lockBadge.setText("🔒 잠금");
                lockBadge.setTextColor(Color.parseColor("#B45309"));
                lockBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                lockBadge.setTypeface(Typeface.DEFAULT_BOLD);
                lockBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
                GradientDrawable lbBg = new GradientDrawable();
                lbBg.setColor(Color.parseColor("#FEF3C7"));
                lbBg.setCornerRadius(dp(8));
                lockBadge.setBackground(lbBg);
                row.addView(lockBadge);

                row.setTag(new View[] { icon, nameTv, metaTv, lockBadge });
            } else {
                row = (LinearLayout) convertView;
                View[] h = (View[]) row.getTag();
                icon = (ImageView) h[0];
                nameTv = (TextView) h[1];
                metaTv = (TextView) h[2];
                lockBadge = (TextView) h[3];
            }

            PdfCacheManager.CacheEntry e = mEntries.get(position);
            nameTv.setText(e.displayName);
            String pages = (e.pageCount > 0) ? (e.pageCount + "쪽 · ") : "";
            String dateStr = (e.lastOpenedAt > 0L) ? mDateFmt.format(new Date(e.lastOpenedAt)) : "";
            metaTv.setText(PdfCacheManager.formatSize(e.fileSize) + " · " + pages + "최근 열람 " + dateStr);
            lockBadge.setVisibility(isLocked(e) ? View.VISIBLE : View.GONE);
            return row;
        }
    }

    private View createHLine() {
        View v = new View(mActivity);
        v.setBackgroundColor(Color.parseColor("#E2E8F0"));
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        return v;
    }

    private int dp(int v) {
        return Math.round(v * mActivity.getResources().getDisplayMetrics().density);
    }
}
```

## `src/kr/hs/gnflhs/gnflpdf/ScrollPdfSurfaceView.java` (2519 lines)

```java
package kr.hs.gnflhs.gnflpdf;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * GNFL NOTE V3.0 - 완전 독립형 초고속 SurfaceView 세로 스크롤 PDF 뷰어
 *
 * 초저지연(12~16ms) 필기 아키텍처:
 * - Android View 파이프라인(3프레임 4K 전체 재합성)을 우회하고 SurfaceView + RGB_565 백버퍼 Bitmap 사용
 * - 펜 필기(ACTION_MOVE) 시 4K PDF를 다시 그리지 않고 방금 지나간 작은 사각형(dirtyRect)만
 *   SurfaceHolder.lockCanvas(dirtyRect)로 부분 갱신 (~1.5ms/프레임, 60~120fps 즉각 반응!)
 * - 일반 부분 지우개(지나간 부분만 깎아내는 고속 획 분할) + 손바닥 지우개 자동 연동 + 멀티터치 판서
 * - 이동 툴 전용 1/2손가락 스크롤·확대(최소 쪽맞춤 하한, 튕김 0%)
 * - 2단계 점진적 렌더링(900px 빠른 표시 -> 2400px 고화질 자동 교체) + USB 복사 없는 즉시 열기
 * - 올가미 제자리 집중 풀이(최빈색 무한 여백) + PDF 링크/QR 탭 + 스마트펜(직선·원·타원·다각형·스플라인)
 */
public class ScrollPdfSurfaceView extends SurfaceView implements SurfaceHolder.Callback {
    private static final String TAG = "ScrollPdfSurfaceView";

    public enum ToolMode { MOVE, PEN, ERASER, SELECT, LASSO }

    public interface HostCallback {
        void onFocusModeChanged(boolean active);
        void onPageChanged(int currentPage, int totalPages);
        void onToolAutoChanged(ToolMode newMode);
        void onHistoryChanged(boolean canUndo, boolean canRedo);
    }

    private static final float DOC_WIDTH = 1000f;
    private static final float PAGE_GAP = 20f;
    private static final int MAX_CACHED_PAGES = 16;
    private static final int FAST_PREVIEW_WIDTH = 480;
    private static final int PAUSE_THRESHOLD_MS = 280;
    private int mOuterBgColor = Color.parseColor("#F1F5F9");
    private boolean mSmartPenEnabled = true;
    private float mEraserBaseRadiusPx = 42f;
    private boolean mEraserAreaMode = true; // 툴바 지우개 기본: 영역 선택 지우개
    private float mSmoothedPalmRadius = 0f;
    private boolean mEraserRectDragging = false;
    private float mEraserRectStartX, mEraserRectStartY, mEraserRectEndX, mEraserRectEndY;
    private final Paint mEraserBoxFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mEraserBoxStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mEraserFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float mLiveMidX, mLiveMidY, mLiveCtrlX, mLiveCtrlY;

    // ─── SurfaceView + GPU 하드웨어 가속 & VSync 60fps ────────────────
    private boolean mSurfaceReady = false;
    private int mSurfaceW = 0, mSurfaceH = 0;
    private Bitmap mBackingBmp = null;
    private Canvas mBackingCanvas = null;
    private final Object mSurfaceLock = new Object();
    private boolean mUseHardwareCanvas = true;
    private boolean mFrameScheduled = false;
    private final android.view.Choreographer.FrameCallback mVsyncCallback =
            new android.view.Choreographer.FrameCallback() {
                @Override
                public void doFrame(long frameTimeNanos) {
                    mFrameScheduled = false;
                    renderFullFrame();
                }
            };

    // ─── PDF 문서 및 동적 렌더링 ─────────────────────────────────────
    private Activity mActivity;
    private HostCallback mCallback;
    private String mLocalPdfPath;
    private Uri mOriginUri;
    private String mDisplayName;
    private boolean mTempCopiedPdf = false;

    private ParcelFileDescriptor mPfd;
    private PdfRenderer mRenderer;
    private HandlerThread mRenderThread;
    private Handler mRenderHandler;
    private final Handler mUiHandler = new Handler(Looper.getMainLooper());
    private final Object mRendererLock = new Object();

    private int mPageCount = 0;
    private float[] mPageTop = new float[0];
    private float[] mPageHeight = new float[0];
    private float mTotalDocHeight = 0f;
    private int mInitialPage = 0;
    private boolean mLayoutInitialized = false;
    private boolean mIsLoading = false;
    private boolean mFirstPageRendered = false;
    private int mLastReportedPage = -1;

    private static final class CachedPage {
        final Bitmap bitmap;
        final int renderedWidth;
        CachedPage(Bitmap bmp, int w) {
            this.bitmap = bmp;
            this.renderedWidth = w;
        }
    }

    private final LinkedHashMap<Integer, CachedPage> mPageCache = new LinkedHashMap<Integer, CachedPage>(8, 0.75f, true);
    private final ArrayList<Integer> mRenderingPages = new ArrayList<Integer>();

    // ─── 카메라 변환 (screen = doc * mScale + mPan) ───────────────────
    private float mScale = 1.0f;
    private float mPanX = 0f;
    private float mPanY = 20f;
    private float mBottomToolbarClearance = 195f;

    // ─── 펜 스타일 & 툴 상태 ─────────────────────────────────────────
    private ToolMode mToolMode = ToolMode.MOVE;
    private int mPenColor = Color.parseColor("#111827");
    private float mPenWidthPx = 7.0f;
    private boolean mIsHighlighter = false;

    private boolean mIsTwoFingerGesture = false;
    private float mPrevTwoMidX, mPrevTwoMidY, mPrevTwoDist;
    private int mActivePointerId = -1;
    private float mDownScreenX, mDownScreenY, mLastScreenX, mLastScreenY;
    private long mDownTime = 0L;

    // ─── 잉크 / 스마트펜 / 지우개 데이터 모델 ────────────────────────
    private enum StrokeKind { FREEHAND, LINE, CIRCLE, ELLIPSE, POLYGON }

    private static final class InkStroke {
        StrokeKind kind = StrokeKind.FREEHAND;
        int color = Color.BLACK;
        float widthDoc = 6f;
        boolean isHighlighter = false;

        final ArrayList<PointF> points = new ArrayList<PointF>();
        Path cachedPath = null;

        float ax, ay, bx, by;
        float cx, cy, r, rx, ry, angleRad;
        float[] corners;
        float minX, minY, maxX, maxY;

        void appendPointFast(float dx, float dy) {
            int n = points.size();
            if (n == 0) {
                points.add(new PointF(dx, dy));
                minX = maxX = dx;
                minY = maxY = dy;
                cachedPath = new Path();
                cachedPath.moveTo(dx, dy);
                return;
            }
            PointF prev = points.get(n - 1);
            if (Math.abs(dx - prev.x) < 0.25f && Math.abs(dy - prev.y) < 0.25f) return;
            points.add(new PointF(dx, dy));
            if (dx < minX) minX = dx;
            if (dx > maxX) maxX = dx;
            if (dy < minY) minY = dy;
            if (dy > maxY) maxY = dy;
            if (cachedPath == null) {
                rebuildPathAndBounds();
                return;
            }
            float midX = (prev.x + dx) * 0.5f;
            float midY = (prev.y + dy) * 0.5f;
            cachedPath.quadTo(prev.x, prev.y, midX, midY);
        }

        void rebuildPathAndBounds() {
            if (kind == StrokeKind.FREEHAND) {
                Path p = new Path();
                if (points.isEmpty()) {
                    minX = maxX = minY = maxY = 0f;
                    cachedPath = p;
                    return;
                }
                PointF p0 = points.get(0);
                minX = maxX = p0.x;
                minY = maxY = p0.y;
                p.moveTo(p0.x, p0.y);
                if (points.size() == 1) {
                    p.lineTo(p0.x + 0.1f, p0.y + 0.1f);
                } else {
                    for (int i = 1; i < points.size(); i++) {
                        PointF prev = points.get(i - 1);
                        PointF cur = points.get(i);
                        float midX = (prev.x + cur.x) * 0.5f;
                        float midY = (prev.y + cur.y) * 0.5f;
                        p.quadTo(prev.x, prev.y, midX, midY);
                        if (cur.x < minX) minX = cur.x;
                        if (cur.x > maxX) maxX = cur.x;
                        if (cur.y < minY) minY = cur.y;
                        if (cur.y > maxY) maxY = cur.y;
                    }
                    PointF last = points.get(points.size() - 1);
                    p.lineTo(last.x, last.y);
                }
                cachedPath = p;
            } else if (kind == StrokeKind.LINE) {
                minX = Math.min(ax, bx); maxX = Math.max(ax, bx);
                minY = Math.min(ay, by); maxY = Math.max(ay, by);
            } else if (kind == StrokeKind.CIRCLE) {
                minX = cx - r; maxX = cx + r;
                minY = cy - r; maxY = cy + r;
            } else if (kind == StrokeKind.ELLIPSE) {
                float maxR = Math.max(rx, ry);
                minX = cx - maxR; maxX = cx + maxR;
                minY = cy - maxR; maxY = cy + maxR;
            } else if (kind == StrokeKind.POLYGON && corners != null && corners.length >= 6) {
                minX = maxX = corners[0];
                minY = maxY = corners[1];
                for (int i = 2; i < corners.length; i += 2) {
                    if (corners[i] < minX) minX = corners[i];
                    if (corners[i] > maxX) maxX = corners[i];
                    if (corners[i + 1] < minY) minY = corners[i + 1];
                    if (corners[i + 1] > maxY) maxY = corners[i + 1];
                }
            }
        }
    }

    private static final class UndoAction {
        final List<InkStroke> removed;
        final List<InkStroke> added;

        UndoAction(boolean isAdd, List<InkStroke> strokes) {
            this.added = isAdd ? strokes : null;
            this.removed = isAdd ? null : strokes;
        }

        UndoAction(List<InkStroke> removed, List<InkStroke> added) {
            this.removed = removed;
            this.added = added;
        }
    }

    private final ArrayList<InkStroke> mDocStrokes = new ArrayList<InkStroke>();
    private final ArrayList<UndoAction> mDocUndo = new ArrayList<UndoAction>();
    private final ArrayList<UndoAction> mDocRedo = new ArrayList<UndoAction>();

    private InkStroke mActiveStroke = null;
    private final HashMap<Integer, InkStroke> mMultiPenStrokes = new HashMap<Integer, InkStroke>();
    private final HashMap<Integer, PointF> mMultiLastScreen = new HashMap<Integer, PointF>();
    private boolean mPalmErasing = false;
    private boolean mShowEraserCircle = false;
    private float mEraserCircleX = 0f, mEraserCircleY = 0f, mEraserCircleR = 44f;
    private float mPrevEraserX = 0f, mPrevEraserY = 0f, mPrevEraserR = 44f;
    private boolean mSmartRecognized = false;
    private float mLastDocX, mLastDocY;
    private final ArrayList<InkStroke> mErasedBatch = new ArrayList<InkStroke>();
    private final ArrayList<InkStroke> mErasedAddedBatch = new ArrayList<InkStroke>();

    private final Runnable mPauseRunnable = new Runnable() {
        @Override
        public void run() {
            onPenPauseDetected();
        }
    };

    private static final int BASE_1080P_WIDTH = 480;
    private Bitmap mViewportTileBmp;
    private float mTilePanX = Float.NaN;
    private float mTilePanY = Float.NaN;
    private float mTileScale = Float.NaN;
    private final java.util.concurrent.atomic.AtomicInteger mViewportTileSeq =
            new java.util.concurrent.atomic.AtomicInteger(0);

    private final Runnable mViewport4kRunnable = new Runnable() {
        @Override
        public void run() {
            renderViewport4kTileAsync();
        }
    };

    private final Runnable mZoomRerenderRunnable = new Runnable() {
        @Override
        public void run() {
            requestVisiblePageRenders(false);
            scheduleViewport4kRender(0L);
        }
    };

    // ─── 올가미 제자리 집중 풀이 (Spotlight Focus Mode) ──────────────
    private boolean mLassoDragging = false;
    private final ArrayList<PointF> mLassoScreenPts = new ArrayList<PointF>();
    private final Path mLassoScreenPath = new Path();

    private boolean mFocusActive = false;
    private RectF mFocusCropDocRect = null;
    private Bitmap mFocusBitmap = null;
    private int mFocusBgColor = Color.WHITE;
    private float mSavedScale = 1f, mSavedPanX = 0f, mSavedPanY = 0f;
    private final ArrayList<InkStroke> mFocusStrokes = new ArrayList<InkStroke>();
    private final ArrayList<UndoAction> mFocusUndo = new ArrayList<UndoAction>();
    private final ArrayList<UndoAction> mFocusRedo = new ArrayList<UndoAction>();

    // ─── Paint ───────────────────────────────────────────────────────
    private final Paint mPageBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mPageShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint mStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Paint mLiveSegPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Paint mLassoPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLassoFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mEraserRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBadgeBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBadgeTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mTmpRectF = new RectF();
    private final Rect mTmpDirty = new Rect();
    private final Path mTmpPolyPath = new Path();

    public ScrollPdfSurfaceView(Context context) {
        super(context);
        getHolder().addCallback(this);

        mPageBgPaint.setColor(Color.WHITE);
        mPageBgPaint.setStyle(Paint.Style.FILL);

        mPageShadowPaint.setColor(Color.parseColor("#94A3B8"));
        mPageShadowPaint.setStyle(Paint.Style.STROKE);
        mPageShadowPaint.setStrokeWidth(2f);

        mStrokePaint.setStyle(Paint.Style.STROKE);
        mStrokePaint.setStrokeCap(Paint.Cap.ROUND);
        mStrokePaint.setStrokeJoin(Paint.Join.ROUND);

        mLiveSegPaint.setStyle(Paint.Style.STROKE);
        mLiveSegPaint.setStrokeCap(Paint.Cap.ROUND);
        mLiveSegPaint.setStrokeJoin(Paint.Join.ROUND);

        mLassoPaint.setColor(Color.parseColor("#0EA5E9"));
        mLassoPaint.setStyle(Paint.Style.STROKE);
        mLassoPaint.setStrokeWidth(5f);
        mLassoPaint.setPathEffect(new DashPathEffect(new float[] { 18f, 12f }, 0f));

        mLassoFillPaint.setColor(Color.argb(38, 14, 165, 233));
        mLassoFillPaint.setStyle(Paint.Style.FILL);

        mEraserRingPaint.setColor(Color.argb(190, 71, 85, 105));
        mEraserRingPaint.setStyle(Paint.Style.STROKE);
        mEraserRingPaint.setStrokeWidth(4f);

        mBadgeBgPaint.setColor(Color.argb(200, 15, 23, 42));
        mBadgeBgPaint.setStyle(Paint.Style.FILL);

        mBadgeTextPaint.setColor(Color.WHITE);
        mBadgeTextPaint.setTextSize(26f);
        mBadgeTextPaint.setFakeBoldText(true);
        mBadgeTextPaint.setTextAlign(Paint.Align.CENTER);

        mEraserBoxFillPaint.setStyle(Paint.Style.FILL);
        mEraserBoxFillPaint.setColor(Color.argb(42, 239, 68, 68));
        mEraserBoxStrokePaint.setStyle(Paint.Style.STROKE);
        mEraserBoxStrokePaint.setColor(Color.parseColor("#EF4444"));
        mEraserBoxStrokePaint.setStrokeWidth(4f);
        mEraserBoxStrokePaint.setPathEffect(new DashPathEffect(new float[] { 18f, 12f }, 0f));

        mEraserFillPaint.setStyle(Paint.Style.FILL);
        mEraserFillPaint.setColor(Color.argb(46, 148, 163, 184));
        mEraserRingPaint.setStyle(Paint.Style.STROKE);
        mEraserRingPaint.setColor(Color.argb(215, 51, 65, 85));
        mEraserRingPaint.setStrokeWidth(4.5f);
    }

    // ─── SurfaceHolder.Callback ──────────────────────────────────────
    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        synchronized (mSurfaceLock) {
            mSurfaceReady = true;
        }
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        synchronized (mSurfaceLock) {
            mSurfaceW = width;
            mSurfaceH = height;
            mSurfaceReady = true;
        }
        if (mPageCount > 0 && !mLayoutInitialized) {
            initCameraIfReady();
            requestVisiblePageRenders(false);
        }
        renderFullFrame();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        if (mFrameScheduled) {
            mFrameScheduled = false;
            try { android.view.Choreographer.getInstance().removeFrameCallback(mVsyncCallback); } catch (Throwable ignored) {}
        }
        synchronized (mSurfaceLock) {
            mSurfaceReady = false;
            if (mViewportTileBmp != null && !mViewportTileBmp.isRecycled()) {
                mViewportTileBmp.recycle();
            }
            mViewportTileBmp = null;
            mTilePanX = Float.NaN;
            mTilePanY = Float.NaN;
            mTileScale = Float.NaN;
        }
    }

    // ─── 공개 제어 API ───────────────────────────────────────────────
    private HardwareInkAccelerator mAccelerator;
    private final Runnable mIdleCleanOverlayRunnable = new Runnable() {
        @Override
        public void run() {
            if (mActiveStroke == null && mMultiPenStrokes.isEmpty() && mAccelerator != null) {
                mAccelerator.clearOverlayKeepActive();
            }
        }
    };

    public void setHardwareAccelerator(HardwareInkAccelerator acc) {
        mAccelerator = acc;
    }

    public void clearHardwareOverlayNow() {
        mUiHandler.removeCallbacks(mIdleCleanOverlayRunnable);
        if (mAccelerator != null) {
            mAccelerator.clearOverlayKeepActive();
        }
    }

    public void suspendHardwareOverlay() {
        mUiHandler.removeCallbacks(mIdleCleanOverlayRunnable);
        if (mAccelerator != null) {
            mAccelerator.suspendOverlay();
        }
    }

    private static void showTopToast(Activity act, String msg) {
        showTopToast(act, msg, false);
    }

    private static void showTopToast(Activity act, String msg, boolean isError) {
        if (act == null || msg == null) return;
        act.runOnUiThread(() -> android.widget.Toast.makeText(act, msg, android.widget.Toast.LENGTH_SHORT).show());
    }

    public void setHostCallback(HostCallback cb) { mCallback = cb; }

    public void setToolMode(ToolMode mode) {
        if (mode == null) mode = ToolMode.MOVE;
        cancelActiveGesture();
        mToolMode = mode;
        if (mAccelerator != null) {
            if (mode == ToolMode.PEN) {
                mAccelerator.setRenderEnabled(true);
            } else {
                suspendHardwareOverlay();
            }
        }
        renderFullFrame();
    }

    private float mHighlighterWidthPx = 36f;

    public ToolMode getToolMode() { return mToolMode; }
    public void setPenColor(int color) { mPenColor = color; }
    public int getPenColor() { return mPenColor; }
    public void setPenWidthPx(float px) { mPenWidthPx = Math.max(3f, Math.min(36f, px)); }
    public float getPenWidthPx() { return mPenWidthPx; }
    public void setHighlighterWidthPx(float px) { mHighlighterWidthPx = Math.max(16f, Math.min(72f, px)); }
    public float getHighlighterWidthPx() { return mHighlighterWidthPx; }
    public void setHighlighter(boolean hl) { mIsHighlighter = hl; }
    public boolean isHighlighter() { return mIsHighlighter; }
    public void setSmartPenEnabled(boolean enabled) { mSmartPenEnabled = enabled; }
    public boolean isSmartPenEnabled() { return mSmartPenEnabled; }
    public void setEraserBaseRadiusPx(float r) { mEraserBaseRadiusPx = Math.max(18f, Math.min(120f, r)); }
    public float getEraserBaseRadiusPx() { return mEraserBaseRadiusPx; }
    public void setEraserAreaMode(boolean areaMode) { mEraserAreaMode = areaMode; }
    public boolean isEraserAreaMode() { return mEraserAreaMode; }
    public void setOuterBgColor(int color) {
        mOuterBgColor = color;
        invalidateViewport4kTile();
        renderFullFrame();
        scheduleViewport4kRender(80L);
    }
    public int getOuterBgColor() { return mOuterBgColor; }
    public boolean canUndo() { return !activeUndoStack().isEmpty(); }
    public boolean canRedo() { return !activeRedoStack().isEmpty(); }
    private void notifyHistoryChanged() {
        if (mCallback != null) {
            mCallback.onHistoryChanged(canUndo(), canRedo());
        }
    }
    public int getPageCount() { return mPageCount; }
    public boolean isFocusActive() { return mFocusActive; }
    public boolean hasFocusStrokes() { return !mFocusStrokes.isEmpty(); }
    public String getLocalPdfPath() { return mLocalPdfPath; }
    public Uri getOriginUri() { return mOriginUri; }
    public String getDisplayName() { return mDisplayName; }

    // ─── PDF 열기 / 닫기 ─────────────────────────────────────────────
    public void openPdf(final Activity activity, final String filePath, final Uri uri,
                        final String displayName, final int initialPage) {
        closePdf();
        mActivity = activity;
        mOriginUri = uri;
        mDisplayName = (displayName != null) ? displayName : "문서.pdf";
        mInitialPage = Math.max(0, initialPage);
        mLayoutInitialized = false;
        mIsLoading = true;
        mFirstPageRendered = false;
        mLastReportedPage = -1;
        renderFullFrame();

        mRenderThread = new HandlerThread("ScrollPdfStudioRender");
        mRenderThread.start();
        mRenderHandler = new Handler(mRenderThread.getLooper());

        mRenderHandler.post(new Runnable() {
            @Override
            public void run() {
                try {
                    ParcelFileDescriptor pfd = openPdfDescriptorDirect(activity, filePath, uri);
                    if (pfd == null) {
                        mUiHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                mIsLoading = false;
                                renderFullFrame();
                                showTopToast(activity, "PDF 파일을 열 수 없습니다.", true);
                            }
                        });
                        return;
                    }
                    PdfRenderer renderer = new PdfRenderer(pfd);
                    final int count = renderer.getPageCount();
                    final float[] tops = new float[count];
                    final float[] heights = new float[count];

                    float cursorY = 0f;
                    if (count <= 20) {
                        for (int i = 0; i < count; i++) {
                            PdfRenderer.Page p = renderer.openPage(i);
                            int pw = Math.max(1, p.getWidth());
                            int ph = Math.max(1, p.getHeight());
                            p.close();
                            tops[i] = cursorY;
                            heights[i] = DOC_WIDTH * ((float) ph / (float) pw);
                            cursorY += heights[i] + PAGE_GAP;
                        }
                    } else {
                        int sampleIdx = Math.max(0, Math.min(count - 1, mInitialPage));
                        PdfRenderer.Page sp = renderer.openPage(sampleIdx);
                        int spw = Math.max(1, sp.getWidth());
                        int sph = Math.max(1, sp.getHeight());
                        sp.close();
                        float estH = DOC_WIDTH * ((float) sph / (float) spw);
                        for (int i = 0; i < count; i++) {
                            tops[i] = cursorY;
                            heights[i] = estH;
                            cursorY += estH + PAGE_GAP;
                        }
                    }
                    final float totalH = Math.max(1f, cursorY - PAGE_GAP);

                    synchronized (mRendererLock) {
                        mPfd = pfd;
                        mRenderer = renderer;
                    }

                    mUiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            mPageCount = count;
                            mPageTop = tops;
                            mPageHeight = heights;
                            mTotalDocHeight = totalH;
                            initCameraIfReady();
                            requestVisiblePageRenders(false);
                            renderFullFrame();
                        }
                    });
                } catch (Throwable t) {
                    Log.e(TAG, "Failed to open PDF", t);
                    mUiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            mIsLoading = false;
                            renderFullFrame();
                            showTopToast(activity, "스크롤 PDF 열기 실패: " + t.getMessage(), true);
                        }
                    });
                }
            }
        });
    }

    private ParcelFileDescriptor openPdfDescriptorDirect(Activity activity, String filePath, Uri uri) {
        if (filePath != null) {
            try {
                File f = new File(filePath);
                if (f.exists() && f.canRead()) {
                    mLocalPdfPath = filePath;
                    mTempCopiedPdf = false;
                    return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
                }
            } catch (Throwable ignored) {}
        }
        if (uri != null && activity != null) {
            try {
                ParcelFileDescriptor direct = activity.getContentResolver().openFileDescriptor(uri, "r");
                if (direct != null) {
                    mLocalPdfPath = null;
                    mTempCopiedPdf = false;
                    return direct;
                }
            } catch (Throwable ignored) {}
            File tmp = new File(activity.getCacheDir(), "gnfl_studio_pdf_" + System.currentTimeMillis() + ".pdf");
            InputStream is = null;
            FileOutputStream fos = null;
            try {
                is = activity.getContentResolver().openInputStream(uri);
                if (is != null) {
                    fos = new FileOutputStream(tmp);
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = is.read(buf)) > 0) fos.write(buf, 0, n);
                    fos.flush();
                    mLocalPdfPath = tmp.getAbsolutePath();
                    mTempCopiedPdf = true;
                    return ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY);
                }
            } catch (Throwable ignored) {
            } finally {
                try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
                try { if (is != null) is.close(); } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    public void closePdf() {
        mUiHandler.removeCallbacks(mPauseRunnable);
        mUiHandler.removeCallbacks(mZoomRerenderRunnable);
        invalidateViewport4kTile();
        synchronized (mSurfaceLock) {
            if (mViewportTileBmp != null && !mViewportTileBmp.isRecycled()) {
                mViewportTileBmp.recycle();
            }
            mViewportTileBmp = null;
            mTilePanX = Float.NaN;
            mTilePanY = Float.NaN;
            mTileScale = Float.NaN;
        }
        cancelActiveGesture();

        mDocStrokes.clear();
        mDocUndo.clear();
        mDocRedo.clear();
        mFocusStrokes.clear();
        mFocusUndo.clear();
        mFocusRedo.clear();
        mFocusActive = false;
        if (mFocusBitmap != null) {
            if (!mFocusBitmap.isRecycled()) mFocusBitmap.recycle();
            mFocusBitmap = null;
        }

        for (CachedPage cp : mPageCache.values()) {
            if (cp != null && cp.bitmap != null && !cp.bitmap.isRecycled()) {
                cp.bitmap.recycle();
            }
        }
        mPageCache.clear();
        mRenderingPages.clear();

        synchronized (mRendererLock) {
            try { if (mRenderer != null) mRenderer.close(); } catch (Throwable ignored) {}
            try { if (mPfd != null) mPfd.close(); } catch (Throwable ignored) {}
            mRenderer = null;
            mPfd = null;
        }
        if (mRenderThread != null) {
            mRenderThread.quitSafely();
            mRenderThread = null;
            mRenderHandler = null;
        }
        if (mTempCopiedPdf && mLocalPdfPath != null) {
            try { new File(mLocalPdfPath).delete(); } catch (Throwable ignored) {}
        }
        mLocalPdfPath = null;
        mTempCopiedPdf = false;
        mPageCount = 0;
        mLayoutInitialized = false;
        mIsLoading = false;
        mFirstPageRendered = false;
    }

    // ─── 카메라 / 페이지 탐색 / 쪽맞춤 하한 ──────────────────────────
    private void initCameraIfReady() {
        int vw = (mSurfaceW > 0) ? mSurfaceW : getWidth();
        int vh = (mSurfaceH > 0) ? mSurfaceH : getHeight();
        if (vw <= 0 || vh <= 0 || mPageCount <= 0) return;
        mScale = (vw * 0.92f) / DOC_WIDTH;
        mPanX = (vw - DOC_WIDTH * mScale) * 0.5f;
        int startPage = Math.max(0, Math.min(mPageCount - 1, mInitialPage));
        mPanY = 20f - mPageTop[startPage] * mScale;
        clampCamera();
        mLayoutInitialized = true;
        notifyCurrentPageIfChanged();
    }

    public void jumpToPage(int pageIndex) {
        if (mPageCount <= 0) return;
        if (mFocusActive) exitFocusMode();
        int idx = Math.max(0, Math.min(mPageCount - 1, pageIndex));
        mPanY = 20f - mPageTop[idx] * mScale;
        clampCamera();
        notifyCurrentPageIfChanged();
        invalidateViewport4kTile();
        requestVisiblePageRenders(false);
        renderFullFrame();
        scheduleViewport4kRender(140L);
    }

    public void fitWidth() {
        int vw = (mSurfaceW > 0) ? mSurfaceW : getWidth();
        if (vw <= 0 || mPageCount <= 0) return;
        if (mFocusActive && mFocusCropDocRect != null) {
            float cw = Math.max(10f, mFocusCropDocRect.width());
            mScale = (vw * 0.85f) / cw;
            mPanX = (vw - cw * mScale) * 0.5f - mFocusCropDocRect.left * mScale;
            mPanY = 40f - mFocusCropDocRect.top * mScale;
            renderFullFrame();
            return;
        }
        int curPage = getCurrentPageIndex();
        mScale = (vw * 0.92f) / DOC_WIDTH;
        mPanX = (vw - DOC_WIDTH * mScale) * 0.5f;
        mPanY = 20f - mPageTop[curPage] * mScale;
        clampCamera();
        invalidateViewport4kTile();
        requestVisiblePageRenders(false);
        renderFullFrame();
        scheduleViewport4kRender(120L);
    }

    public void fitPage() {
        int vw = (mSurfaceW > 0) ? mSurfaceW : getWidth();
        int vh = (mSurfaceH > 0) ? mSurfaceH : getHeight();
        if (vw <= 0 || vh <= 0 || mPageCount <= 0) return;
        if (mFocusActive && mFocusCropDocRect != null) {
            float availH = Math.max(200f, vh - mBottomToolbarClearance - 40f);
            float scaleW = (vw * 0.85f) / Math.max(10f, mFocusCropDocRect.width());
            float scaleH = (availH * 0.85f) / Math.max(10f, mFocusCropDocRect.height());
            mScale = Math.min(scaleW, scaleH);
            mPanX = (vw - mFocusCropDocRect.width() * mScale) * 0.5f - mFocusCropDocRect.left * mScale;
            mPanY = 30f - mFocusCropDocRect.top * mScale;
            renderFullFrame();
            return;
        }
        int curPage = getCurrentPageIndex();
        float availH = Math.max(200f, vh - mBottomToolbarClearance - 24f);
        float scaleW = (vw * 0.92f) / DOC_WIDTH;
        float scaleH = availH / Math.max(100f, mPageHeight[curPage]);
        mScale = Math.min(scaleW, scaleH);
        mPanX = (vw - DOC_WIDTH * mScale) * 0.5f;
        mPanY = 16f - mPageTop[curPage] * mScale;
        clampCamera();
        invalidateViewport4kTile();
        requestVisiblePageRenders(false);
        renderFullFrame();
        scheduleViewport4kRender(120L);
    }

    public int getCurrentPageIndex() {
        if (mPageCount <= 0) return 0;
        int vh = (mSurfaceH > 0) ? mSurfaceH : getHeight();
        float centerDocY = (vh * 0.42f - mPanY) / Math.max(0.01f, mScale);
        for (int i = 0; i < mPageCount; i++) {
            float bottom = mPageTop[i] + mPageHeight[i] + PAGE_GAP * 0.5f;
            if (centerDocY <= bottom) return i;
        }
        return mPageCount - 1;
    }

    private void notifyCurrentPageIfChanged() {
        if (mPageCount <= 0) return;
        int cur = getCurrentPageIndex();
        if (cur != mLastReportedPage) {
            mLastReportedPage = cur;
            if (mCallback != null) mCallback.onPageChanged(cur, mPageCount);
        }
    }

    private float computeMinScrollScale() {
        int vw = (mSurfaceW > 0) ? mSurfaceW : getWidth();
        int vh = (mSurfaceH > 0) ? mSurfaceH : getHeight();
        if (vw <= 0 || vh <= 0 || mPageCount <= 0) return 0.25f;
        float fitW = (vw * 0.92f) / DOC_WIDTH;
        int cur = getCurrentPageIndex();
        float availH = Math.max(200f, vh - mBottomToolbarClearance - 24f);
        float fitPage = Math.min(fitW, availH / Math.max(100f, mPageHeight[cur]));
        return Math.max(0.25f, fitPage);
    }

    private float clampScaleValue(float candidate) {
        if (mFocusActive) return Math.max(0.25f, Math.min(12.0f, candidate));
        int vw = (mSurfaceW > 0) ? mSurfaceW : getWidth();
        float fitW = (vw > 0) ? ((vw * 0.92f) / DOC_WIDTH) : 1.0f;
        float minScale = computeMinScrollScale();
        float maxScale = fitW * 4.5f;
        if (candidate < minScale) return minScale;
        if (candidate > maxScale) return maxScale;
        return candidate;
    }

    /**
     * 쪽맞춤(최소 배율) 상태에서 PDF 좌우로 생기는 화면 여백의 문서 좌표 폭을 계산.
     */
    private float computeFitPageSideMarginDoc() {
        int vw = (mSurfaceW > 0) ? mSurfaceW : getWidth();
        if (vw <= 0 || mPageCount <= 0) return 0f;
        float minScale = computeMinScrollScale();
        float totalVisibleDocW = vw / Math.max(0.01f, minScale);
        return Math.max(0f, (totalVisibleDocW - DOC_WIDTH) * 0.5f);
    }

    private void clampCamera() {
        if (mFocusActive) return;
        int vw = (mSurfaceW > 0) ? mSurfaceW : getWidth();
        int vh = (mSurfaceH > 0) ? mSurfaceH : getHeight();
        if (vw <= 0 || vh <= 0 || mPageCount <= 0) return;

        mScale = clampScaleValue(mScale);
        float minDocX = 0f;
        float maxDocX = DOC_WIDTH;
        // 여백에 실제 필기가 있는 경우 확대 시에도 해당 여백 필기 영역까지 좌우 이동 허용
        for (int i = 0; i < mDocStrokes.size(); i++) {
            InkStroke s = mDocStrokes.get(i);
            if (s.minX < minDocX) minDocX = s.minX;
            if (s.maxX > maxDocX) maxDocX = s.maxX;
        }
        float sideMargin = computeFitPageSideMarginDoc();
        minDocX = Math.max(-sideMargin, minDocX);
        maxDocX = Math.min(DOC_WIDTH + sideMargin, maxDocX);

        float contentScreenW = (maxDocX - minDocX) * mScale;
        if (DOC_WIDTH * mScale <= vw && minDocX >= 0f && maxDocX <= DOC_WIDTH) {
            mPanX = (vw - DOC_WIDTH * mScale) * 0.5f;
        } else if (contentScreenW <= vw) {
            mPanX = (vw - DOC_WIDTH * mScale) * 0.5f;
        } else {
            float minPanX = vw - maxDocX * mScale - 40f;
            float maxPanX = -minDocX * mScale + 40f;
            if (mPanX < minPanX) mPanX = minPanX;
            if (mPanX > maxPanX) mPanX = maxPanX;
        }

        float docScreenH = mTotalDocHeight * mScale;
        float minPanY = vh - mBottomToolbarClearance - docScreenH - 40f;
        float maxPanY = 30f;
        if (minPanY > maxPanY) {
            mPanY = maxPanY;
        } else {
            if (mPanY < minPanY) mPanY = minPanY;
            if (mPanY > maxPanY) mPanY = maxPanY;
        }
    }

    // ─── 2단계 점진적 PDF 동적 렌더링 ────────────────────────────────
    private int[] getVisiblePageRange() {
        int vh = (mSurfaceH > 0) ? mSurfaceH : getHeight();
        if (mPageCount <= 0 || vh <= 0) return new int[] { 0, -1 };
        float topDocY = (0f - mPanY) / Math.max(0.01f, mScale);
        float botDocY = (vh - mPanY) / Math.max(0.01f, mScale);
        int first = mPageCount - 1;
        int last = 0;
        for (int i = 0; i < mPageCount; i++) {
            float pTop = mPageTop[i];
            float pBot = pTop + mPageHeight[i];
            if (pBot >= topDocY && pTop <= botDocY) {
                if (i < first) first = i;
                if (i > last) last = i;
            }
        }
        if (first > last) {
            int cur = getCurrentPageIndex();
            return new int[] { cur, cur };
        }
        return new int[] { first, last };
    }

    private void invalidateViewport4kTile() {
        mViewportTileSeq.incrementAndGet();
        mUiHandler.removeCallbacks(mViewport4kRunnable);
    }

    private void scheduleViewport4kRender(long delayMs) {
        if (mPageCount <= 0 || mRenderHandler == null || mFocusActive) return;
        mViewportTileSeq.incrementAndGet();
        mUiHandler.removeCallbacks(mViewport4kRunnable);
        if (delayMs <= 0L) {
            mUiHandler.post(mViewport4kRunnable);
        } else {
            mUiHandler.postDelayed(mViewport4kRunnable, delayMs);
        }
    }

    /**
     * 이동/확대가 멈췄을 때 현재 화면(Viewport)에 보이는 PDF 영역만
     * 실제 4K(1:1 화면 픽셀) 벡터 정밀 렌더링으로 1장 생성하여 선명하게 덮어준다.
     */
    private void renderViewport4kTileAsync() {
        if (mPageCount <= 0 || mRenderHandler == null || mFocusActive || !mSurfaceReady) return;
        final int vw = mSurfaceW;
        final int vh = mSurfaceH;
        if (vw <= 0 || vh <= 0) return;

        final int seq = mViewportTileSeq.get();
        final float snapPanX = mPanX;
        final float snapPanY = mPanY;
        final float snapScale = mScale;
        final int[] vis = getVisiblePageRange();
        final int visFirst = Math.max(0, vis[0]);
        final int visLast = Math.min(mPageCount - 1, vis[1]);
        if (visFirst > visLast) return;

        final float[] pageTopSnap = new float[visLast - visFirst + 1];
        final float[] pageHeightSnap = new float[visLast - visFirst + 1];
        for (int i = visFirst; i <= visLast; i++) {
            pageTopSnap[i - visFirst] = mPageTop[i];
            pageHeightSnap[i - visFirst] = mPageHeight[i];
        }

        mRenderHandler.post(new Runnable() {
            @Override
            public void run() {
                if (seq != mViewportTileSeq.get()) return;
                long t0 = System.nanoTime();
                Bitmap tile = null;
                try {
                    tile = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888);
                    Canvas tc = new Canvas(tile);
                    tc.drawColor(mOuterBgColor);

                    Paint bgP = new Paint();
                    bgP.setColor(Color.WHITE);
                    bgP.setStyle(Paint.Style.FILL);
                    Paint borderP = new Paint(Paint.ANTI_ALIAS_FLAG);
                    borderP.setColor(Color.parseColor("#CBD5E1"));
                    borderP.setStyle(Paint.Style.STROKE);
                    borderP.setStrokeWidth(Math.max(1.5f, 1.5f * snapScale));

                    Matrix mat = new Matrix();
                    Rect clip = new Rect();
                    RectF pageRect = new RectF();

                    for (int p = visFirst; p <= visLast; p++) {
                        if (seq != mViewportTileSeq.get()) {
                            tile.recycle();
                            return;
                        }
                        float pTop = pageTopSnap[p - visFirst];
                        float pH = pageHeightSnap[p - visFirst];
                        float left = snapPanX;
                        float top = snapPanY + pTop * snapScale;
                        float right = snapPanX + DOC_WIDTH * snapScale;
                        float bottom = snapPanY + (pTop + pH) * snapScale;

                        int cl = Math.max(0, (int) Math.floor(left));
                        int ct = Math.max(0, (int) Math.floor(top));
                        int cr = Math.min(vw, (int) Math.ceil(right));
                        int cb = Math.min(vh, (int) Math.ceil(bottom));
                        if (cr <= cl || cb <= ct) continue;

                        pageRect.set(left, top, right, bottom);
                        tc.drawRect(pageRect, bgP);

                        synchronized (mRendererLock) {
                            if (mRenderer == null || p < 0 || p >= mPageCount || seq != mViewportTileSeq.get()) {
                                tile.recycle();
                                return;
                            }
                            PdfRenderer.Page page = mRenderer.openPage(p);
                            int pw = Math.max(1, page.getWidth());
                            int ph = Math.max(1, page.getHeight());
                            mat.reset();
                            mat.setScale((DOC_WIDTH * snapScale) / (float) pw, (pH * snapScale) / (float) ph);
                            mat.postTranslate(left, top);
                            clip.set(cl, ct, cr, cb);
                            page.render(tile, clip, mat, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                            page.close();
                        }
                        tc.drawRect(pageRect, borderP);
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "4K viewport tile render failed: " + t.getMessage());
                    if (tile != null && !tile.isRecycled()) tile.recycle();
                    return;
                }

                if (seq != mViewportTileSeq.get()) {
                    if (tile != null && !tile.isRecycled()) tile.recycle();
                    return;
                }

                long ms = (System.nanoTime() - t0) / 1_000_000L;
                Log.i(TAG, "4K viewport tile ready: " + vw + "x" + vh
                        + " scale=" + String.format("%.2f", snapScale)
                        + " pages=" + (visFirst + 1) + ".." + (visLast + 1)
                        + " (" + ms + "ms)");

                final Bitmap readyTile = tile;
                mUiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (seq != mViewportTileSeq.get() || mPageCount <= 0 || mFocusActive) {
                            if (readyTile != null && !readyTile.isRecycled()) readyTile.recycle();
                            return;
                        }
                        synchronized (mSurfaceLock) {
                            if (mViewportTileBmp != null && !mViewportTileBmp.isRecycled()) {
                                mViewportTileBmp.recycle();
                            }
                            mViewportTileBmp = readyTile;
                            mTilePanX = snapPanX;
                            mTilePanY = snapPanY;
                            mTileScale = snapScale;
                        }
                        renderFullFrame();
                    }
                });
            }
        });
    }

    private void requestVisiblePageRenders(boolean forceUpgrade) {
        if (mPageCount <= 0 || mRenderHandler == null || mFocusActive) return;
        int[] vis = getVisiblePageRange();
        int visFirst = Math.max(0, vis[0]);
        int visLast = Math.min(mPageCount - 1, vis[1]);
        // 이동/확대 시 부드러운 60fps를 위해 기본 페이지 캐시는 가벼운 1080p급(1280px)으로 유지
        int hqWidth = BASE_1080P_WIDTH;

        boolean allVisibleHavePreview = true;
        for (int p = visFirst; p <= visLast; p++) {
            if (mPageCache.get(p) == null) {
                allVisibleHavePreview = false;
                if (!mRenderingPages.contains(p)) {
                    mRenderingPages.add(p);
                    scheduleRenderPage(p, FAST_PREVIEW_WIDTH, true);
                }
            }
        }
        if (!allVisibleHavePreview) return;

        for (int p = visFirst; p <= visLast; p++) {
            CachedPage cached = mPageCache.get(p);
            boolean needHq = (cached != null && cached.renderedWidth < hqWidth * (forceUpgrade ? 0.85f : 0.72f));
            if (needHq && !mRenderingPages.contains(p)) {
                mRenderingPages.add(p);
                scheduleRenderPage(p, hqWidth, false);
            }
        }

        int[] buffers = new int[] { visLast + 1, visFirst - 1 };
        for (int b : buffers) {
            if (b < 0 || b >= mPageCount) continue;
            CachedPage cached = mPageCache.get(b);
            boolean needBuf = (cached == null) || (forceUpgrade && cached.renderedWidth < hqWidth * 0.78f);
            if (needBuf && !mRenderingPages.contains(b)) {
                mRenderingPages.add(b);
                scheduleRenderPage(b, hqWidth, false);
            }
        }
    }

    private void scheduleRenderPage(final int pageIdx, final int targetPxW, final boolean isFastPreview) {
        if (mRenderHandler == null) return;
        mRenderHandler.post(new Runnable() {
            @Override
            public void run() {
                Bitmap bmp = null;
                try {
                    synchronized (mRendererLock) {
                        if (mRenderer == null || pageIdx < 0 || pageIdx >= mPageCount) return;
                        PdfRenderer.Page page = mRenderer.openPage(pageIdx);
                        int pw = Math.max(1, page.getWidth());
                        int ph = Math.max(1, page.getHeight());
                        int bw = targetPxW;
                        int bh = Math.max(1, Math.round(bw * ((float) ph / (float) pw)));
                        long maxPixels = 7_500_000L;
                        if ((long) bw * (long) bh > maxPixels) {
                            float shrink = (float) Math.sqrt((double) maxPixels / ((double) bw * (double) bh));
                            bw = Math.max(1, Math.round(bw * shrink));
                            bh = Math.max(1, Math.round(bh * shrink));
                        }
                        bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                        Canvas c = new Canvas(bmp);
                        c.drawColor(Color.WHITE);
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        page.close();
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "Render page " + pageIdx + " failed", t);
                    if (bmp != null && !bmp.isRecycled()) bmp.recycle();
                    bmp = null;
                }

                final Bitmap finalBmp = bmp;
                mUiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        mRenderingPages.remove(Integer.valueOf(pageIdx));
                        if (finalBmp == null) return;
                        if (mPageCount <= 0) {
                            if (!finalBmp.isRecycled()) finalBmp.recycle();
                            return;
                        }
                        CachedPage old = mPageCache.put(pageIdx, new CachedPage(finalBmp, finalBmp.getWidth()));
                        if (old != null && old.bitmap != null && !old.bitmap.isRecycled()) {
                            old.bitmap.recycle();
                        }
                        if (!mFirstPageRendered) {
                            mFirstPageRendered = true;
                            mIsLoading = false;
                            scheduleViewport4kRender(120L);
                        }
                        evictFarthestCachedPages();
                        renderFullFrame();
                        if (isFastPreview) {
                            requestVisiblePageRenders(false);
                        }
                    }
                });
            }
        });
    }

    private void evictFarthestCachedPages() {
        int cur = getCurrentPageIndex();
        while (mPageCache.size() > MAX_CACHED_PAGES) {
            int farthestKey = -1;
            int maxDist = -1;
            for (Integer key : mPageCache.keySet()) {
                int d = Math.abs(key - cur);
                if (d > maxDist) {
                    maxDist = d;
                    farthestKey = key;
                }
            }
            if (farthestKey >= 0) {
                CachedPage removed = mPageCache.remove(farthestKey);
                if (removed != null && removed.bitmap != null && !removed.bitmap.isRecycled()) {
                    removed.bitmap.recycle();
                }
            } else {
                break;
            }
        }
    }

    // ─── 좌표 변환 ───────────────────────────────────────────────────
    private float screenToDocX(float sx) { return (sx - mPanX) / Math.max(0.01f, mScale); }
    private float screenToDocY(float sy) { return (sy - mPanY) / Math.max(0.01f, mScale); }
    private float docToScreenX(float dx) { return dx * mScale + mPanX; }
    private float docToScreenY(float dy) { return dy * mScale + mPanY; }

    private float clampPenDocX(float docX) {
        if (mFocusActive) return docX;
        float sideMargin = computeFitPageSideMarginDoc();
        float minX = -sideMargin;
        float maxX = DOC_WIDTH + sideMargin;
        if (docX < minX) return minX;
        if (docX > maxX) return maxX;
        return docX;
    }

    private float clampPenDocY(float docY) {
        if (mFocusActive) return docY;
        if (docY < 0f) return 0f;
        if (docY > mTotalDocHeight) return mTotalDocHeight;
        return docY;
    }

    private ArrayList<InkStroke> activeStrokeList() { return mFocusActive ? mFocusStrokes : mDocStrokes; }
    private ArrayList<UndoAction> activeUndoStack() { return mFocusActive ? mFocusUndo : mDocUndo; }
    private ArrayList<UndoAction> activeRedoStack() { return mFocusActive ? mFocusRedo : mDocRedo; }

    // ─── Undo / Redo / Delete ────────────────────────────────────────
    public boolean undo() {
        ArrayList<UndoAction> undo = activeUndoStack();
        if (undo.isEmpty()) return false;
        clearHardwareOverlayNow();
        UndoAction act = undo.remove(undo.size() - 1);
        ArrayList<InkStroke> list = activeStrokeList();
        if (act.added != null) list.removeAll(act.added);
        if (act.removed != null) list.addAll(act.removed);
        activeRedoStack().add(act);
        renderFullFrame();
        notifyHistoryChanged();
        return true;
    }

    public boolean redo() {
        ArrayList<UndoAction> redo = activeRedoStack();
        if (redo.isEmpty()) return false;
        clearHardwareOverlayNow();
        UndoAction act = redo.remove(redo.size() - 1);
        ArrayList<InkStroke> list = activeStrokeList();
        if (act.removed != null) list.removeAll(act.removed);
        if (act.added != null) list.addAll(act.added);
        activeUndoStack().add(act);
        renderFullFrame();
        notifyHistoryChanged();
        return true;
    }

    public int clearCurrentScreenStrokes() {
        clearHardwareOverlayNow();
        if (mFocusActive) return clearFocusStrokes();
        if (mDocStrokes.isEmpty() || mPageCount <= 0) return 0;
        int[] vis = getVisiblePageRange();
        if (vis[0] > vis[1]) return 0;
        float rangeTop = mPageTop[vis[0]];
        float rangeBot = mPageTop[vis[1]] + mPageHeight[vis[1]];

        ArrayList<InkStroke> removed = new ArrayList<InkStroke>();
        Iterator<InkStroke> it = mDocStrokes.iterator();
        while (it.hasNext()) {
            InkStroke s = it.next();
            if (s.maxY >= rangeTop && s.minY <= rangeBot) {
                removed.add(s);
                it.remove();
            }
        }
        if (!removed.isEmpty()) {
            mDocUndo.add(new UndoAction(false, removed));
            mDocRedo.clear();
            renderFullFrame();
        }
        return removed.size();
    }

    public int clearAllDocumentStrokes() {
        if (mFocusActive) return clearFocusStrokes();
        if (mDocStrokes.isEmpty()) return 0;
        ArrayList<InkStroke> removed = new ArrayList<InkStroke>(mDocStrokes);
        mDocStrokes.clear();
        mDocUndo.add(new UndoAction(false, removed));
        mDocRedo.clear();
        renderFullFrame();
        return removed.size();
    }

    public int clearFocusStrokes() {
        if (mFocusStrokes.isEmpty()) return 0;
        ArrayList<InkStroke> removed = new ArrayList<InkStroke>(mFocusStrokes);
        mFocusStrokes.clear();
        mFocusUndo.add(new UndoAction(false, removed));
        mFocusRedo.clear();
        renderFullFrame();
        return removed.size();
    }

    // ─── 올가미 제자리 집중 풀이 (Spotlight Focus) ───────────────────
    public void enterFocusModeFromScreenRect(final RectF screenRect) {
        if (mPageCount <= 0 || screenRect == null || screenRect.width() < 40f || screenRect.height() < 40f) return;
        float docL = Math.max(0f, screenToDocX(screenRect.left));
        float docR = Math.min(DOC_WIDTH, screenToDocX(screenRect.right));
        float docT = Math.max(0f, screenToDocY(screenRect.top));
        float docB = Math.min(mTotalDocHeight, screenToDocY(screenRect.bottom));
        if (docR - docL < 20f || docB - docT < 20f) return;

        final RectF cropDoc = new RectF(docL, docT, docR, docB);
        mSavedScale = mScale;
        mSavedPanX = mPanX;
        mSavedPanY = mPanY;
        if (mRenderHandler == null) return;

        mRenderHandler.post(new Runnable() {
            @Override
            public void run() {
                Bitmap cropBmp = renderDocRectHighRes(cropDoc);
                if (cropBmp == null) return;
                final int dominant = InkMathHelper.extractDominantColor(cropBmp);
                final Bitmap readyBmp = cropBmp;
                mUiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (mFocusBitmap != null && !mFocusBitmap.isRecycled()) mFocusBitmap.recycle();
                        mFocusBitmap = readyBmp;
                        mFocusCropDocRect = cropDoc;
                        mFocusBgColor = dominant;
                        mFocusStrokes.clear();
                        mFocusUndo.clear();
                        mFocusRedo.clear();
                        mFocusActive = true;
                        mToolMode = ToolMode.PEN;
                        if (mCallback != null) {
                            mCallback.onFocusModeChanged(true);
                            mCallback.onToolAutoChanged(ToolMode.PEN);
                        }
                        renderFullFrame();
                    }
                });
            }
        });
    }

    private Bitmap renderDocRectHighRes(RectF cropDoc) {
        try {
            float cropW = Math.max(1f, cropDoc.width());
            float cropH = Math.max(1f, cropDoc.height());
            float targetScale = Math.max(1.5f, Math.min(4.0f, Math.min(2600f / cropW, 2600f / cropH)));
            int outW = Math.max(1, Math.round(cropW * targetScale));
            int outH = Math.max(1, Math.round(cropH * targetScale));
            long maxPx = 8_500_000L;
            if ((long) outW * (long) outH > maxPx) {
                float shrink = (float) Math.sqrt((double) maxPx / ((double) outW * (double) outH));
                outW = Math.max(1, Math.round(outW * shrink));
                outH = Math.max(1, Math.round(outH * shrink));
                targetScale *= shrink;
            }
            Bitmap out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(out);
            c.drawColor(Color.WHITE);
            synchronized (mRendererLock) {
                if (mRenderer == null) return out;
                for (int i = 0; i < mPageCount; i++) {
                    float pTop = mPageTop[i];
                    float pBot = pTop + mPageHeight[i];
                    if (pBot < cropDoc.top || pTop > cropDoc.bottom) continue;
                    PdfRenderer.Page page = mRenderer.openPage(i);
                    int pw = Math.max(1, page.getWidth());
                    int ph = Math.max(1, page.getHeight());
                    Matrix mat = new Matrix();
                    mat.postScale((DOC_WIDTH * targetScale) / (float) pw, (mPageHeight[i] * targetScale) / (float) ph);
                    mat.postTranslate(-cropDoc.left * targetScale, (pTop - cropDoc.top) * targetScale);
                    page.render(out, new Rect(0, 0, outW, outH), mat, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    page.close();
                }
            }
            return out;
        } catch (Throwable t) {
            Log.e(TAG, "renderDocRectHighRes failed", t);
            return null;
        }
    }

    public void exitFocusMode() {
        if (!mFocusActive) return;
        cancelActiveGesture();
        mFocusActive = false;
        mFocusStrokes.clear();
        mFocusUndo.clear();
        mFocusRedo.clear();
        if (mFocusBitmap != null) {
            if (!mFocusBitmap.isRecycled()) mFocusBitmap.recycle();
            mFocusBitmap = null;
        }
        mFocusCropDocRect = null;
        mScale = mSavedScale;
        mPanX = mSavedPanX;
        mPanY = mSavedPanY;
        clampCamera();
        if (mCallback != null) mCallback.onFocusModeChanged(false);
        requestVisiblePageRenders(false);
        renderFullFrame();
        scheduleViewport4kRender(120L);
    }

    // ─── 터치 이벤트 처리 (초고속 Dirty-Rect SurfaceView 직접 렌더링) ─
    private static int findPalmEraserPointerIndex(MotionEvent ev) {
        if (ev == null) return -1;
        int n = ev.getPointerCount();
        for (int i = 0; i < n; i++) {
            if (ev.getToolType(i) == MotionEvent.TOOL_TYPE_ERASER
                    || ev.getTouchMajor(i) > 48.0f) {
                return i;
            }
        }
        return -1;
    }

    private InkStroke createNewFreehandStroke(float sx, float sy) {
        InkStroke s = new InkStroke();
        s.kind = StrokeKind.FREEHAND;
        s.color = mPenColor;
        s.isHighlighter = mIsHighlighter;
        float effWidthPx = mIsHighlighter ? mHighlighterWidthPx : mPenWidthPx;
        s.widthDoc = Math.max(0.5f, effWidthPx / Math.max(0.25f, mScale));
        s.appendPointFast(clampPenDocX(screenToDocX(sx)), clampPenDocY(screenToDocY(sy)));
        return s;
    }

    private void commitStrokeToHistory(InkStroke s) {
        if (s == null) return;
        s.rebuildPathAndBounds();
        activeStrokeList().add(s);
        ArrayList<InkStroke> added = new ArrayList<InkStroke>(1);
        added.add(s);
        activeUndoStack().add(new UndoAction(true, added));
        activeRedoStack().clear();
        notifyHistoryChanged();
    }

    /**
     * 손바닥/손등 터치의 최대 영역(max(touchMajor, touchMinor))보다 넉넉하게(1.65배, 최소 반지름 115px)
     * 원형 지우개 반지름을 유동 조절하여 손바닥 바깥으로 시원하게 보이면서 지워지게 처리.
     */
    private float computeDynamicPalmRadius(MotionEvent ev, int idx) {
        if (ev == null || idx < 0 || idx >= ev.getPointerCount()) return 130f;
        float major = ev.getTouchMajor(idx);
        float minor = ev.getTouchMinor(idx);
        float span = Math.max(major, minor);
        float target = Math.max(115f, Math.min(300f, span * 1.65f));
        if (mSmoothedPalmRadius <= 0f) {
            mSmoothedPalmRadius = target;
        } else {
            mSmoothedPalmRadius = mSmoothedPalmRadius * 0.58f + target * 0.42f;
        }
        return mSmoothedPalmRadius;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (mIsLoading || !mFirstPageRendered || mPageCount <= 0) return true;
        int action = ev.getActionMasked();

        switch (action) {
            case MotionEvent.ACTION_DOWN: {
                mIsTwoFingerGesture = false;
                mPalmErasing = false;
                mSmoothedPalmRadius = 0f;
                mShowEraserCircle = false;
                mEraserRectDragging = false;
                mMultiPenStrokes.clear();
                mMultiLastScreen.clear();
                mActivePointerId = ev.getPointerId(0);
                mDownScreenX = mLastScreenX = ev.getX(0);
                mDownScreenY = mLastScreenY = ev.getY(0);
                mDownTime = ev.getEventTime();

                if (mToolMode == ToolMode.PEN) {
                    int palmIdx = findPalmEraserPointerIndex(ev);
                    if (palmIdx >= 0) {
                        mPalmErasing = true;
                        mErasedBatch.clear();
                        mErasedAddedBatch.clear();
                        float r = computeDynamicPalmRadius(ev, palmIdx);
                        eraseAtScreenPointFast(ev.getX(palmIdx), ev.getY(palmIdx), r);
                    } else {
                        startPenStroke(ev.getX(0), ev.getY(0));
                    }
                } else if (mToolMode == ToolMode.ERASER) {
                    if (mEraserAreaMode) {
                        clearHardwareOverlayNow();
                        mEraserRectDragging = true;
                        mEraserRectStartX = mEraserRectEndX = ev.getX(0);
                        mEraserRectStartY = mEraserRectEndY = ev.getY(0);
                        scheduleVsyncFrame();
                    } else {
                        mErasedBatch.clear();
                        mErasedAddedBatch.clear();
                        float r = Math.max(mEraserBaseRadiusPx, ev.getTouchMajor(0) * 0.75f);
                        eraseAtScreenPointFast(ev.getX(0), ev.getY(0), r);
                    }
                } else if (mToolMode == ToolMode.LASSO) {
                    mLassoDragging = true;
                    mLassoScreenPts.clear();
                    mLassoScreenPath.reset();
                    mLassoScreenPts.add(new PointF(ev.getX(0), ev.getY(0)));
                    mLassoScreenPath.moveTo(ev.getX(0), ev.getY(0));
                    renderFullFrame();
                }
                return true;
            }

            case MotionEvent.ACTION_POINTER_DOWN: {
                if (mToolMode == ToolMode.MOVE && ev.getPointerCount() >= 2) {
                    cancelActiveGesture();
                    mIsTwoFingerGesture = true;
                    float x0 = ev.getX(0), y0 = ev.getY(0);
                    float x1 = ev.getX(1), y1 = ev.getY(1);
                    mPrevTwoMidX = (x0 + x1) * 0.5f;
                    mPrevTwoMidY = (y0 + y1) * 0.5f;
                    mPrevTwoDist = Math.max(10f, (float) Math.hypot(x1 - x0, y1 - y0));
                    return true;
                }

                if (mToolMode == ToolMode.PEN) {
                    int palmIdx = findPalmEraserPointerIndex(ev);
                    if (palmIdx >= 0 || mPalmErasing) {
                        mUiHandler.removeCallbacks(mPauseRunnable);
                        mActiveStroke = null;
                        mMultiPenStrokes.clear();
                        mMultiLastScreen.clear();
                        mSmartRecognized = false;
                        mPalmErasing = true;
                        int idx = (palmIdx >= 0) ? palmIdx : ev.getActionIndex();
                        float r = computeDynamicPalmRadius(ev, idx);
                        renderFullFrame();
                        eraseAtScreenPointFast(ev.getX(idx), ev.getY(idx), r);
                    } else {
                        mUiHandler.removeCallbacks(mPauseRunnable);
                        mSmartRecognized = false;
                        if (mActiveStroke != null) {
                            mMultiPenStrokes.put(mActivePointerId, mActiveStroke);
                            mMultiLastScreen.put(mActivePointerId, new PointF(mLastScreenX, mLastScreenY));
                            mActiveStroke = null;
                        }
                        int newIdx = ev.getActionIndex();
                        int newPid = ev.getPointerId(newIdx);
                        float nx = ev.getX(newIdx), ny = ev.getY(newIdx);
                        mMultiPenStrokes.put(newPid, createNewFreehandStroke(nx, ny));
                        mMultiLastScreen.put(newPid, new PointF(nx, ny));
                    }
                    return true;
                }
                return true;
            }

            case MotionEvent.ACTION_MOVE: {
                if (mIsTwoFingerGesture && mToolMode == ToolMode.MOVE) {
                    if (ev.getPointerCount() >= 2) {
                        float x0 = ev.getX(0), y0 = ev.getY(0);
                        float x1 = ev.getX(1), y1 = ev.getY(1);
                        float midX = (x0 + x1) * 0.5f;
                        float midY = (y0 + y1) * 0.5f;
                        float dist = Math.max(10f, (float) Math.hypot(x1 - x0, y1 - y0));

                        float scaleFactor = dist / mPrevTwoDist;
                        float oldScale = mScale;
                        float newScale = clampScaleValue(oldScale * scaleFactor);

                        float docMidX = (mPrevTwoMidX - mPanX) / Math.max(0.01f, oldScale);
                        float docMidY = (mPrevTwoMidY - mPanY) / Math.max(0.01f, oldScale);
                        mScale = newScale;
                        mPanX = midX - docMidX * mScale;
                        mPanY = midY - docMidY * mScale;
                        clampCamera();

                        mPrevTwoMidX = midX;
                        mPrevTwoMidY = midY;
                        mPrevTwoDist = dist;

                        notifyCurrentPageIfChanged();
                        invalidateViewport4kTile();
                        requestVisiblePageRenders(false);
                        scheduleVsyncFrame();
                    }
                    return true;
                }

                if (mToolMode == ToolMode.PEN) {
                    int palmIdx = findPalmEraserPointerIndex(ev);
                    if (mPalmErasing || palmIdx >= 0) {
                        if (!mPalmErasing) {
                            mUiHandler.removeCallbacks(mPauseRunnable);
                            mActiveStroke = null;
                            mMultiPenStrokes.clear();
                            mMultiLastScreen.clear();
                            mSmartRecognized = false;
                            mPalmErasing = true;
                            mErasedBatch.clear();
                            mErasedAddedBatch.clear();
                            renderFullFrame();
                        }
                        int idx = (palmIdx >= 0) ? palmIdx : 0;
                        float r = computeDynamicPalmRadius(ev, idx);
                        eraseAtScreenPointFast(ev.getX(idx), ev.getY(idx), r);
                        return true;
                    }

                    if (!mMultiPenStrokes.isEmpty()) {
                        int n = ev.getPointerCount();
                        int hist = ev.getHistorySize();
                        for (int i = 0; i < n; i++) {
                            int pid = ev.getPointerId(i);
                            InkStroke st = mMultiPenStrokes.get(pid);
                            PointF prevScr = mMultiLastScreen.get(pid);
                            if (st != null && prevScr != null) {
                                float px = prevScr.x, py = prevScr.y;
                                for (int h = 0; h < hist; h++) {
                                    float hx = ev.getHistoricalX(i, h);
                                    float hy = ev.getHistoricalY(i, h);
                                    float ddx = clampPenDocX(screenToDocX(hx));
                                    float ddy = clampPenDocY(screenToDocY(hy));
                                    st.appendPointFast(ddx, ddy);
                                    float csx = docToScreenX(ddx), csy = docToScreenY(ddy);
                                    drawFastLiveSegmentToSurface(px, py, csx, csy, st);
                                    px = csx; py = csy;
                                }
                                float ddx = clampPenDocX(screenToDocX(ev.getX(i)));
                                float ddy = clampPenDocY(screenToDocY(ev.getY(i)));
                                st.appendPointFast(ddx, ddy);
                                float csx = docToScreenX(ddx), csy = docToScreenY(ddy);
                                drawFastLiveSegmentToSurface(px, py, csx, csy, st);
                                prevScr.set(csx, csy);
                            }
                        }
                        return true;
                    }
                }

                int idx = ev.findPointerIndex(mActivePointerId);
                if (idx < 0) return true;
                float sx = ev.getX(idx);
                float sy = ev.getY(idx);

                if (mToolMode == ToolMode.MOVE) {
                    mPanX += (sx - mLastScreenX);
                    mPanY += (sy - mLastScreenY);
                    clampCamera();
                    notifyCurrentPageIfChanged();
                    invalidateViewport4kTile();
                    requestVisiblePageRenders(false);
                    scheduleVsyncFrame();
                } else if (mToolMode == ToolMode.PEN && mActiveStroke != null) {
                    if (!mSmartRecognized) {
                        int hist = ev.getHistorySize();
                        for (int h = 0; h < hist; h++) {
                            float hx = ev.getHistoricalX(idx, h);
                            float hy = ev.getHistoricalY(idx, h);
                            float hdx = clampPenDocX(screenToDocX(hx));
                            float hdy = clampPenDocY(screenToDocY(hy));
                            float csx = docToScreenX(hdx), csy = docToScreenY(hdy);
                            if (Math.hypot(csx - mLiveCtrlX, csy - mLiveCtrlY) < 1.8f) continue;
                            mActiveStroke.appendPointFast(hdx, hdy);
                            if (!mActiveStroke.isHighlighter || (mAccelerator != null && mAccelerator.isAvailable())) {
                                float newMidX = (mLiveCtrlX + csx) * 0.5f;
                                float newMidY = (mLiveCtrlY + csy) * 0.5f;
                                drawFastLiveQuadToSurface(mLiveMidX, mLiveMidY, mLiveCtrlX, mLiveCtrlY, newMidX, newMidY, mActiveStroke);
                                mLiveMidX = newMidX;
                                mLiveMidY = newMidY;
                                mLiveCtrlX = csx;
                                mLiveCtrlY = csy;
                            }
                            mLastDocX = hdx; mLastDocY = hdy;
                        }
                    }
                    movePenStroke(sx, sy);
                } else if (mToolMode == ToolMode.ERASER) {
                    if (mEraserAreaMode && mEraserRectDragging) {
                        mEraserRectEndX = sx;
                        mEraserRectEndY = sy;
                        scheduleVsyncFrame();
                    } else {
                        float r = Math.max(mEraserBaseRadiusPx, ev.getTouchMajor(idx) * 0.75f);
                        eraseAtScreenPointFast(sx, sy, r);
                    }
                } else if (mToolMode == ToolMode.LASSO && mLassoDragging) {
                    mLassoScreenPts.add(new PointF(sx, sy));
                    mLassoScreenPath.lineTo(sx, sy);
                    renderFullFrame();
                }

                mLastScreenX = sx;
                mLastScreenY = sy;
                return true;
            }

            case MotionEvent.ACTION_POINTER_UP: {
                if (mToolMode == ToolMode.MOVE && ev.getPointerCount() <= 2) {
                    mUiHandler.removeCallbacks(mZoomRerenderRunnable);
                    mUiHandler.postDelayed(mZoomRerenderRunnable, 220);
                } else if (mToolMode == ToolMode.PEN && !mMultiPenStrokes.isEmpty()) {
                    int upPid = ev.getPointerId(ev.getActionIndex());
                    InkStroke finished = mMultiPenStrokes.remove(upPid);
                    mMultiLastScreen.remove(upPid);
                    if (finished != null) {
                        commitStrokeToHistory(finished);
                        renderFullFrame();
                    }
                }
                return true;
            }

            case MotionEvent.ACTION_UP: {
                mShowEraserCircle = false;
                if (mIsTwoFingerGesture) {
                    mIsTwoFingerGesture = false;
                    mUiHandler.removeCallbacks(mZoomRerenderRunnable);
                    mUiHandler.postDelayed(mZoomRerenderRunnable, 220);
                    return true;
                }

                if (mPalmErasing) {
                    mPalmErasing = false;
                    mSmoothedPalmRadius = 0f;
                    commitEraseBatchToUndo();
                    renderFullFrame();
                    return true;
                }

                if (mToolMode == ToolMode.PEN) {
                    if (!mMultiPenStrokes.isEmpty()) {
                        for (InkStroke st : mMultiPenStrokes.values()) commitStrokeToHistory(st);
                        mMultiPenStrokes.clear();
                        mMultiLastScreen.clear();
                        renderFullFrame();
                        mUiHandler.removeCallbacks(mIdleCleanOverlayRunnable);
                        mUiHandler.postDelayed(mIdleCleanOverlayRunnable, 70L);
                    } else if (mActiveStroke != null) {
                        finishPenStroke();
                    }
                } else if (mToolMode == ToolMode.ERASER) {
                    if (mEraserAreaMode && mEraserRectDragging) {
                        finishAreaEraserSelection();
                    } else {
                        commitEraseBatchToUndo();
                        renderFullFrame();
                    }
                } else if (mToolMode == ToolMode.SELECT) {
                    long dt = ev.getEventTime() - mDownTime;
                    float moveDist = (float) Math.hypot(ev.getX() - mDownScreenX, ev.getY() - mDownScreenY);
                    if (dt < 450L && moveDist < 28f && !mFocusActive) {
                        handleSelectTapLinkQr(ev.getX(), ev.getY());
                    }
                } else if (mToolMode == ToolMode.MOVE) {
                    scheduleViewport4kRender(200L);
                } else if (mToolMode == ToolMode.LASSO && mLassoDragging) {
                    finishLassoSelection();
                }
                return true;
            }

            case MotionEvent.ACTION_CANCEL: {
                cancelActiveGesture();
                mIsTwoFingerGesture = false;
                return true;
            }
        }
        return true;
    }

    private void cancelActiveGesture() {
        mUiHandler.removeCallbacks(mPauseRunnable);
        mActiveStroke = null;
        mMultiPenStrokes.clear();
        mMultiLastScreen.clear();
        mPalmErasing = false;
        mShowEraserCircle = false;
        mSmartRecognized = false;
        if (mLassoDragging) {
            mLassoDragging = false;
            mLassoScreenPts.clear();
            mLassoScreenPath.reset();
        }
        commitEraseBatchToUndo();
    }

    private void commitEraseBatchToUndo() {
        if (mErasedBatch.isEmpty() && mErasedAddedBatch.isEmpty()) return;
        activeUndoStack().add(new UndoAction(
                new ArrayList<InkStroke>(mErasedBatch),
                new ArrayList<InkStroke>(mErasedAddedBatch)));
        activeRedoStack().clear();
        mErasedBatch.clear();
        mErasedAddedBatch.clear();
        notifyHistoryChanged();
    }

    /**
     * 선택 영역(사각형)에 걸친 모든 판서 획을 한 번에 삭제하고 Undo 1스텝으로 기록.
     */
    private void finishAreaEraserSelection() {
        mEraserRectDragging = false;
        float sl = Math.min(mEraserRectStartX, mEraserRectEndX);
        float st = Math.min(mEraserRectStartY, mEraserRectEndY);
        float sr = Math.max(mEraserRectStartX, mEraserRectEndX);
        float sb = Math.max(mEraserRectStartY, mEraserRectEndY);
        // 탭만 한 경우에도 작은 반경(24px)으로 걸친 획 삭제 지원
        if (sr - sl < 16f && sb - st < 16f) {
            sl -= 24f; sr += 24f;
            st -= 24f; sb += 24f;
        }
        float docL = screenToDocX(sl);
        float docT = screenToDocY(st);
        float docR = screenToDocX(sr);
        float docB = screenToDocY(sb);

        ArrayList<InkStroke> list = activeStrokeList();
        ArrayList<InkStroke> removed = new ArrayList<InkStroke>();
        Iterator<InkStroke> it = list.iterator();
        while (it.hasNext()) {
            InkStroke s = it.next();
            if (strokeIntersectsDocRect(s, docL, docT, docR, docB)) {
                removed.add(s);
                it.remove();
            }
        }
        if (!removed.isEmpty()) {
            activeUndoStack().add(new UndoAction(removed, new ArrayList<InkStroke>()));
            activeRedoStack().clear();
            notifyHistoryChanged();
        }
        renderFullFrame();
    }

    private static boolean strokeIntersectsDocRect(InkStroke s, float l, float t, float r, float b) {
        if (s == null) return false;
        float pad = Math.max(2f, s.widthDoc * 0.5f);
        if (s.maxX + pad < l || s.minX - pad > r || s.maxY + pad < t || s.minY - pad > b) {
            return false;
        }
        if (s.kind == StrokeKind.FREEHAND && s.points != null && !s.points.isEmpty()) {
            int n = s.points.size();
            if (n == 1) {
                PointF p = s.points.get(0);
                return p.x >= l - pad && p.x <= r + pad && p.y >= t - pad && p.y <= b + pad;
            }
            for (int i = 0; i < n - 1; i++) {
                PointF p0 = s.points.get(i);
                PointF p1 = s.points.get(i + 1);
                if (segmentIntersectsRect(p0.x, p0.y, p1.x, p1.y, l - pad, t - pad, r + pad, b + pad)) {
                    return true;
                }
            }
            return false;
        } else if (s.kind == StrokeKind.LINE) {
            return segmentIntersectsRect(s.ax, s.ay, s.bx, s.by, l - pad, t - pad, r + pad, b + pad);
        } else if (s.kind == StrokeKind.POLYGON && s.corners != null && s.corners.length >= 6) {
            int m = s.corners.length / 2;
            for (int i = 0; i < m; i++) {
                int j = (i + 1) % m;
                if (segmentIntersectsRect(
                        s.corners[i * 2], s.corners[i * 2 + 1],
                        s.corners[j * 2], s.corners[j * 2 + 1],
                        l - pad, t - pad, r + pad, b + pad)) {
                    return true;
                }
            }
            return false;
        }
        // CIRCLE / ELLIPSE 등은 바운딩 박스 교차 통과 시 삭제
        return true;
    }

    private static boolean segmentIntersectsRect(float x0, float y0, float x1, float y1,
                                                 float l, float t, float r, float b) {
        if (Math.max(x0, x1) < l || Math.min(x0, x1) > r
                || Math.max(y0, y1) < t || Math.min(y0, y1) > b) {
            return false;
        }
        // 샘플링(4등분)으로 대각선 선분의 정확한 사각형 교차 판정
        for (int k = 0; k <= 4; k++) {
            float u = k * 0.25f;
            float px = x0 + (x1 - x0) * u;
            float py = y0 + (y1 - y0) * u;
            if (px >= l && px <= r && py >= t && py <= b) return true;
        }
        return false;
    }

    // ─── 펜 & 스마트펜 ───────────────────────────────────────────────
    private void startPenStroke(float sx, float sy) {
        mUiHandler.removeCallbacks(mPauseRunnable);
        InkStroke s = createNewFreehandStroke(sx, sy);
        mActiveStroke = s;
        mSmartRecognized = false;
        mLastDocX = s.points.get(0).x;
        mLastDocY = s.points.get(0).y;
        mUiHandler.postDelayed(mPauseRunnable, PAUSE_THRESHOLD_MS);
        float csx = docToScreenX(mLastDocX), csy = docToScreenY(mLastDocY);
        mLiveMidX = csx;
        mLiveMidY = csy;
        mLiveCtrlX = csx;
        mLiveCtrlY = csy;
        if (!s.isHighlighter || (mAccelerator != null && mAccelerator.isAvailable())) {
            drawFastLiveSegmentToSurface(csx, csy, csx + 0.25f, csy + 0.25f, s);
        }
    }

    private void movePenStroke(float sx, float sy) {
        float dx = clampPenDocX(screenToDocX(sx));
        float dy = clampPenDocY(screenToDocY(sy));

        if (mSmartRecognized) {
            float ddx = dx - mLastDocX;
            float ddy = dy - mLastDocY;
            if (mActiveStroke.kind == StrokeKind.LINE) {
                mActiveStroke.bx = dx; mActiveStroke.by = dy;
            } else if (mActiveStroke.kind == StrokeKind.CIRCLE || mActiveStroke.kind == StrokeKind.ELLIPSE) {
                mActiveStroke.cx = clampPenDocX(mActiveStroke.cx + ddx);
                mActiveStroke.cy = clampPenDocY(mActiveStroke.cy + ddy);
            } else if (mActiveStroke.kind == StrokeKind.POLYGON && mActiveStroke.corners != null) {
                for (int i = 0; i < mActiveStroke.corners.length; i += 2) {
                    mActiveStroke.corners[i] = clampPenDocX(mActiveStroke.corners[i] + ddx);
                    mActiveStroke.corners[i + 1] = clampPenDocY(mActiveStroke.corners[i + 1] + ddy);
                }
            } else if (mActiveStroke.kind == StrokeKind.FREEHAND && mActiveStroke.points != null) {
                for (int i = 0; i < mActiveStroke.points.size(); i++) {
                    PointF pt = mActiveStroke.points.get(i);
                    pt.x = clampPenDocX(pt.x + ddx);
                    pt.y = clampPenDocY(pt.y + ddy);
                }
            }
            mActiveStroke.rebuildPathAndBounds();
            mLastDocX = dx; mLastDocY = dy;
            renderFullFrame();
            return;
        }

        float curSx = docToScreenX(dx);
        float curSy = docToScreenY(dy);
        float moveScreenDist = (float) Math.hypot(sx - mLastScreenX, sy - mLastScreenY);
        if (Math.hypot(curSx - mLiveCtrlX, curSy - mLiveCtrlY) < 1.5f) {
            return;
        }
        mActiveStroke.appendPointFast(dx, dy);

        if (moveScreenDist > 8.0f) {
            mUiHandler.removeCallbacks(mPauseRunnable);
            mUiHandler.postDelayed(mPauseRunnable, PAUSE_THRESHOLD_MS);
        }
        mLastDocX = dx;
        mLastDocY = dy;

        if (mActiveStroke.isHighlighter && (mAccelerator == null || !mAccelerator.isAvailable())) {
            // CPU fallback: 형광펜은 단일 Path를 부분 갱신해 이음새 0% + 빠른 속도 동시 달성!
            float pad = Math.max(32f, mActiveStroke.widthDoc * mScale * 1.3f);
            mTmpDirty.set(
                    (int) (docToScreenX(mActiveStroke.minX) - pad),
                    (int) (docToScreenY(mActiveStroke.minY) - pad),
                    (int) (docToScreenX(mActiveStroke.maxX) + pad),
                    (int) (docToScreenY(mActiveStroke.maxY) + pad));
            renderDirtyRegion(mTmpDirty);
        } else {
            float newMidX = (mLiveCtrlX + curSx) * 0.5f;
            float newMidY = (mLiveCtrlY + curSy) * 0.5f;
            drawFastLiveQuadToSurface(mLiveMidX, mLiveMidY, mLiveCtrlX, mLiveCtrlY, newMidX, newMidY, mActiveStroke);
            mLiveMidX = newMidX;
            mLiveMidY = newMidY;
            mLiveCtrlX = curSx;
            mLiveCtrlY = curSy;
        }
    }

    private void commitSmartSnapAndClearOverlay(String toastMsg) {
        mSmartRecognized = true;
        mUiHandler.removeCallbacks(mIdleCleanOverlayRunnable);
        // 1) GPU 4K SurfaceView에 보정 도형을 먼저 올린 직후
        renderFullFrame();
        // 2) 1 VSync(20ms) 뒤 하드웨어 OSD[1]의 원본 손글씨를 전체 깔끔히 지워 2중 획 겹침 0% 달성
        mUiHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (mAccelerator != null) {
                    mAccelerator.clearOverlayAllKeepActive();
                }
            }
        }, 20L);
        if (mActivity != null && toastMsg != null) {
            showTopToast(mActivity, toastMsg);
        }
    }

    private void onPenPauseDetected() {
        if (!mSmartPenEnabled || mActiveStroke == null || mSmartRecognized || mActiveStroke.points.size() < 4) return;
        int count = mActiveStroke.points.size();
        float[] raw = new float[count * 2];
        for (int i = 0; i < count; i++) {
            PointF pt = mActiveStroke.points.get(i);
            raw[i * 2] = pt.x;
            raw[i * 2 + 1] = pt.y;
        }

        float scale = Math.max(0.25f, mScale);
        InkShapeRecognizer.Shape closed = InkShapeRecognizer.detectClosed(raw, count, scale);
        if (closed != null) {
            if ((closed.kind == InkShapeRecognizer.Kind.TRIANGLE || closed.kind == InkShapeRecognizer.Kind.RECTANGLE)
                    && closed.corners != null && closed.corners.length >= 6) {
                mActiveStroke.kind = StrokeKind.POLYGON;
                mActiveStroke.corners = closed.corners.clone();
                mActiveStroke.rebuildPathAndBounds();
                commitSmartSnapAndClearOverlay(
                        closed.kind == InkShapeRecognizer.Kind.TRIANGLE ? "🔺 삼각형 자동 완성" : "⬜ 사각형 자동 완성");
                return;
            } else if (closed.kind == InkShapeRecognizer.Kind.ELLIPSE && closed.radiusY * scale > 15f) {
                mActiveStroke.kind = StrokeKind.ELLIPSE;
                mActiveStroke.cx = closed.centerX; mActiveStroke.cy = closed.centerY;
                mActiveStroke.rx = closed.radiusX; mActiveStroke.ry = closed.radiusY;
                mActiveStroke.angleRad = closed.angleRad;
                mActiveStroke.rebuildPathAndBounds();
                commitSmartSnapAndClearOverlay("⬭ 타원 자동 완성");
                return;
            } else if (closed.kind == InkShapeRecognizer.Kind.CIRCLE && closed.radius * scale > 15f) {
                mActiveStroke.kind = StrokeKind.CIRCLE;
                mActiveStroke.cx = closed.centerX; mActiveStroke.cy = closed.centerY;
                mActiveStroke.r = closed.radius;
                mActiveStroke.rebuildPathAndBounds();
                commitSmartSnapAndClearOverlay("⭕ 원 자동 완성");
                return;
            }
        }

        float closureScreenDist = (float) Math.hypot(
                raw[(count - 1) * 2] - raw[0], raw[(count - 1) * 2 + 1] - raw[1]) * scale;
        if (closed == null && count >= 10 && closureScreenDist < 85.0f) {
            InkShapeRecognizer.Shape fb = InkShapeRecognizer.fitFallbackCircleOrEllipse(raw, count);
            if (fb != null) {
                if (fb.kind == InkShapeRecognizer.Kind.ELLIPSE && fb.radiusY * scale > 15f) {
                    mActiveStroke.kind = StrokeKind.ELLIPSE;
                    mActiveStroke.cx = fb.centerX; mActiveStroke.cy = fb.centerY;
                    mActiveStroke.rx = fb.radiusX; mActiveStroke.ry = fb.radiusY;
                    mActiveStroke.angleRad = fb.angleRad;
                    mActiveStroke.rebuildPathAndBounds();
                    commitSmartSnapAndClearOverlay("⬭ 타원 자동 완성");
                    return;
                } else if (fb.radius * scale > 15f) {
                    mActiveStroke.kind = StrokeKind.CIRCLE;
                    mActiveStroke.cx = fb.centerX; mActiveStroke.cy = fb.centerY;
                    mActiveStroke.r = fb.radius;
                    mActiveStroke.rebuildPathAndBounds();
                    commitSmartSnapAndClearOverlay("⭕ 원 자동 완성");
                    return;
                }
            }
        }

        if (InkShapeRecognizer.looksStraight(raw, count, scale)) {
            mActiveStroke.kind = StrokeKind.LINE;
            mActiveStroke.ax = raw[0]; mActiveStroke.ay = raw[1];
            mActiveStroke.bx = raw[(count - 1) * 2]; mActiveStroke.by = raw[(count - 1) * 2 + 1];
            mActiveStroke.rebuildPathAndBounds();
            commitSmartSnapAndClearOverlay("📏 직선 자동 보정");
            return;
        }

        if (count >= 6) {
            float[] scaledRaw = new float[count * 2];
            for (int i = 0; i < count; i++) {
                scaledRaw[i * 2] = raw[i * 2] * scale;
                scaledRaw[i * 2 + 1] = raw[i * 2 + 1] * scale;
            }
            ArrayList<PointF> smoothScaled = new ArrayList<PointF>();
            InkMathHelper.buildVolumePreservingSpline(scaledRaw, count, smoothScaled);
            if (smoothScaled.size() >= 2) {
                mActiveStroke.kind = StrokeKind.FREEHAND;
                mActiveStroke.points.clear();
                for (int i = 0; i < smoothScaled.size(); i++) {
                    PointF sp = smoothScaled.get(i);
                    mActiveStroke.points.add(new PointF(clampPenDocX(sp.x / scale), clampPenDocY(sp.y / scale)));
                }
                mActiveStroke.rebuildPathAndBounds();
                commitSmartSnapAndClearOverlay("〰️ 스플라인 곡선 보정");
            }
        }
    }

    private void finishPenStroke() {
        mUiHandler.removeCallbacks(mPauseRunnable);
        if (mActiveStroke != null) {
            boolean wasSmart = mSmartRecognized;
            commitStrokeToHistory(mActiveStroke);
            mActiveStroke = null;
            mSmartRecognized = false;
            renderFullFrame();
            mUiHandler.removeCallbacks(mIdleCleanOverlayRunnable);
            if (!wasSmart) {
                mUiHandler.postDelayed(mIdleCleanOverlayRunnable, 70L);
            }
        }
    }

    // ─── 일반 부분 지우개 (고속 Dirty-Rect 부분 갱신 + 획 분할) ──────
    private void eraseAtScreenPointFast(float sx, float sy, float screenRadiusPx) {
        if (mAccelerator != null && mAccelerator.hasOverlayContent()) {
            clearHardwareOverlayNow();
        }
        mPrevEraserX = mShowEraserCircle ? mEraserCircleX : sx;
        mPrevEraserY = mShowEraserCircle ? mEraserCircleY : sy;
        mPrevEraserR = mShowEraserCircle ? mEraserCircleR : screenRadiusPx;

        mShowEraserCircle = true;
        mEraserCircleX = sx;
        mEraserCircleY = sy;
        mEraserCircleR = Math.max(30f, Math.min(130f, screenRadiusPx));

        float docX = screenToDocX(sx);
        float docY = screenToDocY(sy);
        float hitR = mEraserCircleR / Math.max(0.25f, mScale);

        ArrayList<InkStroke> list = activeStrokeList();
        ArrayList<InkStroke> newlyAdded = null;
        for (int i = list.size() - 1; i >= 0; i--) {
            InkStroke s = list.get(i);
            float pad = hitR + s.widthDoc * 0.5f;
            if (docX < s.minX - pad || docX > s.maxX + pad || docY < s.minY - pad || docY > s.maxY + pad) continue;
            if (!hitTestStroke(s, docX, docY, pad)) continue;

            ArrayList<PointF> dense = flattenStrokeForPartialErase(s, Math.max(2.5f, hitR * 0.35f));
            ArrayList<InkStroke> survivors = splitPointsOutsideCircle(s, dense, docX, docY, hitR);

            list.remove(i);
            if (!mErasedAddedBatch.remove(s)) mErasedBatch.add(s);
            if (!survivors.isEmpty()) {
                if (newlyAdded == null) newlyAdded = new ArrayList<InkStroke>();
                newlyAdded.addAll(survivors);
                mErasedAddedBatch.addAll(survivors);
            }
        }
        if (newlyAdded != null && !newlyAdded.isEmpty()) {
            list.addAll(newlyAdded);
        }

        // 지우개 원이 지나간 작은 사각형 영역만 고속 갱신 (~3ms)
        float maxR = Math.max(mEraserCircleR, mPrevEraserR) + 18f;
        mTmpDirty.set(
                (int) (Math.min(mPrevEraserX, sx) - maxR),
                (int) (Math.min(mPrevEraserY, sy) - maxR),
                (int) (Math.max(mPrevEraserX, sx) + maxR),
                (int) (Math.max(mPrevEraserY, sy) + maxR));
        renderDirtyRegion(mTmpDirty);
    }

    private static boolean hitTestStroke(InkStroke s, float x, float y, float tol) {
        if (s.kind == StrokeKind.FREEHAND) {
            int n = s.points.size();
            if (n == 1) return Math.hypot(x - s.points.get(0).x, y - s.points.get(0).y) <= tol;
            for (int i = 1; i < n; i++) {
                if (distToSegment(x, y, s.points.get(i - 1).x, s.points.get(i - 1).y,
                        s.points.get(i).x, s.points.get(i).y) <= tol) return true;
            }
            return false;
        } else if (s.kind == StrokeKind.LINE) {
            return distToSegment(x, y, s.ax, s.ay, s.bx, s.by) <= tol;
        } else if (s.kind == StrokeKind.CIRCLE) {
            return Math.abs(Math.hypot(x - s.cx, y - s.cy) - s.r) <= tol;
        } else if (s.kind == StrokeKind.ELLIPSE) {
            double cos = Math.cos(s.angleRad), sin = Math.sin(s.angleRad);
            double dx = x - s.cx, dy = y - s.cy;
            double u = (dx * cos + dy * sin) / Math.max(1f, s.rx);
            double v = (-dx * sin + dy * cos) / Math.max(1f, s.ry);
            return Math.abs(Math.hypot(u, v) - 1.0) * Math.min(s.rx, s.ry) <= tol;
        } else if (s.kind == StrokeKind.POLYGON && s.corners != null && s.corners.length >= 6) {
            int n = s.corners.length / 2;
            for (int i = 0; i < n; i++) {
                int nxt = (i + 1) % n;
                if (distToSegment(x, y, s.corners[i * 2], s.corners[i * 2 + 1],
                        s.corners[nxt * 2], s.corners[nxt * 2 + 1]) <= tol) return true;
            }
        }
        return false;
    }

    private static float distToSegment(float px, float py, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        float lenSq = dx * dx + dy * dy;
        if (lenSq < 1e-4f) return (float) Math.hypot(px - ax, py - ay);
        float t = Math.max(0f, Math.min(1f, ((px - ax) * dx + (py - ay) * dy) / lenSq));
        return (float) Math.hypot(px - (ax + t * dx), py - (ay + t * dy));
    }

    private static ArrayList<PointF> flattenStrokeForPartialErase(InkStroke s, float maxSegLen) {
        ArrayList<PointF> out = new ArrayList<PointF>();
        if (s.kind == StrokeKind.FREEHAND) {
            int n = s.points.size();
            if (n == 0) return out;
            out.add(s.points.get(0));
            for (int i = 1; i < n; i++) appendSubdividedSegment(out, s.points.get(i - 1), s.points.get(i), maxSegLen);
        } else if (s.kind == StrokeKind.LINE) {
            PointF a = new PointF(s.ax, s.ay), b = new PointF(s.bx, s.by);
            out.add(a); appendSubdividedSegment(out, a, b, maxSegLen);
        } else if (s.kind == StrokeKind.CIRCLE) {
            int steps = Math.max(48, Math.min(240, (int) (2.0 * Math.PI * s.r / Math.max(2f, maxSegLen))));
            for (int i = 0; i <= steps; i++) {
                double a = 2.0 * Math.PI * i / steps;
                out.add(new PointF(s.cx + (float) (s.r * Math.cos(a)), s.cy + (float) (s.r * Math.sin(a))));
            }
        } else if (s.kind == StrokeKind.ELLIPSE) {
            int steps = Math.max(48, Math.min(240, (int) (2.0 * Math.PI * Math.max(s.rx, s.ry) / Math.max(2f, maxSegLen))));
            double cosT = Math.cos(s.angleRad), sinT = Math.sin(s.angleRad);
            for (int i = 0; i <= steps; i++) {
                double a = 2.0 * Math.PI * i / steps;
                double px = s.rx * Math.cos(a), py = s.ry * Math.sin(a);
                out.add(new PointF(s.cx + (float) (px * cosT - py * sinT), s.cy + (float) (px * sinT + py * cosT)));
            }
        } else if (s.kind == StrokeKind.POLYGON && s.corners != null && s.corners.length >= 6) {
            int n = s.corners.length / 2;
            out.add(new PointF(s.corners[0], s.corners[1]));
            for (int i = 0; i < n; i++) {
                int nxt = (i + 1) % n;
                appendSubdividedSegment(out,
                        new PointF(s.corners[i * 2], s.corners[i * 2 + 1]),
                        new PointF(s.corners[nxt * 2], s.corners[nxt * 2 + 1]), maxSegLen);
            }
        }
        return out;
    }

    private static void appendSubdividedSegment(ArrayList<PointF> out, PointF a, PointF b, float maxSegLen) {
        float dist = (float) Math.hypot(b.x - a.x, b.y - a.y);
        if (dist <= maxSegLen || maxSegLen <= 0.5f) { out.add(b); return; }
        int steps = Math.min(64, (int) Math.ceil(dist / maxSegLen));
        for (int i = 1; i <= steps; i++) {
            float t = (float) i / steps;
            out.add(new PointF(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t));
        }
    }

    private static ArrayList<InkStroke> splitPointsOutsideCircle(
            InkStroke template, ArrayList<PointF> pts, float cx, float cy, float r) {
        ArrayList<InkStroke> result = new ArrayList<InkStroke>();
        float rSq = r * r;
        InkStroke current = null;
        for (int i = 0; i < pts.size(); i++) {
            PointF p = pts.get(i);
            float dx = p.x - cx, dy = p.y - cy;
            if ((dx * dx + dy * dy) > rSq) {
                if (current == null) {
                    current = new InkStroke();
                    current.kind = StrokeKind.FREEHAND;
                    current.color = template.color;
                    current.widthDoc = template.widthDoc;
                    current.isHighlighter = template.isHighlighter;
                }
                current.points.add(p);
            } else {
                if (current != null && current.points.size() >= 2) {
                    current.rebuildPathAndBounds();
                    result.add(current);
                }
                current = null;
            }
        }
        if (current != null && current.points.size() >= 2) {
            current.rebuildPathAndBounds();
            result.add(current);
        }
        return result;
    }

    private void handleSelectTapLinkQr(float sx, float sy) {
        if (mActivity == null || mPageCount <= 0) return;
        float docX = screenToDocX(sx);
        float docY = screenToDocY(sy);
        if (docX < 0f || docX > DOC_WIDTH) return;
        for (int i = 0; i < mPageCount; i++) {
            if (docY >= mPageTop[i] && docY <= mPageTop[i] + mPageHeight[i]) {
                float u = docX / DOC_WIDTH;
                float v = (docY - mPageTop[i]) / Math.max(1f, mPageHeight[i]);
                PdfLinkQrManager.getInstance().handleDirectPdfTap(
                        mActivity, mLocalPdfPath, mOriginUri, i, u, v);
                return;
            }
        }
    }

    private void finishLassoSelection() {
        mLassoDragging = false;
        if (mLassoScreenPts.size() < 4) {
            mLassoScreenPts.clear();
            mLassoScreenPath.reset();
            renderFullFrame();
            return;
        }
        float minX = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
        for (PointF p : mLassoScreenPts) {
            if (p.x < minX) minX = p.x;
            if (p.x > maxX) maxX = p.x;
            if (p.y < minY) minY = p.y;
            if (p.y > maxY) maxY = p.y;
        }
        mLassoScreenPts.clear();
        mLassoScreenPath.reset();
        renderFullFrame();
        if (maxX - minX >= 40f && maxY - minY >= 40f) {
            enterFocusModeFromScreenRect(new RectF(minX, minY, maxX, maxY));
        }
    }

    // ─── 초고속 SurfaceView 직접 렌더링 엔진 ─────────────────────────

    private void scheduleVsyncFrame() {
        if (mFrameScheduled) return;
        mFrameScheduled = true;
        android.view.Choreographer.getInstance().postFrameCallback(mVsyncCallback);
    }

    /**
     * 펜 필기(ACTION_MOVE) 시 순정 하드웨어 OSD[1] 가속기로 0.21ms 만에 즉시 출력!
     */
    private void drawFastLiveSegmentToSurface(float x0, float y0, float x1, float y1, InkStroke st) {
        if (mAccelerator != null && mAccelerator.isAvailable()) {
            mUiHandler.removeCallbacks(mIdleCleanOverlayRunnable);
            float strokeW = Math.max(2f, st.widthDoc * mScale);
            mLiveSegPaint.setColor(st.color);
            mLiveSegPaint.setAlpha(st.isHighlighter ? 92 : 255);
            mLiveSegPaint.setStrokeWidth(strokeW);
            mLiveSegPaint.setStrokeCap(st.isHighlighter ? Paint.Cap.SQUARE : Paint.Cap.ROUND);
            mAccelerator.drawSegmentAndFlush(x0, y0, x1, y1, mLiveSegPaint, st.isHighlighter);
            return;
        }
        scheduleVsyncFrame();
    }

    /**
     * 펜 필기(ACTION_MOVE) 시 중간점 2차 베지어 곡선(quadTo)을 OSD[1]에 직접 그려
     * 쓰는 순간부터 GNFLNOTE와 동일한 부드러운 곡선 질감을 구현!
     */
    private void drawFastLiveQuadToSurface(float sx, float sy, float cx, float cy,
                                           float ex, float ey, InkStroke st) {
        if (mAccelerator != null && mAccelerator.isAvailable()) {
            mUiHandler.removeCallbacks(mIdleCleanOverlayRunnable);
            float strokeW = Math.max(2f, st.widthDoc * mScale);
            mLiveSegPaint.setColor(st.color);
            mLiveSegPaint.setAlpha(st.isHighlighter ? 92 : 255);
            mLiveSegPaint.setStrokeWidth(strokeW);
            mLiveSegPaint.setStrokeCap(st.isHighlighter ? Paint.Cap.SQUARE : Paint.Cap.ROUND);
            mAccelerator.drawQuadSegmentAndFlush(sx, sy, cx, cy, ex, ey, mLiveSegPaint, st.isHighlighter);
            return;
        }
        scheduleVsyncFrame();
    }
    private void renderDirtyRegion(Rect dirty) {
        scheduleVsyncFrame();
    }

    /**
     * GPU 하드웨어 캔버스(lockHardwareCanvas) 직접 렌더링 — 4K에서도 CPU 복사 0%로 60fps 스크롤/줌 달성!
     */
    public void renderFullFrame() {
        synchronized (mSurfaceLock) {
            if (!mSurfaceReady) return;
            SurfaceHolder holder = getHolder();
            Canvas sc = null;
            try {
                if (mUseHardwareCanvas && android.os.Build.VERSION.SDK_INT >= 26) {
                    sc = holder.lockHardwareCanvas();
                } else {
                    sc = holder.lockCanvas();
                }
                if (sc != null) {
                    drawSceneToCanvas(sc);
                }
            } catch (Throwable t) {
                if (mUseHardwareCanvas) {
                    mUseHardwareCanvas = false;
                    Log.w(TAG, "lockHardwareCanvas fallback to software: " + t.getMessage());
                }
            } finally {
                if (sc != null) {
                    try { holder.unlockCanvasAndPost(sc); } catch (Throwable ignored) {}
                }
            }
        }
    }

    private void drawSceneToCanvas(Canvas canvas) {
        if (mIsLoading || !mFirstPageRendered || mPageCount <= 0) {
            canvas.drawColor(mOuterBgColor);
            drawLoadingOverlay(canvas);
            return;
        }

        if (mFocusActive) {
            canvas.drawColor(mFocusBgColor);
            canvas.save();
            canvas.translate(mPanX, mPanY);
            canvas.scale(mScale, mScale);
            if (mFocusBitmap != null && !mFocusBitmap.isRecycled() && mFocusCropDocRect != null) {
                canvas.drawBitmap(mFocusBitmap, null, mFocusCropDocRect, mBitmapPaint);
            }
            for (int i = 0; i < mFocusStrokes.size(); i++) drawStroke(canvas, mFocusStrokes.get(i));
            if (mActiveStroke != null) drawStroke(canvas, mActiveStroke);
            for (InkStroke ms : mMultiPenStrokes.values()) drawStroke(canvas, ms);
            canvas.restore();

            if (mShowEraserCircle) {
                canvas.drawCircle(mEraserCircleX, mEraserCircleY, mEraserCircleR, mEraserFillPaint);
                canvas.drawCircle(mEraserCircleX, mEraserCircleY, mEraserCircleR, mEraserRingPaint);
            }
            if (mEraserRectDragging) drawEraserSelectionBox(canvas);
            drawTopRightBadge(canvas, "✂ 집중 풀이 중 (올가미로 복귀)");
            return;
        }

        boolean used4kTile = false;
        if (mViewportTileBmp != null && !mViewportTileBmp.isRecycled()
                && Math.abs(mPanX - mTilePanX) < 0.5f
                && Math.abs(mPanY - mTilePanY) < 0.5f
                && Math.abs(mScale - mTileScale) < 0.0005f) {
            canvas.drawBitmap(mViewportTileBmp, 0f, 0f, null);
            used4kTile = true;
        } else {
            canvas.drawColor(mOuterBgColor);
        }
        canvas.save();
        canvas.translate(mPanX, mPanY);
        canvas.scale(mScale, mScale);

        if (!used4kTile) {
            int[] vis = getVisiblePageRange();
            for (int i = vis[0]; i <= vis[1]; i++) {
                if (i < 0 || i >= mPageCount) continue;
                float pTop = mPageTop[i];
                float pBot = pTop + mPageHeight[i];
                mTmpRectF.set(0f, pTop, DOC_WIDTH, pBot);
                canvas.drawRect(mTmpRectF, mPageBgPaint);
                CachedPage cp = mPageCache.get(i);
                if (cp != null && cp.bitmap != null && !cp.bitmap.isRecycled()) {
                    canvas.drawBitmap(cp.bitmap, null, mTmpRectF, mBitmapPaint);
                }
                canvas.drawRect(mTmpRectF, mPageShadowPaint);
            }
        }

        for (int i = 0; i < mDocStrokes.size(); i++) drawStroke(canvas, mDocStrokes.get(i));
        if (mActiveStroke != null) drawStroke(canvas, mActiveStroke);
        for (InkStroke ms : mMultiPenStrokes.values()) drawStroke(canvas, ms);
        canvas.restore();

        if (mShowEraserCircle) {
            canvas.drawCircle(mEraserCircleX, mEraserCircleY, mEraserCircleR, mEraserFillPaint);
            canvas.drawCircle(mEraserCircleX, mEraserCircleY, mEraserCircleR, mEraserRingPaint);
        }
        if (mEraserRectDragging) drawEraserSelectionBox(canvas);
        if (mLassoDragging && mLassoScreenPts.size() >= 2) {
            canvas.drawPath(mLassoScreenPath, mLassoFillPaint);
            canvas.drawPath(mLassoScreenPath, mLassoPaint);
        }
        drawTopRightBadge(canvas, (getCurrentPageIndex() + 1) + " / " + mPageCount + " 쪽");
    }

    private void drawEraserSelectionBox(Canvas canvas) {
        float l = Math.min(mEraserRectStartX, mEraserRectEndX);
        float t = Math.min(mEraserRectStartY, mEraserRectEndY);
        float r = Math.max(mEraserRectStartX, mEraserRectEndX);
        float b = Math.max(mEraserRectStartY, mEraserRectEndY);
        mTmpRectF.set(l, t, r, b);
        canvas.drawRoundRect(mTmpRectF, 12f, 12f, mEraserBoxFillPaint);
        canvas.drawRoundRect(mTmpRectF, 12f, 12f, mEraserBoxStrokePaint);
    }

    private void drawStroke(Canvas canvas, InkStroke s) {
        if (s == null) return;
        mStrokePaint.setColor(s.color);
        mStrokePaint.setAlpha(s.isHighlighter ? 92 : 255);
        mStrokePaint.setStrokeWidth(s.widthDoc);
        mStrokePaint.setStrokeCap(s.isHighlighter ? Paint.Cap.SQUARE : Paint.Cap.ROUND);
        mStrokePaint.setStrokeJoin(s.kind == StrokeKind.POLYGON ? Paint.Join.MITER : Paint.Join.ROUND);

        if (s.kind == StrokeKind.FREEHAND && s.cachedPath != null) {
            canvas.drawPath(s.cachedPath, mStrokePaint);
        } else if (s.kind == StrokeKind.LINE) {
            canvas.drawLine(s.ax, s.ay, s.bx, s.by, mStrokePaint);
        } else if (s.kind == StrokeKind.CIRCLE) {
            canvas.drawCircle(s.cx, s.cy, s.r, mStrokePaint);
        } else if (s.kind == StrokeKind.ELLIPSE) {
            canvas.save();
            canvas.translate(s.cx, s.cy);
            canvas.rotate((float) Math.toDegrees(s.angleRad));
            mTmpRectF.set(-s.rx, -s.ry, s.rx, s.ry);
            canvas.drawOval(mTmpRectF, mStrokePaint);
            canvas.restore();
        } else if (s.kind == StrokeKind.POLYGON && s.corners != null && s.corners.length >= 6) {
            mTmpPolyPath.reset();
            mTmpPolyPath.moveTo(s.corners[0], s.corners[1]);
            for (int i = 2; i < s.corners.length; i += 2) mTmpPolyPath.lineTo(s.corners[i], s.corners[i + 1]);
            mTmpPolyPath.close();
            canvas.drawPath(mTmpPolyPath, mStrokePaint);
        }
    }

    private void drawLoadingOverlay(Canvas canvas) {
        int vw = (mSurfaceW > 0) ? mSurfaceW : getWidth();
        int vh = (mSurfaceH > 0) ? mSurfaceH : getHeight();
        if (vw <= 0 || vh <= 0) return;
        float cx = vw * 0.5f;
        float cy = (vh - mBottomToolbarClearance) * 0.5f;
        float cardW = Math.min(vw * 0.6f, 640f);
        float cardH = 180f;
        mTmpRectF.set(cx - cardW * 0.5f, cy - cardH * 0.5f, cx + cardW * 0.5f, cy + cardH * 0.5f);
        canvas.drawRoundRect(mTmpRectF, 28f, 28f, mBadgeBgPaint);

        float prevSize = mBadgeTextPaint.getTextSize();
        mBadgeTextPaint.setTextSize(38f);
        mBadgeTextPaint.setColor(Color.WHITE);
        canvas.drawText("PDF 불러오는 중...", cx, cy - 12f, mBadgeTextPaint);

        mBadgeTextPaint.setTextSize(24f);
        mBadgeTextPaint.setColor(Color.parseColor("#CBD5E1"));
        String sub = (mDisplayName != null && !mDisplayName.isEmpty()) ? mDisplayName : "페이지를 준비하고 있습니다";
        if (sub.length() > 32) sub = sub.substring(0, 31) + "…";
        canvas.drawText(sub, cx, cy + 44f, mBadgeTextPaint);

        mBadgeTextPaint.setTextSize(prevSize);
        mBadgeTextPaint.setColor(Color.WHITE);
    }

    private void drawTopRightBadge(Canvas canvas, String text) {
        int vw = (mSurfaceW > 0) ? mSurfaceW : getWidth();
        if (text == null || vw <= 0) return;
        float tw = mBadgeTextPaint.measureText(text);
        float pillW = tw + 52f;
        float pillH = 48f;
        float right = vw - 28f;
        float top = 20f;
        mTmpRectF.set(right - pillW, top, right, top + pillH);
        canvas.drawRoundRect(mTmpRectF, 24f, 24f, mBadgeBgPaint);
        Paint.FontMetrics fm = mBadgeTextPaint.getFontMetrics();
        float textY = mTmpRectF.centerY() - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(text, mTmpRectF.centerX(), textY, mBadgeTextPaint);
    }
}
```

