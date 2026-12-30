# Pandora Connect (ru.alarmtrade.connect) — карта API

Разбор APK v1.32.10 (2238), `base.apk` + сплиты, снят с телефона через adb.
Декомпиляция: jadx → `jadx/apk/`.

## Общая картина

| Что | Значение |
|---|---|
| Base URL | `https://pro.p-on.ru` |
| WebSocket | `wss://pro.p-on.ru/api/v5/updates/ws?access_token=...` |
| OAuth client | `client_id=<...>`, `client_secret=<...>` — берутся из `local.properties` (`pandora.oauth.clientId` / `pandora.oauth.clientSecret`) или env `PANDORA_OAUTH_CLIENT_ID` / `PANDORA_OAUTH_CLIENT_SECRET` |
| User-Agent | `[PC] <MODEL>, Android <VER>, appVer: 1.32.10 (2238)` |
| `phone_type` | Android = `"2"`, iOS = `"3"`, Huawei = `"4"`; `v` = `"3"` |
| Авторизация | везде `access_token` — либо query-параметр, либо поле формы |
| Формат | `application/x-www-form-urlencoded` (кроме PUT-ов, там JSON-тело) |
| Ошибки | JSON `{"status":"fail"|"Session is expired","error_text":"..."}`, HTTP 401 при истёкшей сессии |

### Сессия (два уровня)

1. **Клиентский токен**: `POST /oauth/token`, HTTP Basic (`<client_id>:<client_secret>`),
   форма `grant_type=client_credentials&scope=tracks,events,settings`.
   Возвращает `{"access_token":"<32 hex>"}` — проверено живьём (HTTP 200).
2. **Пользовательский токен**: `POST /api/users/login` (получает новый `access_token`
   уже «пользовательского» уровня, затем подставляется во все `/api/*`).
3. WebSocket: то же + `?access_token=<user token>`.

Личный кабинет = `access_token` + `id` устройств.

## REST-эндпоинты

### Аутентификация / пользователь
| Метод | URL | Параметры |
|---|---|---|
| POST | `/oauth/token` | form: `grant_type=client_credentials`, `scope`; Basic-заголовок |
| POST | `/api/users/login` | form: `login`, `password`, `access_token`, `v=3`, `utc_offset` (сек), `model`, `app_ver`, `phone_type`, `lang`, `mobile_id`?, `token`? (FCM) |
| POST | `/api/users/register` | form: `email`, `password`, `access_token`, `lang`, `name_i` (имя), `name_f` (фамилия), `name_o` (отчество)? |
| POST | `/api/users/resetpass` | form: `email`, `access_token` |
| POST | `/api/users/logout` | form: `access_token` |
| DELETE | `/api/users/delete?access_token=` | — |
| GET | `/api/users/profile?access_token=` | — |
| PUT | `/api/users/profile?access_token=` | JSON: `name_i`, `name_f`, `name_o`, `password_old`, `password_new` |
| GET | `/api/users/generate_auth_code?access_token=` | → `{code}` |
| POST | `/api/users/update_contact_lang` | form: `access_token`, `lang`, `mobile_id` |
| POST | `/api/users/update_mobile_token` | form: `access_token`, `token` (push), `mobile_id` |

### Устройства (автомобили)
| Метод | URL | Параметры |
|---|---|---|
| GET | `/api/devices?access_token=` | список → `id, name, model, firmware, phone, phone1, photo, type, voice_version, features, permissions` |
| POST | `/api/devices/add` | form: `access_token`, `password` (код привязки), `name` |
| DELETE | `/api/devices?access_token=&id=` | удалить устройство |
| GET | `/api/devices/profile?access_token=` | — |
| PUT | `/api/devices/profile?access_token=` | JSON |
| GET | `/api/devices/settings?access_token=&id=` | настройки сигнализации (`status/error_text` + вложенные) |
| PUT | `/api/devices/settings?access_token=&id=` | JSON |
| POST | `/api/devices/command` | form: `id`, `command`, `access_token`, `comm_params`? (JSON `{"climate_temp": N}`) |
| GET | `/api/updates?access_token=&ts=` | polling: `{ts, lenta[]}` |
| POST | `/api/iamalive` | form: `access_token` |

### Статус / треки / события
| Метод | URL | Параметры |
|---|---|---|
| GET | `/api/current-track?access_token=&ts=&id=` | текущий трек |
| GET | `/api/tracks/data?access_token=&id=&dev_id=` | история трека |
| GET | `/api/lenta?access_token=&id=&from=&limit=&filters=&to=` | события (лента) |
| GET | `/api/geo?access_token=&lang=&lat=&lon=` | геокодинг координат |
| GET | `/api/rules/forpush?access_token=&dev_id=&mobile_id=` | push-правила |
| PUT | `/api/rules/forpush?access_token=` | тело `{dev_id, events, mobile_id}` |
| GET | `/api/contacts?access_token=` | контакты профиля: `{id, name, type, value, enabled, is_main}` |
| GET | `/api/geozones/list?access_token=` | геозоны |
| GET | `/api/geozones?access_token=&id=` | одна геозона: `id, name, type, radius, points` |
| POST | `/api/v5/support/appeal?access_token=` | обращение в поддержку (JSON) |

### Платно / прочее
| Метод | URL | Параметры |
|---|---|---|
| GET | `/api/paid_bundles?access_token=&dev_id=&lang=` | тарифы |
| GET | `/api/paid_bundles/group?access_token=&dev_id=&lang=` | группа тарифов |
| POST | `/api/paid_bundles/buy` | form: `access_token`, `id`, `dev_id`, `range` |
| POST | `/api/paid_bundles/create_bill?access_token=&amount=` | → `{url}` |
| POST | `/api/sputnik/backcall` | form: `access_token`, `name`, `phone`, `schedule`, `comment`, `lang` |
| GET | `https://pro.p-on.ru/local/web/ru.json` | UI-локализация (без авторизации) |
| GET | `https://pro.p-on.ru/images/avatars/<photo>.jpg` | аватар устройства |

## Команды управления (`command` в `/api/devices/command`)

Константы — `ru/alarmtrade/common/base/PandoraCommands.java`:

| Код | Имя | Комментарий |
|---|---|---|
| 1 | ENABLE_SECURE | поставить на охрану; если уже на охране → 17 |
| 2 | DISABLE_SECURE | снять с охраны |
| 4 | ENGINE_START | запуск двигателя; если уже запущен → 8 |
| 8 | ENGINE_STOP | стоп двигателя |
| 16 | TRACKING_ENABLE | включить трекинг; если включён → 32 |
| 17 | ACTIVE_SECURE_ENABLE | активная охрана ON |
| 18 | ACTIVE_SECURE_DISABLE | активная охрана OFF |
| 21 | HEAT_ENABLE | предпусковой подогрев ON; если включён → 22 |
| 22 | HEAT_DISABLE | подогрев OFF |
| 23 | HORN | гудок |
| 24 | LIGHT_ROAD | «свет в дорогу» |
| 32 | TRACKING_DISABLE | трекинг OFF |
| 33 / 34 | TIMER_CHANNEL_ENABLE / DISABLE | таймерный канал |
| 35 | OPEN_TRUNK | багажник |
| 40 / 41 | ENABLE_SERVICE_MODE / _PROPION | сервисный режим; повторно → 41 |
| 42 | STAY_HOME_PROPION | «на месте» |
| 48 / 49 | BLOCKING_ACTIVATE / DEACTIVATE | блокировка / статусный выход |
| 49 | STAY_HOME | |
| 50 | LOW_POWER_MODE | энергосбережение |
| 255 | CHECK | проверка связи |
| 256 | PS_CALL | звонок ПС |
| 57354 / 57353 | NAV12_HEAT_ENABLE / DISABLE | отопитель NAV12 |
| 57371 / 57372 | NAV12_STATUS_OUTPUT_DEACTIVATE / ACTIVATE | |
| 57374 / 57375 | NAV12_DISABLE/ENABLE_SERVICE_MODE | |
| 57408 | NAV12_RESET_ERRORS | |
| 57856 / 57857 | DTC_ERASE / DTC_READ | ошибки OBD |
| 58635 / 58636 | климат CAN вкл/выкл | (58636 → 58635 если включён) |

Логика «инвертирования» в приложении (`PandoraCommands.filterCommand`): команда на «включить»,
если устройство уже в этом состоянии, превращается в парную «выключить». Отправка: `POST /api/devices/command`,
результат приходит по WebSocket (`type=command`: `{dev_id, command, result}`) или в `/api/updates`.

## WebSocket-протокол

Подключение: `wss://pro.p-on.ru/api/v5/updates/ws?access_token=<token>`.
Каждое сообщение — JSON `{"type": "...", "data": {...}}` (`ApiWsItem`).

| `type` | `data` | Назначение |
|---|---|---|
| `initial-state` | полный статус (как `state`) + `track` (опционально) | снимок состояния при подключении |
| `state` | статус устройства: `dev_id, id, bit_state_1, fw_climate, online, online_mode, x, y, speed, rot, voltage, fuel, gsm_level, out_temp, cabin_temp, engine_temp, engine_rpm, engine_remains, active_sim, phone, phone1, balance, balance1, tanks[{id,value}], move, evaq, CAN_* ...` | обновление статуса |
| `point` | `dev_id, dtime, x, y, speed` | точка трека в реальном времени |
| `event` | событие ленты: `dev_id, dtime, dtime_rec, id, eventid1, eventid2, type, param_id, rule_id, geozone_id, bit_state_1, x, y, rot, speed, voltage, fuel, gsm_level, out_temp, cabin_temp, engine_temp, engine_rpm, time` | новое событие |
| `command` | `dev_id, command, result` | результат отправленной команды |

WebSocket используется как «push-обновления»; при разрыве приложение переподключается
(код 1000 = нормальное закрытие, иначе реконнект).

## Что хранится на сервере (ответы)

- **Статус** (`ApiAlarmStatus`, надмножество для WS): координаты `x/y`, скорость, курс,
  напряжение, топливо, температура салона/двигателя/наружи, RPM, бак, GSM, SIM, балансы,
  `state` (битовая маска), `can` (CAN-данные: температуры колёс, стёкла, климат, пробег, зарядки и т.п.).
- **Лента** (`ApiLentaItem`): `{type, time, obj}`; `obj` — событие `ApiLentaEvent` с `eventid1/2`,
  координатами, скоростью, `values` (телефон, брелок, реле, OBD-коды, SOC/SOH и пр.).
- **Настройки**: `ApiDeviceSettings` (аларм + навигация), `ApiAlarmSettings`, `ApiNavSettings`.
- **Правила push**: `{dev_id, events}`.

## Проверено / не проверено живьём

- Получение `client_credentials` токена — **200 OK** (`access_token` 32 hex).
- `GET /api/devices?access_token=<client token>` → **401** `{"error_text":"Invalid session","status":"Session is expired"}`.
  Клиентский токен сам по себе НЕ даёт доступа к данным — нужен пользовательский токен после `/api/users/login`.
- Заголовки сервера: `server: nginx/1.27.0`, `x-powered-by: PandoraServer`, `x-request-id: <uuid>`.
- Логин с заведомо неверной парой → `404 {"error_text":"User not found","status":"fail"}`.
- `access_token=bad` → `{"error_text":"Invalid AccessToken","status":"wrong token"}` (401).
- Отсутствие параметров не валидируется до сессии (сначала всегда 401 по токену).
- Для проверки данных на аккаунте нужен логин/пароль обычного пользователя (я не использовал).
- Версия API (`v`) не влияет на маршрут из корня: `POST /api/users/login` с `v=3` и `v=9` отвечает одинаково (404 для незарегистрированного логина).

## Файлы разбора

- `apk/base.apk`, `apk/split_arm64.apk`, `apk/split_xxxhdpi.apk` — снятые APK
- `jadx/apk/` — декомпиляция (sources + resources)
- Ключевые исходники:
  - `jadx/apk/sources/ru/alarmtrade/common/data/source/network/ProponNetworkDataSourceImpl.java` — все REST-вызовы
  - `.../common/webSocket/PlatformSocket.java` — WS-клиент
  - `.../common/viewModel/updates/UpdatesViewModel.java` — разбор WS-сообщений
  - `.../common/base/PandoraCommands.java` — коды команд
  - `.../connect/App.java` — baseURL, WS URL, User-Agent, ключ OpenWeather
  - `.../feature/login/ui/LoginFragment.java` — client_id/secret


---

## Проверено на реальном аккаунте (v1.0.0)

Проверялось на устройстве с авторизованной сессией и через прямой HTTP-клиент с тем же токеном.

### Фактические форматы ответов (расхождения с DTO были и исправлены)

- **`GET /api/devices`** — массив объектов. Поля: `id, shard_id, type:"alarm", car_type, name, photo:"default",
  color, auto_marka, auto_model, tanks[], features{}, fuel_tank, permissions{}, is_shared, phone, phone1,
  active_sim, model, voice_version, firmware, start_ownership, owner_id`.
  **`features` и `permissions` — объекты с флагами** (`{"heater":1,"events":1,...}`, `{"control":3,...}`), не массивы.
- **`GET /api/updates?ts=0`** — `{ts, lenta[], time{<id>:{online,onlined,command}}, stats{<id>:{...}}, ec_events_update, ucr}`.
  Статус устройства в `stats["<deviceId>"]`. В статусе:
  - `online` — **флаг 0/1**;
  - `balance` и `balance1` — **объекты** `{value, cur}`;
  - `sims[]`, `tanks[]`, `props[]`, `can{...}` (CAN-данные), `heater{...}`;
  - `mileage` — float (км), `mileage_CAN` — int.
- **`GET /api/lenta?id=&limit=&from=`** — `lenta[]`, элемент `{type: 0|1, time, obj:{...}}`;
  `type=0` — событие устройства, `type=1` — служебное (с `values`).
- **`GET /api/current-track?ts=&id=`** — `{ts, stats, track:{}, events:[], status:"NO_TRACK"}`.
- **`GET /api/tracks/list?id=<deviceId>`** — массив поездок: `{id, dev_id, start:"ISO", end:"ISO", len (км),
  speed, closed, start_x, start_y, end_x, end_y (градусы × 1e6), alarm, points, dtime_rec, shard_id}`.
  Это рабочий список треков.
- **`GET /api/tracks/data?id=<trackId>&dev_id=<deviceId>`** — **500 `{"error_text":"System error","status":"fail"}`**
  на аккаунте (также `/api/v5/tracks/data` → `ShardAPI_error 400`). Точки трека сервером сейчас не отдаются.
- **`GET /api/devices/settings?id=`** — `{device_settings:{<id>:[{dtime, dtime_rec, type:"alarm", features{}, alarm_settings{...}}]}}`.
- **`GET /api/users/profile`** — `{response:{id, name_f, name_i, name_o, balance, demo, lang, type,
  features{...}, company_name, temp_unit, len_unit, company_id}}`.
- **`POST /api/devices/command`** — `{"action_result":{"<deviceId>":"sent","reply":<number>}}` (200).
  Результат исполнения приходит по WebSocket: `{"type":"command","data":{"command":255,"dev_id":<id>,"reply":<n>,"result":0}}`
  (`result: 0` — успех). После команды WS шлёт и обновлённый `state`.
- **WS `wss://pro.p-on.ru/api/v5/updates/ws?access_token=`** — работает (101).
  Первое сообщение `initial-state`: плоский статус + `dev_id`, а **`online` в нём — timestamp последней связи**,
  в отличие от флага 0/1 в `/api/updates`. `state`, `point`, `event`, `command` — как описано выше.
- `bit_state_1` (например `134414465` = биты 0,7,16,17,27) раскодирован: 0 — на охране.

### Итог проверки

- Логин, `/api/devices`, `/api/updates`, WS `initial-state`/`state`, `/api/lenta`, `/api/tracks/list`,
  `/api/users/profile`, `/api/devices/settings`, отправка команды и её результат по WS — **работают**.
- `/api/tracks/data` — ошибка на стороне сервера (500), точки маршрута недоступны.
