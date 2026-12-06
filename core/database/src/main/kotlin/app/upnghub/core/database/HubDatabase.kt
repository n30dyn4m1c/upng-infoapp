package app.upnghub.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [
        TopicEntity::class,
        GuideEntity::class,
        FaqEntity::class,
        LinkEntity::class,
        SurveyEntity::class,
        NoticeEntity::class,
        NoticeReadEntity::class,
        CollectionStateEntity::class,
        SearchIndexEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class HubDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HubDatabase =
        Room.databaseBuilder(context, HubDatabase::class.java, "upng-hub.db")
            // Content can be re-imported from the seed and the network, so a destructive
            // migration loses little: version 1 held only content. From version 2 the
            // notice_reads table holds user data, so the next schema change should add a real
            // Migration (or AutoMigration, using the schema exported to core/database/schemas).
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideContentDao(db: HubDatabase): ContentDao = db.contentDao()
}
