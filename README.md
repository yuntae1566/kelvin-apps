# 100일 스쿼트 · 단식 타이머: Play 스토어 출시 가이드

기존 두 앱(squat100.apk, fasting-timer-v1.1.apk)을 광고 수익형으로 바꾼 Android 프로젝트입니다.
빌드는 GitHub Actions가 대신 해 주므로 PC에 Android Studio를 설치할 필요가 없습니다.

## 바뀐 점

| 항목 | 내용 |
|---|---|
| 광고 | 화면 하단 배너 + 전면 광고. 전면 광고는 스쿼트 '오늘 목표 달성' 직후, 단식 '종료' 직후에만 뜹니다. 최소 3분 간격, 하루 최대 3회, 앱 실행 후 1분 동안은 띄우지 않습니다. |
| 대상 Android | targetSdk 36 (2026년 8월 31일부터 Play 신규 앱 필수 조건) |
| 화면 | Android 15 이상의 전체 화면(edge-to-edge) 대응. 상태바·내비게이션바·키보드에 화면이 가리지 않음 |
| 권한 정리 | `USE_EXACT_ALARM` 삭제 (Play에서 알람시계·캘린더 앱만 허용). `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` 삭제 (심사 거절 위험). '배터리 최적화 제외' 버튼은 시스템 설정 목록을 여는 방식으로 변경 |
| 패키지명 | 그대로 유지 (`kr.squat100.app`, `com.kelvin.fasting`) |

> ⚠️ 서명 키가 바뀌므로, 지금 폰에 설치된 기존 앱 위에 덮어 설치할 수 없습니다. **기존 앱에서 백업을 먼저** 하고 삭제한 뒤 새 버전을 설치하세요. 스쿼트는 '백업 복사', 단식은 '백업 공유' 기능을 쓰면 됩니다.

---

## 1단계: GitHub에서 빌드하기 (PC 필요, 약 20분)

1. github.com 가입 → 오른쪽 위 **+ → New repository**
   - 이름: `kelvin-apps`, **Public** 선택 (개인정보처리방침 페이지를 무료로 호스팅하려면 Public이어야 합니다)
2. 저장소 화면에서 **uploading an existing file** → 이 zip을 푼 폴더 **안의 내용 전체**를 끌어다 놓고 Commit
   - `.github/workflows/build.yml`이 올라갔는지 확인하세요. 숨김 폴더라 빠질 수 있습니다. 빠졌다면 **Add file → Create new file**에서 경로에 `.github/workflows/build.yml`을 입력하고 내용을 붙여 넣으세요.
3. **Settings → Secrets and variables → Actions → New repository secret**으로 4개 등록 (값은 `keystore-info.txt`에 있음)
   - `UPLOAD_KEYSTORE_B64`, `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS`, `UPLOAD_KEY_PASSWORD`
4. **Actions → Build release → Run workflow**를 누르고 5~10분 기다립니다.
5. 완료되면 화면 아래 **Artifacts**에서 `squat100-release`, `fasting-release`를 내려받습니다.
   - `.apk`: 폰에 직접 설치해서 테스트하는 용도
   - `.aab`: Play Console에 업로드하는 용도

처음 빌드는 **테스트 광고**로 나옵니다. 화면에 "Test Ad"라고 표시되면 정상입니다.

## 2단계: AdMob 실제 광고 연결

1. admob.google.com → **앱 → 앱 추가** → Android → "앱이 스토어에 등록되어 있나요?"에 **아니요** → 앱 이름 입력. 두 앱 모두 등록합니다.
2. 앱마다 광고 단위 2개 생성: **배너(Banner)** 1개, **전면 광고(Interstitial)** 1개
3. GitHub 저장소에서 `squat/ads.properties`, `fasting/ads.properties`를 열어 연필 아이콘으로 수정
   - `ADMOB_APP_ID` = 앱 ID (`~`가 들어간 값)
   - `BANNER_ID`, `INTERSTITIAL_ID` = 광고 단위 ID (`/`가 들어간 값)
4. Commit하면 자동으로 다시 빌드됩니다.

> 실제 광고 ID로 빌드한 앱에서는 **본인이 광고를 누르지 마세요.** AdMob 계정이 정지될 수 있습니다.

## 3단계: 개인정보처리방침 페이지 공개

1. `docs/privacy-squat.html`, `docs/privacy-fasting.html`에서 `YOUR_EMAIL@gmail.com`을 개발자 이메일로 바꿉니다.
2. **Settings → Pages → Branch: main / folder: /docs → Save**
3. 1~2분 뒤 아래 주소가 열리면 완료입니다.
   - `https://<GitHub아이디>.github.io/kelvin-apps/privacy-squat.html`
   - `https://<GitHub아이디>.github.io/kelvin-apps/privacy-fasting.html`

## 4단계: Play Console 등록 (앱마다 반복)

**앱 만들기** → 앱 이름 / 기본 언어 한국어 / 앱 / 무료

**앱 콘텐츠**(대시보드의 '앱 설정') 항목 답변:

| 항목 | 답변 |
|---|---|
| 개인정보처리방침 | 3단계의 URL |
| 앱 액세스 권한 | 모든 기능을 제한 없이 사용 가능 |
| 광고 | **예, 광고가 포함되어 있습니다** |
| 콘텐츠 등급 | 설문 진행 (폭력·성인 요소 모두 '아니요') |
| 타겟층 | 18세 이상 |
| 데이터 보안 | 아래 표 참고 |
| 건강 앱 | 피트니스/건강 관련 앱으로 선언 (스쿼트: 운동·피트니스, 단식: 식단·영양) |
| 전체 화면 인텐트 (단식만) | 알람 기능에 사용한다고 선언. 승인되지 않으면 사용자가 앱 설정에서 직접 허용하는 방식으로 동작합니다 |

**데이터 보안 답변** (사용자 기록은 기기에만 저장되므로 '수집'에 해당하지 않음. AdMob SDK가 수집하는 항목만 신고)

- 데이터 수집·공유: **예**
- 수집 항목: **위치 → 대략적 위치**, **앱 정보 및 성능 → 비정상 종료 로그, 진단**, **기기 또는 기타 ID**
- 용도: 광고 또는 마케팅, 분석, 사기 방지·보안
- 공유: 예 (광고 목적, Google)
- 전송 중 암호화: 예
- 정확한 답변 기준은 Google의 "AdMob 데이터 공개" 도움말을 한 번 확인하세요.

**스토어 등록정보**: `STORE_LISTING.md`의 문구, 아이콘(512px), 그래픽 이미지(1024×500)를 사용합니다. 휴대전화 스크린샷 2~8장은 테스트 APK를 설치한 폰에서 직접 캡처하세요.

## 5단계: 비공개 테스트 → 출시

1. **테스트 → 비공개 테스트 → 트랙 만들기** → `.aab` 업로드
2. 테스터 목록에 12명 이상의 Gmail 추가 → 테스터들에게 참여 링크 전달
3. 테스터가 링크에서 **참여** → Play 스토어에서 설치 → 14일 동안 삭제하지 않고 가끔 실행
4. 14일이 지나면 **프로덕션 액세스 신청** → 설문 답변 → 심사 후 출시

같은 12명이 두 앱 테스트에 동시에 참여해도 됩니다.

## 업데이트할 때

`assets/index.html`을 수정해 Commit하면 자동으로 빌드됩니다. 버전 코드는 빌드할 때마다 자동으로 올라갑니다.
