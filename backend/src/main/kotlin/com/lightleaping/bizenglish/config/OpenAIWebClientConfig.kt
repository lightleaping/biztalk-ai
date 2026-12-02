package com.lightleaping.bizenglish.config

import io.netty.channel.ChannelOption
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.reactive.ReactorClientHttpConnector
import org.springframework.web.reactive.function.client.WebClient
import reactor.netty.http.client.HttpClient
import java.time.Duration

@Configuration
class OpenAIWebClientConfig {

    @Value("\${openai.api.key:}")
    private lateinit var apiKey: String

    @Bean(name = ["openAIWebClient"])
    fun openAIWebClient(builder: WebClient.Builder): WebClient {
        val httpClient = HttpClient.create()
            .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 30_000) // ✅ 연결 타임아웃 증가
            .option(ChannelOption.SO_KEEPALIVE, true) // ✅ Keep-Alive 활성화
            .responseTimeout(Duration.ofSeconds(120)) // ✅ 응답 타임아웃 증가
            .doOnConnected { conn ->
                conn.addHandlerLast(io.netty.handler.timeout.ReadTimeoutHandler(120)) // ✅ 읽기 타임아웃
                conn.addHandlerLast(io.netty.handler.timeout.WriteTimeoutHandler(30)) // ✅ 쓰기 타임아웃
            }

        return builder
            .baseUrl("https://api.openai.com")
            .clientConnector(ReactorClientHttpConnector(httpClient))
            .build()
    }
}

