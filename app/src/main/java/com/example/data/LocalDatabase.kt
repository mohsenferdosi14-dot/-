package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "workspace_records",
    primaryKeys = ["collection", "id"],
)
data class WorkspaceRecordEntity(
    val collection: String,
    val id: String,
    val payload: String,
    val updatedAtMillis: Long,
)

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspace_records WHERE collection = :collection ORDER BY updatedAtMillis DESC")
    fun observeCollection(collection: String): Flow<List<WorkspaceRecordEntity>>

    @Query("SELECT * FROM workspace_records WHERE collection = :collection AND id = :id LIMIT 1")
    suspend fun getRecord(collection: String, id: String): WorkspaceRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: WorkspaceRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<WorkspaceRecordEntity>)

    @Query("DELETE FROM workspace_records WHERE collection = :collection AND id = :id")
    suspend fun deleteRecord(collection: String, id: String)
}

@Database(
    entities = [WorkspaceRecordEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class HamrahKarDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao

    companion object {
        @Volatile
        private var instance: HamrahKarDatabase? = null

        fun getInstance(context: Context): HamrahKarDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HamrahKarDatabase::class.java,
                    "hamrahkar_local.db",
                ).build().also { instance = it }
            }
    }
}
