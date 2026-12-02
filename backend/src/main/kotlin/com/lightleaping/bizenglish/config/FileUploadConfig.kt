package com.lightleaping.bizenglish.config

import org.springframework.boot.web.servlet.MultipartConfigFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.util.unit.DataSize
import jakarta.servlet.MultipartConfigElement

@Configuration
class FileUploadConfig {

    @Bean
    fun multipartConfigElement(): MultipartConfigElement {
        val factory = MultipartConfigFactory()
        
        // 파일 크기 제한 (10MB)
        factory.setMaxFileSize(DataSize.ofMegabytes(10))
        
        // 전체 요청 크기 제한 (10MB)
        factory.setMaxRequestSize(DataSize.ofMegabytes(10))
        
        // 임시 파일 저장 위치
        factory.setLocation(System.getProperty("java.io.tmpdir"))
        
        return factory.createMultipartConfig()
    }
}
