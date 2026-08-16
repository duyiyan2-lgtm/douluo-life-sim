package com.douluo.lifesim

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.douluo.lifesim.ui.GameScreen
import com.douluo.lifesim.ui.theme.DouluoTheme

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DouluoTheme {
                val state by vm.state.collectAsStateWithLifecycle()
                LaunchedEffect(state.toast) {
                    state.toast?.let {
                        Toast.makeText(this@MainActivity, it, Toast.LENGTH_SHORT).show()
                        vm.consumeToast()
                    }
                }
                GameScreen(state = state, vm = vm)
            }
        }
    }
}
