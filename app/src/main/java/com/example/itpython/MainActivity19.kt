package com.example.itpython

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.firebase.auth.FirebaseAuth
import com.example.itpython.database.SimpleDBManager
import kotlinx.coroutines.*

class MainActivity19 : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var dbManager: SimpleDBManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main19)

        auth = FirebaseAuth.getInstance()
        dbManager = SimpleDBManager(this)
        val firebaseUser = auth.currentUser

        val prefs = getSharedPreferences("current_user_login", MODE_PRIVATE)
        val currentLogin = prefs.getString("current_login", "")

        findViewById<TextView>(R.id.tvUsername).text = currentLogin?.takeIf { it.isNotEmpty() } ?: "Пользователь"
        findViewById<TextView>(R.id.tvUserEmail).text = firebaseUser?.email ?: "Нет email"

        findViewById<CardView>(R.id.consoleBtn).setOnClickListener {
            startActivity(Intent(this, MainActivity6::class.java))
        }
        findViewById<CardView>(R.id.menuBtn).setOnClickListener {
            startActivity(Intent(this, MainActivity5::class.java))
        }
        findViewById<CardView>(R.id.profileBtn).setOnClickListener {
            Toast.makeText(this, "Вы уже в профиле", Toast.LENGTH_SHORT).show()
        }

        findViewById<TextView>(R.id.btnLogout).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Выход")
                .setMessage("Вы уверены?")
                .setPositiveButton("Выйти") { _, _ ->
                    auth.signOut()
                    ScoreManager.clearUserData()
                    prefs.edit().clear().apply()
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
                .setNegativeButton("Отмена", null)
                .show()
        }

        findViewById<TextView>(R.id.btnReset).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Сброс прогресса")
                .setMessage("Вы уверены, что хотите удалить весь прогресс?")
                .setPositiveButton("Сбросить") { _, _ -> resetAllData() }
                .setNegativeButton("Отмена", null)
                .show()
        }

        loadStatsFromSQL()
        updateProjects()
    }

    override fun onResume() {
        super.onResume()
        if (ScoreManager.isReady()) {
            loadStatsFromSQL()
            updateProjects()
        } else {
            val userId = auth.currentUser?.uid
            if (userId != null) {
                CoroutineScope(Dispatchers.Main).launch {
                    ScoreManager.initAndLoad(this@MainActivity19, userId)
                    loadStatsFromSQL()
                    updateProjects()
                }
            }
        }
    }

    private fun loadStatsFromSQL() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            updateStatsFromMemory()
            return
        }

        CoroutineScope(Dispatchers.Main).launch {
            val progress = withContext(Dispatchers.IO) {
                dbManager.getProgress(userId)
            }

            if (progress != null) {
                ScoreManager.totalScore = progress.totalScore
                ScoreManager.totalCorrect = progress.totalCorrect
                ScoreManager.totalQuestions = progress.totalQuestions

                val lessonsList = progress.completedLessons.split(",").filter { it.isNotEmpty() }
                ScoreManager.completedLessons = lessonsList.size

                ScoreManager.completedLessonsList.clear()
                lessonsList.forEach { lessonNum ->
                    ScoreManager.completedLessonsList.add("Урок $lessonNum")
                }

                updateStatsFromMemory()
            } else {
                updateStatsFromMemory()
            }
        }
    }

    private fun updateStatsFromMemory() {
        try {
            findViewById<TextView>(R.id.tvProfileScore).text = ScoreManager.totalScore.toString()
            findViewById<TextView>(R.id.tvLessons).text = ScoreManager.completedLessons.toString()
            findViewById<TextView>(R.id.tvCorrect).text = "${ScoreManager.totalCorrect}/${ScoreManager.totalQuestions}"

            val accuracy = if (ScoreManager.totalQuestions > 0)
                ScoreManager.totalCorrect * 100 / ScoreManager.totalQuestions else 0
            findViewById<TextView>(R.id.tvAccuracy).text = "$accuracy%"
            findViewById<TextView>(R.id.tvProjectsCount).text = "${ScoreManager.consoleProjects.size}"
        } catch (e: Exception) { }
    }

    private fun resetAllData() {
        AlertDialog.Builder(this)
            .setTitle("Сброс прогресса")
            .setMessage("Вы уверены, что хотите удалить весь прогресс?")
            .setPositiveButton("Да") { _, _ ->
                CoroutineScope(Dispatchers.Main).launch {
                    val userId = auth.currentUser?.uid
                    if (userId != null) {
                        dbManager.resetProgress(userId)
                        val progress = dbManager.getProgress(userId)
                        if (progress != null) {
                            ScoreManager.totalScore = progress.totalScore
                            ScoreManager.totalCorrect = progress.totalCorrect
                            ScoreManager.totalQuestions = progress.totalQuestions

                            val lessonsList = progress.completedLessons.split(",").filter { it.isNotEmpty() }
                            ScoreManager.completedLessons = lessonsList.size
                            ScoreManager.completedLessonsList.clear()
                            lessonsList.forEach { lessonNum ->
                                ScoreManager.completedLessonsList.add("Урок $lessonNum")
                            }
                        }
                        updateStatsFromMemory()
                        updateProjects()
                        Toast.makeText(this@MainActivity19, "✅ Прогресс сброшен", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Нет", null)
            .show()
    }

    private fun updateProjects() {
        val container = findViewById<LinearLayout>(R.id.projectsContainer)
        container.removeAllViews()

        if (ScoreManager.consoleProjects.isEmpty()) {
            container.addView(layoutInflater.inflate(R.layout.item_empty_projects, container, false))
            return
        }

        ScoreManager.consoleProjects.forEachIndexed { index, project ->
            val card = layoutInflater.inflate(R.layout.item_project, container, false)
            card.findViewById<TextView>(R.id.tvProjectName).text = project.name
            card.findViewById<TextView>(R.id.tvProjectDate).text = project.date

            card.setOnClickListener {
                Intent(this, MainActivity6::class.java).apply {
                    putExtra("code", project.code)
                    startActivity(this)
                }
            }

            card.findViewById<TextView>(R.id.btnDeleteProject).setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle("Удалить?")
                    .setMessage("Удалить проект ${project.name}?")
                    .setPositiveButton("Да") { _, _ ->
                        ScoreManager.consoleProjects.removeAt(index)
                        ScoreManager.saveProjectsToPrefs()
                        updateProjects()
                        updateStatsFromMemory()
                        Toast.makeText(this, "Проект удален", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Нет", null)
                    .show()
            }
            container.addView(card)
        }
    }
}