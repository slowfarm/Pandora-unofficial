package com.eva.inc.pandora.unofficial.core

import android.os.Build
import com.eva.inc.pandora.unofficial.BuildConfig
import java.net.HttpURLConnection
import java.util.TimeZone

/** Доменные ошибки, человекочитаемые. */
class ApiException(message: String, val httpCode: Int? = null) : Exception(message)

class UnauthorizedException(message: String = "Сессия истекла") : Exception(message)

/** Постраничная загрузка ленты событий. */
object LentaPaging {
    const val PAGE_SIZE = 20

    /** Ключ элемента для дедупликации: id события + время. */
    fun key(item: LentaItem): String = "${item.time}:${item.type}:${item.obj?.id ?: item.obj?.dtime}"

    /**
     * Первая страница -> null; следующая страница запрашивается через `to` =
     * время (сек) самого старого элемента последней загруженной страницы (как в оригинале).
     */
    fun nextTo(page: List<LentaItem>, currentTo: Long?): Long? {
        if (page.isEmpty()) return currentTo // конец ленты
        val oldest = page.minOfOrNull { it.time ?: Long.MAX_VALUE } ?: return currentTo
        val next = oldest - 1
        return if (currentTo != null && next >= currentTo) currentTo - 1 else next
    }
}

/** Постраничная выдача /api/tracks/list (сервер отдаёт весь список сразу). */
object TracksPaging {
    const val PAGE_SIZE = 20

    fun key(item: TrackListItem): Any = item.id ?: "${item.start}:${item.end}:${item.len}"

    /** Курсор — сколько треков уже показано; отступ в списке «от новых к старым». */
    fun page(all: List<TrackListItem>, cursor: Long?): List<TrackListItem> {
        // Ожидаем порядок «от новых к старым»; если он другой — сортируем по id.
        val sorted = if (all.zipWithNext().all { (a, b) -> (a.id ?: 0) >= (b.id ?: 0) }) all
        else all.sortedByDescending { it.id ?: 0 }
        return sorted.drop((cursor ?: 0L).toInt()).take(PAGE_SIZE)
    }

    fun nextTo(page: List<TrackListItem>, cursor: Long?): Long? =
        if (page.isEmpty()) cursor else (cursor ?: 0L) + page.size
}

/** Фасад над API: держит токены и готовит запросы как оригинальное приложение. */
class PandoraRepository(
    private val api: PandoraApi,
    private val session: SessionManager,
) {
    private val phoneModel: String
        get() = "${Build.MANUFACTURER} ${Build.MODEL}"

    val userAgent: String
        get() = "[PC] ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, appVer: ${BuildConfig.APP_VERSION_LABEL}"

    /** Запрашивает новый client_credentials-токен и сохраняет его. */
    private suspend fun requestFreshClientToken(): String {
        val resp = try {
            api.oauthToken()
        } catch (e: Exception) {
            throw ApiException("Нет связи с сервером")
        }
        val token = resp.accessToken ?: throw ApiException(resp.errorText ?: "Не удалось получить токен")
        session.saveClientToken(token)
        return token
    }

    /** Шаг 1: клиентский токен (client_credentials). */
    suspend fun ensureClientToken(): String {
        session.current().clientToken?.let { if (it.isNotBlank()) return it }
        val resp = try {
            api.oauthToken()
        } catch (e: Exception) {
            throw ApiException("Нет связи с сервером")
        }
        val token = resp.accessToken ?: throw ApiException(resp.errorText ?: "Не удалось получить токен")
        session.saveClientToken(token)
        return token
    }

    /** Шаг 2: вход пользователя. Возвращает пользовательский access_token. */
    suspend fun login(login: String, password: String): String {
        // Перед логином всегда берём свежий client-токен: старый мог истечь
        // («token expired») и сервер ответил бы Invalid session.
        val clientToken = requestFreshClientToken()
        val resp = try {
            api.login(
                login = login.trim(),
                password = password,
                accessToken = clientToken,
                version = "3",
                utcOffset = TimeZone.getDefault().rawOffset / 1000,
                model = "[PC] ${Build.MODEL}, Android ${Build.VERSION.RELEASE}",
                appVer = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                phoneType = "2",
                lang = "ru",
                mobileId = deviceMobileId(),
            )
        } catch (e: retrofit2.HttpException) {
            val body = runCatching {
                ApiFactory.json.decodeFromString(ApiError.serializer(), e.response()?.errorBody()?.string() ?: "")
            }.getOrNull()
            val serverText = body?.errorText
            throw ApiException(
                translateServerError(serverText) ?: when (e.code()) {
                    404 -> "Пользователь не найден"
                    401 -> "Неверный логин или пароль"
                    else -> "Ошибка сервера (${e.code()})"
                },
                e.code(),
            )
        } catch (e: Exception) {
            throw ApiException("Нет связи с сервером")
        }
        if (resp.errorText != null) throw ApiException(resp.errorText)
        // Как в оригинале: /api/users/login не возвращает токен, он лишь привязывает
        // сессию к этому access_token. Пользовательский токен = тот же client token,
        // но после успешного логина он становится сессионным (см. LoginRepositoryImpl).
        val userToken = session.current().clientToken ?: clientToken
        session.saveLogin(userToken, login.trim())
        return userToken
    }

    /** UUID устройства, как в оригинале: генерируется и переиспользуется (mobile_id). */
    private suspend fun deviceMobileId(): String {
        val existing = session.current().mobileId
        if (!existing.isNullOrBlank()) return existing
        val uuid = java.util.UUID.randomUUID().toString()
        session.setMobileId(uuid)
        return uuid
    }

    private fun translateServerError(text: String?): String? = when (text?.lowercase()) {
        null -> null
        "user not found" -> "Пользователь не найден"
        "invalid session" -> "Сессия истекла"
        "invalid session id" -> "Сессия недействительна, попробуйте снова"
        "wrong password", "invalid password" -> "Неверный пароль"
        "invalid clientid / clientsecret" -> "Ошибка приложения"
        else -> text
    }

    suspend fun logout() {
        val s = session.current()
        val token = s.userToken
        if (token != null) {
            runCatching { api.logout(token) }
        }
        session.clearUser()
    }

    private suspend fun token(): String =
        session.current().userToken ?: throw UnauthorizedException()

    private suspend fun <T> guard(block: suspend () -> T): T = try {
        block()
    } catch (e: UnauthorizedException) {
        throw e
    } catch (e: retrofit2.HttpException) {
        val code = e.code()
        val msg = runCatching {
            ApiFactory.json.decodeFromString(ApiError.serializer(), e.response()?.errorBody()?.string() ?: "")
        }.getOrNull()?.errorText ?: (if (code == 401) "Сессия истекла" else "Ошибка сервера ($code)")
        if (code == 401) throw UnauthorizedException(msg) else throw ApiException(msg, code)
    } catch (e: java.io.IOException) {
        throw ApiException("Сеть недоступна")
    } catch (e: Exception) {
        // Отладка: в release-логах не видно, что именно упало при разборе ответа.
        e.printStackTrace()
        throw ApiException("Ошибка: ${e.javaClass.simpleName}: ${e.message}")
    }

    suspend fun devices(): List<DeviceDto> = guard { api.devices(token()) }

    suspend fun addDevice(password: String, name: String) = guard {
        val r = api.addDevice(token(), password, name)
        r.errorText?.let { throw ApiException(it) }
    }

    suspend fun deleteDevice(id: Long) = guard {
        api.deleteDevice(token(), id).also { it.errorText?.let { e -> throw ApiException(e) } }
    }

    suspend fun status(deviceId: Long, ts: Long): Pair<Long, StatusDto?> = guard {
        val r = api.updates(token(), ts)
        val st = r.stats[deviceId.toString()] ?: r.stats.values.firstOrNull()
        (r.ts ?: ts) to st
    }

    /**
     * Страница ленты. Как в оригинале (HistoryViewModel): from=0, а более старые
     * события запрашиваются через to = время (сек) самого старого элемента предыдущей страницы.
     */
    suspend fun lenta(deviceId: Long, to: Long?, limit: Int = LentaPaging.PAGE_SIZE): List<LentaItem> = guard {
        api.lenta(token(), deviceId, from = 0, limit = limit, to = to).lenta
            .filter { it.time != null && it.obj != null }
    }

    suspend fun track(deviceId: Long, id: Long): TrackDto? = guard {
        api.track(token(), deviceId, id).tracks.firstOrNull()
    }

    suspend fun trackList(deviceId: Long): List<TrackListItem> = guard {
        api.trackList(token(), deviceId)
    }

    /**
     * Страница треков. /api/tracks/list курсора не поддерживает, поэтому берём
     * весь список (он отсортирован от новых к старым) и отдаём порции по [TracksPaging.PAGE_SIZE].
     * Курсор — id последнего показанного трека (или число элементов, если id нет).
     */
    suspend fun trackListPage(deviceId: Long, to: Long?): List<TrackListItem> = guard {
        val all = api.trackList(token(), deviceId)
        TracksPaging.page(all, to)
    }

    suspend fun settings(deviceId: Long): SettingsEnvelope = guard {
        api.settings(token(), deviceId)
    }

    suspend fun profile(): UserProfileDto? = guard {
        api.profile(token()).response
    }

    suspend fun sendCommand(deviceId: Long, command: Int, params: CommandParams? = null) = guard {
        val json = params?.let { ApiFactory.json.encodeToString(CommandParams.serializer(), it) }
        val r = api.command(token(), deviceId, command, json)
        r.errorText?.let { throw ApiException(it) }
    }

    suspend fun contacts(): List<ContactDto> = guard { api.contacts(token()) }

    /** Сырой токен для WebSocket. */
    suspend fun wsToken(): String = token()
}
