package com.feedpulse.android.picker

/** サーバー側（web `context.ts` の `MAX_TARGET_*` / `MAX_RAW_URL`）の上限。id / path / screen の超過はサーバーが target 全体を捨てる。SDK は path / screen を切り、id は省く。 */
internal object TargetLimits {
    const val SCREEN = 512
    const val ID = 128
    const val PATH = 512
    const val URL_SCREEN = 2048 // URL 形の screen。サーバーがマスク後に SCREEN へ切る
    const val LABEL_MAX = 200 // PickerOptions.labelMaxChars の上限
}

internal object Sanitize {
    private val SCHEME = Regex("^([A-Za-z][A-Za-z0-9+.-]*):")
    private val URL_SHAPE = Regex("^(/|[Hh][Tt][Tt][Pp][Ss]?://)")

    /** サーバーと同じく、制御文字を除いてから trim する（JS の trim に合わせて U+FEFF も空白扱い）。 */
    fun clean(raw: String): String =
        raw.filterNot { it < ' ' || it == '\u007f' }.trim { it.isWhitespace() || it == '\uFEFF' }

    /**
     * 送る screen の値。省く場合は null。
     * URL 形（`http://`・`https://`・`/` 始まり）は、サーバーがセグメント数の一致でマスクしてから切るので、
     * SDK では切らずにそのまま送り、上限を超えるときは省く。それ以外は [clean] して切る。
     */
    fun screen(raw: String): String? {
        val cleaned = clean(raw)
        if (URL_SHAPE.containsMatchIn(cleaned)) return raw.takeIf { cleaned.length <= TargetLimits.URL_SCREEN }
        if (hasForeignScheme(cleaned)) return null
        return truncate(cleaned, TargetLimits.SCREEN)
    }

    /**
     * ピッカーが取得する screen。URL 形は [screen] と同じ理由で切らずに返し（上限超過は送信時に省く）、
     * それ以外は [text] で整えて切る。
     */
    fun capturedScreen(raw: String?): String? =
        if (raw != null && URL_SHAPE.containsMatchIn(clean(raw))) raw else text(raw, TargetLimits.SCREEN)

    /**
     * http / https 以外の scheme で始まる形（`Settings:Profile` など）か。サーバー（web の `sanitizeTargetScreen`）は
     * このような screen があると target 全体を捨てる。サーバーと同じく、制御文字を除いて trim した値で判定する。
     */
    fun hasForeignScheme(screen: String): Boolean {
        val scheme = SCHEME.find(clean(screen))?.groupValues?.get(1)?.lowercase() ?: return false
        return scheme != "http" && scheme != "https"
    }

    /** 制御文字を空白にし、連続空白を畳み、trim して先頭 [max] 文字（サロゲートペアを割らない）に切る。空なら null。 */
    fun text(raw: CharSequence?, max: Int): String? {
        if (raw == null || max <= 0) return null
        val sb = StringBuilder()
        var lastSpace = true
        for (c in raw) {
            val blank = c.isISOControl() || c.isWhitespace()
            if (blank) {
                if (!lastSpace) sb.append(' ')
                lastSpace = true
            } else {
                sb.append(c); lastSpace = false
            }
        }
        return truncate(sb.toString().trimEnd(), max).ifEmpty { null }
    }

    /** 明示 ID。上限を超えるときは null（切り詰めると別の要素の ID と衝突しうる）。 */
    fun id(cleaned: String?): String? = cleaned?.takeIf { it.length <= TargetLimits.ID }

    /** 先頭 [max] 文字（サロゲートペアを割らない）に切る。[max] 以下ならそのまま返す。 */
    fun truncate(s: String, max: Int): String {
        if (s.length <= max) return s
        var end = max
        if (end > 0 && Character.isHighSurrogate(s[end - 1])) end--
        return s.substring(0, end)
    }
}
