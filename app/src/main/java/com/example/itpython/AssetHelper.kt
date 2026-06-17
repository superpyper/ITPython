package com.example.itpython

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader

object AssetHelper {

    fun loadLessonText(context: Context, lessonNumber: Int): String {
        return try {
            val fileName = "lessons/lesson$lessonNumber.txt"
            val inputStream = context.assets.open(fileName)
            val reader = BufferedReader(InputStreamReader(inputStream, "UTF-8"))
            val text = reader.readText()
            reader.close()
            text
        } catch (e: Exception) {
            "Лекция временно недоступна. Ошибка: ${e.message}"
        }
    }
}