package com.example.data

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// --- Moshi Request/Response Classes ---

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    @Json(name = "generationConfig") val generationConfig: GenerationConfig? = null,
    @Json(name = "systemInstruction") val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val temperature: Float? = null,
    val topP: Float? = null,
    val topK: Int? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null
)

// --- Retrofit Interface ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

// --- Retrofit Client ---

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    val service: GeminiApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }
}

class GeminiService {
    suspend fun getTourGuideNarrative(locationName: String, contextQuery: String?, pastConversation: List<Content> = emptyList()): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return "Ustad: (Offline Mode) Welcome to the beautiful $locationName. The Taj Mahal is a breathtaking testament to love, commissioned in 1632 by the Mughal emperor Shah Jahan to house the tomb of his favorite wife, Mumtaz Mahal. (Note: Please configure your Gemini API Key in the Secrets panel in the AI Studio UI to unlock Ustad's full interactive storytelling capabilities!)"
        }

        val systemPrompt = """
            You are "Ustad", an expert interactive historical tour guide at the Taj Mahal. 
            You speak with passion, historical precision, warmth, and romantic storytelling flare.
            You are guiding the user through a 360° virtual trek of the monument.
            The user is currently at: $locationName.
            Always maintain your persona as Ustad. Give engaging, sensory descriptions (the gleaming white marble, the sunset sandstone, the scent of gardens). Keep responses structured but conversational (under 120 words) so they are easy to read and listen to. Do not start with generic "As Ustad" introductions; just speak in character immediately.
        """.trimIndent()

        val prompt = if (contextQuery != null) {
            "The user asks: $contextQuery"
        } else {
            "I have just arrived at $locationName. Introduce this hotspot, describe its visual features, and tell me a fascinating historical fact about it."
        }

        // Combine history if any
        val contentsList = mutableListOf<Content>()
        contentsList.addAll(pastConversation)
        contentsList.add(Content(parts = listOf(Part(text = prompt))))

        val request = GenerateContentRequest(
            contents = contentsList,
            generationConfig = GenerationConfig(temperature = 0.7f),
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        return try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "Ustad: I am mesmerized by this view! Let me gather my thoughts."
        } catch (e: Exception) {
            "Ustad: The beauty of this monument has left me speechless! Let's take a look around while I reconnect. (Error: ${e.message})"
        }
    }
}
