package app.upnghub.core.data

import app.upnghub.core.database.ContentDao
import app.upnghub.core.database.NoticeReadEntity
import app.upnghub.core.database.NoticeWithReadState
import app.upnghub.core.model.Notice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Notices and their read state. Notices come from the content bundle (cached in Room, so they
 * work offline); read state is kept on the phone only.
 */
@Singleton
class NoticeRepository @Inject internal constructor(
    private val dao: ContentDao,
) {
    /** Notices that have not expired: pinned first, then newest first. */
    fun activeNotices(): Flow<List<Notice>> = flow {
        // "Now" is taken when collection starts, which is when a screen opens.
        emitAll(dao.observeActiveNotices(System.currentTimeMillis()))
    }.map { rows -> rows.map(NoticeWithReadState::toModel) }

    /** One notice, expired or not, so links and pushes to older notices still open. */
    fun notice(id: String): Flow<Notice?> = dao.observeNotice(id).map { it?.toModel() }

    fun unreadCount(): Flow<Int> = flow { emitAll(dao.observeUnreadNoticeCount(System.currentTimeMillis())) }

    suspend fun markRead(id: String) {
        dao.insertNoticeRead(NoticeReadEntity(id, System.currentTimeMillis()))
    }

    suspend fun markAllRead() {
        dao.markAllNoticesRead(System.currentTimeMillis())
    }
}
