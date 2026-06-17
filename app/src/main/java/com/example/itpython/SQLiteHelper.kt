package com.example.itpython.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SQLiteHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "itpython.db"
        private const val DATABASE_VERSION = 1
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE users (
                user_id TEXT PRIMARY KEY,
                username TEXT NOT NULL,
                email TEXT NOT NULL
            )
        """)

        db.execSQL("""
            CREATE TABLE progress (
                user_id TEXT PRIMARY KEY,
                total_score INTEGER DEFAULT 0,
                total_correct INTEGER DEFAULT 0,
                total_questions INTEGER DEFAULT 0,
                completed_lessons TEXT DEFAULT ''
            )
        """)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS users")
        db.execSQL("DROP TABLE IF EXISTS progress")
        onCreate(db)
    }

    // ===== НОВЫЕ МЕТОДЫ ДЛЯ УДАЛЕНИЯ =====
    fun deleteUserFromSQL(userId: String): Boolean {
        return try {
            val db = writableDatabase
            db.execSQL("DELETE FROM progress WHERE user_id = ?", arrayOf(userId))
            db.execSQL("DELETE FROM users WHERE user_id = ?", arrayOf(userId))
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun deleteAllUsers(): Boolean {
        return try {
            val db = writableDatabase
            db.execSQL("DELETE FROM progress")
            db.execSQL("DELETE FROM users")
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    // ===================================
}

class SimpleDBManager(context: Context) {
    private val db = SQLiteHelper(context).writableDatabase

    suspend fun registerUser(userId: String, username: String, email: String) {
        withContext(Dispatchers.IO) {
            db.execSQL("INSERT OR REPLACE INTO users (user_id, username, email) VALUES (?, ?, ?)",
                arrayOf(userId, username, email))
            db.execSQL("INSERT OR REPLACE INTO progress (user_id) VALUES (?)",
                arrayOf(userId))
        }
    }

    suspend fun getProgress(userId: String): ProgressData? {
        return withContext(Dispatchers.IO) {
            val cursor = db.rawQuery("SELECT total_score, total_correct, total_questions, completed_lessons FROM progress WHERE user_id = ?",
                arrayOf(userId))
            if (cursor.moveToFirst()) {
                val data = ProgressData(
                    totalScore = cursor.getInt(0),
                    totalCorrect = cursor.getInt(1),
                    totalQuestions = cursor.getInt(2),
                    completedLessons = cursor.getString(3) ?: ""
                )
                cursor.close()
                data
            } else {
                cursor.close()
                null
            }
        }
    }

    suspend fun getAllUsers(): List<AdminUser> {
        return withContext(Dispatchers.IO) {
            val users = mutableListOf<AdminUser>()
            val cursor = db.rawQuery("SELECT user_id, username, email FROM users", null)
            while (cursor.moveToNext()) {
                val userId = cursor.getString(0)
                val username = cursor.getString(1)
                val email = cursor.getString(2)

                val progress = getProgress(userId)
                users.add(
                    AdminUser(
                        userId = userId,
                        username = username,
                        email = email,
                        totalScore = progress?.totalScore ?: 0,
                        totalCorrect = progress?.totalCorrect ?: 0,
                        totalQuestions = progress?.totalQuestions ?: 0,
                        completedLessons = progress?.completedLessons ?: "",
                        completedLessonsCount = progress?.completedLessons?.split(",")?.filter { it.isNotEmpty() }?.size ?: 0
                    )
                )
            }
            cursor.close()
            users
        }
    }

    suspend fun saveLessonResult(userId: String, lessonNumber: Int, points: Int, correct: Int, total: Int) {
        withContext(Dispatchers.IO) {
            db.execSQL("UPDATE progress SET total_score = total_score + ?, total_correct = total_correct + ?, total_questions = total_questions + ? WHERE user_id = ?",
                arrayOf(points, correct, total, userId))

            val cursor = db.rawQuery("SELECT completed_lessons FROM progress WHERE user_id = ?", arrayOf(userId))
            var completedList = ""
            if (cursor.moveToFirst()) {
                completedList = cursor.getString(0) ?: ""
            }
            cursor.close()

            val newList = if (completedList.isEmpty()) {
                lessonNumber.toString()
            } else {
                val lessons = completedList.split(",").toMutableList()
                if (!lessons.contains(lessonNumber.toString())) {
                    lessons.add(lessonNumber.toString())
                    lessons.sorted().joinToString(",")
                } else {
                    completedList
                }
            }

            db.execSQL("UPDATE progress SET completed_lessons = ? WHERE user_id = ?", arrayOf(newList, userId))
        }
    }

    suspend fun isLessonCompleted(userId: String, lessonNumber: Int): Boolean {
        return withContext(Dispatchers.IO) {
            val cursor = db.rawQuery("SELECT completed_lessons FROM progress WHERE user_id = ?", arrayOf(userId))
            val completed = if (cursor.moveToFirst()) {
                val lessons = cursor.getString(0) ?: ""
                cursor.close()
                lessons.split(",").contains(lessonNumber.toString())
            } else {
                cursor.close()
                false
            }
            completed
        }
    }

    suspend fun resetProgress(userId: String) {
        withContext(Dispatchers.IO) {
            db.execSQL("UPDATE progress SET total_score = 0, total_correct = 0, total_questions = 0, completed_lessons = '' WHERE user_id = ?",
                arrayOf(userId))
        }
    }
}

data class ProgressData(
    val totalScore: Int,
    val totalCorrect: Int,
    val totalQuestions: Int,
    val completedLessons: String
)

data class AdminUser(
    val userId: String,
    val username: String,
    val email: String,
    val totalScore: Int,
    val totalCorrect: Int,
    val totalQuestions: Int,
    val completedLessons: String,
    val completedLessonsCount: Int
)