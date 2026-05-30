package com.qipaishi.actiontracker.data

import androidx.room.*

@Entity
data class RecordingSession(
    @PrimaryKey val id: String,
    val name: String,
    val startTime: Long,
    val duration: Long,
    val appBreakdown: String = "{}"
)

@Entity(foreignKeys = [ForeignKey(
    entity = RecordingSession::class,
    parentColumns = ["id"],
    childColumns = ["sessionId"],
    onDelete = ForeignKey.CASCADE
)])
data class FrameRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val elapsed: Long,
    val app: String,
    val action: String,
    val touches: String = "",   // JSON: [{x,y}...]
    val screenshot: ByteArray? = null
)

data class SessionWithFrames(
    @Embedded val session: RecordingSession,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val frames: List<FrameRecord>
)

data class ActionStat(val app: String, val action: String, val cnt: Int)

data class ActionData(
    val timestamp: Long,
    val app: String,
    val action: String,
    val touches: List<Pair<Float, Float>> = emptyList()
)

@Dao
interface SessionDao {
    @Query("SELECT * FROM RecordingSession ORDER BY startTime DESC")
    suspend fun getAllSessions(): List<RecordingSession>

    @Query("SELECT * FROM FrameRecord WHERE sessionId = :sessionId ORDER BY elapsed")
    suspend fun getFrames(sessionId: String): List<FrameRecord>

    @Transaction
    @Query("SELECT * FROM RecordingSession WHERE id = :id")
    suspend fun getSessionWithFrames(id: String): SessionWithFrames?

    @Query("SELECT app, action, COUNT(*) as cnt FROM FrameRecord WHERE sessionId = :sessionId GROUP BY app, action ORDER BY cnt DESC")
    suspend fun getStats(sessionId: String): List<ActionStat>

    @Insert fun insertSession(session: RecordingSession)
    @Insert fun insertFrames(frames: List<FrameRecord>)
    @Delete fun deleteSession(session: RecordingSession)
}

@Database(entities = [RecordingSession::class, FrameRecord::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
}