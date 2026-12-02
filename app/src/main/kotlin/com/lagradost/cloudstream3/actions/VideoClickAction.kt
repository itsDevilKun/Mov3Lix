package com.lagradost.cloudstream3.actions

import android.content.Context
import com.lagradost.cloudstream3.Prerelease
import com.lagradost.cloudstream3.utils.Coroutines.atomicListOf

abstract class VideoClickAction {
    abstract val name: String
    open var sourcePlugin: String? = null
    open val isPlayer: Boolean = false

    open suspend fun runAction(
        context: Context?,
        video: Any?,
        result: Any?,
        index: Int?
    ) {
    }
}

object VideoClickActionHolder {
    @OptIn(Prerelease::class)
    val allVideoClickActions = atomicListOf<VideoClickAction>()
}
