package com.ultragraphics.boosterpro.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import com.ultragraphics.boosterpro.data.model.BenchmarkResult
import com.ultragraphics.boosterpro.data.model.GameMetadataEntity
import com.ultragraphics.boosterpro.data.model.GameModePreference
import com.ultragraphics.boosterpro.data.model.GraphicsPreset
import com.ultragraphics.boosterpro.data.model.GraphicsProfile
import com.ultragraphics.boosterpro.data.model.PerformanceSession
import com.ultragraphics.boosterpro.data.model.QualityLevel
import kotlinx.coroutines.flow.Flow

class Converters {
    @TypeConverter
    fun fromPreset(value: GraphicsPreset): String = value.name

    @TypeConverter
    fun toPreset(value: String): GraphicsPreset =
        runCatching { GraphicsPreset.valueOf(value) }.getOrDefault(GraphicsPreset.MEDIUM)

    @TypeConverter
    fun fromQuality(value: QualityLevel): String = value.name

    @TypeConverter
    fun toQuality(value: String): QualityLevel =
        runCatching { QualityLevel.valueOf(value) }.getOrDefault(QualityLevel.MEDIUM)

    @TypeConverter
    fun fromGameMode(value: GameModePreference): String = value.name

    @TypeConverter
    fun toGameMode(value: String): GameModePreference =
        runCatching { GameModePreference.valueOf(value) }.getOrDefault(GameModePreference.PERFORMANCE)
}

@Dao
interface GraphicsProfileDao {
    @Query("SELECT * FROM graphics_profiles ORDER BY isDefault DESC, updatedAt DESC")
    fun observeAll(): Flow<List<GraphicsProfile>>

    @Query("SELECT * FROM graphics_profiles WHERE packageName = :pkg ORDER BY updatedAt DESC")
    fun observeForPackage(pkg: String): Flow<List<GraphicsProfile>>

    @Query("SELECT * FROM graphics_profiles WHERE id = :id")
    suspend fun getById(id: Long): GraphicsProfile?

    @Query("SELECT * FROM graphics_profiles WHERE packageName = :pkg ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestForPackage(pkg: String): GraphicsProfile?

    @Query("SELECT * FROM graphics_profiles WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultProfile(): GraphicsProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: GraphicsProfile): Long

    @Update
    suspend fun update(profile: GraphicsProfile)

    @Delete
    suspend fun delete(profile: GraphicsProfile)

    @Query("SELECT COUNT(*) FROM graphics_profiles")
    suspend fun count(): Int
}

@Dao
interface GameMetadataDao {
    @Query("SELECT * FROM game_metadata")
    fun observeAll(): Flow<List<GameMetadataEntity>>

    @Query("SELECT * FROM game_metadata WHERE packageName = :pkg")
    suspend fun get(pkg: String): GameMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: GameMetadataEntity)
}

@Dao
interface PerformanceSessionDao {
    @Query("SELECT * FROM performance_sessions ORDER BY startTimeMs DESC")
    fun observeAll(): Flow<List<PerformanceSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: PerformanceSession): Long

    @Delete
    suspend fun delete(session: PerformanceSession)

    @Query("DELETE FROM performance_sessions")
    suspend fun clearAll()
}

@Dao
interface BenchmarkResultDao {
    @Query("SELECT * FROM benchmark_results ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<BenchmarkResult>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(result: BenchmarkResult): Long

    @Delete
    suspend fun delete(result: BenchmarkResult)

    @Query("DELETE FROM benchmark_results")
    suspend fun clearAll()
}

@Database(
    entities = [
        GraphicsProfile::class,
        GameMetadataEntity::class,
        PerformanceSession::class,
        BenchmarkResult::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun graphicsProfileDao(): GraphicsProfileDao
    abstract fun gameMetadataDao(): GameMetadataDao
    abstract fun performanceSessionDao(): PerformanceSessionDao
    abstract fun benchmarkResultDao(): BenchmarkResultDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ultra_graphics_db"
                ).fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
