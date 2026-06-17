package com.example.itpython

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.*

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()

        val currentUser = auth.currentUser
        if (currentUser != null && currentUser.isEmailVerified) {
            CoroutineScope(Dispatchers.Main).launch {
                ScoreManager.clearUserData()
                ScoreManager.initAndLoad(this@MainActivity, currentUser.uid)
                startActivity(Intent(this@MainActivity, MainActivity5::class.java))
                finish()
            }
        } else {
            findViewById<TextView>(R.id.helloText).setOnClickListener {
                showAdminLoginDialog()
            }
        }
    }

    private fun showAdminLoginDialog() {
        val input = android.widget.EditText(this)
        input.hint = "Введите пароль администратора"
        input.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD

        AlertDialog.Builder(this)
            .setTitle("Вход для администратора")
            .setMessage("Введите пароль:")
            .setView(input)
            .setPositiveButton("Войти") { _, _ ->
                if (input.text.toString() == "admin123") {
                    startActivity(Intent(this, AdminActivity::class.java))
                } else {
                    Toast.makeText(this, "Неверный пароль", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    fun acc(v: View) {
        startActivity(Intent(this, MainActivity2::class.java))
    }

    fun signin(v: View) {
        startActivity(Intent(this, MainActivity3::class.java))
    }
}