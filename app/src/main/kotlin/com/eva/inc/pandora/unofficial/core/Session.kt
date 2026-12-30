package com.eva.inc.pandora.unofficial.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionStore by preferencesDataStore(name = "session")

/** Локальная сессия: два токена (клиентский и пользовательский), выбранное авто, логин. */
class SessionManager(private val context: Context) {

    data class Session(
        val clientToken: String? = null,
        val userToken: String? = null,
        val login: String? = null,
        val currentDeviceId: Long? = null,
        val mobileId: String? = null,
        /** Выбранная картинка авто: "sedan", "suv", "body". */
        val carImage: String? = null,
        /** Порядок плиток панели быстрого доступа через запятую. */
        val quickOrder: String? = null,
    ) {
        val isLoggedIn: Boolean get() = !userToken.isNullOrBlank()
    }

    private val keyClient = stringPreferencesKey("client_token")
    private val keyUser = stringPreferencesKey("user_token")
    private val keyLogin = stringPreferencesKey("login")
    private val keyDevice = longPreferencesKey("current_device")
    private val keyMobileId = stringPreferencesKey("mobile_id")
    private val keyCarImage = stringPreferencesKey("car_image")
    private val keyQuickOrder = stringPreferencesKey("quick_order")

    val flow: Flow<Session> = context.sessionStore.data.map { p ->
        Session(
            clientToken = p[keyClient],
            userToken = p[keyUser],
            login = p[keyLogin],
            currentDeviceId = p[keyDevice],
            mobileId = p[keyMobileId],
            carImage = p[keyCarImage],
            quickOrder = p[keyQuickOrder],
        )
    }

    suspend fun current(): Session = flow.first()

    suspend fun saveClientToken(token: String) {
        context.sessionStore.edit { it[keyClient] = token }
    }

    suspend fun saveLogin(userToken: String, login: String) {
        context.sessionStore.edit {
            it[keyUser] = userToken
            it[keyLogin] = login
        }
    }

    suspend fun setMobileId(id: String) {
        context.sessionStore.edit { it[keyMobileId] = id }
    }

    suspend fun setCurrentDevice(id: Long?) {
        context.sessionStore.edit {
            if (id == null) it.remove(keyDevice) else it[keyDevice] = id
        }
    }

    suspend fun setQuickOrder(order: String?) {
        context.sessionStore.edit {
            if (order == null) it.remove(keyQuickOrder) else it[keyQuickOrder] = order
        }
    }

    suspend fun setCarImage(kind: String?) {
        context.sessionStore.edit {
            if (kind == null) it.remove(keyCarImage) else it[keyCarImage] = kind
        }
    }

    suspend fun clearUser() {
        context.sessionStore.edit {
            it.remove(keyUser)
            it.remove(keyLogin)
            it.remove(keyDevice)
        }
    }
}
