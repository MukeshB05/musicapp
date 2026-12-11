package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.Track
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "recently_played")
data class RecentlyPlayedEntity(
  @PrimaryKey val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationSec: Int,
  val streamUrl: String?,
  val artworkUrl: String?,
  val localResId: Int?,
  val localUriString: String?,
  val localArtworkResId: Int?,
  val language: String,
  val year: String,
  val hasLyrics: Boolean,
  val isBundled: Boolean,
  val isLocal: Boolean,
  val audioQualityLabel: String,
  val playedAtEpochMs: Long,
) {
  fun toTrack(): Track = Track(
    id = id,
    title = title,
    artist = artist,
    album = album,
    durationSec = durationSec,
    streamUrl = streamUrl,
    artworkUrl = artworkUrl,
    localResId = localResId,
    localUriString = localUriString,
    localArtworkResId = localArtworkResId,
    language = language,
    year = year,
    hasLyrics = hasLyrics,
    isBundled = isBundled,
    isLocal = isLocal,
    audioQualityLabel = audioQualityLabel,
  )
}

@Entity(tableName = "favorite_tracks")
data class FavoriteTrackEntity(
  @PrimaryKey val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationSec: Int,
  val streamUrl: String?,
  val artworkUrl: String?,
  val localResId: Int?,
  val localUriString: String?,
  val localArtworkResId: Int?,
  val language: String,
  val year: String,
  val hasLyrics: Boolean,
  val isBundled: Boolean,
  val isLocal: Boolean,
  val audioQualityLabel: String,
  val likedAtEpochMs: Long,
) {
  fun toTrack(): Track = Track(
    id = id,
    title = title,
    artist = artist,
    album = album,
    durationSec = durationSec,
    streamUrl = streamUrl,
    artworkUrl = artworkUrl,
    localResId = localResId,
    localUriString = localUriString,
    localArtworkResId = localArtworkResId,
    language = language,
    year = year,
    hasLyrics = hasLyrics,
    isBundled = isBundled,
    isLocal = isLocal,
    audioQualityLabel = audioQualityLabel,
  )
}

@Entity(tableName = "imported_tracks")
data class ImportedTrackEntity(
  @PrimaryKey val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationSec: Int,
  val localUriString: String,
  val audioQualityLabel: String,
  val addedAtEpochMs: Long,
) {
  fun toTrack(): Track = Track(
    id = id,
    title = title,
    artist = artist,
    album = album,
    durationSec = durationSec,
    streamUrl = null,
    artworkUrl = null,
    localResId = null,
    localUriString = localUriString,
    localArtworkResId = null,
    language = "Local",
    year = "",
    hasLyrics = false,
    isBundled = false,
    isLocal = true,
    audioQualityLabel = audioQualityLabel,
  )
}

@Entity(tableName = "downloaded_tracks")
data class DownloadedTrackEntity(
  @PrimaryKey val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationSec: Int,
  val localFilePath: String,
  val artworkUrl: String?,
  val language: String,
  val year: String,
  val hasLyrics: Boolean,
  val audioQualityLabel: String,
  val fileSizeBytes: Long,
  val downloadedAtEpochMs: Long,
) {
  fun toTrack(): Track = Track(
    id = id,
    title = title,
    artist = artist,
    album = album,
    durationSec = durationSec,
    streamUrl = null,
    artworkUrl = artworkUrl,
    localResId = null,
    localUriString = "file://$localFilePath",
    localArtworkResId = null,
    language = language,
    year = year,
    hasLyrics = hasLyrics,
    isBundled = false,
    isLocal = true,
    audioQualityLabel = "Offline • $audioQualityLabel",
  )
}

fun Track.toRecentlyPlayedEntity(playedAt: Long = System.currentTimeMillis()): RecentlyPlayedEntity =
  RecentlyPlayedEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    durationSec = durationSec,
    streamUrl = streamUrl,
    artworkUrl = artworkUrl,
    localResId = localResId,
    localUriString = localUriString,
    localArtworkResId = localArtworkResId,
    language = language,
    year = year,
    hasLyrics = hasLyrics,
    isBundled = isBundled,
    isLocal = isLocal,
    audioQualityLabel = audioQualityLabel,
    playedAtEpochMs = playedAt,
  )

fun Track.toFavoriteEntity(likedAt: Long = System.currentTimeMillis()): FavoriteTrackEntity =
  FavoriteTrackEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    durationSec = durationSec,
    streamUrl = streamUrl,
    artworkUrl = artworkUrl,
    localResId = localResId,
    localUriString = localUriString,
    localArtworkResId = localArtworkResId,
    language = language,
    year = year,
    hasLyrics = hasLyrics,
    isBundled = isBundled,
    isLocal = isLocal,
    audioQualityLabel = audioQualityLabel,
    likedAtEpochMs = likedAt,
  )

@Dao
interface MusicDao {
  @Query("SELECT * FROM recently_played ORDER BY playedAtEpochMs DESC LIMIT 30")
  fun observeRecentlyPlayed(): Flow<List<RecentlyPlayedEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecentlyPlayed(entity: RecentlyPlayedEntity)

  @Query("DELETE FROM recently_played")
  suspend fun clearRecentlyPlayed()

  @Query("SELECT * FROM favorite_tracks ORDER BY likedAtEpochMs DESC")
  fun observeFavorites(): Flow<List<FavoriteTrackEntity>>

  @Query("SELECT id FROM favorite_tracks")
  fun observeFavoriteIds(): Flow<List<String>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFavorite(entity: FavoriteTrackEntity)

  @Query("DELETE FROM favorite_tracks WHERE id = :trackId")
  suspend fun deleteFavorite(trackId: String)

  @Query("SELECT * FROM imported_tracks ORDER BY addedAtEpochMs DESC")
  fun observeImportedTracks(): Flow<List<ImportedTrackEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertImportedTrack(entity: ImportedTrackEntity)

  @Query("SELECT * FROM downloaded_tracks ORDER BY downloadedAtEpochMs DESC")
  fun observeDownloadedTracks(): Flow<List<DownloadedTrackEntity>>

  @Query("SELECT id FROM downloaded_tracks")
  fun observeDownloadedIds(): Flow<List<String>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDownloadedTrack(entity: DownloadedTrackEntity)

  @Query("DELETE FROM downloaded_tracks WHERE id = :trackId")
  suspend fun deleteDownloadedTrack(trackId: String)
}

@Database(
  entities = [
    RecentlyPlayedEntity::class,
    FavoriteTrackEntity::class,
    ImportedTrackEntity::class,
    DownloadedTrackEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class MusicDatabase : RoomDatabase() {
  abstract fun musicDao(): MusicDao

  companion object {
    @Volatile
    private var instance: MusicDatabase? = null

    fun getInstance(context: Context): MusicDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          MusicDatabase::class.java,
          "resonance_music.db",
        ).build().also { instance = it }
      }
    }
  }
}
