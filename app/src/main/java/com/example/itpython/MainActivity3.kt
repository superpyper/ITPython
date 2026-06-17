package com.example.itpython

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.*

class MainActivity3 : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main3)
        auth = FirebaseAuth.getInstance()
    }

    fun signup(v: android.view.View) {
        val login = findViewById<EditText>(R.id.etLoginName).text.toString().trim()
        val password = findViewById<EditText>(R.id.etLoginPassword).text.toString().trim()

        if (login.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show()
            return
        }

        findEmailByUsername(login) { email ->
            if (email == null) {
                Toast.makeText(this, "Пользователь не найден", Toast.LENGTH_LONG).show()
                return@findEmailByUsername
            }

            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        if (auth.currentUser?.isEmailVerified == true) {
                            val userId = auth.currentUser?.uid ?: return@addOnCompleteListener

                            CoroutineScope(Dispatchers.Main).launch {
                                ScoreManager.clearUserData()
                                ScoreManager.initAndLoad(this@MainActivity3, userId)

                                getSharedPreferences("current_user_login", MODE_PRIVATE).edit()
                                    .putString("current_login", login).apply()

                                startActivity(Intent(this@MainActivity3, MainActivity5::class.java))
                                finish()
                            }
                        } else {
                            Toast.makeText(
                                this,
                                "Подтвердите email. Письмо отправлено повторно.",
                                Toast.LENGTH_LONG
                            ).show()
                            auth.currentUser?.sendEmailVerification()
                        }
                    } else {
                        Toast.makeText(this, "Неверный логин или пароль", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }

    fun password(v: android.view.View) {
        val login = findViewById<EditText>(R.id.etLoginName).text.toString().trim()

        if (login.isEmpty()) {
            Toast.makeText(this, "Введите имя пользователя", Toast.LENGTH_SHORT).show()
            return
        }

        findEmailByUsername(login) { email ->
            if (email == null) {
                Toast.makeText(this, "Пользователь не найден", Toast.LENGTH_LONG).show()
                return@findEmailByUsername
            }

            auth.sendPasswordResetEmail(email)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(
                            this,
                            "Письмо для сброса пароля отправлено на $email",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(
                            this,
                            "Ошибка: ${task.exception?.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }
    }

    private fun findEmailByUsername(username: String, callback: (String?) -> Unit) {
        val prefs = getSharedPreferences("user_profiles", MODE_PRIVATE)
        for ((key, value) in prefs.all) {
            if (key.startsWith("username_") && value == username) {
                val userId = key.removePrefix("username_")
                val email = getSharedPreferences("user_emails", MODE_PRIVATE)
                    .getString("email_$userId", null)
                callback(email)
                return
            }
        }
        callback(null)
    }

    fun signup1(v: android.view.View) {
        startActivity(Intent(this, MainActivity2::class.java))
    }
}