package com.lightleaping.bizenglish.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class RequestLoggingFilter : OncePerRequestFilter() {
    
    private val logger = LoggerFactory.getLogger(RequestLoggingFilter::class.java)

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val sb = StringBuilder()
        sb.append("REQ ").append(request.method).append(" ").append(request.requestURI)
        if (request.queryString != null) {
            sb.append("?").append(request.queryString)
        }
        sb.append(" CT=").append(request.contentType)
        sb.append(" UA=").append(request.getHeader("User-Agent")?.take(50) ?: "unknown")
        
        logger.info(sb.toString())
        
        filterChain.doFilter(request, response)
        
        logger.info("RES ${response.status} ${request.method} ${request.requestURI}")
    }
}
