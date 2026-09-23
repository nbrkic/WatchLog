package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.data.remote.dto.GenreListResponseDto
import com.nemanja.watchlog.data.remote.dto.MovieDetailsDto
import com.nemanja.watchlog.data.remote.dto.MovieDto
import com.nemanja.watchlog.data.remote.dto.PagedResponseDto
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
        @Query("append_to_response") appendToResponse: String = "credits,videos,similar"
    ): MovieDetailsDto

    @GET("movie/popular")
    suspend fun getPopularMovies(@Query("page") page: Int = 1): PagedResponseDto<MovieDto>

    @GET("movie/top_rated")
    suspend fun getTopRatedMovies(@Query("page") page: Int = 1): PagedResponseDto<MovieDto>

    @GET("movie/upcoming")
    suspend fun getUpcomingMovies(@Query("page") page: Int = 1): PagedResponseDto<MovieDto>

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
        @Query("primary_release_date.lte") releasedBefore: String? = null,
        @Query("with_crew") withCrew: Int? = null,
        @Query("with_cast") withCast: Int? = null
    ): PagedResponseDto<MovieDto>

    @GET("genre/movie/list")
    suspend fun getGenres(): GenreListResponseDto
}
