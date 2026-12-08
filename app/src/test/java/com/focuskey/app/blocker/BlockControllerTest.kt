package com.focuskey.app.blocker

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockControllerTest {

    @After
    fun tearDown() {
        BlockController.reset()
    }

    @Test
    fun blocksDefaultAppsWhenActivated() {
        BlockController.activate()
        assertTrue(BlockController.shouldBlock("com.android.chrome"))
    }

    @Test
    fun doesNotBlockWhenInactive() {
        assertFalse(BlockController.shouldBlock("com.android.chrome"))
    }

    @Test
    fun doesNotBlockUnlistedApps() {
        BlockController.activate()
        assertFalse(BlockController.shouldBlock("com.example.notes"))
    }

    @Test
    fun deactivateStopsBlocking() {
        BlockController.activate()
        BlockController.deactivate()
        assertFalse(BlockController.shouldBlock("com.android.chrome"))
    }
}
