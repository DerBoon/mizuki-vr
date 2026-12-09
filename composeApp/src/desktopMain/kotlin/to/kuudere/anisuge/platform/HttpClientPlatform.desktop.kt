package com.r3ap3redit.anisurgex.platform

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import java.util.concurrent.TimeUnit

actual fun createHttpClient(block: HttpClientConfig<*>.() -> Unit): HttpClient =
    HttpClient(OkHttp) {
        block()

        engine {
            config {
                val dispatcher = Dispatcher()
                dispatcher.maxRequests = 16
                dispatcher.maxRequestsPerHost = 12
                dispatcher(dispatcher)

                connectionPool(
                    ConnectionPool(
                        maxIdleConnections = 5,
                        keepAliveDuration = 30,
                        timeUnit = TimeUnit.SECONDS
                    )
                )
            }
        }
    }
