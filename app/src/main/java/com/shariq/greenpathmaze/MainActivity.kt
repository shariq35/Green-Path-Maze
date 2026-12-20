package com.shariq.greenpathmaze

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var mazeGameView: MazeGameView
    private lateinit var tvLevel: TextView
    private lateinit var tvMessage: TextView
    private lateinit var btnAction: Button
    private lateinit var btnSound: Button

    private val soundManager = SoundManager()
    private var currentLevel = 1
    private var isLevelFailed = false
    private var failCountForAd = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_main)

            mazeGameView = findViewById(R.id.mazeGameView)
            tvLevel = findViewById(R.id.tvLevel)
            tvMessage = findViewById(R.id.tvMessage)
            btnAction = findViewById(R.id.btnAction)
            btnSound = findViewById(R.id.btnSound)

            setupLevel(currentLevel)
            soundManager.startBackgroundMusic()

            btnSound.setOnClickListener {
                soundManager.isSoundEnabled = !soundManager.isSoundEnabled
                if (soundManager.isSoundEnabled) {
                    btnSound.text = "🔊 Music: ON"
                    soundManager.startBackgroundMusic()
                } else {
                    btnSound.text = "🔇 Music: OFF"
                    soundManager.stopBackgroundMusic()
                }
            }

            btnAction.setOnClickListener {
                if (isLevelFailed) {
                    showAdAndRetry()
                } else {
                    currentLevel++
                    setupLevel(currentLevel)
                }
            }

            mazeGameView.listener = object : MazeGameView.GameListener {
                override fun onStepMove() {
                    soundManager.playStepTone()
                }

                override fun onGameCrash() {
                    isLevelFailed = true
                    failCountForAd++
                    soundManager.playCrashTone()
                    vibratePhone()

                    tvMessage.text = "❌ रास्ता बंद है या दीवार से टकरा गए!"
                    tvMessage.setTextColor(Color.parseColor("#EF4444"))

                    btnAction.text = "🔄 Try Again"
                    btnAction.setBackgroundColor(Color.parseColor("#EF4444"))
                    btnAction.visibility = View.VISIBLE
                }

                override fun onGameWin() {
                    isLevelFailed = false
                    soundManager.playWinTone()

                    tvMessage.text = "🎉 शानदार! आपने सही मुंह से रास्ता निकाल लिया!"
                    tvMessage.setTextColor(Color.parseColor("#22C55E"))

                    btnAction.text = "Next Level ➡️"
                    btnAction.setBackgroundColor(Color.parseColor("#22C55E"))
                    btnAction.visibility = View.VISIBLE
                }
            }
        } catch (e: Throwable) {
            val scroll = ScrollView(this)
            val tv = TextView(this).apply {
                text = "App Error:\n\n${e.stackTraceToString()}"
                setTextColor(Color.RED)
                setPadding(32, 32, 32, 32)
            }
            scroll.addView(tv)
            setContentView(scroll)
        }
    }

    private fun setupLevel(level: Int) {
        isLevelFailed = false
        val difficulty = when (level) {
            1 -> "EASY"
            2 -> "MEDIUM"
            3 -> "HARD"
            4 -> "PRO"
            else -> "EXPERT"
        }
        tvLevel.text = "LEVEL $level ($difficulty)"
        tvMessage.text = "हरे गोले (GO) से उंगली खींचकर EXIT तक ले जाएं"
        tvMessage.setTextColor(Color.parseColor("#94A3B8"))
        btnAction.visibility = View.INVISIBLE
        mazeGameView.loadLevel(level)
    }

    private fun showAdAndRetry() {
        if (failCountForAd % 2 == 0) {
            Toast.makeText(this, "Ad यहाँ दिखेगा (Try Again Ad Slot)", Toast.LENGTH_SHORT).show()
        }
        setupLevel(currentLevel)
    }

    private fun vibratePhone() {
        try {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(180)
            }
        } catch (_: Throwable) {}
    }

    override fun onPause() {
        super.onPause()
        soundManager.stopBackgroundMusic()
    }

    override fun onResume() {
        super.onResume()
        if (soundManager.isSoundEnabled) {
            soundManager.startBackgroundMusic()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        soundManager.release()
    }
}
