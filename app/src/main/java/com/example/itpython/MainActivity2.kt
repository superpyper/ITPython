package com.example.itpython

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.example.itpython.database.SimpleDBManager
import kotlinx.coroutines.*

class MainActivity2 : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main2)
        auth = FirebaseAuth.getInstance()
    }

    // ЭТОТ МЕТОД НУЖЕН ДЛЯ КНОПКИ С android:onClick="signup2"
    fun signup2(v: android.view.View) {
        registerUser()
    }

    private fun registerUser() {
        val username = findViewById<EditText>(R.id.etName).text.toString().trim()
        val email = findViewById<EditText>(R.id.etEmail).text.toString().trim()
        val password = findViewById<EditText>(R.id.etPassword).text.toString().trim()

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.length < 6) {
            Toast.makeText(this, "Пароль должен быть не менее 6 символов", Toast.LENGTH_SHORT).show()
            return
        }

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val userId = auth.currentUser?.uid ?: return@addOnCompleteListener

                    CoroutineScope(Dispatchers.IO).launch {
                        val dbManager = SimpleDBManager(this@MainActivity2)
                        dbManager.registerUser(userId, username, email)
                    }

                    getSharedPreferences("user_profiles", MODE_PRIVATE).edit()
                        .putString("username_$userId", username).apply()
                    getSharedPreferences("user_emails", MODE_PRIVATE).edit()
                        .putString("email_$userId", email).apply()

                    auth.currentUser?.sendEmailVerification()
                        ?.addOnCompleteListener { emailTask ->
                            if (emailTask.isSuccessful) {
                                Toast.makeText(
                                    this,
                                    "Письмо с подтверждением отправлено",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }

                    startActivity(Intent(this, MainActivity3::class.java))
                    finish()
                } else {
                    Toast.makeText(this, "Ошибка: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }
    fun signup3(v: android.view.View) {
        startActivity(Intent(this, MainActivity3::class.java))
    }
}