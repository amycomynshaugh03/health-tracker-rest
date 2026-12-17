package ie.setu.controllers

import ie.setu.domain.repository.UserDAO
import io.javalin.http.Context
import io.javalin.http.ForbiddenResponse
import io.javalin.http.HttpStatus
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class UserControllerMockTest {

    @Test
    fun `getting my own user when it no longer exists returns 404`() {
        val userDao = mockk<UserDAO>()
        val context = mockk<Context>(relaxed = true)
        val controller = UserController(userDao)

        every { context.pathParam("user-id") } returns "42"
        every { context.attribute<Int>("userId") } returns 42
        every { userDao.findById(42) } returns null

        controller.getUserByUserId(context)

        verify { userDao.findById(42) }
        verify { context.status(HttpStatus.NOT_FOUND) }
    }

    @Test
    fun `getting another user is refused before the database is checked`() {
        val userDao = mockk<UserDAO>()
        val context = mockk<Context>(relaxed = true)
        val controller = UserController(userDao)

        every { context.pathParam("user-id") } returns "42"
        every { context.attribute<Int>("userId") } returns 7

        assertThrows<ForbiddenResponse> {
            controller.getUserByUserId(context)
        }

        verify(exactly = 0) { userDao.findById(any()) }
    }
}
