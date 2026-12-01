package com.filemanagerpro.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "trash")
data class TrashEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Name of the file inside the app's trash folder. */
    val storedName: String,
    val originalPath: String,
    val originalName: String,
    val deletedAt: Long,
    val size: Long,
    val isDir: Boolean
)

@Dao
interface TrashDao {
    @Query("SELECT * FROM trash ORDER BY deletedAt DESC")
    fun observeAll(): Flow<List<TrashEntry>>

    @Query("SELECT * FROM trash")
    suspend fun getAll(): List<TrashEntry>

    @Query("SELECT * FROM trash WHERE deletedAt < :before")
    suspend fun olderThan(before: Long): List<TrashEntry>

    @Insert
    suspend fun insert(entry: TrashEntry): Long

    @Delete
    suspend fun delete(entry: TrashEntry)

    @Query("DELETE FROM trash")
    suspend fun deleteAll()
}

@Database(entities = [TrashEntry::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trashDao(): TrashDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(ctx: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(ctx.applicationContext, AppDatabase::class.java, "fmp.db")
                .build().also { instance = it }
        }
    }
}
