package com.mov3lix.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM watchlist ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<WatchlistEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist WHERE `key` = :key)")
    fun observeIsInWatchlist(key: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WatchlistEntity)

    @Query("DELETE FROM watchlist WHERE `key` = :key")
    suspend fun deleteByKey(key: String)
}

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE `key` = :key LIMIT 1")
    suspend fun getByKey(key: String): WatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WatchHistoryEntity)

    @Query("DELETE FROM watch_history WHERE `key` = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM watch_history")
    suspend fun clearAll()
}

@Dao
interface ExtensionDao {
    @Query("SELECT * FROM installed_extensions ORDER BY isBuiltIn DESC, name ASC")
    fun observeInstalled(): Flow<List<InstalledExtensionEntity>>

    @Query("SELECT * FROM installed_extensions")
    suspend fun getAllInstalled(): List<InstalledExtensionEntity>

    @Query("SELECT * FROM installed_extensions WHERE id = :id LIMIT 1")
    suspend fun getInstalledById(id: String): InstalledExtensionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExtension(entity: InstalledExtensionEntity)

    @Query("UPDATE installed_extensions SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("DELETE FROM installed_extensions WHERE id = :id")
    suspend fun deleteExtension(id: String)

    @Query("SELECT * FROM extension_repos ORDER BY name ASC")
    fun observeRepos(): Flow<List<ExtensionRepoEntity>>

    @Query("SELECT * FROM extension_repos")
    suspend fun getAllRepos(): List<ExtensionRepoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRepo(repo: ExtensionRepoEntity)

    @Query("DELETE FROM extension_repos WHERE url = :url")
    suspend fun deleteRepo(url: String)
}
