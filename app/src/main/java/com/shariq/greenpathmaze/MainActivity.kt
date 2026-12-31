package com.shariq.greenpathmaze

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.RelativeLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

class MainActivity : AppCompatActivity() {

    private lateinit var mazeGameView: MazeGameView
    private lateinit var tvLevel: TextView
    private lateinit var btnSound: Button
    private lateinit var btnReset: Button
    private lateinit var popupOverlay: RelativeLayout
    private lateinit var tvPopupIcon: TextView
    private lateinit var tvPopupTitle: TextView
    private lateinit var tvPopupDesc: TextView
    private lateinit var btnPopupAction: Button
    private var adView: AdView? = null

    private val soundManager = SoundManager()
    private var currentLevel = 1
    private var isLevelFailed = false
    private var actionCountForAd = 0
    private var mInterstitialAd: InterstitialAd? = null

    private val BANNER_AD_ID = "ca-app-pub-2409721516385584/5770524667"
    private val INTERSTITIAL_AD_ID = "ca-app-pub-2409721516385584/3517088381"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_main)

            val prefs = getSharedPreferences("GreenPathMazePrefs", Context.MODE_PRIVATE)
            currentLevel = prefs.getInt("saved_level", 1)

            mazeGameView = findViewById(R.id.mazeGameView)
            tvLevel = findViewById(R.id.tvLevel)
            btnSound = findViewById(R.id.btnSound)
            btnReset = findViewById(R.id.btnReset)
            popupOverlay = findViewById(R.id.popupOverlay)
            tvPopupIcon = findViewById(R.id.tvPopupIcon)
            tvPopupTitle = findViewById(R.id.tvPopupTitle)
            tvPopupDesc = findViewById(R.id.tvPopupDesc)
            btnPopupAction = findViewById(R.id.btnPopupAction)
            val adContainer = findViewById<FrameLayout>(R.id.adContainer)

            MobileAds.initialize(this) {}

            adView = AdView(this).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = BANNER_AD_ID
            }
            adContainer.addView(adView)
            adView?.loadAd(AdRequest.Builder().build())

            loadInterstitialAd()
            setupLevel(currentLevel)
            soundManager.startBackgroundMusic()

            btnReset.setOnClickListener {
                setupLevel(currentLevel)
            }

            btnSound.setOnClickListener {
                soundManager.isSoundEnabled = !soundManager.isSoundEnabled
                if (soundManager.isSoundEnabled) {
                    btnSound.text = "🔊 ON"
                    soundManager.startBackgroundMusic()
                } else {
                    btnSound.text = "🔇 OFF"
                    soundManager.stopBackgroundMusic()
                }
            }

            // बड़े पॉपअप के बटन पर क्लिक करने पर Ad चलेगा और फिर Retry / Next Level होगा
            btnPopupAction.setOnClickListener {
                popupOverlay.visibility = View.GONE
                actionCountForAd++
                val nextAction = {
                    if (isLevelFailed) {
                        setupLevel(currentLevel)
                    } else {
                        currentLevel++
                        prefs.edit().putInt("saved_level", currentLevel).apply()
                        setupLevel(currentLevel)
                    }
                }
                showAdAndProceed(nextAction)
            }

            mazeGameView.listener = object : MazeGameView.GameListener {
                override fun onStepMove() {
                    soundManager.playStepTone()
                }

                override fun onGameCrash() {
                    isLevelFailed = true
                    soundManager.playCrashTone()
                    vibratePhone()

                    tvPopupIcon.text = "🛑"
                    tvPopupTitle.text = "रास्ता बंद है!"
                    tvPopupTitle.setTextColor(Color.parseColor("#EF4444"))
                    tvPopupDesc.text = "दीवार या बंद गली से टकराने पर लाइन लाल हो गई।"
                    btnPopupAction.text = "🔄 TRY AGAIN"
                    btnPopupAction.setBackgroundColor(Color.parseColor("#EF4444"))
                    popupOverlay.visibility = View.VISIBLE
                }

                override fun onGameWin() {
                    isLevelFailed = false
                    soundManager.playWinTone()

                    tvPopupIcon.text = "🏆"
                    tvPopupTitle.text = "LEVEL $currentLevel पूरा हुआ!"
                    tvPopupTitle.setTextColor(Color.parseColor("#22C55E"))
                    tvPopupDesc.text = "शानदार! आपने सही रास्ते से EXIT ढूंढ लिया।"
                    btnPopupAction.text = "NEXT LEVEL ➡️"
                    btnPopupAction.setBackgroundColor(Color.parseColor("#22C55E"))
                    popupOverlay.visibility = View.VISIBLE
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

    private fun loadInterstitialAd() {
        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(this, INTERSTITIAL_AD_ID, adRequest, object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(interstitialAd: InterstitialAd) {
                mInterstitialAd = interstitialAd
            }
            override fun onAdFailedToLoad(adError: LoadAdError) {
                mInterstitialAd = null
            }
        })
    }

    private fun showAdAndProceed(onComplete: () -> Unit) {
        if (actionCountForAd % 2 == 0 && mInterstitialAd != null) {
            mInterstitialAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    mInterstitialAd = null
                    loadInterstitialAd()
                    onComplete()
                }
            }
            mInterstitialAd?.show(this)
        } else {
            onComplete()
        }
    }

    private fun setupLevel(level: Int) {
        isLevelFailed = false
        popupOverlay.visibility = View.GONE
        val difficulty = when {
            level <= 3 -> "EASY"
            level <= 10 -> "MEDIUM"
            level <= 25 -> "HARD"
            level <= 50 -> "PRO"
            else -> "MASTER"
        }
        tvLevel.text = "LEVEL $level ($difficulty)"
        mazeGameView.loadLevel(level)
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
        adView?.pause()
        soundManager.stopBackgroundMusic()
    }

    override fun onResume() {
        super.onResume()
        adView?.resume()
        if (soundManager.isSoundEnabled) {
            soundManager.startBackgroundMusic()
        }
    }

    override fun onDestroy() {
        adView?.destroy()
        super.onDestroy()
        soundManager.release()
    }
}
