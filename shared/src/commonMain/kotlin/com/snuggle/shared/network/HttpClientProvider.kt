package com.snuggle.shared.network

import io.ktor.client.HttpClient

expect fun createHttpClient(): HttpClient
