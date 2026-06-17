package com.example.itpython

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.*

class MainActivity5 : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main5)

        if (!ScoreManager.isReady()) {
            val userId = FirebaseAuth.getInstance().currentUser?.uid
            if (userId != null) {
                CoroutineScope(Dispatchers.Main).launch {
                    ScoreManager.initAndLoad(this@MainActivity5, userId)
                    setupClickListeners()
                }
            } else {
                Toast.makeText(this, "Сессия истекла, войдите снова", Toast.LENGTH_LONG).show()
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
        } else {
            setupClickListeners()
        }
    }

    private fun setupClickListeners() {
        val card1 = findViewById<CardView>(R.id.card1)
        val card2 = findViewById<CardView>(R.id.card2)
        val card3 = findViewById<CardView>(R.id.card3)
        val card4 = findViewById<CardView>(R.id.card4)
        val card5 = findViewById<CardView>(R.id.card5)
        val card6 = findViewById<CardView>(R.id.card6)
        val card7 = findViewById<CardView>(R.id.card7)
        val card8 = findViewById<CardView>(R.id.card8)
        val card9 = findViewById<CardView>(R.id.card9)
        val card10 = findViewById<CardView>(R.id.card10)
        val card11 = findViewById<CardView>(R.id.card11)
        val card12 = findViewById<CardView>(R.id.card12)
        val consoleBtn = findViewById<CardView>(R.id.consoleBtn)
        val profileBtn = findViewById<CardView>(R.id.profileBtn)
        val menuBtn = findViewById<CardView>(R.id.menuBtn)

        card1.setOnClickListener { startActivity(Intent(this, MainActivity7::class.java)) }
        card2.setOnClickListener { startActivity(Intent(this, MainActivity8::class.java)) }
        card3.setOnClickListener { startActivity(Intent(this, MainActivity9::class.java)) }
        card4.setOnClickListener { startActivity(Intent(this, MainActivity10::class.java)) }
        card5.setOnClickListener { startActivity(Intent(this, MainActivity11::class.java)) }
        card6.setOnClickListener { startActivity(Intent(this, MainActivity12::class.java)) }
        card7.setOnClickListener { startActivity(Intent(this, MainActivity13::class.java)) }
        card8.setOnClickListener { startActivity(Intent(this, MainActivity14::class.java)) }
        card9.setOnClickListener { startActivity(Intent(this, MainActivity15::class.java)) }
        card10.setOnClickListener { startActivity(Intent(this, MainActivity16::class.java)) }
        card11.setOnClickListener { startActivity(Intent(this, MainActivity17::class.java)) }
        card12.setOnClickListener { startActivity(Intent(this, MainActivity18::class.java)) }
        profileBtn.setOnClickListener { startActivity(Intent(this, MainActivity19::class.java)) }
        menuBtn.setOnClickListener { Toast.makeText(this, "Вы уже в меню", Toast.LENGTH_SHORT).show() }
        consoleBtn.setOnClickListener { startActivity(Intent(this, MainActivity6::class.java)) }
        findViewById<CardView>(R.id.aboutBtn).setOnClickListener { startActivity(Intent(this, AboutActivity::class.java)) }
    }
}