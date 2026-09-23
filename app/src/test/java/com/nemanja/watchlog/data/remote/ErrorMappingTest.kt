package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.domain.model.AppException
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.errorKind
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException

class ErrorMappingTest {

    private fun http(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody(null)))

    @Test
    fun `no connection is a network error`() {
        assertEquals(ErrorKind.NETWORK, UnknownHostException("api.themoviedb.org").toAppException().kind)
        assertEquals(ErrorKind.NETWORK, ConnectException("refused").toAppException().kind)
        assertEquals(ErrorKind.NETWORK, IOException("connection reset").toAppException().kind)
    }

    @Test
    fun `a socket timeout is a timeout, not a generic network error`() {
        assertEquals(ErrorKind.TIMEOUT, SocketTimeoutException("timeout").toAppException().kind)
    }

    @Test
    fun `http status codes map to what the user can do about them`() {
        assertEquals(ErrorKind.RATE_LIMITED, http(429).toAppException().kind)
        assertEquals(ErrorKind.NOT_FOUND, http(404).toAppException().kind)
        assertEquals(ErrorKind.UNAUTHORIZED, http(401).toAppException().kind)
        assertEquals(ErrorKind.UNAUTHORIZED, http(403).toAppException().kind)
        assertEquals(ErrorKind.SERVER, http(500).toAppException().kind)
        assertEquals(ErrorKind.SERVER, http(503).toAppException().kind)
        assertEquals(ErrorKind.UNKNOWN, http(418).toAppException().kind)
    }

    @Test
    fun `anything else, such as a malformed response, is unknown and keeps its cause`() {
        val cause = SerializationException("bad json")
        val mapped = cause.toAppException()
        assertEquals(ErrorKind.UNKNOWN, mapped.kind)
        assertSame(cause, mapped.cause)
    }

    @Test
    fun `an already classified exception is not wrapped again`() {
        val original = AppException(ErrorKind.RATE_LIMITED)
        assertSame(original, original.toAppException())
    }

    @Test
    fun `errorKind reads the kind and treats foreign exceptions as unknown`() {
        assertEquals(ErrorKind.SERVER, AppException(ErrorKind.SERVER).errorKind())
        assertEquals(ErrorKind.UNKNOWN, IllegalStateException().errorKind())
    }

    @Test
    fun `apiCall returns the value on success`() = runBlocking {
        assertEquals(42, apiCall { 42 }.getOrNull())
    }

    @Test
    fun `apiCall turns a failure into a classified exception`() = runBlocking {
        val result = apiCall<Int> { throw UnknownHostException() }
        assertEquals(ErrorKind.NETWORK, result.exceptionOrNull()!!.errorKind())
    }

    @Test
    fun `apiCall never swallows cancellation`() {
        try {
            runBlocking { apiCall<Int> { throw CancellationException("superseded") } }
            fail("cancellation must propagate")
        } catch (expected: CancellationException) {
            assertTrue(expected.message == "superseded")
        }
    }

    // --- retry back-off ---

    @Test
    fun `retry waits as long as retry-after says, capped`() {
        assertEquals(2_000L, retryDelayMillis("2", attempt = 1))
        assertEquals(5_000L, retryDelayMillis("60", attempt = 1))
        assertEquals(0L, retryDelayMillis("0", attempt = 1))
    }

    @Test
    fun `without a usable retry-after the wait grows with the attempt`() {
        assertEquals(1_000L, retryDelayMillis(null, attempt = 1))
        assertEquals(2_000L, retryDelayMillis("soon", attempt = 2))
        assertEquals(1_000L, retryDelayMillis("-5", attempt = 1))
    }

    @Test
    fun `it gives up after two retries`() {
        assertNull(retryDelayMillis("1", attempt = 3))
    }
}
