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
        CollectionStateEntity::class,
        SearchIndexEntity::class,
    ],
    version = 1,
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
            // All content can be re-imported from the seed and the network, so a destructive
            // migration loses nothing that matters. User data (bookmarks, survey drafts) will
            // need real migrations once it exists.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideContentDao(db: HubDatabase): ContentDao = db.contentDao()
}
