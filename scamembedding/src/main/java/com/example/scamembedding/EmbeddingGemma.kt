package com.example.scamembedding

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import com.example.scamembedding.MinimalTokenizer

import java.io.File
import java.io.FileOutputStream
class EmbeddingGemma(context: Context) {

    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val session: OrtSession
    private val tokenizer: MinimalTokenizer

    init {
        // 1) Copy ONNX + external data to internal storage
        val modelFile = copyAssetToFile(context, "model_q4.onnx")
        copyAssetToFile(context, "model_q4.onnx_data")   // must be in same dir

        // 2) Create session FROM PATH (so ORT can find model_q4.onnx_data)
        val opts = OrtSession.SessionOptions()
        session = env.createSession(modelFile.absolutePath, opts)

        // 3) Tokenizer as before
        tokenizer = MinimalTokenizer.fromAssets(context)
    }

    private fun copyAssetToFile(context: Context, assetName: String): File {
        val outFile = File(context.filesDir, assetName)
        if (!outFile.exists()) {
            context.assets.open(assetName).use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
        }
        return outFile
    }

    fun embed(texts: List<String>): Array<FloatArray> {
        val encoding = tokenizer.encodeBatch(texts)

        val ids = OnnxTensor.createTensor(env, encoding.inputIds)
        val mask = OnnxTensor.createTensor(env, encoding.attentionMask)

        val inputs = mapOf(
            "input_ids" to ids,
            "attention_mask" to mask
        )

        try {
            val result = session.run(inputs)
            @Suppress("UNCHECKED_CAST")
            return result[1].value as Array<FloatArray>
        } finally {
            ids.close()
            mask.close()
        }
    }
}