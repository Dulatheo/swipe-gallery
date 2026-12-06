package app.swipegallery.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert

@Entity(tableName = "decision")
data class DecisionEntity(
    @PrimaryKey val assetId: Long,
    val state: String,
    val decidedAt: Long
)

@Entity(tableName = "stats")
data class StatEntity(
    @PrimaryKey val key: String,
    val value: Long
)

@Dao
abstract class DecisionDao {
    @Query("SELECT * FROM decision")
    abstract suspend fun all(): List<DecisionEntity>

    @Upsert
    abstract suspend fun upsert(decision: DecisionEntity)

    @Query("DELETE FROM decision WHERE assetId IN (:ids)")
    protected abstract suspend fun deleteChunk(ids: List<Long>)

    /** Chunked to stay under SQLite's bound-variable limit on old devices. */
    @Transaction
    open suspend fun delete(ids: Collection<Long>) {
        ids.chunked(MAX_BIND_ARGS).forEach { deleteChunk(it) }
    }

    @Transaction
    open suspend fun commitDeletion(ids: Collection<Long>, statKey: String, freedBytes: Long) {
        delete(ids)
        addToStat(statKey, freedBytes)
    }

    @Query("SELECT value FROM stats WHERE `key` = :key")
    abstract suspend fun stat(key: String): Long?

    @Upsert
    protected abstract suspend fun upsertStat(stat: StatEntity)

    /** Read-modify-write in one transaction; `ON CONFLICT DO UPDATE` needs SQLite 3.24 (API 30+). */
    @Transaction
    open suspend fun addToStat(key: String, delta: Long) {
        upsertStat(StatEntity(key, (stat(key) ?: 0L) + delta))
    }

    private companion object {
        const val MAX_BIND_ARGS = 500
    }
}

@Database(entities = [DecisionEntity::class, StatEntity::class], version = 1, exportSchema = true)
abstract class DecisionDatabase : RoomDatabase() {
    abstract fun decisionDao(): DecisionDao

    companion object {
        fun create(context: Context): DecisionDatabase = Room
            .databaseBuilder(context.applicationContext, DecisionDatabase::class.java, "decisions.db")
            .build()
    }
}
