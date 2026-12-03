# GNFL NOTE & GNFLPDF (경남외국어고등학교 4K 전자칠판 판서 스위트)

4K(`3840×2160`, Amlogic T982) 교실 전자칠판 환경에 최적화한 두 개의 판서 앱과 GitHub OTA 자동 업데이트 파이프라인 저장소입니다.

> 🤖 **다른 AI 에이전트 / 신규 개발자 필독 매뉴얼**
> - 🧭 **마스터 AI 개발 매뉴얼 (아키텍처·빌드·10대 치명적 주의사항)**: [`AI_DEVELOPER_MANUAL.md`](./AI_DEVELOPER_MANUAL.md)
> - 📘 **GNFL NOTE 전체 소스코드 전문 (36개 파일)**: [`docs/FULL_SOURCE_GNFLNOTE.md`](./docs/FULL_SOURCE_GNFLNOTE.md)
> - 📗 **GNFLPDF 전체 소스코드 전문 (23개 파일)**: [`docs/FULL_SOURCE_GNFLPDF.md`](./docs/FULL_SOURCE_GNFLPDF.md)
> - 🗂️ **초기 리버스 엔지니어링 기록**: [`ARCHITECTURE_AND_HANDOFF.md`](./ARCHITECTURE_AND_HANDOFF.md)

---

## 1. GNFL NOTE (`v2.0.10`, 저장소 루트)
- **패키지명**: `com.seewo.easignfl` (순정 Seewo EasiNote 확장 + `~213 KB` 초경량 GitHub DEX 핫패치 OTA)
- **주요 기능**:
  - **GitHub 초경량 OTA (`UpdateBootstrap` + `OtaManualUpdater`)**: Base APK 재설치 없이 `ota/gnfl_patch.dex`만 수동 업데이트(`메뉴 → 업데이트`, 자동 알림 배너 비활성화)
  - **스마트펜 도형·스플라인 보정 + 재드래그 전체 이동**: 직선·원/타원·삼각형·사각형·스플라인 곡선 자동 보정 후 손을 떼지 않고 재드래그하여 위치 이동
  - **PDF 수업 최적화**: `☐ 캐시에 저장`(기본 해제), 3 GB LRU 캐시, 파일별 4자리 SHA-256 PIN 잠금, `선택` 툴 PDF 하이퍼링크(`/URI`)·QR 코드 연결
  - **듀얼펜(가는펜/굵은펜) 3배 반투명 형광펜**, 도형 선 두께 슬라이더(2D/3D/스마트도형), 4K 벡터 올가미 캡처, 폭·쪽맞춤, 펜글씨+도형만 삭제

## 2. GNFLPDF (`v1.0.4`, [`gnflpdf/`](./gnflpdf/))
- **패키지명**: `kr.hs.gnflhs.gnflpdf` (독립 4K 세로 스크롤 PDF 판서 앱 + `~16.9 MB` GitHub APK OTA)
- **주요 기능**:
  - **Amlogic T982 0.21ms `OSD[1]` 하드웨어 판서 가속** (`libaccelerator_base.so` + `libmtal.so` + `libc++_shared.so`) + 실시간 2차 베지어 곡선 + 깜빡임 0% Keep-Alive 오버레이
  - **480p GPU 60fps 스크롤/줌 + 4K 뷰포트 클리핑 선명 렌더링**, 쪽맞춤 + 좌우 여백 판서
  - **동적 손바닥/손등 원형 지우개 (`1.65×`)** + 툴바 **영역 선택 지우개**(1-Undo)
  - **스마트펜(도형·스플라인 재드래그 이동)**, PDF 하이퍼링크/QR 탭, 분할 페이지 선택기, 3 GB LRU 캐시 + 4자리 PIN 잠금, HSV 컬러피커, 수동 업데이트(`메뉴 → 🔄 업데이트 확인`, 자동 알림 팝업 비활성화)
  - 다중 PC 즉시 개발을 위한 `gnflpdf/libs/zxing-core.jar`, `gnflpdf/lib/armeabi-v7a/*.so`, `gnflpdf/keystore/release.keystore` 포함
