package com.ifpr.androidapptemplatear.ui

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

/**
 * Estado da partida (compartilhado entre as telas).
 *
 * Regra: o jogador começa com 3 vidas. Ao abrir um modelo, ele tem 30 s
 * para posicionar/centralizar o objeto. Se o tempo acabar, perde 1 vida
 * e a rodada recomeça. Com 0 vidas a partida termina (Game Over).
 */
class GameViewModel : ViewModel() {

    companion object {
        const val MAX_LIVES = 3
        const val ROUND_SECONDS = 30
    }

    val lives = MutableLiveData(MAX_LIVES)
    val secondsLeft = MutableLiveData(ROUND_SECONDS)
    val roundsCompleted = MutableLiveData(0)

    /** null = partida em andamento; texto = motivo da derrota. */
    val gameOverReason = MutableLiveData<String?>(null)

    val isGameOver: Boolean get() = gameOverReason.value != null

    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var pending = false
    private var completedModel: String? = null

    private val tick = object : Runnable {
        override fun run() {
            if (!running || isGameOver) return
            val left = (secondsLeft.value ?: 0) - 1
            secondsLeft.value = left
            if (left <= 0) {
                running = false
                loseLife()
            } else {
                handler.postDelayed(this, 1000L)
            }
        }
    }

    /** Inicia a contagem de uma rodada para o modelo exibido. */
    fun startRound(model: String) {
        if (isGameOver || model == completedModel) return
        handler.removeCallbacks(tick)
        secondsLeft.value = ROUND_SECONDS
        pending = true
        running = true
        handler.postDelayed(tick, 1000L)
    }

    /** O jogador cumpriu o objetivo a tempo: nenhuma vida é perdida. */
    fun completeRound(model: String) {
        if (isGameOver || !pending) return
        stopTimer()
        pending = false
        completedModel = model
        roundsCompleted.value = (roundsCompleted.value ?: 0) + 1
    }

    /** Pausa (app em segundo plano). */
    fun pauseRound() {
        running = false
        handler.removeCallbacks(tick)
    }

    fun resumeRound() {
        if (pending && !running && !isGameOver) {
            running = true
            handler.postDelayed(tick, 1000L)
        }
    }

    /** A tela da câmera foi fechada: a rodada é descartada sem punição. */
    fun abandonRound() {
        stopTimer()
        pending = false
    }

    private fun loseLife() {
        val remaining = (lives.value ?: 0) - 1
        lives.value = remaining
        if (remaining <= 0) {
            pending = false
            gameOverReason.value =
                "Suas $MAX_LIVES vidas acabaram: o tempo de $ROUND_SECONDS s " +
                        "para posicionar o modelo esgotou $MAX_LIVES vezes."
        } else {
            startRound(model = "")
        }
    }

    private fun stopTimer() {
        running = false
        handler.removeCallbacks(tick)
    }

    /** Botão "Jogar novamente". */
    fun restart() {
        stopTimer()
        pending = false
        completedModel = null
        lives.value = MAX_LIVES
        roundsCompleted.value = 0
        secondsLeft.value = ROUND_SECONDS
        gameOverReason.value = null
    }

    override fun onCleared() {
        handler.removeCallbacks(tick)
    }
}
