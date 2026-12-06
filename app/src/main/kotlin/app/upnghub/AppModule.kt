package app.upnghub

import app.upnghub.core.data.ContentConfig
import app.upnghub.core.data.PushRegistrar
import app.upnghub.push.FirebasePushRegistrar
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    fun provideContentConfig(): ContentConfig = ContentConfig(
        baseUrl = BuildConfig.CONTENT_BASE_URL,
        appVersionCode = BuildConfig.VERSION_CODE,
    )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PushModule {
    @Binds
    abstract fun bindPushRegistrar(impl: FirebasePushRegistrar): PushRegistrar
}
