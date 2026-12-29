package com.feedpulse.android.picker

import android.app.Activity
import com.google.android.gms.tasks.Tasks
import com.google.android.play.core.integrity.IntegrityTokenRequest
import com.google.android.play.core.integrity.IntegrityTokenResponse
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayIntegrityAttestorCancellationTest {
    private class LatePlayIntegrityClient : IntegrityTokenClient {
        private var onSuccess: ((IntegrityTokenResponse) -> Unit)? = null
        private var onFailure: ((Exception) -> Unit)? = null

        override fun requestIntegrityToken(
            request: IntegrityTokenRequest,
            onSuccess: (IntegrityTokenResponse) -> Unit,
            onFailure: (Exception) -> Unit,
        ): () -> Unit {
            this.onSuccess = onSuccess
            this.onFailure = onFailure
            return {}
        }

        fun deliverSuccessLate() {
            onSuccess?.invoke(
                object : IntegrityTokenResponse() {
                    override fun token(): String = "late-token"

                    override fun showDialog(activity: Activity, type: Int) = Tasks.forResult(0)
                },
            )
        }

        fun deliverFailureLate(error: Exception = RuntimeException("late failure")) {
            onFailure?.invoke(error)
        }
    }

    @Test
    fun cancellation_ignoresLateSuccessAndFailureOnProductionAttestor() {
        val client = LatePlayIntegrityClient()
        val attestor = PlayIntegrityAttestor(client)
        runBlocking {
            val job = async(Dispatchers.Default) { attestor.attest("challenge") }
            delay(50)
            job.cancel()
            // キャンセル直後に Play API 相当の遅延コールバックを同期的に届ける（invokeOnCancellation とのレース）。
            client.deliverSuccessLate()
            client.deliverFailureLate()
            job.join()
            val outcome = runCatching { job.await() }
            assertTrue("キャンセル後は await が成功しない", outcome.isFailure)
            assertFalse(
                "遅延コールバックでトークンが返らない",
                outcome.getOrNull() == "late-token",
            )
        }
    }
}