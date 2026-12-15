package com.astra.assistant

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : AppCompatActivity(), Speech.Listener {

    private lateinit var speech: Speech
    private lateinit var brain: Brain
    private lateinit var camera: AstraCamera
    private lateinit var memory: Memory
    private lateinit var astraView: AstraView
    private lateinit var status: TextView

    private var photoUri: Uri? = null

    private val takePicture = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok && photoUri != null) {
            status.text = "Читаю страницу..."
            camera.recognizeText(photoUri!!) { text ->
                if (text.isBlank()) {
                    runOnUiThread {
                        status.text = "Не разобрала страницу, сфоткай ближе и чётче"
                        speech.speak("Не разобрала страницу. Сфоткай ближе и чётче!")
                    }
                } else {
                    val shorter = text.take(1500)
                    lifecycleScope.launch {
                        val answer = brain.think(
                            "Объясни простыми словами из этого текста учебника " +
                            "и помоги разобраться, не давая готовых ответов: $shorter"
                        )
                        show(answer)
                    }
                }
            }
        }
    }

    private val askMic = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) speech.resumeListening()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        memory = Memory(this)
        brain = Brain(memory)
        camera = AstraCamera(this)
        speech = Speech(this)
        speech.listener = this
        astraView = AstraView(this)

        val root = FrameLayout(this)
        setContentView(root)
        root.addView(astraView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        status = TextView(this).apply {
            textSize = 18f
            setTextColor(0xFFF2F2FA.toInt())
            gravity = Gravity.CENTER
        }
        root.addView(status, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = 240 })

        val bookBtn = Button(this).apply {
            text = "\uD83D\uDCF7 Прочитать учебник"
            textSize = 16f
        }
        bookBtn.setOnClickListener {
            photoUri = FileProvider.getUriForFile(
                this, "com.astra.assistant.fileprovider",
                File(cacheDir, "page_${System.currentTimeMillis()}.jpg"))
            takePicture.launch(photoUri)
        }
        root.addView(bookBtn, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = 130 })

        val micBtn = Button(this).apply {
            text = "\uD83C\uDFA4 Поговорить с Астрой"
            textSize = 16f
        }
        micBtn.setOnClickListener { speech.resumeListening() }
        root.addView(micBtn, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = 30 })

        // разрешения
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA), 101)
        }

        speech.start()
        memory.firstLaunchDone()
        status.text = "Скажи: \"Привет, Астра!\""
    }

    override fun onDestroy() {
        speech.shutdown()
        super.onDestroy()
    }

    private fun show(text: String) {
        runOnUiThread {
            status.text = text
            speech.speak(text)
        }
    }

    // ---- события от Speech ----

    override fun onWake() {
        astraView.wave()
        astraView.mood = AstraModel.Mood.HAPPY
        astraView.jump()
        status.text = "Слушаю тебя, Амир!"
        speech.speak("Привет, Амир! Я тут! Что делаем? Как дела у Загира?")
    }

    override fun onCommand(text: String) {
        status.text = "Думаю..."
        when (brain.commandType(text)) {
            "camera" -> {
                photoUri = FileProvider.getUriForFile(
                    this, "com.astra.assistant.fileprovider",
                    File(cacheDir, "page_${System.currentTimeMillis()}.jpg"))
                takePicture.launch(photoUri)
            }
            "search" -> {
                val q = text.replace(Regex("(?i)(найди|расскажи про|кто такой|кто такая|что такое)"), "").trim()
                lifecycleScope.launch { show(brain.find(q.ifBlank { text })) }
            }
            else -> lifecycleScope.launch { show(brain.think(text)) }
        }
    }

    override fun onSpeakStart() {
        astraView.talking = true
        astraView.mood = AstraModel.Mood.HAPPY
    }

    override fun onSpeakEnd() {
        astraView.talking = false
        astraView.mood = AstraModel.Mood.CALM
        status.text = status.text.toString() + "  (скажи: \"Привет, Астра!\")"
    }
}
