package com.lightleaping.bizenglish.exception

import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.validation.FieldError
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.server.ResponseStatusException
import org.springframework.validation.BindException

data class ErrorResponse(
    val status: Int,
    val error: String,
    val message: String?,
    val timestamp: String = java.time.LocalDateTime.now().toString()
)

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(MethodArgumentTypeMismatchException::class,
                      MissingServletRequestParameterException::class,
                      BindException::class)
    fun handleBadRequest(e: Exception): ResponseEntity<ErrorResponse> {
        log.warn("400 BAD_REQUEST: {}", e.message, e)
        return ResponseEntity.badRequest().body(ErrorResponse(
            status = 400,
            error = "BAD_REQUEST",
            message = e.message ?: "invalid request"
        ))
    }

    @ExceptionHandler(ResponseStatusException::class)
    fun handleRse(e: ResponseStatusException): ResponseEntity<ErrorResponse> {
        if (e.statusCode.is4xxClientError) {
            log.warn("RSE {}: {}", e.statusCode, e.reason)
        } else {
            log.error("RSE {}: {}", e.statusCode, e.reason, e)
        }
        return ResponseEntity.status(e.statusCode).body(ErrorResponse(
            status = e.statusCode.value(),
            error = e.statusCode.toString(),
            message = e.reason ?: "error"
        ))
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val fieldErrors = ex.bindingResult.fieldErrors.joinToString(", ") { fieldError ->
            when (fieldError.field) {
                "email" -> "올바른 이메일 형식을 입력해주세요."
                "password" -> "비밀번호를 입력해주세요."
                "displayName" -> "이름을 입력해주세요."
                else -> "${fieldError.field}: ${fieldError.defaultMessage}"
            }
        }
        
        log.warn("Validation error: $fieldErrors")
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse(
                status = 400,
                error = "BAD_REQUEST",
                message = fieldErrors
            ))
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleJsonParse(ex: HttpMessageNotReadableException): ResponseEntity<ErrorResponse> {
        log.warn("JSON parse error: ${ex.message}")
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse(
                status = 400,
                error = "BAD_REQUEST",
                message = "요청 데이터 형식이 올바르지 않습니다. 다시 시도해주세요."
            ))
    }

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleDataIntegrity(ex: DataIntegrityViolationException): ResponseEntity<ErrorResponse> {
        log.warn("Data integrity violation: ${ex.message}")
        
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(ErrorResponse(
                status = 409,
                error = "CONFLICT",
                message = "이미 사용 중인 이메일입니다."
            ))
    }

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleIllegalArgument(ex: IllegalArgumentException): ResponseEntity<ErrorResponse> {
        log.warn("Illegal argument: ${ex.message}")
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse(
                status = 400,
                error = "BAD_REQUEST",
                message = ex.message
            ))
    }

    @ExceptionHandler(Exception::class)
    fun handleGeneric(ex: Exception): ResponseEntity<ErrorResponse> {
        log.error("500 SERVER_ERROR", ex)  // ✅ 스택트레이스 강제 출력
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorResponse(
                status = 500,
                error = "SERVER_ERROR",
                message = "서버 처리 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요."
            ))
    }
}
