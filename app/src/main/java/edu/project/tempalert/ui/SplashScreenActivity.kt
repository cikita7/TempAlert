package edu.project.tempalert.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import edu.project.tempalert.R

class SplashScreenActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_splash_screen)

        val splashScreenDelay = 2000L

        Handler(Looper.getMainLooper()).postDelayed({

            val intent = Intent(this, LocationPermissionActivity::class.java)
            startActivity(intent)

            finish()
        }, splashScreenDelay)
    }
}
