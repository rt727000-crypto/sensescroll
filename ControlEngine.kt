package com.example.sensescroll

enum class ControlMode(val title: String) {
    EYE("Глаза"),
    HAND("Рука"),
    HYBRID("Вместе"),
    PAUSE("Пауза")
}

object ControlEngine {
    @Volatile var mode: ControlMode = ControlMode.EYE
    @Volatile var autoDownOnNeutralEye: Boolean = true
    @Volatile var blinkDebounceMs: Long = 260L
    @Volatile var scrollStepPx: Float = 520f
    @Volatile var lastEventText: String = "Ожидание команды"

    private var lastScrollAt = 0L
    private var voiceOverrideUntil = 0L

    fun onEyeZone(zone: String) {
        if (mode != ControlMode.EYE && mode != ControlMode.HYBRID) return
        val now = System.currentTimeMillis()
        if (now < voiceOverrideUntil || now - lastScrollAt < blinkDebounceMs) return

        when (zone) {
            "down" -> {
                lastEventText = "Глаза: вниз"
                doScrollDown()
            }
            "up" -> {
                lastEventText = "Глаза: вверх"
                doScrollUp()
            }
            "neutral" -> if (autoDownOnNeutralEye && now - lastScrollAt > 950L) {
                lastEventText = "Глаза: плавно вниз"
                doScrollDown(step = scrollStepPx * 0.45f)
            }
        }
    }

    fun onHandGesture(gesture: String) {
        if (mode != ControlMode.HAND && mode != ControlMode.HYBRID) return
        val now = System.currentTimeMillis()
        if (gesture == "palm_pause") {
            mode = ControlMode.PAUSE
            lastEventText = "Рука: пауза (ладонь)"
            return
        }
        if (now - lastScrollAt < blinkDebounceMs) return
        if (gesture == "down") {
            lastEventText = "Рука: вниз"
            doScrollDown()
        } else if (gesture == "up") {
            lastEventText = "Рука: вверх"
            doScrollUp()
        }
    }

    fun onVoiceCommand(raw: String): VoiceIntent {
        val intent = VoiceCommandParser.parse(raw)
        if (intent == VoiceIntent.UNKNOWN) {
            lastEventText = "Не понял: $raw"
            return intent
        }

        val now = System.currentTimeMillis()
        voiceOverrideUntil = now + 2600L

        when (intent) {
            VoiceIntent.TO_BOTTOM -> {
                lastEventText = "Голос: в конец"
                ScrollAccessibilityService.instance?.scrollToBottom()
            }
            VoiceIntent.TO_TOP -> {
                lastEventText = "Голос: в начало"
                ScrollAccessibilityService.instance?.scrollToTop()
            }
            VoiceIntent.UP -> {
                lastEventText = "Голос: вверх"
                doScrollUp()
            }
            VoiceIntent.DOWN -> {
                lastEventText = "Голос: вниз"
                doScrollDown()
            }
            VoiceIntent.MODE_EYE -> {
                mode = ControlMode.EYE
                lastEventText = "Голос: режим Глаза"
            }
            VoiceIntent.MODE_HAND -> {
                mode = ControlMode.HAND
                lastEventText = "Голос: режим Рука"
            }
            VoiceIntent.MODE_HYBRID -> {
                mode = ControlMode.HYBRID
                lastEventText = "Голос: режим Вместе"
            }
            VoiceIntent.MODE_PAUSE -> {
                mode = ControlMode.PAUSE
                lastEventText = "Голос: пауза"
            }
            VoiceIntent.UNKNOWN -> Unit
        }
        return intent
    }

    private fun doScrollDown(step: Float = scrollStepPx) {
        lastScrollAt = System.currentTimeMillis()
        ScrollAccessibilityService.instance?.swipeDown(step)
    }

    private fun doScrollUp(step: Float = scrollStepPx) {
        lastScrollAt = System.currentTimeMillis()
        ScrollAccessibilityService.instance?.swipeUp(step)
    }
}
