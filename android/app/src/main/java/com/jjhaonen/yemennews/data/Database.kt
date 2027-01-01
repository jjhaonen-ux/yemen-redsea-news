package com.jjhaonen.yemennews.data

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "articles")
data class ArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val url: String,
    val image: String,
    val publishedAt: Long,
    val regionId: String,
    val regionName: String,
    val category: String,
    val breaking: Boolean,
    val relatedJson: String,
)

/** Saved articles keep their own copy, so trimming the feed never removes them. */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val url: String,
    val image: String,
    val publishedAt: Long,
    val regionId: String,
    val regionName: String,
    val category: String,
    val breaking: Boolean,
    val relatedJson: String,
    val savedAt: Long,
)

@Entity(tableName = "region_stats")
data class RegionStatEntity(@PrimaryKey val regionId: String, val count: Int)

@Dao
interface FeedDao {
    @Query("SELECT * FROM articles ORDER BY publishedAt DESC")
    fun articles(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM region_stats ORDER BY count DESC")
    fun stats(): Flow<List<RegionStatEntity>>

    @Query("SELECT COUNT(*) FROM articles WHERE id = :id")
    suspend fun count(id: String): Int

    @Upsert
    suspend fun upsert(items: List<ArticleEntity>)

    @Query("DELETE FROM articles WHERE id NOT IN (SELECT id FROM articles ORDER BY publishedAt DESC LIMIT 250)")
    suspend fun trim()

    @Query("DELETE FROM region_stats")
    suspend fun clearStats()

    @Upsert
    suspend fun upsertStats(items: List<RegionStatEntity>)

    @Transaction
    suspend fun save(articles: List<ArticleEntity>, stats: List<RegionStatEntity>) {
        upsert(articles)
        trim()
        clearStats()
        upsertStats(stats)
    }

    @Query("SELECT * FROM favorites ORDER BY savedAt DESC")
    fun favorites(): Flow<List<FavoriteEntity>>

    @Upsert
    suspend fun addFavorite(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun removeFavorite(id: String)
}

@Database(entities = [ArticleEntity::class, FavoriteEntity::class, RegionStatEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun feedDao(): FeedDao

    companion object {
        fun create(context: Context) =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "news.db").build()
    }
}
