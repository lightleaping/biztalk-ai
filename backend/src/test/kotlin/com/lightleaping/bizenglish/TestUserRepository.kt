package com.lightleaping.bizenglish

import com.lightleaping.bizenglish.domain.User
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class TestUserRepository {
    private val seq = AtomicLong(0L)
    private val byId = ConcurrentHashMap<Long, User>()
    private val byEmail = ConcurrentHashMap<String, Long>()

    fun findByEmail(email: String): User? =
        byEmail[email]?.let { byId[it] }

    fun findById(id: Long): User? = byId[id]

    fun save(user: User): User {
        val id = if (user.id == 0L) seq.incrementAndGet() else user.id
        val newUser = user.copy(id = id)
        byId[id] = newUser
        byEmail[newUser.email] = id
        return newUser
    }
}
