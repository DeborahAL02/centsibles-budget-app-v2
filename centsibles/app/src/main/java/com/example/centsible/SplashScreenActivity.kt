package com.example.centsible

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.content.Intent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class SplashScreenActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
            setContentView(R.layout.activity_splash_screen)

        //create a delay for 2 seconds
        Handler(Looper.getMainLooper()).postDelayed({
           startActivity(Intent(this, SignInActivity::class.java))
            //startActivity(Intent(this, MainActivity::class.java))
            finish()
        }, 2000)
    }
}