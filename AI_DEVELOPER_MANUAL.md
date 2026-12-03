# GNFL NOTE & GNFLPDF — AI 개발자 완전 매뉴얼 (Complete AI Developer Manual)

> **목적**: 이 문서는 **이 프로젝트에 대해 아무 사전 지식이 없는 인공지능(AI 에이전트) 또는 신규 개발자**가 다른 PC에서 저장소(`https://github.com/devoursky-dot/gnflnote`)만 클론하여 **`GNFL NOTE`**와 **`GNFLPDF`** 두 앱을 100% 정확하게 이해·수정·빌드·OTA 배포하고, 필요하다면 처음부터 재구현할 수 있도록 작성된 마스터 매뉴얼입니다.
>
> - **전체 소스코드 마크다운 번들**:
>   - 📘 [`docs/FULL_SOURCE_GNFLNOTE.md`](./docs/FULL_SOURCE_GNFLNOTE.md) — `GNFL NOTE` 전체 Java 소스 및 빌드/패치 스크립트 전문
>   - 📗 [`docs/FULL_SOURCE_GNFLPDF.md`](./docs/FULL_SOURCE_GNFLPDF.md) — `GNFLPDF` 전체 Java 소스, `AndroidManifest.xml`, XML 벡터 리소스, 빌드/OTA 스크립트 전문

---

## 1. 프로젝트 개요 및 저장소 구조

두 앱 모두 **경남외국어고등학교 4K(`3840×2160`) Android 전자칠판(Amlogic T982 SoC)** 교실 수업용으로 설계되었으며, 하나의 GitHub 저장소(`https://github.com/devoursky-dot/gnflnote`, `main` 브랜치)에 폴더로 분리되어 공존합니다.

| 구분 | **GNFL NOTE** | **GNFLPDF** |
|---|---|---|
| **역할** | 순정 Seewo EasiNote 확장 화이트보드 앱 | 4K 세로 스크롤 전용 초저지연 PDF 판서 독립 앱 |
| **패키지명** | `com.seewo.easignfl` | `kr.hs.gnflhs.gnflpdf` |
| **현재 최신 버전** | **`v2.0.10`** (`patchVersion = 210`, Base `20900200`) | **`v1.0.4`** (`versionCode = 104`) |
| **저장소 경로** | 저장소 루트 (`src/`, `scripts/`, `ota/`) | `gnflpdf/` (`gnflpdf/src/`, `res/`, `lib/`, `libs/`, `keystore/`, `ota/`) |
| **로컬 개발 경로** | `C:\Work\GNFLNOTE-V2.0` | `C:\Work\GNFLPDF` |
| **OTA 업데이트 방식** | **`ota/gnfl_patch.dex` (~213 KB) 핫패치** (APK 재설치 불필요) | **`gnflpdf/ota/GNFLPDF.apk` (~16.9 MB)** 전체 APK 자동 설치 |
| **업데이트 알림 정책** | 자동 알림 배너 **비활성화** (`메뉴 → 업데이트` 수동 확인) | 자동 시작 팝업 **비활성화** (`메뉴 → 🔄 업데이트 확인` 수동 확인) |
| **서명 키스토어** | Base APK 빌드 시 사용 | `gnflpdf/keystore/release.keystore` (저장소 포함, 다중 PC 동일 서명) |

### 저장소 디렉터리 트리
```text
gnflnote/ (main branch)
├── README.md                              # 프로젝트 진입점
├── AI_DEVELOPER_MANUAL.md                 # ★ 본 문서 (마스터 AI 매뉴얼)
├── ARCHITECTURE_AND_HANDOFF.md            # GNFL NOTE V1.0~V2.0 초기 리버스엔지니어링 노트
├── docs/
│   ├── FULL_SOURCE_GNFLNOTE.md            # GNFL NOTE 전체 소스코드 마크다운 전문
│   └── FULL_SOURCE_GNFLPDF.md             # GNFLPDF 전체 소스코드 마크다운 전문
├── src/                                   # [GNFL NOTE] Java 소스코드
│   ├── com/seewo/easinote/accelerator/base/CvtRenderNativeInterface.java
│   └── kr/hs/gnflhs/whiteboard/*.java
├── scripts/                               # [GNFL NOTE] 빌드 & DEX 패치 스크립트
│   ├── build_ota.ps1                      # ★ ~213 KB OTA DEX 빌드 스크립트
│   ├── build_and_install.ps1              # Base APK 빌드/설치 스크립트
│   ├── patch_dex.py                       # 순정 EasiNote smali/DEX 후킹 스크립트
│   ├── patch_version.py                   # 바이너리 AndroidManifest AXML 패처
│   └── pack_apk.py                        # APK 패키징 유틸
├── ota/                                   # [GNFL NOTE] GitHub OTA 배포 산출물
│   ├── version.json                       # 최신 버전 메타데이터 (UTF-8)
│   └── gnfl_patch.dex                     # 핫패치 DEX (~213 KB)
└── gnflpdf/                               # [GNFLPDF] 완전 독립 프로젝트
    ├── AndroidManifest.xml                # 매니페스트 (minSdk 24, targetSdk 28)
    ├── build.ps1                          # ★ 단일 명령 APK 빌드 & 서명 스크립트
    ├── publish_ota.ps1                    # ★ 빌드 + version.json 생성 + GitHub OTA 푸시
    ├── keystore/release.keystore          # 서명 키스토어 (동일 서명 유지 필수)
    ├── libs/zxing-core.jar                # QR 코드 인식 라이브러리
    ├── lib/armeabi-v7a/                   # ★ Amlogic T982 0.21ms OSD[1] 하드웨어 가속 .so
    │   ├── libaccelerator_base.so
    │   ├── libmtal.so
    │   └── libc++_shared.so
    ├── res/                               # 26+3 순정 GNFLNOTE 아이콘 & XML 벡터
    ├── src/                               # [GNFLPDF] 전체 Java 소스코드 (16개 파일)
    └── ota/                               # [GNFLPDF] GitHub OTA 배포 산출물
        ├── version.json
        └── GNFLPDF.apk
```

---

## 2. 필수 개발 환경 (다른 PC에서 바로 개발 시작하기)

1. **OS**: Windows 10/11 (PowerShell 5.1+ / Python 3.8+)
2. **JDK**: Android Studio 내장 JBR (`C:\Program Files\Android\Android Studio\jbr`) 또는 JDK 11~21
3. **Android SDK**: `build-tools\36.0.0` (`aapt2.exe`, `d8.bat`, `zipalign.exe`, `apksigner.bat`) 및 `platforms\android-36.1\android.jar`
   - 다른 PC에서 SDK/JDK 경로가 다르면 `scripts/build_ota.ps1` 및 `gnflpdf/build.ps1` 상단의 `$JdkBin`, `$AndroidSdk` 변수만 수정하면 됩니다.
4. **ADB (전자칠판 연결 시)**: `adb connect <칠판IP>:5555`
   - 전자칠판이 네트워크에 연결되어 있지 않아도 GitHub OTA 푸시만으로 교실 칠판에서 즉시 테스트/배포가 가능합니다.

---

## 3. GNFL NOTE (`com.seewo.easignfl`, v2.0.10) 완전 아키텍처

### 3.1 동작 원리 (2-Tier OTA 핫패치 구조)
순정 Seewo EasiNote Base APK는 ~280 MB이지만, 우리가 작성한 모든 커스텀 기능(`kr.hs.gnflhs.whiteboard.*`)은 **`ota/gnfl_patch.dex` (~213 KB)** 로 독립 컴파일됩니다.

1. **정적 DEX 후크 (`scripts/patch_dex.py`, Base APK에 1회 주입)**:
   - `PlainWhiteboardActivity.onActivityResult` → `UpdateBootstrap.onActivityResult(...)`
   - `PlainWhiteboardActivity.dispatchTouchEvent` → `UpdateBootstrap.dispatchTouchEvent(...)`
   - `PopupX`의 `BadTokenException` NOP 우회
   - 최대 확대 배율(Max Zoom) 상한 `3.0f (300%)` → `5.0f (500%)` 패치
2. **동적 클래스 로더 (`UpdateBootstrap.ChildFirstDexClassLoader`)**:
   - 앱 시작 시 `files/gnfl_ota/active_patch.json`과 `gnfl_patch_<ver>.dex`를 확인합니다.
   - SHA-256 검증 후 `dexFile.setReadOnly()` (Android 14+ 보안 정책 필수) 설정 뒤 `ChildFirstDexClassLoader`로 로드합니다.
   - **`kr.hs.gnflhs.whiteboard.*` 중 `UpdateBootstrap`을 제외한 모든 클래스**를 Base APK보다 OTA DEX에서 우선 로드합니다.
3. **수동 업데이트 (`OtaManualUpdater.java`, v2.0.10~)**:
   - `메뉴 → 업데이트 (2.0.10)` 클릭 시 `OtaManualUpdater.showManualUpdateDialog(activity)`가 실행됩니다.
   - GitHub `ota/version.json`을 실시간 조회해 최신 버전을 비교하고, `[지금 업데이트 및 재시작]` 클릭 시 DEX 다운로드 → SHA-256 검증 → `active_patch.json` 기록 → `AlarmManager` 450ms 뒤 재실행 예약 후 프로세스를 깔끔하게 재시작합니다.
4. **자동 알림 배너 억제 (`ToolbarFitHelper.showTopToast`, v2.0.9~)**:
   - 구형 `v2.0.0` Base APK의 `UpdateBootstrap`이 백그라운드에서 `"새 업데이트 v..."` 또는 `"업데이트 완료!"` 배너를 띄우려 해도, OTA로 교체되는 `ToolbarFitHelper.showTopToast()`에서 해당 문자열을 즉시 필터링하여 알림이 전혀 뜨지 않게 차단합니다.

### 3.2 핵심 클래스 맵 (`src/kr/hs/gnflhs/whiteboard/`)
| 파일명 | OTA 핫패치 여부 | 핵심 역할 |
|---|---|---|
| `UpdateBootstrap.java` | ❌ **Base APK 전용** | 정적 후크 진입점, `ChildFirstDexClassLoader`, 백그라운드 OTA 다운로더. **OTA DEX에서 제외됨!** |
| `OtaManualUpdater.java` | ✅ OTA 포함 | 수동 업데이트 다이얼로그 (`메뉴 → 업데이트`), SHA-256 검증 다운로드, 프로세스 자동 재시작 |
| `SmartPenManager.java` | ✅ OTA 포함 | 전역 `dispatchTouchEvent` 라우터, 스마트펜 도형·스플라인 인식/이동/재생, 형광펜 이음새 리페인트 |
| `InkShapeRecognizer.java` | ✅ OTA 포함 | 직선·원/타원(자동 절충 피팅)·삼각형·사각형(`±10°` 스냅)·스플라인 곡선 인식 엔진 |
| `SmartPenOverlayView.java` | ✅ OTA 포함 | 스마트펜 실시간 프리뷰 및 **드래그 후 멈춤 → 재드래그 전체 이동(원·스플라인 등)** 오버레이 |
| `DietManager.java` | ✅ OTA 포함 | 메뉴/팝업 커스터마이징(`업데이트`, `앱 나가기`, `PDF 불러오기`), 4번째 형광펜 슬롯, 도형 선 두께 슬라이더, 전체화면 `도형` 버튼 접힘 방지 |
| `QuickColorBarManager.java` | ✅ OTA 포함 | 배경색 대비 7계열×2단계(14색) 퀵 팔레트, 가는펜(A)/굵은펜(B) 독립 형광펜 상태 관리 |
| `ToolbarFitHelper.java` | ✅ OTA 포함 | 펜글씨+도형만 삭제(`삭제`), 폭맞춤/쪽맞춤, `forceRepaintWhiteboard`, 상단 중앙 터치 통과형 배너(`showTopToast`) |
| `PdfPicker.java` | ✅ OTA 포함 | SAF PDF 선택, FHD/QHD/4K 페이지 선택, `☐ 캐시에 저장`(기본 해제), 항상 다음 페이지 삽입 |
| `PdfCacheManager.java` | ✅ OTA 포함 | 최대 3 GB LRU 내부 캐시, 마지막 페이지 기억, SHA-256 4자리 PIN 잠금/단일 세션 자동 재잠금 |
| `PdfRecentSubmenu.java` | ✅ OTA 포함 | 최근 PDF 옆으로 펼침 메뉴, 4자리 PIN 키패드, 길게 눌러 잠금/삭제 다이얼로그 |
| `PdfLinkQrManager.java` | ✅ OTA 포함 | `선택` 툴 터치 시 PDF 내부 `/URI` 하이퍼링크 및 4K 벡터 QR 코드(ZXing) 인식/열기 |
| `LassoCaptureManager.java` / `LassoOverlayView.java` | ✅ OTA 포함 | 4K 벡터 재렌더링 올가미 캡처 → 새 페이지 삽입 |
| `AdaptiveStrokeSmoother.java` / `SmartPenRecognizer.java` | ✅ OTA 포함 | 필기 좌표 보정 및 보조 인식 유틸 |

### 3.3 순정 Seewo EasiNote 내부 리플렉션 맵 (바이트코드 검증 완료)
| 순정 클래스 / 필드 | 역할 | 주의사항 |
|---|---|---|
| `PlainWhiteboardActivity.e` | `ToolbarView` | `getPen()`, `getGeometry()`, `e` (`d4` 펜 팝업), `f` (`m4` 도형 팝업) |
| `PlainWhiteboardActivity.t` | `p4.a` | `t.a()` → `stateHolder`, `stateHolder.m0()` → 현재 `Page` (`size()`, `get(i)`) |
| `stateHolder.R(Rect, boolean)` | 캔버스 리페인트 | `(null, true)` 호출 시 제스처를 깨지 않고 벡터 레이어만 깔끔하게 리페인트 |
| `stateHolder.m()` | 프레젠터 리셋 | 제스처/드래그 상태를 강제 초기화하므로 **드래그 도중 절대 호출 금지** |
| `com.seewo.easinote.n4.g.b()` | 듀얼펜 저장소 | `c(p)` 색상, `d(p)` 굵기, `e(p)` 타입 (`0=손가락, 1=가는펜, 2=굵은펜`) |
| `ToolbarView.O(ToolType,int,float)` | **호출 금지(위험)** | 내부에서 `d4.l1(2)`를 호출해 탭을 `굵은펜`으로 강제 점프시키고 슬라이더를 끝으로 밈. 대신 `d4.p.e(ToolType)` + `d4.p.l(tab)` 직접 호출 |
| `com.seewo.libshapes.interfaces.IStroke` | 2D 도형 | `getStrokeWidth()` / `setStrokeWidth(float)` |
| `com.seewo.libshapes.AbstractPolygon` | 3D 입체도형 | `Abstract3dShape` 상위 클래스. `IStroke`가 아닌 **`getStroke()` / `setStroke(float)`** 사용 |

### 3.4 GNFL NOTE OTA 빌드 및 배포 명령
```powershell
cd C:\Work\GNFLNOTE-V2.0
# 1. OTA DEX 빌드 (PatchVersion을 기존보다 +1 증가)
powershell -ExecutionPolicy Bypass -File ".\scripts\build_ota.ps1" -PatchVersion 211 -PatchName "2.0.11" -Notes "변경 내용"

# 2. PowerShell 5.1 한글 깨짐 방지용 UTF-8 정규화 (필수!)
python -c "import json; p=r'C:\Work\GNFLNOTE-V2.0\ota\version.json'; d=json.load(open(p,'r',encoding='utf-8-sig')); d['releaseNotes']='변경 내용'; json.dump(d, open(p,'w',encoding='utf-8',newline='\n'), ensure_ascii=False, indent=2)"

# 3. Git 동기화 및 푸시 (반드시 fetch + rebase 후 push)
git fetch origin main
git add src/ scripts/ ota/gnfl_patch.dex ota/version.json
git commit -m "OTA v2.0.11: 변경 내용"
git rebase origin/main
git push origin main
```

---

## 4. GNFLPDF (`kr.hs.gnflhs.gnflpdf`, v1.0.4) 완전 아키텍처

`GNFLPDF`는 Seewo EasiNote 래핑 없이 **100% 순수 Java + Android SDK(`aapt2` + `javac` + `d8` + `zipalign` + `apksigner`)로 처음부터 작성된 초고속 4K 세로 스크롤 PDF 판서 앱**입니다.

### 4.1 초저지연(0.21ms) 하드웨어 판서 엔진 (`Amlogic T982 OSD[1]`)
전자칠판의 순정 화이트보드와 동일한 **0.21ms 하드웨어 오버레이 잉크 가속**을 구현했습니다.
- **JNI 브리지**: `src/com/seewo/easinote/accelerator/base/CvtRenderNativeInterface.java`
  - **패키지명과 클래스명이 반드시 `com.seewo.easinote.accelerator.base.CvtRenderNativeInterface`여야 합니다.** (`libaccelerator_base.so` 내부 JNI 심볼 바인딩이 이 이름에 하드코딩되어 있음)
- **필수 네이티브 라이브러리 (`gnflpdf/lib/armeabi-v7a/`)**:
  - `libaccelerator_base.so` (Seewo OSD[1] 렌더러)
  - `libmtal.so` (Amlogic T982 하드웨어 추상화)
  - `libc++_shared.so` (C++ 런타임)
  - `AndroidManifest.xml`에 `android:extractNativeLibs="true"` 필수!
- **래퍼 클래스 (`HardwareInkAccelerator.java`)**:
  - **깜빡임 0% Keep-Alive 패턴**: 펜을 뗄 때 `setDrawingMode(false)`를 호출하면 화면 전체가 검게 깜빡입니다. 대신 `clearOverlayKeepActive()` (`cleanScreen` + `renderScreen`)로 오버레이만 즉시 지우고 `OSD[1]`을 계속 켜 둡니다.
  - **실시간 2차 베지어 곡선 (`drawQuadSegmentAndFlush`)**: 펜 이동 중에도 중점 2차 베지어로 세분화해 `OSD[1]`에 직접 그리므로 꺾임 없이 GNFLNOTE 수준의 부드러운 실시간 필기가 가능합니다.
  - 하드웨어 가속을 지원하지 않는 일반 기기에서는 자동으로 소프트웨어 Canvas 렌더링으로 안전 폴백합니다.

### 4.2 480p GPU 60fps 스크롤 + 4K 뷰포트 클리핑 렌더링 (`ScrollPdfSurfaceView.java`)
- **스크롤/줌 중 (60fps)**: `SurfaceView.getHolder().lockHardwareCanvas()` (GPU 가속) + `Choreographer` VSync 루프로 저해상도(480p) 페이지 프리뷰를 60fps로 매끄럽게 스크롤/확대합니다.
- **정지 후 선명화 (4K, `133~205ms`)**: 스크롤이 멈추면 현재 화면 뷰포트에 보이는 영역만 정확히 클리핑하여 `PdfRenderer`로 **4K 원본 해상도 타일**을 비동기 렌더링해 교체합니다. (메모리 폭주 방지 + 초선명 글씨)
- **여백 판서 지원**: 최소 배율 = 쪽맞춤(`Fit Page`), PDF 좌우 연회색 여백(`#F1F5F9`)까지 자유롭게 판서 가능합니다.

### 4.3 핵심 기능 및 클래스 맵 (`gnflpdf/src/kr/hs/gnflhs/gnflpdf/`)
| 파일명 | 핵심 역할 |
|---|---|
| `MainActivity.java` | GNFLNOTE 스타일 3-카드 하단 툴바, 왼쪽 `페이지` 버튼, 1:1 펜/형광펜 굵기 슬라이더, 메뉴 팝업(`PDF 열기`, `최근 PDF`, `🔄 업데이트 확인`, `앱 종료`). **시작 시 자동 업데이트 팝업 없음** |
| `ScrollPdfSurfaceView.java` | 480p GPU 60fps + 4K 뷰포트 타일 렌더러, 0.21ms OSD[1] 실시간 판서, 손바닥/손등 동적 원형 지우개(`1.65×`, 반경 `115~300px`), 영역 선택 지우개(빨간 점선 박스 1-Undo), 스마트펜(직선/원/타원/삼각형/사각형/스플라인 + **재드래그 전체 이동**), 하이퍼링크/QR 탭 연동 |
| `HardwareInkAccelerator.java` | Amlogic T982 `OSD[1]` JNI 안전 래퍼, `clearOverlayKeepActive`, `drawQuadSegmentAndFlush` |
| `InkShapeRecognizer.java` / `InkMathHelper.java` | 스마트펜 기하 도형 & 스플라인 인식 + 도형/스플라인 평행이동 수학 유틸 |
| `PdfPageSelectorDialog.java` | 좌측 썸네일 그리드 + 우측 대형 미리보기 분할 페이지 이동 다이얼로그 |
| `PdfBrowserDialog.java` / `PdfPicker.java` | USB/내부저장소 PDF 탐색기, `☐ 캐시에 저장`(기본 해제) 옵션 |
| `PdfCacheManager.java` / `RecentPdfDialog.java` | 최대 3 GB LRU 캐시, 마지막 페이지/줌 복원, 길게 눌러 삭제 또는 4자리 SHA-256 PIN 잠금 |
| `PdfLinkQrManager.java` | PDF `/URI` 하이퍼링크 파싱 + ZXing QR 코드 인식 및 브라우저 열기 |
| `ColorPickerDialog.java` / `DominantColor.java` | HSV 커스텀 컬러 피커 & 배경색 대비 계산 |
| `GithubUpdateManager.java` / `ApkFileProvider.java` | GitHub `gnflpdf/ota/version.json` 조회, SHA-256 검증, `FileProvider` 기반 원클릭 APK 업데이트 |

### 4.4 GNFLPDF 빌드 및 OTA 배포 명령
```powershell
cd C:\Work\GNFLPDF
# 1. AndroidManifest.xml의 android:versionCode / android:versionName 증가
# 2. 빌드 + 서명 + version.json 생성 + GitHub main 자동 푸시:
powershell -ExecutionPolicy Bypass -File ".\publish_ota.ps1" -Notes "업데이트 설명"
# (로컬 빌드만 필요할 때: .\build.ps1 → C:\Work\GNFLPDF\GNFLPDF.apk 생성)
```

---

## 5. ★ AI 개발자 필독: 절대 하면 안 되는 것들 (10대 치명적 함정 & 황금 규칙)

이 프로젝트에서 실제로 발생해 해결한 치명적 버그들입니다. **어떤 AI도 아래 10가지 규칙을 절대 위반하지 마세요.**

### Rule 1. [GNFL NOTE] `UpdateBootstrap`에 새 메서드를 추가해 OTA 클래스에서 호출 금지!
- **사고 사례 (`v2.0.4~v2.0.9`)**: `UpdateBootstrap.class`는 `build_ota.ps1`에서 OTA DEX(`gnfl_patch.dex`)로부터 **의도적으로 제외**됩니다. `v2.0.4`에서 `UpdateBootstrap.showManualUpdateDialog()`를 추가하고 `DietManager`(OTA 클래스)에서 호출했더니, `v2.0.0` Base APK가 깔린 칠판에서 메뉴 클릭 시 **`NoSuchMethodError`로 즉시 강제종료**되었습니다.
- **황금 규칙**: OTA 클래스(`DietManager`, `SmartPenManager` 등)는 `v2.0.0` Base APK의 `UpdateBootstrap`에 이미 존재하는 메서드(`getActivePatchVersion()`, `getActivePatchName()`, `BASE_VERSION_CODE`)만 호출하세요. 새로운 기능·UI는 반드시 **`OtaManualUpdater.java`처럼 OTA DEX에 포함되는 별도 클래스**에 작성하세요.

### Rule 2. [GNFL NOTE] `ToolbarView.O()` 및 `stateHolder.m()` 함부로 호출 금지
- `ToolbarView.O(ToolType, int, float)`는 내부적으로 `d4.l1(2)`를 호출해 펜 탭을 `굵은펜`으로 강제 이동시키고 슬라이더를 끝으로 밀어버립니다. 대신 `d4.p.e(ToolType)` + `d4.p.l(tab)`를 직접 호출하세요.
- `stateHolder.m()`은 현재 제스처/프레젠터를 리셋하므로 드래그 중 절대 호출하지 말고, 캔버스만 갱신할 때는 `stateHolder.R(null, true)`를 사용하세요.

### Rule 3. [GNFL NOTE] 3D 입체도형 선 굵기 API 구분
- 2D 도형은 `IStroke.setStrokeWidth(float)`이지만, 3D 입체도형(`Abstract3dShape` → `AbstractPolygon`)은 `IStroke`를 구현하지 않으며 **`AbstractPolygon.setStroke(float)`**를 사용합니다.

### Rule 4. [GNFLPDF] `CvtRenderNativeInterface` 패키지명·클래스명 절대 변경 금지
- `com.seewo.easinote.accelerator.base.CvtRenderNativeInterface`의 패키지명이나 메서드 시그니처를 한 글자라도 바꾸면 `libaccelerator_base.so` JNI 바인딩(`UnsatisfiedLinkError`)이 즉시 깨집니다.

### Rule 5. [GNFLPDF] 펜 뗄 때 `setDrawingMode(false)` 호출 금지
- 획이 끝날 때마다 `setDrawingMode(false)`를 껐다 켜면 Amlogic T982 `OSD[1]` 레이어가 재초기화되며 화면 전체가 검게 깜빡입니다. 반드시 `clearOverlayKeepActive()`를 사용하고, 액티비티 종료/일시정지(`onPause`) 시에만 가속기를 해제하세요.

### Rule 6. [GNFLPDF] 서명 키스토어(`gnflpdf/keystore/release.keystore`) 유지 필수
- Android는 같은 패키지명(`kr.hs.gnflhs.gnflpdf`)이라도 서명 키가 다르면 기존 앱 위 덮어쓰기(OTA 업데이트)를 거부합니다. 반드시 저장소의 `gnflpdf/keystore/release.keystore`로 서명하세요.

### Rule 7. [공통] 자동 업데이트 알림 팝업/배너 띄우지 않기
- 교실 수업 중 방해가 되지 않도록 **두 앱 모두 앱 실행 시 자동 업데이트 알림 팝업/배너를 표시하지 않는 것**이 확정 정책입니다.
- 수동 확인은 `GNFL NOTE`: `메뉴 → 업데이트`, `GNFLPDF`: `메뉴 → 🔄 업데이트 확인`에서만 동작합니다.

### Rule 8. [공통] PowerShell 5.1 UTF-8 한글 JSON 깨짐 방지
- Windows PowerShell 5.1의 `ConvertTo-Json` / `WriteAllText`는 한글 문자열을 깨뜨리거나 `\uXXXX`로 이스케이프할 수 있습니다. `version.json` 생성 후 반드시 Python(`encoding='utf-8'`, `ensure_ascii=False`)으로 검증/정규화하세요.

### Rule 9. [공통] 단일 저장소 내 두 앱 Git 충돌 방지
- 루트(`src/`, `scripts/`, `ota/`)는 `GNFL NOTE`, `gnflpdf/`는 `GNFLPDF` 전용입니다.
- `GNFL NOTE` 작업 후 커밋할 때 `gnflpdf/`를 건드리지 말고, `GNFLPDF`의 `publish_ota.ps1`는 스테이징 클론에서 `gnflpdf/`만 갱신합니다.
- 푸시 전 항상 **`git fetch origin main` → `git rebase origin/main` → `git push origin main`** 순서를 지키세요.

### Rule 10. [공통] 스마트펜 스플라인/도형 드래그 이동(Drag-to-Translate) 유지
- 두 앱 모두 스마트펜으로 곡선(스플라인)이나 원/도형을 그린 뒤 멈추어 보정된 상태에서, **손을 떼지 않고 다시 드래그하면 보정된 도형·스플라인 전체가 평행이동**되어 위치를 미세 조정할 수 있어야 합니다.

---

## 6. 전체 소스코드 레퍼런스

다른 AI가 이 저장소에서 코드를 직접 읽거나 전체 코드를 한 번에 컨텍스트에 올려 재구현할 수 있도록, 모든 소스코드가 원본 파일과 마크다운 번들 두 가지 형태로 100% 보존되어 있습니다.

1. **GNFL NOTE 전체 소스 전문 (36개 파일)**: [`docs/FULL_SOURCE_GNFLNOTE.md`](./docs/FULL_SOURCE_GNFLNOTE.md)
2. **GNFLPDF 전체 소스 전문 (23개 파일)**: [`docs/FULL_SOURCE_GNFLPDF.md`](./docs/FULL_SOURCE_GNFLPDF.md)
3. **GNFL NOTE 초기 리버스 엔지니어링 기록**: [`ARCHITECTURE_AND_HANDOFF.md`](./ARCHITECTURE_AND_HANDOFF.md)
