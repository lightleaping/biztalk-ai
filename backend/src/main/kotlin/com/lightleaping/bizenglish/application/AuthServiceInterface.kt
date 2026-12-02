package com.lightleaping.bizenglish.application

import com.lightleaping.bizenglish.domain.User

interface AuthServiceInterface {
    fun signup(email: String, rawPassword: String, displayName: String): User
    fun login(email: String, rawPassword: String): User
    fun getUserById(userId: Long): User
    fun guestLogin(): User
    fun socialLogin(email: String, displayName: String): User
    fun changePassword(userId: Long, currentPassword: String, newPassword: String)
}
