package com.feedpulse.android.picker

import android.content.Context
import androidx.annotation.VisibleForTesting
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.play.core.integrity.IntegrityManagerFactory
import com.google.android.play.core.integrity.IntegrityTokenRequest
import com.google.android.play.core.integrity.IntegrityTokenResponse
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * アプリ証明の取得を抽象化する。既定は [PlayIntegrityAttestor]。
 * 単体テストや独自の証明方式では差し替える。
 */
fun interface AppAttestor {
    /** サーバー発行の [challenge] を nonce にして、証明トークン（Play Integrity のトークン）を返す。失敗は [FeedpulseException]。 */
    suspend fun attest(challenge: String): String
}

/**
 * Play Integrity の非同期要求。成功／失敗リスナーは Play API の Task と同様、キャンセル後も届きうる。
 * 返り値はキャンセル時に呼ぶ後始末（可能な範囲でリスナー無効化など）。
 */
internal fun interface IntegrityTokenClient {
    fun requestIntegrityToken(
        request: IntegrityTokenRequest,
        onSuccess: (IntegrityTokenResponse) -> Unit,
        onFailure: (Exception) -> Unit,
    ): () -> Unit
}

/**
 * Play Integrity API（classic request）でトークンを取る。nonce にサーバーの challenge をそのまま使う
 * （サーバーは復号した判定の nonce == challenge を照合するため、standard request は使わない）。
 *
 * @param cloudProjectNumber 任意。指定すると Play Integrity の GCP プロジェクトに紐づける。
 */
class PlayIntegrityAttestor private constructor(
    private val tokenClient: IntegrityTokenClient,
    private val cloudProjectNumber: Long?,
) : AppAttestor {
    constructor(
        context: Context,
        cloudProjectNumber: Long? = null,
    ) : this(
        tokenClient = playIntegrityClient(context.applicationContext),
        cloudProjectNumber = cloudProjectNumber,
    )

    @VisibleForTesting
    internal constructor(tokenClient: IntegrityTokenClient) : this(tokenClient, null)

    override suspend fun attest(challenge: String): String = suspendCancellableCoroutine { cont ->
        var cancelRequest: (() -> Unit)? = null
        cont.invokeOnCancellation { cancelRequest?.invoke() }
        try {
            val builder = IntegrityTokenRequest.builder().setNonce(challenge)
            if (cloudProjectNumber != null) builder.setCloudProjectNumber(cloudProjectNumber)
            cancelRequest = tokenClient.requestIntegrityToken(
                builder.build(),
                onSuccess = { response ->
                    if (cont.isActive) cont.resume(response.token())
                },
                onFailure = { error ->
                    if (cont.isActive) {
                        cont.resumeWithException(
                            FeedpulseException(
                                FeedpulseErrorCode.ATTESTATION_UNAVAILABLE,
                                "Play Integrity のトークンを取得できない: ${error.message}",
                                cause = error,
                            ),
                        )
                    }
                },
            )
        } catch (e: Exception) {
            if (cont.isActive) {
                cont.resumeWithException(
                    FeedpulseException(FeedpulseErrorCode.ATTESTATION_UNAVAILABLE, e.message, cause = e),
                )
            }
        }
    }

    internal companion object {
        fun playIntegrityClient(appContext: Context): IntegrityTokenClient =
            IntegrityTokenClient { request, onSuccess, onFailure ->
                IntegrityManagerFactory.create(appContext)
                    .requestIntegrityToken(request)
                    .addOnSuccessListener(OnSuccessListener { response -> onSuccess(response) })
                    .addOnFailureListener(OnFailureListener { error -> onFailure(error) })
                // Play Integrity の Task にリスナー解除 API は無い。
                return@IntegrityTokenClient {}
            }
    }
}