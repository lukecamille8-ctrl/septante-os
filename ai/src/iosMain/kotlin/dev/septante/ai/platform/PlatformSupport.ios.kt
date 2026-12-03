package dev.septante.ai.platform

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSDate
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.dataUsingEncoding
import platform.Foundation.setHTTPBody
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue
import platform.Foundation.timeIntervalSince1970
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal actual class PlatformHttpClient actual constructor() {
    actual suspend fun postJson(url: String, jsonBody: String): HttpPostResponse =
        suspendCancellableCoroutine { cont ->
            val nsUrl = NSURL.URLWithString(url)
                ?: run {
                    cont.resumeWithException(IllegalArgumentException("Invalid URL: $url"))
                    return@suspendCancellableCoroutine
                }

            val request = NSMutableURLRequest.requestWithURL(nsUrl).apply {
                setHTTPMethod("POST")
                setValue("application/json", forHTTPHeaderField = "Content-Type")
                val nsBody = NSString.create(string = jsonBody)
                setHTTPBody(nsBody.dataUsingEncoding(NSUTF8StringEncoding))
            }

            val task = NSURLSession.sharedSession.dataTaskWithRequest(request) { data, response, error ->
                if (error != null) {
                    cont.resumeWithException(IllegalStateException(error.localizedDescription))
                    return@dataTaskWithRequest
                }
                val statusCode = (response as? NSHTTPURLResponse)?.statusCode?.toInt() ?: 0
                val body = data?.let { NSString.create(data = it, encoding = NSUTF8StringEncoding)?.toString() }.orEmpty()
                cont.resume(HttpPostResponse(statusCode = statusCode, body = body))
            }

            cont.invokeOnCancellation { task.cancel() }
            task.resume()
        }
}

internal actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
