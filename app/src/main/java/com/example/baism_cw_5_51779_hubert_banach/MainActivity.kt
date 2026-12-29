package com.example.baism_cw_5_51779_hubert_banach

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.baism_cw_5_51779_hubert_banach.ui.HomeScreen
import com.example.baism_cw_5_51779_hubert_banach.ui.theme.BAISM_CW_5_51779_Hubert_BanachTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BAISM_CW_5_51779_Hubert_BanachTheme {
                HomeScreen()
            }
        }
    }
}