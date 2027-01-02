package com.io.aaos.vehicle.dashboard.domain.repository

import com.io.aaos.vehicle.dashboard.domain.model.DemoScene
import kotlinx.coroutines.flow.Flow

/** デモの操作。`demo` だけが実装を渡し、実装がなければデモではない。制限中の操作は受け付けない。 */
interface DemoController {
    val isPaused: Flow<Boolean>

    fun select(scene: DemoScene)

    fun pause()

    fun resume()
}
