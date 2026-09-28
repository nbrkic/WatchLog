package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.data.remote.dto.CollectionDetailsDto
import com.nemanja.watchlog.data.remote.dto.GenreListResponseDto
import com.nemanja.watchlog.data.remote.dto.MovieDetailsDto
import com.nemanja.watchlog.data.remote.dto.MovieDto
import com.nemanja.watchlog.data.remote.dto.PagedResponseDto
import com.nemanja.watchlog.data.remote.dto.PersonDetailsDto
import com.nemanja.watchlog.data.remote.dto.TvSeasonDetailsDto
import com.nemanja.watchlog.data.remote.dto.TvShowDetailsDto
import com.nemanja.watchlog.data.remote.dto.TvShowDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApiService {

    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): PagedResponseDto<MovieDto>

    @GET("movie/{movieId}")
    suspend fun getMovieDetails(
        @Path("movieId") movieId: Int,
        @Query("append_to_response") appendToResponse: String = "credits,videos,similar,release_dates"
    ): MovieDetailsDto

    /** A franchise ("collection") and all of its films. */
    @GET("collection/{collectionId}")
    suspend fun getCollection(@Path("collectionId") collectionId: Int): CollectionDetailsDto

    @GET("movie/popular")
    suspend fun getPopularMovies(@Query("page") page: Int = 1): PagedResponseDto<MovieDto>

    @GET("movie/top_rated")
    suspend fun getTopRatedMovies(@Query("page") page: Int = 1): PagedResponseDto<MovieDto>

    @GET("movie/now_playing")
    suspend fun getNowPlayingMovies(@Query("page") page: Int = 1): PagedResponseDto<MovieDto>

    /** timeWindow: "day" or "week" */
    @GET("trending/movie/{timeWindow}")
    suspend fun getTrendingMovies(
        @Path("timeWindow") timeWindow: String,
        @Query("page") page: Int = 1
    ): PagedResponseDto<MovieDto>

    @GET("discover/movie")
    suspend fun discoverMovies(
        @Query("page") page: Int = 1,
        @Query("with_genres") withGenres: String? = null,
        @Query("primary_release_year") releaseYear: Int? = null,
        @Query("sort_by") sortBy: String? = null,
        @Query("vote_average.gte") minRating: Double? = null,
        @Query("with_original_language") originalLanguage: String? = null,
        @Query("with_runtime.gte") minRuntime: Int? = null,
        @Query("with_runtime.lte") maxRuntime: Int? = null,
        @Query("vote_count.gte") minVotes: Int? = null,
        @Query("primary_release_date.gte") releasedFrom: String? = null,
        @Query("primary_release_date.lte") releasedBefore: String? = null,
        @Query("with_crew") withCrew: Int? = null,
        @Query("with_cast") withCast: Int? = null
    ): PagedResponseDto<MovieDto>

    @GET("genre/movie/list")
    suspend fun getGenres(): GenreListResponseDto

    /** An actor with everything they acted in, movies and shows, in one call. */
    @GET("person/{personId}")
    suspend fun getPerson(
        @Path("personId") personId: Int,
        @Query("append_to_response") appendToResponse: String = "movie_credits,tv_credits"
    ): PersonDetailsDto

    @GET("search/tv")
    suspend fun searchShows(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): PagedResponseDto<TvShowDto>

    @GET("tv/{showId}")
    suspend fun getShowDetails(
        @Path("showId") showId: Int,
        @Query("append_to_response") appendToResponse: String = "aggregate_credits,videos,similar,content_ratings"
    ): TvShowDetailsDto

    @GET("tv/{showId}/season/{seasonNumber}")
    suspend fun getSeason(
        @Path("showId") showId: Int,
        @Path("seasonNumber") seasonNumber: Int
    ): TvSeasonDetailsDto

    @GET("tv/popular")
    suspend fun getPopularShows(@Query("page") page: Int = 1): PagedResponseDto<TvShowDto>

    @GET("tv/top_rated")
    suspend fun getTopRatedShows(@Query("page") page: Int = 1): PagedResponseDto<TvShowDto>

    /** timeWindow: "day" or "week" */
    @GET("trending/tv/{timeWindow}")
    suspend fun getTrendingShows(
        @Path("timeWindow") timeWindow: String,
        @Query("page") page: Int = 1
    ): PagedResponseDto<TvShowDto>

    @GET("discover/tv")
    suspend fun discoverShows(
        @Query("page") page: Int = 1,
        @Query("with_genres") withGenres: String? = null,
        @Query("first_air_date_year") firstAirYear: Int? = null,
        @Query("sort_by") sortBy: String? = null,
        @Query("vote_average.gte") minRating: Double? = null,
        @Query("with_original_language") originalLanguage: String? = null,
        @Query("vote_count.gte") minVotes: Int? = null,
        @Query("first_air_date.gte") airedFrom: String? = null,
        @Query("first_air_date.lte") airedBefore: String? = null
    ): PagedResponseDto<TvShowDto>

    @GET("genre/tv/list")
    suspend fun getShowGenres(): GenreListResponseDto
}
