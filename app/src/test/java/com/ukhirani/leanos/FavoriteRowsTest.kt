package com.ukhirani.leanos

import com.ukhirani.leanos.drawer.favoriteRows
import org.junit.Assert.assertEquals
import org.junit.Test

class FavoriteRowsTest {
    private val apps = listOf("Phone", "Messages", "Camera", "Maps", "Music")

    @Test
    fun `one column is one app per row`() {
        assertEquals(apps.map { listOf(it) }, favoriteRows(apps, 1))
    }

    @Test
    fun `two columns fill left to right, the last row may be half full`() {
        assertEquals(
            listOf(listOf("Phone", "Messages"), listOf("Camera", "Maps"), listOf("Music")),
            favoriteRows(apps, 2),
        )
    }

    @Test
    fun `any other column count is treated as one or two`() {
        assertEquals(favoriteRows(apps, 2), favoriteRows(apps, 7))
        assertEquals(favoriteRows(apps, 1), favoriteRows(apps, 0))
    }
}
