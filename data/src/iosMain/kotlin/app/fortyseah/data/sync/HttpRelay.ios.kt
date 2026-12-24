@file:OptIn(ExperimentalForeignApi::class)

package app.fortyseah.data.sync

import app.fortyseah.data.toByteArray
import app.fortyseah.data.toNSData
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CompletableDeferred
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableData
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.Foundation.NSURLRequestReloadIgnoringLocalCacheData
import platform.Foundation.NSURLResponse
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionConfiguration
import platform.Foundation.NSURLSessionDataDelegateProtocol
import platform.Foundation.NSURLSessionDataTask
import platform.Foundation.NSURLSessionResponseAllow
import platform.Foundation.NSURLSessionResponseCancel
import platform.Foundation.NSURLSessionResponseDisposition
import platform.Foundation.NSURLSessionTask
import platform.Foundation.appendData
import platform.Foundation.setHTTPBody
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue
import platform.darwin.NSObject
import kotlin.time.DurationUnit

actual fun httpRelay(address: String): Relay = HttpRelay(address, ::exchange)

/** Keeps nothing: no cookies, passwords or cache, where a cached answer would also hide a 304. */
internal fun relayConfiguration(): NSURLSessionConfiguration =
    NSURLSessionConfiguration.ephemeralSessionConfiguration.apply {
        HTTPAdditionalHeaders = FIXED_HEADERS.toMap<Any?, Any?>()
        HTTPShouldSetCookies = false
        HTTPCookieStorage = null
        URLCredentialStorage = null
        URLCache = null
        requestCachePolicy = NSURLRequestReloadIgnoringLocalCacheData
        timeoutIntervalForRequest = PATIENCE.toDouble(DurationUnit.SECONDS)
    }

/** One for the app, as a session lasts until it is ended, and keeps its connection for the next request. */
private val session by lazy { NSURLSession.sessionWithConfiguration(relayConfiguration()) }

private suspend fun exchange(
    method: String,
    url: String,
    headers: Map<String, String>,
    body: ByteArray?,
): HttpAnswer? {
    val request =
        NSMutableURLRequest(uRL = NSURL(string = url)).apply {
            setHTTPMethod(method)
            headers.forEach { (name, value) -> setValue(value, forHTTPHeaderField = name) }
            body?.let { setHTTPBody(it.toNSData()) }
        }
    val asked = Asked()
    val task = session.dataTaskWithRequest(request).apply { setDelegate(asked) }
    task.resume()
    try {
        return asked.answer.await()
    } finally {
        task.cancel()
    }
}

/** Follows one request to its [answer]: null when none came whole. Only its first outcome counts. */
private class Asked :
    NSObject(),
    NSURLSessionDataDelegateProtocol {
    val answer = CompletableDeferred<HttpAnswer?>()
    private val body = NSMutableData()

    private fun NSURLResponse?.withBody(body: ByteArray): HttpAnswer? =
        (this as? NSHTTPURLResponse)?.run {
            HttpAnswer(
                statusCode.toInt(),
                valueForHTTPHeaderField(MARK) == "1",
                valueForHTTPHeaderField("ETag"),
                body,
            )
        }

    override fun URLSession(
        session: NSURLSession,
        task: NSURLSessionTask,
        willPerformHTTPRedirection: NSHTTPURLResponse,
        newRequest: NSURLRequest,
        completionHandler: (NSURLRequest?) -> Unit,
    ) = completionHandler(null)

    override fun URLSession(
        session: NSURLSession,
        dataTask: NSURLSessionDataTask,
        didReceiveResponse: NSURLResponse,
        completionHandler: (NSURLSessionResponseDisposition) -> Unit,
    ) {
        val answered = didReceiveResponse.withBody(ByteArray(0))
        val hasFile = answered?.status == 200
        if (!hasFile) answer.complete(answered)
        completionHandler(if (hasFile) NSURLSessionResponseAllow else NSURLSessionResponseCancel)
    }

    override fun URLSession(
        session: NSURLSession,
        dataTask: NSURLSessionDataTask,
        didReceiveData: NSData,
    ) {
        body.appendData(didReceiveData)
        if (body.length > SealedFile.MAX_BYTES.toULong()) dataTask.cancel()
    }

    override fun URLSession(
        session: NSURLSession,
        task: NSURLSessionTask,
        didCompleteWithError: NSError?,
    ) {
        answer.complete(if (didCompleteWithError == null) task.response.withBody(body.toByteArray()) else null)
    }
}
