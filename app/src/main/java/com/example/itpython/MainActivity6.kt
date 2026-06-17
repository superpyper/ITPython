package com.example.itpython

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity6 : AppCompatActivity() {

    private lateinit var editCode: EditText
    private lateinit var textOutput: TextView
    private lateinit var btnRun: Button
    private lateinit var btnClear: Button
    private lateinit var btnSave: Button
    private lateinit var btnBack: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main6)

        editCode = findViewById(R.id.editCode)
        textOutput = findViewById(R.id.textOutput)
        btnRun = findViewById(R.id.btnRun)
        btnClear = findViewById(R.id.btnClear)
        btnSave = findViewById(R.id.btnSave)
        btnBack = findViewById(R.id.btnBack)

        btnBack.setOnClickListener {
            finish()
        }

        btnRun.setOnClickListener {
            val code = editCode.text.toString()
            if (code.isEmpty()) {
                textOutput.text = ">>> Введите код для выполнения"
                return@setOnClickListener
            }
            runPythonCode(code)
        }

        btnClear.setOnClickListener {
            editCode.text.clear()
            textOutput.text = ">>> Python компилятор готов"
        }

        btnSave.setOnClickListener {
            saveProject()
        }
    }

    private fun saveProject() {
        val code = editCode.text.toString()
        if (code.isEmpty()) {
            Toast.makeText(this, "Нет кода для сохранения", Toast.LENGTH_SHORT).show()
            return
        }

        val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        val currentDate = dateFormat.format(Date())

        val projectName = if (code.length > 35) {
            code.take(35) + "..."
        } else {
            code
        }.replace("\n", " ")

        val project = ConsoleProject(
            name = projectName,
            code = code,
            date = currentDate,
            output = textOutput.text.toString().take(150)
        )

        ScoreManager.addProject(project)

        Toast.makeText(this, "✓ Проект сохранен в профиль", Toast.LENGTH_SHORT).show()
    }

    private fun runPythonCode(code: String) {
        textOutput.text = ">>> Выполняется...\n"

        val client = OkHttpClient()
        val url = "https://emkc.org/api/v1/piston/execute"

        val json = JSONObject()
        json.put("language", "python")
        json.put("source", code)

        val body = json.toString().toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url(url)
            .post(body)
            .addHeader("Content-Type", "application/json")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    textOutput.text = ">>> Ошибка сети: ${e.message}\n\nПроверьте интернет"
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string()
                if (response.isSuccessful && responseBody != null) {
                    try {
                        val jsonResponse = JSONObject(responseBody)
                        val output = jsonResponse.optString("output", "")
                        val error = jsonResponse.optString("stderr", "")

                        runOnUiThread {
                            when {
                                error.isNotEmpty() -> {
                                    textOutput.text = ">>> Ошибка:\n$error"
                                }
                                output.isNotEmpty() -> {
                                    textOutput.text = ">>> Результат:\n$output"
                                }
                                else -> {
                                    textOutput.text = ">>> Код выполнен (нет вывода)"
                                }
                            }
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            textOutput.text = ">>> Ошибка: ${e.message}"
                        }
                    }
                } else {
                    runOnUiThread {
                        textOutput.text = ">>> Ошибка сервера: ${response.code}\nПопробуйте позже"
                    }
                }
            }
        })
    }
}