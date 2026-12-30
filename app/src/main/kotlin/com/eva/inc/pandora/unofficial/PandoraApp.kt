package com.eva.inc.pandora.unofficial

import android.app.Application
import android.os.Build
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import okhttp3.OkHttpClient
import com.eva.inc.pandora.unofficial.core.ApiFactory
import com.eva.inc.pandora.unofficial.core.Notifier
import com.eva.inc.pandora.unofficial.core.PandoraApi
import com.eva.inc.pandora.unofficial.core.PandoraRepository
import com.eva.inc.pandora.unofficial.core.SessionManager
import com.eva.inc.pandora.unofficial.core.WsClient

/** Простейший ручной DI: приложение одно, зависимостей мало. */
class PandoraApp : Application(), SingletonImageLoader.Factory {

    lateinit var session: SessionManager
        private set
    lateinit var repository: PandoraRepository
        private set
    lateinit var wsClient: WsClient
        private set
    lateinit var httpClient: OkHttpClient
        private set
    lateinit var notifier: Notifier
        private set

    val userAgent: String by lazy {
        "[PC] ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, appVer: ${BuildConfig.APP_VERSION_LABEL}"
    }

    override fun onCreate() {
        super.onCreate()
        session = SessionManager(this)
        httpClient = ApiFactory.buildClient { userAgent }
        val api: PandoraApi = ApiFactory.buildApi(BuildConfig.API_BASE_URL, httpClient)
        repository = PandoraRepository(api, session)
        wsClient = WsClient(httpClient, BuildConfig.WS_URL) { userAgent }
        notifier = Notifier(this)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(
                    OkHttpNetworkFetcherFactory(
                        callFactory = {
                        httpClient.newBuilder()
                            .addInterceptor { chain ->
                                chain.proceed(
                                    chain.request().newBuilder()
                                        .header("User-Agent", "PandoraConnect/1.0 (Android; ${userAgent})")
                                        .build()
                                )
                            }
                            .build()
                        }
                    )
                )
            }
            .build()
}
