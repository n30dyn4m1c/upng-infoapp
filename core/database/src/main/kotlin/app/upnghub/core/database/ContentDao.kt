package app.upnghub.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ContentDao {
    // Topics
    @Query("SELECT * FROM topics ORDER BY sortOrder, title")
    fun observeTopics(): Flow<List<TopicEntity>>

    @Query("SELECT * FROM topics WHERE slug = :slug")
    fun observeTopic(slug: String): Flow<TopicEntity?>

    // Guides
    @Query("SELECT * FROM guides WHERE slug = :slug")
    fun observeGuide(slug: String): Flow<GuideEntity?>

    @Query("SELECT * FROM guides WHERE topic = :topic ORDER BY title")
    fun observeGuidesForTopic(topic: String): Flow<List<GuideEntity>>

    @Query("SELECT * FROM guides WHERE popular = 1 ORDER BY title")
    fun observePopularGuides(): Flow<List<GuideEntity>>

    @Query("SELECT * FROM guides WHERE slug IN (:slugs)")
    fun observeGuides(slugs: List<String>): Flow<List<GuideEntity>>

    // FAQs
    @Query("SELECT * FROM faqs ORDER BY topic, question")
    fun observeFaqs(): Flow<List<FaqEntity>>

    @Query("SELECT * FROM faqs WHERE topic = :topic ORDER BY question")
    fun observeFaqsForTopic(topic: String): Flow<List<FaqEntity>>

    @Query("SELECT * FROM faqs WHERE id = :id")
    suspend fun getFaq(id: String): FaqEntity?

    // Links
    @Query("SELECT * FROM links WHERE isSystem = 1 ORDER BY sortOrder, title")
    fun observeSystems(): Flow<List<LinkEntity>>

    @Query("SELECT * FROM links WHERE topic = :topic ORDER BY sortOrder, title")
    fun observeLinksForTopic(topic: String): Flow<List<LinkEntity>>

    @Query("SELECT * FROM links WHERE id = :id")
    suspend fun getLink(id: String): LinkEntity?

    // Surveys
    @Query("SELECT * FROM surveys ORDER BY closesAtEpochMs IS NULL, closesAtEpochMs")
    fun observeSurveys(): Flow<List<SurveyEntity>>

    // Search
    @Query(
        """
        SELECT type, refId, title,
               snippet(search_index, :markStart, :markEnd, '…', -1, 12) AS snippet
        FROM search_index
        WHERE search_index MATCH :ftsQuery
        LIMIT 60
        """,
    )
    suspend fun search(ftsQuery: String, markStart: String, markEnd: String): List<SearchHit>

    // Collection state
    @Query("SELECT * FROM collection_state")
    suspend fun collectionStates(): List<CollectionStateEntity>

    @Query("SELECT COUNT(*) FROM collection_state")
    suspend fun collectionStateCount(): Int

    // Writes (used only by ContentWriter inside one transaction)
    @Query("DELETE FROM topics") suspend fun clearTopics()
    @Query("DELETE FROM guides") suspend fun clearGuides()
    @Query("DELETE FROM faqs") suspend fun clearFaqs()
    @Query("DELETE FROM links") suspend fun clearLinks()
    @Query("DELETE FROM surveys") suspend fun clearSurveys()
    @Query("DELETE FROM search_index") suspend fun clearSearchIndex()

    @Insert suspend fun insertTopics(items: List<TopicEntity>)
    @Insert suspend fun insertGuides(items: List<GuideEntity>)
    @Insert suspend fun insertFaqs(items: List<FaqEntity>)
    @Insert suspend fun insertLinks(items: List<LinkEntity>)
    @Insert suspend fun insertSurveys(items: List<SurveyEntity>)
    @Insert suspend fun insertSearchIndex(items: List<SearchIndexEntity>)
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun upsertCollectionState(state: CollectionStateEntity)

    @Query("SELECT * FROM topics") suspend fun allTopics(): List<TopicEntity>
    @Query("SELECT * FROM guides") suspend fun allGuides(): List<GuideEntity>
    @Query("SELECT * FROM faqs") suspend fun allFaqs(): List<FaqEntity>
    @Query("SELECT * FROM links") suspend fun allLinks(): List<LinkEntity>
}
