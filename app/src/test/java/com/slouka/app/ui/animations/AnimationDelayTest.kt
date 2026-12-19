package com.slouka.app.ui.animations

import androidx.compose.ui.MotionDurationScale
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimationDelayTest {
    @Test
    fun disabledMotionContinuesWithoutSuspending() = runBlocking {
        val job = launch(motionScale(0f), start = CoroutineStart.UNDISPATCHED) {
            animationDelay(1.minutes)
        }
        assertTrue(job.isCompleted)
    }

    @Test
    fun enabledMotionKeepsThePauseCancellable() = runBlocking {
        val job = launch(motionScale(1f), start = CoroutineStart.UNDISPATCHED) {
            animationDelay(1.minutes)
        }
        assertFalse(job.isCompleted)
        job.cancelAndJoin()
    }

    private fun motionScale(scale: Float) = object : MotionDurationScale {
        override val scaleFactor = scale
    }
}
