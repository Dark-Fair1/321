package com.astra.assistant

// Состояние Астры: настроение, жесты, о чем она сейчас "думает".
class AstraModel {
    enum class Mood { CALM, HAPPY, THINKING, SURPRISED }

    var mood: Mood = Mood.CALM
    var talking = false      // рот двигается в такт голосу
    var waving = false       // машет рукой при приветствии
    var jumping = false      // подпрыгивает от радости

    fun onWake() {
        waving = true
        mood = Mood.HAPPY
        jumping = true
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            waving = false; jumping = false; mood = Mood.CALM
        }, 2200)
    }

    fun onSpeakStart() {
        talking = true
        mood = Mood.HAPPY
    }

    fun onSpeakEnd() {
        talking = false
        mood = Mood.CALM
    }
}
