package com.example.sensescroll

enum class VoiceIntent {
    TO_BOTTOM,
    TO_TOP,
    DOWN,
    UP,
    MODE_EYE,
    MODE_HAND,
    MODE_HYBRID,
    MODE_PAUSE,
    UNKNOWN
}

object VoiceCommandParser {

    private val toBottomKeywords = listOf(
        "в самый низ", "самый низ", "в конец", "конец", "до конца",
        "до упора вниз", "промотай до конца", "последний", "последняя",
        "в подвал", "в хвост"
    )

    private val toTopKeywords = listOf(
        "в самый верх", "самый верх", "в начало", "начало", "до начала",
        "сначала", "с начала", "до упора вверх", "первый", "первая",
        "домой", "на старт", "в шапку"
    )

    private val pauseKeywords = listOf(
        "пауз", "стоп", "замри", "останов", "хватит",
        "подожд", "тихо", "не листай", "выкл"
    )

    private val hybridKeywords = listOf(
        "вместе", "оба", "обе", "гибрид", "комбо",
        "одновременно", "глаза и рука", "всё вместе", "все вместе"
    )

    private val eyeKeywords = listOf(
        "глаз", "взгляд", "оком", "очи"
    )

    private val handKeywords = listOf(
        "рук", "жест", "ладон", "пальц", "палец"
    )

    private val upKeywords = listOf(
        "вверх", "наверх", "на верх", "верх", "выше",
        "подним", "прокрути вверх", "крути вверх", "свайп вверх",
        "назад", "обратно", "предыдущ", "верхн"
    )

    private val downKeywords = listOf(
        "вниз", "на низ", "низ", "ниже", "дальше",
        "листай", "прокрут", "крути", "свайп вниз", "опуст",
        "подкрут", "вперёд", "вперед", "следующ", "нижн"
    )

    fun parse(raw: String): VoiceIntent {
        val text = raw
            .lowercase()
            .replace('ё', 'е')
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (text.isEmpty()) return VoiceIntent.UNKNOWN

        return when {
            toBottomKeywords.any { it in text } -> VoiceIntent.TO_BOTTOM
            toTopKeywords.any { it in text } -> VoiceIntent.TO_TOP
            pauseKeywords.any { it in text } -> VoiceIntent.MODE_PAUSE
            hybridKeywords.any { it in text } -> VoiceIntent.MODE_HYBRID
            eyeKeywords.any { it in text } -> VoiceIntent.MODE_EYE
            handKeywords.any { it in text } -> VoiceIntent.MODE_HAND
            upKeywords.any { it in text } -> VoiceIntent.UP
            downKeywords.any { it in text } -> VoiceIntent.DOWN
            else -> VoiceIntent.UNKNOWN
        }
    }
}
