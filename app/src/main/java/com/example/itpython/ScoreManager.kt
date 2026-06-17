package com.example.itpython

import android.content.Context
import com.example.itpython.database.SimpleDBManager
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

object ScoreManager {
    private lateinit var dbManager: SimpleDBManager
    private lateinit var prefs: android.content.SharedPreferences
    private var currentUserId: String = ""

    var totalScore = 0
    var totalCorrect = 0
    var totalQuestions = 0
    var completedLessons = 0
    var consoleProjects = mutableListOf<ConsoleProject>()
    var completedLessonsList = mutableListOf<String>()

    private var isInitialized = false

    fun clearUserData() {
        totalScore = 0
        totalCorrect = 0
        totalQuestions = 0
        completedLessons = 0
        completedLessonsList.clear()
        consoleProjects.clear()
        isInitialized = false
        currentUserId = ""
    }

    suspend fun initAndLoad(context: Context, userId: String) {
        if (isInitialized && currentUserId == userId) {
            return
        }

        if (currentUserId != userId && currentUserId.isNotEmpty()) {
            clearUserData()
        }

        dbManager = SimpleDBManager(context)
        currentUserId = userId
        prefs = context.getSharedPreferences("itpython_data_$userId", Context.MODE_PRIVATE)

        loadProjectsFromPrefs()
        loadProgressFromSQL()
        isInitialized = true
    }

    fun isReady(): Boolean = isInitialized && currentUserId.isNotEmpty()
    fun getCurrentUserId(): String = currentUserId

    private suspend fun loadProgressFromSQL() {
        val progress = dbManager.getProgress(currentUserId)
        if (progress != null) {
            totalScore = progress.totalScore
            totalCorrect = progress.totalCorrect
            totalQuestions = progress.totalQuestions

            completedLessonsList.clear()
            if (progress.completedLessons.isNotEmpty()) {
                val lessons = progress.completedLessons.split(",")
                completedLessons = lessons.size
                lessons.forEach { lessonNum ->
                    completedLessonsList.add("Урок $lessonNum")
                }
            } else {
                completedLessons = 0
            }
        }
    }

    private fun loadProjectsFromPrefs() {
        val projectsJson = prefs.getString("console_projects", "[]")
        try {
            val jsonArray = JSONArray(projectsJson)
            consoleProjects.clear()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                consoleProjects.add(ConsoleProject(
                    obj.getString("name"),
                    obj.getString("code"),
                    obj.getString("date"),
                    obj.optString("output", "")
                ))
            }
        } catch (e: Exception) { }
    }

    fun saveProjectsToPrefs() {
        val projectsArray = JSONArray()
        consoleProjects.forEach { project ->
            val obj = JSONObject()
            obj.put("name", project.name)
            obj.put("code", project.code)
            obj.put("date", project.date)
            obj.put("output", project.output)
            projectsArray.put(obj)
        }
        prefs.edit().putString("console_projects", projectsArray.toString()).apply()
    }

    fun addProject(project: ConsoleProject) {
        consoleProjects.add(0, project)
        if (consoleProjects.size > 10) {
            consoleProjects = consoleProjects.take(10).toMutableList()
        }
        saveProjectsToPrefs()
    }

    suspend fun saveLessonResult(lessonNumber: Int, points: Int, correct: Int, total: Int) {
        if (!isReady()) return

        val lessonName = "Урок $lessonNumber"
        if (!isLessonCompleted(lessonName)) {
            dbManager.saveLessonResult(currentUserId, lessonNumber, points, correct, total)
            totalScore += points
            totalCorrect += correct
            totalQuestions += total
            markLessonCompleted(lessonName)
        }
    }

    fun markLessonCompleted(lessonName: String) {
        if (!completedLessonsList.contains(lessonName)) {
            completedLessonsList.add(lessonName)
            completedLessons = completedLessonsList.size
        }
    }

    fun isLessonCompleted(lessonName: String): Boolean {
        return completedLessonsList.contains(lessonName)
    }

    suspend fun resetAllProgress() {
        if (!isReady()) return
        dbManager.resetProgress(currentUserId)
        totalScore = 0
        totalCorrect = 0
        totalQuestions = 0
        completedLessons = 0
        completedLessonsList.clear()
        saveProjectsToPrefs()
    }
}

data class ConsoleProject(
    val name: String,
    val code: String,
    val date: String,
    val output: String = ""
)