package com.example.itpython

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import android.widget.LinearLayout
import android.widget.VideoView
import android.widget.SeekBar
import android.widget.Toast
import android.widget.FrameLayout
import android.widget.RelativeLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.*
import android.os.Handler
import android.os.Looper
import android.graphics.Color
import androidx.appcompat.app.AlertDialog
import android.graphics.Typeface

class MainActivity7 : AppCompatActivity() {

    private var current = 0
    private var answered = false
    private lateinit var correct: BooleanArray
    private var totalScore = 0
    private var correctCount = 0
    private val lessonNumber = 1
    private val lessonName = "Урок 1"
    private var lessonCompleted = false

    private lateinit var videoView: VideoView
    private lateinit var seekBar: SeekBar
    private lateinit var currentTimeTv: TextView
    private lateinit var durationTv: TextView
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var updateSeekBar: Runnable

    // Для полноэкранного режима
    private lateinit var videoPlayerCard: CardView
    private lateinit var videoCardView: CardView
    private lateinit var bottomMenu: CardView
    private lateinit var gradientBackground: LinearLayout
    private lateinit var btnFullscreen: Button
    private var isFullscreen = false
    private var savedVideoPosition = 0
    private var wasPlayingBeforeFullscreen = false
    private var fullscreenContainer: RelativeLayout? = null

    // Сохраняем состояние видео
    private var currentVideoPosition = 0
    private var isVideoPlaying = false
    private var isVideoPrepared = false

    private val originalQuestions = listOf(
        Triple("Что такое Python?", listOf("Язык программирования", "Игра", "Животное"), 0),
        Triple("Какой тип данных у числа 42?", listOf("int", "float", "str"), 0),
        Triple("Что такое функция?", listOf("Блок кода", "Переменная", "Цикл"), 0)
    )

    data class ShuffledQuestion(
        val question: String,
        val options: List<String>,
        val correctIndex: Int
    )

    private lateinit var questions: List<ShuffledQuestion>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main7)

        // Восстанавливаем сохраненное состояние
        if (savedInstanceState != null) {
            currentVideoPosition = savedInstanceState.getInt("video_position", 0)
            isVideoPlaying = savedInstanceState.getBoolean("video_playing", false)
            isVideoPrepared = savedInstanceState.getBoolean("video_prepared", false)
            current = savedInstanceState.getInt("current_question", 0)
            answered = savedInstanceState.getBoolean("answered", false)
            totalScore = savedInstanceState.getInt("total_score", 0)
            correctCount = savedInstanceState.getInt("correct_count", 0)
            lessonCompleted = savedInstanceState.getBoolean("lesson_completed", false)
        }

        setupVideo()
        initScoreManager()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Сохраняем состояние видео
        if (::videoView.isInitialized) {
            outState.putInt("video_position", videoView.currentPosition)
            outState.putBoolean("video_playing", videoView.isPlaying)
            outState.putBoolean("video_prepared", isVideoPrepared)
        } else {
            outState.putInt("video_position", currentVideoPosition)
            outState.putBoolean("video_playing", isVideoPlaying)
            outState.putBoolean("video_prepared", isVideoPrepared)
        }
        // Сохраняем состояние теста
        outState.putInt("current_question", current)
        outState.putBoolean("answered", answered)
        outState.putInt("total_score", totalScore)
        outState.putInt("correct_count", correctCount)
        outState.putBoolean("lesson_completed", lessonCompleted)
        if (::correct.isInitialized) {
            outState.putBooleanArray("correct_array", correct)
        }
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        current = savedInstanceState.getInt("current_question", 0)
        answered = savedInstanceState.getBoolean("answered", false)
        totalScore = savedInstanceState.getInt("total_score", 0)
        correctCount = savedInstanceState.getInt("correct_count", 0)
        lessonCompleted = savedInstanceState.getBoolean("lesson_completed", false)
        if (savedInstanceState.containsKey("correct_array")) {
            correct = savedInstanceState.getBooleanArray("correct_array") ?: BooleanArray(questions.size) { false }
        }
    }

    private fun setupVideo() {
        videoPlayerCard = findViewById(R.id.videoPlayerCard)
        videoCardView = findViewById(R.id.videoCardView)
        bottomMenu = findViewById(R.id.bottomMenu)
        gradientBackground = findViewById(R.id.gradientBackground)

        val btnWatchVideo = findViewById<Button>(R.id.btnWatchVideo)
        videoView = findViewById(R.id.videoView)
        val btnPlayVideo = findViewById<Button>(R.id.btnPlayVideo)
        val btnPauseVideo = findViewById<Button>(R.id.btnPauseVideo)
        val btnCloseVideo = findViewById<Button>(R.id.btnCloseVideo)
        btnFullscreen = findViewById(R.id.btnFullscreen)
        seekBar = findViewById(R.id.seekBar)
        currentTimeTv = findViewById(R.id.currentTime)
        durationTv = findViewById(R.id.duration)

        try {
            val videoUri = Uri.parse("android.resource://$packageName/${R.raw.lesson1_video}")
            videoView.setVideoURI(videoUri)

            videoView.setOnPreparedListener { mp ->
                mp.setVolume(1.0f, 1.0f)
                val duration = mp.duration / 1000
                durationTv.text = String.format("%02d:%02d", duration / 60, duration % 60)
                seekBar.max = mp.duration
                isVideoPrepared = true

                // Восстанавливаем позицию видео
                if (currentVideoPosition > 0) {
                    videoView.seekTo(currentVideoPosition)
                    seekBar.progress = currentVideoPosition
                    currentTimeTv.text = String.format("%02d:%02d", currentVideoPosition / 1000 / 60, currentVideoPosition / 1000 % 60)
                }

                // Восстанавливаем воспроизведение если нужно
                if (isVideoPlaying) {
                    videoView.start()
                }

                updateSeekBar = object : Runnable {
                    override fun run() {
                        if (videoView.isPlaying) {
                            val currentPos = videoView.currentPosition
                            seekBar.progress = currentPos
                            currentTimeTv.text = String.format("%02d:%02d", currentPos / 1000 / 60, currentPos / 1000 % 60)
                            currentVideoPosition = currentPos
                            isVideoPlaying = true
                        } else {
                            isVideoPlaying = false
                        }
                        handler.postDelayed(this, 1000)
                    }
                }
                handler.post(updateSeekBar)
            }

            seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seek: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        videoView.seekTo(progress)
                        currentTimeTv.text = String.format("%02d:%02d", progress / 1000 / 60, progress / 1000 % 60)
                        currentVideoPosition = progress
                    }
                }
                override fun onStartTrackingTouch(seek: SeekBar?) {}
                override fun onStopTrackingTouch(seek: SeekBar?) {}
            })

            btnWatchVideo.setOnClickListener {
                if (videoPlayerCard.visibility == View.GONE) {
                    videoPlayerCard.visibility = View.VISIBLE
                    btnWatchVideo.text = "СВЕРНУТЬ ВИДЕО"
                    // Восстанавливаем позицию при открытии
                    if (currentVideoPosition > 0 && !isVideoPlaying) {
                        videoView.seekTo(currentVideoPosition)
                    }
                } else {
                    videoPlayerCard.visibility = View.GONE
                    videoView.pause()
                    isVideoPlaying = false
                    btnWatchVideo.text = "СМОТРЕТЬ ВИДЕОУРОК"
                }
            }

            btnFullscreen.setOnClickListener {
                if (isFullscreen) {
                    exitFullscreen()
                } else {
                    enterFullscreen()
                }
            }

            btnPlayVideo.setOnClickListener {
                videoView.start()
                isVideoPlaying = true
            }

            btnPauseVideo.setOnClickListener {
                videoView.pause()
                isVideoPlaying = false
            }

            btnCloseVideo.setOnClickListener {
                if (isFullscreen) {
                    exitFullscreen()
                } else {
                    videoPlayerCard.visibility = View.GONE
                    videoView.pause()
                    isVideoPlaying = false
                    btnWatchVideo.text = "СМОТРЕТЬ ВИДЕОУРОК"
                }
            }
        } catch (e: Exception) {
            btnWatchVideo.isEnabled = false
            Toast.makeText(this, "Ошибка загрузки видео", Toast.LENGTH_SHORT).show()
        }
    }

    private fun enterFullscreen() {
        isFullscreen = true
        wasPlayingBeforeFullscreen = videoView.isPlaying
        savedVideoPosition = videoView.currentPosition

        btnFullscreen.text = "EXIT"

        gradientBackground.visibility = View.GONE
        bottomMenu.visibility = View.GONE
        videoCardView.visibility = View.GONE
        videoPlayerCard.visibility = View.GONE

        hideSystemUI()

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        // Удаляем VideoView из текущего родителя
        if (videoView.parent != null) {
            (videoView.parent as? ViewGroup)?.removeView(videoView)
        }

        fullscreenContainer = RelativeLayout(this)
        fullscreenContainer!!.layoutParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        )
        fullscreenContainer!!.setBackgroundColor(Color.BLACK)

        videoView.layoutParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        )
        (videoView.layoutParams as RelativeLayout.LayoutParams).addRule(RelativeLayout.CENTER_IN_PARENT)
        fullscreenContainer!!.addView(videoView)

        createFullscreenControls(fullscreenContainer!!)

        val rootLayout = findViewById<androidx.constraintlayout.widget.ConstraintLayout>(R.id.rootLayout)
        rootLayout.addView(fullscreenContainer)

        videoView.seekTo(savedVideoPosition)
        if (wasPlayingBeforeFullscreen) {
            videoView.start()
        }
    }

    private fun createFullscreenControls(parent: RelativeLayout) {
        // Верхняя панель только с кнопкой выхода (без времени)
        val topPanel = RelativeLayout(this)
        val topParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            RelativeLayout.LayoutParams.WRAP_CONTENT
        )
        topParams.addRule(RelativeLayout.ALIGN_PARENT_TOP)
        topPanel.layoutParams = topParams
        topPanel.setPadding(20, 20, 20, 20)
        topPanel.setBackgroundColor(Color.parseColor("#66000000"))

        // Кнопка выхода (X) слева
        val exitBtn = Button(this)
        val exitParams = RelativeLayout.LayoutParams(
            80,
            80
        )
        exitParams.addRule(RelativeLayout.ALIGN_PARENT_START)
        exitParams.addRule(RelativeLayout.CENTER_VERTICAL)
        exitBtn.layoutParams = exitParams
        exitBtn.text = "✕"
        exitBtn.textSize = 24f
        exitBtn.setTypeface(null, Typeface.BOLD)
        exitBtn.setBackgroundColor(Color.parseColor("#F44336"))
        exitBtn.setTextColor(Color.WHITE)
        exitBtn.setOnClickListener { exitFullscreen() }
        topPanel.addView(exitBtn)

        parent.addView(topPanel)

        // Нижняя панель с кнопками ПУСК и ПАУЗА
        val buttonPanel = LinearLayout(this)
        buttonPanel.orientation = LinearLayout.HORIZONTAL
        val panelParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.WRAP_CONTENT
        )
        panelParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
        panelParams.addRule(RelativeLayout.CENTER_HORIZONTAL)
        panelParams.bottomMargin = 50
        buttonPanel.layoutParams = panelParams
        buttonPanel.setPadding(25, 15, 25, 15)
        buttonPanel.setBackgroundColor(Color.parseColor("#88000000"))
        buttonPanel.gravity = android.view.Gravity.CENTER

        // Кнопка ПУСК
        val playBtn = Button(this)
        playBtn.text = "ПУСК"
        playBtn.textSize = 18f
        playBtn.setTypeface(null, Typeface.BOLD)
        playBtn.setBackgroundColor(Color.parseColor("#471D9B"))
        playBtn.setTextColor(Color.WHITE)
        val playParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            60
        )
        playParams.marginEnd = 40
        playBtn.layoutParams = playParams
        playBtn.setPadding(40, 0, 40, 0)
        playBtn.setOnClickListener {
            videoView.start()
            isVideoPlaying = true
        }

        // Кнопка ПАУЗА
        val pauseBtn = Button(this)
        pauseBtn.text = "ПАУЗА"
        pauseBtn.textSize = 18f
        pauseBtn.setTypeface(null, Typeface.BOLD)
        pauseBtn.setBackgroundColor(Color.parseColor("#471D9B"))
        pauseBtn.setTextColor(Color.WHITE)
        val pauseParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            60
        )
        pauseParams.marginStart = 40
        pauseBtn.layoutParams = pauseParams
        pauseBtn.setPadding(40, 0, 40, 0)
        pauseBtn.setOnClickListener {
            videoView.pause()
            isVideoPlaying = false
        }

        buttonPanel.addView(playBtn)
        buttonPanel.addView(pauseBtn)

        parent.addView(buttonPanel)

        // SeekBar над кнопками
        val fsSeekBar = SeekBar(this)
        val seekParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            RelativeLayout.LayoutParams.WRAP_CONTENT
        )
        seekParams.addRule(RelativeLayout.ABOVE, buttonPanel.id)
        seekParams.bottomMargin = 20
        seekParams.leftMargin = 40
        seekParams.rightMargin = 40
        fsSeekBar.layoutParams = seekParams
        fsSeekBar.max = seekBar.max
        fsSeekBar.progress = savedVideoPosition
        fsSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seek: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    videoView.seekTo(progress)
                    currentVideoPosition = progress
                }
            }
            override fun onStartTrackingTouch(seek: SeekBar?) {}
            override fun onStopTrackingTouch(seek: SeekBar?) {}
        })

        parent.addView(fsSeekBar)

        // Время над SeekBar (единое время)
        val timeText = TextView(this)
        val timeParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.WRAP_CONTENT
        )
        timeParams.addRule(RelativeLayout.ABOVE, fsSeekBar.id)
        timeParams.addRule(RelativeLayout.CENTER_HORIZONTAL)
        timeParams.bottomMargin = 10
        timeText.layoutParams = timeParams
        timeText.setTextColor(Color.WHITE)
        timeText.textSize = 16f
        timeText.setTypeface(null, Typeface.BOLD)
        timeText.setBackgroundColor(Color.parseColor("#88000000"))
        timeText.setPadding(25, 10, 25, 10)

        // Берем время из durationTv (общее время видео)
        val totalTime = durationTv.text
        timeText.text = String.format("%02d:%02d / %s",
            savedVideoPosition / 1000 / 60,
            savedVideoPosition / 1000 % 60,
            totalTime)

        parent.addView(timeText)

        // Обновляем UI (время и прогресс)
        val updateUI = object : Runnable {
            override fun run() {
                if (isFullscreen && fullscreenContainer != null) {
                    val currentPos = videoView.currentPosition
                    fsSeekBar.progress = currentPos
                    timeText.text = String.format("%02d:%02d / %s",
                        currentPos / 1000 / 60,
                        currentPos / 1000 % 60,
                        totalTime)
                    currentVideoPosition = currentPos
                    handler.postDelayed(this, 500)
                }
            }
        }
        handler.post(updateUI)
    }

    private fun exitFullscreen() {
        isFullscreen = false
        val currentPosition = videoView.currentPosition
        val wasPlaying = videoView.isPlaying

        btnFullscreen.text = "⛶"

        val rootLayout = findViewById<androidx.constraintlayout.widget.ConstraintLayout>(R.id.rootLayout)
        fullscreenContainer?.let {
            // Сначала удаляем VideoView из контейнера
            if (videoView.parent != null) {
                (videoView.parent as? ViewGroup)?.removeView(videoView)
            }
            rootLayout.removeView(it)
        }
        fullscreenContainer = null

        val videoFrame = findViewById<FrameLayout>(R.id.videoFrame)
        if (videoView.parent != null) {
            (videoView.parent as? ViewGroup)?.removeView(videoView)
        }

        videoView.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        videoFrame.addView(videoView)

        // Показываем все элементы интерфейса
        gradientBackground.visibility = View.VISIBLE
        bottomMenu.visibility = View.VISIBLE
        videoCardView.visibility = View.VISIBLE
        videoPlayerCard.visibility = View.VISIBLE

        // Восстанавливаем SeekBar
        seekBar.progress = currentPosition
        currentTimeTv.text = String.format("%02d:%02d", currentPosition / 1000 / 60, currentPosition / 1000 % 60)

        // Показываем системные панели
        showSystemUI()

        // Возвращаем ориентацию
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        // Восстанавливаем позицию и воспроизведение
        videoView.seekTo(currentPosition)
        currentVideoPosition = currentPosition
        if (wasPlaying) {
            videoView.start()
            isVideoPlaying = true
        } else {
            isVideoPlaying = false
        }
    }

    private fun hideSystemUI() {
        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                )
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        supportActionBar?.hide()
    }

    private fun showSystemUI() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        supportActionBar?.show()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (isFullscreen) {
            hideSystemUI()
        }
    }

    override fun onBackPressed() {
        if (isFullscreen) {
            exitFullscreen()
        } else {
            super.onBackPressed()
        }
    }

    override fun onPause() {
        super.onPause()
        // Сохраняем позицию и состояние видео при паузе
        if (::videoView.isInitialized) {
            currentVideoPosition = videoView.currentPosition
            isVideoPlaying = videoView.isPlaying
        }
    }

    override fun onResume() {
        super.onResume()
        // Восстанавливаем позицию видео при возвращении
        if (::videoView.isInitialized && currentVideoPosition > 0 && !videoView.isPlaying) {
            videoView.seekTo(currentVideoPosition)
            if (isVideoPlaying) {
                videoView.start()
            }
        }
    }

    private fun initScoreManager() {
        if (!ScoreManager.isReady()) {
            val userId = FirebaseAuth.getInstance().currentUser?.uid
            if (userId != null) {
                CoroutineScope(Dispatchers.Main).launch {
                    ScoreManager.initAndLoad(this@MainActivity7, userId)
                    initializeTest()
                }
            } else {
                Toast.makeText(this, "Ошибка: пользователь не найден", Toast.LENGTH_SHORT).show()
                finish()
            }
        } else {
            initializeTest()
        }
    }

    private fun initializeTest() {
        CoroutineScope(Dispatchers.Main).launch {
            val userId = FirebaseAuth.getInstance().currentUser?.uid
            if (userId != null && userId == ScoreManager.getCurrentUserId()) {
                lessonCompleted = ScoreManager.isLessonCompleted(lessonName)
            } else {
                Toast.makeText(this@MainActivity7, "Ошибка: пользователь не соответствует", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }

            questions = shuffleQuestions(originalQuestions)
            if (!::correct.isInitialized) {
                correct = BooleanArray(questions.size) { false }
            }
            setupUI()
        }
    }

    private fun shuffleQuestions(original: List<Triple<String, List<String>, Int>>): List<ShuffledQuestion> {
        val shuffledQuestions = original.shuffled()
        return shuffledQuestions.map { (question, options, correctOriginalIndex) ->
            val optionsWithIndices = options.mapIndexed { idx, opt -> opt to idx }
            val shuffledOptions = optionsWithIndices.shuffled()
            val newCorrectIndex = shuffledOptions.indexOfFirst { it.second == correctOriginalIndex }
            ShuffledQuestion(question, shuffledOptions.map { it.first }, newCorrectIndex)
        }
    }

    private fun setupUI() {
        val consoleBtn = findViewById<CardView>(R.id.consoleBtn)
        consoleBtn.setOnClickListener { startActivity(Intent(this, MainActivity6::class.java)) }
        val menuBtn = findViewById<CardView>(R.id.menuBtn)
        menuBtn.setOnClickListener { startActivity(Intent(this, MainActivity5::class.java)) }
        val profileBtn = findViewById<CardView>(R.id.profileBtn)
        profileBtn.setOnClickListener { startActivity(Intent(this, MainActivity19::class.java)) }

        val content = findViewById<TextView>(R.id.content)
        val btnBack = findViewById<Button>(R.id.btnBackToLecture)
        val optionsCont = findViewById<LinearLayout>(R.id.optionsContainer)
        val btnRetry = findViewById<Button>(R.id.btnRetry)
        val btnNext = findViewById<Button>(R.id.btnContinue)
        val tvScore = findViewById<TextView>(R.id.tvScore)

        val test1 = findViewById<Button>(R.id.test1)
        val test2 = findViewById<Button>(R.id.test2)
        val test3 = findViewById<Button>(R.id.test3)
        val tests = listOf(test1, test2, test3)

        val cardOption1 = findViewById<androidx.cardview.widget.CardView>(R.id.cardOption1)
        val cardOption2 = findViewById<androidx.cardview.widget.CardView>(R.id.cardOption2)
        val cardOption3 = findViewById<androidx.cardview.widget.CardView>(R.id.cardOption3)
        val optionCards = listOf(cardOption1, cardOption2, cardOption3)

        val option1 = findViewById<Button>(R.id.option1)
        val option2 = findViewById<Button>(R.id.option2)
        val option3 = findViewById<Button>(R.id.option3)
        val options = listOf(option1, option2, option3)

        val lectureText = AssetHelper.loadLessonText(this, lessonNumber)
        content.text = lectureText
        tvScore.text = "⭐ ${ScoreManager.totalScore}"

        if (lessonCompleted) {
            optionsCont.visibility = View.GONE
            btnRetry.visibility = View.GONE
            btnNext.visibility = View.GONE
            tests.forEach { it.visibility = View.GONE }
            return
        }

        tests.forEachIndexed { i, btn ->
            btn.text = questions[i].question
            btn.setOnClickListener {
                if (lessonCompleted) return@setOnClickListener
                resetTestState(tvScore)
                current = i
                showQuestion(questions[i], content, optionsCont, options, optionCards)
                btnBack.visibility = View.VISIBLE
            }
        }

        options.forEachIndexed { idx, btn ->
            btn.setOnClickListener {
                if (!answered && !lessonCompleted) {
                    val right = questions[current].correctIndex
                    answered = true
                    if (idx == right) {
                        correct[current] = true
                        totalScore += 10
                        correctCount++
                        tvScore.text = "⭐ ${ScoreManager.totalScore + totalScore}"
                        btnRetry.visibility = View.GONE
                        btnNext.visibility = View.VISIBLE
                        optionCards.forEachIndexed { i, card ->
                            if (i == right) card.setCardBackgroundColor(Color.parseColor("#4CAF50"))
                            else card.setCardBackgroundColor(Color.parseColor("#555555"))
                        }
                    } else {
                        correct[current] = false
                        content.text = "❌ Неправильно! Попробуйте еще раз."
                        btnRetry.visibility = View.VISIBLE
                        btnNext.visibility = View.GONE
                        optionCards.forEachIndexed { i, card ->
                            when {
                                i == right -> card.setCardBackgroundColor(Color.parseColor("#4CAF50"))
                                i == idx -> card.setCardBackgroundColor(Color.parseColor("#F44336"))
                                else -> card.setCardBackgroundColor(Color.parseColor("#555555"))
                            }
                        }
                    }
                }
            }
        }

        btnRetry.setOnClickListener {
            answered = false
            showQuestion(questions[current], content, optionsCont, options, optionCards)
        }

        btnNext.setOnClickListener {
            if (current < questions.size - 1) {
                current++
                answered = false
                showQuestion(questions[current], content, optionsCont, options, optionCards)
            } else if (correct.all { it }) {
                if (!lessonCompleted) {
                    CoroutineScope(Dispatchers.Main).launch {
                        val userId = FirebaseAuth.getInstance().currentUser?.uid
                        if (userId != null && userId == ScoreManager.getCurrentUserId()) {
                            ScoreManager.saveLessonResult(lessonNumber, totalScore, correctCount, questions.size)
                            tvScore.text = "⭐ ${ScoreManager.totalScore}"
                            AlertDialog.Builder(this@MainActivity7)
                                .setTitle("✅ Тест пройден!")
                                .setMessage("⭐ Очки: $totalScore\n✅ Правильно: $correctCount из ${questions.size}\n🏆 Общий счет: ${ScoreManager.totalScore}")
                                .setPositiveButton("OK", null)
                                .show()
                        }
                    }
                    lessonCompleted = true
                }
                tests.forEach { it.visibility = View.GONE }
                optionsCont.visibility = View.GONE
                btnRetry.visibility = View.GONE
                btnNext.visibility = View.GONE
            } else {
                AlertDialog.Builder(this)
                    .setTitle("❌ Тест не пройден")
                    .setMessage("Пройдите все тесты правильно!")
                    .setPositiveButton("OK", null)
                    .show()
            }
        }

        btnBack.setOnClickListener {
            content.text = lectureText
            btnBack.visibility = View.GONE
            optionsCont.visibility = View.GONE
            btnRetry.visibility = View.GONE
            btnNext.visibility = View.GONE
            if (!lessonCompleted) resetTestState(tvScore)
        }
    }

    private fun resetTestState(tvScore: TextView) {
        current = 0
        answered = false
        for (i in correct.indices) correct[i] = false
        totalScore = 0
        correctCount = 0
        tvScore.text = "⭐ ${ScoreManager.totalScore}"
    }

    private fun showQuestion(q: ShuffledQuestion, content: TextView, container: LinearLayout, options: List<Button>, optionCards: List<androidx.cardview.widget.CardView>) {
        content.text = "❓ ${q.question}"
        container.visibility = View.VISIBLE
        q.options.forEachIndexed { i, text ->
            options[i].text = "${i + 1}. $text"
            options[i].visibility = View.VISIBLE
            optionCards[i].setCardBackgroundColor(Color.parseColor("#2A0F5C"))
        }
        for (i in q.options.size until options.size) options[i].visibility = View.GONE
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(updateSeekBar)
    }
}