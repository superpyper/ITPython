package com.example.itpython

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class AboutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        findViewById<CardView>(R.id.menuBtn).setOnClickListener {
            startActivity(Intent(this, MainActivity5::class.java))
        }
        findViewById<CardView>(R.id.consoleBtn).setOnClickListener {
            startActivity(Intent(this, MainActivity6::class.java))
        }
        findViewById<CardView>(R.id.profileBtn).setOnClickListener {
            startActivity(Intent(this, MainActivity19::class.java))
        }
    }
}