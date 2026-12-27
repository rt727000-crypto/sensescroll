package com.example.sensescroll

import android.content.Context
import android.os.SystemClock
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult

class VisionController(context: Context) {

    private var faceLandmarker: FaceLandmarker? = null
    private var handLandmarker: HandLandmarker? = null

    init {
        runCatching {
            faceLandmarker = FaceLandmarker.createFromOptions(
                context,
                FaceLandmarker.FaceLandmarkerOptions.builder()
                    .setBaseOptions(BaseOptions.builder().setModelAssetPath("face_landmarker.task").build())
                    .setRunningMode(RunningMode.LIVE_STREAM)
                    .setResultListener { result: FaceLandmarkerResult, _: MPImage ->
                        val face = result.faceLandmarks().firstOrNull() ?: return@setResultListener
                        val upperLid = face[159].y()
                        val lowerLid = face[145].y()
                        val centerY = (upperLid + lowerLid) / 2f
                        val noseY = face[1].y()
                        val delta = centerY - noseY
                        val zone = when {
                            delta < -0.145f -> "up"
                            delta > -0.105f -> "down"
                            else -> "neutral"
                        }
                        ControlEngine.onEyeZone(zone)
                    }
                    .build()
            )
        }

        runCatching {
            handLandmarker = HandLandmarker.createFromOptions(
                context,
                HandLandmarker.HandLandmarkerOptions.builder()
                    .setBaseOptions(BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build())
                    .setRunningMode(RunningMode.LIVE_STREAM)
                    .setNumHands(1)
                    .setResultListener { result: HandLandmarkerResult, _: MPImage ->
                        val hand = result.landmarks().firstOrNull() ?: return@setResultListener
                        val wrist = hand[0]
                        val indexTip = hand[8]
                        val middleTip = hand[12]
                        val ringTip = hand[16]
                        val pinkyTip = hand[20]

                        val openPalm = indexTip.y() < hand[6].y() &&
                            middleTip.y() < hand[10].y() &&
                            ringTip.y() < hand[14].y() &&
                            pinkyTip.y() < hand[18].y()

                        if (openPalm) {
                            ControlEngine.onHandGesture("palm_pause")
                        } else {
                            val dy = indexTip.y() - wrist.y()
                            when {
                                dy > 0.18f -> ControlEngine.onHandGesture("down")
                                dy < -0.22f -> ControlEngine.onHandGesture("up")
                            }
                        }
                    }
                    .build()
            )
        }
    }

    fun processFrame(image: MPImage) {
        val ts = SystemClock.uptimeMillis()
        when (ControlEngine.mode) {
            ControlMode.EYE -> faceLandmarker?.detectAsync(image, ts)
            ControlMode.HAND -> handLandmarker?.detectAsync(image, ts)
            ControlMode.HYBRID -> {
                faceLandmarker?.detectAsync(image, ts)
                handLandmarker?.detectAsync(image, ts)
            }
            ControlMode.PAUSE -> Unit
        }
    }
}
