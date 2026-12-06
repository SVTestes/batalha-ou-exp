package com.batalhaouexp.app.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** OCR no próprio aparelho (ML Kit, modelo embutido: grátis e sem internet). */
object Ocr {
    private val cliente by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    suspend fun linhas(imagem: Bitmap): List<LinhaLida> = suspendCancellableCoroutine { cont ->
        cliente.process(InputImage.fromBitmap(imagem, 0))
            .addOnSuccessListener { texto ->
                cont.resume(
                    texto.textBlocks.flatMap { it.lines }.map { l ->
                        val b = l.boundingBox
                        LinhaLida(l.text, b?.height() ?: 0, b?.left ?: 0, b?.top ?: 0, b?.right ?: 0, b?.bottom ?: 0)
                    }
                )
            }
            .addOnFailureListener { cont.resume(emptyList()) }
    }
}
