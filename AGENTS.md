# AGENTS.md — Pandora Unofficial

Android-клиент (Kotlin + Jetpack Compose) для сигнализаций Pandora. Неофициальный.
Пакет: `com.eva.inc.pandora.unofficial`, debug-вариант — `.debug`.

## Быстрый старт

1. Нужны JDK 17–25 (Android Studio JBR подходит) и Android SDK (`sdk.dir` в `local.properties`).
2. **OAuth-клиент Pandora в репозитории не хранится.** Задайте его одним из способов:
   - в `local.properties` (файл в `.gitignore`):
     ```properties
     pandora.oauth.clientId=<client_id>
     pandora.oauth.clientSecret=<client_secret>
     ```
   - или переменными окружения `PANDORA_OAUTH_CLIENT_ID` и `PANDORA_OAUTH_CLIENT_SECRET`.
3. Сборка:
   ```bash
   ./gradlew :app:assembleDebug      # APK: app/build/outputs/apk/debug/app-debug.apk
   ./gradlew :app:testDebugUnitTest  # юнит-тесты
   ```
   Для сборки из терминала можно указать `JAVA_HOME` на Android Studio JBR:
   `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`.
   Если домашний Gradle-каталог недоступен (sandbox), задайте локальный:
   `GRADLE_USER_HOME="$PWD/.gradle-home"`.

## Безопасность и правила для агентов

- **Не коммитьте и не публикуйте секреты**: `local.properties`, `keystore/`, `*.keystore`, `*.jks`,
  `key.properties`, `jadx/`, `apk/`, `build/`, `.gradle/`, `.gradle-home/`, `.idea/`. Они уже в `.gitignore`.
- Не добавляйте OAuth `client_id`/`client_secret` (и любые токены, логины, номера реальных людей) в код,
  README, AGENTS.md, тесты и demo-данные. Все реальные значения — только в `local.properties`.
- Секретов в истории git нет. Если случайно попали в рабочую копию — удалите до `git add`, а не после коммита.
- Перед push убедитесь, что `git grep -i "Inf_\|secret\|token"` не находит реальных значений.
  Тестовые токены вида `"token"` и `demo`-данные в юнит-тестах допустимы.
- Не меняйте `User-Agent` (`PandoraConnect/1.0 (Android)`) без проверки на реальном API `pro.p-on.ru` —
  сервер может проверять его формат.

## Структура

- `app/src/main/kotlin/com/eva/inc/pandora/unofficial/`
  - `MainActivity.kt`, `PandoraApp.kt` — точка входа, ручной DI, `ImageLoader`/OkHttp
  - `core/` — `Api.kt` (Retrofit + OAuth Basic), `Repository.kt` (фасад), `Session.kt` (DataStore),
    `Models.kt` (DTO), `WsClient.kt` (WebSocket), `Commands.kt`, `Notifier.kt`, `StateEvents.kt`, demo-данные
  - `ui/` — Compose-экраны: `login/`, `main/` (главный, телеметрия, TPMS), `events/`, `tracks/`,
    `profile/`, `components/`, `theme/`, `Navigation.kt`
- `app/src/test/kotlin/...` — юнит-тесты (JUnit4 + coroutines-test), DTO-фикстуры с вымышленными данными.
- `API_REVERSE.md` — карта API официального приложения (разбор APK), значения секретов замаскированы.
- `README.md` — пользовательская документация, скриншоты в `screenshots/`.

## Полезно знать

- Демо-режим включается на экране входа (см. README); его данные лежат в `ui/main/DemoState.kt`.
- Новые строки интерфейса — на русском.
- После правок кода запускайте `:app:testDebugUnitTest`; при изменении Gradle-конфигурации — `assembleDebug`.
