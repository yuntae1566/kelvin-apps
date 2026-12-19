# 100일 스쿼트 · 단식 타이머 — Play 스토어 출시 준비

광고 수익형 Android 앱 두 개의 소스와 출시 문서입니다. 빌드는 GitHub Actions가 대신 하므로 PC에 Android Studio가 필요 없습니다.

| 앱 | 패키지 | 버전 | 광고 |
|---|---|---|---|
| 100일 스쿼트 챌린지 | `kr.squat100.app` | 1.2.0 | 하단 배너 + 전면 광고 |
| 단식 타이머 | `com.kelvin.fasting` | 1.3.0 | 하단 배너 + 전면 광고 |

전면 광고는 스쿼트 '오늘 목표 달성' 직후, 단식 '종료' 직후에만 뜹니다. 최소 3분 간격, 하루 최대 3회, 앱 실행 후 1분 동안은 띄우지 않습니다. targetSdk 36(2026년 8월 31일부터 Play 신규 앱 필수), Android 15 이상의 전체 화면 대응, `USE_EXACT_ALARM`·`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` 권한은 쓰지 않습니다.

---

## 1. 완료된 상태 (2026-12-16)

**① GitHub 저장소 — 완료**
- https://github.com/yuntae1566/kelvin-apps (Public, `main`)
- `.github/workflows/build.yml`: `main`에 push되면 자동으로 AAB·APK를 만들어 `squat100-release`, `fasting-release` 아티팩트로 올립니다. Actions 화면에서 **Run workflow**로 직접 돌릴 수도 있습니다.

**② AdMob 실제 광고 ID 양쪽 앱 반영 — 완료**
`ads.properties`의 테스트 ID 3줄을 실제 값으로 교체했습니다. 애드센스 게시자 `ca-app-pub-5066443794138970` (Maeil Lab / 하윤태).

| 항목 | 100일 스쿼트 | 단식 타이머 |
|---|---|---|
| 앱 ID | `ca-app-pub-5066443794138970~4320667075` | `ca-app-pub-5066443794138970~8283962819` |
| 배너 | `…/5813198799` (squat_banner) | `…/5324571646` (fasting_banner) |
| 전면 | `…/5707715022` (squat_interstitial) | `…/1385326632` (fasting_interstitial) |

**③ Actions 서명 시크릿 4개 등록 — 완료**
`UPLOAD_KEYSTORE_B64`, `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS`, `UPLOAD_KEY_PASSWORD`. 빌드 로그의 `Restore upload keystore` 단계가 통과하며, 릴리스 빌드는 디버그 키가 아닌 업로드 키로 서명됩니다.

**④ 정식 서명 AAB·APK 빌드 — 완료**
`Build AAB and APK` → 아티팩트 `squat100-release`, `fasting-release`에 `.aab`(Play 업로드용)와 `.apk`(폰 설치 테스트용)가 함께 생성됩니다. 버전 코드는 `100 + 워크플로 실행 번호`로 자동 증가합니다(실행 2번 → 102, 이번 빌드 → 103).

**⑤ 개인정보처리방침 공개 — 완료** (GitHub Pages, `main` / `/docs`, HTTP 200 확인)
- https://yuntae1566.github.io/kelvin-apps/privacy-squat.html
- https://yuntae1566.github.io/kelvin-apps/privacy-fasting.html

**⑥ R8 난독화·구버전 라이브러리 정리 — 2026-12-19, `fix/play-console-dex-and-fragment` 브랜치**
- release 빌드에 `minifyEnabled true` + `proguard-android-optimize.txt` + 모듈별 `proguard-rules.pro` 적용. 웹뷰 JS 브리지(`@JavascriptInterface` 메서드)와 매니페스트 컴포넌트만 이름을 유지합니다.
- `play-services-basement`가 끌어오던 `androidx.fragment:fragment:1.1.0`을 1.9.2로 명시 업그레이드.
- 빌드된 AAB의 `BUNDLE-METADATA/com.android.tools/r8.json` 기준 축소·최적화·난독화 모두 93% 내외(Google 기준 25% 이상).
- R8 mapping은 AAB의 `BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map`에 자동 포함되며 Play Console 디오브퓨스케이션 파일로도 쓸 수 있습니다.

---

## 2. 남은 단계: Play Console

개발자 계정: **Maeil Lab** (개인 계정, 소유자 maeillab.dev@gmail.com, 개발자 계정 ID `5718096673253756237`).

**현재 막혀 있는 지점**: 본인 확인(신원 확인)과 전화번호 인증이 끝나지 않아 홈에 "앱을 만들려면 계정 확인을 완료하세요"가 뜨고 `앱 만들기` 버튼이 비활성입니다. 이 두 가지를 먼저 마쳐야 아래 단계로 갑니다.

**① 계정 확인**
1. 본인 확인: 정부 공식 신분증 업로드 → 심사 며칠 소요
2. 전화번호 인증: 본인 인증 승인 후 진행
3. 계정 관리 화면의 **Android 개발자 인증**(패키지 이름 등록) 항목도 함께 확인

**② 앱 만들기 → 앱 콘텐츠 답변** (앱마다 반복)

앱 만들기: 앱 이름 / 기본 언어 한국어 / 앱 / 무료

| 항목 | 답변 |
|---|---|
| 개인정보처리방침 | 위 ⑤의 URL (앱별로 해당 페이지) |
| 앱 액세스 권한 | 모든 기능을 제한 없이 사용 가능 |
| 광고 | **예, 광고가 포함되어 있습니다** |
| 콘텐츠 등급 | 설문 진행 (폭력·성인 요소 모두 '아니요') |
| 타겟층 | 18세 이상 |
| 건강 앱 | 피트니스/건강으로 선언 (스쿼트: 운동·피트니스, 단식: 식단·영양) |
| 전체 화면 인텐트 (단식만) | 알람 기능에 사용한다고 선언 |

**데이터 보안** — 사용자 기록은 기기에만 저장되므로 '수집'에 해당하지 않고, AdMob SDK가 수집하는 항목만 신고합니다.
- 수집·공유: **예**
- 수집 항목: 위치 → 대략적 위치 / 앱 정보 및 성능 → 비정상 종료 로그, 진단 / 기기 또는 기타 ID
- 용도: 광고 또는 마케팅, 분석, 사기 방지·보안
- 공유: 예 (광고 목적, Google) / 전송 중 암호화: 예
- 최종 답변은 Google의 "AdMob 데이터 공개" 도움말로 한 번 더 확인

**스토어 등록정보**: `STORE_LISTING.md`의 문구, 아이콘 512px, 그래픽 이미지 1024×500. 휴대전화 스크린샷 2~8장은 테스트 APK를 설치한 폰에서 직접 캡처.

**③ AAB 업로드 → 비공개 테스트 12명 · 연속 14일 → 프로덕션 액세스 신청**
- 테스트 → 비공개 테스트 → 트랙 만들기 → `.aab` 업로드 → 테스터 Gmail 12명 이상 추가
- 테스터가 참여 링크에서 참여 → 설치 → 14일 동안 삭제하지 않고 가끔 실행
- 14일 뒤 프로덕션 액세스 신청 → 설문 → 심사 후 출시
- 같은 12명이 두 앱 테스트에 동시에 참여해도 됩니다.

**④ 출시 후 AdMob 연결**
AdMob 앱 화면의 **스토어 추가**로 Play 스토어 앱을 연결해야 광고 검토가 끝나고 게재 한도가 풀립니다. 현재 두 앱 모두 "검토 필요 — 광고 게재가 제한됨(스토어 미연결)" 상태입니다.

**⑤ AdMob 지급 계정 본인 인증**
애드센스 결제 계정에 "본인에 관한 정보를 입력하세요" 항목이 남아 있습니다. 수입이 지급 기준액(US$100)에 도달하기 전에 마쳐야 지급이 막히지 않습니다. 이름·전화번호·주민등록번호는 계정 소유자가 직접 입력해야 합니다.

---

## 3. 빌드·업데이트 방법

1. `squat/src/main/assets/index.html`(또는 `fasting/...`)을 고쳐 `main`에 commit·push → Actions가 자동 빌드
2. 수동 실행: Actions → **Build release** → **Run workflow** (브랜치를 고르면 `main`을 건드리지 않고 그 브랜치로 빌드합니다)
3. 완료 후 Artifacts에서 `squat100-release` / `fasting-release` 내려받기
4. 버전 코드는 실행할 때마다 자동으로 올라가므로 따로 수정할 필요가 없습니다

---

## 4. 주의사항

- **업로드 키스토어와 비밀번호는 이 저장소에 올리지 마세요.** 값은 `keystore-info.txt`(로컬 보관)에 있고, Actions에는 시크릿으로만 들어가 있습니다. 한 번 올린 AAB의 서명 키는 바꿀 수 없으니 키스토어를 잃어버리면 같은 앱을 업데이트할 수 없습니다.
- 서명 키가 예전 APK와 다르므로, 폰에 설치된 기존 앱 위에 덮어 설치되지 않습니다. 기존 앱에서 백업(스쿼트 '백업 복사', 단식 '백업 공유')을 먼저 하고 삭제한 뒤 새 버전을 설치하세요.
- 실제 광고 ID로 만든 앱에서는 **본인이 광고를 누르지 마세요.** AdMob 계정이 정지될 수 있습니다. 설치 테스트는 테스트 ID 빌드로 하는 편이 안전합니다.
- 개인정보처리방침에서 앱이 실제로 하는 일과 다른 부분이 생기면(새 SDK·새 권한 등) Play 심사 전에 해당 페이지를 함께 고쳐야 합니다.
