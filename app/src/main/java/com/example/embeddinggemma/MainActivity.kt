package com.example.embeddinggemma  // or whatever your app package is


import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import com.example.scamembedding.EmbeddingGemma

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // You can comment out setContentView if you don't care about UI for now
        // setContentView(R.layout.activity_main)

        // Run embedding in a background thread (ONNX can be heavy)
        Thread {
            try {
                val gemma = EmbeddingGemma(this)

                val texts = listOf(
                    "Which planet is known as the Red Planet?",
                    "Mars, known for its reddish appearance, is often referred to as the Red Planet."
                )

                val embeddings = gemma.embed(texts)

                // Basic sanity info
                Log.d("GemmaTest", "Batch size = ${embeddings.size}")
                if (embeddings.isNotEmpty()) {
                    Log.d("GemmaTest", "Embedding dimension = ${embeddings[0].size}")
                    // Print first few numbers of first embedding
                    val firstFew = embeddings[0].take(5).joinToString()
                    Log.d("GemmaTest", "First embedding [0..4] = $firstFew")
                }
            } catch (e: Exception) {
                Log.e("GemmaTest", "Error running Gemma embed", e)
            }
        }.start()
    }
}
