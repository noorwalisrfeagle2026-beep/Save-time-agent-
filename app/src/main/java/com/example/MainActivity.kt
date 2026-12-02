package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.ui.AgentFlowApp
import com.example.ui.theme.AgentFlowTheme
import com.example.ui.viewmodel.AgentFlowViewModel

class MainActivity : AppCompatActivity() {

    private val viewModel: AgentFlowViewModel by viewModels {
        AgentFlowViewModel.Factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AgentFlowTheme {
                AgentFlowApp(viewModel = viewModel)
            }
        }
    }
}
