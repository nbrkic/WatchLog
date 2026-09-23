package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response

/** Attaches the TMDB v4 read-access token as a Bearer token to every request. */
class TmdbAuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .addHeader("Authorization", "Bearer ${BuildConfig.TMDB_READ_ACCESS_TOKEN}")
            .addHeader("Accept", "application/json")
            .build()
        return chain.proceed(request)
    }
}
