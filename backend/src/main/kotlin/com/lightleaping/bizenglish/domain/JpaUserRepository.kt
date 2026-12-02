package com.lightleaping.bizenglish.domain

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface JpaUserRepository : JpaRepository<User, Long> {
    fun findByEmail(email: String): User?
}
