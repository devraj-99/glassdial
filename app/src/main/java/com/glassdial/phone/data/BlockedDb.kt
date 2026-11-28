package com.glassdial.phone.data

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

@Entity(tableName = "blocked_numbers")
data class BlockedNumber(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val label: String = ""
)

@Dao
interface BlockedDao {
    @Query("SELECT * FROM blocked_numbers ORDER BY id DESC")
    fun all(): Flow<List<BlockedNumber>>

    @Query("SELECT number FROM blocked_numbers")
    suspend fun numbers(): List<String>

    @Insert
    suspend fun add(entry: BlockedNumber)

    @Delete
    suspend fun remove(entry: BlockedNumber)
}

@Database(entities = [BlockedNumber::class], version = 1, exportSchema = false)
abstract class BlockedDb : RoomDatabase() {
    abstract fun dao(): BlockedDao

    companion object {
        @Volatile private var inst: BlockedDb? = null
        fun get(c: Context): BlockedDb =
            inst ?: synchronized(this) {
                inst ?: Room.databaseBuilder(c.applicationContext, BlockedDb::class.java, "glassdial.db")
                    .build().also { inst = it }
            }
    }
}
