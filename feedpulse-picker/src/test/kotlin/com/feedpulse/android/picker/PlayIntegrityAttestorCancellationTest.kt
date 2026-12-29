package com.feedpulse.android.picker

import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import org.junit.Assert.assertFalse
import org.junit.Test

/** [PlayIntegrityAttestor] と同じコルーチンキャンセル連携（`invokeOnCancellation` + `isActive`）の回帰。 */
class PlayIntegrityAttestorCancellationTest {
    private class DelayedCallbackAttestor : AppAttestor {
        private var onLateToken: ((String) -> Unit)? = null
        private val resumed = AtomicBoolean(false)

        fun wasResumed(): Boolean = resumed.get()

        override suspend fun attest(challenge: String): String = suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation {
                // Play Integrity の Task と同様、コールバック自体は残りうる。
            }
            onLateToken = { token ->
                if (cont.isActive) {
                    resumed.set(true)
                    cont.resume(token)
                }
            }
        }

        fun deliverLateToken() {
            onLateToken?.invoke("late-token")
        }
    }

    @Test
    fun cancellation_ignoresLateCallback() {
        val attestor = DelayedCallbackAttestor()
        runBlocking {
            val job = async(Dispatchers.Default) {
                try {
                    attestor.attest("challenge")
                } catch (_: CancellationException) {
                    null
                }
            }
            delay(50)
            job.cancel()
            runCatching { job.await() }
            attestor.deliverLateToken()
            delay(50)
        }
        assertFalse("キャンセル後の遅延コールバックで resume しない", attestor.wasResumed())
    }
}