package com.mov3lix.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watchlist")
data class WatchlistEntity(
    @PrimaryKey val key: String,
    val providerId: String,
    val mediaId: String,
    val title: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val mediaType: String,
    val year: Int?,
    val rating: Double?,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val key: String,
    val providerId: String,
    val mediaId: String,
    val episodeId: String?,
    val episodeTitle: String?,
    val season: Int?,
    val episodeNumber: Int?,
    val title: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val mediaType: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "installed_extensions")
data class InstalledExtensionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val version: String,
    val versionCode: Int,
    val description: String,
    val author: String,
    val iconUrl: String?,
    val pluginClass: String,
    val language: String,
    val localPath: String,
    val sourceRepoUrl: String?,
    val pluginFormat: String = "MOV3LIX",
    val isBuiltIn: Boolean = false,
    val enabled: Boolean = true,
    val installedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "extension_repos")
data class ExtensionRepoEntity(
    @PrimaryKey val url: String,
    val name: String,
    val description: String = "",
    val lastSyncedAt: Long = System.currentTimeMillis()
)
