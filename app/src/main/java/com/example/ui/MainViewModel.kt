package com.example.ui

import android.app.Application
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Content
import com.example.data.GeminiService
import com.example.data.Part
import com.example.data.TrekLog
import com.example.data.TrekLogRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

// --- Data Models ---

data class Hotspot(
    val id: String,
    val name: String,
    val description: String,
    val url: String
)

data class ChatMessage(
    val sender: String, // "Ustad" or "You"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class TriviaQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

class MainViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val database = AppDatabase.getDatabase(application)
    private val repository = TrekLogRepository(database.trekLogDao())
    private val geminiService = GeminiService()

    // Expose Trek Logs from Room
    val trekLogs: StateFlow<List<TrekLog>> = repository.allLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Hotspots of the Taj Mahal
    val hotspots = listOf(
        Hotspot(
            id = "gate",
            name = "The Great Gate (Darwaza-i rauza)",
            description = "The grand ornamental gateway of red sandstone and white marble inlay, separating the bazaar from the gardens.",
            url = "https://www.google.com/maps/@27.1738963,78.0420584,3a,75y,350.2h,95.5t/data=!3m6!1e1!3m4!1sAF1QipMTvC69UuCHq2S69r17f7lB6p76o91M0n3-3-bA!2e10!7i10000!8i5000"
        ),
        Hotspot(
            id = "gardens",
            name = "Charbagh Gardens",
            description = "A lush, 300-meter Persian-style garden path representing Islamic Paradise with flowing waterways and symmetry.",
            url = "https://www.google.com/maps/@27.1743603,78.0421063,3a,75y,355h,95t/data=!3m6!1e1!3m4!1sAF1QipP_u9Xo0wO2lZ1C2v8tYn_91uG7Wv2p3m1_gB!2e10!7i10000!8i5000"
        ),
        Hotspot(
            id = "pool",
            name = "The Reflecting Pool",
            description = "The iconic center platform pool framing the perfectly symmetrical reflection of the marble mausoleum.",
            url = "https://www.google.com/maps/@27.174548,78.0421223,3a,75y,355.2h,95.3t/data=!3m6!1e1!3m4!1sAF1QipN3v0H5Nf6m96eFw-4Z0w0uH977e2Z0r3W5C-bA!2e10!7i10000!8i5000"
        ),
        Hotspot(
            id = "mausoleum",
            name = "The Marble Mausoleum",
            description = "Directly before the iconic white marble tomb, featuring the majestic central dome and Quranic calligraphic reliefs.",
            url = "https://www.google.com/maps/@27.174983,78.042137,3a,75y,355.2h,105.8t/data=!3m6!1e1!3m4!1sAF1QipOnw80b8E4t5sD0QY-9Tz5_bO19Z2D_r09v_F_x!2e10!7i10000!8i5000"
        ),
        Hotspot(
            id = "mosque",
            name = "The West Mosque",
            description = "A spectacular Mughal mosque made of red sandstone, standing in deep contrast with the white marble tomb, facing Mecca.",
            url = "https://www.google.com/maps/@27.1751147,78.0412165,3a,75y,90h,94.2t/data=!3m6!1e1!3m4!1sAF1QipOh5mXNn0_gW8G6Lh7D0b_4P3C68U5C-bA!2e10!7i10000!8i5000"
        ),
        Hotspot(
            id = "hall",
            name = "The East Assembly Hall",
            description = "The guest pavilion (Mehmaan Khana) that stands to the east of the tomb, mirroring the mosque to retain symmetry.",
            url = "https://www.google.com/maps/@27.1751543,78.0430638,3a,75y,260.5h,94.2t/data=!3m6!1e1!3m4!1sAF1QipOfP_u9Xo0wO2lZ1C2v8tYn_91uG7Wv2p3m1_gB!2e10!7i10000!8i5000"
        ),
        Hotspot(
            id = "river",
            name = "The Yamuna River Terrace",
            description = "The terrace overlooking the majestic Yamuna River behind the tomb. Legendary site of the rumored Black Taj.",
            url = "https://www.google.com/maps/@27.175344,78.042112,3a,75y,170h,90t/data=!3m6!1e1!3m4!1sAF1QipPz5eF39G9D0U8p_3y3z0v8v7D_f7u7W8C_o!2e10!7i10000!8i5000"
        )
    )

    // Current Hotspot State
    private val _currentHotspot = MutableStateFlow(hotspots[0])
    val currentHotspot: StateFlow<Hotspot> = _currentHotspot.asStateFlow()

    // AI Tour Guide State
    private val _ustadNarrative = MutableStateFlow("Welcome! I am Ustad, your virtual Taj Mahal guide. Stand before the Great Gate (Darwaza-i rauza) and let us step back into the Mughal Golden Age.")
    val ustadNarrative: StateFlow<String> = _ustadNarrative.asStateFlow()

    private val _isGuideLoading = MutableStateFlow(false)
    val isGuideLoading: StateFlow<Boolean> = _isGuideLoading.asStateFlow()

    // Chat Conversation State (Maintained per session)
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(ChatMessage("Ustad", "Greetings, traveler! I am Ustad, your personal guide. Feel free to explore the Taj Mahal through the 360° street view, and ask me any question about its history, legends, or architecture!"))
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    // TextToSpeech State
    private var textToSpeech: TextToSpeech? = null
    private val _isTtsReady = MutableStateFlow(false)
    val isTtsReady: StateFlow<Boolean> = _isTtsReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    // Trivia Quiz State
    val triviaQuestions = listOf(
        TriviaQuestion(
            question = "Who commissioned the construction of the Taj Mahal in 1632?",
            options = listOf("Akbar the Great", "Shah Jahan", "Babur", "Aurangzeb"),
            correctIndex = 1,
            explanation = "Emperor Shah Jahan commissioned the Taj Mahal in memory of his favorite wife, Mumtaz Mahal."
        ),
        TriviaQuestion(
            question = "What material is primarily responsible for the shimmering white exterior of the Taj Mahal?",
            options = listOf("Sandstone", "Granite", "Makrana Marble", "Basalt"),
            correctIndex = 2,
            explanation = "The Taj Mahal is clad in high-quality white Makrana marble from Rajasthan, which glows beautifully depending on the light."
        ),
        TriviaQuestion(
            question = "How long did the entire construction of the Taj Mahal complex take?",
            options = listOf("5 years", "12 years", "22 years", "40 years"),
            correctIndex = 2,
            explanation = "Construction began around 1632 and was completed in its entirety around 1653, taking approximately 22 years."
        ),
        TriviaQuestion(
            question = "The Taj Mahal is famous for its perfect architectural...",
            options = listOf("Symmetry", "Asymmetry", "Spiral Form", "Brutalist Blocks"),
            correctIndex = 0,
            explanation = "The Taj Mahal is a masterpiece of bilateral symmetry. Only the cenotaph of Shah Jahan inside the tomb is asymmetrical, placed beside Mumtaz Mahal."
        ),
        TriviaQuestion(
            question = "What is the name of the river flowing directly behind the Taj Mahal?",
            options = listOf("Ganges", "Yamuna", "Indus", "Narmada"),
            correctIndex = 1,
            explanation = "The Yamuna River flows along the northern wall of the Taj Mahal, providing a scenic backdrop and essential geological support to the foundation."
        )
    )

    private val _currentQuizIndex = MutableStateFlow(0)
    val currentQuizIndex: StateFlow<Int> = _currentQuizIndex.asStateFlow()

    private val _selectedOption = MutableStateFlow<Int?>(null)
    val selectedOption: StateFlow<Int?> = _selectedOption.asStateFlow()

    private val _isQuizAnswered = MutableStateFlow(false)
    val isQuizAnswered: StateFlow<Boolean> = _isQuizAnswered.asStateFlow()

    private val _quizScore = MutableStateFlow(0)
    val quizScore: StateFlow<Int> = _quizScore.asStateFlow()

    private val _isQuizFinished = MutableStateFlow(false)
    val isQuizFinished: StateFlow<Boolean> = _isQuizFinished.asStateFlow()

    // Ambient Atmosphere Music selection
    private val _ambientTrack = MutableStateFlow("Silent")
    val ambientTrack: StateFlow<String> = _ambientTrack.asStateFlow()

    init {
        // Initialize TTS
        try {
            textToSpeech = TextToSpeech(application, this)
        } catch (e: Exception) {
            Log.e("MainViewModel", "Failed to initialize TTS", e)
        }
        
        // Trigger initial narrative for the default location
        triggerGuideWelcome(hotspots[0])
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e("MainViewModel", "Language not supported for TTS")
            } else {
                _isTtsReady.value = true
            }
        } else {
            Log.e("MainViewModel", "TTS initialization failed")
        }
    }

    fun selectHotspot(hotspot: Hotspot) {
        if (_currentHotspot.value.id == hotspot.id) return
        stopSpeaking()
        _currentHotspot.value = hotspot
        triggerGuideWelcome(hotspot)
    }

    private fun triggerGuideWelcome(hotspot: Hotspot) {
        viewModelScope.launch {
            _isGuideLoading.value = true
            val response = geminiService.getTourGuideNarrative(hotspot.name, null)
            _ustadNarrative.value = response
            _isGuideLoading.value = false
            
            // Add to session chat
            appendChatMessage("Ustad", response)
            
            // Auto-speak new landmark welcome!
            speakText(response)
        }
    }

    // Ask Ustad custom questions
    fun askUstad(query: String) {
        if (query.trim().isEmpty()) return
        appendChatMessage("You", query)
        stopSpeaking()

        viewModelScope.launch {
            _isGuideLoading.value = true
            
            // Convert ChatMessage list to Gemini Content history
            val conversationHistory = _chatMessages.value.takeLast(6).map { msg ->
                Content(parts = listOf(Part(text = "${msg.sender}: ${msg.text}")))
            }

            val response = geminiService.getTourGuideNarrative(_currentHotspot.value.name, query, conversationHistory)
            _ustadNarrative.value = response
            _isGuideLoading.value = false
            
            appendChatMessage("Ustad", response)
            speakText(response)
        }
    }

    private fun appendChatMessage(sender: String, text: String) {
        val currentList = _chatMessages.value.toMutableList()
        currentList.add(ChatMessage(sender, text))
        _chatMessages.value = currentList
    }

    fun speakText(text: String) {
        if (!_isTtsReady.value || textToSpeech == null) return
        stopSpeaking()
        _isSpeaking.value = true
        
        // Strip out brackets or parenthetical comments for cleaner audio
        val cleanText = text.replace(Regex("\\(.*?\\)"), "")
            .replace(Regex("\\[.*?\\]"), "")
            .trim()

        textToSpeech?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "UstadGuide")
    }

    fun stopSpeaking() {
        if (_isSpeaking.value) {
            textToSpeech?.stop()
            _isSpeaking.value = false
        }
    }

    // --- Journal CRUD ---

    fun saveJournalEntry(notes: String, rating: Float, feeling: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val log = TrekLog(
                locationId = _currentHotspot.value.id,
                locationName = _currentHotspot.value.name,
                notes = notes,
                rating = rating,
                feeling = feeling
            )
            repository.insert(log)
        }
    }

    fun deleteJournalEntry(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteById(id)
        }
    }

    fun clearAllJournalEntries() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAll()
        }
    }

    // --- Quiz Operations ---

    fun selectQuizOption(optionIndex: Int) {
        if (_isQuizAnswered.value) return
        _selectedOption.value = optionIndex
    }

    fun submitQuizAnswer() {
        val selected = _selectedOption.value ?: return
        val currentQ = triviaQuestions[_currentQuizIndex.value]
        
        _isQuizAnswered.value = true
        if (selected == currentQ.correctIndex) {
            _quizScore.value += 1
        }
    }

    fun nextQuizQuestion() {
        _selectedOption.value = null
        _isQuizAnswered.value = false
        
        if (_currentQuizIndex.value < triviaQuestions.size - 1) {
            _currentQuizIndex.value += 1
        } else {
            _isQuizFinished.value = true
        }
    }

    fun restartQuiz() {
        _currentQuizIndex.value = 0
        _selectedOption.value = null
        _isQuizAnswered.value = false
        _quizScore.value = 0
        _isQuizFinished.value = false
    }

    // --- Ambient audio control ---
    fun selectAmbientTrack(track: String) {
        _ambientTrack.value = track
    }

    override fun onCleared() {
        super.onCleared()
        textToSpeech?.shutdown()
    }
}
