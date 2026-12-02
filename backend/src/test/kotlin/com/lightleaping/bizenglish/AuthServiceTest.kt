package com.lightleaping.bizenglish

import com.lightleaping.bizenglish.application.EmailAlreadyUsedException
import com.lightleaping.bizenglish.application.InvalidCredentialsException
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class AuthServiceTest {
    private lateinit var repo: TestUserRepository
    private lateinit var sut: TestAuthService

    @BeforeEach
    fun setUp() {
        repo = TestUserRepository()
        sut = TestAuthService(repo)
    }

    @Test
    fun `signup then login succeeds`() {
        val u = sut.signup("a@b.com", "pw1234!", "Alice")
        assertTrue(u.id > 0)
        val logged = sut.login("a@b.com", "pw1234!")
        assertEquals(u.id, logged.id)
    }

    @Test
    fun `login fails with wrong password`() {
        sut.signup("x@y.com", "right-pass", "X")
        assertThrows(InvalidCredentialsException::class.java) {
            sut.login("x@y.com", "wrong-pass")
        }
    }

    @Test
    fun `signup fails with duplicate email`() {
        sut.signup("duplicate@test.com", "password", "First")
        assertThrows(EmailAlreadyUsedException::class.java) {
            sut.signup("duplicate@test.com", "password2", "Second")
        }
    }

    @Test
    fun `login fails with non-existent email`() {
        assertThrows(InvalidCredentialsException::class.java) {
            sut.login("nonexistent@test.com", "password")
        }
    }
}
