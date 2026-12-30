package com.eva.inc.pandora.unofficial.core

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.DELETE
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Body
import retrofit2.http.Query
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import java.util.concurrent.TimeUnit

/**
 * Retrofit-контракт Pandora API. Везде access_token передаётся явно (как в оригинале):
 * в query у GET/DELETE и в форме у POST.
 */
interface PandoraApi {

    @FormUrlEncoded
    @POST("oauth/token")
    suspend fun oauthToken(
        @Field("grant_type") grantType: String = "client_credentials",
        @Field("scope") scope: String = "tracks,events,settings",
    ): TokenResponse

    @FormUrlEncoded
    @POST("api/users/login")
    suspend fun login(
        @Field("login") login: String,
        @Field("password") password: String,
        @Field("access_token") accessToken: String,
        @Field("v") version: String,
        @Field("utc_offset") utcOffset: Int,
        @Field("model") model: String,
        @Field("app_ver") appVer: String,
        @Field("phone_type") phoneType: String,
        @Field("lang") lang: String,
        @Field("mobile_id") mobileId: String,
    ): BaseResponse

    @FormUrlEncoded
    @POST("api/users/logout")
    suspend fun logout(@Field("access_token") accessToken: String): BaseResponse

    @FormUrlEncoded
    @POST("api/iamalive")
    suspend fun iamAlive(@Field("access_token") accessToken: String): BaseResponse

    @GET("api/devices")
    suspend fun devices(@Query("access_token") accessToken: String): List<DeviceDto>

    @FormUrlEncoded
    @POST("api/devices/add")
    suspend fun addDevice(
        @Field("access_token") accessToken: String,
        @Field("password") password: String,
        @Field("name") name: String,
    ): BaseResponse

    @DELETE("api/devices")
    suspend fun deleteDevice(
        @Query("access_token") accessToken: String,
        @Query("id") id: Long,
    ): BaseResponse

    @GET("api/devices/settings")
    suspend fun settings(
        @Query("access_token") accessToken: String,
        @Query("id") id: Long,
    ): SettingsEnvelope

    @FormUrlEncoded
    @POST("api/devices/command")
    suspend fun command(
        @Field("access_token") accessToken: String,
        @Field("id") id: Long,
        @Field("command") command: Int,
        @Field("comm_params") params: String? = null,
    ): CommandResponse

    @GET("api/updates")
    suspend fun updates(
        @Query("access_token") accessToken: String,
        @Query("ts") ts: Long,
    ): UpdatesEnvelope

    @GET("api/lenta")
    suspend fun lenta(
        @Query("access_token") accessToken: String,
        @Query("id") id: Long,
        @Query("from") from: Long,
        @Query("limit") limit: Int,
        @Query("to") to: Long? = null,
        @Query("filters") filters: String? = null,
    ): LentaResponse

    @GET("api/tracks/list")
    suspend fun trackList(
        @Query("access_token") accessToken: String,
        @Query("id") id: Long,
    ): List<TrackListItem>

    @GET("api/tracks/data")
    suspend fun track(
        @Query("access_token") accessToken: String,
        @Query("id") id: Long,
        @Query("dev_id") devId: Long,
    ): TrackResponse

    @GET("api/users/profile")
    suspend fun profile(@Query("access_token") accessToken: String): ProfileEnvelope

    @GET("api/contacts")
    suspend fun contacts(@Query("access_token") accessToken: String): List<ContactDto>

    @PUT("api/devices/settings")
    suspend fun putSettings(
        @Query("access_token") accessToken: String,
        @Query("id") id: Long,
        @Body body: ResponseBody,
    ): BaseResponse
}

object ApiFactory {

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    fun buildClient(userAgentProvider: () -> String): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (com.eva.inc.pandora.unofficial.BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.BASIC
            }
        }
        val credentials = okhttp3.Credentials.basic(
            com.eva.inc.pandora.unofficial.BuildConfig.OAUTH_CLIENT_ID,
            com.eva.inc.pandora.unofficial.BuildConfig.OAUTH_CLIENT_SECRET,
        )
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(Interceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", userAgentProvider())
                    .header("Accept", "application/json")
                    .build()
                val finalReq = if (req.url.encodedPath == "/oauth/token") {
                    req.newBuilder().header("Authorization", credentials).build()
                } else req
                chain.proceed(finalReq)
            })
            .addInterceptor(logging)
            .build()
    }

    fun buildApi(baseUrl: String, client: OkHttpClient): PandoraApi =
        Retrofit.Builder()
            .baseUrl(baseUrl.trimEnd('/') + "/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(PandoraApi::class.java)
}
