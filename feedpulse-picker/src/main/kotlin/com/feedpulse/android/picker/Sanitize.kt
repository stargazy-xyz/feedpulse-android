package com.feedpulse.android.picker

/** サーバー側（web `context.ts` の `MAX_TARGET_*`）の上限。id / path / screen の超過はサーバーが target 全体を捨てるので SDK 側で切る。 */
internal object TargetLimits {
    const val SCREEN = 512
    const val ID = 128
    const val PATH = 512
    const val LABEL_MAX = 200 // PickerOptions.labelMaxChars の上限
}

internal object Sanitize {
    private val SCHEME = Regex("^([A-Za-z][A-Za-z0-9+.-]*):")

    /**
     * http / https 以外の scheme で始まる形（`Settings:Profile` など）か。サーバー（web の `sanitizeTargetScreen`）は
     * このような screen があると target 全体を捨てる。サーバーと同じく、制御文字を除いて trim した値で判定する。
     */
    fun hasForeignScheme(screen: String): Boolean {
        val cleaned = screen.filterNot { it < ' ' || it == '\u007f' }.trim()
        val scheme = SCHEME.find(cleaned)?.groupValues?.get(1)?.lowercase() ?: return false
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
        var s = sb.toString().trimEnd()
        if (s.length > max) {
            var end = max
            if (Character.isHighSurrogate(s[end - 1])) end--
            s = s.substring(0, end)
        }
        return s.ifEmpty { null }
    }
}
