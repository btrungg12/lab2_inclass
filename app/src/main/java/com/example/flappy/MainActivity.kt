package com.example.flappy

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Tìm nút Play và cài đặt sự kiện click
        val btnPlay = findViewById<ImageButton>(R.id.btnPlay)
        btnPlay.setOnClickListener {
            // Chuyển từ MainActivity sang GameActivity
            val intent = Intent(this, GameActivity::class.java)
            startActivity(intent)
        }
    }
}