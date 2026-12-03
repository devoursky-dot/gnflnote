# GNFL NOTE (v2.0.10) — 전체 소스코드 전문 (Complete Source Code)

> 마스터 매뉴얼: [AI_DEVELOPER_MANUAL.md](../AI_DEVELOPER_MANUAL.md) | 패키지명: `com.seewo.easignfl`

## 목차 (File Inventory)

- `ota/version.json` (10 lines)
- `scripts/build_and_install.ps1` (59 lines)
- `scripts/build_ota.ps1` (91 lines)
- `scripts/pack_apk.py` (30 lines)
- `scripts/patch_dex.py` (157 lines)
- `scripts/patch_version.py` (146 lines)
- `src/com/seewo/easinote/accelerator/base/CvtRenderNativeInterface.java` (61 lines)
- `src/kr/hs/gnflhs/whiteboard/AdaptiveStrokeSmoother.java` (128 lines)
- `src/kr/hs/gnflhs/whiteboard/CloudRelayManager.java` (10 lines)
- `src/kr/hs/gnflhs/whiteboard/DietManager.java` (1297 lines)
- `src/kr/hs/gnflhs/whiteboard/DominantColor.java` (36 lines)
- `src/kr/hs/gnflhs/whiteboard/EraserCollision.java` (85 lines)
- `src/kr/hs/gnflhs/whiteboard/EraserPlacement.java` (34 lines)
- `src/kr/hs/gnflhs/whiteboard/FastInkPredictor.java` (131 lines)
- `src/kr/hs/gnflhs/whiteboard/InkShapeRecognizer.java` (717 lines)
- `src/kr/hs/gnflhs/whiteboard/LassoCaptureManager.java` (901 lines)
- `src/kr/hs/gnflhs/whiteboard/LassoFocus.java` (227 lines)
- `src/kr/hs/gnflhs/whiteboard/LassoOverlayView.java` (117 lines)
- `src/kr/hs/gnflhs/whiteboard/LassoSessionPolicy.java` (19 lines)
- `src/kr/hs/gnflhs/whiteboard/MainActivity.java` (3212 lines)
- `src/kr/hs/gnflhs/whiteboard/OtaManualUpdater.java` (429 lines)
- `src/kr/hs/gnflhs/whiteboard/PdfBrowserDialog.java` (443 lines)
- `src/kr/hs/gnflhs/whiteboard/PdfCacheManager.java` (685 lines)
- `src/kr/hs/gnflhs/whiteboard/PdfLinkQrManager.java` (679 lines)
- `src/kr/hs/gnflhs/whiteboard/PdfPicker.java` (1327 lines)
- `src/kr/hs/gnflhs/whiteboard/PdfRecentSubmenu.java` (765 lines)
- `src/kr/hs/gnflhs/whiteboard/PlainWhiteboardActivity_Hook_Reference.txt` (37 lines)
- `src/kr/hs/gnflhs/whiteboard/QuickColorBarManager.java` (736 lines)
- `src/kr/hs/gnflhs/whiteboard/RemoteHttpServer.java` (8 lines)
- `src/kr/hs/gnflhs/whiteboard/ScreenCaptureService.java` (8 lines)
- `src/kr/hs/gnflhs/whiteboard/SmartPenManager.java` (1062 lines)
- `src/kr/hs/gnflhs/whiteboard/SmartPenOverlayView.java` (173 lines)
- `src/kr/hs/gnflhs/whiteboard/SmartPenRecognizer.java` (49 lines)
- `src/kr/hs/gnflhs/whiteboard/StrokeEditHistory.java` (118 lines)
- `src/kr/hs/gnflhs/whiteboard/ToolbarFitHelper.java` (736 lines)
- `src/kr/hs/gnflhs/whiteboard/UpdateBootstrap.java` (663 lines)

---

## `ota/version.json` (10 lines)

```json
{
  "patchVersion": 210,
  "patchName": "2.0.10",
  "buildDate": "2026-12-04 08:09",
  "minBaseVersionCode": 20900200,
  "dexUrl": "https://raw.githubusercontent.com/devoursky-dot/gnflnote/main/ota/gnfl_patch.dex",
  "sha256": "ad49c438b1a4f03ca78122858b2f05d938d955054b11f5272f5c33579cbd7262",
  "sizeBytes": 212752,
  "releaseNotes": "업데이트 메뉴 클릭 시 강제종료 버그 수정 + 자동 업데이트 알림 배너 제거"
}
```

## `scripts/build_and_install.ps1` (59 lines)

```powershell
# GNFL NOTE - Build and Deployment Script
$ErrorActionPreference = "Stop"

$AndroidSdk = "C:\Users\Notebook\AppData\Local\Android\Sdk"
$BuildTools = "$AndroidSdk\build-tools\34.0.0"
if (-not (Test-Path $BuildTools)) {
    $BuildTools = "$AndroidSdk\build-tools\36.0.0"
}
$env:PATH = "$AndroidSdk\platform-tools;$BuildTools;$env:PATH"

$WorkDir = "C:\Work\GNFLNOTE"
$Scratch = "$WorkDir\build_out"
New-Item -ItemType Directory -Force -Path $Scratch | Out-Null

Write-Host "=== 1. Compiling PdfPicker.java ==="
$androidJar = "$AndroidSdk\platforms\android-34\android.jar"
if (-not (Test-Path $androidJar)) {
    $androidJar = (Get-ChildItem -Path "$AndroidSdk\platforms\android-*\android.jar" | Select-Object -Last 1).FullName
}

javac -encoding UTF-8 -cp $androidJar -d "$Scratch\classes" "$WorkDir\src\kr\hs\gnflhs\whiteboard\PdfPicker.java"

Write-Host "=== 2. Generating DEX with d8 ==="
& "$BuildTools\d8.bat" --min-api 26 --output "$Scratch\picker_dex" (Get-ChildItem -Path "$Scratch\classes" -Recurse -Filter "*.class" | Select-Object -ExpandProperty FullName)

Write-Host "=== 3. Merging with Base DEX ==="
& "$BuildTools\d8.bat" --min-api 26 --output "$Scratch\merged_dex" "$WorkDir\app_root\classes.dex" "$Scratch\picker_dex\classes.dex"

Write-Host "=== 4. Applying Method Patch and Adler32/SHA-1 Checksums ==="
python "$WorkDir\scripts\patch_dex.py" "$Scratch\merged_dex\classes.dex" "$Scratch\classes_patched.dex"

Write-Host "=== 5. Repacking APK ==="
Copy-Item "$WorkDir\app_root\*" "$Scratch\repack_root" -Recurse -Force
Copy-Item "$Scratch\classes_patched.dex" "$Scratch\repack_root\classes.dex" -Force

python -c "
import zipfile, os
src_dir = r'$Scratch\repack_root'
out_apk = r'$Scratch\unaligned.apk'
with zipfile.ZipFile(out_apk, 'w', compression=zipfile.ZIP_DEFLATED) as zf:
    for root, dirs, files in os.walk(src_dir):
        for f in files:
            full = os.path.join(root, f)
            rel = os.path.relpath(full, src_dir)
            zf.write(full, rel)
"

Write-Host "=== 6. Zipalign ==="
& "$BuildTools\zipalign.exe" -f -p 4 "$Scratch\unaligned.apk" "$Scratch\aligned.apk"

Write-Host "=== 7. Signing APK ==="
$keystore = "C:\work\PEN\release.keystore"
& "$BuildTools\apksigner.bat" sign --ks $keystore --ks-pass pass:android --key-pass pass:android --out "C:\Work\GNFL_Whiteboard.apk" "$Scratch\aligned.apk"

Write-Host "=== 8. Installing to Electronic Whiteboard ==="
adb connect 192.168.1.3:5555
adb -s 192.168.1.3:5555 install -r -d "C:\Work\GNFL_Whiteboard.apk"

Write-Host "=== Complete! GNFL NOTE deployed successfully. ==="
```

## `scripts/build_ota.ps1` (91 lines)

```powershell
# ==============================================================================
# GNFL NOTE V2.0 - Lightweight GitHub OTA Patch DEX Builder (~100 KB)
# Usage: .\scripts\build_ota.ps1 -PatchVersion 201 -PatchName "2.0.1" -Notes "..."
# ==============================================================================
param(
    [int]$PatchVersion = 201,
    [string]$PatchName = "2.0.1",
    [int]$MinBaseVersionCode = 20900200,
    [string]$Notes = "GNFLNOTE OTA hot-update patch"
)

$ErrorActionPreference = "Stop"

$JdkBin     = "C:\Program Files\Android\Android Studio\jbr"
$AndroidSdk = "C:\Users\Notebook\AppData\Local\Android\Sdk"
$BuildTools = "$AndroidSdk\build-tools\36.0.0"
$AndroidJar = "$AndroidSdk\platforms\android-36.1\android.jar"

$WorkDir    = "C:\Work\GNFLNOTE-V2.0"
$ZxingJar   = "$WorkDir\libs\zxing-core.jar"
$OtaDir     = "$WorkDir\ota"
$OtaBuild   = "$WorkDir\build_out\ota_build"

$env:JAVA_HOME = $JdkBin
$env:PATH = "$JdkBin\bin;$BuildTools;$env:PATH"

if (-not (Test-Path $OtaDir)) { New-Item -ItemType Directory -Force -Path $OtaDir | Out-Null }
if (Test-Path $OtaBuild) { Remove-Item -Recurse -Force $OtaBuild }
New-Item -ItemType Directory -Force -Path "$OtaBuild\classes" | Out-Null
New-Item -ItemType Directory -Force -Path "$OtaBuild\dex" | Out-Null

# Compile ONLY hot-updatable feature classes (exclude UpdateBootstrap.java!)
$srcFiles = @(
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\AdaptiveStrokeSmoother.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\InkShapeRecognizer.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\SmartPenRecognizer.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\SmartPenOverlayView.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\LassoOverlayView.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\ToolbarFitHelper.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\QuickColorBarManager.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\LassoCaptureManager.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\PdfCacheManager.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\PdfRecentSubmenu.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\PdfLinkQrManager.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\OtaManualUpdater.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\DietManager.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\SmartPenManager.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\PdfPicker.java",
    "$WorkDir\src\kr\hs\gnflhs\whiteboard\UpdateBootstrap.java"
)

Write-Host "[1/3] Compiling OTA hot-update Java sources (v$PatchName / code=$PatchVersion)..."
& "$JdkBin\bin\javac.exe" -encoding UTF-8 -cp "$AndroidJar;$ZxingJar" -d "$OtaBuild\classes" $srcFiles
if ($LASTEXITCODE -ne 0) { throw "OTA javac compilation failed" }

# UpdateBootstrap은 Base APK 전용 부트스트래퍼이므로 OTA DEX에서 제외
Get-ChildItem -Path "$OtaBuild\classes\kr\hs\gnflhs\whiteboard" -Filter "UpdateBootstrap*.class" | Remove-Item -Force

Write-Host "[2/3] Packaging standalone gnfl_patch.dex..."
$otaJar = "$OtaBuild\ota_classes.jar"
& "$JdkBin\bin\jar.exe" cf $otaJar -C "$OtaBuild\classes" .
if ($LASTEXITCODE -ne 0) { throw "OTA jar packaging failed" }
& "$BuildTools\d8.bat" --min-api 26 --output "$OtaBuild\dex" $otaJar
if ($LASTEXITCODE -ne 0) { throw "OTA d8 failed" }

$dexOut = "$OtaDir\gnfl_patch.dex"
Copy-Item "$OtaBuild\dex\classes.dex" $dexOut -Force

$hash = (Get-FileHash -Path $dexOut -Algorithm SHA256).Hash.ToLower()
$size = (Get-Item $dexOut).Length
$buildDate = Get-Date -Format "yyyy-MM-dd HH:mm"

Write-Host "[3/3] Generating ota/version.json (size=$size bytes, date=$buildDate, sha256=$hash)..."
$meta = [ordered]@{
    patchVersion       = $PatchVersion
    patchName          = $PatchName
    buildDate          = $buildDate
    minBaseVersionCode = $MinBaseVersionCode
    dexUrl             = "https://raw.githubusercontent.com/devoursky-dot/gnflnote/main/ota/gnfl_patch.dex"
    sha256             = $hash
    sizeBytes          = $size
    releaseNotes       = $Notes
}
$json = $meta | ConvertTo-Json -Depth 4
[System.IO.File]::WriteAllText("$OtaDir\version.json", $json, (New-Object System.Text.UTF8Encoding($false)))

Write-Host "=========================================================="
Write-Host "[DONE] OTA Patch v$PatchName built!"
Write-Host "  DEX : $dexOut ($size bytes)"
Write-Host "  JSON: $OtaDir\version.json"
Write-Host "=========================================================="
```

## `scripts/pack_apk.py` (30 lines)

```python
import sys
import os
import zipfile

def pack_apk(src_dir, out_apk):
    print(f"[+] Packaging APK from {src_dir} to {out_apk}...")
    if os.path.exists(out_apk):
        os.remove(out_apk)
    with zipfile.ZipFile(out_apk, 'w') as zf:
        for root, dirs, files in os.walk(src_dir):
            for f in files:
                full_path = os.path.join(root, f)
                rel_path = os.path.relpath(full_path, src_dir).replace('\\', '/')
                # In Android APKs, assets, native libraries (.so), resources.arsc, and classes.dex
                # must be STORED (uncompressed) so AssetManager.openFd() and ART mmap work without error.
                if (rel_path.startswith('assets/') or 
                    rel_path.endswith('.so') or 
                    rel_path == 'resources.arsc' or 
                    rel_path == 'classes.dex'):
                    compress_type = zipfile.ZIP_STORED
                else:
                    compress_type = zipfile.ZIP_DEFLATED
                zf.write(full_path, rel_path, compress_type=compress_type)
    print(f"[+] Packaging complete: {os.path.getsize(out_apk)} bytes")

if __name__ == "__main__":
    if len(sys.argv) < 3:
        print("Usage: python pack_apk.py <src_dir> <out_apk>")
        sys.exit(1)
    pack_apk(sys.argv[1], sys.argv[2])
```

## `scripts/patch_dex.py` (157 lines)

```python
#!/usr/bin/env python3
"""
GNFL NOTE V1.1 - Dynamic DEX Bytecode Patcher & Checksum Updater
Patches:
1. PlainWhiteboardActivity.onActivityResult -> PdfPicker.onActivityResult
2. PlainWhiteboardActivity.dispatchTouchEvent -> SmartPenManager.dispatchTouchEvent
3. PopupX BadTokenException bypass
"""

import sys
import zlib
import hashlib
import struct

def read_uleb128(data, off):
    val = 0
    shift = 0
    while True:
        b = data[off]
        off += 1
        val |= (b & 0x7f) << shift
        if (b & 0x80) == 0:
            break
        shift += 7
    return val, off

def patch_dex(dex_path, output_path):
    with open(dex_path, "rb") as f:
        data = bytearray(f.read())

    print(f"[+] Loaded DEX: {dex_path} ({len(data)} bytes)")

    # 1. Parse DEX header
    string_ids_size, string_ids_off, type_ids_size, type_ids_off, proto_ids_size, proto_ids_off, field_ids_size, field_ids_off, method_ids_size, method_ids_off, class_defs_size, class_defs_off = struct.unpack_from('<IIIIIIIIIIII', data, 56)

    strings = []
    for i in range(string_ids_size):
        off = string_ids_off + i * 4
        str_data_off = struct.unpack_from('<I', data, off)[0]
        pos = str_data_off
        while data[pos] & 0x80: pos += 1
        pos += 1
        end = data.find(b'\x00', pos)
        strings.append(data[pos:end].decode('utf-8', errors='replace'))

    types = [strings[struct.unpack_from('<I', data, type_ids_off + i*4)[0]] for i in range(type_ids_size)]
    methods = []
    for i in range(method_ids_size):
        class_idx, proto_idx, name_idx = struct.unpack_from('<HHI', data, method_ids_off + i*8)
        methods.append((types[class_idx], strings[name_idx]))

    # 2. Find hook target method IDs (V2.0: route through UpdateBootstrap for GitHub OTA DEX hot-update!)
    pdf_mid = None
    pen_mid = None
    for i, m in enumerate(methods):
        if m[0] == 'Lkr/hs/gnflhs/whiteboard/UpdateBootstrap;' and m[1] == 'onActivityResult':
            pdf_mid = i
        elif m[0] == 'Lkr/hs/gnflhs/whiteboard/UpdateBootstrap;' and m[1] == 'dispatchTouchEvent':
            pen_mid = i

    if pdf_mid is None:
        raise RuntimeError("UpdateBootstrap.onActivityResult method not found in DEX!")
    if pen_mid is None:
        raise RuntimeError("UpdateBootstrap.dispatchTouchEvent method not found in DEX!")

    print(f"[+] Hook Method IDs: UpdateBootstrap.onActivityResult=0x{pdf_mid:04x}, UpdateBootstrap.dispatchTouchEvent=0x{pen_mid:04x}")

    # 3. Locate PlainWhiteboardActivity methods
    pwa_on_activity_result_off = None
    pwa_dispatch_touch_off = None

    for i in range(class_defs_size):
        class_idx = struct.unpack_from('<I', data, class_defs_off + i*32)[0]
        if types[class_idx] == 'Lcom/seewo/easinote/PlainWhiteboardActivity;':
            class_data_off = struct.unpack_from('<I', data, class_defs_off + i*32 + 24)[0]
            pos = class_data_off
            sfs, pos = read_uleb128(data, pos); ifs, pos = read_uleb128(data, pos)
            dms, pos = read_uleb128(data, pos); vms, pos = read_uleb128(data, pos)
            for _ in range(sfs): _, pos = read_uleb128(data, pos); _, pos = read_uleb128(data, pos)
            for _ in range(ifs): _, pos = read_uleb128(data, pos); _, pos = read_uleb128(data, pos)
            m_idx = 0
            for _ in range(dms):
                diff, pos = read_uleb128(data, pos); m_idx += diff
                _, pos = read_uleb128(data, pos); code_off, pos = read_uleb128(data, pos)
            m_idx = 0
            for _ in range(vms):
                diff, pos = read_uleb128(data, pos); m_idx += diff
                _, pos = read_uleb128(data, pos); code_off, pos = read_uleb128(data, pos)
                m_name = methods[m_idx][1]
                if m_name == 'onActivityResult':
                    pwa_on_activity_result_off = code_off + 16
                elif m_name == 'dispatchTouchEvent':
                    pwa_dispatch_touch_off = code_off + 16

    if pwa_on_activity_result_off is None:
        raise RuntimeError("PlainWhiteboardActivity.onActivityResult not found!")
    if pwa_dispatch_touch_off is None:
        raise RuntimeError("PlainWhiteboardActivity.dispatchTouchEvent not found!")

    # 4. Patch PlainWhiteboardActivity.onActivityResult
    old_res = bytes(data[pwa_on_activity_result_off:pwa_on_activity_result_off+6])
    new_res = bytes([0x71, 0x40, pdf_mid & 0xff, (pdf_mid >> 8) & 0xff, 0x10, 0x32])
    data[pwa_on_activity_result_off:pwa_on_activity_result_off+6] = new_res
    print(f"[+] Patched onActivityResult at 0x{pwa_on_activity_result_off:x}: {old_res.hex()} -> {new_res.hex()}")

    # 5. Patch PlainWhiteboardActivity.dispatchTouchEvent
    old_touch = bytes(data[pwa_dispatch_touch_off:pwa_dispatch_touch_off+6])
    new_touch = bytes([0x71, 0x20, pen_mid & 0xff, (pen_mid >> 8) & 0xff, 0x10, 0x00])
    data[pwa_dispatch_touch_off:pwa_dispatch_touch_off+6] = new_touch
    print(f"[+] Patched dispatchTouchEvent at 0x{pwa_dispatch_touch_off:x}: {old_touch.hex()} -> {new_touch.hex()}")

    # 6. Patch PopupX BadToken bypass
    pat = bytes.fromhex('1302170034200600')
    idx = data.find(pat)
    if idx != -1:
        data[idx+8:idx+14] = bytes([0x00]*6)
        print(f"[+] Patched PopupX at 0x{idx+8:x} -> 6 NOPs")

    # 6b. Patch Max Zoom Scale 300% (3.0f = 0x4040) -> 500% (5.0f = 0x40a0)
    # Target 1: com.seewo.easinote.p4.c.m.h() (Page getScale clamp 0.3f ~ 3.0f)
    pat_m_h = bytes.fromhex('150040402d0201003d0204001501404014009a99993e')
    idx_m_h = data.find(pat_m_h)
    if idx_m_h != -1:
        data[idx_m_h+2:idx_m_h+4] = bytes.fromhex('a040')
        data[idx_m_h+14:idx_m_h+16] = bytes.fromhex('a040')
        print(f"[+] Patched Max Zoom 300% -> 500% in p4.c.m.h() at 0x{idx_m_h:x}")
    else:
        print("[!] Warning: p4.c.m.h() zoom clamp pattern not found")

    # Target 2: com.seewo.easinote.p4.d.d0.c2.j() (Pinch/Roam zoom clamp 0.3f ~ 3.0f)
    pat_c2_j = bytes.fromhex('150840402d0901083a090400')
    idx_c2_j = data.find(pat_c2_j)
    if idx_c2_j != -1:
        data[idx_c2_j+2:idx_c2_j+4] = bytes.fromhex('a040')
        print(f"[+] Patched Max Zoom 300% -> 500% in p4.d.d0.c2.j() at 0x{idx_c2_j:x}")
    else:
        print("[!] Warning: p4.d.d0.c2.j() zoom clamp pattern not found")

    # 7. Recalculate SHA-1 Checksum
    sha1 = hashlib.sha1(data[32:]).digest()
    data[12:32] = sha1
    print(f"[+] Updated SHA-1: {sha1.hex()}")

    # 8. Recalculate Adler32 Checksum
    adler = zlib.adler32(data[12:]) & 0xffffffff
    data[8:12] = adler.to_bytes(4, 'little')
    print(f"[+] Updated Adler32: 0x{adler:08x}")

    with open(output_path, "wb") as f:
        f.write(data)
    print(f"[+] Successfully wrote patched DEX to {output_path}")

if __name__ == "__main__":
    if len(sys.argv) < 3:
        print("Usage: python patch_dex.py <input_dex> <output_dex>")
        sys.exit(1)
    patch_dex(sys.argv[1], sys.argv[2])
```

## `scripts/patch_version.py` (146 lines)

```python
#!/usr/bin/env python3
"""
GNFL NOTE - Binary AndroidManifest.xml (AXML) Version Patcher
Idempotently updates android:versionCode (int) and android:versionName (string)
in a compiled binary AndroidManifest.xml without needing apktool.
"""
import struct
import sys

RES_XML_TYPE = 0x0003
RES_STRING_POOL_TYPE = 0x0001
RES_XML_RESOURCE_MAP_TYPE = 0x0180
RES_XML_START_ELEMENT_TYPE = 0x0102

ATTR_VERSION_CODE = 0x0101021B
ATTR_VERSION_NAME = 0x0101021C
TYPE_STRING = 0x03
TYPE_INT_DEC = 0x10


def read_utf16_string(buf, offset):
    length, = struct.unpack_from('<H', buf, offset)
    pos = offset + 2
    if length & 0x8000:
        low, = struct.unpack_from('<H', buf, pos)
        length = ((length & 0x7FFF) << 16) | low
        pos += 2
    raw = buf[pos:pos + length * 2]
    return raw.decode('utf-16le')


def encode_utf16_string(s):
    raw = s.encode('utf-16le')
    n = len(raw) // 2
    if n > 0x7FFF:
        hdr = struct.pack('<HH', 0x8000 | (n >> 16), n & 0xFFFF)
    else:
        hdr = struct.pack('<H', n)
    return hdr + raw + b'\x00\x00'


def patch_manifest(path, new_version_code, new_version_name):
    data = bytearray(open(path, 'rb').read())
    hdr_type, hdr_size, file_size = struct.unpack_from('<HHI', data, 0)
    if hdr_type != RES_XML_TYPE:
        raise ValueError(f'Not a binary AXML file (type=0x{hdr_type:x})')

    # 1. Locate StringPool, ResourceMap, and first StartElement (<manifest>)
    pos = hdr_size
    sp_offset = None
    sp_size = 0
    res_map = []
    version_code_data_offset = None
    version_name_str_idx = None
    old_version_code = None

    while pos < len(data):
        c_type, c_hdr, c_size = struct.unpack_from('<HHI', data, pos)
        if c_size < 8:
            break
        if c_type == RES_STRING_POOL_TYPE:
            sp_offset = pos
            sp_size = c_size
        elif c_type == RES_XML_RESOURCE_MAP_TYPE:
            count = (c_size - c_hdr) // 4
            res_map = list(struct.unpack_from(f'<{count}I', data, pos + c_hdr))
        elif c_type == RES_XML_START_ELEMENT_TYPE:
            # ResXMLTree_attrExt starts at pos + c_hdr
            # ns(4), name(4), attrStart(2), attrSize(2), attrCount(2), idIdx(2), classIdx(2), styleIdx(2)
            attr_start, attr_size, attr_count = struct.unpack_from('<HHH', data, pos + c_hdr + 8)
            attr_base = pos + c_hdr + attr_start
            for i in range(attr_count):
                a_off = attr_base + i * attr_size
                # ns(4), name(4), rawValue(4), typedValue: size(2), res0(1), dataType(1), data(4)
                a_ns, a_name, a_raw, tv_size, tv_res0, tv_type, tv_data = struct.unpack_from('<IIIHBBI', data, a_off)
                res_id = res_map[a_name] if a_name < len(res_map) else 0
                if res_id == ATTR_VERSION_CODE:
                    old_version_code = tv_data
                    version_code_data_offset = a_off + 16
                elif res_id == ATTR_VERSION_NAME:
                    version_name_str_idx = tv_data if tv_type == TYPE_STRING else a_raw
            break  # Only inspect root <manifest>
        pos += c_size

    if sp_offset is None or version_code_data_offset is None or version_name_str_idx is None:
        raise RuntimeError('Could not locate versionCode/versionName in AndroidManifest.xml')

    # 2. Patch versionCode in-place (4-byte little-endian int)
    struct.pack_into('<I', data, version_code_data_offset, int(new_version_code))

    # 3. Rebuild UTF-16LE StringPool with updated versionName
    _, sp_hdr, _, str_cnt, style_cnt, flags, str_start, style_start = struct.unpack_from('<HHIIIIII', data, sp_offset)
    if flags & 0x100:
        raise RuntimeError('UTF-8 StringPool not supported by this patcher')
    if style_cnt != 0:
        raise RuntimeError('Styled StringPool not supported by this patcher')

    offsets_base = sp_offset + sp_hdr
    str_offsets = list(struct.unpack_from(f'<{str_cnt}I', data, offsets_base))
    strings_base = sp_offset + str_start

    strings = [read_utf16_string(data, strings_base + off) for off in str_offsets]
    old_version_name = strings[version_name_str_idx]
    strings[version_name_str_idx] = str(new_version_name)

    new_offsets = []
    str_blob = bytearray()
    for s in strings:
        new_offsets.append(len(str_blob))
        str_blob.extend(encode_utf16_string(s))

    # Pad string pool chunk to 4-byte boundary
    while (str_start + len(str_blob)) % 4 != 0:
        str_blob.append(0)

    new_sp_size = str_start + len(str_blob)
    new_sp_chunk = bytearray()
    new_sp_chunk.extend(struct.pack('<HHIIIIII',
                                    RES_STRING_POOL_TYPE, sp_hdr, new_sp_size,
                                    str_cnt, 0, flags, str_start, 0))
    for off in new_offsets:
        new_sp_chunk.extend(struct.pack('<I', off))
    # Any gap between offset table and str_start (usually 0)
    if len(new_sp_chunk) < str_start:
        new_sp_chunk.extend(b'\x00' * (str_start - len(new_sp_chunk)))
    new_sp_chunk.extend(str_blob)

    # 4. Splice new StringPool into manifest and update total AXML file size
    after_sp = data[sp_offset + sp_size:]
    out = bytearray(data[:sp_offset])
    out.extend(new_sp_chunk)
    out.extend(after_sp)
    struct.pack_into('<I', out, 4, len(out))

    with open(path, 'wb') as f:
        f.write(out)

    print(f'[+] Patched AndroidManifest.xml: versionCode {old_version_code} -> {new_version_code}, '
          f'versionName "{old_version_name}" -> "{new_version_name}"')


if __name__ == '__main__':
    if len(sys.argv) != 4:
        print('Usage: patch_version.py <AndroidManifest.xml> <versionCode> <versionName>')
        sys.exit(1)
    patch_manifest(sys.argv[1], int(sys.argv[2]), sys.argv[3])
```

## `src/com/seewo/easinote/accelerator/base/CvtRenderNativeInterface.java` (61 lines)

```java
package com.seewo.easinote.accelerator.base;

import android.graphics.Bitmap;
import android.graphics.Rect;
import java.util.List;

public class CvtRenderNativeInterface {
    private static boolean loaded = false;

    static {
        try {
            System.loadLibrary("accelerator_base");
            loaded = true;
            android.util.Log.i("CvtRender", "Successfully loaded accelerator_base!");
        } catch (Throwable t) {
            android.util.Log.e("CvtRender", "Failed to load accelerator_base", t);
        }
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public static native void clean(Rect rect);
    public static native void destroy(int i);
    public static native void enableHalfScreenMode(boolean z);
    public static native boolean enableRender(boolean z);
    public static native void finishRender();
    public static native boolean init(String str, boolean z, boolean z2, int i, int i2, int i3, String str2, int i4);
    public static native void initEraserMode(int i, int i2);
    public static native void lock();
    public static native void prepareToRender();
    public static native void reIndexLayer(int i, int i2);
    public static native boolean recycleLayer(int i);
    public static native boolean removePagerEyeCareLayer();
    public static native void render(int i, Rect rect, boolean z);
    public static native void renderEraser(Rect rect, Rect rect2);
    public static native void setConnectType(int i);
    public static native void setDRMConntectorID(int i);
    public static native void setDRMCrtcID(int i);
    public static native void setEnableTransparentMode(boolean z);
    public static native void setEraserMode(boolean z, int i, int i2);
    public static native void setFBAddr(long j);
    public static native void setForbidRenderLocation(List list);
    public static native boolean setLayer(int i, int i2, int i3, Bitmap bitmap);
    public static native boolean setLayerRenderBounds(int i, Rect rect);
    public static native boolean setPagerEyeCareLayer(Bitmap bitmap, boolean z, int i);
    public static native void setRenderBounds(Rect rect);
    public static native void unlock();

    public static void renderDirect(Rect rect) {
        if (!loaded) return;
        try {
            prepareToRender();
            render(0, rect, true);
            finishRender();
        } catch (Throwable t) {
            // ignore
        }
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/AdaptiveStrokeSmoother.java` (128 lines)

```java
package kr.hs.gnflhs.whiteboard;

/**
 * GNFLHS v2.7.0 — 획 완료 시에만 실행하는 8단계 거리 기반 곡선 보정기.
 *
 * 앱의 빠른펜 및 이동 중 렌더링 경로와 완전히 분리되어 있다.
 * 입력 점들의 간격이 일정하지 않은 전자칠판 터치 센서에 대응하기 위해
 * 점 번호가 아닌 필기 궤적의 화면상 호 길이(px)를 기준으로 평균한다.
 *
 * 1단계: 원본 유지. 2단계: 종전 v2.6.0 4단계와 유사한 약한 정리.
 * 5~8단계: 더 넓은 구간의 손떨림을 제거하며, 급한 전환점과 시작/끝은 보호.
 */
public final class AdaptiveStrokeSmoother {
    private AdaptiveStrokeSmoother() { }

    // 반경은 모두 화면 픽셀이며 확대/축소 배율과 독립적으로 느껴지게 보정한다.
    // 기존 4단계(3회 1:2:1 이동 평균)를 새 2단계의 기준으로 재배치한다.
    // 3~8단계는 그 위에 점 간격에 둔감한 공간 기반 보정을 추가한다.
    private static final float[] RADII = {0f, 0f, 0f, 9f, 15f, 24f, 36f, 52f, 74f};
    private static final float[] BLEND = {0f, 0f, 0f, .80f, .88f, .94f, 1f, 1f, 1f};

    public static float[] smooth(float[] raw, int count, float zoom, int level) {
        if (raw == null || count <= 0) return new float[0];
        int n = Math.min(count, raw.length / 2);
        float[] input = new float[n * 2];
        System.arraycopy(raw, 0, input, 0, n * 2);
        if (n < 3 || level <= 1) return input;
        int strength = Math.max(1, Math.min(8, level));
        float scale = Float.isNaN(zoom) || Float.isInfinite(zoom) || zoom < .01f ? 1f : zoom;

        // v2.6.0의 가장 강한 보정 필터를 똑같이 3회 수행한다.
        // 이로써 새 2단계는 기존 최고 4단계와 비교 가능한 기준이 된다.
        float[] baseline = input;
        for (int pass=0;pass<3;pass++) {
            float[] next = baseline.clone();
            for (int i=1;i<n-1;i++) {
                int k=i*2;
                next[k] = (baseline[k-2]+2f*baseline[k]+baseline[k+2])*.25f;
                next[k+1] = (baseline[k-1]+2f*baseline[k+1]+baseline[k+3])*.25f;
            }
            baseline = next;
        }
        if (strength == 2) return baseline;

        // 전체 호 길이는 이미 잔떨림이 줄어든 좌표로 측정한다.
        float[] arc = new float[n];
        for (int i = 1; i < n; i++) {
            float dx = (baseline[2*i] - baseline[2*i-2]) * scale;
            float dy = (baseline[2*i+1] - baseline[2*i-1]) * scale;
            arc[i] = arc[i-1] + (float) Math.hypot(dx,dy);
        }
        float whole = arc[n-1];
        if (whole <= 2f) return baseline;
        // 작은 글씨 한 획이 지나치게 일직선으로 변하지 않도록 획 길이에 따라 제한.
        float radius = Math.min(RADII[strength], Math.max(3f, whole * .17f));
        if (radius < 2f) return baseline;

        float[] current = baseline;
        int passes = strength >= 6 ? 2 : 1;
        for (int pass = 0; pass < passes; pass++) {
            float[] next = new float[n*2];
            next[0] = input[0];
            next[1] = input[1];
            next[2*n-2] = input[2*n-2];
            next[2*n-1] = input[2*n-1];
            int left = 0, right = 0;
            for (int i = 1; i < n-1; i++) {
                while (left < i && arc[i] - arc[left] > radius) left++;
                if (right < i) right = i;
                while (right+1 < n && arc[right+1] - arc[i] <= radius) right++;

                // 5~8단계: 국소 2차 다항식 회귀로 곡률(극대/극소)을 보존하며 강하게 필터링.
                // 3~4단계: 가벼운 거리 가중 평균.
                double m0=0,m1=0,m2=0,m3=0,m4=0;
                double x0=0,x1=0,x2=0,y0=0,y1=0,y2=0;
                for (int j=left; j<=right; j++) {
                    double u = (arc[j]-arc[i]) / radius;
                    double w = 1.0-u*u;
                    if (w <= 0) continue;
                    double u2=u*u;
                    m0+=w; m1+=u*w; m2+=u2*w; m3+=u2*u*w; m4+=u2*u2*w;
                    x0+=current[2*j]*w; x1+=current[2*j]*u*w; x2+=current[2*j]*u2*w;
                    y0+=current[2*j+1]*w; y1+=current[2*j+1]*u*w;
                    y2+=current[2*j+1]*u2*w;
                }
                float fx = m0 > 0 ? (float)(x0/m0) : current[2*i];
                float fy = m0 > 0 ? (float)(y0/m0) : current[2*i+1];
                if (strength >= 5) {
                    double det = m0*(m2*m4-m3*m3) - m1*(m1*m4-m2*m3)
                               + m2*(m1*m3-m2*m2);
                    if (Math.abs(det)>1.e-7) {
                        double q0=m2*m4-m3*m3;
                        double q1=m2*m3-m1*m4;
                        double q2=m1*m3-m2*m2;
                        fx=(float)((x0*q0+x1*q1+x2*q2)/det);
                        fy=(float)((y0*q0+y1*q1+y2*q2)/det);
                    }
                }
                float mix = BLEND[strength];
                // 뚜렷한 방향 전환은 도형의 의미를 가진 꼭짓점일 수 있다.
                // 국소 잡음을 꼭짓점으로 오인하지 않도록 약 15~25 화면px 먼 두 점으로 판정.
                if (strength >= 4) mix *= cornerPreservation(baseline, arc, n, i, scale, radius);
                next[2*i] = current[2*i] + (fx-current[2*i])*mix;
                next[2*i+1] = current[2*i+1] + (fy-current[2*i+1])*mix;
            }
            current = next;
        }
        return current;
    }

    /** 급하게 꺾이는 지점에서는 0.5~1배의 혼합률로 원본 형태를 더 보존한다. */
    private static float cornerPreservation(float[] raw, float[] arc, int n,
                                            int i, float scale, float radius) {
        float reach = Math.max(14f, Math.min(28f, radius));
        int before = i, after = i;
        while (before > 0 && arc[i] - arc[before] < reach) before--;
        while (after < n-1 && arc[after] - arc[i] < reach) after++;
        if (before == i || after == i) return 1f;
        float ax = raw[2*i] - raw[2*before], ay = raw[2*i+1] - raw[2*before+1];
        float bx = raw[2*after] - raw[2*i], by = raw[2*after+1] - raw[2*i+1];
        float m1 = (float)Math.hypot(ax,ay), m2 = (float)Math.hypot(bx,by);
        if (m1 * scale < 5f || m2 * scale < 5f) return 1f;
        float cosine = (ax*bx + ay*by)/(m1*m2);
        if (cosine < .2f) return .48f;  // 78도 이상 급회전
        if (cosine < .57f) return .72f; // 55도 이상 굽음
        return 1f;
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/CloudRelayManager.java` (10 lines)

```java
package kr.hs.gnflhs.whiteboard;
// Removed
public class CloudRelayManager {
    public CloudRelayManager(Object a) {}
    public void start() {}
    public void stop() {}
    public String getFormattedCode() { return ""; }
    public void pushScreenFrame() {}
    public void reportShellOutput(String a, String b) {}
}
```

## `src/kr/hs/gnflhs/whiteboard/DietManager.java` (1297 lines)

```java
package kr.hs.gnflhs.whiteboard;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * GNFL NOTE V1.2 - 다이어트 버전 기능 정리 관리자
 * 
 * 실기기 전수 테스트에서 크래시하거나 동작하지 않는 기능들을 UI에서 깔끔하게 제거(GONE)합니다:
 * 1. 하단 툴바 '공유' (explore_edu_toolbar_share) -> 클릭 시 즉시 크래시
 * 2. 메뉴 '클라우드 저장공간' (explore_edu_menu_cloud) -> 클릭 시 무반응(먹통)
 * 3. 메뉴 '이메일 전송' (explore_edu_menu_send_email) -> 클릭 시 무반응(먹통)
 * 4. 더 보기 '마인드 매핑' (explore_edu_toolbar_mind) -> 외부 언어팩 다운로드 필요(미동작)
 * 5. 파일 탐색기 '공유 클라우드' -> 외부 클라우드 계정 필요
 */
public class DietManager {
    private static final String TAG = "DietManager";
    private static final Handler sHandler = new Handler(Looper.getMainLooper());

    // 크래시하거나 동작하지 않는 항목 (메인 툴바·팝업 모두에서 완전 제거)
    private static final String[] REMOVED_IDS = new String[] {
            "explore_edu_toolbar_share",
            "explore_edu_toolbar_mind",
            "explore_edu_toolbar_pair_mode",
            "explore_edu_toolbar_exit",
            "recognize_text"
    };

    // 정상 동작하는 보조 도구: 메인 하단 툴바에서는 숨겨 깔끔하게 유지하고, '더 보기(...)' 팝업 안에서는 그대로 표시!
    private static final String[] MAIN_TOOLBAR_ONLY_HIDDEN_IDS = new String[] {
            "explore_edu_toolbar_ruler",
            "explore_edu_toolbar_form",
            "explore_edu_toolbar_note",
            "explore_edu_toolbar_grid"
    };

    private static final String[] REMOVED_TEXTS = new String[] {
            "공유",
            "마인드 매핑",
            "공유 클라우드",
            "페어링 모드",
            "페어링모드"
    };

    // 숨김 메뉴(메인 메뉴 팝업)에서만 임시로 UI를 숨기는 항목 (기능 보존, 다이얼로그 버튼은 건드리지 않음)
    // 참고: "저장" 행은 '업데이트 확인' 메뉴로 재활용합니다!
    private static final String[] HIDDEN_MAIN_MENU_TEXTS = new String[] {
            "새로 만들기",
            "새로만들기",
            "열기",
            "다른 이름으로 저장",
            "다른이름으로저장",
            "내보내기"
    };

    private static java.lang.ref.WeakReference<View> sLayoutWatchedDecor;

    /**
     * 메인 액티비티 및 떠 있는 모든 팝업 윈도우에서 불량/불필요 기능을 즉시 숨깁니다.
     */
    public static void applyDiet(final Activity activity) {
        if (activity == null) return;
        try {
            final View decor = activity.getWindow().getDecorView();
            pruneViewTree(activity, decor);
            pruneAllPopupWindows(activity);
            ensureShapeButtonVisibleIfWide(activity, decor);

            if (decor != null && (sLayoutWatchedDecor == null || sLayoutWatchedDecor.get() != decor)) {
                sLayoutWatchedDecor = new java.lang.ref.WeakReference<View>(decor);
                decor.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                    private int lastW = -1;
                    @Override
                    public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                        int w = r - l;
                        if (w != lastW) {
                            lastW = w;
                            sHandler.postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    ensureShapeButtonVisibleIfWide(activity, decor);
                                }
                            }, 80);
                        }
                    }
                });
            }
        } catch (Throwable t) {
            Log.w(TAG, "Error in applyDiet", t);
        }
    }

    /**
     * 전체화면(충분한 가로 여유 공간)에서는 순정 툴바가 7색 퀵 팔레트 때문에
     * '도형' 버튼을 '더 보기(...)' 안으로 접어 숨기지 않도록 메인 툴바에 항상 표시합니다.
     * (자유창처럼 실제로 화면이 좁을 때는 순정 '더 보기' 동작을 그대로 유지!)
     */
    private static void ensureShapeButtonVisibleIfWide(Activity activity, View decor) {
        if (activity == null || decor == null) return;
        try {
            int w = decor.getWidth();
            float density = activity.getResources().getDisplayMetrics().density;
            float widthDp = (density > 0f) ? (w / density) : w;
            if (widthDp >= 960f) {
                View shapeBtn = ToolbarFitHelper.findViewByIdName(activity, "explore_edu_toolbar_shape");
                if (shapeBtn != null && shapeBtn.getVisibility() != View.VISIBLE) {
                    shapeBtn.setVisibility(View.VISIBLE);
                    if (shapeBtn.getParent() instanceof View) {
                        ((View) shapeBtn.getParent()).requestLayout();
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    /**
     * 팝업(메뉴/더보기/열기 등)이 열릴 타이밍에 맞춰 짧은 지연으로 스캔하여
     * 불량 항목 제거 및 불러오기->PDF 1회 선택 후킹을 적용합니다.
     */
    public static void schedulePopupDiet(final Activity activity) {
        if (activity == null) return;
        sHandler.post(new Runnable() {
            @Override
            public void run() {
                applyDiet(activity);
            }
        });
        sHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                applyDiet(activity);
            }
        }, 40);
        sHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                applyDiet(activity);
            }
        }, 160);
        sHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                applyDiet(activity);
            }
        }, 350);
    }

    private static void pruneAllPopupWindows(Activity activity) {
        try {
            Class<?> wmgCls = Class.forName("android.view.WindowManagerGlobal");
            Method getInst = wmgCls.getMethod("getInstance");
            Object wmg = getInst.invoke(null);
            Field fViews = wmgCls.getDeclaredField("mViews");
            fViews.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<View> views = (List<View>) fViews.get(wmg);
            if (views != null) {
                for (int i = 0; i < views.size(); i++) {
                    View root = views.get(i);
                    if (root != null) {
                        pruneViewTree(activity, root);
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private static void hideViewCompletely(View v) {
        if (v == null) return;
        boolean changed = (v.getVisibility() != View.GONE);
        if (changed) {
            v.setVisibility(View.GONE);
        }
        try {
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp != null) {
                boolean isHorizontalBar = false;
                if (v.getParent() instanceof android.widget.LinearLayout) {
                    isHorizontalBar = (((android.widget.LinearLayout) v.getParent()).getOrientation() == android.widget.LinearLayout.HORIZONTAL);
                }
                if (isHorizontalBar) {
                    if (lp.width != 0) {
                        lp.width = 0;
                        v.setLayoutParams(lp);
                        changed = true;
                    }
                    v.setMinimumWidth(0);
                } else {
                    // AOSP ListView는 lp.height == 0을 UNSPECIFIED(WRAP_CONTENT)로 취급하므로
                    // AbsListView 자식인 경우 정확히 1px(EXACTLY)로 축소하여 빈 여백을 완벽히 제거합니다.
                    int targetH = (v.getParent() instanceof android.widget.AbsListView) ? 1 : 0;
                    if (lp.height != targetH) {
                        lp.height = targetH;
                        v.setLayoutParams(lp);
                        changed = true;
                    }
                    v.setMinimumHeight(0);
                    if (targetH == 1 && v instanceof ViewGroup) {
                        ViewGroup vg = (ViewGroup) v;
                        for (int i = 0; i < vg.getChildCount(); i++) {
                            vg.getChildAt(i).setVisibility(View.GONE);
                        }
                    }
                }
            }
            v.setPadding(0, 0, 0, 0);
            if (changed && v.getParent() instanceof View) {
                View p = (View) v.getParent();
                p.requestLayout();
                if (p.getParent() instanceof View) {
                    ((View) p.getParent()).requestLayout();
                }
            }
        } catch (Throwable ignored) {}
    }

    private static void pruneViewTree(final Activity activity, View root) {
        if (root == null) return;

        // 1. 리소스 ID 매칭 검사
        int id = root.getId();
        if (id != View.NO_ID) {
            try {
                String entryName = root.getResources().getResourceEntryName(id);
                // 불러오기 -> PDF 버튼: 2번 선택하지 않도록 곧바로 SAF 문서 선택기로 직행!
                if ("import_menu_pdf".equals(entryName)) {
                    if (!"gnfl_diet_pdf".equals(root.getTag())) {
                        root.setTag("gnfl_diet_pdf");
                        root.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                PdfPicker.launchSafPdfPicker(activity);
                            }
                        });
                    }
                    return;
                }
                // 삭제 버튼(더 보기 팝업 포함): PDF/이미지는 보존하고 펜글씨만 삭제!
                if ("explore_edu_toolbar_clean".equals(entryName)) {
                    if (!"gnfl_ink_clean_hooked".equals(root.getTag())) {
                        root.setTag("gnfl_ink_clean_hooked");
                        root.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                ToolbarFitHelper.clearOnlyPenStrokes(activity);
                            }
                        });
                    }
                    return;
                }
                // 도형 버튼이 메인 툴바에 이미 표시 중이면, '더 보기' 팝업 안의 중복 '도형' 항목은 숨김!
                if ("explore_edu_toolbar_shape".equals(entryName)
                        && root.getRootView() != activity.getWindow().getDecorView()) {
                    View mainShapeBtn = ToolbarFitHelper.findViewByIdName(activity, "explore_edu_toolbar_shape");
                    if (mainShapeBtn != null && mainShapeBtn != root && mainShapeBtn.getVisibility() == View.VISIBLE) {
                        hideViewCompletely(findRowContainer(root));
                        return;
                    }
                }
                // 펜 팝업(pen_radio_group): 4번째 버튼(smart)을 순정 형광펜 아이콘 + 반투명 형광펜 모드로 교체!
                if ("pen_radio_group".equals(entryName) && root instanceof ViewGroup) {
                    configurePenPopupHighlighter(activity, (ViewGroup) root);
                    return;
                }
                // 도형 팝업(explore_edu_shape_window 좌측 2D/3D RadioGroup 0x7f0801ee):
                // 펜 팝업과 동일한 스타일의 도형 선 두께 슬라이더(SeekBar + 원형 미리보기) 주입!
                if (id == 0x7f0801ee && root.getParent() instanceof android.widget.RelativeLayout) {
                    configureShapePopupWidthSlider(activity, (android.widget.RelativeLayout) root.getParent(), id);
                }
                for (String target : REMOVED_IDS) {
                    if (target.equals(entryName)) {
                        hideViewCompletely(root);
                        return;
                    }
                }
                // 자/시트/메모/그리드 등 보조 도구는 메인 툴바에서만 숨기고, '더 보기' 팝업에서는 그대로 유지!
                if (root.getRootView() == activity.getWindow().getDecorView()) {
                    for (String target : MAIN_TOOLBAR_ONLY_HIDDEN_IDS) {
                        if (target.equals(entryName)) {
                            hideViewCompletely(root);
                            return;
                        }
                    }
                }
            } catch (Throwable ignored) {}
        }

        // 2. 텍스트 매칭 검사 (팝업 메뉴 행/버튼)
        if (root instanceof TextView) {
            CharSequence cs = ((TextView) root).getText();
            if (cs != null) {
                String txt = cs.toString().trim();
                // 기존 "불러오기" -> "PDF 불러오기": 클릭 시 옆으로 확장 서브메뉴(새로 불러오기 + 최근 PDF 캐시) 표시!
                if ("불러오기".equals(txt) || "PDF 불러오기".equals(txt)) {
                    ((TextView) root).setText("PDF 불러오기");
                    final View row = findRowContainer(root);
                    View.OnTouchListener pdfSubmenuTouch = new View.OnTouchListener() {
                        @Override
                        public boolean onTouch(View v, android.view.MotionEvent event) {
                            int act = event.getActionMasked();
                            if (act == android.view.MotionEvent.ACTION_UP) {
                                PdfRecentSubmenu.showNextToAnchor(activity, row);
                            }
                            return true; // 순정 서브메뉴로 이벤트가 넘어가지 않도록 완전 소비!
                        }
                    };
                    row.setOnTouchListener(pdfSubmenuTouch);
                    root.setOnTouchListener(pdfSubmenuTouch);
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            PdfRecentSubmenu.showNextToAnchor(activity, row);
                        }
                    });
                    return;
                }

                // 무반응 '클라우드 저장공간' 행은 숨김 ('목록' 버튼은 PDF 로드 시 메뉴 옆 툴바에 직접 표시)
                if ("클라우드 저장공간".equals(txt) || "PDF 페이지 목록".equals(txt)) {
                    hideViewCompletely(findRowContainer(root));
                    return;
                }

                // '더 보기' 팝업 안의 중복 '도형' 항목: 메인 툴바에 '도형'이 이미 보이고 있으면 자동 숨김!
                if ("도형".equals(txt) && root.getRootView() != activity.getWindow().getDecorView()) {
                    View mainShapeBtn = ToolbarFitHelper.findViewByIdName(activity, "explore_edu_toolbar_shape");
                    if (mainShapeBtn != null && mainShapeBtn.getVisibility() == View.VISIBLE) {
                        hideViewCompletely(findRowContainer(root));
                        return;
                    }
                }

                // 기존 '저장' 행을 메인 메뉴에서 '업데이트 확인 (배포일 표시 + 원클릭 자동 재실행)' 메뉴로 재활용!
                if (!(root instanceof android.widget.Button)
                        && ("저장".equals(txt) || txt.startsWith("업데이트"))
                        && isInsideMainMenuPopup(root)) {
                    String verLabel = "업데이트 (" + UpdateBootstrap.getActivePatchName() + ")";
                    ((TextView) root).setText(verLabel);
                    final View row = findRowContainer(root);
                    row.setVisibility(View.VISIBLE);
                    View.OnTouchListener updateTouch = new View.OnTouchListener() {
                        @Override
                        public boolean onTouch(View v, android.view.MotionEvent event) {
                            if (event.getActionMasked() == android.view.MotionEvent.ACTION_UP) {
                                PdfRecentSubmenu.dismissIfShowing();
                                try {
                                    View popupRoot = row.getRootView();
                                    if (popupRoot != null) {
                                        long now = android.os.SystemClock.uptimeMillis();
                                        android.view.MotionEvent ev = android.view.MotionEvent.obtain(
                                                now, now, android.view.MotionEvent.ACTION_OUTSIDE, -10f, -10f, 0);
                                        popupRoot.dispatchTouchEvent(ev);
                                        ev.recycle();
                                    }
                                } catch (Throwable ignored) {}
                                try {
                                    OtaManualUpdater.showManualUpdateDialog(activity);
                                } catch (Throwable t) {
                                    Log.e(TAG, "OtaManualUpdater.showManualUpdateDialog failed", t);
                                }
                            }
                            return true;
                        }
                    };
                    row.setOnTouchListener(updateTouch);
                    root.setOnTouchListener(updateTouch);
                    return;
                }

                // 기존 무반응 '이메일 전송' 행을 '앱 나가기'로 재활용 + 원래 나가기 아이콘(icon_exit)으로 교체
                if ("이메일 전송".equals(txt) || "앱 나가기".equals(txt)) {
                    ((TextView) root).setText("앱 나가기");
                    final View row = findRowContainer(root);
                    row.setVisibility(View.VISIBLE);
                    applyOriginalExitIcon(activity, row, (TextView) root);
                    View.OnTouchListener exitTouch = new View.OnTouchListener() {
                        @Override
                        public boolean onTouch(View v, android.view.MotionEvent event) {
                            if (event.getActionMasked() == android.view.MotionEvent.ACTION_UP) {
                                PdfRecentSubmenu.dismissIfShowing();
                                View exitBtn = ToolbarFitHelper.findViewByIdName(activity, "explore_edu_toolbar_exit");
                                if (exitBtn != null) {
                                    exitBtn.performClick();
                                } else {
                                    activity.finish();
                                }
                            }
                            return true;
                        }
                    };
                    row.setOnTouchListener(exitTouch);
                    root.setOnTouchListener(exitTouch);
                    return;
                }

                for (String targetTxt : REMOVED_TEXTS) {
                    if (targetTxt.equals(txt)) {
                        View targetToHide = findRowContainer(root);
                        hideViewCompletely(targetToHide);
                        return;
                    }
                }

                if (!(root instanceof android.widget.Button)) {
                    for (String menuTxt : HIDDEN_MAIN_MENU_TEXTS) {
                        if (menuTxt.equals(txt) && isInsideMainMenuPopup(root)) {
                            hideViewCompletely(findRowContainer(root));
                            return;
                        }
                    }
                }
            }
        }

        // 3. 자식 뷰 재귀 탐색
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                pruneViewTree(activity, vg.getChildAt(i));
            }
        }
    }

    /**
     * TextView가 메뉴 항목(아이콘+텍스트를 감싸는 LinearLayout/RelativeLayout) 안에 있는 경우
     * 텍스트만 숨기지 않고 해당 메뉴 행 전체를 깔끔하게 숨깁니다.
     */
    private static View findRowContainer(View textView) {
        if (textView.isClickable()) {
            return textView;
        }
        if (textView.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) textView.getParent();
            // 아이콘 + 텍스트 2~3개 자식을 가진 메뉴 행 컨테이너인 경우
            if (parent.isClickable() || parent.getChildCount() <= 3) {
                return parent;
            }
        }
        return textView;
    }

    /**
     * '앱 나가기' 메뉴 행의 아이콘을 원래 툴바의 나가기 아이콘(icon_exit)으로 교체합니다.
     */
    private static void applyOriginalExitIcon(Activity activity, View row, TextView tv) {
        if (activity == null) return;
        try {
            int resId = activity.getResources().getIdentifier("icon_exit", "drawable", "com.seewo.easinote");
            if (resId == 0) {
                resId = activity.getResources().getIdentifier("icon_exit", "drawable", activity.getPackageName());
            }
            if (resId == 0) return;

            android.graphics.drawable.Drawable exitDr = activity.getResources().getDrawable(resId);
            if (exitDr == null) return;
            exitDr = exitDr.mutate();

            // 1. TextView의 좌측 compoundDrawable인 경우 교체
            if (tv != null) {
                android.graphics.drawable.Drawable[] cds = tv.getCompoundDrawables();
                if (cds != null && cds[0] != null) {
                    android.graphics.Rect b = cds[0].getBounds();
                    if (b.width() > 0 && b.height() > 0) {
                        exitDr.setBounds(0, 0, b.width(), b.height());
                    } else {
                        int sz = (int) (22 * activity.getResources().getDisplayMetrics().density);
                        exitDr.setBounds(0, 0, sz, sz);
                    }
                    tv.setCompoundDrawables(exitDr, cds[1], cds[2], cds[3]);
                    return;
                }
            }

            // 2. 행 컨테이너 내부의 ImageView 아이콘 교체
            if (row instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) row;
                for (int i = 0; i < vg.getChildCount(); i++) {
                    View child = vg.getChildAt(i);
                    if (child instanceof android.widget.ImageView) {
                        android.widget.ImageView iv = (android.widget.ImageView) child;
                        iv.setBackground(null);
                        iv.clearColorFilter();
                        iv.setImageDrawable(exitDr);
                        iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
                        return;
                    }
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "applyOriginalExitIcon failed", t);
        }
    }

    /**
     * 이 뷰가 하단 '메뉴' 팝업 내부 항목인지 판별합니다.
     * (나가기 확인 다이얼로그의 '저장' 버튼 등을 잘못 숨기지 않기 위한 안전장치)
     */
    private static boolean isInsideMainMenuPopup(View v) {
        try {
            View cur = v;
            int depth = 0;
            while (cur != null && depth < 6) {
                if (cur instanceof ViewGroup) {
                    if (containsMenuAnchorText((ViewGroup) cur)) {
                        return true;
                    }
                }
                if (cur.getParent() instanceof View) {
                    cur = (View) cur.getParent();
                } else {
                    break;
                }
                depth++;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static boolean containsMenuAnchorText(ViewGroup vg) {
        for (int i = 0; i < vg.getChildCount(); i++) {
            View c = vg.getChildAt(i);
            if (c instanceof TextView) {
                CharSequence cs = ((TextView) c).getText();
                if (cs != null) {
                    String s = cs.toString().trim();
                    if ("PDF 불러오기".equals(s) || "불러오기".equals(s) || "테마".equals(s)
                            || "앱 나가기".equals(s) || "이메일 전송".equals(s) || "클라우드 저장공간".equals(s)) {
                        return true;
                    }
                }
            } else if (c instanceof ViewGroup) {
                if (containsMenuAnchorText((ViewGroup) c)) return true;
            }
        }
        return false;
    }

    private static float sSavedShapeWidth = -1f;

    public static float getSavedShapeWidth() {
        return sSavedShapeWidth;
    }

    /**
     * 현재 페이지의 도형(IShape) 개수를 반환합니다.
     */
    public static int getCurrentPageShapeCount(Activity activity) {
        if (activity == null) return -1;
        try {
            Field fP4a = activity.getClass().getDeclaredField("t");
            fP4a.setAccessible(true);
            Object p4a = fP4a.get(activity);
            if (p4a == null) return -1;
            Object stateHolder = p4a.getClass().getMethod("a").invoke(p4a);
            if (stateHolder == null) return -1;
            Object page = stateHolder.getClass().getMethod("m0").invoke(stateHolder);
            if (page == null) return -1;
            return (Integer) page.getClass().getMethod("size").invoke(page);
        } catch (Throwable ignored) {}
        return -1;
    }

    /**
     * 현재 페이지의 마지막 도형(IShape) 객체를 반환합니다. (스마트 도형 비동기 교체 감지용)
     */
    public static Object getLastPageShape(Activity activity) {
        if (activity == null) return null;
        try {
            Field fP4a = activity.getClass().getDeclaredField("t");
            fP4a.setAccessible(true);
            Object p4a = fP4a.get(activity);
            if (p4a == null) return null;
            Object stateHolder = p4a.getClass().getMethod("a").invoke(p4a);
            if (stateHolder == null) return null;
            Object page = stateHolder.getClass().getMethod("m0").invoke(stateHolder);
            if (page == null) return null;
            int sz = (Integer) page.getClass().getMethod("size").invoke(page);
            if (sz > 0) {
                return page.getClass().getMethod("get", int.class).invoke(page, sz - 1);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    /**
     * 도형 툴로 방금 그려진 모든 2D 도형(IStroke), 3D 입체도형(AbstractPolygon.setStroke),
     * 및 손모양 스마트 도형(비동기 변환)에 슬라이더 선 두께를 즉시 적용합니다.
     */
    public static boolean applySavedWidthToNewShapes(Activity activity, int prevCount, Object prevLastShape) {
        if (activity == null || sSavedShapeWidth <= 0f || prevCount < 0) return false;
        try {
            Field fP4a = activity.getClass().getDeclaredField("t");
            fP4a.setAccessible(true);
            Object p4a = fP4a.get(activity);
            if (p4a == null) return false;
            Object stateHolder = p4a.getClass().getMethod("a").invoke(p4a);
            if (stateHolder == null) return false;
            Object page = stateHolder.getClass().getMethod("m0").invoke(stateHolder);
            if (page == null) return false;

            int curCount = (Integer) page.getClass().getMethod("size").invoke(page);
            if (curCount <= 0) return false;

            Class<?> iStrokeCls = Class.forName("com.seewo.libshapes.interfaces.IStroke");
            Class<?> polyCls = null;
            try { polyCls = Class.forName("com.seewo.libshapes.AbstractPolygon"); } catch (Throwable ignored) {}
            Method mGet = page.getClass().getMethod("get", int.class);
            Method mGetW = iStrokeCls.getMethod("getStrokeWidth");
            Method mSetW = iStrokeCls.getMethod("setStrokeWidth", float.class);
            Method mPolyGetW = (polyCls != null) ? polyCls.getMethod("getStroke") : null;
            Method mPolySetW = (polyCls != null) ? polyCls.getMethod("setStroke", float.class) : null;
            boolean modified = false;

            int startIdx = Math.min(prevCount, curCount - 1);
            if (startIdx < 0) startIdx = 0;
            for (int i = startIdx; i < curCount; i++) {
                Object shape = mGet.invoke(page, i);
                if (shape == null || shape == prevLastShape) continue;
                if (i < prevCount && i != curCount - 1) continue;
                if (iStrokeCls.isInstance(shape)) {
                    float curW = (Float) mGetW.invoke(shape);
                    if (Math.abs(curW - sSavedShapeWidth) > 0.5f) {
                        mSetW.invoke(shape, sSavedShapeWidth);
                        modified = true;
                    }
                } else if (polyCls != null && polyCls.isInstance(shape) && mPolyGetW != null && mPolySetW != null) {
                    // 3D 입체도형(Cube, Cylinder, Cone, Pyramid 등) 및 AbstractPolygon 계열: setStroke(float) 사용!
                    float curW = (Float) mPolyGetW.invoke(shape);
                    if (Math.abs(curW - sSavedShapeWidth) > 0.5f) {
                        mPolySetW.invoke(shape, sSavedShapeWidth);
                        modified = true;
                    }
                }
            }
            if (modified) {
                // stateHolder.m()은 진행 중인 제스처/프리젠터를 리셋하므로 호출하지 않고 R(null, true)로만 깔끔히 리페인트!
                try {
                    stateHolder.getClass().getMethod("R", android.graphics.Rect.class, boolean.class)
                            .invoke(stateHolder, null, true);
                } catch (Throwable ignored) {}
                Log.i(TAG, "Applied shape stroke width=" + sSavedShapeWidth + " (curCount=" + curCount + ")");
                return true;
            }
        } catch (Throwable t) {
            Log.w(TAG, "applySavedWidthToNewShapes failed", t);
        }
        return false;
    }

    /**
     * 도형 팝업(explore_edu_shape_window)의 도형 목록과 색상표 사이에
     * 펜 팝업과 동일한 디자인의 선 두께 슬라이더(SeekBar + 실시간 원형 미리보기)를 추가합니다.
     */
    private static void configureShapePopupWidthSlider(
            final Activity activity,
            final android.widget.RelativeLayout parent,
            final int leftRgId) {
        if (activity == null || parent == null) return;
        try {
            repositionShapePopupAboveButton(activity, parent);
            View existing = parent.findViewWithTag("gnfl_shape_width_bar");
            if (existing != null) {
                if (sSavedShapeWidth > 0f) {
                    applyGeometryWidth(activity, sSavedShapeWidth);
                }
                existing.invalidate();
                return;
            }

            View planeGrid = parent.findViewById(0x7f0801c6);
            View solidGrid = parent.findViewById(0x7f080235);
            View colorGrid = parent.findViewById(0x7f0800a2);
            if (colorGrid == null) return;

            float curW = readGeometryWidth(activity);
            if (sSavedShapeWidth > 0f) {
                curW = sSavedShapeWidth;
                applyGeometryWidth(activity, curW);
            } else {
                if (curW < 2f || curW > 28f) curW = 4f;
                sSavedShapeWidth = curW;
            }

            final float density = activity.getResources().getDisplayMetrics().density;
            int barId = View.generateViewId();

            android.widget.LinearLayout bar = new android.widget.LinearLayout(activity);
            bar.setId(barId);
            bar.setTag("gnfl_shape_width_bar");
            bar.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            bar.setGravity(android.view.Gravity.CENTER_VERTICAL);

            final android.widget.SeekBar sb = new android.widget.SeekBar(activity);
            sb.setMax(26); // 2px ~ 28px (펜 슬라이더와 동일한 26단계)
            int initProg = Math.max(0, Math.min(26, Math.round(curW - 2f)));
            sb.setProgress(initProg);
            int teal = 0xFF00B589;
            if (android.os.Build.VERSION.SDK_INT >= 21) {
                sb.setProgressTintList(android.content.res.ColorStateList.valueOf(teal));
                sb.setThumbTintList(android.content.res.ColorStateList.valueOf(teal));
                sb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFCBD5E1));
            }
            android.widget.LinearLayout.LayoutParams sbLp = new android.widget.LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            bar.addView(sb, sbLp);

            // 우측 실시간 굵기 원형 미리보기 (펜 팝업과 동일한 느낌)
            final View previewDot = new View(activity);
            previewDot.setBackground(new android.graphics.drawable.Drawable() {
                @Override
                public void draw(android.graphics.Canvas canvas) {
                    android.graphics.Rect b = getBounds();
                    float cx = b.exactCenterX();
                    float cy = b.exactCenterY();
                    float w = (sSavedShapeWidth > 0f) ? sSavedShapeWidth : 4f;
                    float ratio = Math.max(0f, Math.min(1f, (w - 2f) / 26f));
                    float r = (3.0f + ratio * 7.5f) * density;
                    int col = readGeometryColor(activity);
                    if ((col & 0xFF000000) == 0) col = 0xFFFFFFFF;

                    android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                    p.setStyle(android.graphics.Paint.Style.FILL);
                    p.setColor(col);
                    canvas.drawCircle(cx, cy, r, p);

                    // 밝은 색(흰색 등)은 흰 팝업 배경에서도 보이도록 연회색 테두리 추가
                    int rC = (col >> 16) & 0xFF;
                    int gC = (col >> 8) & 0xFF;
                    int bC = col & 0xFF;
                    if ((rC * 299 + gC * 587 + bC * 114) / 1000 > 205) {
                        p.setStyle(android.graphics.Paint.Style.STROKE);
                        p.setStrokeWidth(Math.max(1.5f, 1.2f * density));
                        p.setColor(0xFF94A3B8);
                        canvas.drawCircle(cx, cy, r, p);
                    }
                }
                @Override public void setAlpha(int alpha) {}
                @Override public void setColorFilter(android.graphics.ColorFilter cf) {}
                @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
            });
            int dotBox = Math.round(26f * density);
            android.widget.LinearLayout.LayoutParams dotLp = new android.widget.LinearLayout.LayoutParams(dotBox, dotBox);
            dotLp.leftMargin = Math.round(8f * density);
            bar.addView(previewDot, dotLp);

            sb.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(android.widget.SeekBar seekBar, int progress, boolean fromUser) {
                    float newW = 2f + progress;
                    sSavedShapeWidth = newW;
                    applyGeometryWidth(activity, newW);
                    previewDot.invalidate();
                }
                @Override public void onStartTrackingTouch(android.widget.SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(android.widget.SeekBar seekBar) {}
            });

            // 색상표 클릭 시 원형 미리보기 색상도 즉시 동기화
            if (colorGrid instanceof android.widget.GridView) {
                final android.widget.GridView cgv = (android.widget.GridView) colorGrid;
                final android.widget.AdapterView.OnItemClickListener orig = cgv.getOnItemClickListener();
                cgv.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
                    @Override
                    public void onItemClick(android.widget.AdapterView<?> p, View v, int pos, long id) {
                        if (orig != null) {
                            try { orig.onItemClick(p, v, pos, id); } catch (Throwable ignored) {}
                        }
                        sHandler.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                if (sSavedShapeWidth > 0f) applyGeometryWidth(activity, sSavedShapeWidth);
                                previewDot.invalidate();
                            }
                        }, 45);
                    }
                });
            }

            // RelativeLayout에 슬라이더 바 삽입 (도형 그리드 아래, 색상 그리드 위)
            android.widget.RelativeLayout.LayoutParams barLp = new android.widget.RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.round(32f * density));
            barLp.addRule(android.widget.RelativeLayout.RIGHT_OF, leftRgId);
            barLp.addRule(android.widget.RelativeLayout.ALIGN_PARENT_END);
            barLp.addRule(android.widget.RelativeLayout.ABOVE, colorGrid.getId());
            barLp.leftMargin = Math.round(20f * density);
            barLp.rightMargin = Math.round(16f * density);
            barLp.topMargin = Math.round(2f * density);
            barLp.bottomMargin = Math.round(2f * density);
            parent.addView(bar, barLp);

            if (planeGrid != null && planeGrid.getLayoutParams() instanceof android.widget.RelativeLayout.LayoutParams) {
                ((android.widget.RelativeLayout.LayoutParams) planeGrid.getLayoutParams())
                        .addRule(android.widget.RelativeLayout.ABOVE, barId);
            }
            if (solidGrid != null && solidGrid.getLayoutParams() instanceof android.widget.RelativeLayout.LayoutParams) {
                ((android.widget.RelativeLayout.LayoutParams) solidGrid.getLayoutParams())
                        .addRule(android.widget.RelativeLayout.ABOVE, barId);
            }
            if (colorGrid.getLayoutParams() instanceof android.widget.RelativeLayout.LayoutParams) {
                ((android.widget.RelativeLayout.LayoutParams) colorGrid.getLayoutParams()).topMargin = Math.round(4f * density);
            }
            parent.requestLayout();
            repositionShapePopupAboveButton(activity, parent);
        } catch (Throwable t) {
            Log.w(TAG, "configureShapePopupWidthSlider failed", t);
        }
    }

    /**
     * 순정 툴바가 도형 팝업의 기준(anchor)을 '더 보기' 버튼으로 잘못 잡았을 때,
     * 메인 툴바의 '도형' 버튼 바로 위로 팝업 X 좌표를 깔끔하게 정렬합니다.
     */
    private static void repositionShapePopupAboveButton(final Activity activity, final View contentInPopup) {
        if (activity == null || contentInPopup == null) return;
        Runnable alignTask = new Runnable() {
            @Override
            public void run() {
                try {
                    View shapeBtn = ToolbarFitHelper.findViewByIdName(activity, "explore_edu_toolbar_shape");
                    if (shapeBtn == null || shapeBtn.getVisibility() != View.VISIBLE) return;
                    View popupRoot = contentInPopup.getRootView();
                    if (popupRoot == null || popupRoot == activity.getWindow().getDecorView()) return;
                    ViewGroup.LayoutParams rawLp = popupRoot.getLayoutParams();
                    if (!(rawLp instanceof android.view.WindowManager.LayoutParams)) return;
                    android.view.WindowManager.LayoutParams wlp = (android.view.WindowManager.LayoutParams) rawLp;

                    int[] btnLoc = new int[2];
                    shapeBtn.getLocationOnScreen(btnLoc);
                    int btnCenterX = btnLoc[0] + shapeBtn.getWidth() / 2;
                    int popW = popupRoot.getWidth();
                    if (popW <= 0) popW = contentInPopup.getWidth();
                    if (popW <= 0) return;

                    int screenW = activity.getResources().getDisplayMetrics().widthPixels;
                    int margin = Math.round(12f * activity.getResources().getDisplayMetrics().density);
                    int targetX = btnCenterX - popW / 2;
                    if (targetX < margin) targetX = margin;
                    if (targetX + popW > screenW - margin) targetX = screenW - margin - popW;

                    if (Math.abs(wlp.x - targetX) > 16) {
                        wlp.x = targetX;
                        activity.getWindowManager().updateViewLayout(popupRoot, wlp);
                    }
                } catch (Throwable ignored) {}
            }
        };
        contentInPopup.post(alignTask);
        sHandler.postDelayed(alignTask, 35);
    }

    private static float readGeometryWidth(Activity activity) {
        try {
            Field fTb = activity.getClass().getDeclaredField("e");
            fTb.setAccessible(true);
            Object tb = fTb.get(activity);
            if (tb != null) {
                Object geom = tb.getClass().getMethod("getGeometry").invoke(tb);
                if (geom != null) {
                    return (Float) geom.getClass().getMethod("getWidth").invoke(geom);
                }
            }
        } catch (Throwable ignored) {}
        return 4f;
    }

    private static int readGeometryColor(Activity activity) {
        try {
            Field fTb = activity.getClass().getDeclaredField("e");
            fTb.setAccessible(true);
            Object tb = fTb.get(activity);
            if (tb != null) {
                Object geom = tb.getClass().getMethod("getGeometry").invoke(tb);
                if (geom != null) {
                    return (Integer) geom.getClass().getMethod("getColor").invoke(geom);
                }
            }
        } catch (Throwable ignored) {}
        return 0xFFFFFFFF;
    }

    private static void applyGeometryWidth(Activity activity, float width) {
        try {
            Field fTb = activity.getClass().getDeclaredField("e");
            fTb.setAccessible(true);
            Object tb = fTb.get(activity);
            if (tb != null) {
                // ToolbarView.f (m4 ShapeWindow)의 실제 가변 필드 m4.u (Geometry)에 직접 기록!
                boolean setOnField = false;
                try {
                    Field fShapeWin = tb.getClass().getDeclaredField("f");
                    fShapeWin.setAccessible(true);
                    Object shapeWin = fShapeWin.get(tb);
                    if (shapeWin != null) {
                        Field fGeom = shapeWin.getClass().getDeclaredField("u");
                        fGeom.setAccessible(true);
                        Object geom = fGeom.get(shapeWin);
                        if (geom != null) {
                            geom.getClass().getMethod("setWidth", float.class).invoke(geom, width);
                            setOnField = true;
                        }
                    }
                } catch (Throwable ignored) {}
                if (!setOnField) {
                    Object geom = tb.getClass().getMethod("getGeometry").invoke(tb);
                    if (geom != null) {
                        geom.getClass().getMethod("setWidth", float.class).invoke(geom, width);
                    }
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "applyGeometryWidth failed", t);
        }
    }

    private static int sSavedNormalPenProgress = -1;

    /**
     * 펜 팝업의 4번째 버튼(smart)을 순정 형광펜 아이콘(explore_edu_pen_highlight)과
     * 반투명 형광펜 모드로 교체하고, 1~3번 펜 선택 시 자동으로 일반 불투명 모드로 복귀합니다.
     */
    private static void configurePenPopupHighlighter(final Activity activity, final ViewGroup rg) {
        if (activity == null || rg == null) return;
        try {
            View pencilBtn = null;
            View smartBtn = null;
            for (int i = 0; i < rg.getChildCount(); i++) {
                View c = rg.getChildAt(i);
                String cname = "";
                if (c.getId() != View.NO_ID) {
                    try { cname = c.getResources().getResourceEntryName(c.getId()); } catch (Throwable ignored) {}
                }
                if ("pencil".equals(cname)) pencilBtn = c;
                else if ("smart".equals(cname)) smartBtn = c;
                else if ("recognize_text".equals(cname)) hideViewCompletely(c);
            }
            if (smartBtn == null) return;

            final View fSmart = smartBtn;
            final android.widget.RadioGroup fRg = (rg instanceof android.widget.RadioGroup)
                    ? (android.widget.RadioGroup) rg : null;
            final View popupRoot = rg.getRootView();
            final android.widget.SeekBar fSb = (popupRoot != null) ? findFirstSeekBar(popupRoot) : null;

            final int activeTab = detectActivePenTab(popupRoot);
            QuickColorBarManager.getInstance().setActivePopupTab(activeTab);
            syncPenPopupVisualsForTab(activity, activeTab, fRg, fSmart, fSb);
            sHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    int tab = detectActivePenTab(popupRoot);
                    QuickColorBarManager.getInstance().setActivePopupTab(tab);
                    syncPenPopupVisualsForTab(activity, tab, fRg, fSmart, fSb);
                }
            }, 45);

            // 좌측 가는펜/굵은펜 탭(pen_one/pen_two/finger), 크기 슬라이더(SeekBar), 색상표(GridView) 연동
            if (popupRoot instanceof ViewGroup) {
                hookDualPenTabs(activity, (ViewGroup) popupRoot, fRg, fSmart, fSb);
                hookPopupSeekBarAndColors(activity, (ViewGroup) popupRoot, fRg, fSmart);
            }

            // 1~3번 일반 펜(pencil/brush/pressure) 터치 시 현재 탭만 일반 펜(1x 굵기)으로 복귀 (다른 탭 설정 보존!)
            for (int i = 0; i < rg.getChildCount(); i++) {
                final View c = rg.getChildAt(i);
                if (c == fSmart) continue;
                String cname = "";
                if (c.getId() != View.NO_ID) {
                    try { cname = c.getResources().getResourceEntryName(c.getId()); } catch (Throwable ignored) {}
                }
                final String restoreType;
                if ("pencil".equals(cname)) restoreType = "PENCIL";
                else if ("brush".equals(cname)) restoreType = "BRUSH";
                else if ("pressure".equals(cname)) restoreType = "PRESSURE_PENCIL";
                else restoreType = null;

                if (restoreType != null) {
                    c.setOnTouchListener(new View.OnTouchListener() {
                        @Override
                        public boolean onTouch(View v, android.view.MotionEvent event) {
                            if (event.getActionMasked() == android.view.MotionEvent.ACTION_UP) {
                                int tab = detectActivePenTab(popupRoot);
                                if (QuickColorBarManager.getInstance().isTabHighlighter(tab)) {
                                    QuickColorBarManager.getInstance().exitHighlighterForTab(activity, tab, restoreType);
                                    fSmart.setTag("gnfl_hl_off");
                                    updateHighlighterButtonIcon(activity, fSmart, false);
                                }
                            }
                            return false; // 순정 RadioButton 선택 동작은 그대로 진행
                        }
                    });
                }
            }

            // 4번째 버튼: 현재 선택된 탭(가는펜 A 또는 굵은펜 B)만 독립적으로 형광펜(3배 굵기 + 반투명) 전환!
            fSmart.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View v, android.view.MotionEvent event) {
                    if (event.getActionMasked() == android.view.MotionEvent.ACTION_UP) {
                        final int tab = detectActivePenTab(popupRoot);
                        int curProg = (fSb != null) ? fSb.getProgress() : -1;
                        int maxProg = (fSb != null) ? fSb.getMax() : 100;
                        if (fRg != null && fRg.getCheckedRadioButtonId() != -1) fRg.clearCheck();
                        QuickColorBarManager.getInstance().enterHighlighterForTab(activity, tab, curProg, maxProg);
                        syncPenPopupVisualsForTab(activity, tab, fRg, fSmart, fSb);
                        String tabLabel = (tab == 2) ? "굵은펜" : (tab == 1 ? "가는펜" : "펜");
                        ToolbarFitHelper.showTopToast(activity, "🖍️ " + tabLabel + " 형광펜 모드 (3배 굵기)");
                    }
                    return true; // 순정 smart 모드로 넘어가지 않도록 소비
                }
            });
        } catch (Throwable t) {
            Log.w(TAG, "configurePenPopupHighlighter failed", t);
        }
    }

    /**
     * 현재 활성 탭이 형광펜이면:
     * 1) 기본펜 RadioGroup 체크 해제 (중복 선택 방지)
     * 2) 4번 형광펜 아이콘 강조
     * 3) SeekBar 눈금을 저장된 1배 위치로 복원 (3배 값으로 인해 최대치로 튀는 현상 완벽 해결!)
     */
    private static void syncPenPopupVisualsForTab(
            Activity activity,
            int tab,
            android.widget.RadioGroup rg,
            View smartBtn,
            android.widget.SeekBar sb) {
        boolean isHl = QuickColorBarManager.getInstance().isTabHighlighter(tab);
        String desiredTag = isHl ? "gnfl_hl_on" : "gnfl_hl_off";
        if (smartBtn != null && !desiredTag.equals(smartBtn.getTag())) {
            smartBtn.setTag(desiredTag);
            updateHighlighterButtonIcon(activity, smartBtn, isHl);
        }
        if (isHl) {
            if (rg != null && rg.getCheckedRadioButtonId() != -1) {
                rg.clearCheck();
            }
            int savedProg = QuickColorBarManager.getInstance().getSavedSliderProgress(tab);
            if (sb != null && savedProg >= 0 && sb.getProgress() != savedProg) {
                sb.setProgress(savedProg);
            }
            QuickColorBarManager.getInstance().reapplyHighlighterForTab(activity, tab);
        }
    }

    private static int detectActivePenTab(View root) {
        if (root == null) return QuickColorBarManager.getInstance().getActivePopupTab();
        int found = findCheckedTabIndex(root);
        return (found >= 0) ? found : QuickColorBarManager.getInstance().getActivePopupTab();
    }

    private static int findCheckedTabIndex(View v) {
        if (v == null) return -1;
        if (v.getId() != View.NO_ID) {
            try {
                String name = v.getResources().getResourceEntryName(v.getId());
                boolean checked = false;
                if (v instanceof android.widget.Checkable) {
                    checked = ((android.widget.Checkable) v).isChecked();
                } else {
                    checked = v.isSelected();
                }
                if (checked) {
                    if ("finger".equals(name)) return 0;
                    if ("pen_one".equals(name)) return 1;
                    if ("pen_two".equals(name)) return 2;
                }
            } catch (Throwable ignored) {}
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                int r = findCheckedTabIndex(vg.getChildAt(i));
                if (r >= 0) return r;
            }
        }
        return -1;
    }

    private static void hookDualPenTabs(
            final Activity activity,
            ViewGroup root,
            final android.widget.RadioGroup rg,
            final View smartBtn,
            final android.widget.SeekBar sb) {
        if (root == null) return;
        for (int i = 0; i < root.getChildCount(); i++) {
            View c = root.getChildAt(i);
            if (c.getId() != View.NO_ID) {
                try {
                    String name = c.getResources().getResourceEntryName(c.getId());
                    final int tabIdx = "finger".equals(name) ? 0 : ("pen_one".equals(name) ? 1 : ("pen_two".equals(name) ? 2 : -1));
                    if (tabIdx >= 0) {
                        c.setOnTouchListener(new View.OnTouchListener() {
                            @Override
                            public boolean onTouch(View v, android.view.MotionEvent event) {
                                if (event.getActionMasked() == android.view.MotionEvent.ACTION_UP) {
                                    QuickColorBarManager.getInstance().setActivePopupTab(tabIdx);
                                    sHandler.postDelayed(new Runnable() {
                                        @Override
                                        public void run() {
                                            syncPenPopupVisualsForTab(activity, tabIdx, rg, smartBtn, sb);
                                        }
                                    }, 45);
                                }
                                return false;
                            }
                        });
                    }
                } catch (Throwable ignored) {}
            }
            if (c instanceof ViewGroup) {
                hookDualPenTabs(activity, (ViewGroup) c, rg, smartBtn, sb);
            }
        }
    }

    /**
     * 펜 팝업 내부의 크기 슬라이더(SeekBar)와 색상표(GridView)를 형광펜 모드와 연동합니다:
     * - SeekBar 조절 시: 1배 슬라이더 위치는 그대로 표시하고, 형광펜 탭이면 실제 필기만 3배 적용!
     * - GridView 색상 선택 시: 형광펜 탭이면 반투명 HIGHLIGHTER + 3배 굵기 유지
     */
    private static void hookPopupSeekBarAndColors(
            final Activity activity,
            final ViewGroup popupRoot,
            final android.widget.RadioGroup rg,
            final View smartBtn) {
        try {
            final android.widget.SeekBar sb = findFirstSeekBar(popupRoot);
            if (sb != null) {
                sb.setOnTouchListener(new View.OnTouchListener() {
                    @Override
                    public boolean onTouch(View v, android.view.MotionEvent event) {
                        int act = event.getActionMasked();
                        if (act == android.view.MotionEvent.ACTION_MOVE || act == android.view.MotionEvent.ACTION_UP) {
                            sHandler.postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    int tab = detectActivePenTab(popupRoot);
                                    QuickColorBarManager.getInstance().onPopupSeekBarChanged(
                                            activity, tab, sb.getProgress(), sb.getMax());
                                    if (QuickColorBarManager.getInstance().isTabHighlighter(tab)) {
                                        if (rg != null && rg.getCheckedRadioButtonId() != -1) rg.clearCheck();
                                        if (smartBtn != null && !"gnfl_hl_on".equals(smartBtn.getTag())) {
                                            smartBtn.setTag("gnfl_hl_on");
                                            updateHighlighterButtonIcon(activity, smartBtn, true);
                                        }
                                    }
                                }
                            }, (act == android.view.MotionEvent.ACTION_UP) ? 35 : 15);
                        }
                        return false; // 순정 SeekBar 드래그 동작은 그대로 진행
                    }
                });
            }

            final android.widget.GridView gv = findFirstGridView(popupRoot);
            if (gv != null && !"gnfl_hl_gv_hooked".equals(gv.getTag())) {
                gv.setTag("gnfl_hl_gv_hooked");
                final android.widget.AdapterView.OnItemClickListener origListener = gv.getOnItemClickListener();
                gv.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
                    @Override
                    public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                        if (origListener != null) {
                            try { origListener.onItemClick(parent, view, position, id); } catch (Throwable ignored) {}
                        }
                        final int directColor = extractColorFromGridItem(gv, position);
                        Runnable syncTask = new Runnable() {
                            @Override
                            public void run() {
                                int tab = detectActivePenTab(popupRoot);
                                QuickColorBarManager.getInstance().setActivePopupTab(tab);
                                if (directColor != 0) {
                                    QuickColorBarManager.getInstance().applyPopupPickedColor(activity, directColor);
                                } else {
                                    QuickColorBarManager.getInstance().onPopupColorPicked(activity);
                                }
                                syncPenPopupVisualsForTab(activity, tab, rg, smartBtn, sb);
                            }
                        };
                        sHandler.postDelayed(syncTask, 40);
                        sHandler.postDelayed(syncTask, 120);
                    }
                });
            }
        } catch (Throwable t) {
            Log.w(TAG, "hookPopupSeekBarAndColors failed", t);
        }
    }

    private static final int[] POPUP_GRID_FALLBACK_COLORS = new int[] {
            0xFFFFFFFF, 0xFF000000, 0xFFD91E18, 0xFFFFEB00, 0xFFFFA500, 0xFFF26522,
            0xFF9BE64B, 0xFF2ECC71, 0xFF00A8F3, 0xFFD81B60, 0xFF7E3AF2
    };

    private static int extractColorFromGridItem(android.widget.GridView gv, int pos) {
        if (gv == null || pos < 0) return 0;
        try {
            Object item = gv.getItemAtPosition(pos);
            if (item instanceof Integer) {
                int c = (Integer) item;
                if ((c & 0xFF000000) == 0xFF000000) return c;
                if ((c & 0xFF000000) == 0x7F000000) {
                    return gv.getResources().getColor(c);
                }
            }
            if (item != null) {
                for (Field f : item.getClass().getDeclaredFields()) {
                    if (f.getType() == int.class) {
                        f.setAccessible(true);
                        int v = f.getInt(item);
                        if ((v & 0xFF000000) == 0xFF000000) return v;
                        if ((v & 0xFF000000) == 0x7F000000) {
                            try { return gv.getResources().getColor(v); } catch (Throwable ignored) {}
                        }
                    }
                }
            }
            if (pos < POPUP_GRID_FALLBACK_COLORS.length) {
                return POPUP_GRID_FALLBACK_COLORS[pos];
            }
        } catch (Throwable ignored) {}
        return 0;
    }

    private static android.widget.GridView findFirstGridView(View v) {
        if (v instanceof android.widget.GridView) return (android.widget.GridView) v;
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                android.widget.GridView gv = findFirstGridView(vg.getChildAt(i));
                if (gv != null) return gv;
            }
        }
        return null;
    }

    private static void updateHighlighterButtonIcon(Activity activity, View btn, boolean selected) {
        if (activity == null || btn == null) return;
        try {
            String resName = selected ? "explore_edu_pen_highlight_selected" : "explore_edu_pen_highlight_normal";
            int resId = activity.getResources().getIdentifier(resName, "drawable", "com.seewo.easinote");
            if (resId == 0) {
                resId = activity.getResources().getIdentifier(resName, "drawable", activity.getPackageName());
            }
            if (resId != 0) {
                btn.setBackgroundResource(resId);
            }
        } catch (Throwable ignored) {}
    }

    private static android.widget.SeekBar findFirstSeekBar(View v) {
        if (v instanceof android.widget.SeekBar) return (android.widget.SeekBar) v;
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                android.widget.SeekBar sb = findFirstSeekBar(vg.getChildAt(i));
                if (sb != null) return sb;
            }
        }
        return null;
    }

    private static void boostSeekBarForHighlighter(View popupRoot) {
        try {
            android.widget.SeekBar sb = findFirstSeekBar(popupRoot);
            if (sb == null) return;
            int max = sb.getMax();
            if (max <= 0) return;
            if (sSavedNormalPenProgress < 0) {
                sSavedNormalPenProgress = sb.getProgress();
            }
            int target = Math.max(sb.getProgress(), (int) (max * 0.72f));
            sb.setProgress(target);
        } catch (Throwable ignored) {}
    }

    private static void restoreNormalSeekBar(View popupRoot) {
        try {
            if (sSavedNormalPenProgress < 0) return;
            android.widget.SeekBar sb = findFirstSeekBar(popupRoot);
            if (sb != null) {
                sb.setProgress(sSavedNormalPenProgress);
            }
            sSavedNormalPenProgress = -1;
        } catch (Throwable ignored) {}
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/DominantColor.java` (36 lines)

```java
package kr.hs.gnflhs.whiteboard;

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

## `src/kr/hs/gnflhs/whiteboard/EraserCollision.java` (85 lines)

```java
package kr.hs.gnflhs.whiteboard;

import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;

/**
 * EasiNote2015 획 지우개(OBJECT_ERASER) 초고속 충돌 검사 엔진.
 *
 * [원리 및 최적화]
 * 1. 1단계 AABB(Axis-Aligned Bounding Box) 검사:
 *    지우개 원의 반경과 획 굵기를 합친 확장 경계 상자 밖이면 O(1)로 즉시 탈락 (화면상 99% 획 고속 배제).
 * 2. 2단계 세그먼트/경로 거리 검사:
 *    AABB를 통과한 획에 한해 PathMeasure로 지우개 반경 수준 간격으로 샘플링하여
 *    실제 선분과 지우개 중심 간의 거리를 0.01ms 내로 정밀 판정.
 */
public final class EraserCollision {
    private EraserCollision() { }

    /**
     * 지우개 원(ex, ey, eraserRadius)이 주어진 획과 충돌하는지 여부 검사.
     */
    public static boolean checkHit(Path path, float strokeWidth, RectF bounds, float ex, float ey, float eraserRadius) {
        if (path == null) return false;

        float effectiveRadius = eraserRadius + strokeWidth * 0.5f;
        float hitDistSq = effectiveRadius * effectiveRadius;

        // 1. Bounding Box AABB 검사 (O(1))
        if (bounds != null) {
            if (ex < bounds.left - effectiveRadius || ex > bounds.right + effectiveRadius
                    || ey < bounds.top - effectiveRadius || ey > bounds.bottom + effectiveRadius) {
                return false;
            }
        }

        // 2. PathMeasure를 활용한 정밀 궤적 거리 검사
        PathMeasure pm = new PathMeasure(path, false);
        float length = pm.getLength();
        if (length <= 0.5f) {
            // 점(단일 탭 / 마침표)
            if (bounds != null) {
                float dx = bounds.centerX() - ex;
                float dy = bounds.centerY() - ey;
                return (dx * dx + dy * dy) <= hitDistSq;
            }
            return false;
        }

        float step = Math.max(10.0f, eraserRadius * 0.6f);
        float[] pos = new float[2];
        for (float d = 0f; d <= length; d += step) {
            pm.getPosTan(d, pos, null);
            float dx = pos[0] - ex;
            float dy = pos[1] - ey;
            if (dx * dx + dy * dy <= hitDistSq) {
                return true;
            }
        }

        // 끝점 검사
        pm.getPosTan(length, pos, null);
        float dx = pos[0] - ex;
        float dy = pos[1] - ey;
        return (dx * dx + dy * dy) <= hitDistSq;
    }

    /**
     * 점 배열(x0, y0, x1, y1, ...) 기반 충돌 검사 (순수 Java 단위 테스트 및 좌표 버퍼용).
     */
    public static boolean checkPointsHit(float[] pts, int count, float strokeWidth, float ex, float ey, float eraserRadius) {
        if (pts == null || count < 2) return false;
        float effectiveRadius = eraserRadius + strokeWidth * 0.5f;
        float hitDistSq = effectiveRadius * effectiveRadius;

        for (int i = 0; i < count; i += 2) {
            float dx = pts[i] - ex;
            float dy = pts[i + 1] - ey;
            if (dx * dx + dy * dy <= hitDistSq) {
                return true;
            }
        }
        return false;
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/EraserPlacement.java` (34 lines)

```java
package kr.hs.gnflhs.whiteboard;

/**
 * [v2.8.0] 좌표 계산 전용. Android UI/그림 엔진과 독립되어 단위 테스트 가능.
 * MotionEvent.getTouchMajor()는 타원 접촉의 장축 길이이며 '정확한 상단 좌표'가 아니다.
 * 넓은 접촉에 한해 접촉 중심으로부터 상단을 근사한다.
 */
final class EraserPlacement {
    private EraserPlacement() { }

    static float offsetY(boolean palmTopEnabled, boolean broadContact,
                         float touchMajorPx, float touchSize,
                         float eraserDiameterPx, float screenShortSidePx) {
        if (!palmTopEnabled || !broadContact) return 0f;
        float diameter = touchMajorPx;
        if (Float.isNaN(diameter) || Float.isInfinite(diameter) || diameter < 35f) {
            // 일부 IR 드라이버는 Size만 알려 준다. 실측 손바닥 접촉 폭 수준으로 대체.
            diameter = Math.max(35f, screenShortSidePx * 0.064f);
        }
        // 터치 센서의 비정상적으로 큰 추정치를 잘라 갑작스러운 장거리 삭제를 막는다.
        float maxPalm = Math.max(35f, Math.min(140f, screenShortSidePx * 0.14f));
        diameter = Math.max(35f, Math.min(maxPalm, diameter));
        float margin = Math.max(6f, screenShortSidePx * 0.008f);
        return -(diameter * 0.5f + eraserDiameterPx * 0.5f + margin);
    }

    static float eraserY(float touchY, float offsetY, float eraserDiameterPx, float viewHeightPx) {
        if (offsetY >= 0f || viewHeightPx <= 0f) return touchY;
        float radius = eraserDiameterPx * 0.5f;
        if (radius * 2f >= viewHeightPx) return viewHeightPx * 0.5f;
        // 화면 위쪽 가장자리에서 지우개 전체가 보이도록 클램프.
        return Math.max(radius, Math.min(viewHeightPx - radius, touchY + offsetY));
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/FastInkPredictor.java` (131 lines)

```java
package kr.hs.gnflhs.whiteboard;

/**
 * EasiNote2015 libinkprediction_android.so 역추적 기반 초저지연 펜 끝 예측기.
 *
 * [원리 및 특징]
 * 1. 속도 벡터(Vx, Vy) 지수가중평균(EMA) 필터링으로 터치 센서 노이즈 제거.
 * 2. 단거리 감쇠(Short Distance Attenuation): 4px 이하 미세 이동에서는 예측치를 0으로 수렴시켜
 *    점(마침표), 소수점, 한글 단자모가 찌그러지거나 튀는 현상 원천 차단.
 * 3. 각도/곡률 가중치(Curvature & Angle Weight): 급격한 방향 전환(모서리, 꺾임) 시
 *    예측을 부드럽게 감쇠하여 각진 모서리가 둥글게 뭉개지는 왜곡 방지.
 * 4. 속도 적응형 예측(Adaptive Extrapolation): 속도에 비례하여 16~26ms 전방 펜 끝 위치를 추정해
 *    전자칠판 대화면에서 물리 펜촉과 화면 잉크 사이의 간격(Lag)을 0에 가깝게 유지.
 */
public final class FastInkPredictor {
    // 기본 예측 시간(ms): 60Hz~120Hz 화면 재생률 및 터치 스캔 지연 보상
    private static final float DEFAULT_PREDICT_MS = 22.0f;
    // 최대 화면 예측 길이(px): 비정상 터치 점프 방지
    private static final float MAX_LEAD_SCREEN_PX = 36.0f;

    private float tipX, tipY;
    private long tipTime;
    private float priorDx, priorDy;
    private float smoothVx, smoothVy;
    private float leadX, leadY;
    private boolean hasPrior;

    public FastInkPredictor() {
        reset();
    }

    public void reset() {
        tipX = 0f;
        tipY = 0f;
        tipTime = 0L;
        priorDx = 0f;
        priorDy = 0f;
        smoothVx = 0f;
        smoothVy = 0f;
        leadX = 0f;
        leadY = 0f;
        hasPrior = false;
    }

    public void start(float x, float y, long time) {
        reset();
        tipX = x;
        tipY = y;
        tipTime = time;
    }

    public void update(float x, float y, long time, float scaleFactor, float strokeWidth) {
        float dx = x - tipX;
        float dy = y - tipY;
        long dt = time - tipTime;
        if (dt <= 0) dt = 16;
        if (dt > 100) dt = 100; // 긴 정지 후 재시작 시 튀는 것 방지

        float distScreen = (float) Math.hypot(dx, dy) * scaleFactor;
        float vx = dx / (float) dt;
        float vy = dy / (float) dt;

        if (!hasPrior) {
            smoothVx = vx;
            smoothVy = vy;
            priorDx = dx;
            priorDy = dy;
            hasPrior = true;
            tipX = x;
            tipY = y;
            tipTime = time;
            leadX = 0f;
            leadY = 0f;
            return;
        }

        // 1. 속도 지수가중평균 (EMA Filter)
        smoothVx = 0.65f * vx + 0.35f * smoothVx;
        smoothVy = 0.65f * vy + 0.35f * smoothVy;

        // 2. 각도 가중치 (급격한 꺾임/모서리 보호)
        float angleWeight = computeAngleWeight(dx, dy, priorDx, priorDy);

        // 3. 단거리 감쇠 (점, 작은 글씨 보호)
        float distWeight = computeDistanceWeight(distScreen);

        // 4. 최대 허용 리드 계산 (화면 좌표계 기준)
        float maxLeadBoard = Math.max(MAX_LEAD_SCREEN_PX, strokeWidth * 2.5f) / Math.max(0.2f, scaleFactor);

        // 5. 전방 예측 변위 산출
        leadX = computePredictedLead(smoothVx, DEFAULT_PREDICT_MS, angleWeight, distWeight, maxLeadBoard);
        leadY = computePredictedLead(smoothVy, DEFAULT_PREDICT_MS, angleWeight, distWeight, maxLeadBoard);

        tipX = x;
        tipY = y;
        tipTime = time;
        priorDx = dx;
        priorDy = dy;
    }

    public static float computeAngleWeight(float dx, float dy, float priorDx, float priorDy) {
        float len1 = (float) Math.hypot(dx, dy);
        float len2 = (float) Math.hypot(priorDx, priorDy);
        if (len1 < 0.001f || len2 < 0.001f) return 0f;
        float dot = (dx * priorDx + dy * priorDy) / (len1 * len2);
        if (dot <= 0.1f) return 0f; // 85도 이상 꺾임은 예측 중단
        // 0.1 ~ 1.0 구간을 부드럽게 매핑
        float norm = (dot - 0.1f) / 0.9f;
        return norm * norm;
    }

    public static float computeDistanceWeight(float distanceScreenPx) {
        if (distanceScreenPx <= 2.0f) return 0f;
        if (distanceScreenPx >= 8.0f) return 1.0f;
        float ratio = (distanceScreenPx - 2.0f) / 6.0f;
        return ratio * ratio; // 2px~8px 부드러운 2차 보간
    }

    public static float computePredictedLead(float velocity, float predictMs, float angleWeight, float distWeight, float maxLead) {
        float raw = velocity * predictMs * angleWeight * distWeight;
        if (raw > maxLead) return maxLead;
        if (raw < -maxLead) return -maxLead;
        return raw;
    }

    public float getTipX() { return tipX; }
    public float getTipY() { return tipY; }
    public float getLeadX() { return leadX; }
    public float getLeadY() { return leadY; }
    public boolean hasLead() { return Math.abs(leadX) > 0.01f || Math.abs(leadY) > 0.01f; }
}
```

## `src/kr/hs/gnflhs/whiteboard/InkShapeRecognizer.java` (717 lines)

```java
package kr.hs.gnflhs.whiteboard;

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

## `src/kr/hs/gnflhs/whiteboard/LassoCaptureManager.java` (901 lines)

```java
package kr.hs.gnflhs.whiteboard;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.pdf.PdfRenderer;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.util.SparseIntArray;
import android.util.TypedValue;
import android.view.*;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * GNFL NOTE V1.3 - 올가미 문제 캡처(스크랩) 툴 관리자
 * 
 * 1. 하단 좌측 툴바에 '✂ 올가미' 버튼을 자동 배치
 * 2. 올가미 모드에서 원하는 영역을 자유 드래그하면 PixelCopy로 현재 화면을 고화질 캡처
 * 3. 올가미 영역 내부에서 가장 많이 사용된 색(최빈색/Dominant Color)을 히스토그램으로 추출
 * 4. 2560x1440 새 캔버스 전체를 최빈색으로 채우고, 오려낸 영역을 좌측 상단에 깔끔히 합성
 * 5. 새 칠판 페이지를 자동 생성해 전체 화면에 배치하고 즉시 '쓰기' 모드로 전환하여 바로 판서 가능
 */
public class LassoCaptureManager {
    private static final String TAG = "LassoCaptureManager";
    private static LassoCaptureManager sInstance;

    private final Handler mUiHandler = new Handler(Looper.getMainLooper());
    private HandlerThread mWorkerThread;
    private Handler mWorkerHandler;

    private Activity mCurrentActivity;
    private LassoOverlayView mOverlayView;
    private Button mLassoBtn;
    private ColorStateList mDefaultBtnTextColors;
    private int[] mLassoIconSize = new int[] { 72, 72 };

    private boolean mLassoMode = false;
    private boolean mIsDragging = false;
    private boolean mIsProcessing = false;
    private final ArrayList<PointF> mPoints = new ArrayList<PointF>();

    public static synchronized LassoCaptureManager getInstance() {
        if (sInstance == null) {
            sInstance = new LassoCaptureManager();
        }
        return sInstance;
    }

    private LassoCaptureManager() {
        mWorkerThread = new HandlerThread("LassoCaptureWorker");
        mWorkerThread.start();
        mWorkerHandler = new Handler(mWorkerThread.getLooper());
    }

    public boolean isLassoMode() {
        return mLassoMode;
    }

    public void ensureAttached(final Activity activity) {
        if (activity == null) return;
        if (mCurrentActivity != activity || mOverlayView == null) {
            mCurrentActivity = activity;
            try {
                ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
                if (mOverlayView != null && mOverlayView.getParent() != null) {
                    ((ViewGroup) mOverlayView.getParent()).removeView(mOverlayView);
                }
                mOverlayView = new LassoOverlayView(activity);
                decor.addView(mOverlayView, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));
            } catch (Throwable t) {
                Log.e(TAG, "Failed to attach LassoOverlayView", t);
            }
            mLassoBtn = null;
        }
        DietManager.applyDiet(activity);
        ensureLassoButton(activity);
        ToolbarFitHelper.ensureFitButtons(activity);
        QuickColorBarManager.getInstance().ensureAndSync(activity);
        PdfPicker.updatePdfListButton(activity);
    }

    /**
     * 하단 왼쪽 툴바(toolbar_left_layout)에 기존 버튼(메뉴/나가기/목록)과 완벽히 동일한 스타일의
     * [올가미] 버튼을 추가합니다.
     */
    private void ensureLassoButton(final Activity activity) {
        if (mLassoBtn != null && mLassoBtn.getParent() != null) return;
        try {
            int resId = activity.getResources().getIdentifier("toolbar_left_layout", "id", "com.seewo.easinote");
            if (resId == 0) {
                resId = activity.getResources().getIdentifier("toolbar_left_layout", "id", activity.getPackageName());
            }
            if (resId == 0) return;
            View v = activity.findViewById(resId);
            if (!(v instanceof ViewGroup)) return;
            ViewGroup leftBar = (ViewGroup) v;

            // 이미 추가되어 있는지 태그로 확인
            View existing = leftBar.findViewWithTag("gnfl_lasso_btn");
            if (existing instanceof Button) {
                mLassoBtn = (Button) existing;
                return;
            }

            // 기존 순정 버튼(목록/메뉴 등)을 참조하여 아이콘 크기·글자 크기·패딩·색상 100% 통일
            Button refBtn = null;
            for (int i = 0; i < leftBar.getChildCount(); i++) {
                View child = leftBar.getChildAt(i);
                if (child instanceof Button && child.getVisibility() == View.VISIBLE) {
                    refBtn = (Button) child;
                    break;
                }
            }

            mLassoIconSize = ToolbarFitHelper.measureRefIconSize(activity, refBtn);
            Drawable lassoIcon = ToolbarFitHelper.createLassoIcon(mLassoIconSize[0], mLassoIconSize[1], ToolbarFitHelper.COLOR_CYAN);
            Button btn = ToolbarFitHelper.createStyledToolbarButton(activity, refBtn, "올가미", lassoIcon);
            btn.setTag("gnfl_lasso_btn");
            mDefaultBtnTextColors = btn.getTextColors();

            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    toggleLassoMode(activity);
                }
            });

            LinearLayout.LayoutParams lp = (refBtn != null)
                    ? ToolbarFitHelper.cloneLayoutParams(refBtn)
                    : new LinearLayout.LayoutParams(dp(activity, 48), dp(activity, 56));
            lp.gravity = Gravity.CENTER_VERTICAL;
            leftBar.addView(btn, lp);
            mLassoBtn = btn;
            updateButtonVisual(activity);
            Log.i(TAG, "Injected styled Lasso button into toolbar_left_layout");
        } catch (Throwable t) {
            Log.w(TAG, "Failed to inject Lasso button", t);
        }
    }

    public void toggleLassoMode(Activity activity) {
        if (mIsProcessing) return;
        mLassoMode = !mLassoMode;
        mIsDragging = false;
        mPoints.clear();
        if (mOverlayView != null) {
            mOverlayView.setActiveMode(mLassoMode);
        }
        updateButtonVisual(activity);
        // LassoOverlayView 자체가 상단 안내 배너를 표시하므로 중복 토스트 생략
    }

    private void updateButtonVisual(Activity activity) {
        if (mLassoBtn == null || activity == null) return;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(activity, 6));
        int iconColor = mLassoMode ? Color.WHITE : ToolbarFitHelper.COLOR_CYAN;
        Drawable icon = ToolbarFitHelper.createLassoIcon(mLassoIconSize[0], mLassoIconSize[1], iconColor);
        icon.setBounds(0, 0, icon.getIntrinsicWidth(), icon.getIntrinsicHeight());
        mLassoBtn.setCompoundDrawables(null, icon, null, null);

        if (mLassoMode) {
            bg.setColor(ToolbarFitHelper.COLOR_TEAL);
            mLassoBtn.setTextColor(Color.WHITE);
        } else {
            bg.setColor(Color.TRANSPARENT);
            if (mDefaultBtnTextColors != null) {
                mLassoBtn.setTextColor(mDefaultBtnTextColors);
            } else {
                mLassoBtn.setTextColor(Color.parseColor("#475569"));
            }
        }
        mLassoBtn.setBackground(bg);
    }

    /**
     * 올가미 모드일 때 터치 이벤트를 가로채어 선택 영역을 수집합니다.
     * @return true이면 순정 앱으로 터치를 전달하지 않고 소비
     */
    public boolean handleTouch(final Activity activity, MotionEvent ev) {
        int action = ev.getActionMasked();
        // 성능 최적화: 120Hz ACTION_MOVE마다 리플렉션/뷰 스캔을 돌리지 않고 DOWN/UP에서만 동기화
        if (action == MotionEvent.ACTION_DOWN) {
            ensureAttached(activity);
        } else if (action == MotionEvent.ACTION_UP) {
            ensureAttached(activity);
            // 페이지 전환/테마 변경 버튼 클릭 직후 배경색이 바뀌는 경우를 위해 250ms 뒤 색상바 재동기화
            if (!mLassoMode && !mIsProcessing) {
                mUiHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (!activity.isFinishing() && !activity.isDestroyed()) {
                            QuickColorBarManager.getInstance().syncWithCurrentPage(activity);
                        }
                    }
                }, 250);
            }
        }

        // 페이지 생성/이미지 삽입 처리 중에는 우발적 터치가 DrawingThread와 충돌하지 않도록 소비
        if (mIsProcessing) return true;
        if (!mLassoMode) return false;

        float x = ev.getX();
        float y = ev.getY();

        // 하단 툴바 영역 터치 시에는 올가미 버튼 재클릭 등 순정 UI 동작 허용
        if (!mIsDragging && mOverlayView != null && y > mOverlayView.getHeight() - 210) {
            return false;
        }

        switch (action) {
            case MotionEvent.ACTION_DOWN:
                mIsDragging = true;
                mPoints.clear();
                mPoints.add(new PointF(x, y));
                if (mOverlayView != null) mOverlayView.updatePath(mPoints);
                return true;

            case MotionEvent.ACTION_MOVE:
                if (!mIsDragging) return false;
                if (mPoints.isEmpty() || Math.hypot(x - mPoints.get(mPoints.size() - 1).x, y - mPoints.get(mPoints.size() - 1).y) > 4f) {
                    mPoints.add(new PointF(x, y));
                    if (mOverlayView != null) mOverlayView.updatePath(mPoints);
                }
                return true;

            case MotionEvent.ACTION_UP:
                if (!mIsDragging) return false;
                mIsDragging = false;

                final ArrayList<PointF> capturedPts = new ArrayList<PointF>(mPoints);
                mPoints.clear();

                // 캡처 전에 올가미 점선/배너 오버레이를 즉시 숨김
                mLassoMode = false;
                if (mOverlayView != null) {
                    mOverlayView.setActiveMode(false);
                }
                updateButtonVisual(activity);

                if (capturedPts.size() >= 6) {
                    mIsProcessing = true;
                    // 오버레이가 완전히 사라진 다음 프레임(60ms 뒤)에 화면 캡처 실행
                    mUiHandler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            captureAndCreateNewPage(activity, capturedPts);
                        }
                    }, 60);
                }
                return true;

            case MotionEvent.ACTION_CANCEL:
                mIsDragging = false;
                mPoints.clear();
                if (mOverlayView != null) mOverlayView.clearPath();
                return true;
        }
        return false;
    }

    /**
     * SurfaceView(WhiteboardView)에 직접 PixelCopy를 요청하여 PDF + 판서 + 배경 전체를
     * 100% 선명하게 캡처한 뒤, 올가미 영역 추출 -> 최빈색 분석 -> 새 페이지 합성 -> 삽입을 수행합니다.
     */
    private void captureAndCreateNewPage(final Activity activity, final List<PointF> points) {
        try {
            Field fWb = activity.getClass().getDeclaredField("c");
            fWb.setAccessible(true);
            View wbView = (View) fWb.get(activity);
            if (wbView == null || wbView.getWidth() <= 0 || wbView.getHeight() <= 0) {
                mIsProcessing = false;
                return;
            }

            final int w = wbView.getWidth();
            final int h = wbView.getHeight();
            int[] loc = new int[2];
            wbView.getLocationInWindow(loc);
            final int offsetX = loc[0];
            final int offsetY = loc[1];

            // 올가미 좌표를 SurfaceView(WhiteboardView) 기준 좌표계로 변환
            final List<PointF> wbPoints = new ArrayList<PointF>(points.size());
            float minX = w, minY = h, maxX = 0, maxY = 0;
            for (int i = 0; i < points.size(); i++) {
                PointF pt = points.get(i);
                float px = pt.x - offsetX;
                float py = pt.y - offsetY;
                wbPoints.add(new PointF(px, py));
                if (px < minX) minX = px;
                if (py < minY) minY = py;
                if (px > maxX) maxX = px;
                if (py > maxY) maxY = py;
            }
            Rect lassoBounds = new Rect(
                    Math.max(0, (int) Math.floor(minX)),
                    Math.max(0, (int) Math.floor(minY)),
                    Math.min(w, (int) Math.ceil(maxX)),
                    Math.min(h, (int) Math.ceil(maxY))
            );

            // 1순위: 현재 올가미 영역이 PDF 페이지 위라면 원본 PDF 벡터(PdfRenderer)에서 해당 영역만 진짜 4K로 직접 렌더링!
            PdfHit pdfHit = findOverlappingPdfShape(activity, lassoBounds);
            if (pdfHit != null) {
                Log.i(TAG, "Lasso hit PDF page #" + (pdfHit.source.pageIndex + 1) + " -> rendering native 4K vector crop!");
                renderVectorPdfLassoAsync(activity, pdfHit, wbPoints);
                return;
            }

            if (wbView instanceof SurfaceView) {
                final Bitmap surfaceBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                PixelCopy.request((SurfaceView) wbView, surfaceBmp, new PixelCopy.OnPixelCopyFinishedListener() {
                    @Override
                    public void onPixelCopyFinished(int copyResult) {
                        if (copyResult == PixelCopy.SUCCESS) {
                            Log.i(TAG, "SurfaceView PixelCopy SUCCESS (" + w + "x" + h + ")");
                            processCapturedBitmapAsync(activity, surfaceBmp, wbPoints);
                        } else {
                            Log.w(TAG, "SurfaceView PixelCopy failed (" + copyResult + "), trying getDrawingBitmap");
                            surfaceBmp.recycle();
                            fallbackCaptureFromDrawingBitmap(activity, wbPoints);
                        }
                    }
                }, mUiHandler);
            } else {
                fallbackCaptureFromDrawingBitmap(activity, wbPoints);
            }
        } catch (Throwable t) {
            Log.e(TAG, "Error requesting SurfaceView PixelCopy", t);
            mIsProcessing = false;
            ToolbarFitHelper.showTopToast(activity, "올가미 캡처 오류: " + t.getMessage());
        }
    }

    private static final class PdfHit {
        final PdfPicker.PdfSourceRef source;
        final Rect imgBounds;

        PdfHit(PdfPicker.PdfSourceRef source, Rect imgBounds) {
            this.source = source;
            this.imgBounds = imgBounds;
        }
    }

    /**
     * 현재 페이지의 도형 중 PdfPicker로 삽입된 PDF ImageShape와 올가미 영역이 겹치는지 검사합니다.
     */
    private PdfHit findOverlappingPdfShape(Activity activity, Rect lassoBounds) {
        if (lassoBounds == null || lassoBounds.width() < 20 || lassoBounds.height() < 20) return null;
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
            long lassoArea = (long) lassoBounds.width() * (long) lassoBounds.height();

            PdfHit bestHit = null;
            long bestOverlap = 0;

            for (int i = count - 1; i >= 0; i--) {
                Object shape = mGetShape.invoke(page, i);
                if (shape == null) continue;
                String clsName = shape.getClass().getName();
                if (!clsName.contains("ImageShape")) continue;

                String resPath = readStringField(shape, "mResourcePath");
                String savePath = readStringField(shape, "mSavePath");
                PdfPicker.PdfSourceRef ref = PdfPicker.findPdfSourceForPath(resPath);
                if (ref == null) ref = PdfPicker.findPdfSourceForPath(savePath);
                if (ref == null) continue;

                Rect b = (Rect) shape.getClass().getMethod("getBounds").invoke(shape);
                if (b == null || b.width() <= 0 || b.height() <= 0) continue;

                Rect inter = new Rect();
                if (inter.setIntersect(lassoBounds, b)) {
                    long interArea = (long) inter.width() * (long) inter.height();
                    if (interArea >= lassoArea * 0.45 && interArea > bestOverlap) {
                        bestOverlap = interArea;
                        bestHit = new PdfHit(ref, new Rect(b));
                    }
                }
            }
            return bestHit;
        } catch (Throwable t) {
            Log.w(TAG, "findOverlappingPdfShape skipped: " + t.getMessage());
            return null;
        }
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
     * 원본 PDF 파일의 벡터 데이터(PdfRenderer)에서 올가미로 선택한 영역만 직접 4K 해상도로 렌더링합니다.
     * 화면 픽셀을 늘리는 것이 아니라 벡터 원본에서 직접 그리므로 500%까지 확대해도 인쇄물처럼 선명합니다.
     */
    private void renderVectorPdfLassoAsync(final Activity activity, final PdfHit hit, final List<PointF> wbPoints) {
        mWorkerHandler.post(new Runnable() {
            @Override
            public void run() {
                String savedPath = null;
                int dominantColor = Color.WHITE;
                ParcelFileDescriptor pfd = null;
                PdfRenderer renderer = null;
                PdfRenderer.Page pdfPage = null;
                try {
                    Rect ib = hit.imgBounds;
                    float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
                    float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
                    for (int i = 0; i < wbPoints.size(); i++) {
                        PointF p = wbPoints.get(i);
                        if (p.x < minX) minX = p.x;
                        if (p.y < minY) minY = p.y;
                        if (p.x > maxX) maxX = p.x;
                        if (p.y > maxY) maxY = p.y;
                    }

                    // 올가미 바운딩 박스를 PDF ImageShape 영역과 교차
                    float cl = Math.max(ib.left, minX);
                    float ct = Math.max(ib.top, minY);
                    float cr = Math.min(ib.right, maxX);
                    float cb = Math.min(ib.bottom, maxY);
                    float cropWbW = cr - cl;
                    float cropWbH = cb - ct;
                    if (cropWbW < 20f || cropWbH < 20f) {
                        throw new IllegalStateException("PDF lasso crop too small");
                    }

                    float u0 = (cl - ib.left) / (float) ib.width();
                    float v0 = (ct - ib.top) / (float) ib.height();
                    float u1 = (cr - ib.left) / (float) ib.width();
                    float v1 = (cb - ib.top) / (float) ib.height();

                    if (hit.source.uri != null) {
                        pfd = activity.getContentResolver().openFileDescriptor(hit.source.uri, "r");
                    } else if (hit.source.filePath != null) {
                        pfd = ParcelFileDescriptor.open(new File(hit.source.filePath), ParcelFileDescriptor.MODE_READ_ONLY);
                    }
                    if (pfd == null) throw new IllegalStateException("Cannot reopen PDF source");

                    renderer = new PdfRenderer(pfd);
                    pdfPage = renderer.openPage(hit.source.pageIndex);
                    int pw = pdfPage.getWidth();
                    int ph = pdfPage.getHeight();

                    float pdfLeft = u0 * pw;
                    float pdfTop = v0 * ph;
                    float pdfCropW = Math.max(1f, (u1 - u0) * pw);
                    float pdfCropH = Math.max(1f, (v1 - v0) * ph);

                    // 진짜 4K 벡터 렌더링 해상도 계산 (긴 변 최대 3400px, 32비트 안전 상한 11.5MP)
                    float maxLongEdge = 3400f;
                    float renderScale = maxLongEdge / Math.max(pdfCropW, pdfCropH);
                    int outW = Math.max(1, Math.round(pdfCropW * renderScale));
                    int outH = Math.max(1, Math.round(pdfCropH * renderScale));
                    long maxPixels = 11_500_000L;
                    if ((long) outW * (long) outH > maxPixels) {
                        float shrink = (float) Math.sqrt((double) maxPixels / ((double) outW * (double) outH));
                        outW = Math.max(1, Math.round(outW * shrink));
                        outH = Math.max(1, Math.round(outH * shrink));
                    }

                    float scaleX = outW / pdfCropW;
                    float scaleY = outH / pdfCropH;

                    // 1. 원본 PDF 벡터 페이지에서 선택 영역만 4K 비트맵으로 직접 렌더링
                    Bitmap rawVecBmp = null;
                    FileOutputStream fos = null;
                    try {
                        rawVecBmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
                        Canvas rawCanvas = new Canvas(rawVecBmp);
                        rawCanvas.drawColor(Color.WHITE);

                        Matrix pdfMat = new Matrix();
                        pdfMat.postTranslate(-pdfLeft, -pdfTop);
                        pdfMat.postScale(scaleX, scaleY);
                        pdfPage.render(rawVecBmp, null, pdfMat, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);

                        // 2. 메모리 50% 절감: 두 번째 46MB 비트맵을 할당하지 않고 INVERSE_EVEN_ODD + CLEAR로 인플레이스 마스킹!
                        Path clipPath = new Path();
                        for (int i = 0; i < wbPoints.size(); i++) {
                            PointF p = wbPoints.get(i);
                            float vx = (p.x - cl) * outW / cropWbW;
                            float vy = (p.y - ct) * outH / cropWbH;
                            if (i == 0) clipPath.moveTo(vx, vy);
                            else clipPath.lineTo(vx, vy);
                        }
                        clipPath.close();
                        clipPath.setFillType(Path.FillType.INVERSE_EVEN_ODD);
                        Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                        clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
                        rawCanvas.drawPath(clipPath, clearPaint);

                        // 3. 최빈색 추출 및 무손실 투명 PNG 저장
                        dominantColor = extractDominantColor(rawVecBmp);
                        File outFile = new File(activity.getCacheDir(), "gnfl_lasso_vec4k_" + System.currentTimeMillis() + ".png");
                        fos = new FileOutputStream(outFile);
                        rawVecBmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                        fos.flush();

                        savedPath = outFile.getAbsolutePath();
                        Log.i(TAG, String.format("Native 4K Vector PDF Lasso SUCCESS: page=%d, out=%dx%d, bg=#%06X",
                                hit.source.pageIndex + 1, outW, outH, (dominantColor & 0xFFFFFF)));
                    } finally {
                        try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
                        try { if (rawVecBmp != null && !rawVecBmp.isRecycled()) rawVecBmp.recycle(); } catch (Throwable ignored) {}
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "Vector PDF lasso failed, falling back to PixelCopy: " + t.getMessage());
                } finally {
                    try { if (pdfPage != null) pdfPage.close(); } catch (Throwable ignored) {}
                    try { if (renderer != null) renderer.close(); } catch (Throwable ignored) {}
                    try { if (pfd != null) pfd.close(); } catch (Throwable ignored) {}
                }

                final String finalPath = savedPath;
                final int finalBgColor = dominantColor;
                mUiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (finalPath != null) {
                            createNewPageAndInsert(activity, finalPath, finalBgColor);
                        } else {
                            // PDF 직접 렌더링 실패 시 기존 SurfaceView PixelCopy 방식으로 안전 폴백
                            fallbackCaptureFromDrawingBitmap(activity, wbPoints);
                        }
                    }
                });
            }
        });
    }

    private void fallbackCaptureFromDrawingBitmap(Activity activity, List<PointF> wbPoints) {
        try {
            Field fWb = activity.getClass().getDeclaredField("c");
            fWb.setAccessible(true);
            Object wbView = fWb.get(activity);
            Method mGetBm = wbView.getClass().getMethod("getDrawingBitmap");
            Bitmap bm = (Bitmap) mGetBm.invoke(wbView);
            if (bm != null && !bm.isRecycled()) {
                Bitmap copy = bm.copy(Bitmap.Config.ARGB_8888, false);
                processCapturedBitmapAsync(activity, copy, wbPoints);
                return;
            }
        } catch (Throwable t) {
            Log.e(TAG, "fallbackCaptureFromDrawingBitmap failed", t);
        }
        mIsProcessing = false;
        ToolbarFitHelper.showTopToast(activity, "화면 캡처에 실패했습니다.");
    }

    private void processCapturedBitmapAsync(final Activity activity, final Bitmap screenBmp, final List<PointF> points) {
        mWorkerHandler.post(new Runnable() {
            @Override
            public void run() {
                String savedPath = null;
                int dominantColor = Color.WHITE;
                Bitmap croppedBmp = null;
                Bitmap saveBmp = null;
                FileOutputStream fos = null;
                try {
                    int sw = screenBmp.getWidth();
                    int sh = screenBmp.getHeight();

                    // 1. 올가미 Path 및 바운딩 박스 계산
                    Path lassoPath = new Path();
                    float minX = sw, minY = sh, maxX = 0, maxY = 0;
                    for (int i = 0; i < points.size(); i++) {
                        float px = Math.max(0f, Math.min(sw - 1f, points.get(i).x));
                        float py = Math.max(0f, Math.min(sh - 1f, points.get(i).y));
                        if (i == 0) lassoPath.moveTo(px, py);
                        else lassoPath.lineTo(px, py);
                        if (px < minX) minX = px;
                        if (py < minY) minY = py;
                        if (px > maxX) maxX = px;
                        if (py > maxY) maxY = py;
                    }
                    lassoPath.close();

                    int left = Math.max(0, (int) Math.floor(minX));
                    int top = Math.max(0, (int) Math.floor(minY));
                    int right = Math.min(sw, (int) Math.ceil(maxX));
                    int bottom = Math.min(sh, (int) Math.ceil(maxY));
                    int cropW = right - left;
                    int cropH = bottom - top;

                    if (cropW < 30 || cropH < 30) {
                        mUiHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                mIsProcessing = false;
                                ToolbarFitHelper.showTopToast(activity, "선택 영역이 너무 작습니다.");
                            }
                        });
                        return;
                    }

                    // 2. 올가미 내부 픽셀만 투명 캔버스에 클리핑 추출
                    croppedBmp = Bitmap.createBitmap(cropW, cropH, Bitmap.Config.ARGB_8888);
                    Canvas cropCanvas = new Canvas(croppedBmp);
                    Path shiftedPath = new Path(lassoPath);
                    shiftedPath.offset(-left, -top);
                    cropCanvas.save();
                    cropCanvas.clipPath(shiftedPath);
                    cropCanvas.drawBitmap(screenBmp, new Rect(left, top, right, bottom), new Rect(0, 0, cropW, cropH), null);
                    cropCanvas.restore();
                    screenBmp.recycle();

                    // 3. 선택 영역 내 가장 많이 사용된 색깔(Dominant Color) 히스토그램 분석
                    dominantColor = extractDominantColor(croppedBmp);

                    // 4. 4K 고화질 업스케일링 (긴 변 최대 3840px, 최대 3.0배, 32비트 안전 상한 11MP)
                    int outW = cropW;
                    int outH = cropH;
                    float maxLongEdge = 3840f;
                    int longEdge = Math.max(cropW, cropH);
                    if (longEdge < maxLongEdge) {
                        float upScale = Math.min(3.0f, maxLongEdge / (float) longEdge);
                        outW = Math.max(1, Math.round(cropW * upScale));
                        outH = Math.max(1, Math.round(cropH * upScale));
                        long maxPixels = 11_000_000L;
                        if ((long) outW * (long) outH > maxPixels) {
                            float shrink = (float) Math.sqrt((double) maxPixels / ((double) outW * (double) outH));
                            outW = Math.max(cropW, Math.round(outW * shrink));
                            outH = Math.max(cropH, Math.round(outH * shrink));
                        }
                    }

                    saveBmp = croppedBmp;
                    if (outW > cropW || outH > cropH) {
                        Bitmap upscaled = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
                        Canvas uc = new Canvas(upscaled);
                        Paint upPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
                        uc.drawBitmap(croppedBmp, null, new RectF(0, 0, outW, outH), upPaint);
                        croppedBmp.recycle();
                        croppedBmp = null;
                        saveBmp = upscaled;
                    }
                    Log.i(TAG, String.format("Extracted Dominant Color: #%06X (crop=%dx%d -> 4K upscale=%dx%d)",
                            (dominantColor & 0xFFFFFF), cropW, cropH, outW, outH));

                    // 5. 4K 업스케일링된 올가미 영역을 투명 배경 PNG로 무손실 저장
                    File outFile = new File(activity.getCacheDir(), "gnfl_lasso_" + System.currentTimeMillis() + ".png");
                    fos = new FileOutputStream(outFile);
                    saveBmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                    fos.flush();

                    savedPath = outFile.getAbsolutePath();
                } catch (Throwable t) {
                    Log.e(TAG, "Error processing lasso bitmap", t);
                } finally {
                    try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
                    try { if (saveBmp != null && !saveBmp.isRecycled()) saveBmp.recycle(); } catch (Throwable ignored) {}
                    try { if (croppedBmp != null && !croppedBmp.isRecycled()) croppedBmp.recycle(); } catch (Throwable ignored) {}
                    try { if (!screenBmp.isRecycled()) screenBmp.recycle(); } catch (Throwable ignored) {}
                }

                final String finalPath = savedPath;
                final int finalBgColor = dominantColor;
                mUiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (finalPath == null) {
                            mIsProcessing = false;
                            ToolbarFitHelper.showTopToast(activity, "올가미 이미지 생성에 실패했습니다.");
                        } else {
                            createNewPageAndInsert(activity, finalPath, finalBgColor);
                        }
                    }
                });
            }
        });
    }

    /**
     * 올가미 내부 픽셀(alpha > 200)을 5-bit RGB 버킷으로 양자화해 최빈색을 고속 추출합니다.
     * 32비트 ARM 환경 메모리 절약을 위해 int[] 전체 복사 없이 getPixel 직접 샘플링을 사용합니다.
     */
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

    /**
     * 새 칠판 페이지를 추가하고, 해당 페이지의 무한 캔버스 전체 배경색을 최빈색(bgColor)으로 설정한 뒤
     * 오려낸 올가미 영역 이미지를 배치하고 DrawingThread 렌더링 완료 후 '쓰기' 모드로 전환합니다.
     */
    private void createNewPageAndInsert(final Activity activity, final String imagePath, final int bgColor) {
        try {
            // 1. 새 페이지 추가 버튼 클릭
            View addBtn = findToolbarBtn(activity, "explore_edu_toolbar_add_page");
            if (addBtn != null) {
                addBtn.performClick();
            }

            // 2. 새 페이지 초기화 완료 후 페이지 전체(화면 밖 무한 영역 포함) 배경색을 최빈색으로 설정
            mUiHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    applyInfinitePageBackgroundColor(activity, bgColor);

                    // 3. 배경색 반영 후 presenter.V0로 오려낸 올가미 영역 삽입
                    mUiHandler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                Field fPres = activity.getClass().getDeclaredField("j");
                                fPres.setAccessible(true);
                                Object presenter = fPres.get(activity);
                                if (presenter != null) {
                                    Method mV0 = presenter.getClass().getDeclaredMethod("V0", String.class);
                                    mV0.setAccessible(true);
                                    mV0.invoke(presenter, imagePath);
                                }

                                // 4. V0의 비동기 디코딩 및 DrawingThread(z1.a0 -> v1.I -> WhiteboardView.m)가
                                // 완전히 종료된 뒤(1000ms) 쓰기 모드로 전환하여 v1.g1()의 Bitmap.recycle() 경합(SIGABRT) 원천 방지
                                mUiHandler.postDelayed(new Runnable() {
                                    @Override
                                    public void run() {
                                        fitFullScreenAndSwitchToWrite(activity);
                                        QuickColorBarManager.getInstance().syncWithCurrentPage(activity);
                                        mIsProcessing = false;
                                        ToolbarFitHelper.showTopToast(activity, "✂️ 올가미 영역이 새 페이지에 배치되었습니다!");
                                    }
                                }, 1000);
                            } catch (Throwable t) {
                                Log.e(TAG, "Failed inserting lasso page", t);
                                mIsProcessing = false;
                            }
                        }
                    }, 180);
                }
            }, 450);
        } catch (Throwable t) {
            Log.e(TAG, "Error in createNewPageAndInsert", t);
            mIsProcessing = false;
        }
    }

    /**
     * 현재 페이지의 네이티브 배경(SolidColorBrush)을 지정한 RGB 색으로 변경합니다.
     * 화면에 보이는 영역뿐 아니라 확대/축소/이동 시 나타나는 화면 밖 무한 캔버스 전체에 적용됩니다.
     */
    public static void applyInfinitePageBackgroundColor(Activity activity, int bgColor) {
        try {
            Field fP4a = activity.getClass().getDeclaredField("t");
            fP4a.setAccessible(true);
            Object p4a = fP4a.get(activity);
            if (p4a == null) {
                Log.w(TAG, "PlainWhiteboardActivity.t (p4.a) is null");
                return;
            }
            Method mGetPageMgr = p4a.getClass().getMethod("b");
            Object pageMgr = mGetPageMgr.invoke(p4a);
            if (pageMgr == null) {
                Log.w(TAG, "p4.a.b() (PageManager) is null");
                return;
            }

            Class<?> bgIface = Class.forName("com.seewo.easinote.e4.a.l.h0.b.a");
            Class<?> solidColorBgCls = Class.forName("com.seewo.easinote.p4.e.b.c");
            Constructor<?> ctor = solidColorBgCls.getDeclaredConstructor(int.class);
            ctor.setAccessible(true);
            Object solidBg = ctor.newInstance(bgColor);

            Method mSetBg = pageMgr.getClass().getMethod("f", bgIface);
            mSetBg.invoke(pageMgr, solidBg);
            Log.i(TAG, String.format("Applied infinite page background color: #%06X", (bgColor & 0xFFFFFF)));
        } catch (Throwable t) {
            Log.e(TAG, "Failed to apply infinite page background color", t);
        }
    }

    private void fitFullScreenAndSwitchToWrite(Activity activity) {
        try {
            // 순정 presenter.V0가 2560x1440(16:9) 이미지를 화면에 100% 정상 렌더링하므로
            // ImageShape의 Matrix/resetSize를 건드리지 않고, 바로 판서할 수 있게 '쓰기' 모드만 자동 전환!
            View writeBtn = findToolbarBtn(activity, "explore_edu_toolbar_write");
            if (writeBtn != null && !writeBtn.isSelected()) {
                writeBtn.performClick();
            }
        } catch (Throwable t) {
            Log.w(TAG, "fitFullScreenAndSwitchToWrite warning", t);
        }
    }

    private static View findToolbarBtn(Activity activity, String idName) {
        if (activity == null) return null;
        try {
            int resId = activity.getResources().getIdentifier(idName, "id", "com.seewo.easinote");
            if (resId == 0) {
                resId = activity.getResources().getIdentifier(idName, "id", activity.getPackageName());
            }
            if (resId != 0) {
                return activity.findViewById(resId);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static int dp(Activity act, int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, act.getResources().getDisplayMetrics());
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/LassoFocus.java` (227 lines)

```java
package kr.hs.gnflhs.whiteboard;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Region;
import android.os.Handler;
import android.view.MotionEvent;
import android.view.View;

/** Temporary display layer. All paths are anchored to the board, including after a zoom. */
final class LassoFocus {
    interface Layers { void draw(Canvas canvas); }

    private final Path outline = new Path();
    private final Path outside = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] point = new float[2];
    private Region selectedPixels;
    private int pointer = -1;
    private int color;
    private volatile int generation;

    /** 완성된 올가미의 선택 상태. 원본 PDF를 그릴 때 바깥만 가리는 가벼운 불변 데이터. */
    static final class Mask {
        private final Path outside;
        final int color;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        Mask(Path existingOutside, int backgroundColor) {
            outside = new Path(existingOutside);
            color = backgroundColor;
            fill.setColor(color);
            fill.setStyle(Paint.Style.FILL);
        }
        void draw(Canvas canvas) {
            // 60fps 페이지 렌더링에서 Paint 객체를 매 프레임 만들지 않는다.
            canvas.drawPath(outside, fill);
        }
        void drawTransformed(Canvas canvas, Matrix boardToPreview) {
            Path mapped = new Path();
            outside.transform(boardToPreview, mapped);
            canvas.drawPath(mapped, fill);
        }
    }

    Mask snapshotMask() { return isActive() ? new Mask(outside, color) : null; }

    boolean isActive() { return selectedPixels != null; }

    void clipInterior(Canvas canvas) {
        canvas.clipPath(interior);
    }

    private final Path interior = new Path();

    void clear() {
        generation++;
        selectedPixels = null;
        outside.rewind();
        interior.rewind();
        cancelDrag();
    }

    void cancelDrag() {
        pointer = -1;
        outline.rewind();
    }

    private void append(float x, float y, Matrix inverse, boolean first) {
        point[0] = x;
        point[1] = y;
        inverse.mapPoints(point);
        if (first) outline.moveTo(point[0], point[1]);
        else outline.lineTo(point[0], point[1]);
    }

    boolean drag(MotionEvent event, Matrix inverse, Matrix viewport, int width, int height) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            cancelDrag();
            pointer = event.getPointerId(0);
            outline.setFillType(Path.FillType.EVEN_ODD);
            append(event.getX(), event.getY(), inverse, true);
            return false;
        }
        if (action == MotionEvent.ACTION_CANCEL || event.getPointerCount() != 1) {
            cancelDrag();
            return false;
        }
        if (pointer != event.getPointerId(0) ||
                (action != MotionEvent.ACTION_MOVE && action != MotionEvent.ACTION_UP)) return false;
        for (int i = 0; i < event.getHistorySize(); i++)
            append(event.getHistoricalX(i), event.getHistoricalY(i), inverse, false);
        append(event.getX(), event.getY(), inverse, false);
        if (action != MotionEvent.ACTION_UP) return false;

        pointer = -1;
        outline.close();
        Path screenPath = new Path();
        outline.transform(viewport, screenPath);
        Region region = new Region();
        if (!region.setPath(screenPath, new Region(0, 0, width, height))) return false;
        selectedPixels = region;
        interior.set(outline);
        outside.set(outline);
        outside.setFillType(Path.FillType.INVERSE_EVEN_ODD);
        return true;
    }

    /**
     * v2.11: 원본 방식은 선택 영역 크기의 전체 비트맵 및 수백만 개 int[]를 정렬했으며
     * 구형 Android 11 기기에서 ANR/OOM을 유발할 수 있었다.
     * 최대 512px로 축소 렌더링하고 고정 간격 표본만 집계한다.
     */
    void measure(View view, int boardColor, Matrix viewport, Layers layers, Handler worker,
                 Runnable onMeasured) {
        final int ticket = ++generation;
        final Region region = selectedPixels;
        if (region == null || region.isEmpty()) { if (onMeasured != null) view.post(onMeasured); return; }
        final android.graphics.Rect bounds = region.getBounds();
        if (bounds.isEmpty()) { if (onMeasured != null) view.post(onMeasured); return; }
        color = boardColor;
        final float ratio = Math.min(1f,512f / Math.max(bounds.width(),bounds.height()));
        final int w = Math.max(1,Math.round(bounds.width()*ratio));
        final int h = Math.max(1,Math.round(bounds.height()*ratio));
        Bitmap image = null;
        try {
            image = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(image);
            canvas.scale(ratio,ratio);
            canvas.translate(-bounds.left,-bounds.top);
            canvas.concat(viewport);
            canvas.drawColor(boardColor);
            layers.draw(canvas);
        } catch (OutOfMemoryError | RuntimeException e) {
            if (image != null) image.recycle();
            if (onMeasured != null) view.post(onMeasured);
            return;
        }
        final Bitmap snapshot = image;
        if (worker == null) {
            snapshot.recycle();
            if (onMeasured != null) view.post(onMeasured);
            return;
        }
        boolean posted = worker.post(() -> {
            try {
                if (ticket != generation) return;
                int result = sampledMostFrequent(snapshot,region,bounds,ratio,boardColor);
                view.post(() -> {
                    if (ticket == generation) {
                        color = result;
                        view.invalidate();
                        if (onMeasured != null) onMeasured.run();
                    }
                });
            } catch (RuntimeException e) {
                // 저장소/그림 처리 오류가 앱을 종료시키지 않도록 기존 칠판색을 사용한다.
                if (onMeasured != null) view.post(() -> {
                    if (ticket == generation) onMeasured.run();
                });
            } finally { snapshot.recycle(); }
        });
        if (!posted) {
            snapshot.recycle();
            if (onMeasured != null) view.post(onMeasured);
        }
    }

    private static int sampledMostFrequent(Bitmap bitmap, Region region,
            android.graphics.Rect bounds, float ratio, int fallback) {
        int width = bitmap.getWidth(), height = bitmap.getHeight();
        int step = Math.max(1, (int)Math.ceil(Math.max(width,height) / 256.0));
        DominantColor colorSamples = new DominantColor();
        for (int y = step/2; y < height; y += step) {
            for (int x = step/2; x < width; x += step) {
                int screenX = bounds.left + (int)((x + .5f) / ratio);
                int screenY = bounds.top + (int)((y + .5f) / ratio);
                if (!region.contains(screenX, screenY)) continue;
                colorSamples.add(bitmap.getPixel(x,y));
            }
        }
        return colorSamples.result(fallback);
    }

    /** 새 페이지 배경색. 이미 복사한 스냅샷에서 올가미 내부만 최대 65536점 분석한다. */
    int backgroundFromSnapshot(Bitmap snapshot, float ratio, int fallback) {
        Region region = selectedPixels;
        if (region == null || region.isEmpty() || ratio <= 0) return fallback;
        android.graphics.Rect bounds = region.getBounds();
        final int w = snapshot.getWidth(), h = snapshot.getHeight();
        int left = Math.max(0, (int)Math.floor(bounds.left * ratio));
        int right = Math.min(w, (int)Math.ceil(bounds.right * ratio));
        int top = Math.max(0, (int)Math.floor(bounds.top * ratio));
        int bottom = Math.min(h, (int)Math.ceil(bounds.bottom * ratio));
        int step = Math.max(1, (int)Math.ceil(Math.sqrt((double)(right-left)*(bottom-top)/65536.0)));
        DominantColor samples = new DominantColor();
        for (int y = top; y < bottom; y += step) {
            for (int x = left; x < right; x += step) {
                if (!region.contains((int)((x + .5f) / ratio), (int)((y + .5f) / ratio)))
                    continue;
                samples.add(snapshot.getPixel(x,y));
            }
        }
        return samples.result(fallback);
    }

    void draw(Canvas canvas, float zoom) {
        if (isActive()) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            canvas.drawPath(outside, paint);
        } else if (pointer != -1) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(Color.DKGRAY);
            paint.setStrokeWidth(4f / zoom);
            canvas.drawPath(outline, paint);
            paint.setColor(Color.WHITE);
            paint.setStrokeWidth(2f / zoom);
            canvas.drawPath(outline, paint);
        }
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/LassoOverlayView.java` (117 lines)

```java
package kr.hs.gnflhs.whiteboard;

import android.content.Context;
import android.graphics.*;
import android.util.TypedValue;
import android.view.View;

import java.util.List;

/**
 * GNFL NOTE V1.3 - 올가미 툴 실시간 선택 오버레이 뷰
 * 
 * 올가미 모드 활성화 시 상단에 안내 배너를 표시하고,
 * 드래그하는 동안 점선 테두리와 반투명 채우기로 선택 영역을 실시간 시각화합니다.
 */
public class LassoOverlayView extends View {
    private final Paint mStrokePaint;
    private final Paint mFillPaint;
    private final Paint mBannerBgPaint;
    private final Paint mBannerTextPaint;

    private final Path mLassoPath = new Path();
    private boolean mActiveMode = false;
    private boolean mHasPath = false;

    public LassoOverlayView(Context context) {
        super(context);

        mStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mStrokePaint.setColor(Color.parseColor("#0EA5E9"));
        mStrokePaint.setStyle(Paint.Style.STROKE);
        mStrokePaint.setStrokeWidth(dp(3));
        mStrokePaint.setStrokeCap(Paint.Cap.ROUND);
        mStrokePaint.setStrokeJoin(Paint.Join.ROUND);
        mStrokePaint.setPathEffect(new DashPathEffect(new float[] { dp(10), dp(6) }, 0));

        mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mFillPaint.setColor(Color.argb(48, 14, 165, 233));
        mFillPaint.setStyle(Paint.Style.FILL);

        mBannerBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mBannerBgPaint.setColor(Color.argb(220, 15, 23, 42));
        mBannerBgPaint.setStyle(Paint.Style.FILL);

        mBannerTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mBannerTextPaint.setColor(Color.WHITE);
        mBannerTextPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 15, context.getResources().getDisplayMetrics()));
        mBannerTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
        mBannerTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    public void setActiveMode(boolean active) {
        mActiveMode = active;
        if (!active) {
            mLassoPath.reset();
            mHasPath = false;
        }
        postInvalidate();
    }

    public void updatePath(List<PointF> points) {
        mLassoPath.reset();
        if (points != null && points.size() >= 2) {
            PointF p0 = points.get(0);
            mLassoPath.moveTo(p0.x, p0.y);
            for (int i = 1; i < points.size(); i++) {
                PointF pi = points.get(i);
                mLassoPath.lineTo(pi.x, pi.y);
            }
            mHasPath = true;
        } else {
            mHasPath = false;
        }
        postInvalidate();
    }

    public void clearPath() {
        mLassoPath.reset();
        mHasPath = false;
        postInvalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!mActiveMode) return;

        // 1. 선택 중인 올가미 영역 표시
        if (mHasPath) {
            Path closedPreview = new Path(mLassoPath);
            closedPreview.close();
            canvas.drawPath(closedPreview, mFillPaint);
            canvas.drawPath(closedPreview, mStrokePaint);
        }

        // 2. 상단 중앙 올가미 모드 안내 배너
        String msg = "✂️ 올가미 모드: 오려낼 영역을 드래그하세요 (버튼 재클릭 시 취소)";
        float textW = mBannerTextPaint.measureText(msg);
        float padH = dp(18);
        float padV = dp(10);
        float boxW = textW + padH * 2f;
        float boxH = dp(40);
        float cx = getWidth() * 0.5f;
        float top = dp(42);
        RectF pill = new RectF(cx - boxW * 0.5f, top, cx + boxW * 0.5f, top + boxH);
        canvas.drawRoundRect(pill, dp(20), dp(20), mBannerBgPaint);

        Paint.FontMetrics fm = mBannerTextPaint.getFontMetrics();
        float textY = pill.centerY() - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(msg, cx, textY, mBannerTextPaint);
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/LassoSessionPolicy.java` (19 lines)

```java
package kr.hs.gnflhs.whiteboard;

/** Pure mode policy: independently testable without Android classes. */
final class LassoSessionPolicy {
    static final int KEEP = 0;
    static final int DISCARD = 1;
    static final int NEW_PAGE = 2;

    static int normalize(int value) {
        return value >= KEEP && value <= NEW_PAGE ? value : KEEP;
    }
    static boolean createNewPageOnSelect(int mode) {
        return mode == NEW_PAGE;
    }
    static boolean keepInkOnFinish(int mode) {
        return mode == KEEP;
    }
    private LassoSessionPolicy() {}
}
```

## `src/kr/hs/gnflhs/whiteboard/MainActivity.java` (3212 lines)

```java
package kr.hs.gnflhs.whiteboard;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ImageButton;
import android.widget.PopupWindow;
import android.widget.SeekBar;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * GNFLHS 전자칠판 v2.19.0 (v2.16.0 안정판 기반 + 고속펜 실험 + 숨김 메뉴)
 *
 * 변경 내용:
 * 1. 명시적으로 지우개를 선택했을 때 실제 삭제 폭과 동일한 커서를 접촉 지점에 표시.
 * 2. 두 손가락이 확대/이동 후보 또는 실행 상태일 때 두 접촉 위치에 인식 원 표시.
 * 3. 손가락을 가만히 댔다는 이유만으로 지우개로 바꾸거나 이전 획을 제거하지 않음.
 * 4. 첫 접촉의 폭이 손바닥으로 측정되면 기존처럼 즉시 지우개로 분류.
 *    (접촉 크기가 펜촉과 동일하게 보고되는 하드웨어는 소프트웨어만으로 구분 불가.)
 * 5. 기본 필기 Path / 캐시 / 예측 렌더링 경로는 변경하지 않음.
 * 6. 지우개 지름은 화면 짧은 변에 비례하며 현재 줌 배율로 나누어 적용.
 * 7. 네 가지 그리기 도구를 1초 누르면 크기 팝업 표시, 도구별 크기 영구 저장.
 * 8. 전체삭제는 지우개 오른쪽으로 이동, 공용 굵기 버튼 제거.
 * 9. 보정펜/형광펜 크기 팝업에 독립 1~4단계 곡선 보정 강도.
 * 10. 획을 그리다 350ms 멈추면 선/원/회전 직사각형을 인식하며, 직선은
 *     펜을 떼지 않고 끝점을 끌어 수평/수직으로 스냅할 수 있다.
 * 11. 기본 빠른펜의 비트맵 캐시/입력 예측은 변경하지 않는다.
 * 12. 보정펜/형광펜은 독립된 8단계 거리 기반 적응형 스플라인을 획 완료 시 적용한다.
 * 13. 지우개에 화면 좌표 고정 십자선을 표시하고 길이/표시 여부를 독립 저장한다.
 * 14. 팝업의 긴 설명 문장을 제거하고 항목별 ⓘ 툴팁으로 제공한다.
 * 15. 넓은 접촉일 때 손바닥 영역의 최상단을 추정하여 지우개 중심을 위쪽에 배치한다.
 *     삭제 경로와 화면 지우개 원은 같은 좌표를 사용한다. 일반 손가락은 중앙 지우개 유지.
 * 16. 모든 획 추가·전체삭제를 하나의 편집 기록 스택에서 처리해 전체삭제 후 실행취소/재실행 지원.
 * 17. 버전 업그레이드 시 과거 PEN, 보정펜, 형광펜, PDF 및 줌 처리 경로 유지.
 * 18. 빠른펜의 스마트 보정은 기본 OFF: OFF일 때 v2.8.0 필기 처리 경로를 유지한다.
 * 19. ON이면 손을 움직이는 동안 기존 64구간 비트맵·tip 예측을 사용하며,
 *     정지 시에만 원/사각형/직선/강한 스플라인을 계산한다.
 * 20. 직선은 정지 후 전체 이동, 곡선/닫힌 도형은 즉시 확정. 그 상태에서 다시 움직이면 다음 획이 시작된다.
 * 21. PDF 불러오기는 독립 자체 탐색기로 이동, 목록은 별도 스레드에서 안전하게 조회한다.
 * 22. 올가미 버튼을 1초 길게 누르면: 새 판서 유지/새 판서 취소/다음 페이지로 저장.
 * 23. 올가미 시작 직전의 획+실행취소 이력을 체크포인트로 저장하고 안전하게 복원한다.
 * 24. 새 페이지는 원본 PDF를 수정하지 않는 앱 내부 페이지이다. 화면 스냅샷은 제한된 해상도로 만든다.
 * 25. PDF 페이지 사이에 앱 내부 페이지를 삽입할 수 있으며 페이지 이동 시 PDF 원본 번호를 유지한다.
 * 26. v2.12: PDF 파일은 실제 작동했던 시스템 ACTION_OPEN_DOCUMENT를 사용한다.
 *     앱 전용 파일 탐색기와 폴더 접근 권한 요청은 실행하지 않는다.
 * 27. 올가미는 1초 길게 누르기로 기본 모드를 한 번 설정하고 계속 재사용한다.
 *     판서 유지/삭제는 완료 클릭 시 적용하고, 새 페이지는 선택 종료 직후 자동 삽입.
 * 28. 새 판서 페이지의 선택 영역 바깥은 선택 안쪽의 대표 배경색으로 채운다.
 * 29. v2.16: 이미지 캡처/재렌더링 없이 PDF 페이지 참조와 기존 올가미 가림 경로만 복제한다.
 * 30. 복제 페이지는 원본 필기를 복사하지 않고 독립적인 필기를 기록한다.
 * 31. 페이지를 다시 열어도 가림 경로를 유지하며, 올가미의 기존 색상 분석 결과를 그대로 쓴다.
 * 32. [v2.19 실험] PEN 도구 설정에서 기존펜/고속펜을 선택 가능. 기존펜은 변경하지 않음.
 *     고속펜은 v2.18 목탄펜처럼 실측 좌표 사이를 즉시 inkCanvas에 선분으로 남기되
 *     질감, 1 Euro 보정, 스탬프 생성, 별도 Bitmap/Shader 등은 사용하지 않는다.
 * 33. 고속펜은 실험용이며 자동으로 속도 향상을 보장하지 않는다. 되돌리기·지우개는 기존 획 기록을 사용.
 * 34. 툴바 오른쪽 고정 삼선 메뉴로 앱 종료/배경색/배경선 설정을 이동.

 */
public class MainActivity extends Activity {

    private static final String TAG = "GNFLHS_Whiteboard";
    private static final int REQUEST_CODE_PICK_PDF = 1001;
    // 시스템 문서 선택기만 사용한다. 폴더 전체 접근을 요구하지 않는다.

    private FrameLayout rootLayout;
    private NativeBoardView boardView;
    private HorizontalScrollView toolbarScrollView;
    private LinearLayout bottomToolbar;
    private PagePicker pagePicker;
    private TextView txtPageIndicator;
    private View btnPrevPage;
    private View btnNextPage;
    private View btnAddBlankPage;
    private View btnPdfList;
    private View btnClosePdf;

    private View btnToolHand;
    private View btnToolPen;
    private View btnToolSmooth;
    private View btnToolHighlighter;
    private View btnToolEraser;
    private View btnToolLasso;
    private TextView focusDoneButton;
    private ToolMode focusPen = ToolMode.PEN;
    private View btnMoreMenu;
    private PopupWindow morePopup;
    private PopupWindow toolSizePopup;
    private PopupWindow lassoActionsPopup;
    // 1초 길게 누르기는 실행 명령이 아닌 기본 모드 선택이며 앱 재실행 후에도 유지된다.
    private int lassoMode = LassoSessionPolicy.KEEP;
    // 집중 세션 도중 사용자가 기본 모드를 바꾸더라도 현재 세션의 의미는 바뀌지 않는다.
    private int activeLassoMode = LassoSessionPolicy.KEEP;
    private PopupWindow settingHelpPopup;
    private final Handler settingHelpHandler = new Handler(Looper.getMainLooper());
    private final Runnable dismissSettingHelp = () -> {
        if (settingHelpPopup != null) {
            settingHelpPopup.dismiss();
            settingHelpPopup = null;
        }
    };

    private PdfRenderer pdfRenderer;
    private Uri documentUri;
    private final android.os.HandlerThread pdfThread = new android.os.HandlerThread("PdfDetail");
    private Handler pdfWorker;
    private volatile int detailVersion;
    private int currentPage = 0;
    private int totalPages = 0;
    private Bitmap currentPdfBitmap;
    private RectF pdfDestRect = new RectF();
    // [v2.11] 화면상의 페이지 순서와 원본 PDF 페이지 번호를 분리한다.
    // pdfIndex == -1이면 앱 내부 판서 페이지(원본 PDF는 수정되지 않음).
    private static final class PageSlot {
        final int pdfIndex;
        final Bitmap noteImage;
        // 기존 올가미의 완성된 가림 상태만 보관. Bitmap이나 기존 판서는 복제하지 않는다.
        final ArrayList<LassoFocus.Mask> lassoMasks;
        ArrayList<NativeBoardView.Stroke> strokes = new ArrayList<>();
        PageSlot(int pdfIndex, Bitmap noteImage) {
            this(pdfIndex, noteImage, new ArrayList<LassoFocus.Mask>());
        }
        PageSlot(int pdfIndex, Bitmap noteImage, ArrayList<LassoFocus.Mask> masks) {
            this.pdfIndex = pdfIndex;
            this.noteImage = noteImage;
            this.lassoMasks = new ArrayList<>(masks);
        }
        boolean isNote() { return pdfIndex < 0; }
    }
    private final ArrayList<PageSlot> pages = new ArrayList<>();

    private int[] boardColors = {0xFF0F172A, 0xFF143326, 0xFFFFFFFF};
    private int currentBoardIdx = 0;

    public enum ToolMode { HAND, PEN, SMOOTH, HIGHLIGHTER, ERASER, LASSO }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // [필기감 최우선] 시스템 렉 방지를 위한 고정 모드 설정
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        applyImmersiveMode();

        lassoMode = LassoSessionPolicy.normalize(getSharedPreferences("lasso_settings", MODE_PRIVATE)
                .getInt("mode", LassoSessionPolicy.KEEP));
        pdfThread.start();
        pdfWorker = new Handler(pdfThread.getLooper());
        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(boardColors[currentBoardIdx]);

        // EB-86 하드웨어 최적화 뷰 생성
        boardView = new NativeBoardView(this, boardColors[currentBoardIdx]);
        boardView.focusChanged = () -> {
            if (boardView.focus.isActive() &&
                    LassoSessionPolicy.createNewPageOnSelect(activeLassoMode)) {
                // 올가미 UP 이벤트가 완료된 뒤 별도 UI 작업에서 새 페이지를 생성한다.
                // 필기 MOVE 경로에는 이미지 생성/파일 작업을 추가하지 않는다.
                boardView.post(() -> {
                    if (boardView.focus.isActive() &&
                            LassoSessionPolicy.createNewPageOnSelect(activeLassoMode))
                        createLassoNotePage();
                });
            } else {
                selectTool(focusPen);
                updateFocusDoneButton();
            }
        };
        boardView.focusWorker = new Handler(pdfThread.getLooper());
        boardView.viewportSettled = this::requestPdfDetail;
        pages.add(new PageSlot(-1, null)); // PDF가 없더라도 첫 번째 판서 페이지는 존재
        rootLayout.addView(boardView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        toolbarScrollView = new HorizontalScrollView(this);
        toolbarScrollView.setHorizontalScrollBarEnabled(false);
        bottomToolbar = createFloatingToolbar();
        toolbarScrollView.addView(bottomToolbar, new FrameLayout.LayoutParams(-2, dp(58)));

        // 삼선 메뉴는 스크롤 영역 밖에 고정한다. 가로가 짧아도 메뉴가 사라지지 않는다.
        FrameLayout.LayoutParams tbParams = new FrameLayout.LayoutParams(-1, dp(58));
        tbParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        tbParams.setMargins(dp(12), 0, dp(12), dp(14));
        LinearLayout dock = new LinearLayout(this);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setBackground(createButtonBg(0xFA1E293B));
        dock.addView(createPdfPagerBar());
        dock.addView(toolbarScrollView, new LinearLayout.LayoutParams(0, -1, 1f));
        btnMoreMenu = createIconButton(R.drawable.ic_menu, "추가 메뉴: 배경색 · 배경선 · 앱 종료", 0x33475569,
                v -> showMorePopup(v));
        dock.addView(btnMoreMenu);
        rootLayout.addView(dock, tbParams);

        // 집중 공간에서는 툴바를 찾아가지 않아도 오른쪽 위에서 바로 작업을 마칠 수 있다.
        focusDoneButton = new TextView(this);
        focusDoneButton.setText("✓  완료");
        focusDoneButton.setTextColor(Color.WHITE);
        focusDoneButton.setTextSize(16);
        focusDoneButton.setGravity(Gravity.CENTER);
        focusDoneButton.setPadding(dp(18),0,dp(18),0);
        focusDoneButton.setBackground(settingRoundedBg(0xFF047857,16,0xFF34D399));
        focusDoneButton.setOnClickListener(v -> finishLassoSession());
        focusDoneButton.setVisibility(View.GONE);
        FrameLayout.LayoutParams doneLp = new FrameLayout.LayoutParams(-2,dp(48),Gravity.TOP|Gravity.RIGHT);
        doneLp.setMargins(dp(20),dp(18),dp(20),0);
        rootLayout.addView(focusDoneButton,doneLp);

        setContentView(rootLayout);
        setToolHint(btnToolPen,boardView.isHighSpeedPenEnabled()
                ? "고속펜 (실험) · 길게 눌러 변경" : "빠른펜 · 길게 눌러 변경");
        checkStoragePermissions();
        handleIncomingIntent(getIntent());
    }

    private void checkStoragePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                if (!Environment.isExternalStorageManager()) {
                    try {
                        Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                        intent.setData(Uri.parse("package:" + getPackageName()));
                        startActivity(intent);
                    } catch (Exception e) {
                        Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                        startActivity(intent);
                    }
                }
            } catch (Exception ignored) {}
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                        android.Manifest.permission.READ_EXTERNAL_STORAGE,
                        android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                }, 100);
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
        String action = intent.getAction();
        if (Intent.ACTION_VIEW.equals(action) || Intent.ACTION_EDIT.equals(action)) {
            final Uri data = intent.getData();
            if (data != null && boardView != null) {
                boardView.post(() -> loadPdfFromUri(data));
            }
        }
    }

    private void applyImmersiveMode() {
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersiveMode();
    }

    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }

    private LinearLayout createFloatingToolbar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12), dp(4), dp(12), dp(4));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF01E293B);
        bg.setCornerRadius(dp(30));
        bg.setStroke(dp(1), 0x33FFFFFF);
        bar.setBackground(bg);

        // [필기감 최우선] Hand 모드 도구 추가 (이동 및 확대 전용)
        btnToolHand = createIconButton(R.drawable.ic_hand, "이동 및 확대 (Hand)", 0x33475569, v -> selectTool(ToolMode.HAND));
        btnToolPen = createIconButton(R.drawable.ic_pen, "빠른펜 (Pen)", 0x882563EB, v -> selectTool(ToolMode.PEN));
        btnToolSmooth = createIconButton(R.drawable.ic_ruler, "보정펜 (Smooth)", 0x33475569, v -> selectTool(ToolMode.SMOOTH));
        btnToolHighlighter = createIconButton(R.drawable.ic_highlighter, "형광펜", 0x33475569, v -> selectTool(ToolMode.HIGHLIGHTER));
        btnToolEraser = createIconButton(R.drawable.ic_eraser, "지우개", 0x33475569, v -> selectTool(ToolMode.ERASER));
        btnToolLasso = createIconButton(R.drawable.ic_lasso, "올가미 집중 영역 선택", 0x33475569, v -> toggleLassoFocus());
        installLassoLongPress(btnToolLasso);

        // [v2.5.0] 짧게 눌러 선택, 1초간 눌러 각 도구만의 크기 조절 창을 연다.
        installToolSizeLongPress(btnToolPen, ToolMode.PEN);
        installToolSizeLongPress(btnToolSmooth, ToolMode.SMOOTH);
        installToolSizeLongPress(btnToolHighlighter, ToolMode.HIGHLIGHTER);
        installToolSizeLongPress(btnToolEraser, ToolMode.ERASER);

        bar.addView(btnToolHand);
        bar.addView(btnToolPen);
        bar.addView(btnToolSmooth);
        bar.addView(btnToolHighlighter);
        bar.addView(btnToolEraser);
        // [v2.5.0] 기존 맨 끝의 전체삭제 버튼을 지우개 바로 오른쪽으로 이동.
        bar.addView(createIconButton(R.drawable.ic_delete, "화면 전체 삭제", 0x88DC2626,
                v -> boardView.clearCurrentPage()));
        bar.addView(btnToolLasso);
        addDivider(bar);

        int[] colors = {0xFFFFFFFF, 0xFFF59E0B, 0xFFEF4444, 0xFF38BDF8, 0xFF10B981, 0xFFF97316, 0xFFA855F7, 0xFF000000};
        String[] colorNames = {"흰색","노란색","빨간색","하늘색","초록색","주황색","보라색","검은색"};
        int colorIndex = 0;
        for (int c : colors) {
            Button cb = new Button(this);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(30), dp(30));
            p.setMargins(dp(3), 0, dp(3), 0);
            cb.setLayoutParams(p);
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL); dot.setColor(c); dot.setStroke(dp(1), 0x44FFFFFF);
            cb.setBackground(dot);
            setToolHint(cb, colorNames[colorIndex++] + " 펜");
            cb.setOnClickListener(v -> {
                boardView.setColor(c);
                if (boardView.currentTool == ToolMode.ERASER || boardView.currentTool == ToolMode.HAND) selectTool(ToolMode.PEN);
            });
            bar.addView(cb);
        }
        addDivider(bar);

        // [v2.5.0] 공용 굵기 버튼을 없앴다. 크기는 위 네 도구의 1초 길게 누르기에서 조절.

        bar.addView(createIconButton(R.drawable.ic_undo, "실행 취소", 0x33475569, v -> boardView.undo()));
        bar.addView(createIconButton(R.drawable.ic_redo, "다시 실행", 0x33475569, v -> boardView.redo()));
        bar.addView(createIconButton(R.drawable.ic_zoom_reset, "100% 복구", 0x33475569, v -> { selectTool(ToolMode.HAND); boardView.resetZoom(); }));
        bar.addView(createIconButton(R.drawable.ic_save, "이미지 저장", 0x88059669, v -> saveBoardToGallery()));
        // 배경색/배경선/종료는 오른쪽 고정 삼선 메뉴에만 둔다.

        return bar;
    }

    /** 오른쪽 삼선 메뉴. 필기 뷰 위에서 열리지만 필기 입력 처리 코드는 건드리지 않는다. */
    private void showMorePopup(View anchor) {
        if (morePopup != null && morePopup.isShowing()) { morePopup.dismiss(); return; }
        if (toolSizePopup != null) toolSizePopup.dismiss();
        if (lassoActionsPopup != null) lassoActionsPopup.dismiss();
        dismissSettingHelp.run();

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(10),dp(10),dp(10),dp(10));
        panel.setBackground(settingRoundedBg(0xFF172537,16,0xFF43556C));

        TextView heading = new TextView(this);
        heading.setText("추가 메뉴");
        heading.setTextColor(0xFFE2E8F0);
        heading.setTypeface(null,android.graphics.Typeface.BOLD);
        heading.setTextSize(15);
        heading.setPadding(dp(12),dp(8),dp(8),dp(10));
        panel.addView(heading);

        TextView bg = addMoreItem(panel, R.drawable.ic_palette, "배경색 바꾸기", 0xFFDFE8F3);
        TextView grid = addMoreItem(panel, R.drawable.ic_grid,
                boardView.isGridEnabled() ? "배경선 끄기" : "배경선 켜기", 0xFFDFE8F3);
        TextView clearAll = addMoreItem(panel, R.drawable.ic_delete, "페이지 전체 지우기", 0xFFFCA5A5);
        TextView exit = addMoreItem(panel, R.drawable.ic_close, "앱 종료", 0xFFFDA4AF);

        final int popupWidth = Math.min(dp(250),getResources().getDisplayMetrics().widthPixels-dp(24));
        final int popupHeight = dp(295);
        PopupWindow popup = new PopupWindow(panel,popupWidth,popupHeight,true);
        popup.setBackgroundDrawable(settingRoundedBg(0xFF172537,16,0xFF43556C));
        popup.setOutsideTouchable(true);
        popup.setElevation(dp(14));
        popup.setOnDismissListener(() -> { if (morePopup == popup) morePopup=null; });
        morePopup=popup;
        bg.setOnClickListener(v -> { popup.dismiss(); cycleBoardTheme(); });
        grid.setOnClickListener(v -> { popup.dismiss(); boardView.toggleGrid(); });
        clearAll.setOnClickListener(v -> {
            popup.dismiss();
            boardView.clearCurrentPage();
            Toast.makeText(this, "현재 페이지 판서를 모두 지웠습니다 (되돌리기 가능)", Toast.LENGTH_SHORT).show();
        });
        exit.setOnClickListener(v -> { popup.dismiss(); confirmAppExit(); });
        int[] anchorPos = new int[2];
        anchor.getLocationOnScreen(anchorPos);
        int sw=getResources().getDisplayMetrics().widthPixels;
        int sh=getResources().getDisplayMetrics().heightPixels;
        int x=Math.max(dp(8),Math.min(anchorPos[0]+anchor.getWidth()-popupWidth,sw-popupWidth-dp(8)));
        int y=Math.max(dp(8),Math.min(anchorPos[1]-popupHeight-dp(8),sh-popupHeight-dp(8)));
        popup.showAtLocation(rootLayout,Gravity.TOP|Gravity.LEFT,x,y);
    }

    private TextView addMoreItem(LinearLayout panel,int icon,String title,int textColor) {
        TextView item = new TextView(this);
        item.setText(title);
        item.setTextColor(textColor);
        item.setTextSize(16);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setCompoundDrawablesWithIntrinsicBounds(icon,0,0,0);
        item.setCompoundDrawablePadding(dp(16));
        item.setPadding(dp(12),0,dp(12),0);
        item.setBackground(settingRoundedBg(0xFF25374D,10,0xFF33465F));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(51));
        lp.bottomMargin=dp(6);
        panel.addView(item,lp);
        return item;
    }

    private void confirmAppExit() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("앱 종료")
                .setMessage("전자칠판 필기앱을 종료할까요? 저장하지 않은 판서는 사라질 수 있습니다.")
                .setNegativeButton("취소",(d,w) -> d.dismiss())
                .setPositiveButton("종료",(d,w) -> finish())
                .show();
    }

    /**
     * [v2.5.0] 기본 Android long click(약 0.5초) 대신 1000ms를 직접 측정한다.
     * 필기 이벤트와 무관한 툴바 영역에서만 타이머를 사용하므로 판서 지연에 영향이 없다.
     * 스크롤/드래그/취소는 타이머를 취소하고, 길게 누른 뒤 ACTION_UP 클릭은 막는다.
     */
    private void installToolSizeLongPress(View button, ToolMode mode) {
        final Handler handler = new Handler(Looper.getMainLooper());
        final int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        button.setOnTouchListener(new View.OnTouchListener() {
            private float downX, downY;
            private boolean canceled, popupOpened;
            private final Runnable openPopup = () -> {
                if (canceled || !button.isAttachedToWindow()) return;
                popupOpened = true;
                button.setPressed(false);
                selectTool(mode);
                showToolSizePopup(button, mode);
            };
            @Override public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        handler.removeCallbacks(openPopup);
                        downX = event.getX(); downY = event.getY();
                        canceled = false; popupOpened = false;
                        v.setPressed(true);
                        handler.postDelayed(openPopup, 1000L);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.abs(event.getX() - downX) > slop
                                || Math.abs(event.getY() - downY) > slop) {
                            canceled = true;
                            handler.removeCallbacks(openPopup);
                            v.setPressed(false);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        handler.removeCallbacks(openPopup);
                        v.setPressed(false);
                        // 시스템의 긴 누르기 뒤 click 발행을 방지한다.
                        if (!canceled && !popupOpened) v.performClick();
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        canceled = true;
                        handler.removeCallbacks(openPopup);
                        v.setPressed(false);
                        return true;
                    default:
                        return true;
                }
            }
        });
        // 접근성 서비스의 long-click 동작도 동일한 크기 창에 연결한다.
        button.setOnLongClickListener(v -> {
            selectTool(mode);
            showToolSizePopup(button, mode);
            return true;
        });
    }

    /**
     * [v2.7.0] 설정 창: 필요한 컨트롤만 보여 주고 장문의 도움말은 ⓘ 툴팁으로 이동한다.
     * 설정은 도구별 SharedPreferences에 저장하며, 창 바깥을 누르면 닫힌다.
     */
    private void showToolSizePopup(View anchor, ToolMode mode) {
        dismissSettingHelp.run();
        if (toolSizePopup != null) { toolSizePopup.dismiss(); toolSizePopup = null; }
        final int min, max;
        switch (mode) {
            case ERASER: min = 25; max = 250; break;
            case HIGHLIGHTER: min = 4; max = 72; break;
            default: min = 1; max = 40; break;
        }
        final String name;
        switch (mode) {
            case SMOOTH: name = "보정펜"; break;
            case HIGHLIGHTER: name = "형광펜"; break;
            case ERASER: name = "지우개"; break;
            default: name = "빠른펜"; break;
        }
        final boolean hasCorrection = mode == ToolMode.SMOOTH || mode == ToolMode.HIGHLIGHTER;
        final boolean hasSmartPen = mode == ToolMode.PEN;
        final boolean hasCrosshair = mode == ToolMode.ERASER;
        final int accent = mode == ToolMode.HIGHLIGHTER ? 0xFFFBBF24
                : mode == ToolMode.SMOOTH ? 0xFFA78BFA : 0xFF38BDF8;

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(18), dp(14), dp(18), dp(16));
        panel.setBackground(settingRoundedBg(0xFF172537, 18, 0xFF43556C));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText(name);
        title.setTextColor(Color.WHITE);
        title.setTextSize(19);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1f));
        header.addView(settingInfo("도구를 1초간 누르면 설정 창이 열립니다. "
                + "도구별 설정은 자동 저장되며 바깥을 누르면 닫힙니다."));
        TextView close = new TextView(this);
        close.setText("×");
        close.setTextSize(23);
        close.setGravity(Gravity.CENTER);
        close.setTextColor(0xFFCBD5E1);
        close.setContentDescription("설정 닫기");
        close.setOnClickListener(v -> { if (toolSizePopup != null) toolSizePopup.dismiss(); });
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(dp(38),dp(38));
        closeLp.leftMargin = dp(4);
        header.addView(close, closeLp);
        panel.addView(header);

        View divider = new View(this);
        divider.setBackgroundColor(0x334B6079);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(-1, dp(1));
        divLp.setMargins(0, dp(2), 0, dp(12));
        panel.addView(divider, divLp);

        LinearLayout sizeRow = new LinearLayout(this);
        sizeRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView sizeLabel = settingLabel(hasCrosshair ? "지우개 크기" : "획 굵기");
        sizeRow.addView(sizeLabel);
        sizeRow.addView(settingInfo(hasCrosshair
                ? "화면의 짧은 변을 기준으로 계산한 지우개 원의 지름입니다. "
                  + "문서를 확대하거나 축소해도 화면상의 크기는 그대로 유지됩니다."
                : "이 도구에만 적용되는 획의 굵기입니다. 다른 도구의 굵기는 변경되지 않습니다."));
        TextView value = new TextView(this);
        value.setTextColor(accent);
        value.setTextSize(15);
        value.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        value.setTypeface(null, android.graphics.Typeface.BOLD);
        sizeRow.addView(value, new LinearLayout.LayoutParams(0, dp(36), 1f));
        panel.addView(sizeRow);

        final View preview = new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                final float cx = getWidth()*.5f, cy = getHeight()*.5f;
                final float sz = boardView.getToolSize(mode);
                if (hasCrosshair) {
                    float radius = Math.min(dp(25), dp(12)*sz/100f);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(0x337DD3FC);
                    canvas.drawCircle(cx, cy, radius, paint);
                    paint.setColor(accent);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(dp(2));
                    canvas.drawCircle(cx, cy, radius, paint);
                    if (boardView.isEraserCrosshairEnabled()) {
                        // 크기 미리보기에서도 원과 십자선은 독립된 크기.
                        float gap = Math.max(radius+dp(5),dp(15));
                        float length = dp(24) + boardView.getEraserCrosshairLength()*dp(13);
                        paint.setColor(0xFF22D3EE);
                        paint.setStrokeWidth(dp(2));
                        canvas.drawLine(cx-length,cy,cx-gap,cy,paint);
                        canvas.drawLine(cx+gap,cy,cx+length,cy,paint);
                        canvas.drawLine(cx,cy-length,cx,cy-gap,paint);
                        canvas.drawLine(cx,cy+gap,cx,cy+length,paint);
                    }
                } else {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    paint.setColor(mode == ToolMode.HIGHLIGHTER ? 0x99FBBF24 : accent);
                    paint.setStrokeWidth(Math.min(dp(28), dp((int) sz)));
                    canvas.drawLine(dp(24), cy, getWidth()-dp(24), cy, paint);
                }
            }
        };
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(-1,dp(65));
        previewLp.setMargins(0, dp(2), 0, dp(4));
        preview.setBackground(settingRoundedBg(0xFF111D2D, 10, 0xFF304258));
        panel.addView(preview, previewLp);

        SeekBar sizeSlider = new SeekBar(this);
        sizeSlider.setMax(max-min);
        sizeSlider.setProgress(Math.max(0,Math.min(max-min,boardView.getToolSize(mode)-min)));
        panel.addView(sizeSlider,new LinearLayout.LayoutParams(-1,dp(45)));
        Runnable updateSize = () -> {
            int size = boardView.getToolSize(mode);
            value.setText(hasCrosshair ? size+"%" : size+" px");
            preview.invalidate();
        };
        updateSize.run();
        sizeSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar,int progress,boolean fromUser) {
                if (!fromUser) return;
                boardView.setToolSize(mode,min+progress);
                updateSize.run();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { boardView.persistToolSize(mode); }
        });

        if (hasSmartPen) {
            // [v2.20.0] EasiNote 역추적 분석 기반 적응형 예측 초저지연 고속펜 및 기존 빠른펜
            LinearLayout engineLabelRow=new LinearLayout(this);
            engineLabelRow.setGravity(Gravity.CENTER_VERTICAL);
            engineLabelRow.addView(settingLabel("펜 표시 방식"));
            engineLabelRow.addView(settingInfo("초저지연 고속펜(추천)은 EasiNote2015의 역추적 분석을 바탕으로 "
                    + "속도/곡률 적응형 예측(FastInkPredictor)과 직접 GPU 캔버스 스트리밍을 결합하여 "
                    + "펜촉 지연 시간(Lag)을 최소화합니다. "
                    + "기존 빠른펜은 v2.16.0 기존 64구간 캐시 방식입니다."));
            panel.addView(engineLabelRow);
            LinearLayout engineChoices=new LinearLayout(this);
            LinearLayout.LayoutParams engineLp=new LinearLayout.LayoutParams(-1,dp(43));
            engineLp.bottomMargin=dp(10);
            panel.addView(engineChoices,engineLp);
            TextView[] engineButtons=new TextView[2];
            Runnable refreshEngines=() -> {
                int selected=boardView.isHighSpeedPenEnabled()?1:0;
                for (int i=0;i<engineButtons.length;i++) {
                    engineButtons[i].setBackground(settingRoundedBg(i==selected?0xFF0E7490:0xFF2B3B50,
                            10,i==selected?0xFF22D3EE:0xFF435269));
                    engineButtons[i].setTextColor(i==selected?Color.WHITE:0xFFCBD5E1);
                }
                setToolHint(btnToolPen,selected==1?"초저지연 고속펜 · 길게 눌러 변경":"빠른펜 · 길게 눌러 변경");
            };
            for (int i=0;i<2;i++) {
                final boolean highSpeed=i==1;
                TextView choice=settingOption(highSpeed?"초저지연 고속펜 (추천)":"기존 빠른펜");
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1f);
                lp.setMargins(dp(3),0,dp(3),0);
                engineChoices.addView(choice,lp);
                engineButtons[i]=choice;
                choice.setOnClickListener(v -> {
                    boardView.setHighSpeedPenEnabled(highSpeed);
                    refreshEngines.run();
                });
            }
            refreshEngines.run();
        }

        if (hasSmartPen) {
            LinearLayout smartRow = new LinearLayout(this);
            smartRow.setGravity(Gravity.CENTER_VERTICAL);
            smartRow.addView(settingLabel("스마트 보정"));
            smartRow.addView(settingInfo("기본 꺼짐: 기존 빠른펜 속도와 결과가 그대로 유지됩니다. "
                    + "켜짐: 펜이 멈췄을 때 직선·원·직사각형을 판단하고, "
                    + "다른 긴 곡선은 최고 강도(8단계)로 부드럽게 정리합니다. "
                    + "직선은 펜을 떼지 않고 끌면 길이·기울기를 유지한 채 전체 이동합니다. "
                    + "원·곡선은 정지 시 확정되며 다시 움직이면 새 획이 시작됩니다."));
            View smartSpacer = new View(this);
            smartRow.addView(smartSpacer, new LinearLayout.LayoutParams(0,dp(35),1f));
            TextView smartToggle = settingOption("");
            smartRow.addView(smartToggle, new LinearLayout.LayoutParams(dp(78),dp(34)));
            panel.addView(smartRow);
            Runnable updateSmartToggle = () -> {
                boolean enabled = boardView.isSmartPenEnabled();
                smartToggle.setText(enabled ? "켜짐" : "꺼짐");
                smartToggle.setBackground(settingRoundedBg(enabled ? 0xFF0E7490 : 0xFF334155,
                        10,enabled ? 0xFF22D3EE : 0xFF64748B));
                smartToggle.setTextColor(enabled ? Color.WHITE : 0xFFCBD5E1);
            };
            smartToggle.setOnClickListener(v -> {
                boardView.setSmartPenEnabled(!boardView.isSmartPenEnabled());
                updateSmartToggle.run();
            });
            updateSmartToggle.run();

            LinearLayout pauseRow = new LinearLayout(this);
            pauseRow.setGravity(Gravity.CENTER_VERTICAL);
            pauseRow.addView(settingLabel("멈춤 감지"));
            pauseRow.addView(settingInfo("정해진 시간 동안 움직임이 없을 때만 보정합니다. "
                    + "일반 글씨와 짧은 획은 오인식 방지를 위해 보정하지 않습니다."));
            panel.addView(pauseRow);
            LinearLayout pauseChoices = new LinearLayout(this);
            LinearLayout.LayoutParams choicesLp = new LinearLayout.LayoutParams(-1,dp(40));
            choicesLp.topMargin = dp(3);
            panel.addView(pauseChoices,choicesLp);
            TextView[] pauseButtons = new TextView[4];
            Runnable redrawPause = () -> {
                int current = boardView.getSmartPauseMillis();
                for (int j=0;j<pauseButtons.length;j++) {
                    boolean selected = current == (j+3)*100;
                    pauseButtons[j].setBackground(settingRoundedBg(selected ? 0xFF0E7490 : 0xFF2B3B50,
                            10,selected ? 0xFF22D3EE : 0xFF435269));
                    pauseButtons[j].setTextColor(selected ? Color.WHITE : 0xFFCBD5E1);
                }
            };
            for (int j=0;j<4;j++) {
                int millis = (j+3)*100;
                TextView option=settingOption(String.format(Locale.KOREA,"%.1f초",millis/1000f));
                LinearLayout.LayoutParams optionLp=new LinearLayout.LayoutParams(0,-1,1f);
                optionLp.setMargins(dp(3),0,dp(3),0);
                pauseChoices.addView(option,optionLp);
                pauseButtons[j]=option;
                option.setOnClickListener(v -> {
                    boardView.setSmartPauseMillis(millis);
                    redrawPause.run();
                });
            }
            redrawPause.run();
        }

        if (hasCorrection) {
            LinearLayout correctionRow = new LinearLayout(this);
            correctionRow.setGravity(Gravity.CENTER_VERTICAL);
            correctionRow.addView(settingLabel("곡선 보정"));
            correctionRow.addView(settingInfo("1단계는 원본 필기 형태를 유지합니다. "
                    + "2단계는 기존 최고 강도와 비슷한 약한 보정이며 5~8단계는 강하게 부드럽게 합니다. "
                    + "보정은 획을 마친 뒤 적용됩니다. 직선·원·직사각형 인식은 원래 좌표로 판단합니다."));
            TextView selectedLabel = new TextView(this);
            selectedLabel.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            selectedLabel.setTextColor(accent);
            selectedLabel.setTextSize(14);
            correctionRow.addView(selectedLabel, new LinearLayout.LayoutParams(0,dp(38),1f));
            panel.addView(correctionRow);
            // 터치가 편리한 4개 x 2줄 배치. 8단계를 숫자만으로 간결하게 표현.
            final TextView[] stageButtons = new TextView[8];
            Runnable repaint = () -> {
                int selected = boardView.getCorrectionLevel(mode);
                selectedLabel.setText(selected + " / 8");
                for (int k=0;k<8;k++) {
                    stageButtons[k].setBackground(settingRoundedBg(k+1==selected ? 0xFF2563EB : 0xFF2B3B50,
                            9, k+1==selected ? accent : 0xFF435269));
                    stageButtons[k].setTextColor(k+1==selected ? Color.WHITE : 0xFFCBD5E1);
                }
            };
            for (int row=0;row<2;row++) {
                LinearLayout stages = new LinearLayout(this);
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1,dp(42));
                rowLp.bottomMargin = dp(row==0?5:0);
                panel.addView(stages,rowLp);
                for(int col=0;col<4;col++) {
                    int selectedLevel = row*4+col+1;
                    TextView choice = settingOption(String.valueOf(selectedLevel));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,-1,1f);
                    lp.setMargins(dp(3),0,dp(3),0);
                    stages.addView(choice,lp);
                    stageButtons[selectedLevel-1]=choice;
                    choice.setContentDescription("곡선 보정 " + selectedLevel + "단계");
                    choice.setOnClickListener(v -> {
                        boardView.setCorrectionLevel(mode,selectedLevel);
                        boardView.persistCorrectionLevel(mode);
                        repaint.run();
                    });
                }
            }
            repaint.run();
        }

        if (hasCrosshair) {
            // [v2.20.0] EasiNote OBJECT_ERASER 역추적 분석 기반: 획 지우개 vs 영역 지우개 모드 선택
            LinearLayout modeRow = new LinearLayout(this);
            modeRow.setGravity(Gravity.CENTER_VERTICAL);
            modeRow.addView(settingLabel("지우개 방식"));
            modeRow.addView(settingInfo("획 지우개(추천, EasiNote 방식): 선을 스치기만 해도 닿은 획 전체를 즉시 삭제합니다. 판서 수정이 가장 편리합니다. "
                    + "영역 지우개: 원형 반경 안쪽의 픽셀만 부분적으로 지웁니다."));
            panel.addView(modeRow);

            LinearLayout eraserModeChoices = new LinearLayout(this);
            LinearLayout.LayoutParams emcLp = new LinearLayout.LayoutParams(-1, dp(40));
            emcLp.topMargin = dp(2);
            emcLp.bottomMargin = dp(8);
            panel.addView(eraserModeChoices, emcLp);

            TextView[] eraserModeButtons = new TextView[2];
            Runnable updateEraserModeUI = () -> {
                int selected = boardView.getEraserMode() == NativeBoardView.EraserMode.STROKE ? 0 : 1;
                for (int i = 0; i < 2; i++) {
                    boolean sel = i == selected;
                    eraserModeButtons[i].setBackground(settingRoundedBg(sel ? 0xFF0E7490 : 0xFF2B3B50,
                            10, sel ? 0xFF22D3EE : 0xFF435269));
                    eraserModeButtons[i].setTextColor(sel ? Color.WHITE : 0xFFCBD5E1);
                }
                setToolHint(btnToolEraser, selected == 0 ? "획 지우개 · 길게 눌러 변경" : "영역 지우개 · 길게 눌러 변경");
            };

            String[] eraserModeNames = {"획 지우개 (추천)", "영역 지우개"};
            for (int i = 0; i < 2; i++) {
                final NativeBoardView.EraserMode chosen = (i == 0) ? NativeBoardView.EraserMode.STROKE : NativeBoardView.EraserMode.AREA;
                TextView option = settingOption(eraserModeNames[i]);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
                lp.setMargins(dp(3), 0, dp(3), 0);
                eraserModeChoices.addView(option, lp);
                eraserModeButtons[i] = option;
                option.setOnClickListener(v -> {
                    boardView.setEraserMode(chosen);
                    updateEraserModeUI.run();
                });
            }
            updateEraserModeUI.run();

            // [v2.20.0] 페이지 전체 지우기 버튼
            TextView clearAllBtn = new TextView(this);
            clearAllBtn.setText("현재 페이지 판서 전체 지우기");
            clearAllBtn.setGravity(Gravity.CENTER);
            clearAllBtn.setTextColor(0xFFFDA4AF);
            clearAllBtn.setTextSize(14);
            clearAllBtn.setTypeface(null, android.graphics.Typeface.BOLD);
            clearAllBtn.setBackground(settingRoundedBg(0xFF4C1D24, 10, 0xFF991B1B));
            LinearLayout.LayoutParams caLp = new LinearLayout.LayoutParams(-1, dp(40));
            caLp.topMargin = dp(4);
            caLp.bottomMargin = dp(8);
            panel.addView(clearAllBtn, caLp);
            clearAllBtn.setOnClickListener(v -> {
                if (toolSizePopup != null) toolSizePopup.dismiss();
                boardView.clearCurrentPage();
                Toast.makeText(this, "현재 페이지 판서를 모두 지웠습니다 (되돌리기 가능)", Toast.LENGTH_SHORT).show();
            });

            LinearLayout crossRow = new LinearLayout(this);
            crossRow.setGravity(Gravity.CENTER_VERTICAL);
            crossRow.addView(settingLabel("십자선 표시"));
            crossRow.addView(settingInfo("지우개를 움직이는 동안 손바닥 바깥에 십자선 네 팔을 표시합니다. "
                    + "십자선은 위치 안내일 뿐, 실제로 지워지는 범위는 중앙 원 안쪽입니다."));
            TextView enabled = settingOption("");
            enabled.setTextSize(14);
            LinearLayout.LayoutParams enabledLp = new LinearLayout.LayoutParams(dp(78),dp(34));
            enabledLp.leftMargin = dp(10);
            // 마지막 토글 버튼은 일정한 폭으로 오른쪽에 고정.
            View spacer = new View(this);
            crossRow.addView(spacer,new LinearLayout.LayoutParams(0,dp(36),1f));
            crossRow.addView(enabled, enabledLp);
            panel.addView(crossRow);
            Runnable updateSwitch = () -> {
                boolean on = boardView.isEraserCrosshairEnabled();
                enabled.setText(on ? "켜짐" : "꺼짐");
                enabled.setBackground(settingRoundedBg(on ? 0xFF0E7490 : 0xFF334155,10,
                        on ? 0xFF22D3EE : 0xFF64748B));
                enabled.setTextColor(on ? Color.WHITE : 0xFFCBD5E1);
                preview.invalidate();
            };
            enabled.setOnClickListener(v -> {
                boardView.setEraserCrosshairEnabled(!boardView.isEraserCrosshairEnabled());
                updateSwitch.run();
            });
            updateSwitch.run();

            LinearLayout lengthRow = new LinearLayout(this);
            lengthRow.setGravity(Gravity.CENTER_VERTICAL);
            lengthRow.addView(settingLabel("십자선 길이"));
            lengthRow.addView(settingInfo("짧게·보통·길게 중에서 선택합니다. "
                    + "손바닥보다 바깥으로 보이도록 중앙 빈 공간을 두며, "
                    + "문서를 확대해도 화면상의 길이는 변하지 않습니다."));
            panel.addView(lengthRow);
            LinearLayout modes = new LinearLayout(this);
            LinearLayout.LayoutParams modesLp = new LinearLayout.LayoutParams(-1,dp(40));
            modesLp.topMargin = dp(2);
            panel.addView(modes,modesLp);
            TextView[] modeButtons = new TextView[3];
            Runnable updateModes = () -> {
                int selected = boardView.getEraserCrosshairLength();
                for (int i=0;i<3;i++) {
                    modeButtons[i].setBackground(settingRoundedBg(i+1==selected ? 0xFF0E7490 : 0xFF2B3B50,
                            10, i+1==selected ? 0xFF22D3EE : 0xFF435269));
                    modeButtons[i].setTextColor(i+1==selected ? Color.WHITE : 0xFFCBD5E1);
                }
                preview.invalidate();
            };
            String[] modeNames = {"짧게", "보통", "길게"};
            for (int i=0;i<3;i++) {
                final int selectedLength=i+1;
                TextView option = settingOption(modeNames[i]);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,-1,1f);
                lp.setMargins(dp(3),0,dp(3),0);
                modes.addView(option,lp);
                modeButtons[i]=option;
                option.setOnClickListener(v -> {
                    boardView.setEraserCrosshairLength(selectedLength);
                    updateModes.run();
                });
            }
            updateModes.run();

            // [v2.8] 실제 접촉면이 넓게 판정된 경우만 지우는 원을 손바닥 위에 배치.
            // 작은 손가락으로 도구 지우개를 사용할 때는 항상 접촉 중심에서 지운다.
            LinearLayout positionHeader = new LinearLayout(this);
            positionHeader.setGravity(Gravity.CENTER_VERTICAL);
            positionHeader.addView(settingLabel("지우개 위치"));
            positionHeader.addView(settingInfo("손바닥 위쪽: 넓은 접촉의 크기로 최상단을 추정하고, "
                    + "지우개 원 전체가 그 위에 보이게 이동합니다. 실제 지워지는 곳도 원과 같습니다. "
                    + "손가락 끝은 중앙 방식 그대로이며, 화면 상단에서는 원이 화면 밖으로 나가지 않게 제한됩니다."));
            LinearLayout.LayoutParams posHeadLp = new LinearLayout.LayoutParams(-1,dp(34));
            posHeadLp.topMargin = dp(7);
            panel.addView(positionHeader,posHeadLp);
            LinearLayout positionOptions = new LinearLayout(this);
            LinearLayout.LayoutParams posOptionsLp = new LinearLayout.LayoutParams(-1,dp(40));
            panel.addView(positionOptions,posOptionsLp);
            TextView[] positionButtons = new TextView[2];
            Runnable updatePosition = () -> {
                boolean top=boardView.isEraserPalmTopEnabled();
                for (int i=0;i<positionButtons.length;i++) {
                    boolean selected=(i==1)==top;
                    positionButtons[i].setBackground(settingRoundedBg(selected ? 0xFF0E7490 : 0xFF2B3B50,
                            10,selected ? 0xFF22D3EE : 0xFF435269));
                    positionButtons[i].setTextColor(selected ? Color.WHITE : 0xFFCBD5E1);
                }
            };
            String[] positionLabels={"중앙", "손바닥 위쪽"};
            for (int i=0;i<2;i++) {
                final boolean top=i==1;
                TextView option=settingOption(positionLabels[i]);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1f);
                lp.setMargins(dp(3),0,dp(3),0);
                positionOptions.addView(option,lp);
                positionButtons[i]=option;
                option.setOnClickListener(v -> {
                    boardView.setEraserPalmTopEnabled(top);
                    updatePosition.run();
                });
            }
            updatePosition.run();
        }

        final int screenWidth = getResources().getDisplayMetrics().widthPixels;
        final int screenHeight = getResources().getDisplayMetrics().heightPixels;
        final int popupWidth = Math.min(dp(380),screenWidth-dp(24));
        panel.measure(View.MeasureSpec.makeMeasureSpec(popupWidth,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        final int popupHeight = panel.getMeasuredHeight();
        PopupWindow popup = new PopupWindow(panel,popupWidth,popupHeight,true);
        popup.setBackgroundDrawable(settingRoundedBg(0xFF172537,18,0xFF43556C));
        popup.setOutsideTouchable(true);
        popup.setElevation(dp(14));
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        popup.setOnDismissListener(() -> {
            settingHelpHandler.removeCallbacks(dismissSettingHelp);
            dismissSettingHelp.run();
            boardView.persistToolSize(mode);
            if (toolSizePopup == popup) toolSizePopup = null;
        });
        toolSizePopup=popup;
        int[] loc = new int[2];
        anchor.getLocationOnScreen(loc);
        int desiredX = loc[0]+(anchor.getWidth()-popupWidth)/2;
        int x = Math.max(dp(8),Math.min(desiredX, screenWidth-popupWidth-dp(8)));
        int y = Math.max(dp(8),Math.min(loc[1]-popupHeight-dp(10),screenHeight-popupHeight-dp(8)));
        popup.showAtLocation(rootLayout,Gravity.TOP|Gravity.LEFT,x,y);
    }

    /** 미세한 테두리와 충분한 라운드를 가진 일관된 다크 UI. */
    private GradientDrawable settingRoundedBg(int color,int radius,int border) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        bg.setStroke(dp(1),border);
        return bg;
    }

    private TextView settingLabel(String name) {
        TextView v = new TextView(this);
        v.setText(name);
        v.setTextColor(0xFFE2E8F0);
        v.setTextSize(14);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }

    private TextView settingOption(String label) {
        TextView v = new TextView(this);
        v.setText(label);
        v.setGravity(Gravity.CENTER);
        v.setTextColor(0xFFE2E8F0);
        v.setTextSize(15);
        v.setTypeface(null,android.graphics.Typeface.BOLD);
        v.setBackground(settingRoundedBg(0xFF2B3B50,10,0xFF435269));
        v.setFocusable(true);
        return v;
    }

    private TextView settingInfo(String explanation) {
        TextView help = new TextView(this);
        help.setText("ⓘ");
        help.setTextSize(18);
        help.setTextColor(0xFF7DD3FC);
        help.setGravity(Gravity.CENTER);
        help.setContentDescription("설명 보기");
        help.setFocusable(true);
        help.setOnClickListener(v -> showSettingHelp(help,explanation));
        help.setOnLongClickListener(v -> { showSettingHelp(help,explanation); return true; });
        help.setLayoutParams(new LinearLayout.LayoutParams(dp(36),dp(36)));
        return help;
    }

    /** 설명은 별도의 작고 비모달인 도움말 버블로 표시. 다른 설정은 그대로 조작할 수 있다. */
    private void showSettingHelp(View anchor,String explanation) {
        settingHelpHandler.removeCallbacks(dismissSettingHelp);
        dismissSettingHelp.run();
        TextView message = new TextView(this);
        message.setText(explanation);
        message.setTextColor(0xFFF1F5F9);
        message.setTextSize(13);
        message.setLineSpacing(dp(2),1.05f);
        message.setPadding(dp(14),dp(12),dp(14),dp(12));
        message.setBackground(settingRoundedBg(0xFF283D55,12,0xFF60A5FA));
        int w = Math.min(dp(285),getResources().getDisplayMetrics().widthPixels-dp(24));
        message.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        int h=message.getMeasuredHeight();
        int[] loc = new int[2];
        anchor.getLocationOnScreen(loc);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int x = Math.max(dp(8),Math.min(loc[0]-w+anchor.getWidth(),screenW-w-dp(8)));
        int proposedY=loc[1]+anchor.getHeight()+dp(4);
        int y = proposedY+h+dp(6) <= screenH ? proposedY : Math.max(dp(8),loc[1]-h-dp(5));
        PopupWindow tip = new PopupWindow(message,w,h,false);
        tip.setBackgroundDrawable(settingRoundedBg(0xFF283D55,12,0xFF60A5FA));
        tip.setOutsideTouchable(true);
        tip.setElevation(dp(15));
        tip.setOnDismissListener(() -> { if (settingHelpPopup == tip) settingHelpPopup=null; });
        settingHelpPopup=tip;
        tip.showAtLocation(rootLayout,Gravity.TOP|Gravity.LEFT,x,y);
        settingHelpHandler.postDelayed(dismissSettingHelp,5000L);
    }

    public void cycleBoardTheme() {
        currentBoardIdx = (currentBoardIdx + 1) % boardColors.length;
        rootLayout.setBackgroundColor(boardColors[currentBoardIdx]);
        boardView.setBoardColor(boardColors[currentBoardIdx]);
    }

    public void selectTool(ToolMode mode) {
        boardView.setToolMode(mode);
        if (btnToolHand != null) btnToolHand.setBackground(createButtonBg(mode == ToolMode.HAND ? 0x882563EB : 0x33475569));
        if (btnToolPen != null) {
            btnToolPen.setBackground(createButtonBg(mode == ToolMode.PEN ? 0x882563EB : 0x33475569));
            setToolHint(btnToolPen, boardView.isHighSpeedPenEnabled()
                    ? "초저지연 고속펜 · 길게 눌러 설정"
                    : "빠른펜 · 길게 눌러 설정");
        }
        if (btnToolSmooth != null) btnToolSmooth.setBackground(createButtonBg(mode == ToolMode.SMOOTH ? 0x887C3AED : 0x33475569));
        if (btnToolHighlighter != null) btnToolHighlighter.setBackground(createButtonBg(mode == ToolMode.HIGHLIGHTER ? 0x88F59E0B : 0x33475569));
        if (btnToolEraser != null) {
            btnToolEraser.setBackground(createButtonBg(mode == ToolMode.ERASER ? 0x88EF4444 : 0x33475569));
            setToolHint(btnToolEraser, boardView.getEraserMode() == NativeBoardView.EraserMode.STROKE
                    ? "획 지우개 (스침 삭제) · 길게 눌러 설정"
                    : "영역 지우개 (부분 삭제) · 길게 눌러 설정");
        }
        if (btnToolLasso != null) {
            boolean on = mode == ToolMode.LASSO || boardView.focus.isActive();
            btnToolLasso.setSelected(on);
            btnToolLasso.setBackground(createButtonBg(on ? 0xFF047857 : 0x33475569));
            setToolHint(btnToolLasso, "올가미 · " + lassoModeName(lassoMode)
                    + (on ? " · 완료" : " · 영역 선택"));
        }
    }

    /** 툴바 입력만 처리: 기존 펜 터치 이벤트와 타이머를 공유하지 않는다. */
    private void installLassoLongPress(View button) {
        final Handler handler = new Handler(Looper.getMainLooper());
        final int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        button.setOnTouchListener(new View.OnTouchListener() {
            float x, y;
            boolean canceled, opened;
            final Runnable open = () -> {
                if (canceled || !button.isAttachedToWindow()) return;
                opened = true;
                button.setPressed(false);
                showLassoActionsPopup(button);
            };
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        x = e.getX(); y = e.getY();
                        canceled = false; opened = false;
                        v.setPressed(true);
                        handler.removeCallbacks(open);
                        handler.postDelayed(open, 1000L);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.abs(e.getX()-x) > slop || Math.abs(e.getY()-y) > slop) {
                            canceled = true; handler.removeCallbacks(open); v.setPressed(false);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        handler.removeCallbacks(open); v.setPressed(false);
                        if (!canceled && !opened) v.performClick();
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        canceled = true; handler.removeCallbacks(open); v.setPressed(false);
                        return true;
                    default: return true;
                }
            }
        });
        button.setOnLongClickListener(v -> { showLassoActionsPopup(v); return true; });
    }

    /** 1초 길게 누르기는 아래 세 가지 중 하나를 '기본 모드'로 고정한다. */
    private void showLassoActionsPopup(View anchor) {
        dismissSettingHelp.run();
        if (lassoActionsPopup != null) lassoActionsPopup.dismiss();
        if (toolSizePopup != null) toolSizePopup.dismiss();
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(12), dp(14), dp(14));
        panel.setBackground(settingRoundedBg(0xFF172537, 16, 0xFF43556C));
        TextView title = settingLabel("올가미 기본 모드");
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextSize(17);
        panel.addView(title, new LinearLayout.LayoutParams(-1, dp(39)));
        addLassoModeOption(panel, "판서 유지",
                "영역 선택 후 판서한 내용을 남기고 완료를 누르면 원본 화면으로 돌아갑니다.",
                LassoSessionPolicy.KEEP);
        addLassoModeOption(panel, "판서 삭제",
                "영역 선택 후 판서한 내용만 버리고 완료를 누르면 원본 상태로 돌아갑니다.",
                LassoSessionPolicy.DISCARD);
        addLassoModeOption(panel, "새 페이지",
                "영역 선택을 끝내면 원본은 그대로 두고 다음에 새 페이지를 즉시 삽입합니다.",
                LassoSessionPolicy.NEW_PAGE);
        int width = Math.min(dp(355), getResources().getDisplayMetrics().widthPixels - dp(16));
        int height = dp(225);
        PopupWindow popup = new PopupWindow(panel, width, height, true);
        popup.setBackgroundDrawable(settingRoundedBg(0xFF172537, 16, 0xFF43556C));
        popup.setOutsideTouchable(true);
        popup.setElevation(dp(14));
        popup.setOnDismissListener(() -> {
            dismissSettingHelp.run();
            if (lassoActionsPopup == popup) lassoActionsPopup = null;
        });
        lassoActionsPopup = popup;
        int[] loc = new int[2]; anchor.getLocationOnScreen(loc);
        int maxW = getResources().getDisplayMetrics().widthPixels;
        int maxH = getResources().getDisplayMetrics().heightPixels;
        int x = Math.max(dp(8), Math.min(loc[0] - (width-anchor.getWidth())/2, maxW-width-dp(8)));
        int y = Math.max(dp(8), Math.min(loc[1]-height-dp(8), maxH-height-dp(8)));
        popup.showAtLocation(rootLayout, Gravity.TOP | Gravity.LEFT, x, y);
    }

    private void addLassoModeOption(LinearLayout panel, String label, String tooltip, int mode) {
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        TextView radio = settingOption((lassoMode == mode ? "◉   " : "○   ") + label);
        radio.setTextSize(15);
        radio.setTextColor(lassoMode == mode ? 0xFF6EE7B7 : Color.WHITE);
        radio.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        radio.setPadding(dp(12), 0, dp(6), 0);
        line.addView(radio, new LinearLayout.LayoutParams(0, dp(46), 1f));
        line.addView(settingInfo(tooltip));
        View.OnClickListener saveMode = v -> {
            lassoMode = LassoSessionPolicy.normalize(mode);
            getSharedPreferences("lasso_settings", MODE_PRIVATE).edit()
                    .putInt("mode", lassoMode).apply();
            if (lassoActionsPopup != null) lassoActionsPopup.dismiss();
            setToolHint(btnToolLasso, "올가미: " + lassoModeName(lassoMode));
        };
        radio.setOnClickListener(saveMode);
        line.setOnClickListener(saveMode);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, dp(48));
        rowParams.bottomMargin = dp(3);
        panel.addView(line, rowParams);
    }

    private String lassoModeName(int mode) {
        if (mode == LassoSessionPolicy.DISCARD) return "판서 삭제";
        if (mode == LassoSessionPolicy.NEW_PAGE) return "새 페이지";
        return "판서 유지";
    }

    /** 기존 집중 화면을 종료할 때 선택한 '작업 모드'를 자동 적용한다. */
    private void finishLassoSession() {
        if (!boardView.focus.isActive()) return;
        boardView.finishFocus(LassoSessionPolicy.keepInkOnFinish(activeLassoMode));
        selectTool(focusPen);
        updateFocusDoneButton();
        boardView.invalidate();
    }

    /**
     * NEW_PAGE: 원본 PDF 페이지 번호와 기존 올가미의 완성된 마스크만 복제한다.
     * 이미 있는 PDF 페이지 렌더러/올가미 엔진을 재사용한다.
     * - 기존 필기(currentStrokes)는 새 페이지에 복사하지 않는다.
     * - 배경색/선택영역/좌표를 새로 계산하거나 스크린샷을 만들지 않는다.
     * - 원본을 복원한 후 별도 페이지로 전환하므로 원본에 지우개 영향이 없다.
     */
    private void createLassoNotePage() {
        if (!boardView.focus.isActive() || currentPage < 0 || currentPage >= pages.size()) return;
        final LassoFocus.Mask selection = boardView.copyActiveLassoMask();
        if (selection == null) {
            Toast.makeText(this, "선택 영역이 없어 새 페이지를 만들지 않았습니다.", Toast.LENGTH_SHORT).show();
            return;
        }
        final PageSlot source = pages.get(currentPage);
        // 이전 복제 페이지에서 재선택할 때도 보이는 모양을 그대로 계승한다.
        final ArrayList<LassoFocus.Mask> masks = new ArrayList<>(source.lassoMasks);
        masks.add(selection);
        // noteImage=null: 기존 판서 이미지/고해상도 Bitmap을 절대 복제하지 않는다.
        final PageSlot cloned = new PageSlot(source.pdfIndex, null, masks);
        boardView.finishFocus(false);
        final int origin = currentPage;
        final int destination = origin + 1;
        pages.add(destination, cloned);
        totalPages = pages.size();
        goToPage(destination);
        if (currentPage != destination) {
            pages.remove(destination);
            totalPages = pages.size();
            updatePdfControls();
            Toast.makeText(this, "새 페이지 이동에 실패해 원본을 유지했습니다.", Toast.LENGTH_LONG).show();
        }
        selectTool(focusPen);
        updateFocusDoneButton();
    }

    private void updateFocusDoneButton() {
        if (focusDoneButton == null || boardView == null) return;
        boolean active = boardView.focus.isActive();
        focusDoneButton.setVisibility(active ? View.VISIBLE : View.GONE);
        if (active) {
            focusDoneButton.setText(activeLassoMode == LassoSessionPolicy.DISCARD
                    ? "↩  판서 삭제" : activeLassoMode == LassoSessionPolicy.NEW_PAGE
                    ? "↩  선택 취소" : "✓  판서 유지");
        }
    }

    private void toggleLassoFocus() {
        if (boardView.focus.isActive()) {
            finishLassoSession();
        } else if (boardView.currentTool == ToolMode.LASSO) {
            selectTool(focusPen);
        } else {
            ToolMode tool = boardView.currentTool;
            focusPen = tool == ToolMode.SMOOTH || tool == ToolMode.HIGHLIGHTER ? tool : ToolMode.PEN;
            activeLassoMode = lassoMode; // 세션 시작할 때 모드를 고정한다.
            boardView.lassoAutoPage = LassoSessionPolicy.createNewPageOnSelect(activeLassoMode);
            selectTool(ToolMode.LASSO);
        }
        updateFocusDoneButton();
        boardView.invalidate();
    }

    public void saveBoardToGallery() {
        final Bitmap fullBmp = boardView.createFullExportBitmap();
        new Thread(() -> {
            try {
                File picturesDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "GNFLHS_Whiteboard");
                if (!picturesDir.exists()) picturesDir.mkdirs();
                String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.KOREA).format(new Date());
                File file = new File(picturesDir, "GNFLHS_판서_" + timeStamp + ".png");
                FileOutputStream fos = new FileOutputStream(file);
                fullBmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                fos.flush(); fos.close();
                Intent mediaScan = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE);
                mediaScan.setData(Uri.fromFile(file)); sendBroadcast(mediaScan);
                runOnUiThread(() -> Toast.makeText(this, "이미지가 저장되었습니다.", Toast.LENGTH_SHORT).show());
            } catch (Exception e) { runOnUiThread(() -> Toast.makeText(this, "저장 실패", Toast.LENGTH_SHORT).show()); }
        }).start();
    }

    private GradientDrawable createButtonBg(int color) {
        GradientDrawable gd = new GradientDrawable(); gd.setColor(color); gd.setCornerRadius(dp(12)); return gd;
    }

    private LinearLayout createPdfPagerBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), 0, dp(4), 0);
        btnPrevPage = createIconButton(R.drawable.ic_chevron_left, "이전 페이지", 0x00475569, v -> goToPage(currentPage - 1));
        btnNextPage = createIconButton(R.drawable.ic_chevron_right, "다음 페이지", 0x00475569, v -> goToPage(currentPage + 1));
        txtPageIndicator = new TextView(this);
        txtPageIndicator.setGravity(Gravity.CENTER);
        txtPageIndicator.setMinimumWidth(dp(48));
        txtPageIndicator.setPadding(dp(12), 0, dp(12), 0);
        txtPageIndicator.setTextSize(15);
        txtPageIndicator.setTextColor(Color.WHITE);
        txtPageIndicator.setBackground(createButtonBg(0x4438BDF8));
        txtPageIndicator.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_pdf, 0, 0, 0);
        txtPageIndicator.setOnClickListener(v -> {
            if (pdfRenderer == null && pages.size() == 1) {
                showPdfBrowserDialog();
            } else if (pagePicker == null) {
                pagePicker = new PagePicker();
                pagePicker.show();
            }
        });

        btnAddBlankPage = createIconButton(R.drawable.ic_add, "설명용 빈 판서 페이지 추가", 0x00475569, v -> insertBlankPage());
        btnPdfList = createIconButton(R.drawable.ic_folder_open, "다른 PDF 교과서/문서 열기", 0x00475569, v -> showPdfBrowserDialog());
        btnClosePdf = createIconButton(R.drawable.ic_file_close, "PDF 닫기 (칠판 복귀)", 0x00475569, v -> closePdf());

        bar.addView(btnPrevPage);
        bar.addView(txtPageIndicator, new LinearLayout.LayoutParams(-2, dp(48)));
        bar.addView(btnNextPage);
        bar.addView(btnAddBlankPage);
        bar.addView(btnPdfList);
        bar.addView(btnClosePdf);

        addDivider(bar);
        updatePdfControls();
        return bar;
    }

    private void updatePdfControls() {
        boolean open = pdfRenderer != null || pages.size() > 1;
        txtPageIndicator.setText(open ? (currentPage + 1) + " / " + totalPages : "PDF 열기");
        txtPageIndicator.setCompoundDrawablePadding(dp(6));
        setToolHint(txtPageIndicator, open ? "페이지 찾아보기 (터치 시 쪽 이동)" : "PDF 교과서/학습지 열기");

        btnPrevPage.setVisibility(open ? View.VISIBLE : View.GONE);
        btnNextPage.setVisibility(open ? View.VISIBLE : View.GONE);
        if (btnAddBlankPage != null) btnAddBlankPage.setVisibility(open ? View.VISIBLE : View.GONE);
        if (btnPdfList != null) btnPdfList.setVisibility(open ? View.VISIBLE : View.GONE);
        if (btnClosePdf != null) btnClosePdf.setVisibility(open ? View.VISIBLE : View.GONE);

        enableAction(btnPrevPage, currentPage > 0);
        enableAction(btnNextPage, currentPage + 1 < totalPages);
    }

    private void insertBlankPage() {
        int insertIdx = currentPage + 1;
        pages.add(insertIdx, new PageSlot(-1, null));
        totalPages = pages.size();
        goToPage(insertIdx);
        Toast.makeText(this, "설명용 빈 판서 페이지가 추가되었습니다. (수업 후 다음 쪽 이동 가능)", Toast.LENGTH_SHORT).show();
    }

    public void showPdfBrowserDialog() {
        new PdfBrowserDialog(this, new PdfBrowserDialog.OnPdfSelectedListener() {
            @Override
            public void onPdfSelected(File file) {
                loadPdfFromFile(file);
            }

            @Override
            public void onOpenSystemPicker() {
                openPdfPicker();
            }
        }).show();
    }

    public void loadPdfFromFile(File file) {
        if (file == null || !file.exists()) {
            Toast.makeText(this, "파일을 찾을 수 없습니다.", Toast.LENGTH_SHORT).show();
            return;
        }
        loadPdfFromUri(Uri.fromFile(file));
    }

    private void enableAction(View view, boolean enabled) {
        view.setEnabled(enabled);
        view.setAlpha(enabled ? 1f : 0.3f);
    }

    private final class PagePicker {
        final android.app.Dialog dialog = new android.app.Dialog(MainActivity.this);
        final android.widget.GridView grid = new android.widget.GridView(MainActivity.this);
        final android.widget.ImageView image = new android.widget.ImageView(MainActivity.this);
        final TextView indicator = new TextView(MainActivity.this);
        final Handler worker = new Handler(pdfThread.getLooper());
        final Uri uri = documentUri;
        int selected = currentPage;
        volatile int revision;
        Bitmap previewBitmap;
        View previous, next, apply;

        void show() {
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout panel = new LinearLayout(MainActivity.this);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setPadding(dp(12), dp(12), dp(12), dp(8));
            panel.setBackground(createButtonBg(0xFF1E293B));
            LinearLayout body = new LinearLayout(MainActivity.this);
            panel.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));
            grid.setNumColumns(android.widget.GridView.AUTO_FIT);
            grid.setColumnWidth(dp(46));
            grid.setVerticalSpacing(dp(4));
            grid.setHorizontalSpacing(dp(4));
            grid.setAdapter(new android.widget.BaseAdapter() {
                public int getCount() { return totalPages; }
                public Object getItem(int i) { return i; }
                public long getItemId(int i) { return i; }
                public View getView(int i, View recycled, android.view.ViewGroup parent) {
                    TextView cell = recycled == null ? new TextView(MainActivity.this) : (TextView) recycled;
                    cell.setGravity(Gravity.CENTER);
                    cell.setLayoutParams(new android.widget.AbsListView.LayoutParams(-1, dp(48)));
                    cell.setText(String.valueOf(i + 1));
                    cell.setTextColor(Color.WHITE);
                    cell.setBackground(createButtonBg(i == selected ? 0xFF2563EB : 0xFF334155));
                    cell.setSelected(i == selected);
                    setToolHint(cell, (i + 1) + "쪽 미리보기");
                    cell.setOnClickListener(v -> select(i, false));
                    return cell;
                }
            });
            body.addView(grid, new LinearLayout.LayoutParams(0, -1, 0.42f));
            image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            image.setBackground(createButtonBg(0xFF0F172A));
            LinearLayout.LayoutParams picture = new LinearLayout.LayoutParams(0, -1, 0.58f);
            picture.leftMargin = dp(12);
            body.addView(image, picture);
            LinearLayout actions = new LinearLayout(MainActivity.this);
            actions.setGravity(Gravity.CENTER_VERTICAL);
            panel.addView(actions);
            actions.addView(createIconButton(R.drawable.ic_folder_open, "다른 PDF 열기", 0, v -> { dialog.dismiss(); showPdfBrowserDialog(); }));
            actions.addView(createIconButton(R.drawable.ic_file_close, "PDF 닫고 칠판으로 돌아가기", 0, v -> { dialog.dismiss(); closePdf(); }));
            actions.addView(new View(MainActivity.this), new LinearLayout.LayoutParams(0, 1, 1f));
            previous = createIconButton(R.drawable.ic_chevron_left, "이전 쪽 미리보기", 0, v -> select(selected - 1, true));
            next = createIconButton(R.drawable.ic_chevron_right, "다음 쪽 미리보기", 0, v -> select(selected + 1, true));
            actions.addView(previous);
            indicator.setTextColor(Color.WHITE);
            actions.addView(indicator);
            actions.addView(next);
            actions.addView(new View(MainActivity.this), new LinearLayout.LayoutParams(0, 1, 1f));
            actions.addView(createIconButton(R.drawable.ic_close, "미리보기 취소", 0, v -> dialog.dismiss()));
            apply = createIconButton(R.drawable.ic_check, "선택한 쪽으로 이동", 0xFF2563EB, v -> { dialog.dismiss(); goToPage(selected); });
            actions.addView(apply);
            dialog.setContentView(panel);
            dialog.setOnDismissListener(d -> {
                ++revision;
                worker.removeCallbacksAndMessages(null);
                image.setImageDrawable(null);
                if (previewBitmap != null && !previewBitmap.isRecycled()) previewBitmap.recycle();
                previewBitmap = null;
                pagePicker = null;
            });
            Window w = dialog.getWindow();
            w.setBackgroundDrawableResource(android.R.color.transparent);
            w.getDecorView().setSystemUiVisibility(getWindow().getDecorView().getSystemUiVisibility());
            w.setLayout(Math.min(dp(750), rootLayout.getWidth() * 96 / 100),
                    Math.min(dp(440), rootLayout.getHeight() * 88 / 100));
            dialog.show();
            select(currentPage, true);
        }

        void select(int page, boolean scroll) {
            if (page < 0 || page >= totalPages) return;
            selected = page;
            final int token = ++revision;
            worker.removeCallbacksAndMessages(null);
            indicator.setText((page + 1) + "/" + totalPages);
            grid.invalidateViews();
            if (scroll && (grid.getChildCount() == 0 || page < grid.getFirstVisiblePosition() || page > grid.getLastVisiblePosition())) grid.setSelection(page);
            enableAction(previous, page > 0);
            enableAction(next, page + 1 < totalPages);
            enableAction(apply, false);
            setToolHint(apply, (page + 1) + "쪽으로 이동");
            image.setImageDrawable(null);
            if (previewBitmap != null && !previewBitmap.isRecycled()) previewBitmap.recycle();
            previewBitmap = null;
            final PageSlot target = pages.get(page);
            if (target.isNote()) {
                image.setImageBitmap(target.noteImage);
                image.setContentDescription((page + 1) + "쪽 판서 페이지");
                enableAction(apply,true);
                return;
            }
            worker.post(() -> {
                try (ParcelFileDescriptor fd = openFileDescriptorSafely(uri);
                     PdfRenderer renderer = new PdfRenderer(fd);
                     PdfRenderer.Page source = renderer.openPage(target.pdfIndex)) {
                    if (token != revision) return;
                    float scale = 640f / Math.max(source.getWidth(), source.getHeight());
                    Bitmap bitmap = Bitmap.createBitmap(Math.max(1, Math.round(source.getWidth() * scale)),
                            Math.max(1, Math.round(source.getHeight() * scale)), Bitmap.Config.ARGB_8888);
                    renderOnPaper(source, bitmap, null);
                    drawLassoPreviewMasks(bitmap, source, target.lassoMasks);
                    runOnUiThread(() -> {
                        if (token != revision) { bitmap.recycle(); return; }
                        previewBitmap = bitmap;
                        image.setImageBitmap(bitmap);
                        image.setContentDescription((page + 1) + "쪽 미리보기");
                        enableAction(apply, true);
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> { if (token == revision) Toast.makeText(MainActivity.this, "이 페이지를 미리볼 수 없습니다.", Toast.LENGTH_SHORT).show(); });
                }
            });
        }
    }

    private void setToolHint(View view, String label) {
        view.setContentDescription(label);
        if (Build.VERSION.SDK_INT >= 26) view.setTooltipText(label);
        else view.setOnLongClickListener(v -> {
            Toast.makeText(this, label, Toast.LENGTH_SHORT).show();
            return true;
        });
    }

    private ImageButton createIconButton(int icon, String label, int color, View.OnClickListener listener) {
        ImageButton button = new ImageButton(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(48), dp(48));
        params.setMargins(dp(2), 0, dp(2), 0);
        button.setLayoutParams(params);
        button.setBackground(createButtonBg(color));
        button.setImageResource(icon);
        button.setScaleType(android.widget.ImageView.ScaleType.CENTER);
        setToolHint(button, label);
        button.setOnClickListener(listener);
        return button;
    }

    private void addDivider(LinearLayout bar) {
        View div = new View(this); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(1), dp(22));
        p.setMargins(dp(8), 0, dp(8), 0); div.setLayoutParams(p); div.setBackgroundColor(0x33FFFFFF); bar.addView(div);
    }

    // v2.12: 안정적으로 파일 선택이 되던 v2.9.0 시스템 문서 선택기 복구.
    // 폴더 전체 권한 요구/앱 자체 탐색기를 사용하지 않는다.
    private void openPdfPicker() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(intent, REQUEST_CODE_PICK_PDF);
        } catch (RuntimeException e) {
            android.util.Log.w(TAG, "System PDF picker unavailable", e);
            Toast.makeText(this, "PDF 선택 창을 열 수 없습니다.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CODE_PICK_PDF || resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) return;
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException | IllegalArgumentException ignored) {
            // 읽기 권한만 가진 일회성 제공자에서도 PDF를 열 수 있도록 유지.
        }
        loadPdfFromUri(uri);
    }

    private ParcelFileDescriptor openFileDescriptorSafely(Uri uri) throws Exception {
        if (uri == null) return null;
        if ("file".equalsIgnoreCase(uri.getScheme()) || (uri.getPath() != null && uri.getPath().startsWith("/"))) {
            File f = new File(uri.getPath());
            if (f.exists()) {
                return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            }
        }
        return getContentResolver().openFileDescriptor(uri, "r");
    }

    private String getFileNameFromUri(Uri uri) {
        if (uri == null) return "";
        try {
            if ("file".equalsIgnoreCase(uri.getScheme()) || uri.getPath() != null) {
                return new File(uri.getPath()).getName();
            }
            String last = uri.getLastPathSegment();
            if (last != null) return last;
        } catch (Exception ignored) {}
        return "PDF 문서";
    }

    private void loadPdfFromUri(Uri uri) {
        if (uri == null) return;
        PdfRenderer candidate = null;
        ParcelFileDescriptor opened = null;
        try {
            opened = openFileDescriptorSafely(uri);
            if (opened == null) {
                throw new java.io.FileNotFoundException("Cannot open file: " + uri);
            }
            candidate = new PdfRenderer(opened);
            opened = null; // PdfRenderer owns the descriptor.
            Bitmap first = renderPage(candidate, 0);
            closePdf();
            pdfRenderer = candidate;
            candidate = null;
            documentUri = uri;
            pages.clear();
            for (int i = 0; i < pdfRenderer.getPageCount(); i++) pages.add(new PageSlot(i, null));
            totalPages = pages.size();
            displayPage(0, first);
            String docName = getFileNameFromUri(uri);
            Toast.makeText(this, "PDF 열기 완료: " + docName + " (" + totalPages + "쪽)", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            android.util.Log.w(TAG, "PDF open failed", e);
            Toast.makeText(this, "PDF를 열 수 없습니다: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            if (candidate != null) candidate.close();
            if (opened != null) try { opened.close(); } catch (java.io.IOException ignored) {}
        }
    }

    private Bitmap renderPage(PdfRenderer renderer, int index) {
        try (PdfRenderer.Page page = renderer.openPage(index)) {
            int bw = boardView != null ? boardView.getWidth() : 0;
            int bh = boardView != null ? boardView.getHeight() : 0;
            if (bw <= 0 || bh <= 0) {
                android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
                bw = dm.widthPixels;
                bh = dm.heightPixels;
            }
            float scale = Math.min((float) bw / page.getWidth(), (float) bh / page.getHeight());
            Bitmap bitmap = Bitmap.createBitmap(Math.max(1, Math.round(page.getWidth() * scale)),
                    Math.max(1, Math.round(page.getHeight() * scale)), Bitmap.Config.ARGB_8888);
            renderOnPaper(page, bitmap, null);
            return bitmap;
        }
    }

    private void displayPage(int index, Bitmap bitmap) {
        final Bitmap previousBitmap = currentPdfBitmap;
        final boolean previousWasNote = currentPage >= 0 && currentPage < pages.size()
                && pages.get(currentPage).isNote();
        currentPage = index;
        currentPdfBitmap = bitmap;
        PageSlot destination = pages.get(index);
        if (bitmap != null && destination.isNote()) {
            // 스냅샷은 화면 좌표로 저장된다. 확대 상태는 페이지 입장 전에 초기화한다.
            pdfDestRect.set(0,0,boardView.getWidth(),boardView.getHeight());
        } else if (bitmap != null) {
            float left = (boardView.getWidth() - bitmap.getWidth()) / 2f;
            float top = (boardView.getHeight() - bitmap.getHeight()) / 2f;
            pdfDestRect.set(left, top, left + bitmap.getWidth(), top + bitmap.getHeight());
        } else pdfDestRect.setEmpty();
        boardView.setPdfBackground(bitmap, new RectF(pdfDestRect),
                destination.strokes, destination.lassoMasks);
        if (previousBitmap != null && previousBitmap != bitmap && !previousWasNote
                && !previousBitmap.isRecycled()) previousBitmap.recycle();
        updatePdfControls();
    }

    private static void renderOnPaper(PdfRenderer.Page page, Bitmap bitmap, Matrix matrix) {
        // Render text masks and partially transparent images against opaque paper from the outset.
        bitmap.setHasAlpha(false);
        bitmap.eraseColor(Color.WHITE);
        page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
    }


    /** 페이지 선택 미리보기에서도 복제 페이지의 올가미 가림 상태를 똑같이 보여준다. */
    private void drawLassoPreviewMasks(Bitmap preview, PdfRenderer.Page pdf,
                                       ArrayList<LassoFocus.Mask> masks) {
        if (masks == null || masks.isEmpty() || preview == null) return;
        final float bw = boardView.getWidth(), bh = boardView.getHeight();
        if (bw <= 0 || bh <= 0 || pdf.getWidth() <= 0 || pdf.getHeight() <= 0) return;
        final float paperScale = Math.min(bw / pdf.getWidth(), bh / pdf.getHeight());
        final float paperW = pdf.getWidth() * paperScale;
        final float paperH = pdf.getHeight() * paperScale;
        Matrix map = new Matrix();
        map.setTranslate(-(bw - paperW) / 2f, -(bh - paperH) / 2f);
        map.postScale(preview.getWidth() / paperW, preview.getHeight() / paperH);
        Canvas c = new Canvas(preview);
        for (LassoFocus.Mask mask : masks) mask.drawTransformed(c, map);
    }

    private void requestPdfDetail() {
        final int version = ++detailVersion;
        pdfWorker.removeCallbacksAndMessages(null);
        boardView.detailBitmap = null;
        final Uri uri = documentUri;
        if (currentPage < 0 || currentPage >= pages.size() || pages.get(currentPage).isNote()) return;
        final int index = pages.get(currentPage).pdfIndex;
        final float zoom = boardView.scaleFactor;
        if (uri == null || zoom <= 1f || boardView.pdfBitmap == null) return;
        RectF visible = new RectF(0, 0, boardView.getWidth(), boardView.getHeight());
        boardView.inverseMatrix.mapRect(visible);
        if (!visible.intersect(pdfDestRect)) return;
        final RectF paper = new RectF(pdfDestRect);
        final int width = Math.max(1, Math.round(visible.width() * zoom));
        final int height = Math.max(1, Math.round(visible.height() * zoom));
        pdfWorker.post(() -> {
            if (version != detailVersion) return;
            try (ParcelFileDescriptor fd = openFileDescriptorSafely(uri)) {
                if (fd == null) return;
                try (PdfRenderer renderer = new PdfRenderer(fd);
                     PdfRenderer.Page page = renderer.openPage(index)) {
                    Matrix m = new Matrix();
                    float sx = width / visible.width(), sy = height / visible.height();
                    m.setScale(sx * paper.width() / page.getWidth(), sy * paper.height() / page.getHeight());
                    m.postTranslate((paper.left - visible.left) * sx, (paper.top - visible.top) * sy);
                    Bitmap detail = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                    renderOnPaper(page, detail, m);
                    runOnUiThread(() -> {
                        if (version != detailVersion) { detail.recycle(); return; }
                        boardView.detailRect.set(visible);
                        boardView.detailBitmap = detail;
                        boardView.invalidate();
                    });
                }
            } catch (Exception e) { android.util.Log.w(TAG, "PDF detail render", e); }
        });
    }

    public void goToPage(int newPage) {
        if (newPage < 0 || newPage >= totalPages || newPage == currentPage) return;
        try {
            PageSlot destination = pages.get(newPage);
            Bitmap bitmap;
            if (destination.isNote()) bitmap = destination.noteImage;
            else if (currentPage >= 0 && currentPage < pages.size()
                    && pages.get(currentPage).pdfIndex == destination.pdfIndex
                    && currentPdfBitmap != null && !currentPdfBitmap.isRecycled()) {
                // 원본 ↔ 올가미 복제 페이지는 PDF 배경을 재렌더링하지 않고 재사용한다.
                bitmap = currentPdfBitmap;
            } else bitmap = renderPage(pdfRenderer, destination.pdfIndex);
            // 렌더링에 실패했다면 현재 페이지/필기는 전혀 변경하지 않는다.
            boardView.finishFocus(true);
            pages.get(currentPage).strokes = boardView.getCopyOfCurrentStrokes();
            boardView.resetZoom();
            displayPage(newPage, bitmap);
        } catch (RuntimeException | OutOfMemoryError e) {
            android.util.Log.w(TAG, "Page change failed",e);
            Toast.makeText(this, "페이지를 열 수 없습니다. 메모리 또는 PDF 상태를 확인하세요.", Toast.LENGTH_SHORT).show();
        }
    }

    public void closePdf() {
        documentUri = null;
        ++detailVersion;
        if (lassoActionsPopup != null) { lassoActionsPopup.dismiss(); lassoActionsPopup = null; }
        if (pdfWorker != null) pdfWorker.removeCallbacksAndMessages(null);
        if (boardView != null) boardView.clearPdfBackground();
        if (currentPdfBitmap != null && !isCurrentNoteBitmap()
                && !currentPdfBitmap.isRecycled()) currentPdfBitmap.recycle();
        currentPdfBitmap = null;
        for (PageSlot slot : pages) {
            if (slot.noteImage != null && !slot.noteImage.isRecycled()) slot.noteImage.recycle();
        }
        pages.clear();
        pages.add(new PageSlot(-1,null));
        currentPage = 0; totalPages = 1;
        if (pdfRenderer != null) { try { pdfRenderer.close(); } catch (Exception e) {} pdfRenderer = null; }
        if (pagePicker != null) pagePicker.dialog.dismiss();
        if (txtPageIndicator != null) updatePdfControls();
    }

    private boolean isCurrentNoteBitmap() {
        return currentPage >= 0 && currentPage < pages.size()
                && pages.get(currentPage).noteImage == currentPdfBitmap;
    }

    @Override
    protected void onDestroy() {
        if (toolSizePopup != null) { toolSizePopup.dismiss(); toolSizePopup = null; }
        if (lassoActionsPopup != null) { lassoActionsPopup.dismiss(); lassoActionsPopup = null; }
        if (morePopup != null) { morePopup.dismiss(); morePopup = null; }
        super.onDestroy(); closePdf(); pdfThread.quitSafely();
    }

    // =========================================================================
    // [필기감 최우선] EB-86 Series 맞춤형 네이티브 캔버스 뷰 (Hand/Pen 분리형)
    // =========================================================================
    public static class NativeBoardView extends View {

        public static class Stroke {
            public Path path; public int color; public float width; public boolean isEraser, isHighlighter;
            public RectF bounds;
            public Stroke(Path p, int c, float w, boolean e, boolean h) {
                this.path = new Path(p); this.color = c; this.width = w; this.isEraser = e; this.isHighlighter = h;
                this.bounds = new RectF();
                this.path.computeBounds(this.bounds, true);
            }
        }

        public enum EraserMode { STROKE, AREA }
        private EraserMode eraserMode = EraserMode.STROKE;
        public EraserMode getEraserMode() { return eraserMode; }
        public void setEraserMode(EraserMode mode) {
            this.eraserMode = mode;
            sizePrefs.edit().putString("eraser_mode", mode == EraserMode.AREA ? "area" : "stroke").apply();
            invalidate();
        }

        private final FastInkPredictor fastPredictor = new FastInkPredictor();
        private final ArrayList<Stroke> erasedInGesture = new ArrayList<>();

        private Bitmap inkBitmap;
        private final Matrix inkToBoard = new Matrix();
        private final Matrix inkViewport = new Matrix();
        private Bitmap detailBitmap;
        private final RectF detailRect = new RectF();
        private Runnable viewportSettled;
        private Canvas inkCanvas;
        private final Paint bitmapPaint = new Paint(Paint.DITHER_FLAG | Paint.FILTER_BITMAP_FLAG);

        /** [필기감 최우선] 안티앨리어싱 및 디더링을 활성화하여 4K에서도 부드러운 획 구현 */
        private final Paint drawPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        private final Paint highlighterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint eraserPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint gridPaint = new Paint();

        private final Path currentStrokePath = new Path();
        private final Path segmentPath = new Path();

        public int currentColor = 0xFFFFFFFF;
        // [v2.5.0] 네 도구의 굵기는 별도로 저장한다. 펜/형광펜은 화면 px,
        // 지우개는 '짧은 화면 변 × 140/1080'을 100%로 한 상대적인 지름이다.
        private static final String SIZE_PREFS = "GNFLHS_tool_sizes_v2_5";
        private final SharedPreferences sizePrefs;
        private int penSize, smoothSize, highlighterSize, eraserPercent;
        // 기하학적 보정은 보정펜과 형광펜에서만 수행하며 각각 독립 저장한다.
        private int smoothLevel, highlighterLevel;
        // [v2.9] 스마트 빠른펜은 옵트인. 기존 빠른펜의 입력/캐시 경로를 기본값에서 유지.
        private boolean smartPenEnabled;
        private int smartPauseMillis;
        // opt-in: v2.16 기존펜 동작은 변경하지 않고, 고속펜이 선택된 획만 즉시 선분 비트맵 경로를 쓴다.
        private boolean highSpeedPenEnabled;
        private boolean highSpeedStroke;
        private boolean highSpeedMoved;
        private boolean eraserCrosshairEnabled = true;
        private int eraserCrosshairLength = 3; // 1 짧게 · 2 보통 · 3 길게
        private boolean eraserPalmTopEnabled = true; // 손바닥 접촉에만 적용, 기본 켜짐
        private int boardBgColor;
        public ToolMode currentTool = ToolMode.PEN; // 기본 모드는 필기
        private boolean showGrid = false;

        private float lastX, lastY, lastMidX, lastMidY;
        private float handX, handY;
        private int activePointer = -1;
        private boolean erasing, highlighting;
        private final Paint strokePaint = new Paint();
        private final Path preview = new Path();
        /*
         * EB-86(Android 11) 필기감 기준 — 2026-11-12, 버전 2.2.10.
         * 사용자 실기 피드백: “판서감도 좋구요”. 이는 체감 평가이며 지연 시간 실측값은 없다.
         * 2.2.4의 펜촉 추적·짧은 예측·64구간 캐시에 임시 지우개와 두 손가락 이동을 결합한 버전이다.
         * currentStrokePath는 실행 취소·복원에 쓰는 전체 획이다.
         * pendingInk는 아직 비트맵에 합치지 않은 꼬리이며, 필기 중 매 프레임 그리는 범위다.
         * tip은 마지막 유효 입력, lead는 화면에 잠시 덧그리는 예측 변위다.
         * 도구를 추가할 때도 일반 펜의 MOVE/onDraw에서는 Path를 재사용하고,
         * 전체 획 복사, 저장 작업, 추가 입력을 기다리는 처리는 이 경로에 넣지 않는다.
         * 입력 또는 렌더러 변경 후 같은 EB-86에서 2.2.10과 소수점·짧은 첨자·빠른 분수선·긴 곡선을 비교한다.
         * 획을 쓰는 중 손바닥 추가, 임시 지우개 및 두 손가락 확대 직후의 첫 획도 함께 확인한다.
         */
        private final Path pendingInk = new Path();
        private int pendingSegments;
        private float tipX, tipY, priorDx, priorDy, leadX, leadY;
        private long tipTime;
        private boolean livePen() {
            return currentTool == ToolMode.PEN && !erasing;
        }

        private void updateTip(float x, float y, long time) {
            float dx = x - tipX, dy = y - tipY;
            long elapsed = time - tipTime;
            leadX = leadY = 0;
            float length = (float)Math.hypot(dx, dy);
            float previous = (float)Math.hypot(priorDx, priorDy);
            // 입력 간격이 32ms 이하이고 2화면픽셀 이상 움직였으며 두 방향이 거의 같을 때만 예측한다.
            // factor는 입력 변위를 최대 8ms의 이동량, 최대 8화면픽셀로 제한한다.
            if (elapsed > 0 && elapsed <= 32 && length * scaleFactor >= 2
                    && dx * priorDx + dy * priorDy > 0.94f * length * previous) {
                float factor = Math.min(8f / elapsed, 8f / (length * scaleFactor));
                leadX = dx * factor;
                leadY = dy * factor;
            }
            tipX = x; tipY = y; tipTime = time;
            priorDx = dx; priorDy = dy;
        }
        // [v2.6.0] 도형/스플라인은 보정펜·형광펜에만 적용한다.
        // 1~8단계: 기존 빠른펜과 분리된 획 완료 시 적응형 보정.
        // 좌표는 단일 float 배열(x,y 반복)에 저장. 빠른펜 MOVE 루프에는 이 로직이 없다.
        private float[] shapePoints = new float[512];
        private int shapeCount;
        private boolean shapeStroke;
        // 스마트 펜의 정지 인식은 입력 중 매 프레임 재계산하지 않는다.
        private boolean smartStroke;
        private boolean smartJustCommitted;
        private boolean smartHasFlushedInk;
        private float smartLineAX, smartLineAY, smartLineBX, smartLineBY;
        private float smartLinePauseX, smartLinePauseY;
        private float smartLineMoveX, smartLineMoveY;
        // 빠른펜의 MOVE에서 Handler 예약/취소를 반복하지 않기 위한 단일 스마트 타이머.
        private boolean smartTimerPending;
        private long smartLastMotionTime;
        private InkShapeRecognizer.Shape detectedShape;
        private boolean straightLocked;
        private final Path recognizedPath = new Path();
        private static final long SHAPE_PAUSE_MS = 350L;
        // [v2.6.0 build fix] Runnable field initializer references this zoom value.
        // Declare it before the lambda to avoid javac illegal forward reference.
        private float scaleFactor = 1.0f;
        private final Runnable smartPauseTicker = new Runnable() {
            @Override public void run() {
                smartTimerPending=false;
                if (activePointer < 0 || !smartStroke || !shapeStroke || straightLocked
                        || detectedShape != null || smartJustCommitted) return;
                long elapsed=android.os.SystemClock.uptimeMillis()-smartLastMotionTime;
                if (elapsed < smartPauseMillis) {
                    smartTimerPending=true;
                    postDelayed(this,Math.max(1L,smartPauseMillis-elapsed));
                } else {
                    runSmartPauseRecognition();
                }
            }
        };
        private final Runnable recognizeAfterPause = () -> {
            if (activePointer < 0 || !shapeStroke || shapeCount < 4 || erasing) return;
            if (straightLocked || detectedShape != null || smartJustCommitted) return;
            if (smartStroke) {
                // [v2.9] 오직 멈춤 시점에만 분류. MOVE의 빠른펜 캐시/예측 경로 그대로 유지.
                SmartPenRecognizer.Action action = SmartPenRecognizer.classify(
                        shapePoints,shapeCount,scaleFactor);
                if (action == SmartPenRecognizer.Action.NONE) return;
                if (action == SmartPenRecognizer.Action.LINE) {
                    lockSmartLine();
                    // 이미 그려진 64구간 캐시를 한번만 되감고 직선 오버레이로 교체.
                    if (smartHasFlushedInk) refreshCanvas();
                    rebuildRecognizedPath();
                } else if (action == SmartPenRecognizer.Action.CLOSED) {
                    detectedShape=InkShapeRecognizer.detectClosed(shapePoints,shapeCount,scaleFactor);
                    if (detectedShape != null) {
                        rebuildRecognizedPath();
                        commitSmartSegment(recognizedPath);
                    }
                } else if (action == SmartPenRecognizer.Action.CURVE) {
                    commitSmartSegment(correctedSpline());
                }
                invalidate();
                return;
            }
            // 기존 보정펜/형광펜 경로는 유지한다.
            InkShapeRecognizer.Shape closed = InkShapeRecognizer.detectClosed(shapePoints,shapeCount,scaleFactor);
            if (closed != null) {
                detectedShape = closed;
                rebuildRecognizedPath();
                invalidate();
            } else if (InkShapeRecognizer.looksStraight(shapePoints,shapeCount,scaleFactor)) {
                straightLocked = true;
                rebuildRecognizedPath();
                invalidate();
            }
        };

        /** 정지 이후 움직임은 길이 조절이 아닌 직선 전체 평행 이동이다. */
        private void runSmartPauseRecognition() { recognizeAfterPause.run(); }

        private void lockSmartLine() {
            straightLocked = true;
            smartLineAX = shapePoints[0]; smartLineAY = shapePoints[1];
            smartLineBX = shapePoints[(shapeCount-1)*2];
            smartLineBY = shapePoints[(shapeCount-1)*2+1];
            float dx=smartLineBX-smartLineAX,dy=smartLineBY-smartLineAY;
            // 최초 직선 변환 시에만 수평/수직 스냅. 이동 중 기울기·길이는 고정.
            if (Math.abs(dy)<=Math.abs(dx)*.16f) smartLineBY=smartLineAY;
            else if (Math.abs(dx)<=Math.abs(dy)*.16f) smartLineBX=smartLineAX;
            smartLinePauseX=lastX;
            smartLinePauseY=lastY;
            smartLineMoveX=smartLineMoveY=0;
        }

        /** 원/직사각형/곡선은 멈춘 즉시 편집 기록에 저장한다.
         *  펜이 눌린 채여도 다음 움직임을 새 획으로 처리하므로 기존 도형은 바뀌지 않는다. */
        private void commitSmartSegment(Path path) {
            if (!smartStroke || smartJustCommitted) return;
            // 필기 중 64구간씩 합친 이전 원본 궤적만 제거한 다음 최종 도형을 표시한다.
            // 전체 리빌드는 정지에 딱 한번만, MOVE에서는 발생하지 않는다.
            if (smartHasFlushedInk) refreshCanvas();
            inkCanvas.drawPath(path,strokePaint);
            Stroke completed=new Stroke(path,strokePaint.getColor(),
                    strokePaint.getStrokeWidth(),false,false);
            currentStrokes.add(completed);
            editHistory.recordAdd(completed);
            removeCallbacks(recognizeAfterPause);
            removeCallbacks(smartPauseTicker);
            smartTimerPending=false;
            shapeStroke=false;
            smartStroke=false;
            straightLocked=false;
            detectedShape=null;
            smartJustCommitted=true;
            smartHasFlushedInk=false;
            pendingInk.rewind();
            leadX=leadY=0;
            invalidate();
        }

        private void resetShapeStroke() {
            removeCallbacks(recognizeAfterPause);
            removeCallbacks(smartPauseTicker);
            smartTimerPending=false;
            shapeCount = 0;
            straightLocked = false;
            detectedShape = null;
            recognizedPath.rewind();
            shapeStroke = false;
            smartStroke = false;
        }

        private void appendShapePoint(float x, float y) {
            if (!shapeStroke) return;
            // 약 1 화면 px 이하의 중복 입력은 저장하지 않음 (메모리와 스플라인 비용 제한).
            if (shapeCount > 0) {
                float dx=(x-shapePoints[(shapeCount-1)*2])*scaleFactor;
                float dy=(y-shapePoints[(shapeCount-1)*2+1])*scaleFactor;
                if (dx*dx+dy*dy < 1f) return;
            }
            if (shapeCount >= 4096) {
                // 아주 긴 획의 뒤쪽이 잘리지 않게 이전 샘플을 1/2로 다운샘플링한다.
                // 빠른펜에는 적용되지 않으며 4096샘플에 한 번만 실행된다.
                for (int i=1;i<2048;i++) {
                    shapePoints[i*2]=shapePoints[i*4];
                    shapePoints[i*2+1]=shapePoints[i*4+1];
                }
                shapeCount = 2048;
            }
            if (shapeCount*2+1 >= shapePoints.length) {
                float[] bigger = new float[Math.min(8192, shapePoints.length*2)];
                System.arraycopy(shapePoints,0,bigger,0,shapeCount*2);
                shapePoints = bigger;
            }
            shapePoints[shapeCount*2]=x;
            shapePoints[shapeCount*2+1]=y;
            shapeCount++;
            if (straightLocked) {
                rebuildRecognizedPath();
            } else if (detectedShape == null) {
                if (smartStroke) {
                    // 원본 입력 루프에서는 현재 시각 갱신 및 부울 검사만 수행.
                    smartLastMotionTime=android.os.SystemClock.uptimeMillis();
                    if (!smartTimerPending) {
                        smartTimerPending=true;
                        postDelayed(smartPauseTicker,smartPauseMillis);
                    }
                } else {
                    removeCallbacks(recognizeAfterPause);
                    postDelayed(recognizeAfterPause,SHAPE_PAUSE_MS);
                }
            }
        }

        private void rebuildRecognizedPath() {
            recognizedPath.rewind();
            if (straightLocked && smartStroke) {
                // MOVE 당 float 배열 생성하지 않음: 획의 전체 평행 이동.
                recognizedPath.moveTo(smartLineAX+smartLineMoveX,smartLineAY+smartLineMoveY);
                recognizedPath.lineTo(smartLineBX+smartLineMoveX,smartLineBY+smartLineMoveY);
            } else if (straightLocked && shapeCount >= 2) {
                float x0=shapePoints[0],y0=shapePoints[1];
                float x1=shapePoints[(shapeCount-1)*2],y1=shapePoints[(shapeCount-1)*2+1];
                float dx=x1-x0,dy=y1-y0;
                // 수평/수직 방향에서 약 ±9도 안으로 들어오면 끝점의 각도를 고정한다.
                if (Math.abs(dy) <= Math.abs(dx)*0.16f) y1=y0;
                else if (Math.abs(dx) <= Math.abs(dy)*0.16f) x1=x0;
                recognizedPath.moveTo(x0,y0);
                recognizedPath.lineTo(x1,y1);
            } else if (detectedShape != null) {
                if (detectedShape.kind == InkShapeRecognizer.Kind.CIRCLE) {
                    float r=detectedShape.radius;
                    recognizedPath.addCircle(detectedShape.centerX,detectedShape.centerY,r,Path.Direction.CW);
                } else {
                    float[] c=detectedShape.corners;
                    recognizedPath.moveTo(c[0],c[1]);
                    for (int i=1;i<4;i++) recognizedPath.lineTo(c[i*2],c[i*2+1]);
                    recognizedPath.close();
                }
            }
        }

        /** 단순 평균 후 Catmull-Rom -> cubic Bezier. 획 끝점은 반드시 실제 접촉점에 유지. */
        private Path correctedSpline() {
            Path output = new Path();
            if (shapeCount <= 0) return output;
            if (shapeCount == 1) {
                output.moveTo(shapePoints[0],shapePoints[1]);
                output.rLineTo(.01f,0); return output;
            }
            int strength = smartStroke ? 8 :
                    (currentTool == ToolMode.HIGHLIGHTER ? highlighterLevel : smoothLevel);
            // 획 완료 시에만 실행. 필기 좌표의 불균일한 밀도에 영향받지 않도록
            // 화면상의 호 길이를 기준으로 손떨림을 보정하며 시작/끝점을 고정한다.
            float[] filtered = AdaptiveStrokeSmoother.smooth(shapePoints,shapeCount,scaleFactor,strength);
            output.moveTo(filtered[0],filtered[1]);
            if (strength == 1 || shapeCount <= 2) {
                for (int i=1;i<shapeCount;i++) output.lineTo(filtered[i*2],filtered[i*2+1]);
                return output;
            }
            // 스플라인 연속성과 원래 선 위치 간 균형: 강도에 따라 접선 영향량 차등.
            // Catmull-Rom의 표준 접선 비율을 유지해 강한 보정 단계에서도 튀지 않도록 한다.
            float tangent = .166667f;
            for (int i=0;i<shapeCount-1;i++) {
                int a=Math.max(0,i-1), b=i, c=i+1, d=Math.min(shapeCount-1,i+2);
                float ax=filtered[a*2],ay=filtered[a*2+1];
                float bx=filtered[b*2],by=filtered[b*2+1];
                float cx=filtered[c*2],cy=filtered[c*2+1];
                float dx=filtered[d*2],dy=filtered[d*2+1];
                output.cubicTo(bx+(cx-ax)*tangent, by+(cy-ay)*tangent,
                        cx-(dx-bx)*tangent,cy-(dy-by)*tangent,cx,cy);
            }
            return output;
        }

        private final Matrix viewMatrix = new Matrix();
        private final Matrix inverseMatrix = new Matrix();
        private float panX = 0f, panY = 0f;
        private ScaleGestureDetector scaleDetector;

        private final ArrayList<Stroke> currentStrokes = new ArrayList<>();
        // [v2.8.0] 실제 화면 비트맵을 복사하지 않는 획 기반 편집 이력.
        // 별도 순수 Java 클래스로 분리하여 전체삭제·복원 회귀 테스트를 가능하게 했다.
        private final StrokeEditHistory<Stroke> editHistory = new StrokeEditHistory<>();

        private Bitmap pdfBitmap;
        private RectF pdfRect;

        public NativeBoardView(Context context, int bgColor) {
            super(context);
            this.boardBgColor = bgColor;
            sizePrefs = context.getSharedPreferences(SIZE_PREFS, Context.MODE_PRIVATE);
            penSize = limit(sizePrefs.getInt("pen", 8), 1, 40);
            smoothSize = limit(sizePrefs.getInt("smooth", 8), 1, 40);
            highlighterSize = limit(sizePrefs.getInt("highlighter", 20), 4, 72);
            eraserPercent = limit(sizePrefs.getInt("eraser", 100), 25, 250);
            // 저장된 1~4 기존 단계 값은 계속 읽어 기존 사용자 설정을 유지한다.
            smoothLevel = limit(sizePrefs.getInt("smooth_level", 2), 1, 8);
            highlighterLevel = limit(sizePrefs.getInt("highlighter_level", 2), 1, 8);
            smartPenEnabled=sizePrefs.getBoolean("smart_pen_enabled",false);
            smartPauseMillis=SmartPenRecognizer.clampPause(sizePrefs.getInt("smart_pause_ms",400));
            highSpeedPenEnabled=sizePrefs.getBoolean("high_speed_pen_enabled",false);
            eraserCrosshairEnabled = sizePrefs.getBoolean("eraser_crosshair_on",true);
            eraserCrosshairLength = limit(sizePrefs.getInt("eraser_crosshair_length",3),1,3);
            eraserPalmTopEnabled = sizePrefs.getBoolean("eraser_palm_top_enabled",true);
            eraserMode = "area".equals(sizePrefs.getString("eraser_mode", "stroke")) ? EraserMode.AREA : EraserMode.STROKE;
            initPaints();
            initScaleDetector(context);
        }

        /** [필기감 최우선] ROUND 조인/캡 설정을 통해 자연스러운 필기 끝처리 구현 */
        private void initPaints() {
            drawPaint.setColor(currentColor);
            drawPaint.setStyle(Paint.Style.STROKE);
            drawPaint.setStrokeJoin(Paint.Join.ROUND);
            drawPaint.setStrokeCap(Paint.Cap.ROUND);
            drawPaint.setStrokeWidth(penSize);

            highlighterPaint.setStyle(Paint.Style.STROKE);
            highlighterPaint.setStrokeJoin(Paint.Join.ROUND);
            highlighterPaint.setStrokeCap(Paint.Cap.SQUARE);
            highlighterPaint.setColor(currentColor);
            highlighterPaint.setStrokeWidth(highlighterSize);
            highlighterPaint.setAlpha(90);

            eraserPaint.setStyle(Paint.Style.STROKE);
            eraserPaint.setStrokeJoin(Paint.Join.ROUND);
            eraserPaint.setStrokeCap(Paint.Cap.ROUND);
            eraserPaint.setStrokeWidth(getEraserScreenDiameter()); // 화면 크기에 비례, 줌 배율과 무관
            eraserPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));

            gridPaint.setColor(0x1A94A3B8); gridPaint.setStrokeWidth(1.2f);
            crosshairOutline.setStyle(Paint.Style.STROKE);
            crosshairOutline.setStrokeCap(Paint.Cap.ROUND);
            crosshairOutline.setStrokeWidth(5f);
            crosshairOutline.setColor(0xFF102334);
            crosshairInk.setStyle(Paint.Style.STROKE);
            crosshairInk.setStrokeCap(Paint.Cap.ROUND);
            crosshairInk.setStrokeWidth(2.8f);
            crosshairInk.setColor(0xFF22D3EE);
        }

        private void initScaleDetector(Context context) {
            scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override
                public boolean onScale(ScaleGestureDetector d) {
                    // [필기감 최우선] Hand 모드일 때만 핀치 줌 허용
                    if (currentTool != ToolMode.HAND) return false;
                    float previous = scaleFactor;
                    scaleFactor = Math.max(0.5f, Math.min(scaleFactor * d.getScaleFactor(), 4.0f));
                    float ratio = scaleFactor / previous;
                    panX = d.getFocusX() + (panX - d.getFocusX()) * ratio;
                    panY = d.getFocusY() + (panY - d.getFocusY()) * ratio;
                    updateMatrices(); invalidate(); return true;
                }
            });
        }

        private void updateMatrices() {
            viewMatrix.reset(); viewMatrix.postScale(scaleFactor, scaleFactor);
            viewMatrix.postTranslate(panX, panY); viewMatrix.invert(inverseMatrix);
        }

        private void settleViewport() {
            if (inkCanvas != null && !inkViewport.equals(viewMatrix)) {
                inkViewport.set(viewMatrix);
                inkViewport.invert(inkToBoard);
                inkCanvas.setMatrix(inkViewport);
                refreshCanvas();
            }
            if (viewportSettled != null) viewportSettled.run();
        }

        public void resetZoom() { scaleFactor = 1.0f; panX = 0; panY = 0; updateMatrices(); settleViewport(); invalidate(); }
        public void setToolMode(ToolMode m) {
            finishGesture();
            handVisualCount = 0;
            if (currentTool == ToolMode.LASSO && m != currentTool) focus.cancelDrag();
            this.currentTool = m;
            applyToolPaints();
            invalidate();
        }
        public void setColor(int c) { this.currentColor = c; drawPaint.setColor(c); highlighterPaint.setColor(c); highlighterPaint.setAlpha(90); }

        private static int limit(int value, int minimum, int maximum) {
            return Math.max(minimum, Math.min(maximum, value));
        }

        private void applyToolPaints() {
            drawPaint.setStrokeWidth(currentTool == ToolMode.SMOOTH ? smoothSize : penSize);
            highlighterPaint.setStrokeWidth(highlighterSize);
            eraserPaint.setStrokeWidth(getEraserScreenDiameter());
        }

        public int getToolSize(ToolMode mode) {
            switch (mode) {
                case PEN: return penSize;
                case SMOOTH: return smoothSize;
                case HIGHLIGHTER: return highlighterSize;
                case ERASER: return eraserPercent;
                default: return penSize;
            }
        }

        public void setToolSize(ToolMode mode, int width) {
            // 크기를 바꾸기 전 진행 중인 획을 끝내야 획 중간에 굵기가 달라지지 않는다.
            endStroke();
            switch (mode) {
                case PEN:
                    penSize = limit(width, 1, 40);
                    break;
                case SMOOTH:
                    smoothSize = limit(width, 1, 40);
                    break;
                case HIGHLIGHTER:
                    highlighterSize = limit(width, 4, 72);
                    break;
                case ERASER:
                    eraserPercent = limit(width, 25, 250);
                    break;
                default: return;
            }
            applyToolPaints();
            invalidate();
        }

        /** 현재 크기를 도구별로 독립 저장. SeekBar 조작 완료/팝업 닫힘에만 호출. */
        public void persistToolSize(ToolMode mode) {
            switch (mode) {
                case PEN: sizePrefs.edit().putInt("pen", penSize).apply(); break;
                case SMOOTH: sizePrefs.edit().putInt("smooth", smoothSize).apply(); break;
                case HIGHLIGHTER: sizePrefs.edit().putInt("highlighter", highlighterSize).apply(); break;
                case ERASER: sizePrefs.edit().putInt("eraser", eraserPercent).apply(); break;
                default: break;
            }
        }

        public boolean isSmartPenEnabled() { return smartPenEnabled; }
        public int getSmartPauseMillis() { return smartPauseMillis; }
        public void setSmartPenEnabled(boolean enabled) {
            finishGesture();
            smartPenEnabled=enabled;
            sizePrefs.edit().putBoolean("smart_pen_enabled",enabled).apply();
        }
        public void setSmartPauseMillis(int milliseconds) {
            finishGesture();
            smartPauseMillis=SmartPenRecognizer.clampPause(milliseconds);
            sizePrefs.edit().putInt("smart_pause_ms",smartPauseMillis).apply();
        }

        public int getCorrectionLevel(ToolMode mode) {
            return mode == ToolMode.HIGHLIGHTER ? highlighterLevel : smoothLevel;
        }

        public void setCorrectionLevel(ToolMode mode, int level) {
            endStroke();
            if (mode == ToolMode.SMOOTH) smoothLevel = limit(level, 1, 8);
            else if (mode == ToolMode.HIGHLIGHTER) highlighterLevel = limit(level, 1, 8);
        }

        public void persistCorrectionLevel(ToolMode mode) {
            if (mode == ToolMode.SMOOTH) sizePrefs.edit().putInt("smooth_level", smoothLevel).apply();
            else if (mode == ToolMode.HIGHLIGHTER)
                sizePrefs.edit().putInt("highlighter_level", highlighterLevel).apply();
        }

        /** 십자선 옵션은 화면 오버레이 전용이며 필기/지우기 히스토리에 남지 않는다. */
        public boolean isEraserCrosshairEnabled() { return eraserCrosshairEnabled; }
        public int getEraserCrosshairLength() { return eraserCrosshairLength; }
        public boolean isEraserPalmTopEnabled() { return eraserPalmTopEnabled; }
        public void setEraserPalmTopEnabled(boolean enabled) {
            // 활성 지우기 도중 변경하면 삭제 궤적이 튈 수 있으므로 현재 획을 확정한다.
            finishGesture();
            eraserPalmTopEnabled=enabled;
            sizePrefs.edit().putBoolean("eraser_palm_top_enabled",enabled).apply();
            invalidate();
        }
        public void setEraserCrosshairEnabled(boolean enabled) {
            eraserCrosshairEnabled=enabled;
            sizePrefs.edit().putBoolean("eraser_crosshair_on",enabled).apply();
            invalidate();
        }
        public void setEraserCrosshairLength(int length) {
            eraserCrosshairLength=limit(length,1,3);
            sizePrefs.edit().putInt("eraser_crosshair_length",eraserCrosshairLength).apply();
            invalidate();
        }

        public float getEraserScreenDiameter() {
            int shortSide = Math.min(getWidth(), getHeight());
            if (shortSide <= 0) {
                android.util.DisplayMetrics display = getResources().getDisplayMetrics();
                shortSide = Math.min(display.widthPixels, display.heightPixels);
            }
            // 1080px 짧은 화면에서 기본 지름 140px; 4K/다른 패널에도 비례.
            // 현재 확대 배율(scaleFactor)은 여기서 사용하지 않는다.
            return Math.max(24f, shortSide * (140f / 1080f) * eraserPercent / 100f);
        }
        public void setBoardColor(int c) { this.boardBgColor = c; invalidate(); }
        public boolean isGridEnabled() { return showGrid; }
        public boolean toggleGrid() { showGrid = !showGrid; invalidate(); return showGrid; }
        public boolean isHighSpeedPenEnabled() { return highSpeedPenEnabled; }
        public void setHighSpeedPenEnabled(boolean enabled) {
            if (enabled==highSpeedPenEnabled) return;
            finishGesture(); // 획의 중간에서는 엔진을 바꾸지 않는다.
            highSpeedPenEnabled=enabled;
            sizePrefs.edit().putBoolean("high_speed_pen_enabled",enabled).apply();
            invalidate();
        }
        private final LassoFocus focus = new LassoFocus();
        // NEW_PAGE는 기존 올가미의 비동기 배경색 측정이 끝난 뒤 복제해야 한다.
        private boolean lassoAutoPage;
        private final ArrayList<LassoFocus.Mask> retainedPageMasks = new ArrayList<>();
        // 기존 획만 선택 영역으로 잘라 캐시에 넣고 이후의 판서는 전체 화면에 그린다.
        private final java.util.HashSet<Stroke> beforeFocus = new java.util.HashSet<>();
        private ArrayList<Stroke> focusStartStrokes;
        private StrokeEditHistory.Snapshot<Stroke> focusStartHistory;
        /** 집중 작업 시작 이전 상태를 보존한다. 삭제/되돌리기도 안전하게 원복된다. */
        private void beginFocusEdit() {
            finishGesture();
            focusStartStrokes = new ArrayList<>(currentStrokes);
            focusStartHistory = editHistory.snapshot();
        }

        private void finishFocus(boolean keepNewInk) {
            finishGesture();
            boolean rebuild = focus.isActive();
            if (!keepNewInk && focusStartStrokes != null && focusStartHistory != null) {
                currentStrokes.clear();
                currentStrokes.addAll(focusStartStrokes);
                editHistory.restore(focusStartHistory);
            }
            focus.clear();
            beforeFocus.clear();
            focusStartStrokes = null;
            focusStartHistory = null;
            if (rebuild) refreshCanvas();
        }

        /** 기존 올가미에서 이미 계산된 선택 영역과 배경색을 불변 사본으로 만든다. */
        private LassoFocus.Mask copyActiveLassoMask() {
            return focus.snapshotMask();
        }

        private Runnable focusChanged;
        private Handler focusWorker;

        private void resetFocus() {
            boolean changed = focus.isActive() || currentTool == ToolMode.LASSO;
            focus.clear();
            beforeFocus.clear();
            focusStartStrokes = null;
            focusStartHistory = null;
            if (changed && focusChanged != null) focusChanged.run();
        }

        public void setPdfBackground(Bitmap bm, RectF r, ArrayList<Stroke> saved,
                                     ArrayList<LassoFocus.Mask> masks) {
            finishGesture(); resetFocus(); editHistory.reset();
            retainedPageMasks.clear();
            if (masks != null) retainedPageMasks.addAll(masks);
            this.pdfBitmap = bm; this.pdfRect = r; clearInkCanvas(); currentStrokes.clear();
            if (saved != null) {
                // 기존 v2.7의 동작 보존: PDF 페이지 재방문 후에도 저장된 획을 되돌릴 수 있다.
                // 한 페이지의 이력은 페이지 교체 시 초기화되지만 현재 획은 개별 취소 가능.
                for (Stroke s : saved) {
                    currentStrokes.add(s);
                    editHistory.recordAdd(s);
                    drawStrokeOnCanvas(s);
                }
            }
            if (viewportSettled != null) viewportSettled.run();
            invalidate();
        }

        public void clearPdfBackground() {
            // PDF 닫기는 전체삭제 버튼과 다르다: 문서를 닫는 동안 이전 실행취소 기록을 남기지 않는다.
            finishGesture(); resetFocus();
            detailBitmap = null; this.pdfBitmap = null; this.pdfRect = null;
            retainedPageMasks.clear();
            currentStrokes.clear(); editHistory.reset();
            clearInkCanvas(); invalidate();
        }
        public ArrayList<Stroke> getCopyOfCurrentStrokes() { endStroke(); return new ArrayList<>(currentStrokes); }
        private void clearInkCanvas() { if (inkCanvas != null) inkCanvas.drawColor(0, PorterDuff.Mode.CLEAR); }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            if (w > 0 && h > 0) {
                // [필기감 최우선] onDraw 시점의 계산을 최소화하기 위해 오프스크린 비트맵 캐싱 사용
                eraserPaint.setStrokeWidth(getEraserScreenDiameter());
                inkBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                inkCanvas = new Canvas(inkBitmap);
                inkViewport.set(viewMatrix);
                inkViewport.invert(inkToBoard);
                inkCanvas.setMatrix(inkViewport);
                refreshCanvas();
            }
        }

        public void undo() {
            finishGesture();
            if (editHistory.undo(currentStrokes)) refreshCanvas();
        }
        public void redo() {
            finishGesture();
            if (editHistory.redo(currentStrokes)) refreshCanvas();
        }
        private void refreshCanvas() { clearInkCanvas(); for (Stroke s : currentStrokes) drawStrokeOnCanvas(s); invalidate(); }

        private void drawStrokeOnCanvas(Stroke s) {
            if (focus.isActive() && beforeFocus.contains(s)) {
                inkCanvas.save();
                focus.clipInterior(inkCanvas);
                drawStroke(inkCanvas, s);
                inkCanvas.restore();
            } else {
                drawStroke(inkCanvas, s);
            }
        }

        private void drawStroke(Canvas target, Stroke s) {
            Paint p = s.isEraser ? eraserPaint : (s.isHighlighter ? highlighterPaint : drawPaint);
            float ow = p.getStrokeWidth(); int oc = p.getColor();
            p.setStrokeWidth(s.width); p.setColor(s.color);
            if (s.isHighlighter) p.setAlpha(90);
            target.drawPath(s.path, p);
            p.setStrokeWidth(ow); p.setColor(oc);
        }

        public void clearCurrentPage() {
            finishGesture();
            if (currentStrokes.isEmpty()) return; // 빈 화면에서는 히스토리 유지
            if (focus.isActive()) resetFocus();
            // 작업 기록을 지우지 않는다. 전체삭제를 단일 작업으로 기록한다.
            editHistory.recordClear(currentStrokes);
            currentStrokes.clear();
            clearInkCanvas();
            invalidate();
        }

        public Bitmap createFullExportBitmap() {
            if (getWidth() <= 0) return null;
            endStroke();
            Bitmap b = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            c.drawColor(boardBgColor);
            // 현재 화면과 동일한 PDF/올가미 가림/필기 캐시 순서로 저장한다.
            // 지우개는 이미 inkBitmap에 반영돼 있어 임시 비트맵 중복 생성이 없다.
            drawPaper(c);
            drawInkCache(c);
            return b;
        }

        /** [필기감 최우선] EB-86 IR 센서 지글거림 및 오작동 차단 필기 엔진 */
        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (currentTool == ToolMode.LASSO) {
                if (focus.drag(event, inverseMatrix, viewMatrix, getWidth(), getHeight())) {
                    // 선택이 끝난 바로 이 시점을 작업 체크포인트로 저장한다.
                    beginFocusEdit();
                    focus.measure(this, boardBgColor, viewMatrix,
                            c -> { drawPaper(c); drawInkCache(c); }, focusWorker,
                            lassoAutoPage ? () -> {
                                if (focusChanged != null) focusChanged.run();
                            } : null);
                    beforeFocus.addAll(currentStrokes);
                    // 보류 중인 편집 중 화면에 다시 나타날 수 있는 획도 클리핑 목록에 넣는다.
                    beforeFocus.addAll(editHistory.referencedByRedo());
                    refreshCanvas();
                    // 일회성 캡처가 아니라 기존 가림 색 분석이 끝날 때만 새 페이지 생성.
                    if (!lassoAutoPage && focusChanged != null) focusChanged.run();
                }
                invalidate();
                return true;
            }
            if (currentTool == ToolMode.HAND) {
                navigate(event, action);
                return true;
            }
            if (action == MotionEvent.ACTION_DOWN) {
                finishGesture();
                if (inkCanvas == null) return true;
                int id = event.getPointerId(0);
                holdX = cursorX = event.getX();
                holdY = event.getY();
                boolean isBroad = broad(event, 0);
                eraserOffsetY = EraserPlacement.offsetY(eraserPalmTopEnabled, isBroad,
                        event.getTouchMajor(0), event.getSize(0),
                        getEraserScreenDiameter(), Math.min(getWidth(),getHeight()));
                cursorY = EraserPlacement.eraserY(holdY, eraserOffsetY,
                        getEraserScreenDiameter(), getHeight());
                if (isBroad) {
                    // [EB-86 실측 최적화] 첫 접촉이 손바닥이면 펜 선을 긋지 않고 즉시 지우개 모드로 진입
                    canJoin = false;
                    hold = Hold.ERASE;
                    eraserPointer = id;
                    beginInk(id, cursorX, cursorY, event.getEventTime(), true);
                } else {
                    // [v2.4.0] 첫 점은 즉시 해당 도구로 기록한다. 두 손가락 진입만 별도 판단.
                    // 잘못된 '장시간 누름 => 지우개' 전환이 기존 필기를 삭제하지 않도록 제거.
                    canJoin = currentTool != ToolMode.ERASER && finger(event, 0);
                    beginInk(id, holdX, currentTool == ToolMode.ERASER ? cursorY : holdY,
                            event.getEventTime(), currentTool == ToolMode.ERASER);
                }
                requestUnbufferedDispatch(event);
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL) {
                finishGesture();
                return true;
            }
            if (hold == Hold.RELEASE) return true;
            if (hold == Hold.PAIR || hold == Hold.NAVIGATE) {
                if (event.getPointerCount() != 2 || action != MotionEvent.ACTION_MOVE) {
                    finishGesture();
                    hold = Hold.RELEASE;
                } else {
                    trackPair(event);
                }
                return true;
            }
            int index = event.findPointerIndex(activePointer >= 0 ? activePointer : eraserPointer);
            if (index < 0) return true;
            if (action == MotionEvent.ACTION_POINTER_DOWN) {
                int second = event.getActionIndex();
                if (!erasing && broad(event, second)) {
                    // [EasiNote 제스처 지우개] 필기 중 손바닥/손날 접촉 시 즉시 손바닥 지우개 전환
                    finishGesture();
                    hold = Hold.ERASE;
                    eraserPointer = event.getPointerId(second);
                    holdX = cursorX = event.getX(second);
                    holdY = event.getY(second);
                    eraserOffsetY = EraserPlacement.offsetY(eraserPalmTopEnabled, true,
                            event.getTouchMajor(second), event.getSize(second),
                            getEraserScreenDiameter(), Math.min(getWidth(), getHeight()));
                    cursorY = EraserPlacement.eraserY(holdY, eraserOffsetY,
                            getEraserScreenDiameter(), getHeight());
                    beginInk(eraserPointer, cursorX, cursorY, event.getEventTime(), true);
                    invalidate();
                    return true;
                }
                if (canJoin && event.getPointerCount() == 2 && finger(event, second)
                        && !moved(event.getX(index), event.getY(index), holdX, holdY)) {
                    // 고속펜은 실측 선분을 이미 비트맵에 그렸을 수 있다.
                    // 2손가락으로 전환 시 미완성 잔선을 지우기 위해 확정 획만 다시 그린다.
                    // 2손가락 전환은 예외적 이벤트이므로 이때만 캐시 전체를 갱신한다.
                    if (highSpeedStroke && highSpeedMoved) refreshCanvas();
                    highSpeedStroke=false;
                    highSpeedMoved=false;
                    // 두 손가락 후보가 되면 첫 임시 점만 거둔다. 쓰던 획은 원래 포인터 ID로 끝까지 추적한다.
                    activePointer = -1;
                    resetShapeStroke();
                    canJoin = false;
                    pairX1 = event.getX(index); pairY1 = event.getY(index);
                    pairX2 = event.getX(second); pairY2 = event.getY(second);
                    pairId = event.getPointerId(index);
                    visualX1 = pairX1; visualY1 = pairY1;
                    visualX2 = pairX2; visualY2 = pairY2;
                    rememberPair(pairX1, pairY1, pairX2, pairY2);
                    arm(Hold.PAIR, 150); // 150ms 내 즉시 줌/팬 모드 준비
                    invalidate();
                } else {
                    canJoin = false;
                }
                return true;
            }
            boolean lifted = action == MotionEvent.ACTION_UP ||
                    (action == MotionEvent.ACTION_POINTER_UP && event.getActionIndex() == index);
            if (action != MotionEvent.ACTION_MOVE && !lifted) return true;
            if (lifted && smartJustCommitted) {
                // 원/곡선이 이미 확정된 뒤 UP에 포함된 위치 잡음으로 점이 생기지 않도록 방지.
                finishGesture();
                hold=Hold.RELEASE;
                invalidate();
                return true;
            }
            for (int i = 0; i < event.getHistorySize(); i++)
                feed(event.getHistoricalX(index, i), event.getHistoricalY(index, i), event.getHistoricalEventTime(i));
            feed(event.getX(index), event.getY(index), event.getEventTime());
            if (lifted) {
                finishGesture();
                hold = Hold.RELEASE;
            }
            invalidate();
            return true;
        }

        private void beginInk(int id, float screenX, float screenY, long time, boolean erase) {
            resetShapeStroke();
            smartJustCommitted=false;
            smartHasFlushedInk=false;
            activePointer = id;
            erasing = erase;
            highlighting = currentTool == ToolMode.HIGHLIGHTER && !erase;
            highSpeedStroke = !erase && currentTool==ToolMode.PEN && highSpeedPenEnabled;
            highSpeedMoved=false;
            // 고속펜에서는 멈춤 시 새 도형 계산을 실행하지 않아 비교 조건을 단순화한다.
            smartStroke=!highSpeedStroke && !erase && currentTool==ToolMode.PEN && smartPenEnabled;
            shapeStroke = !erase && (smartStroke || currentTool == ToolMode.SMOOTH
                    || currentTool == ToolMode.HIGHLIGHTER);
            strokePaint.set(erasing ? eraserPaint : highlighting ? highlighterPaint : drawPaint);
            // [v2.5.0] 지우개를 포함한 모든 도구의 선택 굵기는 화면 픽셀이다.
            // 내부 Path는 칠판 좌표이므로 매 획 시작 시 1/zoom으로 환산해야
            // 확대(0.5~4배) 상태에서도 '화면상의 지우개 지름'이 항상 동일하다.
            // 확정된 삭제 궤적 자체는 문서에 붙어 저장되므로 이후 줌에는 문서와 함께 변한다.
            strokePaint.setStrokeWidth(strokePaint.getStrokeWidth() / scaleFactor);
            lastX = lastMidX = (screenX - panX) / scaleFactor;
            lastY = lastMidY = (screenY - panY) / scaleFactor;
            if (shapeStroke) appendShapePoint(lastX,lastY);
            currentStrokePath.rewind();
            currentStrokePath.moveTo(lastX, lastY);
            // A tiny capped segment also represents a tap (decimal point).
            currentStrokePath.rLineTo(0.01f, 0);
            pendingInk.set(currentStrokePath);
            pendingSegments = 0;
            tipX = lastX; tipY = lastY; tipTime = time;
            priorDx = priorDy = leadX = leadY = 0;
            fastPredictor.start(lastX, lastY, time);
            erasedInGesture.clear();
            if (erasing && (eraserMode != EraserMode.STROKE || hold == Hold.ERASE)) {
                inkCanvas.drawPath(currentStrokePath, strokePaint);
            }
        }

        // PAIR는 두 손가락 후보(150ms 이내 이동 시 즉시 NAVIGATE 전환),
        // ERASE는 넓게 시작한 접촉, RELEASE는 남은 접촉이 끝날 때까지 입력 무시.
        // 단일 손가락을 오래 눌렀다고 지우개로 바꾸지 않는다.
        private enum Hold { NONE, PAIR, ERASE, NAVIGATE, RELEASE }
        private Hold hold = Hold.NONE;
        private boolean canJoin;
        private float holdX, holdY, cursorX, cursorY;
        // 지우기 시작할 때 한 번 결정된 오프셋. 접촉 크기 잡음 때문에 원이 튀지 않도록 획 동안 고정.
        private float eraserOffsetY;
        private int eraserPointer = -1, pairId;
        private float pairX1, pairY1, pairX2, pairY2, pairMidX, pairMidY, pairSpan;
        // 인식 원은 오직 표시만 담당한다. 필기용 비트맵/Path에는 기록하지 않는다.
        // 좌표는 화면 좌표이며, Canvas의 viewMatrix를 복원한 뒤 그린다.
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint crosshairOutline = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint crosshairInk = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint touchIndicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float visualX1, visualY1, visualX2, visualY2;
        private int handVisualCount = 0;
        private final Runnable activateHold = () -> {
            if (hold == Hold.PAIR) hold = Hold.NAVIGATE;
            invalidate();
        };

        private boolean finger(MotionEvent e, int i) {
            return e.getToolType(i) == MotionEvent.TOOL_TYPE_FINGER;
        }

        private boolean broad(MotionEvent e, int i) {
            // [EB-86 IR 센서 실측 최적화]
            // 펜촉/손가락 끝은 TouchMajor 3.2px, Size 0.00107 고정.
            // 손가락 옆면은 22~82px, 손바닥은 47~82px (중앙값 68.8px, Size 0.015~0.026).
            // 35px 이상 또는 size 0.012 이상 시 손바닥으로 즉시 판정.
            return e.getTouchMajor(i) >= 35.0f || e.getSize(i) >= 0.012f;
        }

        private boolean moved(float x, float y, float originX, float originY) {
            float dx = x - originX, dy = y - originY;
            return dx * dx + dy * dy > 16f;
        }

        private void arm(Hold kind, int delayMs) {
            removeCallbacks(activateHold);
            hold = kind;
            postDelayed(activateHold, delayMs);
        }

        private void disarm() {
            if (hold == Hold.PAIR) removeCallbacks(activateHold);
            hold = Hold.NONE;
        }

        private void finishGesture() {
            boolean navigated = hold == Hold.NAVIGATE;
            disarm();
            endStroke();
            eraserPointer = -1;
            eraserOffsetY = 0f;
            canJoin = false;
            if (navigated) settleViewport();
            invalidate();
        }

        private void feed(float x, float y, long time) {
            if (canJoin && moved(x, y, holdX, holdY)) canJoin = false;
            // 도구 버튼으로 선택한 ERASER도 실제 브러시와 동일 위치에 커서를 따라오게 한다.
            // 커서 값 갱신은 O(1)이며 기본 PEN의 Path 렌더링에는 영향을 주지 않는다.
            if (erasing) {
                cursorX = x;
                cursorY = EraserPlacement.eraserY(y, eraserOffsetY,
                        getEraserScreenDiameter(), getHeight());
                sample(cursorX, cursorY, time);
            } else {
                sample(x, y, time);
            }
        }

        private void rememberPair(float x1, float y1, float x2, float y2) {
            pairMidX = (x1 + x2) * 0.5f;
            pairMidY = (y1 + y2) * 0.5f;
            pairSpan = (float)Math.hypot(x2 - x1, y2 - y1);
        }

        private void trackPair(MotionEvent e) {
            int first = e.findPointerIndex(pairId);
            if (first < 0) { finishGesture(); hold = Hold.RELEASE; return; }
            float x1 = e.getX(first), y1 = e.getY(first);
            float x2 = e.getX(1 - first), y2 = e.getY(1 - first);
            visualX1 = x1; visualY1 = y1;
            visualX2 = x2; visualY2 = y2;
            float oldX = pairMidX, oldY = pairMidY, oldSpan = pairSpan;
            rememberPair(x1, y1, x2, y2);
            if (hold == Hold.PAIR) {
                if (Math.hypot(x1 - pairX1, y1 - pairY1) > 16 ||
                        Math.hypot(x2 - pairX2, y2 - pairY2) > 16) {
                    disarm();
                    hold = Hold.NAVIGATE; // 손가락 이동 감지 시 취소하지 않고 즉시 네비게이션으로 전환
                } else {
                    return;
                }
            }
            float oldZoom = scaleFactor;
            if (oldSpan >= 1 && pairSpan >= 1)
                scaleFactor = Math.max(0.5f, Math.min(4f, oldZoom * pairSpan / oldSpan));
            panX = pairMidX + (panX - oldX) * (scaleFactor / oldZoom);
            panY = pairMidY + (panY - oldY) * (scaleFactor / oldZoom);
            updateMatrices();
            invalidate();
        }

        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            if (!focused) { finishGesture(); handVisualCount = 0; }
        }

        @Override protected void onDetachedFromWindow() {
            finishGesture();
            removeCallbacks(expireTip);
            removeCallbacks(recognizeAfterPause);
            removeCallbacks(smartPauseTicker);
            smartTimerPending=false;
            tipRefreshPending = false;
            super.onDetachedFromWindow();
        }

        private void navigate(MotionEvent event, int action) {
            scaleDetector.onTouchEvent(event);
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                handVisualCount = 0;
                settleViewport();
                invalidate();
                return;
            }
            int skip = action == MotionEvent.ACTION_POINTER_UP ? event.getActionIndex() : -1;
            int count = event.getPointerCount() - (skip >= 0 ? 1 : 0);
            handVisualCount = count == 2 ? 2 : 0;
            if (count == 0) { invalidate(); return; }
            float x = 0, y = 0;
            int j = 0;
            for (int i = 0; i < event.getPointerCount(); i++) {
                if (i == skip) continue;
                float px = event.getX(i), py = event.getY(i);
                if (j == 0) { visualX1 = px; visualY1 = py; }
                else if (j == 1) { visualX2 = px; visualY2 = py; }
                j++;
                x += px;
                y += py;
            }
            x /= count;
            y /= count;
            if (action == MotionEvent.ACTION_MOVE) {
                panX += x - handX;
                panY += y - handY;
                updateMatrices();
            }
            handX = x;
            handY = y;
            invalidate(); // 한 손가락에서도 이전 두 점 표시를 즉시 지운다.
        }

        private void sample(float screenX, float screenY, long time) {
            if (activePointer == -1) return;
            float x = (screenX - panX) / scaleFactor;
            float y = (screenY - panY) / scaleFactor;
            float dx = x - lastX, dy = y - lastY;
            float distance = (float) Math.hypot(dx, dy) * scaleFactor;
            if (smartJustCommitted) {
                // 원/곡선 확정 후 손을 떼지 않고 움직이면 별도의 다음 획으로 시작.
                // 미세 센서 잡음(3px)은 새로운 획으로 취급하지 않는다.
                if (distance < 6f) return;
                int nextPointer=activePointer;
                float startScreenX=lastX*scaleFactor+panX;
                float startScreenY=lastY*scaleFactor+panY;
                beginInk(nextPointer,startScreenX,startScreenY,time,false);
                sample(screenX,screenY,time);
                return;
            }

            // 순서가 중요하다. 비정상적으로 먼 좌표는 tip 갱신 전에 걸러야 가짜 직선이 생기지 않는다.
            if (distance > Math.max(96f, Math.min(getWidth(), getHeight()) * 0.14f)) {
                if (hold == Hold.ERASE) { eraserPointer = -1; hold = Hold.RELEASE; }
                endStroke();
                return;
            }
            // [v2.20.0] 획 지우개 (STROKE 모드) 처리 - 스치면 닿은 획 전체를 즉시 삭제
            if (erasing && eraserMode == EraserMode.STROKE && hold != Hold.ERASE) {
                float eraserR = getEraserScreenDiameter() * 0.5f / scaleFactor;
                float boardCursorX = (cursorX - panX) / scaleFactor;
                float boardCursorY = (cursorY - panY) / scaleFactor;
                boolean hitAny = false;
                for (int i = currentStrokes.size() - 1; i >= 0; i--) {
                    Stroke s = currentStrokes.get(i);
                    if (s.isEraser) continue;
                    if (EraserCollision.checkHit(s.path, s.width, s.bounds, boardCursorX, boardCursorY, eraserR)) {
                        erasedInGesture.add(s);
                        currentStrokes.remove(i);
                        hitAny = true;
                    }
                }
                if (hitAny) {
                    refreshCanvas();
                }
                lastX = lastMidX = x;
                lastY = lastMidY = y;
                return;
            }
            if (smartStroke && straightLocked) {
                // 좌표는 O(1)만 갱신: 위치 이동 시 펜 입력과 비트맵 캐시를 다시 그리지 않는다.
                if (distance < 0.8f) return;
                smartLineMoveX=x-smartLinePauseX;
                smartLineMoveY=y-smartLinePauseY;
                rebuildRecognizedPath();
                lastX=lastMidX=x; lastY=lastMidY=y;
                invalidate();
                return;
            }
            if (highSpeedStroke) {
                // [v2.20.0 초저지연 고속펜] HWUI 직접 렌더링 + FastInkPredictor + 24구간 동기화
                if (distance < 0.8f) return;
                currentStrokePath.lineTo(x, y);
                pendingInk.lineTo(x, y);
                fastPredictor.update(x, y, time, scaleFactor, strokePaint.getStrokeWidth());
                tipX = x; tipY = y; tipTime = time;
                lastX = lastMidX = x;
                lastY = lastMidY = y;
                highSpeedMoved = true;
                if (++pendingSegments >= 24) {
                    inkCanvas.drawPath(pendingInk, strokePaint);
                    pendingInk.rewind();
                    pendingInk.moveTo(x, y);
                    pendingSegments = 0;
                }
                return;
            }
            // 미세 이동도 펜 끝에는 즉시 반영한다. 아래 거리 임계값과 보정 계수는 곡선 몸통에만 적용한다.
            if (livePen()) {
                fastPredictor.update(x, y, time, scaleFactor, strokePaint.getStrokeWidth());
                updateTip(x, y, time);
            }
            if (distance < 0.8f) return;
            if (shapeStroke) {
                appendShapePoint(x,y);
                if (straightLocked || detectedShape != null) {
                    // 직선 확정 후에는 스플라인을 다시 계산하지 않고 끝점만 O(1) 변경.
                    // 원/직사각형은 정지 시 인식한 형상을 놓을 때까지 유지.
                    lastX=x; lastY=y; lastMidX=x; lastMidY=y;
                    invalidate();
                    return;
                }
            }
            float gain = .72f;
            if (shapeStroke && !smartStroke) {
                switch (getCorrectionLevel(currentTool)) {
                    case 1: gain = .86f; break;
                    case 2: gain = .73f; break;
                    case 3: gain = .58f; break;
                    case 4: gain = .44f; break;
                    // 강한 보정은 '획 완료 시'에 처리하므로 이동 중 좌표 지연은 억제한다.
                    default: gain = .56f; break;
                }
            }
            if (distance > 10f) gain = 1f;
            x = lastX + dx * gain;
            y = lastY + dy * gain;
            float midX = (lastX + x) * 0.5f, midY = (lastY + y) * 0.5f;
            currentStrokePath.quadTo(lastX, lastY, midX, midY);
            if (erasing) {
                segmentPath.rewind();
                segmentPath.moveTo(lastMidX, lastMidY);
                segmentPath.quadTo(lastX, lastY, midX, midY);
                inkCanvas.drawPath(segmentPath, strokePaint);
            }
            if (livePen()) {
                pendingInk.quadTo(lastX, lastY, midX, midY);
                // 64구간마다 확정된 몸통을 한 번 합친다. 긴 획에서도 다음 프레임은 남은 꼬리만 복사한다.
                if (++pendingSegments >= 64) {
                    canJoin = false;
                    inkCanvas.drawPath(pendingInk, strokePaint);
                    if (smartStroke) smartHasFlushedInk=true;
                    pendingInk.rewind();
                    pendingInk.moveTo(midX, midY);
                    pendingSegments = 0;
                }
            }
            lastMidX = midX;
            lastMidY = midY;
            lastX = x;
            lastY = y;
        }

        private void endStroke() {
            if (activePointer == -1) { resetShapeStroke(); smartJustCommitted=false; return; }
            removeCallbacks(recognizeAfterPause);
            removeCallbacks(smartPauseTicker);
            smartTimerPending=false;
            if (smartJustCommitted) {
                // 멈춤 시 이미 히스토리에 확정된 원/곡선을 UP에서 두 번 기록하지 않는다.
                activePointer=-1;
                smartJustCommitted=false;
                resetShapeStroke();
                invalidate();
                return;
            }
            // [v2.20.0] 획 지우개 히스토리 저장
            if (erasing && eraserMode == EraserMode.STROKE && hold != Hold.ERASE) {
                if (!erasedInGesture.isEmpty()) {
                    editHistory.recordRemove(new ArrayList<>(erasedInGesture));
                    erasedInGesture.clear();
                }
                activePointer = -1;
                resetShapeStroke();
                smartJustCommitted = false;
                invalidate();
                return;
            }
            if (highSpeedStroke) {
                if (!highSpeedMoved) {
                    currentStrokePath.rLineTo(0.01f, 0);
                    inkCanvas.drawPoint(lastX, lastY, strokePaint);
                } else if (pendingSegments > 0) {
                    inkCanvas.drawPath(pendingInk, strokePaint);
                    pendingInk.rewind();
                    pendingSegments = 0;
                }
                Stroke completed = new Stroke(currentStrokePath, strokePaint.getColor(),
                        strokePaint.getStrokeWidth(), false, false);
                currentStrokes.add(completed);
                editHistory.recordAdd(completed);
                activePointer = -1;
                highSpeedStroke = false;
                highSpeedMoved = false;
                resetShapeStroke();
                smartJustCommitted = false;
                invalidate();
                return;
            }
            // 기존 보정펜/형광펜만 UP에서도 닫힌 도형 인식을 허용한다.
            // 스마트 빠른펜은 멈추지 않고 뗀 경우 원래 빠른펜 획 그대로 저장한다.
            if (shapeStroke && !smartStroke && !straightLocked && detectedShape == null)
                detectedShape = InkShapeRecognizer.detectClosed(shapePoints,shapeCount,scaleFactor);
            if (shapeStroke && (straightLocked || detectedShape != null)) rebuildRecognizedPath();

            // [필기감 보호] 빠른펜의 예측/캐시/구간 확정 로직은 기존과 완전히 동일.
            float endX = livePen() ? tipX : lastX;
            float endY = livePen() ? tipY : lastY;
            currentStrokePath.lineTo(endX, endY);
            Path result = currentStrokePath;
            if (shapeStroke && (!smartStroke || straightLocked || detectedShape != null)) {
                result = (straightLocked || detectedShape != null)
                        ? recognizedPath : correctedSpline();
                inkCanvas.drawPath(result,strokePaint);
            } else if (erasing) {
                inkCanvas.drawLine(lastMidX, lastMidY, lastX, lastY, strokePaint);
            } else if (livePen()) {
                pendingInk.lineTo(endX, endY);
                inkCanvas.drawPath(pendingInk, strokePaint);
            } else {
                inkCanvas.drawPath(currentStrokePath, strokePaint);
            }
            Stroke completed = new Stroke(result, strokePaint.getColor(),
                    strokePaint.getStrokeWidth(), erasing, highlighting);
            currentStrokes.add(completed);
            editHistory.recordAdd(completed);
            activePointer = -1;
            resetShapeStroke();
            smartJustCommitted=false;
            invalidate();
        }

        // 예측 끝점을 지우는 예약은 최대 하나만 둔다. 실행 시 최신 입력 시각을 확인해 남은 시간만 다시 예약한다.
        private boolean tipRefreshPending;
        private final Runnable expireTip = new Runnable() {
            @Override public void run() {
                if (activePointer >= 0 && livePen() && !smartJustCommitted && !straightLocked
                        && (leadX != 0 || leadY != 0)) {
                    long remaining = 32 - (android.os.SystemClock.uptimeMillis() - tipTime);
                    if (remaining > 0) { postDelayed(this, remaining); return; }
                    invalidate();
                }
                tipRefreshPending = false;
            }
        };

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            /** [필기감 최우선] 60fps 유지를 위해 미리 그려진 비트맵만 출력함 */
            canvas.save();
            canvas.concat(viewMatrix);
            drawPaper(canvas);
            if (focus.isActive()) focus.draw(canvas, scaleFactor);
            drawInkCache(canvas);
            if (activePointer != -1 && !erasing && !smartJustCommitted) {
                if (highSpeedStroke) {
                    preview.set(pendingInk);
                    preview.lineTo(tipX, tipY);
                    if (fastPredictor.hasLead() && android.os.SystemClock.uptimeMillis() - tipTime < 35) {
                        float px = tipX + fastPredictor.getLeadX();
                        float py = tipY + fastPredictor.getLeadY();
                        preview.quadTo(tipX, tipY, px, py);
                    }
                    canvas.drawPath(preview, strokePaint);
                } else if (shapeStroke && (straightLocked || detectedShape != null)) {
                    preview.set(recognizedPath);
                    canvas.drawPath(preview, strokePaint);
                } else if (livePen()) {
                    // 보정된 몸통 뒤에 최신 실측점을 바로 잇는다. 예측은 이 임시 Path에만 덧그린다.
                    // 입력이 멎으면 예약된 갱신에서 예측 부분이 사라지고 실측점만 남는다.
                    preview.set(pendingInk);
                    preview.lineTo(tipX, tipY);
                    if (fastPredictor.hasLead() && android.os.SystemClock.uptimeMillis() - tipTime < 35) {
                        float px = tipX + fastPredictor.getLeadX();
                        float py = tipY + fastPredictor.getLeadY();
                        preview.quadTo(tipX, tipY, px, py);
                        if (!tipRefreshPending) {
                            tipRefreshPending = true;
                            postDelayed(expireTip, 32);
                        }
                    } else if ((leadX != 0 || leadY != 0)
                            && android.os.SystemClock.uptimeMillis() - tipTime < 32) {
                        preview.lineTo(tipX + leadX, tipY + leadY);
                        if (!tipRefreshPending) {
                            tipRefreshPending = true;
                            postDelayed(expireTip, 32);
                        }
                    }
                    canvas.drawPath(preview, strokePaint);
                } else {
                    preview.set(currentStrokePath);
                    preview.lineTo(lastX, lastY);
                    canvas.drawPath(preview, strokePaint);
                }
            }
            // 지우개 커서와 십자선은 화면 좌표에서 렌더링해야 줌과 무관한 크기다.
            // 실제 지워진 획은 별도의 CLEAR Path에만 들어간다. (화면 오버레이 저장 금지)
            if (!focus.isActive()) focus.draw(canvas, scaleFactor);
            canvas.restore();
            if (activePointer >= 0 && erasing) drawEraserIndicator(canvas);

            // 화면 좌표 기준 고정된 반경(16px). 확대/축소에서도 접촉 중심을 정확히 보여 준다.
            // PEN 모드에서 손가락 두 개가 인정된 경우와 HAND 모드에서 두 접촉이 있는 경우에만 표시.
            if (hold == Hold.PAIR || hold == Hold.NAVIGATE ||
                    (currentTool == ToolMode.HAND && handVisualCount == 2)) {
                drawTouchIndicator(canvas, visualX1, visualY1);
                drawTouchIndicator(canvas, visualX2, visualY2);
            }
        }

        /** 지우개 실제 지름은 확대/축소 전과 동일. 손을 가리는 중앙부는 비워 둔다. */
        private void drawEraserIndicator(Canvas canvas) {
            float x=cursorX, y=cursorY;
            float radius=getEraserScreenDiameter()*.5f;
            ring.setStyle(Paint.Style.STROKE);
            if (eraserMode == EraserMode.STROKE && hold != Hold.ERASE) {
                // 획 지우개(스침 삭제): 강조 타깃 링
                ring.setColor(0xFF0284C7);
                ring.setStrokeWidth(5f);
                canvas.drawCircle(x,y,radius,ring);
                ring.setStyle(Paint.Style.FILL);
                ring.setColor(0x280284C7);
                canvas.drawCircle(x,y,radius,ring);
                ring.setStyle(Paint.Style.STROKE);
            } else {
                ring.setColor(0xFF102334);
                ring.setStrokeWidth(4f);
                canvas.drawCircle(x,y,radius,ring);
                ring.setColor(0xFFE2F7FF);
                ring.setStrokeWidth(2f);
                canvas.drawCircle(x,y,radius,ring);
            }
            if (!eraserCrosshairEnabled) return;

            float side=Math.min(getWidth(),getHeight());
            float inner=Math.max(radius+8f,side*.061f);
            float base = eraserCrosshairLength == 1 ? .11f
                    : eraserCrosshairLength == 2 ? .14f : .18f;
            float outer=Math.max(side*base,inner+side*.06f);
            drawCrosshairArms(canvas,x,y,inner,outer,crosshairOutline);
            drawCrosshairArms(canvas,x,y,inner,outer,crosshairInk);
        }

        private void drawCrosshairArms(Canvas canvas,float x,float y,float inner,float outer,Paint paint) {
            canvas.drawLine(x-outer,y,x-inner,y,paint);
            canvas.drawLine(x+inner,y,x+outer,y,paint);
            canvas.drawLine(x,y-outer,x,y-inner,paint);
            canvas.drawLine(x,y+inner,x,y+outer,paint);
        }

        private void drawTouchIndicator(Canvas canvas, float x, float y) {
            touchIndicatorPaint.setStyle(Paint.Style.FILL);
            touchIndicatorPaint.setColor(0x447DD3FC);
            canvas.drawCircle(x, y, 16f, touchIndicatorPaint);
            touchIndicatorPaint.setStyle(Paint.Style.STROKE);
            touchIndicatorPaint.setStrokeWidth(2.5f);
            touchIndicatorPaint.setColor(0xFF0284C7);
            canvas.drawCircle(x, y, 16f, touchIndicatorPaint);
            touchIndicatorPaint.setStyle(Paint.Style.FILL);
            touchIndicatorPaint.setColor(Color.WHITE);
            canvas.drawCircle(x, y, 3f, touchIndicatorPaint);
        }

        private void drawPaper(Canvas canvas) {
            if (showGrid) drawGrid(canvas);
            if (pdfBitmap != null) canvas.drawBitmap(pdfBitmap, null, pdfRect, null);
            if (detailBitmap != null) canvas.drawBitmap(detailBitmap, null, detailRect, bitmapPaint);
            // PDF/배경만 가린다. 이후 onDraw의 잉크는 마스크 위에 그려지므로 새 필기를 가리지 않는다.
            for (LassoFocus.Mask mask : retainedPageMasks) mask.draw(canvas);
        }

        private void drawInkCache(Canvas canvas) {
            if (inkBitmap != null) {
                canvas.save();
                canvas.concat(inkToBoard);
                canvas.drawBitmap(inkBitmap, 0, 0, bitmapPaint);
                canvas.restore();
            }
        }

        private void drawGrid(Canvas canvas) {
            float step = 80f;
            for (float i = 0; i < getWidth(); i += step) canvas.drawLine(i, 0, i, getHeight(), gridPaint);
            for (float i = 0; i < getHeight(); i += step) canvas.drawLine(0, i, getWidth(), i, gridPaint);
        }
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/OtaManualUpdater.java` (429 lines)

```java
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
```

## `src/kr/hs/gnflhs/whiteboard/PdfBrowserDialog.java` (443 lines)

```java
package kr.hs.gnflhs.whiteboard;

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
        icon.setImageResource(R.drawable.ic_pdf);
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
                icon.setImageResource(R.drawable.ic_pdf);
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

## `src/kr/hs/gnflhs/whiteboard/PdfCacheManager.java` (685 lines)

```java
package kr.hs.gnflhs.whiteboard;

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

## `src/kr/hs/gnflhs/whiteboard/PdfLinkQrManager.java` (679 lines)

```java
package kr.hs.gnflhs.whiteboard;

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

        mBusy = true;
        mWorkerHandler.post(new Runnable() {
            @Override
            public void run() {
                String foundUrl = null;
                boolean isQr = false;
                try {
                    if (hit.pdfRef != null) {
                        // 1. PDF 내장 하이퍼링크(/URI) 우선 검사
                        foundUrl = findPdfHyperlinkAt(activity, hit.pdfRef, u, v);
                        if (foundUrl != null) {
                            Log.i(TAG, "Matched PDF embedded hyperlink: " + foundUrl);
                        } else {
                            // 2. 원본 PDF 4K 벡터 크롭 후 QR코드 디코딩
                            foundUrl = decodeQrFromPdfSource(activity, hit.pdfRef, u, v);
                            if (foundUrl != null) {
                                isQr = true;
                                Log.i(TAG, "Decoded QR from PDF page " + (hit.pdfRef.pageIndex + 1) + ": " + foundUrl);
                            }
                        }
                    }

                    // 3. PDF가 아니거나(예: 올가미 스크랩 이미지) PDF 크롭 실패 시 이미지 파일 자체에서 QR 디코딩
                    if (foundUrl == null && hit.imagePath != null && !hit.imagePath.isEmpty()) {
                        foundUrl = decodeQrFromImageFile(hit.imagePath, u, v);
                        if (foundUrl != null) {
                            isQr = true;
                            Log.i(TAG, "Decoded QR from ImageShape: " + foundUrl);
                        }
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "handleSelectTap error", t);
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
                            ToolbarFitHelper.showTopToast(activity, "링크를 열 수 없습니다: " + t.getMessage(), true);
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
                                ToolbarFitHelper.showTopToast(activity, "클립보드에 복사되었습니다.");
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

## `src/kr/hs/gnflhs/whiteboard/PdfPicker.java` (1327 lines)

```java
package kr.hs.gnflhs.whiteboard;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.*;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * GNFL NOTE V1.2 - PDF 다중 페이지 선택 팝업 및 페이지별 도형 레이어 삽입 컴포넌트
 * 
 * - 내부 저장소 PDF: 즉시 페이지 선택 팝업 표시
 * - USB 메모리 PDF (EACCES 권한 제한 시): 안드로이드 공식 SAF 문서 선택기(ACTION_OPEN_DOCUMENT)를
 *   자동으로 열어 정식 읽기 권한(ParcelFileDescriptor)을 받아 대용량 PDF도 0초 만에 즉시 오픈!
 * - 좌측 작은 페이지 번호 아이콘 그리드(복수 선택) + 우측 고화질 미리보기
 * - 확인 시 선택된 페이지들을 순정 도형 레이어(presenter.V0)에 페이지별로 순서대로 배치
 */
public class PdfPicker {
    private static final String TAG = "PdfPicker";
    private static final int REQUEST_CODE_SAF_PDF = 0x50DF;

    // 현재 불러온 PDF 정보 (툴바 '목록' 버튼에서 즉시 페이지 선택창을 다시 열기 위해 유지)
    private static Uri sActivePdfUri = null;
    private static String sActivePdfPath = null;
    private static String sActivePdfName = null;
    private static final Set<Integer> sInsertedPages = new HashSet<Integer>();

    // PDF 렌더링 해상도 프리셋: 0 = FHD(빠름), 1 = QHD(기본), 2 = 4K(초고화질)
    private static int sSelectedResPreset = 1;

    // 칠판에 삽입된 PDF 이미지 파일명 -> 원본 PDF 벡터 소스 매핑 (올가미 4K 네이티브 벡터 재렌더링용)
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

    private static final Map<String, PdfSourceRef> sInsertedPdfSources = new HashMap<String, PdfSourceRef>();

    public static void registerInsertedPdfImage(String imagePath, Uri uri, String filePath, int pageIndex) {
        if (imagePath == null || imagePath.isEmpty()) return;
        PdfSourceRef ref = new PdfSourceRef(uri, filePath, pageIndex);
        synchronized (sInsertedPdfSources) {
            sInsertedPdfSources.put(imagePath, ref);
            String baseName = new File(imagePath).getName();
            if (baseName != null && !baseName.isEmpty()) {
                sInsertedPdfSources.put(baseName, ref);
            }
        }
    }

    public static PdfSourceRef findPdfSourceForPath(String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) return null;
        synchronized (sInsertedPdfSources) {
            PdfSourceRef ref = sInsertedPdfSources.get(imagePath);
            if (ref != null) return ref;
            String baseName = new File(imagePath).getName();
            if (baseName != null) {
                ref = sInsertedPdfSources.get(baseName);
                if (ref != null) return ref;
            }
            // 부분 일치 fallback (EasiNote가 캐시 사본 경로로 바꾼 경우)
            for (Map.Entry<String, PdfSourceRef> entry : sInsertedPdfSources.entrySet()) {
                String k = entry.getKey();
                if (k != null && k.startsWith("gnfl_pdf_") && imagePath.contains(k)) {
                    return entry.getValue();
                }
            }
        }
        return null;
    }

    public static boolean hasActivePdf() {
        return sActivePdfUri != null || (sActivePdfPath != null && !sActivePdfPath.isEmpty());
    }

    private static void setActivePdf(Activity activity, Uri uri, String filePath, String displayName) {
        boolean same = false;
        if (uri != null && uri.equals(sActivePdfUri)) same = true;
        else if (filePath != null && filePath.equals(sActivePdfPath)) same = true;

        if (!same) {
            sInsertedPages.clear();
        }
        sActivePdfUri = uri;
        sActivePdfPath = filePath;
        sActivePdfName = (displayName != null && !displayName.isEmpty()) ? displayName : "PDF 문서";
        updatePdfListButton(activity);
    }

    /**
     * 하단 좌측 툴바의 '목록' 버튼(explore_edu_toolbar_list)을 제어합니다:
     * - PDF를 불러오기 전에는 숨김(GONE)
     * - PDF를 불러온 뒤에는 '메뉴' 버튼 바로 옆에 표시(VISIBLE)하고, 클릭 시 현재 PDF의 페이지 선택창을 즉시 엽니다.
     */
    public static void updatePdfListButton(final Activity activity) {
        if (activity == null) return;
        try {
            View listBtn = ToolbarFitHelper.findViewByIdName(activity, "explore_edu_toolbar_list");
            if (listBtn == null) return;

            boolean show = hasActivePdf();
            int targetVis = show ? View.VISIBLE : View.GONE;
            boolean changed = (listBtn.getVisibility() != targetVis);
            if (changed) {
                listBtn.setVisibility(targetVis);
                if (listBtn.getParent() instanceof View) {
                    ((View) listBtn.getParent()).requestLayout();
                }
            }
            if (show) {
                listBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        reopenActivePdfPicker(activity);
                    }
                });
            }
        } catch (Throwable t) {
            Log.w(TAG, "updatePdfListButton failed", t);
        }
    }

    public static void reopenActivePdfPicker(final Activity activity) {
        if (activity == null || !hasActivePdf()) return;
        if (sActivePdfUri != null) {
            showPagePickerFromUri(activity, sActivePdfUri, sActivePdfName, true);
        } else if (sActivePdfPath != null) {
            showPagePickerFromCachedFile(activity, new File(sActivePdfPath), sActivePdfName, true);
        }
    }

    /**
     * PlainWhiteboardActivity.onActivityResult 에서 첫 줄에 호출되는 후크 함수
     */
    public static void onActivityResult(final Activity activity, final int requestCode, final int resultCode, final Intent data) {
        try {
            // 1. SAF 공식 문서 선택기(ACTION_OPEN_DOCUMENT) 결과 처리 (USB 메모리 포함 100% 접근 가능!)
            if (requestCode == REQUEST_CODE_SAF_PDF) {
                if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
                    final Uri pdfUri = data.getData();
                    final String displayName = queryDisplayName(activity, pdfUri);
                    Log.i(TAG, "Opening SAF PDF URI: " + pdfUri + " (" + displayName + ")");
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            showPagePickerFromUri(activity, pdfUri, displayName);
                        }
                    });
                }
                return;
            }

            // 2. 순정 EasiFinder 결과 처리
            if (resultCode == Activity.RESULT_OK && data != null) {
                // 2-a. content:// URI가 직접 넘어온 경우
                Uri uri = data.getData();
                if (uri != null && "content".equalsIgnoreCase(uri.getScheme())) {
                    final String name = queryDisplayName(activity, uri);
                    if (name.toLowerCase().endsWith(".pdf") || uri.toString().toLowerCase().contains("pdf")) {
                        final Uri targetUri = uri;
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                showPagePickerFromUri(activity, targetUri, name);
                            }
                        });
                        return;
                    }
                }

                // 2-b. 파일 경로 문자열로 넘어온 경우
                File pdfFile = resolvePdfFile(data);
                if (pdfFile != null) {
                    if (pdfFile.exists() && pdfFile.canRead()) {
                        Log.i(TAG, "Opening readable PDF directly: " + pdfFile.getAbsolutePath());
                        final File targetFile = pdfFile;
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                showPagePickerFromFile(activity, targetFile);
                            }
                        });
                        return;
                    } else {
                        // USB 드라이브(/storage/sdf1 등) 권한 제한(EACCES) -> SAF 문서 선택기 자동 실행!
                        Log.w(TAG, "PDF path not directly readable (USB EACCES), launching SAF picker: " + pdfFile.getAbsolutePath());
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                launchSafPdfPicker(activity);
                            }
                        });
                        return;
                    }
                }
            }
        } catch (Throwable t) {
            Log.e(TAG, "Error in onActivityResult hook", t);
        }

        // Fallback: 순정 E0 호출 (이미지 등 비-PDF 파일)
        try {
            Method m = activity.getClass().getDeclaredMethod("E0", int.class, int.class, Intent.class);
            m.setAccessible(true);
            m.invoke(activity, requestCode, resultCode, data);
        } catch (Throwable t) {
            Log.e(TAG, "Error calling stock E0", t);
        }
    }

    /**
     * 안드로이드 공식 문서 선택기(com.android.documentsui)를 띄워 PDF 파일을 1번만 선택하도록 합니다.
     */
    public static void launchSafPdfPicker(Activity activity) {
        if (activity == null) return;
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/pdf");
            intent.setPackage("com.android.documentsui");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivityForResult(intent, REQUEST_CODE_SAF_PDF);
        } catch (Throwable t) {
            try {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/pdf");
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                activity.startActivityForResult(intent, REQUEST_CODE_SAF_PDF);
            } catch (Throwable t2) {
                Log.e(TAG, "Failed to launch SAF PDF picker", t2);
                ToolbarFitHelper.showTopToast(activity, "PDF 선택기를 열 수 없습니다: " + t2.getMessage(), true);
            }
        }
    }

    private static File resolvePdfFile(Intent data) {
        String[] extraKeys = new String[] { "path", "internalPath", "filePath", "file_path", "SELECT_RESULT", "data" };
        for (String key : extraKeys) {
            String p = data.getStringExtra(key);
            if (p != null && p.toLowerCase().endsWith(".pdf")) {
                return new File(p);
            }
        }
        try {
            Bundle extras = data.getExtras();
            if (extras != null) {
                for (String key : extras.keySet()) {
                    Object val = extras.get(key);
                    if (val instanceof String) {
                        String s = (String) val;
                        if (s.toLowerCase().endsWith(".pdf")) return new File(s);
                    } else if (val instanceof List) {
                        for (Object item : (List<?>) val) {
                            if (item instanceof String && ((String) item).toLowerCase().endsWith(".pdf")) {
                                return new File((String) item);
                            }
                        }
                    } else if (val instanceof String[]) {
                        for (String item : (String[]) val) {
                            if (item != null && item.toLowerCase().endsWith(".pdf")) return new File(item);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        Uri uri = data.getData();
        if (uri != null && "file".equalsIgnoreCase(uri.getScheme())) {
            String p = uri.getPath();
            if (p != null && p.toLowerCase().endsWith(".pdf")) return new File(p);
        }
        return null;
    }

    private static String queryDisplayName(Activity activity, Uri uri) {
        String name = "문서.pdf";
        Cursor cursor = null;
        try {
            cursor = activity.getContentResolver().query(uri, new String[] { OpenableColumns.DISPLAY_NAME }, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    String n = cursor.getString(idx);
                    if (n != null && !n.isEmpty()) name = n;
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (cursor != null) {
                try { cursor.close(); } catch (Throwable ignored) {}
            }
        }
        return name;
    }

    public static void showPagePickerFromFile(final Activity activity, final File pdfFile) {
        showPagePickerFromFile(activity, pdfFile, false);
    }

    public static void showPagePickerFromFile(final Activity activity, final File pdfFile, final boolean alwaysAddNewPage) {
        openPagePickerFromFile(activity, pdfFile, pdfFile != null ? pdfFile.getName() : "PDF 문서", alwaysAddNewPage, false);
    }

    public static void showPagePickerFromCachedFile(final Activity activity, final File pdfFile, final String displayName) {
        showPagePickerFromCachedFile(activity, pdfFile, displayName, false);
    }

    public static void showPagePickerFromCachedFile(final Activity activity, final File pdfFile, final String displayName, final boolean alwaysAddNewPage) {
        openPagePickerFromFile(activity, pdfFile, displayName, alwaysAddNewPage, true);
    }

    private static void openPagePickerFromFile(final Activity activity, final File pdfFile, final String displayName, final boolean alwaysAddNewPage, final boolean isFromCache) {
        try {
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY);
            String title = (displayName != null && !displayName.isEmpty()) ? displayName : pdfFile.getName();
            setActivePdf(activity, null, pdfFile.getAbsolutePath(), title);
            new PagePickerDialog(activity, pfd, title, null, pdfFile.getAbsolutePath(), alwaysAddNewPage, isFromCache).show();
        } catch (Throwable t) {
            Log.e(TAG, "Failed to open PDF file, trying SAF", t);
            launchSafPdfPicker(activity);
        }
    }

    public static void showPagePickerFromUri(final Activity activity, final Uri pdfUri, final String displayName) {
        showPagePickerFromUri(activity, pdfUri, displayName, false);
    }

    public static void showPagePickerFromUri(final Activity activity, final Uri pdfUri, final String displayName, final boolean alwaysAddNewPage) {
        try {
            ParcelFileDescriptor pfd = activity.getContentResolver().openFileDescriptor(pdfUri, "r");
            if (pfd == null) {
                ToolbarFitHelper.showTopToast(activity, "PDF 파일을 열 수 없습니다.", true);
                return;
            }
            setActivePdf(activity, pdfUri, null, displayName);
            new PagePickerDialog(activity, pfd, displayName, pdfUri, null, alwaysAddNewPage, false).show();
        } catch (Throwable t) {
            Log.e(TAG, "Failed to open PDF from URI", t);
            ToolbarFitHelper.showTopToast(activity, "PDF 열기 실패: " + t.getMessage(), true);
        }
    }

    private static int dp(Context ctx, int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.getResources().getDisplayMetrics());
    }

    private static GradientDrawable createCardBg(int color, int radiusDp, Context ctx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(dp(ctx, radiusDp));
        return gd;
    }

    private static GradientDrawable createStrokeBg(int color, int strokeColor, int strokeDp, int radiusDp, Context ctx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        gd.setStroke(dp(ctx, strokeDp), strokeColor);
        gd.setCornerRadius(dp(ctx, radiusDp));
        return gd;
    }

    private static View findAddPageButton(Activity activity) {
        if (activity == null) return null;
        try {
            int resId = activity.getResources().getIdentifier("explore_edu_toolbar_add_page", "id", "com.seewo.easinote");
            if (resId == 0) {
                resId = activity.getResources().getIdentifier("explore_edu_toolbar_add_page", "id", activity.getPackageName());
            }
            if (resId != 0) {
                View v = activity.findViewById(resId);
                if (v != null) return v;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    /**
     * PDF 다중 페이지 선택 팝업 다이얼로그 구현체
     */
    private static final class PagePickerDialog {
        private final Activity activity;
        private final String displayName;
        private final Uri sourceUri;
        private final String sourceFilePath;
        private final boolean alwaysAddNewPage;
        private final boolean isFromCache;
        private final Dialog dialog;
        private ParcelFileDescriptor pfd;
        private PdfRenderer renderer;
        private final int totalPages;

        private int previewIndex = 0;
        private boolean multiSelectMode = false;
        private final Set<Integer> checkedPages = new HashSet<Integer>();
        private boolean isInserting = false;

        private HandlerThread renderThread;
        private Handler renderHandler;
        private final Handler uiHandler = new Handler(Looper.getMainLooper());

        private GridView gridView;
        private BaseAdapter gridAdapter;
        private ImageView previewImageView;
        private ProgressBar progressBar;
        private TextView totalCountText;
        private TextView modeHintText;
        private TextView indicatorText;
        private Button btnPrev;
        private Button btnNext;
        private Button btnConfirm;
        private Button btnResFhd;
        private Button btnResQhd;
        private Button btnRes4k;
        private CheckBox cbSaveToCache;

        public PagePickerDialog(Activity activity, ParcelFileDescriptor pfd, String displayName, Uri sourceUri, String sourceFilePath, boolean alwaysAddNewPage, boolean isFromCache) throws Exception {
            this.activity = activity;
            this.pfd = pfd;
            this.displayName = (displayName != null) ? displayName : "PDF 문서";
            this.sourceUri = sourceUri;
            this.sourceFilePath = sourceFilePath;
            this.alwaysAddNewPage = alwaysAddNewPage;
            this.isFromCache = isFromCache;
            this.renderer = new PdfRenderer(pfd);
            this.totalPages = renderer.getPageCount();

            if (totalPages > 0) {
                // 이 PDF에서 마지막으로 열었던 페이지 위치 복원
                int savedPage = PdfCacheManager.getLastPageIndex(activity, this.displayName, this.sourceFilePath);
                if (savedPage < 0) savedPage = 0;
                if (savedPage >= totalPages) savedPage = totalPages - 1;
                previewIndex = savedPage;
                checkedPages.add(savedPage);
            }

            this.renderThread = new HandlerThread("PdfRenderWorker");
            this.renderThread.start();
            this.renderHandler = new Handler(renderThread.getLooper());

            this.dialog = new Dialog(activity);
            this.dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            this.dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface d) {
                    if (!isInserting) {
                        cleanup();
                    }
                }
            });

            setupUI();
        }

        private void setupUI() {
            DisplayMetrics dm = activity.getResources().getDisplayMetrics();
            int dialogWidth = Math.min((int)(dm.widthPixels * 0.86f), dp(activity, 1020));
            int dialogHeight = Math.min((int)(dm.heightPixels * 0.86f), dp(activity, 700));

            LinearLayout root = new LinearLayout(activity);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackground(createCardBg(Color.parseColor("#F8FAFC"), 16, activity));
            root.setPadding(dp(activity, 20), dp(activity, 16), dp(activity, 20), dp(activity, 16));

            // 1. Header bar
            LinearLayout header = new LinearLayout(activity);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.setPadding(0, 0, 0, dp(activity, 12));

            TextView title = new TextView(activity);
            title.setText("PDF 페이지 선택 - " + displayName);
            title.setTextColor(Color.parseColor("#0F172A"));
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            totalCountText = new TextView(activity);
            totalCountText.setTextColor(Color.parseColor("#2563EB"));
            totalCountText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            totalCountText.setTypeface(Typeface.DEFAULT_BOLD);
            header.addView(totalCountText);

            root.addView(header);

            // 2. Center Content
            LinearLayout contentLayout = new LinearLayout(activity);
            contentLayout.setOrientation(LinearLayout.HORIZONTAL);
            root.addView(contentLayout, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            // Left Pane (Small Page Icon Grid)
            LinearLayout leftPane = new LinearLayout(activity);
            leftPane.setOrientation(LinearLayout.VERTICAL);
            leftPane.setBackground(createStrokeBg(Color.parseColor("#FFFFFF"), Color.parseColor("#E2E8F0"), 1, 12, activity));
            leftPane.setPadding(dp(activity, 10), dp(activity, 10), dp(activity, 10), dp(activity, 10));
            LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(dp(activity, 310), ViewGroup.LayoutParams.MATCH_PARENT);
            leftLp.setMargins(0, 0, dp(activity, 16), 0);
            contentLayout.addView(leftPane, leftLp);

            LinearLayout leftTopBar = new LinearLayout(activity);
            leftTopBar.setOrientation(LinearLayout.HORIZONTAL);
            leftTopBar.setGravity(Gravity.CENTER_VERTICAL);
            leftTopBar.setPadding(0, 0, 0, dp(activity, 8));

            TextView leftLabel = new TextView(activity);
            leftLabel.setText("페이지 선택");
            leftLabel.setTextColor(Color.parseColor("#334155"));
            leftLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            leftLabel.setTypeface(Typeface.DEFAULT_BOLD);
            leftTopBar.addView(leftLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Button btnAll = new Button(activity);
            btnAll.setText("전체");
            btnAll.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            btnAll.setTextColor(Color.parseColor("#2563EB"));
            btnAll.setPadding(0, 0, 0, 0);
            btnAll.setBackground(createStrokeBg(Color.parseColor("#EFF6FF"), Color.parseColor("#93C5FD"), 1, 6, activity));
            btnAll.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    multiSelectMode = true;
                    for (int i = 0; i < totalPages; i++) checkedPages.add(i);
                    refreshSelectionUI();
                }
            });
            LinearLayout.LayoutParams allLp = new LinearLayout.LayoutParams(dp(activity, 54), dp(activity, 30));
            allLp.setMargins(0, 0, dp(activity, 6), 0);
            leftTopBar.addView(btnAll, allLp);

            Button btnNone = new Button(activity);
            btnNone.setText("해제");
            btnNone.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            btnNone.setTextColor(Color.parseColor("#475569"));
            btnNone.setPadding(0, 0, 0, 0);
            btnNone.setBackground(createStrokeBg(Color.parseColor("#F8FAFC"), Color.parseColor("#CBD5E1"), 1, 6, activity));
            btnNone.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    multiSelectMode = false;
                    checkedPages.clear();
                    refreshSelectionUI();
                }
            });
            leftTopBar.addView(btnNone, new LinearLayout.LayoutParams(dp(activity, 54), dp(activity, 30)));
            leftPane.addView(leftTopBar);

            // 단일 선택 / 다중 선택(1초 길게 누름) 모드 안내 배지
            modeHintText = new TextView(activity);
            modeHintText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            modeHintText.setGravity(Gravity.CENTER);
            modeHintText.setPadding(dp(activity, 8), dp(activity, 5), dp(activity, 8), dp(activity, 5));
            modeHintText.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (multiSelectMode) {
                        multiSelectMode = false;
                        checkedPages.clear();
                        checkedPages.add(previewIndex);
                        refreshSelectionUI();
                        ToolbarFitHelper.showTopToast(activity, "단일 선택 모드로 전환되었습니다.");
                    }
                }
            });
            LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hintLp.setMargins(0, 0, 0, dp(activity, 8));
            leftPane.addView(modeHintText, hintLp);

            gridView = new GridView(activity);
            gridView.setNumColumns(4);
            gridView.setHorizontalSpacing(dp(activity, 8));
            gridView.setVerticalSpacing(dp(activity, 8));
            gridView.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
            gridView.setGravity(Gravity.CENTER);

            gridAdapter = new BaseAdapter() {
                @Override
                public int getCount() {
                    return totalPages;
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
                    TextView tv;
                    if (convertView instanceof TextView) {
                        tv = (TextView) convertView;
                    } else {
                        tv = new TextView(activity);
                        tv.setLayoutParams(new AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 48)));
                        tv.setGravity(Gravity.CENTER);
                        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                        tv.setTypeface(Typeface.DEFAULT_BOLD);
                    }

                    boolean isChecked = checkedPages.contains(position);
                    boolean isPreviewing = (position == previewIndex);
                    boolean isInserted = sInsertedPages.contains(position);

                    if (isChecked) {
                        tv.setText("✓ " + (position + 1));
                    } else if (isInserted) {
                        tv.setText((position + 1) + "•");
                    } else {
                        tv.setText(String.valueOf(position + 1));
                    }

                    if (isChecked && isPreviewing) {
                        tv.setBackground(createStrokeBg(Color.parseColor("#2563EB"), Color.parseColor("#1E3A8A"), 2, 8, activity));
                        tv.setTextColor(Color.WHITE);
                    } else if (isChecked) {
                        tv.setBackground(createCardBg(Color.parseColor("#3B82F6"), 8, activity));
                        tv.setTextColor(Color.WHITE);
                    } else if (isPreviewing) {
                        tv.setBackground(createStrokeBg(Color.parseColor("#EFF6FF"), Color.parseColor("#2563EB"), 2, 8, activity));
                        tv.setTextColor(Color.parseColor("#1D4ED8"));
                    } else if (isInserted) {
                        tv.setBackground(createStrokeBg(Color.parseColor("#ECFDF5"), Color.parseColor("#10B981"), 1, 8, activity));
                        tv.setTextColor(Color.parseColor("#047857"));
                    } else {
                        tv.setBackground(createStrokeBg(Color.parseColor("#F1F5F9"), Color.parseColor("#CBD5E1"), 1, 8, activity));
                        tv.setTextColor(Color.parseColor("#334155"));
                    }

                    // 기본 단일 선택(탭) + 정확히 1초(1000ms) 길게 누름 시 다중 선택 모드 진입
                    tv.setOnTouchListener(new View.OnTouchListener() {
                        private float downX, downY;
                        private boolean longPressTriggered = false;
                        private boolean moved = false;
                        private final Runnable longPressTask = new Runnable() {
                            @Override
                            public void run() {
                                longPressTriggered = true;
                                multiSelectMode = true;
                                tv.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                                checkedPages.add(position);
                                selectPreviewPage(position);
                                ToolbarFitHelper.showTopToast(activity, "다중 선택 모드: 여러 페이지를 탭하여 선택하세요");
                            }
                        };

                        @Override
                        public boolean onTouch(View v, MotionEvent event) {
                            int act = event.getActionMasked();
                            if (act == MotionEvent.ACTION_DOWN) {
                                downX = event.getX();
                                downY = event.getY();
                                longPressTriggered = false;
                                moved = false;
                                uiHandler.removeCallbacks(longPressTask);
                                uiHandler.postDelayed(longPressTask, 1000);
                                return true;
                            } else if (act == MotionEvent.ACTION_MOVE) {
                                if (Math.hypot(event.getX() - downX, event.getY() - downY) > dp(activity, 12)) {
                                    moved = true;
                                    uiHandler.removeCallbacks(longPressTask);
                                }
                                return false;
                            } else if (act == MotionEvent.ACTION_UP) {
                                uiHandler.removeCallbacks(longPressTask);
                                if (!longPressTriggered && !moved) {
                                    if (multiSelectMode) {
                                        if (checkedPages.contains(position)) {
                                            checkedPages.remove(position);
                                        } else {
                                            checkedPages.add(position);
                                        }
                                    } else {
                                        checkedPages.clear();
                                        checkedPages.add(position);
                                    }
                                    selectPreviewPage(position);
                                }
                                return true;
                            } else if (act == MotionEvent.ACTION_CANCEL) {
                                uiHandler.removeCallbacks(longPressTask);
                                return false;
                            }
                            return false;
                        }
                    });
                    return tv;
                }
            };
            gridView.setAdapter(gridAdapter);

            leftPane.addView(gridView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            // Right Pane (High-Res Preview)
            LinearLayout rightPane = new LinearLayout(activity);
            rightPane.setOrientation(LinearLayout.VERTICAL);
            rightPane.setBackground(createStrokeBg(Color.parseColor("#FFFFFF"), Color.parseColor("#E2E8F0"), 1, 12, activity));
            rightPane.setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
            contentLayout.addView(rightPane, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

            LinearLayout previewBar = new LinearLayout(activity);
            previewBar.setOrientation(LinearLayout.HORIZONTAL);
            previewBar.setGravity(Gravity.CENTER_VERTICAL);
            previewBar.setPadding(0, 0, 0, dp(activity, 8));

            btnPrev = new Button(activity);
            btnPrev.setText("◀ 이전");
            btnPrev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            btnPrev.setTextColor(Color.parseColor("#1E293B"));
            btnPrev.setBackground(createStrokeBg(Color.parseColor("#F8FAFC"), Color.parseColor("#CBD5E1"), 1, 6, activity));
            btnPrev.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (previewIndex > 0) {
                        int target = previewIndex - 1;
                        if (!multiSelectMode) {
                            checkedPages.clear();
                            checkedPages.add(target);
                        }
                        selectPreviewPage(target);
                    }
                }
            });
            previewBar.addView(btnPrev, new LinearLayout.LayoutParams(dp(activity, 80), dp(activity, 38)));

            indicatorText = new TextView(activity);
            indicatorText.setGravity(Gravity.CENTER);
            indicatorText.setTextColor(Color.parseColor("#0F172A"));
            indicatorText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            indicatorText.setTypeface(Typeface.DEFAULT_BOLD);
            previewBar.addView(indicatorText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            btnNext = new Button(activity);
            btnNext.setText("다음 ▶");
            btnNext.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            btnNext.setTextColor(Color.parseColor("#1E293B"));
            btnNext.setBackground(createStrokeBg(Color.parseColor("#F8FAFC"), Color.parseColor("#CBD5E1"), 1, 6, activity));
            btnNext.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (previewIndex < totalPages - 1) {
                        int target = previewIndex + 1;
                        if (!multiSelectMode) {
                            checkedPages.clear();
                            checkedPages.add(target);
                        }
                        selectPreviewPage(target);
                    }
                }
            });
            previewBar.addView(btnNext, new LinearLayout.LayoutParams(dp(activity, 80), dp(activity, 38)));
            rightPane.addView(previewBar);

            FrameLayout previewFrame = new FrameLayout(activity);
            previewFrame.setBackground(createCardBg(Color.parseColor("#334155"), 8, activity));
            rightPane.addView(previewFrame, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            previewImageView = new ImageView(activity);
            previewImageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            previewFrame.addView(previewImageView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            ));

            progressBar = new ProgressBar(activity);
            previewFrame.addView(progressBar, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
            ));

            // 3. Bottom Action Bar (좌측: 해상도 선택 FHD / QHD / 4K, 우측: 취소 / 삽입)
            LinearLayout bottomBar = new LinearLayout(activity);
            bottomBar.setOrientation(LinearLayout.HORIZONTAL);
            bottomBar.setGravity(Gravity.CENTER_VERTICAL);
            bottomBar.setPadding(0, dp(activity, 14), 0, 0);

            LinearLayout resGroup = new LinearLayout(activity);
            resGroup.setOrientation(LinearLayout.HORIZONTAL);
            resGroup.setGravity(Gravity.CENTER_VERTICAL);

            TextView resLabel = new TextView(activity);
            resLabel.setText("화질:");
            resLabel.setTextColor(Color.parseColor("#334155"));
            resLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            resLabel.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams resLblLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            resLblLp.setMargins(0, 0, dp(activity, 8), 0);
            resGroup.addView(resLabel, resLblLp);

            btnResFhd = createResButton("FHD", 0);
            btnResQhd = createResButton("QHD", 1);
            btnRes4k  = createResButton("4K", 2);

            LinearLayout.LayoutParams resBtnLp = new LinearLayout.LayoutParams(dp(activity, 68), dp(activity, 38));
            resBtnLp.setMargins(0, 0, dp(activity, 6), 0);
            resGroup.addView(btnResFhd, resBtnLp);
            resGroup.addView(btnResQhd, resBtnLp);
            resGroup.addView(btnRes4k, new LinearLayout.LayoutParams(dp(activity, 68), dp(activity, 38)));

            // 새로 불러온 PDF인 경우에만 '캐시에 저장' 체크박스 표시 (기본값: 체크 해제 = 일회성 사용)
            if (!isFromCache) {
                cbSaveToCache = new CheckBox(activity);
                cbSaveToCache.setText("캐시에 저장");
                cbSaveToCache.setChecked(false);
                cbSaveToCache.setTextColor(Color.parseColor("#334155"));
                cbSaveToCache.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                cbSaveToCache.setTypeface(Typeface.DEFAULT_BOLD);
                LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 38));
                cbLp.setMargins(dp(activity, 18), 0, 0, 0);
                resGroup.addView(cbSaveToCache, cbLp);
            }

            bottomBar.addView(resGroup, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            updateResolutionButtonsUI();

            Button btnCancel = new Button(activity);
            btnCancel.setText("취소");
            btnCancel.setTextColor(Color.parseColor("#475569"));
            btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            btnCancel.setBackground(createStrokeBg(Color.parseColor("#FFFFFF"), Color.parseColor("#CBD5E1"), 1, 8, activity));
            btnCancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
            LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(dp(activity, 110), dp(activity, 46));
            cancelLp.setMargins(0, 0, dp(activity, 12), 0);
            bottomBar.addView(btnCancel, cancelLp);

            btnConfirm = new Button(activity);
            btnConfirm.setTextColor(Color.WHITE);
            btnConfirm.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            btnConfirm.setTypeface(Typeface.DEFAULT_BOLD);
            btnConfirm.setBackground(createCardBg(Color.parseColor("#2563EB"), 8, activity));
            btnConfirm.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmAndInsertSelectedPages();
                }
            });
            bottomBar.addView(btnConfirm, new LinearLayout.LayoutParams(dp(activity, 210), dp(activity, 46)));
            root.addView(bottomBar);

            dialog.setContentView(root);
            Window w = dialog.getWindow();
            if (w != null) {
                w.setLayout(dialogWidth, dialogHeight);
                w.setBackgroundDrawableResource(android.R.color.transparent);
            }

            selectPreviewPage(previewIndex);
            final int initScrollTarget = Math.max(0, previewIndex - 4);
            gridView.post(new Runnable() {
                @Override
                public void run() {
                    gridView.setSelection(initScrollTarget);
                }
            });
        }

        private Button createResButton(String text, final int preset) {
            Button b = new Button(activity);
            b.setText(text);
            b.setAllCaps(false);
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setPadding(0, 0, 0, 0);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sSelectedResPreset = preset;
                    updateResolutionButtonsUI();
                    if (preset == 2 && checkedPages.size() >= 6) {
                        ToolbarFitHelper.showTopToast(activity, "4K 화질은 다수 페이지 삽입 시 시간이 다소 걸릴 수 있습니다.");
                    }
                }
            });
            return b;
        }

        private void updateResolutionButtonsUI() {
            Button[] btns = new Button[] { btnResFhd, btnResQhd, btnRes4k };
            for (int i = 0; i < btns.length; i++) {
                if (btns[i] == null) continue;
                boolean active = (sSelectedResPreset == i);
                if (active) {
                    int activeColor = (i == 2) ? Color.parseColor("#0EA5E9") : Color.parseColor("#2563EB");
                    btns[i].setBackground(createCardBg(activeColor, 8, activity));
                    btns[i].setTextColor(Color.WHITE);
                } else {
                    btns[i].setBackground(createStrokeBg(Color.parseColor("#FFFFFF"), Color.parseColor("#CBD5E1"), 1, 8, activity));
                    btns[i].setTextColor(Color.parseColor("#475569"));
                }
            }
        }

        public void show() {
            if (dialog != null && !activity.isFinishing()) {
                dialog.show();
            }
        }

        private void refreshSelectionUI() {
            int cnt = checkedPages.size();
            totalCountText.setText("총 " + totalPages + "쪽 | 선택 " + cnt + "쪽");
            if (modeHintText != null) {
                if (multiSelectMode) {
                    modeHintText.setText("✓ 다중 선택 모드 (탭: 추가/해제 · 여기를 눌러 단일로)");
                    modeHintText.setTextColor(Color.WHITE);
                    modeHintText.setBackground(createCardBg(Color.parseColor("#2563EB"), 6, activity));
                } else {
                    modeHintText.setText("탭: 1쪽 선택  |  1초 길게 누름: 다중 선택");
                    modeHintText.setTextColor(Color.parseColor("#475569"));
                    modeHintText.setBackground(createCardBg(Color.parseColor("#F1F5F9"), 6, activity));
                }
            }
            String checkBadge = checkedPages.contains(previewIndex) ? " (선택됨 ✓)" : "";
            indicatorText.setText((previewIndex + 1) + " / " + totalPages + " 쪽" + checkBadge);
            btnConfirm.setText(cnt > 0 ? ("선택한 " + cnt + "쪽 페이지별 삽입") : "페이지를 선택하세요");
            btnConfirm.setEnabled(cnt > 0);
            btnConfirm.setAlpha(cnt > 0 ? 1f : 0.45f);
            gridAdapter.notifyDataSetChanged();
        }

        private void selectPreviewPage(int index) {
            if (index < 0 || index >= totalPages) return;
            this.previewIndex = index;
            PdfCacheManager.saveLastPageIndex(activity, displayName, sourceFilePath, index);

            btnPrev.setEnabled(previewIndex > 0);
            btnNext.setEnabled(previewIndex < totalPages - 1);
            btnPrev.setAlpha(previewIndex > 0 ? 1f : 0.4f);
            btnNext.setAlpha(previewIndex < totalPages - 1 ? 1f : 0.4f);

            refreshSelectionUI();
            gridView.smoothScrollToPosition(previewIndex);
            renderPreviewAsync(previewIndex);
        }

        private void renderPreviewAsync(final int page) {
            progressBar.setVisibility(View.VISIBLE);
            renderHandler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (renderer == null) return;
                        PdfRenderer.Page p = renderer.openPage(page);
                        int pw = p.getWidth();
                        int ph = p.getHeight();
                        float scale = Math.min(1200f / pw, 900f / ph);
                        int bw = Math.max(1, Math.round(pw * scale));
                        int bh = Math.max(1, Math.round(ph * scale));

                        final Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                        Canvas c = new Canvas(bmp);
                        c.drawColor(Color.WHITE);
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        p.close();

                        uiHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                progressBar.setVisibility(View.GONE);
                                if (previewIndex == page) {
                                    previewImageView.setImageBitmap(bmp);
                                } else {
                                    bmp.recycle();
                                }
                            }
                        });
                    } catch (Throwable t) {
                        Log.e(TAG, "Failed to render preview page " + page, t);
                        uiHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                progressBar.setVisibility(View.GONE);
                            }
                        });
                    }
                }
            });
        }

        private static final class RenderedPdfPage {
            final String pngPath;
            final String originPdfPath;
            final int pageIndex;
            final int pageWidth;
            final int pageHeight;
            final int dominantColor;

            RenderedPdfPage(String pngPath, String originPdfPath, int pageIndex, int pageWidth, int pageHeight, int dominantColor) {
                this.pngPath = pngPath;
                this.originPdfPath = originPdfPath;
                this.pageIndex = pageIndex;
                this.pageWidth = pageWidth;
                this.pageHeight = pageHeight;
                this.dominantColor = dominantColor;
            }
        }

        private String ensureLocalOriginPdf(File cacheDir, long stamp) {
            if (sourceFilePath != null) {
                File f = new File(sourceFilePath);
                if (f.exists() && f.canRead()) {
                    return sourceFilePath;
                }
            }
            if (sourceUri != null) {
                File localPdf = new File(cacheDir, "gnfl_pdf_origin_" + stamp + ".pdf");
                java.io.InputStream is = null;
                FileOutputStream fos = null;
                try {
                    is = activity.getContentResolver().openInputStream(sourceUri);
                    if (is != null) {
                        fos = new FileOutputStream(localPdf);
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = is.read(buf)) > 0) {
                            fos.write(buf, 0, n);
                        }
                        fos.flush();
                        return localPdf.getAbsolutePath();
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "Failed to copy origin PDF to cache", t);
                } finally {
                    try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
                    try { if (is != null) is.close(); } catch (Throwable ignored) {}
                }
            }
            return null;
        }

        private void confirmAndInsertSelectedPages() {
            if (checkedPages.isEmpty() || isInserting) return;
            isInserting = true;

            final List<Integer> sortedPages = new ArrayList<Integer>(checkedPages);
            Collections.sort(sortedPages);
            // 사용자가 '캐시에 저장'을 체크한 경우에만 내부 캐시에 보관 (체크 해제 시 일회성 사용)
            if (!isFromCache && cbSaveToCache != null && cbSaveToCache.isChecked()) {
                if (sourceUri != null) {
                    PdfCacheManager.cacheFromUriAsync(activity, sourceUri, displayName, null);
                } else if (sourceFilePath != null) {
                    PdfCacheManager.cacheFromFileAsync(activity, new File(sourceFilePath), displayName, null);
                }
            }
            // 마지막 삽입 페이지 위치를 이 PDF의 최근 페이지로 기억 (캐시에 있는 경우만 디스크 반영)
            PdfCacheManager.saveLastPageIndex(activity, displayName, sourceFilePath, sortedPages.get(sortedPages.size() - 1));

            ToolbarFitHelper.showTopToast(activity, "선택한 " + sortedPages.size() + "개 페이지를 배경으로 배치하는 중...");
            dialog.dismiss();

            renderHandler.post(new Runnable() {
                @Override
                public void run() {
                    final List<RenderedPdfPage> renderedList = new ArrayList<RenderedPdfPage>();
                    try {
                        File cacheDir = activity.getCacheDir();
                        long stamp = System.currentTimeMillis();

                        for (int idx = 0; idx < sortedPages.size(); idx++) {
                            int pageIdx = sortedPages.get(idx);
                            PdfRenderer.Page p = renderer.openPage(pageIdx);
                            int pw = p.getWidth();
                            int ph = p.getHeight();
                            // 사용자가 선택한 해상도 프리셋 적용 (0=FHD, 1=QHD, 2=4K)
                            float maxW, maxH;
                            int jpegQ;
                            long maxPixels;
                            if (sSelectedResPreset == 0) {
                                // FHD (빠름)
                                maxW = 1440f; maxH = 2040f; jpegQ = 90; maxPixels = 3_200_000L;
                            } else if (sSelectedResPreset == 2) {
                                // 4K (초고화질, 32비트 메모리 안전 상한 14.5MP)
                                maxW = 3840f; maxH = 4520f; jpegQ = 94; maxPixels = 14_500_000L;
                            } else {
                                // QHD (기본, 1440p급)
                                maxW = 2048f; maxH = 2900f; jpegQ = 92; maxPixels = 6_200_000L;
                            }
                            float scale = Math.min(maxW / pw, maxH / ph);
                            int bw = Math.max(1, Math.round(pw * scale));
                            int bh = Math.max(1, Math.round(ph * scale));
                            if ((long) bw * (long) bh > maxPixels) {
                                float shrink = (float) Math.sqrt((double) maxPixels / ((double) bw * (double) bh));
                                bw = Math.max(1, Math.round(bw * shrink));
                                bh = Math.max(1, Math.round(bh * shrink));
                            }

                            Bitmap fullBmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                            Canvas c = new Canvas(fullBmp);
                            c.drawColor(Color.WHITE);
                            p.render(fullBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                            p.close();

                            // 페이지에서 가장 많이 사용된 색(최빈색) 추출 -> 해당 칠판 페이지의 무한 배경색으로 사용
                            int dominantColor = LassoCaptureManager.extractDominantColor(fullBmp);

                            File outFile = new File(cacheDir, "gnfl_pdf_" + stamp + "_p" + (pageIdx + 1) + ".jpg");
                            FileOutputStream fos = null;
                            try {
                                fos = new FileOutputStream(outFile);
                                fullBmp.compress(Bitmap.CompressFormat.JPEG, jpegQ, fos);
                                fos.flush();
                            } finally {
                                try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
                                if (!fullBmp.isRecycled()) fullBmp.recycle();
                            }
                            Log.i(TAG, String.format("Rendered PDF page %d at %dx%d (preset=%d, bg=#%06X)",
                                    (pageIdx + 1), bw, bh, sSelectedResPreset, (dominantColor & 0xFFFFFF)));

                            renderedList.add(new RenderedPdfPage(
                                    outFile.getAbsolutePath(), null, pageIdx, bw, bh, dominantColor
                            ));
                        }
                    } catch (Throwable t) {
                        Log.e(TAG, "Failed to render selected PDF pages", t);
                    } finally {
                        cleanup();
                    }

                    uiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (renderedList.isEmpty()) {
                                ToolbarFitHelper.showTopToast(activity, "PDF 페이지 변환에 실패했습니다.", true);
                            } else {
                                insertPagesSequentially(renderedList, 0);
                            }
                        }
                    });
                }
            });
        }

        private void insertPagesSequentially(final List<RenderedPdfPage> pages, final int index) {
            if (index >= pages.size()) {
                ToolbarFitHelper.showTopToast(activity, "총 " + pages.size() + "개 페이지가 배경으로 배치되었습니다.");
                // 마지막 페이지 V0 렌더링 완료 후(850ms) 바로 스크롤/확대할 수 있게 '이동' 툴 자동 선택
                uiHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            View moveBtn = ToolbarFitHelper.findViewByIdName(activity, "explore_edu_toolbar_move");
                            if (moveBtn != null && !moveBtn.isSelected()) {
                                moveBtn.performClick();
                                Log.i(TAG, "Auto-selected Move tool after PDF insertion");
                            }
                            QuickColorBarManager.getInstance().syncWithCurrentPage(activity);
                        } catch (Throwable t) {
                            Log.w(TAG, "Auto-select Move tool warning", t);
                        }
                    }
                }, 850);
                return;
            }

            final long nextDelayMs = (sSelectedResPreset == 2) ? 680L : 520L;
            // 모든 PDF 페이지는 기존 페이지와 겹치지 않도록 무조건 다음 새 페이지를 생성해 삽입
            View addPageBtn = findAddPageButton(activity);
            if (addPageBtn != null) {
                addPageBtn.performClick();
            }
            uiHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    sInsertedPages.add(pages.get(index).pageIndex);
                    insertPdfPageAsBackground(pages.get(index));
                    uiHandler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            insertPagesSequentially(pages, index + 1);
                        }
                    }, nextDelayMs);
                }
            }, 420);
        }

        private void insertPdfPageAsBackground(final RenderedPdfPage page) {
            try {
                Field fPres = activity.getClass().getDeclaredField("j");
                fPres.setAccessible(true);
                Object presenter = fPres.get(activity);
                if (presenter == null) return;

                // 1. 해당 페이지의 무한 캔버스 전체 배경색을 PDF 페이지의 최빈색으로 자동 설정
                LassoCaptureManager.applyInfinitePageBackgroundColor(activity, page.dominantColor);

                // 2. 올가미 4K 벡터 재렌더링을 위해 원본 PDF 페이지 소스 등록
                registerInsertedPdfImage(page.pngPath, sourceUri, sourceFilePath, page.pageIndex);

                // 3. 순정 이미지 삽입(presenter.V0)으로 100% 확실하게 칠판에 추가
                Method m = presenter.getClass().getDeclaredMethod("V0", String.class);
                m.setAccessible(true);
                m.invoke(presenter, page.pngPath);
                Log.i(TAG, "Inserted PDF page via presenter.V0: " + page.pngPath);

                // 2. 삽입 직후 방금 추가된 ImageShape를 기본 배율(100%) 가로폭 맞춤(92%)으로 배치
                uiHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        fitLastInsertedImageToWidth(page);
                        QuickColorBarManager.getInstance().syncWithCurrentPage(activity);
                    }
                }, 160);
            } catch (Throwable t) {
                Log.e(TAG, "Failed to insert PDF page via V0: " + page.pngPath, t);
            }
        }

        private void fitLastInsertedImageToWidth(RenderedPdfPage page) {
            try {
                Field fWb = activity.getClass().getDeclaredField("c");
                fWb.setAccessible(true);
                View wbView = (View) fWb.get(activity);
                if (wbView == null || wbView.getWidth() <= 0) return;

                int wbW = wbView.getWidth();
                Field fR3 = activity.getClass().getDeclaredField("o");
                fR3.setAccessible(true);
                Object r3 = fR3.get(activity);
                if (r3 == null) return;

                Method mGetImg = r3.getClass().getDeclaredMethod("c");
                mGetImg.setAccessible(true);
                Object imgShape = mGetImg.invoke(r3);
                if (imgShape == null) return;

                float targetW = wbW * 0.92f;
                float ratio = (page.pageWidth > 0) ? ((float) page.pageHeight / page.pageWidth) : 1.414f;
                float targetH = targetW * ratio;
                float left = (wbW - targetW) * 0.5f;
                float top = 24f;
                android.graphics.RectF dstRect = new android.graphics.RectF(left, top, left + targetW, top + targetH);

                Method mGetMat = imgShape.getClass().getMethod("getMatrix");
                android.graphics.Matrix mat = (android.graphics.Matrix) mGetMat.invoke(imgShape);
                if (mat != null) {
                    mat.setRectToRect(
                            new android.graphics.RectF(0f, 0f, page.pageWidth, page.pageHeight),
                            dstRect,
                            android.graphics.Matrix.ScaleToFit.FILL
                    );
                }

                try {
                    Method mReset = imgShape.getClass().getMethod("resetSize", android.graphics.RectF.class);
                    mReset.invoke(imgShape, dstRect);
                } catch (Throwable ignored) {}

                wbView.invalidate();
                wbView.postInvalidate();
                Log.i(TAG, "Fitted PDF page to width (" + (int) targetW + "x" + (int) targetH + ")");
            } catch (Throwable t) {
                Log.w(TAG, "fitLastInsertedImageToWidth skipped: " + t.getMessage());
            }
        }

        private void cleanup() {
            try {
                if (renderer != null) {
                    renderer.close();
                    renderer = null;
                }
            } catch (Throwable ignored) {}
            try {
                if (pfd != null) {
                    pfd.close();
                    pfd = null;
                }
            } catch (Throwable ignored) {}
            try {
                if (renderThread != null) {
                    renderThread.quitSafely();
                    renderThread = null;
                }
            } catch (Throwable ignored) {}
        }
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/PdfRecentSubmenu.java` (765 lines)

```java
package kr.hs.gnflhs.whiteboard;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.List;

/**
 * GNFL NOTE V1.5 - 'PDF 불러오기' 옆 확장 서브메뉴
 *
 * - 맨 위: [+ 새로 불러오기] (SAF 문서 선택기 즉시 실행)
 * - 아래: 최근 열었던 PDF 캐시 목록 (최신순, 클릭 시 즉시 열기, 길게 눌러 개별 삭제)
 * - 하단: 현재 캐시 사용량 / 1 GB 표시
 */
public class PdfRecentSubmenu {
    private static final String TAG = "PdfRecentSubmenu";
    private static PopupWindow sPopup;

    public static void dismissIfShowing() {
        try {
            if (sPopup != null && sPopup.isShowing()) {
                sPopup.dismiss();
            }
        } catch (Throwable ignored) {}
        sPopup = null;
    }

    public static void showNextToAnchor(final Activity activity, final View anchorRow) {
        if (activity == null || anchorRow == null) return;
        dismissIfShowing();

        try {
            final Context ctx = activity;
            int widthPx = dp(ctx, 324);

            LinearLayout rootCard = new LinearLayout(ctx);
            rootCard.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setColor(Color.WHITE);
            cardBg.setCornerRadius(dp(ctx, 10));
            cardBg.setStroke(dp(ctx, 1), Color.parseColor("#E2E8F0"));
            rootCard.setBackground(cardBg);
            rootCard.setPadding(dp(ctx, 10), dp(ctx, 10), dp(ctx, 10), dp(ctx, 8));

            // 1. 맨 위: [+ 새로 불러오기] 버튼
            LinearLayout newBtn = new LinearLayout(ctx);
            newBtn.setOrientation(LinearLayout.HORIZONTAL);
            newBtn.setGravity(Gravity.CENTER_VERTICAL);
            newBtn.setPadding(dp(ctx, 12), dp(ctx, 11), dp(ctx, 12), dp(ctx, 11));
            GradientDrawable newBtnBg = new GradientDrawable();
            newBtnBg.setColor(Color.parseColor("#ECFDF5"));
            newBtnBg.setCornerRadius(dp(ctx, 8));
            newBtnBg.setStroke(dp(ctx, 1), Color.parseColor("#A7F3D0"));
            newBtn.setBackground(newBtnBg);

            TextView plusBadge = new TextView(ctx);
            plusBadge.setText("＋");
            plusBadge.setTextColor(Color.WHITE);
            plusBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            plusBadge.setTypeface(Typeface.DEFAULT_BOLD);
            plusBadge.setGravity(Gravity.CENTER);
            GradientDrawable plusBg = new GradientDrawable();
            plusBg.setColor(Color.parseColor("#00B589"));
            plusBg.setShape(GradientDrawable.OVAL);
            plusBadge.setBackground(plusBg);
            LinearLayout.LayoutParams plusLp = new LinearLayout.LayoutParams(dp(ctx, 24), dp(ctx, 24));
            plusLp.rightMargin = dp(ctx, 10);
            newBtn.addView(plusBadge, plusLp);

            TextView newBtnTxt = new TextView(ctx);
            newBtnTxt.setText("새로 불러오기");
            newBtnTxt.setTextColor(Color.parseColor("#065F46"));
            newBtnTxt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            newBtnTxt.setTypeface(Typeface.DEFAULT_BOLD);
            newBtn.addView(newBtnTxt, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            newBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    PdfCacheManager.clearSessionUnlock();
                    dismissIfShowing();
                    dismissStockMenuPopup(anchorRow);
                    PdfPicker.launchSafPdfPicker(activity);
                }
            });
            rootCard.addView(newBtn, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            // 2. 섹션 헤더
            TextView sectionHeader = new TextView(ctx);
            sectionHeader.setText("최근 열었던 PDF");
            sectionHeader.setTextColor(Color.parseColor("#64748B"));
            sectionHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            sectionHeader.setTypeface(Typeface.DEFAULT_BOLD);
            sectionHeader.setPadding(dp(ctx, 6), dp(ctx, 10), dp(ctx, 6), dp(ctx, 4));
            rootCard.addView(sectionHeader, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            // 3. 최근 PDF 목록 컨테이너 (스크롤 가능)
            final ScrollView scrollView = new ScrollView(ctx);
            scrollView.setVerticalScrollBarEnabled(true);
            final LinearLayout listContainer = new LinearLayout(ctx);
            listContainer.setOrientation(LinearLayout.VERTICAL);
            scrollView.addView(listContainer, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            // 4. 하단 캐시 상태 표시
            View bottomDivider = new View(ctx);
            bottomDivider.setBackgroundColor(Color.parseColor("#E2E8F0"));
            LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 1));
            divLp.topMargin = dp(ctx, 6);
            divLp.bottomMargin = dp(ctx, 6);

            LinearLayout footer = new LinearLayout(ctx);
            footer.setOrientation(LinearLayout.HORIZONTAL);
            footer.setGravity(Gravity.CENTER_VERTICAL);
            footer.setPadding(dp(ctx, 6), dp(ctx, 2), dp(ctx, 6), dp(ctx, 2));

            final TextView cacheStatTxt = new TextView(ctx);
            cacheStatTxt.setTextColor(Color.parseColor("#64748B"));
            cacheStatTxt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            footer.addView(cacheStatTxt, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView hintTxt = new TextView(ctx);
            hintTxt.setText("길게 눌러 잠금/삭제");
            hintTxt.setTextColor(Color.parseColor("#94A3B8"));
            hintTxt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            footer.addView(hintTxt, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            // 목록 채우기
            populateRecentList(activity, anchorRow, listContainer, cacheStatTxt);

            // 화면 위치 먼저 계산: [+ 새로 불러오기] 버튼이 절대 위로 올라가지 않도록 상단 Y 고정!
            int[] loc = new int[2];
            anchorRow.getLocationOnScreen(loc);
            DisplayMetrics dm = ctx.getResources().getDisplayMetrics();

            int x = loc[0] + anchorRow.getWidth() + dp(ctx, 10);
            if (x + widthPx > dm.widthPixels - dp(ctx, 12)) {
                x = Math.max(dp(ctx, 12), loc[0] - widthPx - dp(ctx, 10));
            }
            int y = Math.max(dp(ctx, 16), loc[1] - dp(ctx, 12));
            int maxBottom = dm.heightPixels - dp(ctx, 92); // 하단 툴바 위로 유지

            // 상단(새로 불러오기 + 헤더) + 하단(구분선 + 캐시 상태)을 제외한 남은 아래 공간만큼만 리스트 최대 높이 제한 -> 초과 시 내부 스크롤!
            int chromeHeight = dp(ctx, 128);
            int maxListHeight = Math.max(dp(ctx, 110), Math.min(dp(ctx, 340), (maxBottom - y) - chromeHeight));
            listContainer.measure(
                    View.MeasureSpec.makeMeasureSpec(widthPx - dp(ctx, 20), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int desiredListHeight = Math.min(listContainer.getMeasuredHeight(), maxListHeight);
            if (listContainer.getMeasuredHeight() > maxListHeight) {
                scrollView.setScrollbarFadingEnabled(false);
            }
            rootCard.addView(scrollView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(dp(ctx, 56), desiredListHeight)));

            rootCard.addView(bottomDivider, divLp);
            rootCard.addView(footer, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            PopupWindow popup = new PopupWindow(
                    rootCard,
                    widthPx,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    true);
            popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            popup.setOutsideTouchable(true);
            if (Build.VERSION.SDK_INT >= 21) {
                popup.setElevation(dp(ctx, 14));
            }
            popup.setOnDismissListener(new PopupWindow.OnDismissListener() {
                @Override
                public void onDismiss() {
                    if (sPopup == popup) {
                        sPopup = null;
                    }
                }
            });

            sPopup = popup;
            popup.showAtLocation(activity.getWindow().getDecorView(), Gravity.NO_GRAVITY, x, y);
        } catch (Throwable t) {
            Log.e(TAG, "Failed to show PdfRecentSubmenu", t);
            // 폴백: 문제 시 기존처럼 바로 SAF 선택기 실행
            PdfPicker.launchSafPdfPicker(activity);
        }
    }

    private static void populateRecentList(
            final Activity activity,
            final View anchorRow,
            final LinearLayout listContainer,
            final TextView cacheStatTxt) {
        listContainer.removeAllViews();
        List<PdfCacheManager.CacheEntry> entries = PdfCacheManager.getRecentEntries(activity);
        long usedBytes = PdfCacheManager.getTotalCacheBytes(activity);
        long maxBytes = PdfCacheManager.getEffectiveMaxBytes(activity);
        cacheStatTxt.setText("캐시 " + PdfCacheManager.formatSize(usedBytes) + " / " + PdfCacheManager.formatSize(maxBytes));

        if (entries.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText("최근에 열었던 PDF가 없습니다");
            empty.setTextColor(Color.parseColor("#94A3B8"));
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(activity, 8), dp(activity, 18), dp(activity, 8), dp(activity, 18));
            listContainer.addView(empty, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }

        for (int i = 0; i < entries.size(); i++) {
            final PdfCacheManager.CacheEntry entry = entries.get(i);
            final LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(activity, 8), dp(activity, 8), dp(activity, 8), dp(activity, 8));

            final GradientDrawable normalBg = new GradientDrawable();
            normalBg.setColor(Color.TRANSPARENT);
            normalBg.setCornerRadius(dp(activity, 7));

            final GradientDrawable pressedBg = new GradientDrawable();
            pressedBg.setColor(Color.parseColor("#F1F5F9"));
            pressedBg.setCornerRadius(dp(activity, 7));
            row.setBackground(normalBg);

            // 좌측 PDF 배지
            TextView badge = new TextView(activity);
            badge.setText("PDF");
            badge.setTextColor(Color.parseColor("#EA580C"));
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
            badge.setTypeface(Typeface.DEFAULT_BOLD);
            badge.setGravity(Gravity.CENTER);
            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setColor(Color.parseColor("#FFF7ED"));
            badgeBg.setCornerRadius(dp(activity, 5));
            badgeBg.setStroke(dp(activity, 1), Color.parseColor("#FED7AA"));
            badge.setBackground(badgeBg);
            LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(dp(activity, 34), dp(activity, 26));
            badgeLp.rightMargin = dp(activity, 10);
            row.addView(badge, badgeLp);

            // 우측 파일명 + 메타정보
            LinearLayout textCol = new LinearLayout(activity);
            textCol.setOrientation(LinearLayout.VERTICAL);

            TextView title = new TextView(activity);
            title.setText(entry.displayName);
            title.setTextColor(Color.parseColor("#1E293B"));
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            textCol.addView(title, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView sub = new TextView(activity);
            String pagePart = (entry.pageCount > 0) ? (entry.pageCount + "페이지 · ") : "";
            String lastPart = (entry.lastPageIndex > 0) ? (" · 최근 " + (entry.lastPageIndex + 1) + "쪽") : "";
            sub.setText(pagePart + PdfCacheManager.formatSize(entry.fileSize) + lastPart);
            sub.setTextColor(Color.parseColor("#64748B"));
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            sub.setSingleLine(true);
            textCol.addView(sub, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            row.addView(textCol, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            // 우측 PIN 잠금 상태 배지 (잠금 시 🔒 / 현재 세션 열람 해제 시 🔓)
            if (entry.isLocked()) {
                boolean unlockedNow = PdfCacheManager.isEntryUnlockedInSession(entry.id);
                TextView lockBadge = new TextView(activity);
                lockBadge.setText(unlockedNow ? "🔓" : "🔒");
                lockBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                lockBadge.setGravity(Gravity.CENTER);
                GradientDrawable lockBg = new GradientDrawable();
                lockBg.setColor(Color.parseColor(unlockedNow ? "#ECFDF5" : "#FEF3C7"));
                lockBg.setCornerRadius(dp(activity, 6));
                lockBg.setStroke(dp(activity, 1), Color.parseColor(unlockedNow ? "#A7F3D0" : "#FDE68A"));
                lockBadge.setBackground(lockBg);
                LinearLayout.LayoutParams lockLp = new LinearLayout.LayoutParams(dp(activity, 28), dp(activity, 26));
                lockLp.leftMargin = dp(activity, 6);
                row.addView(lockBadge, lockLp);
            }

            row.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    int act = event.getActionMasked();
                    if (act == MotionEvent.ACTION_DOWN) {
                        row.setBackground(pressedBg);
                    } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                        row.setBackground(normalBg);
                    }
                    return false;
                }
            });

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    final File f = PdfCacheManager.getEntryFile(activity, entry);
                    if (f == null || !f.exists()) {
                        PdfCacheManager.deleteEntry(activity, entry.id);
                        ToolbarFitHelper.showTopToast(activity, "캐시 파일을 찾을 수 없어 목록에서 제거했습니다.");
                        populateRecentList(activity, anchorRow, listContainer, cacheStatTxt);
                        return;
                    }
                    if (!entry.isLocked()) {
                        // 다른 일반 PDF를 여는 순간 이전에 풀어둔 잠긴 PDF는 즉시 자동 재잠금!
                        PdfCacheManager.clearSessionUnlock();
                        dismissIfShowing();
                        dismissStockMenuPopup(anchorRow);
                        PdfCacheManager.touchEntry(activity, entry.id);
                        PdfPicker.showPagePickerFromCachedFile(activity, f, entry.displayName);
                    } else if (PdfCacheManager.isEntryUnlockedInSession(entry.id)) {
                        // 현재 세션에서 이미 인증된 동일 파일 -> 재입력 없이 바로 열기
                        dismissIfShowing();
                        dismissStockMenuPopup(anchorRow);
                        PdfCacheManager.touchEntry(activity, entry.id);
                        PdfPicker.showPagePickerFromCachedFile(activity, f, entry.displayName);
                    } else {
                        // PIN 잠금된 파일 -> 4자리 PIN 확인 후 열기
                        dismissIfShowing();
                        dismissStockMenuPopup(anchorRow);
                        showPinKeypadDialog(
                                activity,
                                "🔒 PDF 잠금 해제",
                                entry.displayName,
                                new PinCallback() {
                                    @Override
                                    public boolean onPinEntered(String pin4) {
                                        if (PdfCacheManager.verifyEntryPin(activity, entry.id, pin4)) {
                                            PdfCacheManager.markEntryUnlockedInSession(entry.id);
                                            PdfCacheManager.touchEntry(activity, entry.id);
                                            PdfPicker.showPagePickerFromCachedFile(activity, f, entry.displayName);
                                            return true;
                                        }
                                        return false;
                                    }
                                }
                        );
                    }
                }
            });

            // 길게 누르기:
            // - PIN 없는 파일 -> [🔒 PIN 잠금 설정] 또는 [🗑️ 목록에서 삭제] 선택 팝업
            // - PIN 있는 파일 -> 기존 4자리 PIN 확인 후 잠금 해제 (잠금 상태에서는 삭제 불가)
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    try { v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) {}
                    if (!entry.isLocked()) {
                        showUnlockedEntryActionDialog(activity, entry, new Runnable() {
                            @Override
                            public void run() {
                                showPinKeypadDialog(
                                        activity,
                                        "🔒 PIN 잠금 설정 (4자리)",
                                        entry.displayName,
                                        new PinCallback() {
                                            @Override
                                            public boolean onPinEntered(String pin4) {
                                                if (PdfCacheManager.setEntryPin(activity, entry.id, pin4)) {
                                                    ToolbarFitHelper.showTopToast(activity, "🔒 PIN 잠금이 설정되었습니다: " + entry.displayName);
                                                    populateRecentList(activity, anchorRow, listContainer, cacheStatTxt);
                                                    return true;
                                                }
                                                return false;
                                            }
                                        }
                                );
                            }
                        }, new Runnable() {
                            @Override
                            public void run() {
                                if (PdfCacheManager.deleteEntry(activity, entry.id)) {
                                    ToolbarFitHelper.showTopToast(activity, "🗑️ 캐시에서 삭제되었습니다: " + entry.displayName);
                                    populateRecentList(activity, anchorRow, listContainer, cacheStatTxt);
                                }
                            }
                        });
                    } else {
                        showPinKeypadDialog(
                                activity,
                                "🔓 PIN 잠금 해제",
                                entry.displayName + "\n기존 4자리 PIN을 입력하세요",
                                new PinCallback() {
                                    @Override
                                    public boolean onPinEntered(String pin4) {
                                        if (PdfCacheManager.clearEntryPin(activity, entry.id, pin4)) {
                                            ToolbarFitHelper.showTopToast(activity, "🔓 PIN 잠금이 해제되었습니다: " + entry.displayName);
                                            populateRecentList(activity, anchorRow, listContainer, cacheStatTxt);
                                            return true;
                                        }
                                        return false;
                                    }
                                }
                        );
                    }
                    return true;
                }
            });

            listContainer.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private static void dismissStockMenuPopup(View anchorRow) {
        if (anchorRow == null) return;
        try {
            // PopupDecorView에 ACTION_OUTSIDE를 보내 순정 메뉴 PopupWindow만 안전하게 닫음
            // (Activity.dispatchKeyEvent(BACK)을 쓰면 액티비티 자체가 종료되므로 절대 사용 금지!)
            View popupRoot = anchorRow.getRootView();
            if (popupRoot != null) {
                long now = android.os.SystemClock.uptimeMillis();
                MotionEvent ev = MotionEvent.obtain(now, now, MotionEvent.ACTION_OUTSIDE, -10f, -10f, 0);
                popupRoot.dispatchTouchEvent(ev);
                ev.recycle();
            }
        } catch (Throwable ignored) {}
    }

    private interface PinCallback {
        boolean onPinEntered(String pin4);
    }

    /**
     * PIN이 설정되지 않은 캐시 파일을 길게 눌렀을 때 표시되는 액션 선택 다이얼로그:
     * - [🔒 PIN 잠금 설정]
     * - [🗑️ 캐시에서 삭제]
     */
    private static void showUnlockedEntryActionDialog(
            final Activity activity,
            final PdfCacheManager.CacheEntry entry,
            final Runnable onSetPin,
            final Runnable onDelete) {
        if (activity == null || entry == null) return;
        try {
            final android.app.Dialog dlg = new android.app.Dialog(activity);
            dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            dlg.setCanceledOnTouchOutside(true);

            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(activity, 18), dp(activity, 18), dp(activity, 18), dp(activity, 14));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.WHITE);
            bg.setCornerRadius(dp(activity, 14));
            bg.setStroke(dp(activity, 1), Color.parseColor("#E2E8F0"));
            card.setBackground(bg);

            TextView title = new TextView(activity);
            title.setText(entry.displayName);
            title.setTextColor(Color.parseColor("#0F172A"));
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setGravity(Gravity.CENTER);
            card.addView(title, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView sub = new TextView(activity);
            sub.setText("원하는 작업을 선택하세요");
            sub.setTextColor(Color.parseColor("#64748B"));
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sub.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            subLp.topMargin = dp(activity, 4);
            subLp.bottomMargin = dp(activity, 14);
            card.addView(sub, subLp);

            TextView btnPin = new TextView(activity);
            btnPin.setText("🔒  PIN 잠금 설정 (4자리)");
            btnPin.setTextColor(Color.parseColor("#065F46"));
            btnPin.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            btnPin.setTypeface(Typeface.DEFAULT_BOLD);
            btnPin.setGravity(Gravity.CENTER);
            GradientDrawable pinBg = new GradientDrawable();
            pinBg.setColor(Color.parseColor("#ECFDF5"));
            pinBg.setCornerRadius(dp(activity, 9));
            pinBg.setStroke(dp(activity, 1), Color.parseColor("#A7F3D0"));
            btnPin.setBackground(pinBg);
            btnPin.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dlg.dismiss();
                    if (onSetPin != null) onSetPin.run();
                }
            });
            LinearLayout.LayoutParams pinLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 46));
            pinLp.bottomMargin = dp(activity, 8);
            card.addView(btnPin, pinLp);

            TextView btnDel = new TextView(activity);
            btnDel.setText("🗑️  캐시에서 삭제");
            btnDel.setTextColor(Color.parseColor("#B91C1C"));
            btnDel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            btnDel.setTypeface(Typeface.DEFAULT_BOLD);
            btnDel.setGravity(Gravity.CENTER);
            GradientDrawable delBg = new GradientDrawable();
            delBg.setColor(Color.parseColor("#FEF2F2"));
            delBg.setCornerRadius(dp(activity, 9));
            delBg.setStroke(dp(activity, 1), Color.parseColor("#FECACA"));
            btnDel.setBackground(delBg);
            btnDel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dlg.dismiss();
                    if (onDelete != null) onDelete.run();
                }
            });
            LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 46));
            delLp.bottomMargin = dp(activity, 8);
            card.addView(btnDel, delLp);

            TextView btnCancel = new TextView(activity);
            btnCancel.setText("취소");
            btnCancel.setTextColor(Color.parseColor("#64748B"));
            btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            btnCancel.setGravity(Gravity.CENTER);
            GradientDrawable cBg = new GradientDrawable();
            cBg.setColor(Color.parseColor("#F8FAFC"));
            cBg.setCornerRadius(dp(activity, 9));
            cBg.setStroke(dp(activity, 1), Color.parseColor("#E2E8F0"));
            btnCancel.setBackground(cBg);
            btnCancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dlg.dismiss();
                }
            });
            card.addView(btnCancel, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 40)));

            dlg.setContentView(card, new ViewGroup.LayoutParams(dp(activity, 286), ViewGroup.LayoutParams.WRAP_CONTENT));
            if (dlg.getWindow() != null) {
                dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            }
            dlg.show();
        } catch (Throwable t) {
            Log.e(TAG, "showUnlockedEntryActionDialog failed", t);
        }
    }

    /**
     * 교실 전자칠판용 컴팩트 4자리 PIN 숫자 키패드 다이얼로그
     * - 대형 시스템 키보드를 띄우지 않아 뒤에서 학생들이 비밀번호를 보기 어렵게 보호
     * - 4번째 자리 입력 즉시 자동 검증/적용
     */
    private static void showPinKeypadDialog(
            final Activity activity,
            final String titleText,
            final String subtitleText,
            final PinCallback callback) {
        if (activity == null || callback == null) return;
        try {
            final android.app.Dialog dlg = new android.app.Dialog(activity);
            dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            dlg.setCanceledOnTouchOutside(true);

            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(dp(activity, 18), dp(activity, 18), dp(activity, 18), dp(activity, 16));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.WHITE);
            bg.setCornerRadius(dp(activity, 14));
            bg.setStroke(dp(activity, 1), Color.parseColor("#E2E8F0"));
            card.setBackground(bg);

            TextView title = new TextView(activity);
            title.setText(titleText);
            title.setTextColor(Color.parseColor("#0F172A"));
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setGravity(Gravity.CENTER);
            card.addView(title, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView sub = new TextView(activity);
            sub.setText(subtitleText != null ? subtitleText : "");
            sub.setTextColor(Color.parseColor("#64748B"));
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sub.setGravity(Gravity.CENTER);
            sub.setMaxLines(2);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            subLp.topMargin = dp(activity, 4);
            card.addView(sub, subLp);

            // 4자리 마스킹 도트 (● ● ● ●)
            LinearLayout dotRow = new LinearLayout(activity);
            dotRow.setOrientation(LinearLayout.HORIZONTAL);
            dotRow.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams dotRowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dotRowLp.topMargin = dp(activity, 14);
            dotRowLp.bottomMargin = dp(activity, 6);

            final View[] dots = new View[4];
            for (int i = 0; i < 4; i++) {
                View d = new View(activity);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(activity, 14), dp(activity, 14));
                dlp.leftMargin = dp(activity, 8);
                dlp.rightMargin = dp(activity, 8);
                dotRow.addView(d, dlp);
                dots[i] = d;
            }
            card.addView(dotRow, dotRowLp);

            final TextView errTxt = new TextView(activity);
            errTxt.setText(" ");
            errTxt.setTextColor(Color.parseColor("#DC2626"));
            errTxt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            errTxt.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams errLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            errLp.bottomMargin = dp(activity, 8);
            card.addView(errTxt, errLp);

            final StringBuilder pinBuf = new StringBuilder();
            final Runnable refreshDots = new Runnable() {
                @Override
                public void run() {
                    int len = pinBuf.length();
                    for (int i = 0; i < 4; i++) {
                        GradientDrawable dg = new GradientDrawable();
                        dg.setShape(GradientDrawable.OVAL);
                        if (i < len) {
                            dg.setColor(Color.parseColor("#00B589"));
                        } else {
                            dg.setColor(Color.parseColor("#E2E8F0"));
                        }
                        dots[i].setBackground(dg);
                    }
                }
            };
            refreshDots.run();

            String[][] keys = new String[][] {
                    {"1", "2", "3"},
                    {"4", "5", "6"},
                    {"7", "8", "9"},
                    {"취소", "0", "⌫"}
            };

            for (int r = 0; r < 4; r++) {
                LinearLayout keyRow = new LinearLayout(activity);
                keyRow.setOrientation(LinearLayout.HORIZONTAL);
                keyRow.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rowLp.topMargin = dp(activity, 6);

                for (int c = 0; c < 3; c++) {
                    final String k = keys[r][c];
                    TextView btn = new TextView(activity);
                    btn.setText(k);
                    btn.setGravity(Gravity.CENTER);
                    boolean isAction = "취소".equals(k) || "⌫".equals(k);
                    btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, isAction ? 13.5f : 18f);
                    btn.setTypeface(isAction ? Typeface.DEFAULT : Typeface.DEFAULT_BOLD);
                    btn.setTextColor(Color.parseColor("취소".equals(k) ? "#64748B" : "#1E293B"));

                    final GradientDrawable kBg = new GradientDrawable();
                    kBg.setColor(Color.parseColor(isAction ? "#F8FAFC" : "#F1F5F9"));
                    kBg.setCornerRadius(dp(activity, 9));
                    kBg.setStroke(dp(activity, 1), Color.parseColor("#E2E8F0"));
                    btn.setBackground(kBg);

                    btn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if ("취소".equals(k)) {
                                dlg.dismiss();
                                return;
                            }
                            if ("⌫".equals(k)) {
                                if (pinBuf.length() > 0) {
                                    pinBuf.deleteCharAt(pinBuf.length() - 1);
                                    errTxt.setText(" ");
                                    refreshDots.run();
                                }
                                return;
                            }
                            if (pinBuf.length() < 4) {
                                pinBuf.append(k);
                                errTxt.setText(" ");
                                refreshDots.run();
                                if (pinBuf.length() == 4) {
                                    String entered = pinBuf.toString();
                                    boolean ok = false;
                                    try {
                                        ok = callback.onPinEntered(entered);
                                    } catch (Throwable ignored) {}
                                    if (ok) {
                                        dlg.dismiss();
                                    } else {
                                        pinBuf.setLength(0);
                                        refreshDots.run();
                                        errTxt.setText("비밀번호가 일치하지 않습니다");
                                    }
                                }
                            }
                        }
                    });

                    LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(activity, 46), 1f);
                    blp.leftMargin = dp(activity, 4);
                    blp.rightMargin = dp(activity, 4);
                    keyRow.addView(btn, blp);
                }
                card.addView(keyRow, rowLp);
            }

            dlg.setContentView(card, new ViewGroup.LayoutParams(dp(activity, 276), ViewGroup.LayoutParams.WRAP_CONTENT));
            if (dlg.getWindow() != null) {
                dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            }
            dlg.show();
        } catch (Throwable t) {
            Log.e(TAG, "showPinKeypadDialog failed", t);
        }
    }

    private static int dp(Context ctx, int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.getResources().getDisplayMetrics());
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/PlainWhiteboardActivity_Hook_Reference.txt` (37 lines)

```text
================================================================================
GNFL NOTE - PlainWhiteboardActivity Hook Reference & Patch Architecture
================================================================================

1. Hook Location:
   Class: com.seewo.easinote.PlainWhiteboardActivity
   Method: protected void onActivityResult(int requestCode, int resultCode, Intent data)
   Original Method Code Offset: 0x353d50 in classes.dex

2. Stock Problem:
   In stock firmware, when a user selects a PDF file via the system file picker (EasiFinder),
   EasiFinder returns the file path via Intent extra:
       data.getStringExtra("path")  or  data.getStringExtra("internalPath")
   while data.getData() is NULL.
   
   The stock PlainWhiteboardActivity.E0 method has an early return:
       if (data.getData() == null) return;
   Additionally, in stock WhiteboardPresenter.O1:
       if (!type.startsWith("pdf")) return;
   Since standard Android PDF MIME type is "application/pdf" (not starting with "pdf"),
   the stock app silently terminated without opening anything ("아무 반응이 없는 현상").

3. Our Hook Bridge:
   Original bytecode at method start (0x353d50):
       6e 40 dc 74 10 32  -> invoke-virtual {p0, p1, p2, p3}, PlainWhiteboardActivity.E0:(IILIntent;)V
   
   Replaced with 6-byte invocation:
       71 40 56 f8 10 32  -> invoke-static {p0, p1, p2, p3}, Lkr/hs/gnflhs/whiteboard/PdfPicker;->onActivityResult(Landroid/app/Activity;IILandroid/content/Intent;)V

4. In kr.hs.gnflhs.whiteboard.PdfPicker:
   - Reads path from Intent ("path", "internalPath", or data.getData().getPath())
   - If endsWith(".pdf"), displays the custom PagePickerDialog
   - PagePickerDialog:
     * Left: GridView with page number buttons (1, 2, 3...)
     * Right: Asynchronous background rendering with high-resolution preview & page navigation controls
     * Insertion: High-resolution (2560px) rendering saved to cache PNG, then injected into chalkboard canvas via WhiteboardPresenter.V0(imagePath)
   - If not PDF, safely forwards to stock E0 via reflection, ensuring zero regression for images or other files.
```

## `src/kr/hs/gnflhs/whiteboard/QuickColorBarManager.java` (736 lines)

```java
package kr.hs.gnflhs.whiteboard;

import android.app.Activity;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * GNFL NOTE V1.4 - 배경색 고대비 추천 5색 퀵 팔레트 & 가는펜/굵은펜 색상 통합 관리자
 *
 * 1. 하단 툴바 '이동' 버튼 바로 오른쪽에 5가지 펜 색상 원형 버튼을 배치
 * 2. 현재 페이지의 배경색(또는 PDF 페이지 밝기)을 실시간 분석해
 *    WCAG 고대비 기준으로 가장 잘 보이는 5가지 펜 색상을 자동 추천
 * 3. 색상을 선택하면 가는펜(stateHolder.j)과 굵은펜(stateHolder.l) 모두 동일 색상으로 즉시 통일
 * 4. 현재 선택된 색상은 외곽 강조 링으로 선명하게 표시
 * 5. 배경색이 크게 바뀔 때(예: 초록 칠판 -> 흰색 PDF 올가미 페이지) 현재 펜 색이 안 보이면
 *    자동으로 1번 기본 고대비 색상으로 전환
 */
public class QuickColorBarManager {
    private static final String TAG = "QuickColorBarManager";
    private static final int SLOT_COUNT = 7;
    private static QuickColorBarManager sInstance;

    // 어두운 배경(초록 칠판, 검정, 남색 등)용 고대비 7계열 × 2단계 (총 14색)
    private static final int[] DARK_BG_PRIMARY = new int[] {
            0xFFFFFFFF, // 1. 순백
            0xFFFDE047, // 2. 밝은 노랑
            0xFFFB923C, // 3. 오렌지
            0xFFFB7185, // 4. 코랄 레드
            0xFF4ADE80, // 5. 민트 그린
            0xFF38BDF8, // 6. 하늘 시안
            0xFFC084FC  // 7. 라벤더 퍼플
    };
    private static final int[] DARK_BG_ALT = new int[] {
            0xFFCBD5E1, // 1. 은회색
            0xFFFEF08A, // 2. 레몬 노랑
            0xFFFDBA74, // 3. 살구 오렌지
            0xFFFBCFE8, // 4. 연핑크
            0xFFD9F99D, // 5. 연라임
            0xFFBAE6FD, // 6. 파스텔 블루
            0xFFF472B6  // 7. 마젠타 핑크
    };

    // 밝은 배경(흰색 PDF, 미색/크림 종이 등)용 고대비 7계열 × 2단계 (총 14색)
    private static final int[] LIGHT_BG_PRIMARY = new int[] {
            0xFF111827, // 1. 진한 검정
            0xFFDC2626, // 2. 진한 빨강
            0xFFEA580C, // 3. 선명한 주황
            0xFF15803D, // 4. 진한 초록
            0xFF1D4ED8, // 5. 진한 파랑
            0xFF6D28D9, // 6. 진한 보라
            0xFFDB2777  // 7. 선명한 분홍
    };
    private static final int[] LIGHT_BG_ALT = new int[] {
            0xFF6B7280, // 1. 중간 회색
            0xFFF43F5E, // 2. 다홍/로즈
            0xFFB45309, // 3. 황토/갈색
            0xFF0D9488, // 4. 청록
            0xFF0284C7, // 5. 하늘색
            0xFF9333EA, // 6. 밝은 보라
            0xFFBE185D  // 7. 자주
    };

    // 유색 배경 충돌 시 대체할 고대비 후보색
    private static final int[] FALLBACK_CANDIDATES = new int[] {
            0xFFFFFFFF, 0xFF111827, 0xFFFDE047, 0xFFDC2626,
            0xFF2563EB, 0xFF06B6D4, 0xFFEC4899, 0xFF15803D, 0xFFEA580C,
            0xFF6D28D9, 0xFFB45309
    };

    private Activity mCurrentActivity;
    private LinearLayout mColorBar;
    private final View[] mSwatches = new View[SLOT_COUNT];
    private final int[] mPrimaryPalette = new int[SLOT_COUNT];
    private final int[] mAltPalette = new int[SLOT_COUNT];
    private final boolean[] mUseAlt = new boolean[SLOT_COUNT];
    private int mSelectedSlot = 0;
    private int mSelectedColor = 0xFFFFFFFF;
    private int mLastBgColor = Integer.MIN_VALUE;

    // 손가락(0), 가는펜 A(1), 굵은펜 B(2) 각각 독립적으로 형광펜 여부 및 1배 슬라이더 위치 관리!
    private final boolean[] mPenHighlighter = new boolean[] { false, false, false };
    private final int[] mPenBaseWidth = new int[] { 8, 8, 12 };
    private final int[] mPenSliderProgress = new int[] { -1, -1, -1 };
    private final int[] mPenSliderMax = new int[] { 100, 100, 100 };
    private int mActivePopupTab = 1;

    public boolean isHighlighterMode() {
        return mPenHighlighter[0] || mPenHighlighter[1] || mPenHighlighter[2];
    }

    public boolean isTabHighlighter(int tabIdx) {
        int idx = clampTab(tabIdx);
        return mPenHighlighter[idx];
    }

    public int getActivePopupTab() {
        return mActivePopupTab;
    }

    public void setActivePopupTab(int tabIdx) {
        mActivePopupTab = clampTab(tabIdx);
    }

    public int getSavedSliderProgress(int tabIdx) {
        return mPenSliderProgress[clampTab(tabIdx)];
    }

    private static int clampTab(int tabIdx) {
        if (tabIdx < 0) return 0;
        if (tabIdx > 2) return 2;
        return tabIdx;
    }

    private int getHighlighterWidthFor(int tabIdx) {
        int base = Math.max(4, Math.min(34, mPenBaseWidth[clampTab(tabIdx)]));
        return Math.max(15, Math.min(108, base * 3));
    }

    /**
     * 현재 선택된 탭(가는펜 A / 굵은펜 B / 손가락)만 독립적으로 형광펜(3배 굵기 + 반투명)으로 전환합니다.
     */
    public void enterHighlighterForTab(Activity activity, int tabIdx, int curProgress, int maxProgress) {
        if (activity == null) return;
        int idx = clampTab(tabIdx);
        mActivePopupTab = idx;
        boolean wasHl = mPenHighlighter[idx];
        mPenHighlighter[idx] = true;
        // 가는펜(1)이 형광펜이면 기본 터치(0)도 함께 맞춰 단일 펜/손가락 필기 일관성 유지
        if (idx == 1) mPenHighlighter[0] = true;

        try {
            if (maxProgress > 0 && curProgress >= 0 && !wasHl) {
                mPenSliderProgress[idx] = curProgress;
                mPenSliderMax[idx] = maxProgress;
                float ratio = Math.max(0f, Math.min(1f, (float) curProgress / (float) maxProgress));
                mPenBaseWidth[idx] = Math.round(4f + ratio * 26f);
                if (idx == 1) {
                    mPenSliderProgress[0] = curProgress;
                    mPenSliderMax[0] = maxProgress;
                    mPenBaseWidth[0] = mPenBaseWidth[idx];
                }
            } else if (mPenSliderProgress[idx] < 0) {
                Class<?> penMgrCls = Class.forName("com.seewo.easinote.n4.g");
                Object penMgr = penMgrCls.getMethod("b").invoke(null);
                int w = (Integer) penMgrCls.getMethod("d", int.class).invoke(penMgr, idx);
                mPenBaseWidth[idx] = (w > 0 && w <= 34) ? w : 10;
                if (idx == 1) mPenBaseWidth[0] = mPenBaseWidth[idx];
            }
            applyTabPenToEngine(activity, idx, true);
            if (idx == 1) applyTabPenToEngine(activity, 0, false);
            Log.i(TAG, "Tab " + idx + " -> HIGHLIGHTER (base=" + mPenBaseWidth[idx] + ", 3x=" + getHighlighterWidthFor(idx)
                    + ", slider=" + mPenSliderProgress[idx] + "/" + mPenSliderMax[idx] + ")");
        } catch (Throwable t) {
            Log.w(TAG, "enterHighlighterForTab failed", t);
        }
    }

    /**
     * 현재 탭만 일반 펜(PENCIL / BRUSH / PRESSURE_PENCIL, 1배 굵기)으로 복귀합니다.
     * 다른 탭(예: 굵은펜)의 형광펜 설정은 그대로 보존됩니다!
     */
    public void exitHighlighterForTab(Activity activity, int tabIdx, String restoreTypeName) {
        if (activity == null) return;
        int idx = clampTab(tabIdx);
        mActivePopupTab = idx;
        boolean wasHl = mPenHighlighter[idx];
        mPenHighlighter[idx] = false;
        if (idx == 1) mPenHighlighter[0] = false;
        if (!wasHl) return;

        try {
            Class<?> penMgrCls = Class.forName("com.seewo.easinote.n4.g");
            Object penMgr = penMgrCls.getMethod("b").invoke(null);
            Method mSetWidth = penMgrCls.getMethod("i", int.class, int.class);
            Method mSetTypeStr = penMgrCls.getMethod("j", int.class, String.class);

            String safeType = (restoreTypeName != null && !restoreTypeName.isEmpty()) ? restoreTypeName : "PENCIL";
            Class<?> toolTypeCls = Class.forName("com.seewo.libshapes.ToolType");
            Object restoreEnum = Enum.valueOf((Class<Enum>) toolTypeCls, safeType);

            int restoreW = Math.max(4, Math.min(34, mPenBaseWidth[idx]));
            mSetTypeStr.invoke(penMgr, idx, safeType);
            mSetWidth.invoke(penMgr, idx, restoreW);
            if (idx == 1) {
                mSetTypeStr.invoke(penMgr, 0, safeType);
                mSetWidth.invoke(penMgr, 0, restoreW);
            }
            applyToolbarPenTypeAndWidth(activity, restoreEnum, mSelectedColor, (float) restoreW, idx);
            Log.i(TAG, "Tab " + idx + " exited Highlighter -> " + safeType + " (1x width=" + restoreW + ")");
        } catch (Throwable t) {
            Log.w(TAG, "exitHighlighterForTab failed", t);
        }
    }

    private void applyTabPenToEngine(Activity activity, int tabIdx, boolean notifyEngineCallback) {
        int idx = clampTab(tabIdx);
        if (!mPenHighlighter[idx]) return;
        try {
            Class<?> penMgrCls = Class.forName("com.seewo.easinote.n4.g");
            Object penMgr = penMgrCls.getMethod("b").invoke(null);
            Method mSetWidth = penMgrCls.getMethod("i", int.class, int.class);
            Method mSetTypeStr = penMgrCls.getMethod("j", int.class, String.class);
            Method mSetColor = penMgrCls.getMethod("h", int.class, int.class);

            int hlW = getHighlighterWidthFor(idx);
            mSetTypeStr.invoke(penMgr, idx, "HIGHLIGHTER");
            mSetWidth.invoke(penMgr, idx, hlW);
            mSetColor.invoke(penMgr, idx, mSelectedColor);

            if (idx == mActivePopupTab && notifyEngineCallback) {
                Class<?> toolTypeCls = Class.forName("com.seewo.libshapes.ToolType");
                Object hlEnum = Enum.valueOf((Class<Enum>) toolTypeCls, "HIGHLIGHTER");
                applyToolbarPenTypeAndWidth(activity, hlEnum, mSelectedColor, (float) hlW, idx);
            }
        } catch (Throwable t) {
            Log.w(TAG, "applyTabPenToEngine failed", t);
        }
    }

    public void reapplyHighlighterForTab(Activity activity, int tabIdx) {
        int idx = clampTab(tabIdx);
        if (!mPenHighlighter[idx]) return;
        applyTabPenToEngine(activity, idx, true);
        if (idx == 1) applyTabPenToEngine(activity, 0, false);
    }

    /**
     * 펜 팝업의 크기 슬라이더(SeekBar) 조절 시:
     * - 슬라이더 자체의 1배 위치(progress)를 그대로 기억해 팝업을 다시 열어도 최대치로 튀지 않음!
     * - 실제 칠판 필기 굵기만 해당 탭에 대해 정확히 3배(base1x * 3)로 적용!
     */
    public void onPopupSeekBarChanged(Activity activity, int tabIdx, int progress, int max) {
        if (activity == null) return;
        int idx = clampTab(tabIdx);
        mPenSliderProgress[idx] = progress;
        if (max > 0) mPenSliderMax[idx] = max;
        float ratio = (max > 0) ? Math.max(0f, Math.min(1f, (float) progress / (float) max)) : 0.35f;
        int base1x = Math.round(4f + ratio * 26f); // 4px ~ 30px (1배)
        mPenBaseWidth[idx] = base1x;
        if (idx == 1) {
            mPenSliderProgress[0] = progress;
            if (max > 0) mPenSliderMax[0] = max;
            mPenBaseWidth[0] = base1x;
        }
        if (mPenHighlighter[idx]) {
            applyTabPenToEngine(activity, idx, true);
            if (idx == 1) applyTabPenToEngine(activity, 0, false);
            Log.i(TAG, "Tab " + idx + " Highlighter SeekBar=" + progress + "/" + max + " -> 3x width=" + getHighlighterWidthFor(idx));
        }
    }

    /**
     * 펜 팝업 안의 색상표(GridView)에서 특정 색상(int)을 선택했을 때 즉시 반영합니다.
     */
    public void applyPopupPickedColor(Activity activity, int color) {
        if (activity == null || color == 0) return;
        mSelectedColor = (color & 0x00FFFFFF) | 0xFF000000;
        if (mPenHighlighter[mActivePopupTab]) {
            applyTabPenToEngine(activity, mActivePopupTab, true);
            if (mActivePopupTab == 1) applyTabPenToEngine(activity, 0, false);
        } else {
            applyDualPenColor(activity, mSelectedColor, false);
        }
    }

    /**
     * 펜 팝업 색상표/컬러휠 선택 후 칠판 터치 직전(ACTION_DOWN) 동기화:
     * 현재 활성 탭이 형광펜이면 반투명 ToolType.HIGHLIGHTER + 3배 굵기를 유지합니다.
     */
    public void onPopupColorPicked(Activity activity) {
        if (activity == null) return;
        try {
            int picked = 0;
            int tbColor = readCurrentPenColor(activity);
            if (tbColor != 0 && ((tbColor & 0xFFFFFF) != (mSelectedColor & 0xFFFFFF))) {
                picked = tbColor;
            } else {
                Class<?> penMgrCls = Class.forName("com.seewo.easinote.n4.g");
                Object penMgr = penMgrCls.getMethod("b").invoke(null);
                Method mGetColor = penMgrCls.getMethod("c", int.class);
                for (int p = 0; p < 3; p++) {
                    int c = (Integer) mGetColor.invoke(penMgr, p);
                    if (c != 0 && ((c & 0xFFFFFF) != (mSelectedColor & 0xFFFFFF))) {
                        picked = c;
                        break;
                    }
                }
            }
            if (picked != 0) {
                mSelectedColor = (picked & 0x00FFFFFF) | 0xFF000000;
            }
            for (int p = 0; p < 3; p++) {
                if (mPenHighlighter[p]) {
                    applyTabPenToEngine(activity, p, (p == mActivePopupTab));
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "onPopupColorPicked failed", t);
        }
    }

    /**
     * ToolbarView.O(...)를 호출하지 않고 (O는 d4.s1()->d4.l1(2)로 굵은펜 탭을 강제 점프시키고 팝업을 번쩍이게 함)
     * 실제 필기 엔진 콜백(d4.p.e(ToolType), d4.p.l(tabIdx))과 Pen 객체만 직접 갱신합니다.
     */
    private void applyToolbarPenTypeAndWidth(Activity activity, Object toolTypeEnum, int color, float width, int tabIdx) {
        try {
            Field fToolbar = activity.getClass().getDeclaredField("e");
            fToolbar.setAccessible(true);
            Object toolbar = fToolbar.get(activity);
            if (toolbar != null) {
                Class<?> toolTypeCls = Class.forName("com.seewo.libshapes.ToolType");
                Object pen = toolbar.getClass().getMethod("getPen").invoke(toolbar);
                if (pen != null) {
                    if (toolTypeEnum != null) {
                        pen.getClass().getMethod("setType", toolTypeCls).invoke(pen, toolTypeEnum);
                    }
                    if (width > 0f) {
                        pen.getClass().getMethod("setWidth", float.class).invoke(pen, width);
                    }
                    if (color != 0) {
                        try { pen.getClass().getMethod("setColor", int.class).invoke(pen, color); } catch (Throwable ignored) {}
                    }
                }
                if (toolTypeEnum != null) {
                    try {
                        Field fPenWindow = toolbar.getClass().getDeclaredField("e");
                        fPenWindow.setAccessible(true);
                        Object penWindow = fPenWindow.get(toolbar);
                        if (penWindow != null) {
                            Field fCallback = penWindow.getClass().getDeclaredField("p");
                            fCallback.setAccessible(true);
                            Object cb = fCallback.get(penWindow);
                            if (cb != null) {
                                cb.getClass().getMethod("e", toolTypeCls).invoke(cb, toolTypeEnum);
                                cb.getClass().getMethod("l", int.class).invoke(cb, clampTab(tabIdx));
                            }
                        }
                    } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable ignored) {}
    }

    public static synchronized QuickColorBarManager getInstance() {
        if (sInstance == null) {
            sInstance = new QuickColorBarManager();
        }
        return sInstance;
    }

    private QuickColorBarManager() {
        System.arraycopy(DARK_BG_PRIMARY, 0, mPrimaryPalette, 0, SLOT_COUNT);
        System.arraycopy(DARK_BG_ALT, 0, mAltPalette, 0, SLOT_COUNT);
    }

    private int getSlotColor(int idx) {
        return mUseAlt[idx] ? mAltPalette[idx] : mPrimaryPalette[idx];
    }

    /**
     * '이동' 버튼 바로 오른쪽에 5색 퀵 팔레트를 주입하고 현재 페이지 배경색과 동기화합니다.
     */
    public void ensureAndSync(final Activity activity) {
        if (activity == null) return;
        ensureColorBar(activity);
        syncWithCurrentPage(activity);
    }

    private void ensureColorBar(final Activity activity) {
        if (mCurrentActivity != activity) {
            mCurrentActivity = activity;
            mColorBar = null;
            mLastBgColor = Integer.MIN_VALUE;
        }
        if (mColorBar != null && mColorBar.getParent() != null) return;
        try {
            View moveView = ToolbarFitHelper.findViewByIdName(activity, "explore_edu_toolbar_move");
            if (moveView == null || !(moveView.getParent() instanceof ViewGroup)) return;
            ViewGroup parent = (ViewGroup) moveView.getParent();

            View existing = parent.findViewWithTag("gnfl_quick_color_bar");
            if (existing instanceof LinearLayout) {
                mColorBar = (LinearLayout) existing;
                for (int i = 0; i < SLOT_COUNT && i < mColorBar.getChildCount(); i++) {
                    mSwatches[i] = mColorBar.getChildAt(i);
                }
                return;
            }

            LinearLayout bar = new LinearLayout(activity);
            bar.setTag("gnfl_quick_color_bar");
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            int padH = dp(activity, 4);
            bar.setPadding(padH, 0, padH, 0);

            int swatchSize = dp(activity, 32);
            int gap = dp(activity, 3);

            for (int i = 0; i < SLOT_COUNT; i++) {
                final int idx = i;
                View dot = new View(activity);
                dot.setClickable(true);
                dot.setFocusable(true);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(swatchSize, swatchSize);
                dlp.gravity = Gravity.CENTER_VERTICAL;
                dlp.setMargins(gap, 0, gap, 0);
                dot.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (mSelectedSlot == idx) {
                            // 이미 선택된 버튼을 다시 누르면 같은 계열의 진한색 <-> 연한색 토글!
                            mUseAlt[idx] = !mUseAlt[idx];
                        } else {
                            mSelectedSlot = idx;
                        }
                        int chosen = getSlotColor(idx);
                        applyDualPenColor(activity, chosen, true);
                    }
                });
                bar.addView(dot, dlp);
                mSwatches[i] = dot;
            }

            int moveIdx = parent.indexOfChild(moveView);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
            barLp.gravity = Gravity.CENTER_VERTICAL;
            parent.addView(bar, moveIdx + 1, barLp);
            mColorBar = bar;

            // 초기 펜 색상 읽기
            int curPen = readCurrentPenColor(activity);
            if (curPen != 0) mSelectedColor = curPen;
            refreshSwatchVisuals();
            Log.i(TAG, "Injected 7-color (14-shade) quick pen bar next to Move button");
        } catch (Throwable t) {
            Log.w(TAG, "Failed to inject quick color bar", t);
        }
    }

    /**
     * 현재 페이지 배경색을 감지하여 7계열 × 2단계(총 14색) 고대비 추천 팔레트를 갱신합니다.
     * 배경색이 바뀌면 자동으로 1번 기본 고대비 색상(진한색)이 가는펜·굵은펜 모두에 자동 선택됩니다.
     */
    public void syncWithCurrentPage(Activity activity) {
        if (activity == null) return;
        try {
            int bgColor = detectEffectivePageBackgroundColor(activity);

            if (bgColor != mLastBgColor) {
                mLastBgColor = bgColor;
                buildContrastPalettes(bgColor, mPrimaryPalette, mAltPalette);
                for (int i = 0; i < SLOT_COUNT; i++) {
                    mUseAlt[i] = false;
                }
                mSelectedSlot = 0;
                // 배경색이 바뀌면 항상 대비되는 1번 색상을 가는펜·굵은펜 모두에 자동 선택!
                applyDualPenColor(activity, mPrimaryPalette[0], false);
                Log.i(TAG, String.format("Background changed to #%06X -> auto-selected slot #1 (#%06X)",
                        (bgColor & 0xFFFFFF), (mPrimaryPalette[0] & 0xFFFFFF)));
            }
        } catch (Throwable t) {
            Log.w(TAG, "syncWithCurrentPage warning", t);
        }
    }

    /**
     * 선택한 색상을 가는펜(Pen 1)과 굵은펜(Pen 2) 모두에 동일하게 적용합니다.
     */
    public void applyDualPenColor(Activity activity, int color, boolean switchToWriteMode) {
        if (activity == null) return;
        try {
            mSelectedColor = (color & 0x00FFFFFF) | 0xFF000000;
            // 순정 HighlightPencil은 오프스크린 합성(mHighlightBitmap) 자체적으로 반투명 렌더링을 수행하므로
            // 선명한 원본 RGB 색상을 그대로 전달합니다.
            int effectiveColor = mSelectedColor;

            // 1. 듀얼펜 싱글톤 관리자(com.seewo.easinote.n4.g.b())를 통해
            //    가는펜(1), 굵은펜(2), 기본/손가락(0) 모두 동일 색상으로 즉시 통일!
            try {
                Class<?> penMgrCls = Class.forName("com.seewo.easinote.n4.g");
                Object penMgr = penMgrCls.getMethod("b").invoke(null);
                if (penMgr != null) {
                    Method mSetPenColor = penMgrCls.getMethod("h", int.class, int.class);
                    mSetPenColor.invoke(penMgr, 0, effectiveColor);
                    mSetPenColor.invoke(penMgr, 1, effectiveColor);
                    mSetPenColor.invoke(penMgr, 2, effectiveColor);
                }
            } catch (Throwable t) {
                Log.w(TAG, "n4.g.h(penIdx, color) failed", t);
            }

            // 2. StateHolder의 기본 펜 색상(j) 동기화
            Field fP4a = activity.getClass().getDeclaredField("t");
            fP4a.setAccessible(true);
            Object p4a = fP4a.get(activity);
            if (p4a != null) {
                Object stateHolder = p4a.getClass().getMethod("a").invoke(p4a);
                if (stateHolder != null) {
                    try {
                        stateHolder.getClass().getMethod("j", int.class).invoke(stateHolder, effectiveColor);
                    } catch (Throwable t) {
                        Log.w(TAG, "stateHolder.j(color) failed", t);
                    }
                }
            }

            // 3. ToolbarView의 Pen 객체 색상도 동기화 (SmartPenManager 포함 100% 일치)
            try {
                Field fToolbar = activity.getClass().getDeclaredField("e");
                fToolbar.setAccessible(true);
                Object toolbar = fToolbar.get(activity);
                if (toolbar != null) {
                    Object pen = toolbar.getClass().getMethod("getPen").invoke(toolbar);
                    if (pen != null) {
                        pen.getClass().getMethod("setColor", int.class).invoke(pen, effectiveColor);
                        if (mPenHighlighter[mActivePopupTab]) {
                            Class<?> toolTypeCls = Class.forName("com.seewo.libshapes.ToolType");
                            Object hlEnum = Enum.valueOf((Class<Enum>) toolTypeCls, "HIGHLIGHTER");
                            float w = (float) getHighlighterWidthFor(mActivePopupTab);
                            applyToolbarPenTypeAndWidth(activity, hlEnum, effectiveColor, w, mActivePopupTab);
                        }
                    }
                }
            } catch (Throwable ignored) {}

            // 4. 필요 시 쓰기 모드로 자동 전환하여 바로 판서 가능하게 처리
            if (switchToWriteMode) {
                View writeBtn = ToolbarFitHelper.findViewByIdName(activity, "explore_edu_toolbar_write");
                if (writeBtn != null && !writeBtn.isSelected()) {
                    writeBtn.performClick();
                }
            }

            refreshSwatchVisuals();
            Log.i(TAG, String.format("Applied unified dual-pen color: #%06X", (color & 0xFFFFFF)));
        } catch (Throwable t) {
            Log.e(TAG, "Failed to apply dual pen color", t);
        }
    }

    private void refreshSwatchVisuals() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            View v = mSwatches[i];
            if (v == null) continue;
            int c = getSlotColor(i);
            boolean selected = (i == mSelectedSlot);
            v.setBackground(createSwatchDrawable(c, selected, mUseAlt[i]));
            v.invalidate();
        }
    }

    private Drawable createSwatchDrawable(final int fillColor, final boolean selected, final boolean isAltShade) {
        return new Drawable() {
            @Override
            public void draw(Canvas canvas) {
                Rect b = getBounds();
                float cx = b.exactCenterX();
                float cy = b.exactCenterY();
                float rMax = Math.min(b.width(), b.height()) * 0.5f;

                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

                if (selected) {
                    // 선택 강조: 기본(진한) 톤은 청록 링, 토글(연한) 톤은 스카이블루 링으로 시각 구분
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(Math.max(3f, rMax * 0.17f));
                    p.setColor(isAltShade ? ToolbarFitHelper.COLOR_CYAN : ToolbarFitHelper.COLOR_TEAL);
                    canvas.drawCircle(cx, cy, rMax - p.getStrokeWidth() * 0.5f, p);

                    p.setStyle(Paint.Style.FILL);
                    p.setColor(fillColor);
                    float innerR = rMax * 0.72f;
                    canvas.drawCircle(cx, cy, innerR, p);

                    // 흰색/밝은 색 내부 원이 흰 툴바와 구분되도록 얇은 테두리 추가
                    if (relativeLuminance(fillColor) > 0.75) {
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(Math.max(1.5f, rMax * 0.06f));
                        p.setColor(0xFF94A3B8);
                        canvas.drawCircle(cx, cy, innerR, p);
                    }
                } else {
                    // 미선택: 깔끔한 원형 색상 칩
                    float dotR = rMax * 0.64f;
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(fillColor);
                    canvas.drawCircle(cx, cy, dotR, p);

                    // 밝은 색은 툴바 배경에서 구분되도록 연회색 테두리
                    if (relativeLuminance(fillColor) > 0.70) {
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(Math.max(1.5f, rMax * 0.08f));
                        p.setColor(0xFF94A3B8);
                        canvas.drawCircle(cx, cy, dotR, p);
                    }
                }
            }

            @Override public void setAlpha(int alpha) {}
            @Override public void setColorFilter(ColorFilter colorFilter) {}
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }

    /**
     * 현재 페이지의 실질적 배경색을 감지합니다.
     * - PDF 페이지도 이제 네이티브 페이지 배경(SolidColorBrush)에 최빈색이 직접 적용되므로
     *   밝은 PDF뿐 아니라 다크모드/유색 PDF까지 실제 배경색을 100% 정확하게 읽습니다.
     */
    private int detectEffectivePageBackgroundColor(Activity activity) {
        try {
            Field fP4a = activity.getClass().getDeclaredField("t");
            fP4a.setAccessible(true);
            Object p4a = fP4a.get(activity);
            if (p4a == null) return 0xFF0E271E;

            Object stateHolder = p4a.getClass().getMethod("a").invoke(p4a);
            if (stateHolder == null) return 0xFF0E271E;

            Object page = stateHolder.getClass().getMethod("m0").invoke(stateHolder);
            if (page == null) return 0xFF0E271E;

            // 페이지 네이티브 배경(SolidColorBrush: com.seewo.easinote.p4.e.b.c -> field 'a') 읽기
            Object bgObj = page.getClass().getMethod("e").invoke(page);
            if (bgObj != null) {
                try {
                    Field fColor = bgObj.getClass().getDeclaredField("a");
                    fColor.setAccessible(true);
                    Object val = fColor.get(bgObj);
                    if (val instanceof Integer) {
                        int c = (Integer) val;
                        if ((c & 0xFF000000) != 0) {
                            return c;
                        }
                    }
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        return 0xFF0E271E; // 기본 칠판 녹색
    }

    private int readCurrentPenColor(Activity activity) {
        try {
            Field fToolbar = activity.getClass().getDeclaredField("e");
            fToolbar.setAccessible(true);
            Object toolbar = fToolbar.get(activity);
            if (toolbar != null) {
                Object pen = toolbar.getClass().getMethod("getPen").invoke(toolbar);
                if (pen != null) {
                    return (Integer) pen.getClass().getMethod("getColor").invoke(pen);
                }
            }
        } catch (Throwable ignored) {}
        return 0;
    }

    /**
     * 주어진 배경색에 대해 WCAG 대비비가 높은 5계열 × 2단계(총 10색) 추천 팔레트를 구성합니다.
     */
    private static void buildContrastPalettes(int bgColor, int[] outPrimary, int[] outAlt) {
        double bgLum = relativeLuminance(bgColor);
        int[] baseP = (bgLum >= 0.45) ? LIGHT_BG_PRIMARY : DARK_BG_PRIMARY;
        int[] baseA = (bgLum >= 0.45) ? LIGHT_BG_ALT : DARK_BG_ALT;
        System.arraycopy(baseP, 0, outPrimary, 0, SLOT_COUNT);
        System.arraycopy(baseA, 0, outAlt, 0, SLOT_COUNT);

        // 유색 배경과 완전히 겹쳐 안 보이는 경우(대비비 1.8 미만)만 고대비 후보로 안전 치환
        // (기본/보조 톤이 서로 같은 색으로 덮어써지지 않도록 primary와 중복 방지)
        ensureArrayContrast(bgColor, outPrimary, null);
        ensureArrayContrast(bgColor, outAlt, outPrimary);
    }

    private static void ensureArrayContrast(int bgColor, int[] palette, int[] otherPalette) {
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (contrastRatio(palette[i], bgColor) < 1.8) {
                int best = palette[i];
                double bestRatio = contrastRatio(best, bgColor);
                for (int cand : FALLBACK_CANDIDATES) {
                    if (otherPalette != null && (otherPalette[i] & 0xFFFFFF) == (cand & 0xFFFFFF)) {
                        continue;
                    }
                    boolean dup = false;
                    for (int j = 0; j < SLOT_COUNT; j++) {
                        if (j != i && (palette[j] & 0xFFFFFF) == (cand & 0xFFFFFF)) {
                            dup = true;
                            break;
                        }
                    }
                    if (dup) continue;
                    double r = contrastRatio(cand, bgColor);
                    if (r > bestRatio) {
                        bestRatio = r;
                        best = cand;
                    }
                }
                palette[i] = best;
            }
        }
    }

    private static double relativeLuminance(int color) {
        double r = Color.red(color) / 255.0;
        double g = Color.green(color) / 255.0;
        double b = Color.blue(color) / 255.0;
        r = (r <= 0.03928) ? (r / 12.92) : Math.pow((r + 0.055) / 1.055, 2.4);
        g = (g <= 0.03928) ? (g / 12.92) : Math.pow((g + 0.055) / 1.055, 2.4);
        b = (b <= 0.03928) ? (b / 12.92) : Math.pow((b + 0.055) / 1.055, 2.4);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double contrastRatio(int c1, int c2) {
        double l1 = relativeLuminance(c1);
        double l2 = relativeLuminance(c2);
        double hi = Math.max(l1, l2);
        double lo = Math.min(l1, l2);
        return (hi + 0.05) / (lo + 0.05);
    }

    private static int dp(android.content.Context ctx, int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.getResources().getDisplayMetrics());
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/RemoteHttpServer.java` (8 lines)

```java
package kr.hs.gnflhs.whiteboard;
// Removed
public class RemoteHttpServer {
    public static final int DEFAULT_PORT = 8080;
    public RemoteHttpServer(Object a, int b) {}
    public void start() {}
    public void stop() {}
}
```

## `src/kr/hs/gnflhs/whiteboard/ScreenCaptureService.java` (8 lines)

```java
package kr.hs.gnflhs.whiteboard;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
// Removed
public class ScreenCaptureService extends Service {
    @Override public IBinder onBind(Intent intent) { return null; }
}
```

## `src/kr/hs/gnflhs/whiteboard/SmartPenManager.java` (1062 lines)

```java
package kr.hs.gnflhs.whiteboard;

import android.app.Activity;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.*;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * GNFL NOTE V1.1 - 스마트 펜 엔진 관리자 (순정 레이어 완전 통합 아키텍처)
 * 
 * 펜으로 드래그하다 멈추면(pause ~280ms):
 * 1. 시작점 근처로 돌아온 폐곡선 -> 원(Circle)으로 자동 생성
 * 2. 직선에 가까운 궤적 -> 깔끔한 직선(Straight Line)으로 자동 변환
 * 3. 일반 곡선 궤적 -> 균등 리샘플링 + Taubin(λ|μ) 수축 방지 스무딩 + Catmull-Rom 스플라인으로
 *    원래 궤적의 폭과 진폭을 유지하면서 극도로 부드러운 곡선으로 자동 보정
 * 
 * 핵심 아키텍처 (레이어 완전 통합):
 * - 도형 인식 후 손을 떼는 순간, 보정된 정밀 좌표를 순정 칠판 판서 레이어에 직접 주입(Commit)합니다.
 * - 따라서 별도 오버레이에 남지 않고 순정 판서 객체와 완전히 합쳐져,
 *   지우개(부분/오브젝트/손바닥/전체 지우기), 확대/축소, 화면 이동, 선택/이동, Undo/Redo,
 *   페이지 저장 및 내보내기가 100% 순정과 동일하게 완벽히 동작합니다.
 */
public class SmartPenManager {
    private static final String TAG = "SmartPenManager";
    private static final int PAUSE_THRESHOLD_MS = 280;

    private static SmartPenManager sInstance;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private SmartPenOverlayView mOverlayView;
    private Activity mCurrentActivity;

    private final ArrayList<PointF> mPoints = new ArrayList<PointF>();
    private final ArrayList<PointF> mRecognizedSplinePoints = new ArrayList<PointF>();

    private int mActivePointerId = -1;
    private boolean mIsTracking = false;
    private boolean mRecognized = false;
    private boolean mIsReplaying = false;

    private long mDownTime = 0L;
    private float mLastX, mLastY;
    private float mStartX, mStartY;

    // 원본 터치 속성 보존 (순정 레이어 주입 시 동일한 펜 종류/굵기 유지)
    private int mLastToolType = MotionEvent.TOOL_TYPE_FINGER;
    private float mLastPressure = 1.0f;
    private float mLastSize = 0.05f;
    private float mLastTouchMajor = 0.0f;
    private float mLastTouchMinor = 0.0f;

    private int mCurrentColor = Color.WHITE;
    private float mCurrentWidth = 6.0f;
    private int mShapePageCountBefore = -1;
    private Object mShapeLastObjBefore = null;
    private boolean mShapeTouchDown = false;
    private Runnable mPendingShapeWidthTask = null;

    private final Runnable mPauseRunnable = new Runnable() {
        @Override
        public void run() {
            onPauseDetected();
        }
    };

    public static synchronized SmartPenManager getInstance() {
        if (sInstance == null) {
            sInstance = new SmartPenManager();
        }
        return sInstance;
    }

    /**
     * PlainWhiteboardActivity.dispatchTouchEvent 에서 직접 호출되는 진입점 후크
     */
    public static boolean dispatchTouchEvent(final Activity activity, final MotionEvent ev) {
        if (activity == null || ev == null) return false;

        SmartPenManager mgr = SmartPenManager.getInstance();

        // 순정 레이어에 보정된 도형을 주입(Replay) 중인 경우 가로채지 않고 순정으로 직행
        if (mgr.mIsReplaying) {
            return forwardToStock(activity, ev);
        }

        // V1.3 올가미 툴 모드인 경우 올가미 영역 선택 우선 처리
        try {
            if (LassoCaptureManager.getInstance().handleTouch(activity, ev)) {
                return true;
            }
        } catch (Throwable t) {
            Log.e(TAG, "Error in LassoCaptureManager.handleTouch", t);
        }

        boolean intercepted = false;
        try {
            intercepted = mgr.handleTouch(activity, ev);
        } catch (Throwable t) {
            Log.e(TAG, "Error in SmartPenManager.handleTouch", t);
        }

        if (intercepted) {
            return true;
        }

        // V1.7 도형 툴 선 두께 슬라이더 연동: 일반 2D/3D 도형 + 손모양(스마트 도형 비동기 변환) 모두 지정한 두께를 즉시 적용!
        // (새 터치 시작 시 이전 예약 작업을 즉시 취소하고, 드래그 중에는 절대 리페인트하지 않아 이중 도형 생성 원천 차단!)
        try {
            int act = ev.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                mgr.mShapeTouchDown = true;
                if (mgr.mPendingShapeWidthTask != null) {
                    mgr.mHandler.removeCallbacks(mgr.mPendingShapeWidthTask);
                    mgr.mPendingShapeWidthTask = null;
                }
                View shapeBtn = ToolbarFitHelper.findViewByIdName(activity, "explore_edu_toolbar_shape");
                if (shapeBtn != null && shapeBtn.isSelected() && DietManager.getSavedShapeWidth() > 0f) {
                    mgr.mShapePageCountBefore = DietManager.getCurrentPageShapeCount(activity);
                    mgr.mShapeLastObjBefore = DietManager.getLastPageShape(activity);
                } else {
                    mgr.mShapePageCountBefore = -1;
                    mgr.mShapeLastObjBefore = null;
                }
            } else if (act == MotionEvent.ACTION_CANCEL) {
                mgr.mShapeTouchDown = false;
                mgr.mShapePageCountBefore = -1;
                mgr.mShapeLastObjBefore = null;
                if (mgr.mPendingShapeWidthTask != null) {
                    mgr.mHandler.removeCallbacks(mgr.mPendingShapeWidthTask);
                    mgr.mPendingShapeWidthTask = null;
                }
            } else if (act == MotionEvent.ACTION_UP) {
                mgr.mShapeTouchDown = false;
                if (mgr.mShapePageCountBefore >= 0) {
                    final int prevCount = mgr.mShapePageCountBefore;
                    final Object prevLast = mgr.mShapeLastObjBefore;
                    mgr.mShapePageCountBefore = -1;
                    mgr.mShapeLastObjBefore = null;
                    final Runnable applyTask = new Runnable() {
                        @Override
                        public void run() {
                            if (mgr.mShapeTouchDown) return; // 다음 도형 드래그 중이면 절대 실행 금지!
                            boolean applied = DietManager.applySavedWidthToNewShapes(activity, prevCount, prevLast);
                            if (applied && mgr.mPendingShapeWidthTask == this) {
                                // 일반 2D/3D 도형은 55ms에 즉시 적용 완료 -> 남은 예약(400ms/900ms) 즉시 취소!
                                mgr.mHandler.removeCallbacks(this);
                                mgr.mPendingShapeWidthTask = null;
                            }
                        }
                    };
                    mgr.mPendingShapeWidthTask = applyTask;
                    mgr.mHandler.postDelayed(applyTask, 55);
                    mgr.mHandler.postDelayed(applyTask, 400);
                    mgr.mHandler.postDelayed(applyTask, 900);
                }
            }
        } catch (Throwable ignored) {}

        return forwardToStock(activity, ev);
    }

    private static boolean forwardToStock(Activity activity, MotionEvent ev) {
        boolean handled = false;
        try {
            Window win = activity.getWindow();
            if (win != null) {
                handled = win.superDispatchTouchEvent(ev);
            }
        } catch (Throwable t) {
            Log.e(TAG, "Error in superDispatchTouchEvent", t);
        }

        if (!handled) {
            try {
                handled = activity.onTouchEvent(ev);
            } catch (Throwable ignored) {}
        }
        return handled;
    }

    private void ensureOverlay(Activity activity) {
        if (mOverlayView != null && mCurrentActivity == activity) return;

        mCurrentActivity = activity;
        try {
            ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
            if (mOverlayView != null && mOverlayView.getParent() != null) {
                ((ViewGroup) mOverlayView.getParent()).removeView(mOverlayView);
            }

            mOverlayView = new SmartPenOverlayView(activity);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
            decor.addView(mOverlayView, lp);
            DietManager.applyDiet(activity);
            Log.i(TAG, "Attached SmartPenOverlayView (preview-only) to DecorView + Applied V1.2 Diet");
        } catch (Throwable t) {
            Log.e(TAG, "Failed to attach SmartPenOverlayView", t);
        }
    }

    private boolean checkEraserOrNonWriteMode(Activity activity, MotionEvent ev) {
        // 1. 툴바의 지우개 버튼이 선택된 경우
        View eraserBtn = findToolbarButton(activity, "explore_edu_toolbar_eraser");
        if (eraserBtn != null && eraserBtn.isSelected()) {
            return true;
        }
        // 2. 툴바의 쓰기 버튼이 선택되지 않은 경우 (선택, 이동 등)
        View writeBtn = findToolbarButton(activity, "explore_edu_toolbar_write");
        if (writeBtn != null && !writeBtn.isSelected()) {
            return true;
        }
        // 3. 멀티터치(확대/축소/화면이동) 또는 지우개 툴타입/손바닥 지우개
        if (ev != null) {
            if (ev.getPointerCount() > 1) {
                return true;
            }
            int idx = ev.getActionIndex();
            if (idx >= 0 && idx < ev.getPointerCount()) {
                if (ev.getToolType(idx) == MotionEvent.TOOL_TYPE_ERASER) {
                    return true;
                }
                if (ev.getTouchMajor(idx) > 48.0f) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean handleTouch(Activity activity, MotionEvent ev) {
        ensureOverlay(activity);

        int action = ev.getActionMasked();

        switch (action) {
            case MotionEvent.ACTION_DOWN: {
                mActivePointerId = ev.getPointerId(0);
                mDownTime = ev.getDownTime();
                float x = ev.getX();
                float y = ev.getY();
                mStartX = mLastX = x;
                mStartY = mLastY = y;
                mPoints.clear();
                mPoints.add(new PointF(x, y));
                mRecognized = false;

                // 원본 터치 속성 저장
                mLastToolType = ev.getToolType(0);
                mLastPressure = ev.getPressure(0);
                mLastSize = ev.getSize(0);
                mLastTouchMajor = ev.getTouchMajor(0);
                mLastTouchMinor = ev.getTouchMinor(0);

                // 하단 툴바 영역 터치 시 제외 + V1.2 다이어트 팝업 스캔 예약
                if (mOverlayView != null && y > mOverlayView.getHeight() - 210) {
                    mIsTracking = false;
                    DietManager.schedulePopupDiet(activity);
                    return false;
                }

                // 쓰기 모드가 아니거나 지우개/손바닥인 경우 순정으로 그대로 통과
                if (checkEraserOrNonWriteMode(activity, ev)) {
                    mIsTracking = false;
                    return false;
                }

                // 형광펜 모드에서 팝업 색상표/컬러휠로 색을 바꾼 직후에도 반투명 HIGHLIGHTER + 3배 굵기 즉시 보장!
                if (QuickColorBarManager.getInstance().isHighlighterMode()) {
                    QuickColorBarManager.getInstance().onPopupColorPicked(activity);
                }

                queryStockPenInfo(activity);

                mIsTracking = true;
                if (mOverlayView != null) {
                    mOverlayView.setStrokeColor(mCurrentColor);
                    mOverlayView.setStrokeWidth(mCurrentWidth);
                }

                mHandler.removeCallbacks(mPauseRunnable);
                mHandler.postDelayed(mPauseRunnable, PAUSE_THRESHOLD_MS);
                return false;
            }

            case MotionEvent.ACTION_POINTER_DOWN: {
                // 두 손가락 이상(확대/축소/이동) 감지 시 즉시 스마트 펜 트래킹 취소
                mHandler.removeCallbacks(mPauseRunnable);
                mIsTracking = false;
                mRecognized = false;
                if (mOverlayView != null) {
                    mOverlayView.clearPreview();
                }
                return false;
            }

            case MotionEvent.ACTION_MOVE: {
                if (ev.getPointerCount() > 1 || checkEraserOrNonWriteMode(activity, ev)) {
                    mHandler.removeCallbacks(mPauseRunnable);
                    mIsTracking = false;
                    mRecognized = false;
                    if (mOverlayView != null) {
                        mOverlayView.clearPreview();
                    }
                    return false;
                }

                if (!mIsTracking) return false;

                int pointerIndex = ev.findPointerIndex(mActivePointerId);
                if (pointerIndex < 0) return false;

                float x = ev.getX(pointerIndex);
                float y = ev.getY(pointerIndex);
                mPoints.add(new PointF(x, y));

                // 도형 인식 후 드래그: 직선은 끝점 조절, 원은 위치 이동! (순정 전달 차단)
                if (mRecognized) {
                    if (mOverlayView != null) {
                        SmartPenOverlayView.ShapeType st = mOverlayView.getActiveType();
                        if (st == SmartPenOverlayView.ShapeType.LINE) {
                            mOverlayView.updateRecognizedLineEnd(x, y);
                        } else if (st == SmartPenOverlayView.ShapeType.CIRCLE || st == SmartPenOverlayView.ShapeType.ELLIPSE) {
                            mOverlayView.translateRecognizedCircle(x - mLastX, y - mLastY);
                        } else if (st == SmartPenOverlayView.ShapeType.POLYGON) {
                            mOverlayView.translateRecognizedPolygon(x - mLastX, y - mLastY);
                        } else if (st == SmartPenOverlayView.ShapeType.SPLINE) {
                            float dx = x - mLastX;
                            float dy = y - mLastY;
                            mOverlayView.translateRecognizedSpline(dx, dy);
                            for (int i = 0; i < mRecognizedSplinePoints.size(); i++) {
                                PointF pt = mRecognizedSplinePoints.get(i);
                                pt.x += dx;
                                pt.y += dy;
                            }
                        }
                    }
                    mLastX = x;
                    mLastY = y;
                    return true;
                }

                float dist = (float) Math.hypot(x - mLastX, y - mLastY);
                if (dist > 8.0f) {
                    mHandler.removeCallbacks(mPauseRunnable);
                    mHandler.postDelayed(mPauseRunnable, PAUSE_THRESHOLD_MS);
                    mLastX = x;
                    mLastY = y;
                }
                return false;
            }

            case MotionEvent.ACTION_UP: {
                mHandler.removeCallbacks(mPauseRunnable);

                if (mOverlayView != null && ev.getY() > mOverlayView.getHeight() - 210) {
                    DietManager.schedulePopupDiet(activity);
                }

                if (mRecognized && mOverlayView != null) {
                    SmartPenOverlayView.ShapeType finalType = mOverlayView.getActiveType();
                    float[] polyCorners = (finalType == SmartPenOverlayView.ShapeType.POLYGON && mOverlayView.getPolyCorners() != null)
                            ? mOverlayView.getPolyCorners().clone() : null;
                    List<PointF> finalPts = (polyCorners == null) ? buildFinalReplayPoints() : null;
                    // 2. 임시 프리뷰 즉시 제거
                    mOverlayView.clearPreview();
                    mRecognized = false;
                    mIsTracking = false;
                    // 3. 순정 칠판 판서 레이어에 합체:
                    //    - 다각형(삼각형/사각형): 각 변을 독립 직선 획으로 주입해 모서리가 둥글게 뭉개지지 않고 칼같이 각지게 완성!
                    //    - 직선/원/스플라인: 단일 정밀 획으로 주입
                    if (polyCorners != null && polyCorners.length >= 6) {
                        replayPolygonEdgesToStock(activity, polyCorners);
                    } else if (finalPts != null && finalPts.size() >= 2) {
                        replayStrokeToStock(activity, finalPts);
                    }
                    if (QuickColorBarManager.getInstance().isHighlighterMode()) {
                        final Activity actRef = activity;
                        mHandler.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                ToolbarFitHelper.forceRepaintWhiteboard(actRef);
                            }
                        }, 75);
                    }
                    return true;
                }

                // 형광펜 모드에서 실제 획(3포인트 이상) 필기 종료 직후에만 벡터 재렌더링으로 세그먼트 금(이음새) 제거 (단순 탭 번쩍임 방지)
                if (mIsTracking && mPoints.size() >= 3 && QuickColorBarManager.getInstance().isHighlighterMode()) {
                    final Activity actRef = activity;
                    mHandler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            ToolbarFitHelper.forceRepaintWhiteboard(actRef);
                        }
                    }, 75);
                }

                // V1.7: '선택' 툴로 PDF 링크 / QR코드를 짧게 탭하면 연결 확인 팝업 실행
                if (mOverlayView != null && ev.getY() < mOverlayView.getHeight() - 210
                        && ev.getPointerCount() == 1
                        && (ev.getEventTime() - mDownTime) < 450L
                        && Math.hypot(ev.getX() - mStartX, ev.getY() - mStartY) < 28.0f) {
                    View selectBtn = ToolbarFitHelper.findViewByIdName(activity, "explore_edu_toolbar_choice");
                    if (selectBtn != null && selectBtn.isSelected()) {
                        PdfLinkQrManager.getInstance().handleSelectTap(activity, ev.getX(), ev.getY());
                    }
                }

                mIsTracking = false;
                mRecognized = false;
                return false;
            }

            case MotionEvent.ACTION_CANCEL: {
                mHandler.removeCallbacks(mPauseRunnable);
                if (mOverlayView != null) {
                    mOverlayView.clearPreview();
                }
                mIsTracking = false;
                mRecognized = false;
                return false;
            }
        }
        return false;
    }

    /**
     * 일반 판서 획으로 그릴 때 겹침이나 어긋남이 없는 정밀 원주 좌표 생성:
     * - 오버랩 없이 정확히 0° → 360° 1바퀴만 생성 (두 번 겹쳐 그려지는 현상 0%)
     * - 시작 직후 0.5° 접선 가이드 포인트를 두어 순정 엔진의 첫 점 스무딩 지연으로 인한 어긋남 방지
     * - 마지막 점(360°)을 시작점(0°)과 소수점까지 완전히 동일한 좌표로 닫음
     */
    private List<PointF> buildCircleReplayPoints(float cx, float cy, float r) {
        List<PointF> pts = new ArrayList<PointF>();
        int steps = 120; // 3도 간격의 초고밀도 균일 원주
        float startX = cx + r;
        float startY = cy;
        pts.add(new PointF(startX, startY));
        // 시작 접선 방향 안정화 포인트 (0.5도)
        double leadAngle = Math.toRadians(0.5);
        pts.add(new PointF(
                cx + (float) (r * Math.cos(leadAngle)),
                cy + (float) (r * Math.sin(leadAngle))
        ));
        for (int i = 1; i < steps; i++) {
            double angle = 2.0 * Math.PI * i / steps;
            pts.add(new PointF(
                    cx + (float) (r * Math.cos(angle)),
                    cy + (float) (r * Math.sin(angle))
            ));
        }
        // 끝점을 시작점과 완벽히 동일한 좌표로 닫음 (오버랩 없음!)
        pts.add(new PointF(startX, startY));
        return pts;
    }

    /**
     * 일반 판서 획으로 그릴 때 겹침이나 어긋남이 없는 정밀 회전 타원 좌표 생성:
     * - 0° → 360° 1바퀴만 생성 + 0.5° 접선 가이드 포인트로 시작/끝 이음새 어긋남 0%
     */
    private List<PointF> buildEllipseReplayPoints(float cx, float cy, float rx, float ry, float angleRad) {
        List<PointF> pts = new ArrayList<PointF>();
        int steps = 120;
        double cosT = Math.cos(angleRad);
        double sinT = Math.sin(angleRad);
        float startX = cx + (float) (rx * cosT);
        float startY = cy + (float) (rx * sinT);
        pts.add(new PointF(startX, startY));

        double leadAngle = Math.toRadians(0.5);
        double lx = rx * Math.cos(leadAngle);
        double ly = ry * Math.sin(leadAngle);
        pts.add(new PointF(
                cx + (float) (lx * cosT - ly * sinT),
                cy + (float) (lx * sinT + ly * cosT)
        ));

        for (int i = 1; i < steps; i++) {
            double angle = 2.0 * Math.PI * i / steps;
            double px = rx * Math.cos(angle);
            double py = ry * Math.sin(angle);
            pts.add(new PointF(
                    cx + (float) (px * cosT - py * sinT),
                    cy + (float) (px * sinT + py * cosT)
            ));
        }
        pts.add(new PointF(startX, startY));
        return pts;
    }

    /**
     * 삼각형/사각형의 각 변을 독립 직선 획으로 순정 판서 레이어에 순차 주입합니다.
     * - 한 획에 이어 그릴 때 발생하는 순정 베지어 스무딩의 모서리 둥글림을 100% 제거해
     *   자 대고 그은 것처럼 날카로운 각진 꼭짓점을 만듭니다.
     */
    private void replayPolygonEdgesToStock(Activity activity, float[] corners) {
        if (activity == null || corners == null || corners.length < 6) return;
        int n = corners.length / 2;
        for (int i = 0; i < n; i++) {
            float ax = corners[i * 2];
            float ay = corners[i * 2 + 1];
            int nxt = (i + 1) % n;
            float bx = corners[nxt * 2];
            float by = corners[nxt * 2 + 1];
            float edgeLen = (float) Math.hypot(bx - ax, by - ay);
            int steps = Math.max(8, Math.min(48, (int) (edgeLen / 12.0f)));
            List<PointF> edgePts = new ArrayList<PointF>(steps + 1);
            for (int s = 0; s <= steps; s++) {
                float t = (float) s / steps;
                edgePts.add(new PointF(ax + (bx - ax) * t, ay + (by - ay) * t));
            }
            replayStrokeToStock(activity, edgePts);
        }
    }

    /**
     * 확정된 도형(직선/원/삼각형/사각형/스플라인)을 순정 판서 레이어에 주입할 정밀 좌표 리스트로 변환합니다.
     */
    private List<PointF> buildFinalReplayPoints() {
        List<PointF> pts = new ArrayList<PointF>();
        if (mOverlayView == null) return pts;

        SmartPenOverlayView.ShapeType type = mOverlayView.getActiveType();
        if (type == SmartPenOverlayView.ShapeType.LINE) {
            float ax = mOverlayView.getLineAx();
            float ay = mOverlayView.getLineAy();
            float bx = mOverlayView.getLineBx();
            float by = mOverlayView.getLineBy();
            float len = (float) Math.hypot(bx - ax, by - ay);
            int steps = Math.max(8, Math.min(60, (int) (len / 14.0f)));
            for (int i = 0; i <= steps; i++) {
                float t = (float) i / steps;
                pts.add(new PointF(ax + (bx - ax) * t, ay + (by - ay) * t));
            }
        } else if (type == SmartPenOverlayView.ShapeType.CIRCLE) {
            pts.addAll(buildCircleReplayPoints(
                    mOverlayView.getCircleCx(),
                    mOverlayView.getCircleCy(),
                    mOverlayView.getCircleR()
            ));
        } else if (type == SmartPenOverlayView.ShapeType.ELLIPSE) {
            pts.addAll(buildEllipseReplayPoints(
                    mOverlayView.getCircleCx(),
                    mOverlayView.getCircleCy(),
                    mOverlayView.getEllipseRx(),
                    mOverlayView.getEllipseRy(),
                    mOverlayView.getEllipseAngleRad()
            ));
        } else if (type == SmartPenOverlayView.ShapeType.SPLINE) {
            pts.addAll(mRecognizedSplinePoints);
        }
        return pts;
    }

    /**
     * 보정된 정밀 좌표 시퀀스를 순정 칠판(WhiteboardView)에 직접 주입하여
     * 순정 판서 레이어와 100% 하나로 합칩니다.
     */
    private void replayStrokeToStock(Activity activity, List<PointF> pts) {
        if (activity == null || pts == null || pts.size() < 2) return;
        Window win = activity.getWindow();
        if (win == null) return;

        mIsReplaying = true;
        try {
            long baseTime = SystemClock.uptimeMillis();

            MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[1];
            props[0] = new MotionEvent.PointerProperties();
            props[0].id = 0;
            props[0].toolType = (mLastToolType == MotionEvent.TOOL_TYPE_ERASER)
                    ? MotionEvent.TOOL_TYPE_FINGER : mLastToolType;

            MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[1];
            coords[0] = new MotionEvent.PointerCoords();
            coords[0].pressure = (mLastPressure > 0f) ? mLastPressure : 1.0f;
            coords[0].size = (mLastSize > 0f) ? mLastSize : 0.05f;
            // 손바닥 지우개로 오인되지 않도록 touchMajor 안전 상한 적용
            coords[0].touchMajor = Math.min(mLastTouchMajor, 25.0f);
            coords[0].touchMinor = Math.min(mLastTouchMinor, 25.0f);

            // 1. ACTION_DOWN
            PointF p0 = pts.get(0);
            coords[0].x = p0.x;
            coords[0].y = p0.y;
            MotionEvent downEv = MotionEvent.obtain(
                    baseTime, baseTime, MotionEvent.ACTION_DOWN,
                    1, props, coords, 0, 0, 1.0f, 1.0f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0
            );
            win.superDispatchTouchEvent(downEv);
            downEv.recycle();

            // 2. ACTION_MOVE (일정한 6ms 간격으로 균일하게 재생하여 고속 예측 튕김/이음새 어긋남 방지)
            long t = baseTime;
            for (int i = 1; i < pts.size(); i++) {
                t += 6;
                PointF pi = pts.get(i);
                coords[0].x = pi.x;
                coords[0].y = pi.y;
                MotionEvent moveEv = MotionEvent.obtain(
                        baseTime, t, MotionEvent.ACTION_MOVE,
                        1, props, coords, 0, 0, 1.0f, 1.0f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0
                );
                win.superDispatchTouchEvent(moveEv);
                moveEv.recycle();
            }

            // 3. 마지막 점 정착용 MOVE + ACTION_UP (순정 레이어에 정식 커밋!)
            t += 6;
            PointF pLast = pts.get(pts.size() - 1);
            coords[0].x = pLast.x;
            coords[0].y = pLast.y;
            MotionEvent settleEv = MotionEvent.obtain(
                    baseTime, t, MotionEvent.ACTION_MOVE,
                    1, props, coords, 0, 0, 1.0f, 1.0f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0
            );
            win.superDispatchTouchEvent(settleEv);
            settleEv.recycle();

            t += 6;
            MotionEvent upEv = MotionEvent.obtain(
                    baseTime, t, MotionEvent.ACTION_UP,
                    1, props, coords, 0, 0, 1.0f, 1.0f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0
            );
            win.superDispatchTouchEvent(upEv);
            upEv.recycle();
        } catch (Throwable err) {
            Log.e(TAG, "Error in replayStrokeToStock", err);
        } finally {
            mIsReplaying = false;
        }
    }

    /**
     * 손을 멈췄을 때(Hold ~280ms) 도형 인식 및 원래 선 소거
     */
    private void onPauseDetected() {
        if (!mIsTracking || mPoints.size() < 4 || mOverlayView == null || mCurrentActivity == null) return;

        int count = mPoints.size();
        float[] raw = new float[count * 2];
        for (int i = 0; i < count; i++) {
            PointF pt = mPoints.get(i);
            raw[i * 2] = pt.x;
            raw[i * 2 + 1] = pt.y;
        }

        float scale = 1.0f;
        float sx = raw[0], sy = raw[1];
        float ex = raw[(count - 1) * 2], ey = raw[(count - 1) * 2 + 1];
        float closureDist = (float) Math.hypot(ex - sx, ey - sy);

        // 1. 닫힌 도형(삼각형 / 사각형 / 원) 검출
        InkShapeRecognizer.Shape closedShape = InkShapeRecognizer.detectClosed(raw, count, scale);
        if (closedShape != null
                && (closedShape.kind == InkShapeRecognizer.Kind.TRIANGLE
                    || closedShape.kind == InkShapeRecognizer.Kind.RECTANGLE)
                && closedShape.corners != null && closedShape.corners.length >= 6) {
            discardStockStroke(mCurrentActivity);
            mOverlayView.setStrokeColor(mCurrentColor);
            mOverlayView.setStrokeWidth(mCurrentWidth);
            mOverlayView.showRecognizedPolygon(closedShape.corners);
            mRecognized = true;
            String label = (closedShape.kind == InkShapeRecognizer.Kind.TRIANGLE)
                    ? "🔺 삼각형 자동 완성" : "⬜ 사각형 자동 완성";
            Log.i(TAG, "SmartPen recognized " + closedShape.kind
                    + " (" + (closedShape.corners.length / 2) + " corners, err=" + closedShape.confidence + ")");
            showToast(mCurrentActivity, label);
            return;
        }

        if (closedShape != null && closedShape.kind == InkShapeRecognizer.Kind.ELLIPSE) {
            if (closedShape.radiusY > 15.0f) {
                discardStockStroke(mCurrentActivity);
                mOverlayView.setStrokeColor(mCurrentColor);
                mOverlayView.setStrokeWidth(mCurrentWidth);
                mOverlayView.showRecognizedEllipse(
                        closedShape.centerX, closedShape.centerY,
                        closedShape.radiusX, closedShape.radiusY, closedShape.angleRad);
                mRecognized = true;
                Log.i(TAG, "SmartPen recognized ELLIPSE rx=" + closedShape.radiusX
                        + " ry=" + closedShape.radiusY + " deg=" + Math.toDegrees(closedShape.angleRad)
                        + " err=" + closedShape.confidence);
                showToast(mCurrentActivity, "⬭ 타원 자동 완성");
                return;
            }
        }

        if (closedShape != null && closedShape.kind == InkShapeRecognizer.Kind.CIRCLE) {
            if (closedShape.radius > 15.0f) {
                discardStockStroke(mCurrentActivity);
                mOverlayView.setStrokeColor(mCurrentColor);
                mOverlayView.setStrokeWidth(mCurrentWidth);
                mOverlayView.showRecognizedCircle(closedShape.centerX, closedShape.centerY, closedShape.radius);
                mRecognized = true;
                Log.i(TAG, "SmartPen recognized CIRCLE r=" + closedShape.radius
                        + " err=" + closedShape.confidence);
                showToast(mCurrentActivity, "⭕ 원 자동 완성");
                return;
            }
        }

        if (closedShape == null && count >= 10 && closureDist < 85.0f) {
            InkShapeRecognizer.Shape fallback = InkShapeRecognizer.fitFallbackCircleOrEllipse(raw, count);
            if (fallback != null) {
                discardStockStroke(mCurrentActivity);
                mOverlayView.setStrokeColor(mCurrentColor);
                mOverlayView.setStrokeWidth(mCurrentWidth);
                if (fallback.kind == InkShapeRecognizer.Kind.ELLIPSE) {
                    mOverlayView.showRecognizedEllipse(
                            fallback.centerX, fallback.centerY,
                            fallback.radiusX, fallback.radiusY, fallback.angleRad);
                    mRecognized = true;
                    showToast(mCurrentActivity, "⬭ 타원 자동 완성");
                } else {
                    mOverlayView.showRecognizedCircle(fallback.centerX, fallback.centerY, fallback.radius);
                    mRecognized = true;
                    showToast(mCurrentActivity, "⭕ 원 자동 완성");
                }
                return;
            }
        }

        // 2. 직선(Line) 검출: 궤적이 직선에 가까운 경우
        if (InkShapeRecognizer.looksStraight(raw, count, scale)) {
            discardStockStroke(mCurrentActivity);
            mOverlayView.setStrokeColor(mCurrentColor);
            mOverlayView.setStrokeWidth(mCurrentWidth);
            mOverlayView.showRecognizedLine(sx, sy, ex, ey);
            mRecognized = true;
            showToast(mCurrentActivity, "📏 직선 자동 보정");
            return;
        }

        // 3. 수축 없는 극강 부드러운 스플라인 곡선 (Taubin λ|μ + Catmull-Rom)
        if (count >= 6) {
            mRecognizedSplinePoints.clear();
            Path splinePath = buildVolumePreservingSpline(raw, count, mRecognizedSplinePoints);
            discardStockStroke(mCurrentActivity);
            mOverlayView.setStrokeColor(mCurrentColor);
            mOverlayView.setStrokeWidth(mCurrentWidth);
            mOverlayView.showRecognizedSpline(splinePath);
            mRecognized = true;
            showToast(mCurrentActivity, "〰️ 스플라인 곡선 보정");
        }
    }

    /**
     * 궤적의 폭/진폭(크기)을 유지하면서 극도로 부드럽게 만드는 스플라인 생성기:
     * 1) 아크 길이 균등 리샘플링 (간격 ~38px, 6~18개 제어점) -> 잔떨림 제거 + 형태 디테일 보존
     * 2) Taubin λ|μ 수축 방지 스무딩 (10회 반복: λ=+0.45, μ=-0.47) -> 궤적이 줄어들지 않고 매끄럽게 정제
     * 3) Catmull-Rom 큐빅 스플라인 보간 -> 제어점을 부드럽게 통과하여 원래 궤적 크기 그대로 유지
     */
    private static Path buildVolumePreservingSpline(float[] raw, int count, List<PointF> outPoints) {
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

    /**
     * 순정 앱의 현재 진행 중인 획을 취소하고 프론트버퍼 및 커밋된 원래 획을 동기식으로 소거합니다.
     */
    private void discardStockStroke(final Activity activity) {
        if (activity == null) return;
        try {
            View wbView = null;
            int offsetX = 0;
            int offsetY = 0;
            try {
                Field f = activity.getClass().getDeclaredField("c");
                f.setAccessible(true);
                wbView = (View) f.get(activity);
                if (wbView != null) {
                    int[] loc = new int[2];
                    wbView.getLocationInWindow(loc);
                    offsetX = loc[0];
                    offsetY = loc[1];
                }
            } catch (Throwable ignored) {}

            // 1. 순정 앱에 정확한 WhiteboardView 기준 좌표로 ACTION_CANCEL 주입
            long now = SystemClock.uptimeMillis();
            long downTime = (mDownTime > 0) ? mDownTime : now;
            float cancelX = mLastX - offsetX;
            float cancelY = mLastY - offsetY;
            MotionEvent cancelEv = MotionEvent.obtain(downTime, now, MotionEvent.ACTION_CANCEL, cancelX, cancelY, 0);
            Window win = activity.getWindow();
            if (win != null) {
                win.superDispatchTouchEvent(cancelEv);
            }
            cancelEv.recycle();

            // 2. 하드웨어 가속기 프론트버퍼 즉각 소거
            try {
                Class<?> cvtClass = Class.forName("com.seewo.easinote.accelerator.base.CvtRenderNativeInterface");
                Method cleanMethod = cvtClass.getMethod("clean", Rect.class);
                cleanMethod.invoke(null, (Object) null);
            } catch (Throwable ignored) {}

            // 3. 순정 WhiteboardView 새로고침
            if (wbView != null) {
                wbView.invalidate();
                wbView.postInvalidate();
            }

            // 4. 순정 실행 취소(Undo) 동기 실행 -> 원래 삐뚤빼뚤한 획 완벽 제거
            View undoBtn = findToolbarButton(activity, "explore_edu_toolbar_back", "explore_edu_toolbar_undo");
            if (undoBtn != null) {
                undoBtn.performClick();
            }
        } catch (Throwable t) {
            Log.e(TAG, "Error in discardStockStroke", t);
        }
    }

    private void queryStockPenInfo(Activity activity) {
        try {
            Object penObj = null;

            try {
                Field f = activity.getClass().getDeclaredField("e");
                f.setAccessible(true);
                Object presenterOrView = f.get(activity);
                if (presenterOrView != null) {
                    Method m = presenterOrView.getClass().getMethod("getPen");
                    penObj = m.invoke(presenterOrView);
                }
            } catch (Throwable ignored) {}

            if (penObj == null) {
                View root = activity.getWindow().getDecorView();
                penObj = findPenFromToolbar(root);
            }

            if (penObj != null) {
                try {
                    Method mColor = penObj.getClass().getMethod("getColor");
                    int c = (Integer) mColor.invoke(penObj);
                    if (c != 0 && c != Color.TRANSPARENT) {
                        mCurrentColor = c;
                    }
                } catch (Throwable ignored) {}

                try {
                    Method mWidth = penObj.getClass().getMethod("getWidth");
                    float w = (Float) mWidth.invoke(penObj);
                    if (w > 0.5f) {
                        mCurrentWidth = w;
                    }
                } catch (Throwable ignored) {}
                return;
            }
        } catch (Throwable t) {
            Log.e(TAG, "Error in queryStockPenInfo", t);
        }

        mCurrentColor = Color.WHITE;
        mCurrentWidth = 6.0f;
    }

    private static Object findPenFromToolbar(View root) {
        if (root == null) return null;
        if ("ToolbarView".equals(root.getClass().getSimpleName())) {
            try {
                Method m = root.getClass().getMethod("getPen");
                return m.invoke(root);
            } catch (Throwable ignored) {}
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                Object res = findPenFromToolbar(vg.getChildAt(i));
                if (res != null) return res;
            }
        }
        return null;
    }

    private static View findToolbarButton(Activity activity, String... idNames) {
        if (activity == null) return null;
        for (String idName : idNames) {
            try {
                int resId = activity.getResources().getIdentifier(idName, "id", "com.seewo.easinote");
                if (resId == 0) {
                    resId = activity.getResources().getIdentifier(idName, "id", activity.getPackageName());
                }
                if (resId != 0) {
                    View v = activity.findViewById(resId);
                    if (v != null) return v;
                }
            } catch (Throwable ignored) {}
        }

        try {
            View root = activity.getWindow().getDecorView();
            return searchViewTreeForId(root, idNames);
        } catch (Throwable ignored) {}
        return null;
    }

    private static View searchViewTreeForId(View root, String... idNames) {
        if (root == null) return null;
        int id = root.getId();
        if (id != View.NO_ID) {
            try {
                String entryName = root.getResources().getResourceEntryName(id);
                for (String target : idNames) {
                    if (target.equals(entryName)) {
                        return root;
                    }
                }
            } catch (Throwable ignored) {}
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View res = searchViewTreeForId(vg.getChildAt(i), idNames);
                if (res != null) return res;
            }
        }
        return null;
    }

    private static void showToast(final Activity activity, final String msg) {
        if (activity == null) return;
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    ToolbarFitHelper.showTopToast(activity, msg);
                } catch (Throwable ignored) {}
            }
        });
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/SmartPenOverlayView.java` (173 lines)

```java
package kr.hs.gnflhs.whiteboard;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/**
 * GNFL NOTE V1.1 - 스마트 펜 프리뷰 오버레이 뷰
 * 
 * 펜으로 드래그하다 멈춘 순간부터 손을 떼기 전까지만 보정된 도형(직선/원/스플라인)의
 * 실시간 미리보기를 표시합니다. 손을 떼면 이 프리뷰는 즉시 사라지고
 * 순정 칠판 레이어에 진짜 판서 객체로 직접 합쳐집니다.
 */
public class SmartPenOverlayView extends View {
    public enum ShapeType { NONE, LINE, CIRCLE, ELLIPSE, POLYGON, SPLINE }

    private final Paint mPaint;
    private ShapeType mActiveType = ShapeType.NONE;
    private float mLineAx, mLineAy, mLineBx, mLineBy;
    private float mCircleCx, mCircleCy, mCircleR;
    private float mEllipseRx, mEllipseRy, mEllipseAngleRad;
    private final RectF mEllipseRect = new RectF();
    private float[] mPolyCorners = null;
    private Path mActiveSplinePath = null;

    public SmartPenOverlayView(Context context) {
        super(context);
        mPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        mPaint.setColor(Color.WHITE);
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeCap(Paint.Cap.ROUND);
        mPaint.setStrokeJoin(Paint.Join.ROUND);
        mPaint.setStrokeWidth(6.0f);
    }

    public void setStrokeColor(int color) {
        if (color == 0 || color == Color.TRANSPARENT) {
            color = Color.WHITE;
        }
        mPaint.setColor(color);
    }

    public void setStrokeWidth(float width) {
        mPaint.setStrokeWidth(Math.max(3.0f, width));
    }

    public void showRecognizedLine(float ax, float ay, float bx, float by) {
        mActiveType = ShapeType.LINE;
        mLineAx = ax; mLineAy = ay;
        mLineBx = bx; mLineBy = by;
        mActiveSplinePath = null;
        postInvalidate();
    }

    public void updateRecognizedLineEnd(float bx, float by) {
        if (mActiveType == ShapeType.LINE) {
            mLineBx = bx; mLineBy = by;
            postInvalidate();
        }
    }

    public void showRecognizedCircle(float cx, float cy, float r) {
        mActiveType = ShapeType.CIRCLE;
        mCircleCx = cx; mCircleCy = cy;
        mCircleR = r;
        mActiveSplinePath = null;
        postInvalidate();
    }

    public void showRecognizedEllipse(float cx, float cy, float rx, float ry, float angleRad) {
        mActiveType = ShapeType.ELLIPSE;
        mCircleCx = cx; mCircleCy = cy;
        mEllipseRx = rx; mEllipseRy = ry;
        mEllipseAngleRad = angleRad;
        mActiveSplinePath = null;
        postInvalidate();
    }

    public void translateRecognizedCircle(float dx, float dy) {
        if (mActiveType == ShapeType.CIRCLE || mActiveType == ShapeType.ELLIPSE) {
            mCircleCx += dx;
            mCircleCy += dy;
            postInvalidate();
        }
    }

    public void showRecognizedPolygon(float[] corners) {
        if (corners == null || corners.length < 6) return;
        mActiveType = ShapeType.POLYGON;
        mPolyCorners = corners.clone();
        mActiveSplinePath = null;
        postInvalidate();
    }

    public void translateRecognizedPolygon(float dx, float dy) {
        if (mActiveType == ShapeType.POLYGON && mPolyCorners != null) {
            for (int i = 0; i < mPolyCorners.length; i += 2) {
                mPolyCorners[i] += dx;
                mPolyCorners[i + 1] += dy;
            }
            postInvalidate();
        }
    }

    public void showRecognizedSpline(Path splinePath) {
        mActiveType = ShapeType.SPLINE;
        mActiveSplinePath = new Path(splinePath);
        mPolyCorners = null;
        postInvalidate();
    }

    public void translateRecognizedSpline(float dx, float dy) {
        if (mActiveType == ShapeType.SPLINE && mActiveSplinePath != null) {
            mActiveSplinePath.offset(dx, dy);
            postInvalidate();
        }
    }

    public void clearPreview() {
        mActiveType = ShapeType.NONE;
        mActiveSplinePath = null;
        mPolyCorners = null;
        postInvalidate();
    }

    public ShapeType getActiveType() {
        return mActiveType;
    }

    public float getLineAx() { return mLineAx; }
    public float getLineAy() { return mLineAy; }
    public float getLineBx() { return mLineBx; }
    public float getLineBy() { return mLineBy; }
    public float getCircleCx() { return mCircleCx; }
    public float getCircleCy() { return mCircleCy; }
    public float getCircleR() { return mCircleR; }
    public float getEllipseRx() { return mEllipseRx; }
    public float getEllipseRy() { return mEllipseRy; }
    public float getEllipseAngleRad() { return mEllipseAngleRad; }
    public float[] getPolyCorners() { return mPolyCorners; }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (mActiveType == ShapeType.LINE) {
            canvas.drawLine(mLineAx, mLineAy, mLineBx, mLineBy, mPaint);
        } else if (mActiveType == ShapeType.CIRCLE) {
            canvas.drawCircle(mCircleCx, mCircleCy, mCircleR, mPaint);
        } else if (mActiveType == ShapeType.ELLIPSE) {
            canvas.save();
            canvas.translate(mCircleCx, mCircleCy);
            canvas.rotate((float) Math.toDegrees(mEllipseAngleRad));
            mEllipseRect.set(-mEllipseRx, -mEllipseRy, mEllipseRx, mEllipseRy);
            canvas.drawOval(mEllipseRect, mPaint);
            canvas.restore();
        } else if (mActiveType == ShapeType.POLYGON && mPolyCorners != null && mPolyCorners.length >= 6) {
            Paint.Join prevJoin = mPaint.getStrokeJoin();
            mPaint.setStrokeJoin(Paint.Join.MITER);
            mPaint.setStrokeMiter(10f);
            Path p = new Path();
            p.moveTo(mPolyCorners[0], mPolyCorners[1]);
            for (int i = 2; i < mPolyCorners.length; i += 2) {
                p.lineTo(mPolyCorners[i], mPolyCorners[i + 1]);
            }
            p.close();
            canvas.drawPath(p, mPaint);
            mPaint.setStrokeJoin(prevJoin);
        } else if (mActiveType == ShapeType.SPLINE && mActiveSplinePath != null) {
            canvas.drawPath(mActiveSplinePath, mPaint);
        }
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/SmartPenRecognizer.java` (49 lines)

```java
package kr.hs.gnflhs.whiteboard;

/**
 * v2.9.0: 스마트 빠른펜의 '멈춤 시' 분류기. Android 의존성 없음.
 *
 * 중요: 이 계산은 터치 MOVE나 프레임 렌더링이 아니라 pause Runnable에서만 호출한다.
 * 기본값 OFF에서 기존 빠른펜의 64-segment bitmap/tip-prediction 경로를 변경하지 않는다.
 */
final class SmartPenRecognizer {
    enum Action { NONE, LINE, CLOSED, CURVE }

    private SmartPenRecognizer() { }

    static int clampPause(int millis) {
        return Math.max(300, Math.min(600, ((millis + 50) / 100) * 100));
    }

    static Action classify(float[] xy, int count, float zoom) {
        if (xy == null || count < 4 || xy.length < count * 2 || zoom <= 0f)
            return Action.NONE;
        // 닫힌 도형 판단은 직선/곡선보다 먼저 한다. 글씨 O/0에는
        // InkShapeRecognizer의 최소 크기 및 둘레 필터가 적용된다.
        if (InkShapeRecognizer.detectClosed(xy, count, zoom) != null)
            return Action.CLOSED;
        if (InkShapeRecognizer.looksStraight(xy, count, zoom))
            return Action.LINE;
        // 작은 글씨·숫자의 획은 정지해도 원본을 건드리지 않는다.
        if (count < 9) return Action.NONE;
        float x0=xy[0],y0=xy[1];
        float minX=x0,maxX=x0,minY=y0,maxY=y0;
        float length=0f;
        float previousX=x0,previousY=y0;
        for (int i=1;i<count;i++) {
            float x=xy[i*2],y=xy[i*2+1];
            minX=Math.min(minX,x); maxX=Math.max(maxX,x);
            minY=Math.min(minY,y); maxY=Math.max(maxY,y);
            length+=(float)Math.hypot(x-previousX,y-previousY);
            previousX=x; previousY=y;
        }
        float span=(float)Math.hypot(maxX-minX,maxY-minY)*zoom;
        return span >= 76f && length*zoom >= 105f ? Action.CURVE : Action.NONE;
    }

    /** 직선 전체 평행 이동: 두 끝점을 동일 벡터만큼 이동시켜 기울기/길이를 유지한다. */
    static float[] translateLine(float ax, float ay, float bx, float by,
                                 float dx, float dy) {
        return new float[]{ax+dx,ay+dy,bx+dx,by+dy};
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/StrokeEditHistory.java` (118 lines)

```java
package kr.hs.gnflhs.whiteboard;

import java.util.ArrayList;
import java.util.List;

/**
 * [v2.20.0] 화면 비트맵을 복사하지 않는 되돌리기/다시 실행 모델.
 *
 * - 한 Stroke를 추가할 때는 참조만 기록한다.
 * - 획 지우개(Stroke Eraser)로 삭제된 Stroke 목록을 기록 -> 실행 취소 시 원래대로 복구.
 * - 전체삭제는 화면의 모든 Stroke 참조를 한 묶음으로 기록한다.
 * - 전체삭제 -> 실행취소 한 번으로 전체 복원, 다시 실행하면 다시 삭제.
 * - 두 작업 사이의 필기·지우개 획 이력도 순서대로 유지한다.
 * - PDF 페이지 이동 시 호출자가 reset() 한다.
 * 모든 호출은 UI 스레드에서 직렬 실행해야 한다.
 */
final class StrokeEditHistory<T> {
    private static final class Edit<T> {
        final T added;
        final ArrayList<T> cleared;
        final ArrayList<T> removed;
        private Edit(T added, ArrayList<T> cleared, ArrayList<T> removed) {
            this.added = added;
            this.cleared = cleared;
            this.removed = removed;
        }
        static <T> Edit<T> add(T item) { return new Edit<>(item, null, null); }
        static <T> Edit<T> clear(ArrayList<T> items) { return new Edit<>(null, items, null); }
        static <T> Edit<T> remove(ArrayList<T> items) { return new Edit<>(null, null, items); }
        boolean isClear() { return cleared != null; }
        boolean isRemove() { return removed != null; }
    }

    private final ArrayList<Edit<T>> undo = new ArrayList<>();
    private final ArrayList<Edit<T>> redo = new ArrayList<>();

    /** v2.11 올가미 작업의 체크포인트. 이력 항목은 불변이므로 리스트만 복제한다. */
    static final class Snapshot<T> {
        final ArrayList<Edit<T>> undo, redo;
        Snapshot(ArrayList<Edit<T>> undo, ArrayList<Edit<T>> redo) {
            this.undo = undo;
            this.redo = redo;
        }
    }

    Snapshot<T> snapshot() {
        return new Snapshot<>(new ArrayList<>(undo), new ArrayList<>(redo));
    }
    void restore(Snapshot<T> checkpoint) {
        if (checkpoint == null) return;
        undo.clear(); undo.addAll(checkpoint.undo);
        redo.clear(); redo.addAll(checkpoint.redo);
    }

    void reset() { undo.clear(); redo.clear(); }

    /** 새로운 획이 그려지면 이전 '다시 실행' 기록은 무효가 된다. */
    void recordAdd(T stroke) {
        undo.add(Edit.add(stroke));
        redo.clear();
    }

    /** 현재 화면의 획들을 메모리에 참조만 남긴다. */
    boolean recordClear(List<T> current) {
        if (current.isEmpty()) return false;
        undo.add(Edit.clear(new ArrayList<>(current)));
        redo.clear();
        return true;
    }

    /** 획 지우개로 삭제된 획들을 기록하여 실행 취소로 복원 가능하게 한다. */
    boolean recordRemove(List<T> removedList) {
        if (removedList == null || removedList.isEmpty()) return false;
        undo.add(Edit.remove(new ArrayList<>(removedList)));
        redo.clear();
        return true;
    }

    boolean undo(List<T> current) {
        if (undo.isEmpty()) return false;
        Edit<T> step = undo.remove(undo.size() - 1);
        if (step.isClear()) {
            current.clear();
            current.addAll(step.cleared);
        } else if (step.isRemove()) {
            current.addAll(step.removed);
        } else if (!current.isEmpty()) {
            current.remove(current.size() - 1);
        }
        redo.add(step);
        return true;
    }

    boolean redo(List<T> current) {
        if (redo.isEmpty()) return false;
        Edit<T> step = redo.remove(redo.size() - 1);
        if (step.isClear()) {
            current.clear();
        } else if (step.isRemove()) {
            current.removeAll(step.removed);
        } else if (step.added != null) {
            current.add(step.added);
        }
        undo.add(step);
        return true;
    }

    /** 기존 올가미 포커스의 '되돌려진 획' 클리핑 안전장치 유지. */
    ArrayList<T> referencedByRedo() {
        ArrayList<T> strokes = new ArrayList<>();
        for (Edit<T> step : redo) {
            if (step.isClear()) strokes.addAll(step.cleared);
            else if (step.isRemove()) strokes.addAll(step.removed);
            else if (step.added != null) strokes.add(step.added);
        }
        return strokes;
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/ToolbarFitHelper.java` (736 lines)

```java
package kr.hs.gnflhs.whiteboard;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * GNFL NOTE V1.3 - 커스텀 툴바 버튼 스타일 통일 및 폭맞춤/쪽맞춤(Fit Width / Fit Page) 유틸리티
 *
 * 1. 순정 툴바 Button(drawableTop + text)의 폰트 크기·색상·패딩·아이콘 크기를 100% 복제하여
 *    '올가미', '폭맞춤', '쪽맞춤' 버튼이 기존 순정 아이콘들과 완전히 통일된 외형을 갖도록 생성
 * 2. '이동' 버튼(explore_edu_toolbar_move) 바로 옆에 '폭맞춤', '쪽맞춤' 버튼을 자동 배치
 * 3. 네이티브 페이지 변환(page.D0 / endTransform / K / stateHolder.m)을 사용해
 *    PDF·이미지·판서 전체를 부드럽고 선명하게 폭맞춤/쪽맞춤 변환
 */
public class ToolbarFitHelper {
    private static final String TAG = "ToolbarFitHelper";

    public static final int COLOR_BLUE = Color.parseColor("#1890FF");
    public static final int COLOR_TEAL = Color.parseColor("#00A884");
    public static final int COLOR_CYAN = Color.parseColor("#0EA5E9");

    /**
     * '이동' 버튼(explore_edu_toolbar_move) 바로 오른쪽에 [폭맞춤], [쪽맞춤] 버튼을 배치합니다.
     */
    public static void ensureFitButtons(final Activity activity) {
        if (activity == null) return;
        try {
            View moveView = findViewByIdName(activity, "explore_edu_toolbar_move");
            if (!(moveView instanceof Button)) return;
            ViewGroup parent = (ViewGroup) moveView.getParent();
            if (parent == null) return;

            Button moveBtn = (Button) moveView;
            int[] iconSize = measureRefIconSize(activity, moveBtn);

            if (parent.findViewWithTag("gnfl_fit_width_btn") == null) {
                int moveIdx = parent.indexOfChild(moveBtn);
                Drawable iconW = createFitWidthIcon(iconSize[0], iconSize[1], COLOR_BLUE);
                Button fitWBtn = createStyledToolbarButton(activity, moveBtn, "폭맞춤", iconW);
                fitWBtn.setTag("gnfl_fit_width_btn");
                fitWBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        applyPageFit(activity, true);
                    }
                });
                parent.addView(fitWBtn, moveIdx + 1, cloneLayoutParams(moveBtn));
                Log.i(TAG, "Injected Fit-Width button next to Move tool");
            }

            if (parent.findViewWithTag("gnfl_fit_page_btn") == null) {
                View fitWView = parent.findViewWithTag("gnfl_fit_width_btn");
                int insertIdx = (fitWView != null) ? (parent.indexOfChild(fitWView) + 1) : (parent.indexOfChild(moveBtn) + 1);
                Drawable iconP = createFitPageIcon(iconSize[0], iconSize[1], COLOR_TEAL);
                Button fitPBtn = createStyledToolbarButton(activity, moveBtn, "쪽맞춤", iconP);
                fitPBtn.setTag("gnfl_fit_page_btn");
                fitPBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        applyPageFit(activity, false);
                    }
                });
                parent.addView(fitPBtn, insertIdx, cloneLayoutParams(moveBtn));
                Log.i(TAG, "Injected Fit-Page button next to Fit-Width tool");
            }

            hookCleanButtonToInkOnly(activity);
        } catch (Throwable t) {
            Log.w(TAG, "Failed to inject Fit buttons", t);
        }
    }

    /**
     * 하단 툴바의 '삭제'(explore_edu_toolbar_clean) 버튼을 후킹하여
     * PDF·올가미·이미지 등은 보존하고 '펜글씨(AbstractInk)'만 깔끔하게 삭제하도록 변경합니다.
     */
    public static void hookCleanButtonToInkOnly(final Activity activity) {
        if (activity == null) return;
        try {
            View cleanBtn = findViewByIdName(activity, "explore_edu_toolbar_clean");
            if (cleanBtn == null) return;
            if ("gnfl_ink_clean_hooked".equals(cleanBtn.getTag())) return;
            cleanBtn.setTag("gnfl_ink_clean_hooked");
            cleanBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    clearOnlyPenStrokes(activity);
                }
            });
            Log.i(TAG, "Hooked explore_edu_toolbar_clean to clear pen ink only");
        } catch (Throwable t) {
            Log.w(TAG, "hookCleanButtonToInkOnly warning", t);
        }
    }

    /**
     * 현재 페이지에서 PDF·이미지·도형 등은 유지하고 순수 펜글씨(AbstractInk)만 삭제합니다.
     * 실행 취소(Undo) 스택에도 정상 등록됩니다.
     */
    public static void clearOnlyPenStrokes(Activity activity) {
        if (activity == null) return;
        try {
            Field fP4a = activity.getClass().getDeclaredField("t");
            fP4a.setAccessible(true);
            Object p4a = fP4a.get(activity);
            if (p4a == null) return;

            Object stateHolder = p4a.getClass().getMethod("a").invoke(p4a);
            if (stateHolder == null) return;

            Object page = stateHolder.getClass().getMethod("m0").invoke(stateHolder);
            if (page == null) return;

            int count = (Integer) page.getClass().getMethod("size").invoke(page);
            if (count <= 0) {
                showTopToast(activity, "삭제할 펜글씨가 없습니다.");
                return;
            }

            Class<?> abstractInkCls = null;
            try {
                abstractInkCls = Class.forName("com.seewo.libshapes.AbstractInk");
            } catch (Throwable ignored) {}

            Method mGet = page.getClass().getMethod("get", int.class);
            List<Object> penStrokes = new ArrayList<Object>();
            for (int i = 0; i < count; i++) {
                Object shape = mGet.invoke(page, i);
                if (shape == null) continue;
                if (isPenInkShape(shape, abstractInkCls)) {
                    penStrokes.add(shape);
                }
            }

            if (penStrokes.isEmpty()) {
                showTopToast(activity, "삭제할 펜글씨가 없습니다.");
                return;
            }

            // 1. 선택 박스 해제
            try {
                Class<?> d2Cls = Class.forName("com.seewo.easinote.p4.d.d0.d2");
                Object d2 = d2Cls.getMethod("k").invoke(null);
                if (d2 != null) d2Cls.getMethod("p").invoke(d2);
            } catch (Throwable ignored) {}

            // 2. Undo(실행 취소) 커맨드 등록 (가능한 경우)
            try {
                Class<?> nBCls = Class.forName("com.seewo.easinote.e4.a.n.b");
                Object cmdHolder = nBCls.getMethod("d").invoke(null);
                if (cmdHolder != null) {
                    Object cmdFactory = cmdHolder.getClass().getMethod("G1").invoke(cmdHolder);
                    if (cmdFactory != null) {
                        Class<?> pageIface = Class.forName("com.seewo.easinote.e4.a.l.h0.d.d");
                        Method mDelCmd = cmdFactory.getClass().getMethod("l", pageIface, List.class);
                        Object delCmd = mDelCmd.invoke(cmdFactory, page, penStrokes);
                        if (delCmd != null) {
                            Class<?> cmdIface = Class.forName("com.seewo.easinote.e4.a.l.h0.c.b$a");
                            stateHolder.getClass().getMethod("b", cmdIface).invoke(stateHolder, delCmd);
                        }
                    }
                }
            } catch (Throwable t) {
                Log.w(TAG, "Undo command registration skipped: " + t.getMessage());
            }

            // 3. 페이지에서 펜글씨 객체만 안전 제거 (page.f0(List))
            page.getClass().getMethod("f0", List.class).invoke(page, penStrokes);

            // 4. 화면 즉시 리페인트
            try {
                stateHolder.getClass().getMethod("R", Rect.class, boolean.class).invoke(stateHolder, null, true);
            } catch (Throwable ignored) {}
            try {
                stateHolder.getClass().getMethod("m").invoke(stateHolder);
            } catch (Throwable ignored) {}

            showTopToast(activity, "판서·도형 " + penStrokes.size() + "개를 삭제했습니다.");
            Log.i(TAG, "Cleared " + penStrokes.size() + " pen/shape objects (preserved PDF/ImageShape)");
        } catch (Throwable t) {
            Log.e(TAG, "Error in clearOnlyPenStrokes", t);
        }
    }

    private static boolean isPenInkShape(Object shape, Class<?> abstractInkCls) {
        if (shape == null) return false;
        String clsName = shape.getClass().getName();
        // PDF 페이지 및 올가미 이미지(ImageShape)는 반드시 보존!
        if (clsName.contains("ImageShape")) return false;
        if (abstractInkCls != null && abstractInkCls.isInstance(shape)) {
            return true;
        }
        // 모든 2D 도형(IStroke) 및 3D 입체도형(AbstractPolygon/Abstract3dShape)도 판서와 함께 일괄 삭제!
        try {
            if (Class.forName("com.seewo.libshapes.interfaces.IStroke").isInstance(shape)) {
                return true;
            }
        } catch (Throwable ignored) {}
        try {
            if (Class.forName("com.seewo.libshapes.AbstractPolygon").isInstance(shape)) {
                return true;
            }
        } catch (Throwable ignored) {}
        // 계층 이름 폴백 검사
        Class<?> c = shape.getClass();
        while (c != null && c != Object.class) {
            String n = c.getSimpleName();
            if (n.contains("Ink") || n.contains("Pen") || n.contains("Stroke")
                    || n.contains("Brush") || n.contains("Highlighter")
                    || n.contains("Ellipse") || n.contains("Line") || n.contains("Arrow")
                    || n.contains("Polygon") || n.contains("3dShape")) {
                return true;
            }
            c = c.getSuperclass();
        }
        return false;
    }

    /**
     * 현재 페이지의 모든 객체(PDF 이미지 + 판서)를 기준으로 폭맞춤 또는 쪽맞춤을 수행합니다.
     *
     * @param fitWidthOnly true = 폭맞춤(가로폭 94% 맞춤 + 상단 정렬), false = 쪽맞춤(한 화면에 전체 중앙 맞춤)
     */
    public static void applyPageFit(Activity activity, boolean fitWidthOnly) {
        if (activity == null) return;
        try {
            Field fP4a = activity.getClass().getDeclaredField("t");
            fP4a.setAccessible(true);
            Object p4a = fP4a.get(activity);
            if (p4a == null) return;

            Method mGetStateHolder = p4a.getClass().getMethod("a");
            Object stateHolder = mGetStateHolder.invoke(p4a);
            if (stateHolder == null) return;

            Method mGetPage = stateHolder.getClass().getMethod("m0");
            Object page = mGetPage.invoke(stateHolder);
            if (page == null) return;

            int count = (Integer) page.getClass().getMethod("size").invoke(page);
            if (count <= 0) {
                showTopToast(activity, "맞출 콘텐츠가 없습니다.");
                return;
            }

            // 1. 현재 페이지 내 모든 객체의 전체 바운딩 박스(union) 계산
            Rect contentRect = new Rect();
            Method mGetShape = page.getClass().getMethod("get", int.class);
            for (int i = 0; i < count; i++) {
                Object shape = mGetShape.invoke(page, i);
                if (shape == null) continue;
                try {
                    Rect b = (Rect) shape.getClass().getMethod("getBounds").invoke(shape);
                    if (b != null && !b.isEmpty()) {
                        contentRect.union(b);
                    }
                } catch (Throwable ignored) {}
            }

            if (contentRect.isEmpty() || contentRect.width() < 10 || contentRect.height() < 10) {
                showTopToast(activity, "맞출 콘텐츠가 없습니다.");
                return;
            }

            // 2. 칠판 작업 영역(WorkingRect) 조회
            Rect workRect = null;
            try {
                Object wbInterface = stateHolder.getClass().getMethod("T").invoke(stateHolder);
                if (wbInterface != null) {
                    workRect = (Rect) wbInterface.getClass().getMethod("getWorkingRect").invoke(wbInterface);
                }
            } catch (Throwable ignored) {}

            if (workRect == null || workRect.isEmpty()) {
                Field fWb = activity.getClass().getDeclaredField("c");
                fWb.setAccessible(true);
                View wbView = (View) fWb.get(activity);
                if (wbView != null && wbView.getWidth() > 0 && wbView.getHeight() > 0) {
                    workRect = new Rect(0, 0, wbView.getWidth(), wbView.getHeight());
                } else {
                    return;
                }
            }

            // 하단 툴바 영역을 제외한 실제 가시 판서 높이
            int bottomToolbarMargin = dp(activity, 96);
            float availW = workRect.width() * 0.94f;
            float availH = Math.max(200f, (workRect.height() - bottomToolbarMargin) * 0.94f);

            float scale;
            if (fitWidthOnly) {
                // 폭맞춤: 화면 가로폭의 94%에 맞춤
                scale = availW / (float) contentRect.width();
            } else {
                // 쪽맞춤: 가로·세로 모두 화면 안에 완전히 들어오도록 맞춤
                scale = Math.min(availW / (float) contentRect.width(), availH / (float) contentRect.height());
            }
            scale = Math.max(0.15f, Math.min(5.0f, scale));

            float scaledW = contentRect.width() * scale;
            float scaledH = contentRect.height() * scale;

            float dstLeft = workRect.left + (workRect.width() - scaledW) * 0.5f;
            float dstTop;
            if (fitWidthOnly) {
                // 폭맞춤 시 세로가 화면보다 길면 상단(여백 28px) 정렬, 짧으면 세로 중앙 정렬
                if (scaledH > availH) {
                    dstTop = workRect.top + dp(activity, 12);
                } else {
                    dstTop = workRect.top + Math.max(dp(activity, 12), ((workRect.height() - bottomToolbarMargin) - scaledH) * 0.5f);
                }
            } else {
                // 쪽맞춤 시 툴바 위 가시 영역 정중앙 배치
                dstTop = workRect.top + Math.max(dp(activity, 10), ((workRect.height() - bottomToolbarMargin) - scaledH) * 0.5f);
            }

            // 3. 변환 행렬 생성: 원점 이동 -> 스케일 -> 목표 위치 이동
            Matrix m = new Matrix();
            m.postTranslate(-contentRect.left, -contentRect.top);
            m.postScale(scale, scale);
            m.postTranslate(dstLeft, dstTop);

            // 4. 선택 박스 해제 후 네이티브 페이지 변환 실행 (i4.h.g.p 와 동일한 순정 시퀀스)
            try {
                Class<?> d2Cls = Class.forName("com.seewo.easinote.p4.d.d0.d2");
                Object d2 = d2Cls.getMethod("k").invoke(null);
                if (d2 != null) {
                    d2Cls.getMethod("p").invoke(d2);
                }
            } catch (Throwable ignored) {}

            page.getClass().getMethod("D0", Matrix.class).invoke(page, m);
            page.getClass().getMethod("endTransform", Matrix.class).invoke(page, m);
            page.getClass().getMethod("K").invoke(page);
            try {
                stateHolder.getClass().getMethod("R", Rect.class, boolean.class).invoke(stateHolder, null, true);
            } catch (Throwable ignored) {}
            try {
                stateHolder.getClass().getMethod("m").invoke(stateHolder);
            } catch (Throwable ignored) {}

            Log.i(TAG, String.format("Applied %s (scale=%.2f, content=%dx%d -> %.0fx%.0f)",
                    fitWidthOnly ? "FitWidth" : "FitPage", scale,
                    contentRect.width(), contentRect.height(), scaledW, scaledH));
        } catch (Throwable t) {
            Log.e(TAG, "Error in applyPageFit", t);
        }
    }

    /**
     * 인접한 순정 툴바 Button의 모든 스타일(글자 크기, 글꼴, 색상, 패딩, 아이콘 간격 등)을
     * 그대로 복제하여 완벽히 통일된 모양의 툴바 버튼을 생성합니다.
     */
    public static Button createStyledToolbarButton(Activity activity, Button refBtn, String label, Drawable topIcon) {
        Button btn = new Button(activity);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setSingleLine(true);
        btn.setClickable(true);
        btn.setFocusable(true);
        btn.setStateListAnimator(null);
        btn.setBackgroundColor(Color.TRANSPARENT);

        if (refBtn != null) {
            btn.setTextSize(TypedValue.COMPLEX_UNIT_PX, refBtn.getTextSize());
            ColorStateList colors = refBtn.getTextColors();
            if (colors != null) {
                btn.setTextColor(colors);
            } else {
                btn.setTextColor(Color.parseColor("#475569"));
            }
            btn.setTypeface(refBtn.getTypeface());
            btn.setGravity(refBtn.getGravity());
            btn.setPadding(
                    refBtn.getPaddingLeft(),
                    refBtn.getPaddingTop(),
                    refBtn.getPaddingRight(),
                    refBtn.getPaddingBottom()
            );
            btn.setCompoundDrawablePadding(refBtn.getCompoundDrawablePadding());
            btn.setMinWidth(0);
            btn.setMinimumWidth(0);
            btn.setMinHeight(0);
            btn.setMinimumHeight(0);
        } else {
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            btn.setTextColor(Color.parseColor("#475569"));
            btn.setGravity(Gravity.CENTER);
            btn.setPadding(0, dp(activity, 8), 0, dp(activity, 6));
            btn.setCompoundDrawablePadding(dp(activity, 4));
        }

        if (topIcon != null) {
            topIcon.setBounds(0, 0, topIcon.getIntrinsicWidth(), topIcon.getIntrinsicHeight());
            btn.setCompoundDrawables(null, topIcon, null, null);
        }
        return btn;
    }

    public static int[] measureRefIconSize(Activity activity, Button refBtn) {
        int def = dp(activity, 26);
        if (refBtn != null) {
            Drawable[] ds = refBtn.getCompoundDrawables();
            if (ds != null && ds.length > 1 && ds[1] != null) {
                int w = ds[1].getIntrinsicWidth();
                int h = ds[1].getIntrinsicHeight();
                if (w > 10 && h > 10) {
                    return new int[] { w, h };
                }
            }
        }
        return new int[] { def, def };
    }

    public static LinearLayout.LayoutParams cloneLayoutParams(View refView) {
        int w = dp(refView.getContext(), 48);
        int h = dp(refView.getContext(), 54);
        if (refView.getLayoutParams() != null) {
            ViewGroup.LayoutParams rlp = refView.getLayoutParams();
            if (rlp.width > 0) w = rlp.width;
            else if (refView.getWidth() > 20) w = refView.getWidth();
            if (rlp.height > 0) h = rlp.height;
            else if (refView.getHeight() > 20) h = refView.getHeight();
        } else if (refView.getWidth() > 20 && refView.getHeight() > 20) {
            w = refView.getWidth();
            h = refView.getHeight();
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h);
        lp.gravity = Gravity.CENTER_VERTICAL;
        return lp;
    }

    /**
     * 순정 툴바 아이콘과 동일한 얇은 라운드 라인아트 스타일의 '올가미' 아이콘 Drawable
     */
    public static Drawable createLassoIcon(final int width, final int height, final int color) {
        return new Drawable() {
            @Override
            public void draw(Canvas canvas) {
                Rect b = getBounds();
                float w = b.width() > 0 ? b.width() : width;
                float h = b.height() > 0 ? b.height() : height;
                float s = Math.min(w, h);
                float ox = b.left + (w - s) * 0.5f;
                float oy = b.top + (h - s) * 0.5f;
                float sw = Math.max(2f, s * 0.068f);

                Paint dashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                dashPaint.setColor(color);
                dashPaint.setStyle(Paint.Style.STROKE);
                dashPaint.setStrokeWidth(sw);
                dashPaint.setStrokeCap(Paint.Cap.ROUND);
                dashPaint.setPathEffect(new DashPathEffect(new float[] { s * 0.14f, s * 0.09f }, 0));

                // 올가미 점선 타원 루프
                RectF loop = new RectF(ox + s * 0.13f, oy + s * 0.14f, ox + s * 0.87f, oy + s * 0.72f);
                canvas.drawOval(loop, dashPaint);

                // 올가미 매듭 + 손잡이 꼬리
                Paint solidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                solidPaint.setColor(color);
                solidPaint.setStyle(Paint.Style.STROKE);
                solidPaint.setStrokeWidth(sw);
                solidPaint.setStrokeCap(Paint.Cap.ROUND);
                solidPaint.setStrokeJoin(Paint.Join.ROUND);

                float knotX = ox + s * 0.36f;
                float knotY = oy + s * 0.71f;
                canvas.drawCircle(knotX, knotY, s * 0.075f, solidPaint);

                Path tail = new Path();
                tail.moveTo(knotX, knotY + s * 0.075f);
                tail.quadTo(ox + s * 0.32f, oy + s * 0.90f, ox + s * 0.52f, oy + s * 0.88f);
                canvas.drawPath(tail, solidPaint);
            }

            @Override public int getIntrinsicWidth() { return width; }
            @Override public int getIntrinsicHeight() { return height; }
            @Override public void setAlpha(int alpha) {}
            @Override public void setColorFilter(ColorFilter colorFilter) {}
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }

    /**
     * 순정 툴바 아이콘과 동일한 라운드 라인아트 스타일의 '폭맞춤' (|← →|) 아이콘 Drawable
     */
    public static Drawable createFitWidthIcon(final int width, final int height, final int color) {
        return new Drawable() {
            @Override
            public void draw(Canvas canvas) {
                Rect b = getBounds();
                float w = b.width() > 0 ? b.width() : width;
                float h = b.height() > 0 ? b.height() : height;
                float s = Math.min(w, h);
                float ox = b.left + (w - s) * 0.5f;
                float oy = b.top + (h - s) * 0.5f;
                float sw = Math.max(2f, s * 0.068f);

                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(sw);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);

                // 좌우 세로 경계선 (|)
                canvas.drawLine(ox + s * 0.14f, oy + s * 0.20f, ox + s * 0.14f, oy + s * 0.80f, p);
                canvas.drawLine(ox + s * 0.86f, oy + s * 0.20f, ox + s * 0.86f, oy + s * 0.80f, p);

                // 가로 양방향 화살표 (← →)
                float cy = oy + s * 0.50f;
                canvas.drawLine(ox + s * 0.26f, cy, ox + s * 0.74f, cy, p);

                Path leftHead = new Path();
                leftHead.moveTo(ox + s * 0.39f, cy - s * 0.14f);
                leftHead.lineTo(ox + s * 0.25f, cy);
                leftHead.lineTo(ox + s * 0.39f, cy + s * 0.14f);
                canvas.drawPath(leftHead, p);

                Path rightHead = new Path();
                rightHead.moveTo(ox + s * 0.61f, cy - s * 0.14f);
                rightHead.lineTo(ox + s * 0.75f, cy);
                rightHead.lineTo(ox + s * 0.61f, cy + s * 0.14f);
                canvas.drawPath(rightHead, p);
            }

            @Override public int getIntrinsicWidth() { return width; }
            @Override public int getIntrinsicHeight() { return height; }
            @Override public void setAlpha(int alpha) {}
            @Override public void setColorFilter(ColorFilter colorFilter) {}
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }

    /**
     * 순정 툴바 아이콘과 동일한 라운드 라인아트 스타일의 '쪽맞춤' (네 모서리 프레임 + 페이지) 아이콘 Drawable
     */
    public static Drawable createFitPageIcon(final int width, final int height, final int color) {
        return new Drawable() {
            @Override
            public void draw(Canvas canvas) {
                Rect b = getBounds();
                float w = b.width() > 0 ? b.width() : width;
                float h = b.height() > 0 ? b.height() : height;
                float s = Math.min(w, h);
                float ox = b.left + (w - s) * 0.5f;
                float oy = b.top + (h - s) * 0.5f;
                float sw = Math.max(2f, s * 0.068f);

                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(sw);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);

                float l = ox + s * 0.14f;
                float t = oy + s * 0.14f;
                float r = ox + s * 0.86f;
                float bt = oy + s * 0.86f;
                float c = s * 0.19f;

                // 네 모서리 맞춤 브래킷
                Path corners = new Path();
                corners.moveTo(l, t + c); corners.lineTo(l, t); corners.lineTo(l + c, t);
                corners.moveTo(r - c, t); corners.lineTo(r, t); corners.lineTo(r, t + c);
                corners.moveTo(l, bt - c); corners.lineTo(l, bt); corners.lineTo(l + c, bt);
                corners.moveTo(r - c, bt); corners.lineTo(r, bt); corners.lineTo(r, bt - c);
                canvas.drawPath(corners, p);

                // 중앙 페이지 사각형
                RectF pageRect = new RectF(ox + s * 0.32f, oy + s * 0.28f, ox + s * 0.68f, oy + s * 0.72f);
                canvas.drawRoundRect(pageRect, s * 0.06f, s * 0.06f, p);
            }

            @Override public int getIntrinsicWidth() { return width; }
            @Override public int getIntrinsicHeight() { return height; }
            @Override public void setAlpha(int alpha) {}
            @Override public void setColorFilter(ColorFilter colorFilter) {}
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }

    /**
     * 칠판 전체 벡터 레이어를 즉시 재렌더링(stateHolder.R(null, true))합니다.
     * 형광펜(HighlightPencil) 필기 직후 호출하면 QuickRefreshView의 세그먼트 이음새(가는 금)를
     * 단일 Path 렌더링으로 즉시 깔끔하게 정리합니다.
     */
    public static void forceRepaintWhiteboard(Activity activity) {
        if (activity == null) return;
        try {
            Field fP4a = activity.getClass().getDeclaredField("t");
            fP4a.setAccessible(true);
            Object p4a = fP4a.get(activity);
            if (p4a == null) return;
            Object stateHolder = p4a.getClass().getMethod("a").invoke(p4a);
            if (stateHolder == null) return;
            try {
                stateHolder.getClass().getMethod("R", Rect.class, boolean.class).invoke(stateHolder, null, true);
            } catch (Throwable ignored) {}
            try {
                stateHolder.getClass().getMethod("m").invoke(stateHolder);
            } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
    }

    public static View findViewByIdName(Activity activity, String idName) {
        if (activity == null) return null;
        try {
            int resId = activity.getResources().getIdentifier(idName, "id", "com.seewo.easinote");
            if (resId == 0) {
                resId = activity.getResources().getIdentifier(idName, "id", activity.getPackageName());
            }
            if (resId != 0) {
                return activity.findViewById(resId);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static final android.os.Handler sToastHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private static TextView sTopToastView;
    private static Runnable sHideTopToastRunnable;

    /**
     * 화면 상단 중앙(미러링 번호 바 바로 아래)에 터치 통과형 슬림 안내 배너를 표시합니다.
     * - 하단 툴바를 절대 가리지 않으며, 표시 중에도 그 위에서 바로 판서 가능합니다.
     * - 새 메시지가 오면 이전 메시지를 기다리지 않고 즉시 교체합니다.
     */
    public static void showTopToast(final Activity activity, final String msg) {
        showTopToast(activity, msg, false);
    }

    public static void showTopToast(final Activity activity, final String msg, final boolean isLong) {
        if (activity == null || msg == null || msg.isEmpty()) return;
        // 자동 업데이트 알림 배너 숨김 (수동 확인은 메뉴 → 업데이트에서 가능)
        if (msg.contains("새 업데이트 v") || msg.contains("업데이트 완료!")) return;
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
                    if (!(decor instanceof ViewGroup)) {
                        Toast.makeText(activity, msg, isLong ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT).show();
                        return;
                    }
                    ViewGroup root = (ViewGroup) decor;
                    TextView tv = sTopToastView;
                    if (tv == null || tv.getParent() != root) {
                        if (tv != null && tv.getParent() instanceof ViewGroup) {
                            ((ViewGroup) tv.getParent()).removeView(tv);
                        }
                        tv = new TextView(activity);
                        tv.setTag("gnfl_top_toast");
                        tv.setClickable(false);
                        tv.setFocusable(false);
                        tv.setTextColor(Color.WHITE);
                        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                        tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                        tv.setGravity(Gravity.CENTER);
                        tv.setPadding(dp(activity, 20), dp(activity, 10), dp(activity, 20), dp(activity, 10));
                        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
                        bg.setColor(0xE61E293B);
                        bg.setCornerRadius(dp(activity, 22));
                        bg.setStroke(dp(activity, 1), 0x33FFFFFF);
                        tv.setBackground(bg);
                        if (android.os.Build.VERSION.SDK_INT >= 21) {
                            tv.setElevation(dp(activity, 8));
                        }
                        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
                        lp.topMargin = dp(activity, 56);
                        root.addView(tv, lp);
                        sTopToastView = tv;
                    }

                    if (sHideTopToastRunnable != null) {
                        sToastHandler.removeCallbacks(sHideTopToastRunnable);
                    }
                    tv.animate().cancel();
                    tv.setText(msg);
                    tv.setVisibility(View.VISIBLE);
                    tv.bringToFront();
                    tv.setAlpha(0f);
                    tv.animate().alpha(1f).setDuration(140).start();

                    final TextView targetTv = tv;
                    sHideTopToastRunnable = new Runnable() {
                        @Override
                        public void run() {
                            try {
                                targetTv.animate().alpha(0f).setDuration(220).withEndAction(new Runnable() {
                                    @Override
                                    public void run() {
                                        targetTv.setVisibility(View.GONE);
                                    }
                                }).start();
                            } catch (Throwable ignored) {
                                targetTv.setVisibility(View.GONE);
                            }
                        }
                    };
                    sToastHandler.postDelayed(sHideTopToastRunnable, isLong ? 2800L : 1800L);
                } catch (Throwable t) {
                    try {
                        Toast.makeText(activity, msg, isLong ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT).show();
                    } catch (Throwable ignored) {}
                }
            }
        });
    }

    private static int dp(android.content.Context ctx, int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.getResources().getDisplayMetrics());
    }
}
```

## `src/kr/hs/gnflhs/whiteboard/UpdateBootstrap.java` (663 lines)

```java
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
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

import dalvik.system.DexClassLoader;

/**
 * GNFL NOTE V2.0 - 초경량 GitHub OTA 핫-업데이트 부트스트래퍼 + 수동 업데이트/자동 재실행 UI
 */
public class UpdateBootstrap {
    private static final String TAG = "UpdateBootstrap";

    public static final int BASE_VERSION_CODE = 20900200;
    public static final int BUILTIN_PATCH_VERSION = 200;
    public static final String BUILTIN_PATCH_NAME = "2.0.0";
    public static final String BUILTIN_BUILD_DATE = "2026-11-26 16:30";

    private static final String OTA_DIR_NAME = "gnfl_ota";
    private static final String ACTIVE_META_NAME = "active_patch.json";
    private static final String VERSION_JSON_URL =
            "https://raw.githubusercontent.com/devoursky-dot/gnflnote/main/ota/version.json";

    private static volatile boolean sInitialized = false;
    private static volatile long sLastCheckMs = 0L;
    private static volatile int sActivePatchVersion = BUILTIN_PATCH_VERSION;
    private static volatile String sActivePatchName = BUILTIN_PATCH_NAME;
    private static volatile String sActiveBuildDate = BUILTIN_BUILD_DATE;
    private static volatile boolean sUsingOtaDex = false;

    private static ClassLoader sOtaClassLoader = null;
    private static Method sOtaDispatchTouch = null;
    private static Method sOtaOnActivityResult = null;
    private static Method sOtaShowTopToast = null;

    private static final class ChildFirstDexClassLoader extends DexClassLoader {
        public ChildFirstDexClassLoader(String dexPath, String optimizedDirectory, String librarySearchPath, ClassLoader parent) {
            super(dexPath, optimizedDirectory, librarySearchPath, parent);
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (name != null
                    && name.startsWith("kr.hs.gnflhs.whiteboard.")
                    && !name.equals("kr.hs.gnflhs.whiteboard.UpdateBootstrap")
                    && !name.startsWith("kr.hs.gnflhs.whiteboard.UpdateBootstrap$")) {
                Class<?> c = findLoadedClass(name);
                if (c == null) {
                    try {
                        c = findClass(name);
                    } catch (ClassNotFoundException ignored) {}
                }
                if (c != null) {
                    if (resolve) resolveClass(c);
                    return c;
                }
            }
            return super.loadClass(name, resolve);
        }
    }

    public static int getActivePatchVersion() {
        return sActivePatchVersion;
    }

    public static String getActivePatchName() {
        return sActivePatchName;
    }

    public static String getActiveBuildDate() {
        return sActiveBuildDate;
    }

    public static boolean isUsingOtaDex() {
        return sUsingOtaDex;
    }

    public static void onActivityResult(Activity activity, int requestCode, int resultCode, Intent data) {
        ensureInitialized(activity);
        if (sOtaOnActivityResult != null) {
            try {
                sOtaOnActivityResult.invoke(null, activity, requestCode, resultCode, data);
                return;
            } catch (Throwable t) {
                Log.e(TAG, "OTA onActivityResult failed, falling back to built-in", t);
            }
        }
        PdfPicker.onActivityResult(activity, requestCode, resultCode, data);
    }

    public static boolean dispatchTouchEvent(Activity activity, MotionEvent ev) {
        ensureInitialized(activity);
        if (sOtaDispatchTouch != null) {
            try {
                Object res = sOtaDispatchTouch.invoke(null, activity, ev);
                return (res instanceof Boolean) && (Boolean) res;
            } catch (Throwable t) {
                Log.e(TAG, "OTA dispatchTouchEvent failed, falling back to built-in", t);
            }
        }
        return SmartPenManager.dispatchTouchEvent(activity, ev);
    }

    private static synchronized void ensureInitialized(final Activity activity) {
        if (activity == null) return;
        final Context appCtx = activity.getApplicationContext();

        if (!sInitialized) {
            sInitialized = true;
            try {
                loadLocalOtaPatchIfValid(activity, appCtx);
            } catch (Throwable t) {
                Log.e(TAG, "Failed to load local OTA patch, using built-in", t);
                sOtaClassLoader = null;
                sOtaDispatchTouch = null;
                sOtaOnActivityResult = null;
                sUsingOtaDex = false;
            }
        }

        // 프로세스가 살아 있는 상태로 재진입해도 60초가 지났으면 백그라운드 체크 재수행
        long now = System.currentTimeMillis();
        if (now - sLastCheckMs > 60_000L) {
            sLastCheckMs = now;
            startBackgroundUpdateCheck(activity, appCtx);
        }
    }

    private static void loadLocalOtaPatchIfValid(final Activity activity, Context appCtx) {
        File otaDir = new File(appCtx.getFilesDir(), OTA_DIR_NAME);
        File metaFile = new File(otaDir, ACTIVE_META_NAME);
        if (!metaFile.exists()) {
            Log.i(TAG, "No local OTA patch; running built-in v" + BUILTIN_PATCH_NAME + " (" + BUILTIN_BUILD_DATE + ")");
            return;
        }
        try {
            JSONObject meta = new JSONObject(readTextFile(metaFile));
            int patchVer = meta.optInt("patchVersion", 0);
            String patchName = meta.optString("patchName", String.valueOf(patchVer));
            String buildDate = meta.optString("buildDate", BUILTIN_BUILD_DATE);
            int minBase = meta.optInt("minBaseVersionCode", 0);
            String dexName = meta.optString("dexFile", "");
            String expectedSha = meta.optString("sha256", "");
            boolean justUpdated = meta.optBoolean("justUpdated", false);

            if (patchVer <= BUILTIN_PATCH_VERSION || minBase > BASE_VERSION_CODE || dexName.isEmpty()) {
                return;
            }

            File dexFile = new File(otaDir, dexName);
            if (!dexFile.exists() || dexFile.length() < 1024) {
                return;
            }

            if (!expectedSha.isEmpty()) {
                String actualSha = computeSha256(dexFile);
                if (!expectedSha.equalsIgnoreCase(actualSha)) {
                    Log.e(TAG, "OTA dex SHA-256 mismatch!");
                    dexFile.delete();
                    metaFile.delete();
                    return;
                }
            }

            dexFile.setReadOnly();

            File optDir = new File(appCtx.getCodeCacheDir(), "gnfl_ota_opt");
            if (!optDir.exists()) optDir.mkdirs();

            ClassLoader cl = new ChildFirstDexClassLoader(
                    dexFile.getAbsolutePath(),
                    optDir.getAbsolutePath(),
                    null,
                    UpdateBootstrap.class.getClassLoader());

            Class<?> smartPenCls = cl.loadClass("kr.hs.gnflhs.whiteboard.SmartPenManager");
            Class<?> pdfPickerCls = cl.loadClass("kr.hs.gnflhs.whiteboard.PdfPicker");
            Method mTouch = smartPenCls.getMethod("dispatchTouchEvent", Activity.class, MotionEvent.class);
            Method mActRes = pdfPickerCls.getMethod("onActivityResult", Activity.class, int.class, int.class, Intent.class);

            Method mToast = null;
            try {
                Class<?> helperCls = cl.loadClass("kr.hs.gnflhs.whiteboard.ToolbarFitHelper");
                mToast = helperCls.getMethod("showTopToast", Activity.class, String.class, boolean.class);
            } catch (Throwable ignored) {}

            sOtaClassLoader = cl;
            sOtaDispatchTouch = mTouch;
            sOtaOnActivityResult = mActRes;
            sOtaShowTopToast = mToast;
            sActivePatchVersion = patchVer;
            sActivePatchName = patchName;
            sActiveBuildDate = buildDate;
            sUsingOtaDex = true;

            Log.i(TAG, "Successfully loaded OTA patch v" + patchName + " (" + buildDate + ", " + dexFile.length() + " bytes)");

            if (justUpdated) {
                meta.put("justUpdated", false);
                writeTextFile(metaFile, meta.toString());
                // 자동 업데이트 완료 알림 배너 표시 생략
            }
        } catch (Throwable t) {
            Log.e(TAG, "Error loading OTA patch", t);
        }
    }

    /**
     * 메뉴 팝업의 '업데이트 확인' 클릭 시 표시되는 수동 업데이트 다이얼로그:
     * - 현재 설치 버전 & 배포일 표시
     * - GitHub 최신 버전 & 배포일 & 변경 내역 실시간 조회
     * - [지금 업데이트 및 재시작] 클릭 시 193KB 다운로드 -> SHA-256 검증 -> 프로세스 자동 재실행!
     */
    public static void showManualUpdateDialog(final Activity activity) {
        if (activity == null) return;
        final Handler ui = new Handler(Looper.getMainLooper());
        ui.post(new Runnable() {
            @Override
            public void run() {
                try {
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
                    curInfo.setText("현재 버전: v" + sActivePatchName + "  (" + sActiveBuildDate + ")");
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

                    // 백그라운드에서 GitHub version.json 실시간 확인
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
                                        if (remoteVer <= sActivePatchVersion) {
                                            statusTxt.setText("✅ 이미 최신 버전입니다.\n최신 배포본: v" + remoteName + " (" + remoteDate + ")");
                                            statusTxt.setTextColor(Color.parseColor("#065F46"));
                                        } else if (minBase > BASE_VERSION_CODE) {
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
                                                                        dlg.dismiss();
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
                            } catch (Throwable t) {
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

    private static boolean downloadAndInstallPatch(Context appCtx, JSONObject remote) {
        try {
            int remoteVer = remote.optInt("patchVersion", 0);
            String remoteName = remote.optString("patchName", String.valueOf(remoteVer));
            String remoteDate = remote.optString("buildDate", BUILTIN_BUILD_DATE);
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
                Log.e(TAG, "Downloaded OTA dex SHA-256 mismatch! expected=" + expectedSha + " actual=" + actualSha);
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
            activeMeta.put("justUpdated", true);
            writeTextFile(new File(otaDir, ACTIVE_META_NAME), activeMeta.toString());

            // 이전 버전 DEX 정리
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
            Log.i(TAG, "Downloaded & verified OTA patch v" + remoteName + " (" + remoteDate + ", " + dexBytes.length + " bytes)");
            return true;
        } catch (Throwable t) {
            Log.e(TAG, "downloadAndInstallPatch failed", t);
            return false;
        }
    }

    /**
     * 새 OTA DEX를 깨끗하게 로드하기 위해 앱을 0.45초 뒤 자동 재실행하도록 예약하고 현재 프로세스를 종료합니다.
     */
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

    private static void startBackgroundUpdateCheck(final Activity activity, final Context appCtx) {
        Thread th = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(2500L);
                    byte[] metaBytes = httpGetBytes(VERSION_JSON_URL + "?t=" + System.currentTimeMillis(), 7000);
                    if (metaBytes == null || metaBytes.length == 0) return;
                    JSONObject remote = new JSONObject(new String(metaBytes, StandardCharsets.UTF_8));
                    int remoteVer = remote.optInt("patchVersion", 0);
                    String remoteName = remote.optString("patchName", String.valueOf(remoteVer));
                    String remoteDate = remote.optString("buildDate", "");
                    int minBase = remote.optInt("minBaseVersionCode", 0);

                    Log.i(TAG, "OTA check: remote=v" + remoteName + "(" + remoteVer + "), active=v"
                            + sActivePatchName + "(" + sActivePatchVersion + ")");

                    if (remoteVer <= sActivePatchVersion || minBase > BASE_VERSION_CODE) return;

                    if (downloadAndInstallPatch(appCtx, remote)) {
                        Log.i(TAG, "Background OTA patch v" + remoteName + " staged silently (notification suppressed)");
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "Background OTA update check failed: " + t.getMessage());
                }
            }
        }, "GnflOtaUpdater");
        th.setDaemon(true);
        th.start();
    }

    private static void showBannerDelayed(final Activity activity, final String msg, final boolean isLong, long delayMs) {
        if (activity == null) return;
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    if (sOtaShowTopToast != null) {
                        sOtaShowTopToast.invoke(null, activity, msg, isLong);
                    } else {
                        ToolbarFitHelper.showTopToast(activity, msg, isLong);
                    }
                } catch (Throwable ignored) {}
            }
        }, delayMs);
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
            conn.setRequestProperty("Cache-Control", "no-cache");
            conn.setRequestProperty("User-Agent", "GNFLNOTE/" + BUILTIN_PATCH_NAME + " (Android " + Build.VERSION.SDK_INT + ")");
            int code = conn.getResponseCode();
            if (code != 200) return null;
            in = new BufferedInputStream(conn.getInputStream());
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                baos.write(buf, 0, n);
            }
            return baos.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            if (in != null) try { in.close(); } catch (Throwable ignored) {}
            if (conn != null) try { conn.disconnect(); } catch (Throwable ignored) {}
        }
    }

    private static String computeSha256(File file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        FileInputStream fis = new FileInputStream(file);
        try {
            byte[] buf = new byte[16384];
            int n;
            while ((n = fis.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
        } finally {
            try { fis.close(); } catch (Throwable ignored) {}
        }
        byte[] dig = md.digest();
        StringBuilder sb = new StringBuilder(dig.length * 2);
        for (byte b : dig) {
            sb.append(String.format(Locale.US, "%02x", b & 0xFF));
        }
        return sb.toString();
    }

    private static String readTextFile(File f) throws Exception {
        FileInputStream fis = new FileInputStream(f);
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = fis.read(buf)) > 0) {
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
```

