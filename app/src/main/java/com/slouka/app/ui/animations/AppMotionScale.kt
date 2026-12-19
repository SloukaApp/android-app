package com.slouka.app.ui.animations

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

internal class AppMotionScale(
    private val resolver: ContentResolver,
    enabled: Boolean
) : ContentObserver(Handler(Looper.getMainLooper())), DefaultLifecycleObserver, MotionDurationScale {
    var enabled by mutableStateOf(enabled)
    private var systemScale by mutableFloatStateOf(this.readScale())

    override val scaleFactor: Float
        get() = if (this.enabled) this.systemScale else 0f

    override fun onStart(owner: LifecycleOwner) {
        this.resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, this)
        this.systemScale = this.readScale()
    }

    override fun onStop(owner: LifecycleOwner) {
        this.resolver.unregisterContentObserver(this)
    }

    override fun onChange(selfChange: Boolean) {
        this.systemScale = this.readScale()
    }

    private fun readScale(): Float = Settings.Global.getFloat(this.resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
}
