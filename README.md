# Book-on-Android-v1

BookOn Android 앱입니다. 도서 검색, 도서관 정보, 대출 내역과 독서마라톤 연동을 위한 화면 및 서버 연동 코드가 있습니다. 실제 서비스 동작 여부는 별도 검증이 필요합니다.

## 기술 구성

- Kotlin 2.3.21, Android Gradle Plugin 9.2.1, Gradle 9.4.1
- Jetpack Compose, Material 3, Navigation 3, ViewModel과 StateFlow
- Hilt, Retrofit, OkHttp, kotlinx.serialization, DataStore, Coil
- Firebase Messaging과 WorkManager

## 빌드 요구사항

- Gradle 데몬 JDK 21, Android SDK compileSdk 37, minSdk 34
- Android Studio 최소 호환 버전: 확인 필요. `targetSdk`는 앱 빌드 파일에 명시되지 않았습니다.
- Android Studio에서 SDK 경로를 설정하고 프로젝트 담당자에게 `app/google-services.json`의 준비 방법을 확인합니다. 비밀 값이나 개인 설정 파일은 저장소에 추가하지 않습니다.
- 서버 주소와 네트워크 설정은 `app/build.gradle.kts`의 BuildConfig 설정을 따릅니다. 서버 환경과 가용성은 확인 필요입니다.

## 프로젝트 구조

Gradle 모듈은 `:app`입니다. `app/src/main/java/com/teamnative/bookon/` 아래 `app`, `core`, `feature`, `navigation` 패키지로 구성됩니다. 기능별 화면, 도메인, 데이터 코드는 `feature`에 있습니다. 단위 테스트는 `app/src/test`, 계측 테스트는 `app/src/androidTest`에 있습니다.

## 빌드와 검증

다음 명령은 프로젝트 CI 설정을 참고한 예시입니다. 이 문서 작성 시 직접 실행하지 않았습니다.

```bash
./gradlew :app:compileDebugKotlin --stacktrace
./gradlew :app:testDebugUnitTest --stacktrace
./gradlew :app:lintDebug --stacktrace
```

## 참고 사항

PRD는 저장소에서 확인되지 않았습니다. 제품 요구사항과 기능 완료 범위는 확인 필요입니다. CI 설정은 `.github/workflows/ci-build-test.yml`에서 확인할 수 있습니다.
