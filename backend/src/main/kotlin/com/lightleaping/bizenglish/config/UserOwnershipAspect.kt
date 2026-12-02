package com.lightleaping.bizenglish.config

import org.aspectj.lang.ProceedingJoinPoint
import org.aspectj.lang.annotation.Around
import org.aspectj.lang.annotation.Aspect
import org.aspectj.lang.reflect.MethodSignature
import org.springframework.http.HttpStatus
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException
import kotlin.reflect.full.memberProperties
import kotlin.reflect.jvm.isAccessible
import kotlin.reflect.jvm.kotlinFunction

/**
 * API 요청에 포함된 userId가 JWT의 사용자와 같은지 공통으로 검사한다.
 * 경로/쿼리 파라미터와 request DTO의 userId를 모두 대상으로 한다.
 */
@Aspect
@Component
class UserOwnershipAspect {
    @Around("execution(public * com.lightleaping.bizenglish.api..*Controller.*(..))" +
        " && !within(com.lightleaping.bizenglish.api.auth.AuthController)" +
        " && !within(com.lightleaping.bizenglish.api.health..*)")
    fun verifyUserOwnership(joinPoint: ProceedingJoinPoint): Any? {
        val authentication = SecurityContextHolder.getContext().authentication
        val authenticatedUserId = authentication?.principal as? Long ?: return joinPoint.proceed()
        val signature = joinPoint.signature as? MethodSignature ?: return joinPoint.proceed()
        val valueArguments = signature.method.kotlinFunction?.parameters
            ?.filter { it.kind == kotlin.reflect.KParameter.Kind.VALUE }
            .orEmpty()

        joinPoint.args.forEachIndexed { index, argument ->
            if (argument == null) return@forEachIndexed
            val parameterName = valueArguments.getOrNull(index)?.name
            if (parameterName == "userId") validate(authenticatedUserId, numberToLong(argument))
            extractDtoUserId(argument)?.let { validate(authenticatedUserId, it) }
        }
        return joinPoint.proceed()
    }

    private fun extractDtoUserId(value: Any): Long? {
        if (value is Number || value is String || value is Collection<*> || value is Map<*, *>) return null
        return runCatching {
            val property = value::class.memberProperties.firstOrNull { it.name == "userId" } ?: return null
            property.isAccessible = true
            numberToLong(property.getter.call(value))
        }.getOrNull()
    }

    private fun numberToLong(value: Any?): Long? = when (value) {
        is Number -> value.toLong()
        is String -> value.toLongOrNull()
        else -> null
    }

    private fun validate(authenticatedUserId: Long, requestedUserId: Long?) {
        if (requestedUserId != null && requestedUserId != authenticatedUserId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "다른 사용자의 데이터에는 접근할 수 없습니다.")
        }
    }
}
