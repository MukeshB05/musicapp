package com.example.data.remote

import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface DreamlyApiService {

  @GET("search/songs")
  suspend fun searchSongs(
    @Query("query") query: String,
    @Query("limit") limit: Int = 20,
    @Query("page") page: Int = 0,
  ): SongsSearchResponseDto

  @GET("search/playlists")
  suspend fun searchPlaylists(
    @Query("query") query: String,
    @Query("limit") limit: Int = 12,
    @Query("page") page: Int = 0,
  ): PlaylistsSearchResponseDto

  @GET("search/albums")
  suspend fun searchAlbums(
    @Query("query") query: String,
    @Query("limit") limit: Int = 12,
    @Query("page") page: Int = 0,
  ): AlbumsSearchResponseDto

  @GET("search/artists")
  suspend fun searchArtists(
    @Query("query") query: String,
    @Query("limit") limit: Int = 12,
    @Query("page") page: Int = 0,
  ): ArtistsSearchResponseDto

  @GET("playlists")
  suspend fun getPlaylistDetail(
    @Query("id") id: String,
    @Query("limit") limit: Int = 30,
  ): PlaylistDetailResponseDto

  @GET("albums")
  suspend fun getAlbumDetail(
    @Query("id") id: String,
  ): AlbumDetailResponseDto

  @GET("artists")
  suspend fun getArtistDetail(
    @Query("id") id: String,
  ): ArtistDetailResponseDto

  @GET("songs/{id}/lyrics")
  suspend fun getSongLyrics(
    @Path("id") id: String,
  ): LyricsResponseDto

  @GET("songs/{id}/suggestions")
  suspend fun getSongSuggestions(
    @Path("id") id: String,
    @Query("limit") limit: Int = 12,
  ): SuggestionsResponseDto

  companion object {
    private const val BASE_URL = "https://dreamly5api-three.vercel.app/api/"

    fun create(): DreamlyApiService {
      val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
      }
      val client = OkHttpClient.Builder()
        .addInterceptor(logging)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

      val moshi = Moshi.Builder().build()

      return Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(DreamlyApiService::class.java)
    }
  }
}
