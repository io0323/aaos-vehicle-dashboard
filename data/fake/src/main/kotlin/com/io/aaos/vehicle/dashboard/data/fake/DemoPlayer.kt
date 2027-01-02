package com.io.aaos.vehicle.dashboard.data.fake

import com.io.aaos.vehicle.dashboard.domain.model.DemoScene
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction
import com.io.aaos.vehicle.dashboard.domain.repository.DemoController
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update

/**
 * シナリオの位置を時計から求める。
 *
 * 場面の選択と一時停止は、画面側の制御に不具合があっても走行中に効かないよう、ここでも制限を確かめる。
 */
internal class DemoPlayer(private val timeSource: TimeSource) : DemoController {
    private val playback = MutableStateFlow(playingFrom(DemoScene.Launch.start))

    val currentFrame: DemoFrame
        get() = playback.value.frame()

    @OptIn(ExperimentalCoroutinesApi::class)
    val frames: Flow<DemoFrame> =
        playback
            .transformLatest { playback ->
                emit(playback.frame())
                while (playback is Playback.Playing) {
                    delay(UPDATE_INTERVAL)
                    emit(playback.frame())
                }
            }.distinctUntilChanged()

    override val isPaused: Flow<Boolean> = playback.map { it is Playback.Paused }.distinctUntilChanged()

    /** 停止中に選んでも再生を始める。制限中の場面で止まると、再開の操作ができなくなるため。 */
    override fun select(scene: DemoScene) = updateWhenUnrestricted { playingFrom(scene.start) }

    override fun pause() = updateWhenUnrestricted { Playback.Paused(it.position()) }

    override fun resume() = updateWhenUnrestricted { if (it is Playback.Paused) playingFrom(it.at) else it }

    private fun updateWhenUnrestricted(change: (Playback) -> Playback) =
        playback.update { if (it.frame().restriction == DrivingRestriction.Unrestricted) change(it) else it }

    private fun playingFrom(position: Duration): Playback = Playback.Playing(position, timeSource.markNow())

    private fun Playback.frame() = DemoScenario.frameAt(position())

    private sealed interface Playback {
        fun position(): Duration

        class Playing(private val from: Duration, private val startedAt: TimeMark) : Playback {
            override fun position() = from + startedAt.elapsedNow()
        }

        class Paused(val at: Duration) : Playback {
            override fun position() = at
        }
    }

    private companion object {
        // 実車の車速の購読と同じ5Hz
        val UPDATE_INTERVAL = 200.milliseconds
    }
}
