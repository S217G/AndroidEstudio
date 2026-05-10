package com.example.robotqc

import android.bluetooth.BluetoothManager as AndroidBluetoothManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.robotqc.bluetooth.BluetoothManager
import com.example.robotqc.plantillas.RobotControlScreen
import com.example.robotqc.ui.theme.RobotQCTheme
import com.example.robotqc.ui.viewmodel.RobotViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val bluetoothAdapter = (getSystemService(AndroidBluetoothManager::class.java))?.adapter
        val bluetoothManager = BluetoothManager(bluetoothAdapter)
        val viewModel = RobotViewModel(bluetoothManager, bluetoothAdapter)

        enableEdgeToEdge()
        setContent {
            RobotQCTheme {
                RobotControlScreen(viewModel)
            }
        }
    }
}
