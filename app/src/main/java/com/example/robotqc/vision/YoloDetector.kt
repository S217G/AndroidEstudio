package com.example.robotqc.vision

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.task.vision.detector.Detection
import org.tensorflow.lite.task.vision.detector.ObjectDetector

class YoloDetector(private val context: Context) {
    private var detector: ObjectDetector? = null

    init {
        setupDetector()
    }

    private fun setupDetector() {
        val optionsBuilder = ObjectDetector.ObjectDetectorOptions.builder()
            .setScoreThreshold(0.5f)
            .setMaxResults(5)

        try {
            // Asumimos que el modelo se llamará "yolo_model.tflite" y estará en assets
            detector = ObjectDetector.createFromFileAndOptions(
                context,
                "yolo_model.tflite",
                optionsBuilder.build()
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun detect(bitmap: Bitmap): List<Detection> {
        val image = TensorImage.fromBitmap(bitmap)
        return detector?.detect(image) ?: emptyList()
    }

    fun close() {
        detector?.close()
        detector = null
    }
}
