package com.example.reportit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import com.example.reportit.ui.navigation.ReportItNavGraph
import com.example.reportit.ui.theme.ReportItTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReportItTheme {
                val navController = rememberNavController()
                ReportItNavGraph(navController = navController)
            }
        }
    }
}
