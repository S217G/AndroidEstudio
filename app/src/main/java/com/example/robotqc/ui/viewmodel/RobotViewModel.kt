package com.example.robotqc.ui.viewmodel

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.robotqc.bluetooth.BluetoothManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class RobotScreen {
    CONTROLES, CAMARA, CONEXION
}

class RobotViewModel(private val bluetoothManager: BluetoothManager, private val bluetoothAdapter: BluetoothAdapter?) : ViewModel() {

    private val _currentScreen = MutableStateFlow(RobotScreen.CONTROLES)
    val currentScreen: StateFlow<RobotScreen> = _currentScreen.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val pairedDevices: StateFlow<List<BluetoothDevice>> = _pairedDevices.asStateFlow()

    private val _logs = MutableStateFlow<List<String>>(listOf("[INFO] Sistema Listo", "[INFO] Esperando Bluetooth..."))
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _isSequenceRunning = MutableStateFlow(false)
    val isSequenceRunning: StateFlow<Boolean> = _isSequenceRunning.asStateFlow()

    private val _sequenceDelayMultiplier = MutableStateFlow(1.0f)
    val sequenceDelayMultiplier: StateFlow<Float> = _sequenceDelayMultiplier.asStateFlow()

    private val _isCameraActive = MutableStateFlow(false)
    val isCameraActive: StateFlow<Boolean> = _isCameraActive.asStateFlow()

    private val _isCameraExpanded = MutableStateFlow(false)
    val isCameraExpanded: StateFlow<Boolean> = _isCameraExpanded.asStateFlow()

    init {
        viewModelScope.launch {
            bluetoothManager.responses.collect { response ->
                addLog("Robot: ${response.trim()}")
            }
        }
        refreshPairedDevices()
    }

    fun setScreen(screen: RobotScreen) {
        _currentScreen.value = screen
    }

    fun setCameraActive(active: Boolean) {
        _isCameraActive.value = active
    }

    fun setCameraExpanded(expanded: Boolean) {
        _isCameraExpanded.value = expanded
    }

    fun setDelayMultiplier(multiplier: Float) {
        _sequenceDelayMultiplier.value = multiplier
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        val devices = bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
        _pairedDevices.value = devices
    }

    fun addLog(message: String) {
        val currentLogs = _logs.value.toMutableList()
        currentLogs.add(message)
        if (currentLogs.size > 50) currentLogs.removeAt(0)
        _logs.value = currentLogs
    }

    fun toggleBluetooth(address: String) {
        viewModelScope.launch {
            if (_isConnected.value) {
                bluetoothManager.disconnect()
                _isConnected.value = false
                addLog("✗ Desconectado")
            } else {
                addLog("⏳ Conectando a $address...")
                val success = bluetoothManager.connect(address)
                if (success) {
                    _isConnected.value = true
                    addLog("✓ Conectado exitosamente")
                } else {
                    addLog("✗ Error de conexión")
                }
            }
        }
    }

    fun runProgram(program: String) {
        viewModelScope.launch {
            addLog("▶ Enviando: RUN $program")
            val success = bluetoothManager.sendCommand("RUN $program")
            if (!success) addLog("✗ Error al enviar comando")
        }
    }

    fun startAutomaticSequence() {
        if (_isSequenceRunning.value) return
        
        viewModelScope.launch {
            _isSequenceRunning.value = true
            try {
                addLog("════════════════════════════════")
                addLog("▶ INICIANDO SECUENCIA AUTOMÁTICA")
                addLog("════════════════════════════════")

                // PASO 0: HOME
                addLog("🏠 PASO 0: Calibrando (HOME)...")
                if (!sendCommandAndWait("HOME", 8000)) return@launch

                // PASO 1: SR1
                addLog("📍 PASO 1: Posicionando (SR1)...")
                if (!sendCommandAndWait("RUN SR1", 6000)) return@launch

                // PASO 2: Procesado
                addLog("📍 PASO 2: Procesando área (Espera)...")
                delay(3000)

                // PASO 3: Espera larga
                addLog("⏱ Espera de seguridad (9s)...")
                delay(9000)

                // PASO 4: SR2
                addLog("📍 PASO 4: Tomando pieza (SR2)...")
                if (!sendCommandAndWait("RUN SR2", 6000)) return@launch

                // PASO 5: Verificando
                addLog("📍 PASO 5: Verificando posición...")
                delay(3000)

                // PASO 6: Espera larga
                addLog("⏱ Espera de tránsito (15s)...")
                delay(15000)

                // PASO 7: SR3
                addLog("📍 PASO 7: Ensamblando (SR3)...")
                if (!sendCommandAndWait("RUN SR3", 7000)) return@launch

                // PASO 8: SR4
                addLog("📍 PASO 8: Finalizando (SR4)...")
                if (!sendCommandAndWait("RUN SR4", 5000)) return@launch

                addLog("✓✓✓ SECUENCIA COMPLETADA ✓✓✓")
            } catch (e: Exception) {
                addLog("✗ Error en secuencia: ${e.message}")
            } finally {
                _isSequenceRunning.value = false
            }
        }
    }

    private suspend fun sendCommandAndWait(command: String, waitTime: Long = 5000): Boolean {
        addLog("Enviando $command...")
        val success = bluetoothManager.sendCommand(command)
        if (!success) {
            addLog("✗ Error de comunicación al enviar $command")
            return false
        }
        
        // Aplicar multiplicador de retardo
        val adjustedWait = (waitTime * _sequenceDelayMultiplier.value).toLong()
        
        // Espera mínima para procesar el comando (1s)
        delay(1000)
        
        // El resto de la espera, asegurando que no sea negativo
        val remainingWait = (adjustedWait - 1000).coerceAtLeast(0)
        if (remainingWait > 0) {
            delay(remainingWait)
        }
        return true
    }

    fun stopRobot() {
        viewModelScope.launch {
            bluetoothManager.sendCommand("ABORT")
            bluetoothManager.sendCommand("COFF")
            _isSequenceRunning.value = false
            addLog("🛑 EMERGENCIA: Robot Detenido")
        }
    }
}
