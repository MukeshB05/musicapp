package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ImageDto(
  val quality: String? = null,
  val url: String? = null,
)

@JsonClass(generateAdapter = true)
data class DownloadUrlDto(
  val quality: String? = null,
  val url: String? = null,
)

@JsonClass(generateAdapter = true)
data class AlbumRefDto(
  val id: String? = null,
  val name: String? = null,
  val url: String? = null,
)

@JsonClass(generateAdapter = true)
data class ArtistMiniDto(
  val id: String? = null,
  val name: String? = null,
  val role: String? = null,
  val image: List<ImageDto>? = null,
  val type: String? = null,
)

@JsonClass(generateAdapter = true)
data class ArtistsContainerDto(
  val primary: List<ArtistMiniDto>? = null,
  val featured: List<ArtistMiniDto>? = null,
  val all: List<ArtistMiniDto>? = null,
)

@JsonClass(generateAdapter = true)
data class SongDto(
  val id: String,
  val name: String? = null,
  val year: String? = null,
  val duration: Int? = null,
  val language: String? = null,
  val hasLyrics: Boolean? = null,
  val album: AlbumRefDto? = null,
  val artists: ArtistsContainerDto? = null,
  val image: List<ImageDto>? = null,
  val downloadUrl: List<DownloadUrlDto>? = null,
)

@JsonClass(generateAdapter = true)
data class SongsPageDto(
  val total: Int? = null,
  val start: Int? = null,
  val results: List<SongDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class SongsSearchResponseDto(
  val success: Boolean = false,
  val data: SongsPageDto? = null,
)

@JsonClass(generateAdapter = true)
data class PlaylistSearchItemDto(
  val id: String,
  val name: String? = null,
  val image: List<ImageDto>? = null,
  val songCount: Int? = null,
  val language: String? = null,
)

@JsonClass(generateAdapter = true)
data class PlaylistsPageDto(
  val total: Int? = null,
  val results: List<PlaylistSearchItemDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class PlaylistsSearchResponseDto(
  val success: Boolean = false,
  val data: PlaylistsPageDto? = null,
)

@JsonClass(generateAdapter = true)
data class PlaylistDetailDto(
  val id: String,
  val name: String? = null,
  val description: String? = null,
  val songCount: Int? = null,
  val language: String? = null,
  val image: List<ImageDto>? = null,
  val songs: List<SongDto>? = null,
)

@JsonClass(generateAdapter = true)
data class PlaylistDetailResponseDto(
  val success: Boolean = false,
  val data: PlaylistDetailDto? = null,
)

@JsonClass(generateAdapter = true)
data class AlbumSearchItemDto(
  val id: String,
  val name: String? = null,
  val year: Int? = null,
  val language: String? = null,
  val artists: ArtistsContainerDto? = null,
  val image: List<ImageDto>? = null,
)

@JsonClass(generateAdapter = true)
data class AlbumsPageDto(
  val total: Int? = null,
  val results: List<AlbumSearchItemDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class AlbumsSearchResponseDto(
  val success: Boolean = false,
  val data: AlbumsPageDto? = null,
)

@JsonClass(generateAdapter = true)
data class AlbumDetailDto(
  val id: String,
  val name: String? = null,
  val description: String? = null,
  val year: String? = null,
  val language: String? = null,
  val songCount: Int? = null,
  val artists: ArtistsContainerDto? = null,
  val image: List<ImageDto>? = null,
  val songs: List<SongDto>? = null,
)

@JsonClass(generateAdapter = true)
data class AlbumDetailResponseDto(
  val success: Boolean = false,
  val data: AlbumDetailDto? = null,
)

@JsonClass(generateAdapter = true)
data class ArtistsPageDto(
  val total: Int? = null,
  val results: List<ArtistMiniDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ArtistsSearchResponseDto(
  val success: Boolean = false,
  val data: ArtistsPageDto? = null,
)

@JsonClass(generateAdapter = true)
data class ArtistDetailDto(
  val id: String,
  val name: String? = null,
  val followerCount: Int? = null,
  val dominantLanguage: String? = null,
  val image: List<ImageDto>? = null,
  val topSongs: List<SongDto>? = null,
)

@JsonClass(generateAdapter = true)
data class ArtistDetailResponseDto(
  val success: Boolean = false,
  val data: ArtistDetailDto? = null,
)

@JsonClass(generateAdapter = true)
data class LyricsDataDto(
  val lyrics: String? = null,
  val snippet: String? = null,
  val copyright: String? = null,
)

@JsonClass(generateAdapter = true)
data class LyricsResponseDto(
  val success: Boolean = false,
  val data: LyricsDataDto? = null,
)

@JsonClass(generateAdapter = true)
data class SuggestionsResponseDto(
  val success: Boolean = false,
  val data: List<SongDto> = emptyList(),
)
