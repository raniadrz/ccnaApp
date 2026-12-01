package com.ccna.trainer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ccna.trainer.data.ContentRepository
import com.ccna.trainer.data.ProgressStore
import com.ccna.trainer.ui.CcnaApp
import com.ccna.trainer.ui.CcnaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        val repo = ContentRepository.fromAssets(applicationContext)
        val progress = ProgressStore(applicationContext)
        setContent {
            CcnaTheme { CcnaApp(repo, progress) }
        }
    }
}
