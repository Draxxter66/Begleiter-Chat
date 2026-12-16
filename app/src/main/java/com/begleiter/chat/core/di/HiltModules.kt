package com.begleiter.chat.core.di

import android.content.Context
import com.begleiter.chat.core.datastore.companionPreferencesDataStore
import androidx.room.Room
import com.begleiter.chat.core.database.BegleiterDatabase
import com.begleiter.chat.core.database.dao.CompanionConfigDao
import com.begleiter.chat.core.database.dao.ConversationDao
import com.begleiter.chat.core.database.dao.MessageDao
import com.begleiter.chat.core.database.dao.TagDao
import com.begleiter.chat.core.repository.AIRepository
import com.begleiter.chat.core.repository.CompanionConfigRepository
import com.begleiter.chat.core.repository.CompanionConfigRepositoryImpl
import com.begleiter.chat.core.repository.ImageGenerationRepository
import com.begleiter.chat.core.repository.MessageRepository
import com.begleiter.chat.core.repository.MessageRepositoryImpl
import com.begleiter.chat.core.repository.TagRepository
import com.begleiter.chat.core.repository.TagRepositoryImpl
import com.begleiter.chat.core.secure.SecureConfigManager
import com.begleiter.chat.core.service.CompanionForegroundService
import com.begleiter.chat.core.service.NotificationHelper
import com.begleiter.chat.core.service.DeviceContextProvider
import com.begleiter.chat.core.usecase.AutoTagMessageUseCase
import com.begleiter.chat.core.usecase.TriggerEvaluator
import com.begleiter.chat.data.remote.ai.AIRepositoryImpl
import com.begleiter.chat.data.remote.ai.ChatApiService
import com.begleiter.chat.data.remote.ai.ImageGenerationRepositoryImpl
import com.begleiter.chat.data.remote.ai.provider.OpenAIImageGenProvider
import com.begleiter.chat.data.remote.ai.provider.StabilityImageGenProvider
import com.begleiter.chat.feature.proactive.ProactiveEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import javax.inject.Singleton
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Named
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BegleiterDatabase {
        return Room.databaseBuilder(
            context.applicationContext,
            BegleiterDatabase::class.java,
            "begleiter.db"
        )
            .fallbackToDestructiveMigration() // Dev only - replace with migrations later
            .build()
    }

    @Provides
    @Singleton
    fun provideMessageDao(database: BegleiterDatabase): MessageDao = database.messageDao()

    @Provides
    @Singleton
    fun provideConversationDao(database: BegleiterDatabase): ConversationDao = database.conversationDao()

    @Provides
    @Singleton
    fun provideTagDao(database: BegleiterDatabase): TagDao = database.tagDao()
}

@Module
@InstallIn(SingletonComponent::class)
object PreferencesModule {

    @Provides
    @Singleton
    fun providePreferencesDataStore(@ApplicationContext context: Context) =
        context.companionPreferencesDataStore

    @Provides
    @Singleton
    fun provideSecureConfigManager(@ApplicationContext context: Context): SecureConfigManager =
        SecureConfigManager(context.applicationContext)
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        @Named("BaseUrl") baseUrl: String
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Provides
    @Singleton
    fun provideChatApiService(retrofit: Retrofit): ChatApiService = retrofit.create(ChatApiService::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
object AIModule {

    @Provides
    @Singleton
    fun provideAIRepository(
        chatApiService: ChatApiService,
        @Named("BaseUrl") baseUrl: String,
        @Named("ApiKey") apiKey: String,
        @Named("ModelId") modelId: String
    ): AIRepository = AIRepositoryImpl(chatApiService, baseUrl, apiKey, modelId)

    @Provides
    @Singleton
    fun provideImageGenerationRepository(
        openAIProvider: OpenAIImageGenProvider,
        stabilityProvider: StabilityImageGenProvider
    ): ImageGenerationRepository = ImageGenerationRepositoryImpl(
        openAIProvider = openAIProvider,
        stabilityProvider = stabilityProvider
    )

    @Provides
    @Singleton
    fun provideOpenAIImageGenProvider(
        @Named("ImageGenBaseUrl") baseUrl: String,
        @Named("ImageGenApiKey") apiKey: String
    ): OpenAIImageGenProvider = OpenAIImageGenProvider(baseUrl, apiKey)

    @Provides
    @Singleton
    fun provideStabilityImageGenProvider(
        @Named("StabilityBaseUrl") baseUrl: String,
        @Named("StabilityApiKey") apiKey: String
    ): StabilityImageGenProvider = StabilityImageGenProvider(baseUrl, apiKey)
}

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideMessageRepository(
        messageDao: MessageDao,
        conversationDao: ConversationDao
    ): MessageRepository = MessageRepositoryImpl(messageDao, conversationDao)

    @Provides
    @Singleton
    fun provideCompanionConfigRepository(
        companionConfigDao: CompanionConfigDao,
        secureConfigManager: SecureConfigManager,
        @ApplicationContext context: Context
    ): CompanionConfigRepository =
        CompanionConfigRepositoryImpl(companionConfigDao, secureConfigManager, context)

    @Provides
    @Singleton
    fun provideTagRepository(tagDao: TagDao): TagRepository = TagRepositoryImpl(tagDao)

    @Provides
    @Singleton
    fun provideAutoTagMessageUseCase(
        aiRepository: AIRepository,
        tagRepository: TagRepository,
        messageRepository: MessageRepository
    ): AutoTagMessageUseCase = AutoTagMessageUseCase(
        aiRepository = aiRepository,
        tagRepository = tagRepository,
        messageRepository = messageRepository
    )

    @Provides
    @Singleton
    fun provideDeviceContextProvider(@ApplicationContext context: Context): DeviceContextProvider =
        DeviceContextProvider(context)
}

@Module
@InstallIn(SingletonComponent::class)
object ProactiveModule {

    @Provides
    @Singleton
    fun provideTriggerEvaluator(): TriggerEvaluator = TriggerEvaluator()

    @Provides
    @Singleton
    fun provideProactiveEngine(
        aiRepository: AIRepository,
        messageRepository: MessageRepository,
        notificationHelper: NotificationHelper,
        companionConfigRepository: CompanionConfigRepository,
        triggerEvaluator: TriggerEvaluator
    ): ProactiveEngine = ProactiveEngine(
        aiRepository = aiRepository,
        messageRepository = messageRepository,
        notificationHelper = notificationHelper,
        configRepository = companionConfigRepository,
        triggerEvaluator = triggerEvaluator
    )
}

@Module
@InstallIn(SingletonComponent::class)
object ServiceModule {

    @Provides
    fun provideNotificationHelper(@ApplicationContext context: Context): NotificationHelper = NotificationHelper(context)
}