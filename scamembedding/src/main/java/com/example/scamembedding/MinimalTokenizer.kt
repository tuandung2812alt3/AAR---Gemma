//package com.example.scamembedding
//
//
//import android.content.Context
//import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer
//import ai.djl.huggingface.tokenizers.Encoding
//
//import java.io.File
//import java.io.FileOutputStream
//data class BatchEncoding(
//    val inputIds: Array<LongArray>,
//    val attentionMask: Array<LongArray>
//)
//
//class MinimalTokenizer private constructor(
//    private val tokenizer: HuggingFaceTokenizer
//) {
//
//    companion object {
//        fun fromAssets(context: Context): MinimalTokenizer {
//            // copy tokenizer.json từ assets ra internal storage
//            val tokFile = copyAssetToFile(context, "tokenizer.json")
//            val tok = HuggingFaceTokenizer.newInstance(tokFile.absolutePath)
//            return MinimalTokenizer(tok)
//        }
//
//        private fun copyAssetToFile(context: Context, assetName: String): File {
//            val outFile = File(context.filesDir, assetName)
//            if (!outFile.exists()) {
//                context.assets.open(assetName).use { input ->
//                    FileOutputStream(outFile).use { output ->
//                        input.copyTo(output)
//                    }
//                }
//            }
//            return outFile
//        }
//    }
//
//    fun encodeBatch(texts: List<String>): BatchEncoding {
//        val encodings: Array<Encoding> =
//            tokenizer.batchEncode(texts.toTypedArray())
//
//        val maxLen = encodings.maxOf { it.ids.size }
//        val batchSize = encodings.size
//
//        val inputIds = Array(batchSize) { LongArray(maxLen) { 0L } }
//        val attentionMask = Array(batchSize) { LongArray(maxLen) { 0L } }
//
//        for ((i, enc) in encodings.withIndex()) {
//            val ids = enc.ids
//            for (j in ids.indices) {
//                inputIds[i][j] = ids[j].toLong()
//                attentionMask[i][j] = 1L
//            }
//        }
//
//        return BatchEncoding(inputIds, attentionMask)
//    }
//}

package com.example.scamembedding

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileOutputStream

data class BatchEncoding(
    val inputIds: Array<LongArray>,
    val attentionMask: Array<LongArray>
)

class MinimalTokenizer(
    private val vocab: Map<String, Int>,
    private val padId: Int = 0,   // from config.json
    private val eosId: Int = 1,   // from config.json
    private val bosId: Int = 2,   // from config.json
    private val unkId: Int = 3    // from tokenizer_config.json
) {

    companion object {
        fun fromAssets(context: Context): MinimalTokenizer {
            // Read our simple { "token": id } vocab file
            val json = context.assets.open("vocab_simple.json")
                .bufferedReader()
                .use { it.readText() }

            val type = object : TypeToken<Map<String, Int>>() {}.type
            val vocab: Map<String, Int> = Gson().fromJson(json, type)

            return MinimalTokenizer(vocab)
        }
    }

    /**
     * Encode a batch of texts with padding.
     */
    fun encodeBatch(texts: List<String>): BatchEncoding {
        val encoded: List<List<Long>> = texts.map { encodeSingle(it) }

        val maxLen = encoded.maxOf { it.size }
        val batchSize = encoded.size

        val inputIds = Array(batchSize) { LongArray(maxLen) { padId.toLong() } }
        val attentionMask = Array(batchSize) { LongArray(maxLen) { 0L } }

        for ((i, seq) in encoded.withIndex()) {
            for (j in seq.indices) {
                inputIds[i][j] = seq[j]
                attentionMask[i][j] = 1L
            }
        }

        return BatchEncoding(inputIds, attentionMask)
    }

    /**
     * Very simple tokenizer:
     * - Adds <bos> at start, <eos> at end
     * - Splits on whitespace
     * - Tries "▁word" (SentencePiece style), then raw "word"
     * - Falls back to <unk> if not found
     */
    private fun encodeSingle(text: String): List<Long> {
        val ids = mutableListOf<Long>()

        // BOS
        ids += bosId.toLong()

        val words = text.trim().split(Regex("\\s+"))
        for (w0 in words) {
            if (w0.isEmpty()) continue
            val word = w0

            val spToken = "▁$word"
            val id = when {
                vocab.containsKey(spToken) -> vocab[spToken]!!
                vocab.containsKey(word) -> vocab[word]!!
                else -> unkId
            }
            ids += id.toLong()
        }

        // EOS
        ids += eosId.toLong()

        return ids
    }
}

