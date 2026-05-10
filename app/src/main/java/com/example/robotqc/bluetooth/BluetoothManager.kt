package com.example.robotqc.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

class BluetoothManager(private val bluetoothAdapter: BluetoothAdapter?) {

    private var socket: BluetoothSocket? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null

    private val _responses = MutableSharedFlow<String>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val responses: SharedFlow<String> = _responses

    private val SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    @SuppressLint("MissingPermission")
    suspend fun connect(address: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val device: BluetoothDevice = bluetoothAdapter?.getRemoteDevice(address) ?: return@withContext false
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket?.connect()
            inputStream = socket?.inputStream
            outputStream = socket?.outputStream
            
            // Iniciar escucha asíncrona
            startListening()
            
            true
        } catch (e: IOException) {
            Log.e("BluetoothManager", "Error al conectar", e)
            closeConnection()
            false
        }
    }

    private fun startListening() {
        Thread {
            val buffer = ByteArray(1024)
            val stringBuilder = StringBuilder()
            while (socket?.isConnected == true) {
                try {
                    val bytes = inputStream?.read(buffer) ?: -1
                    if (bytes > 0) {
                        val chunk = String(buffer, 0, bytes, Charsets.US_ASCII)
                        stringBuilder.append(chunk)
                        
                        // Procesar líneas completas o el prompt ">"
                        var content = stringBuilder.toString()
                        while (content.contains("\n") || content.contains(">")) {
                            if (content.contains("\n")) {
                                val lineEnd = content.indexOf("\n")
                                val line = content.substring(0, lineEnd).trim()
                                if (line.isNotEmpty()) _responses.tryEmit(line)
                                content = content.substring(lineEnd + 1)
                            } else if (content.contains(">")) {
                                _responses.tryEmit(">")
                                content = content.substring(content.indexOf(">") + 1)
                            }
                            stringBuilder.setLength(0)
                            stringBuilder.append(content)
                        }
                    }
                } catch (e: IOException) {
                    Log.e("BluetoothManager", "Error leyendo", e)
                    break
                }
            }
        }.start()
    }

    suspend fun sendCommand(command: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val bytes = (command.trim().uppercase() + "\r").toByteArray(Charsets.US_ASCII)
            outputStream?.write(bytes)
            outputStream?.flush()
            true
        } catch (e: IOException) {
            Log.e("BluetoothManager", "Error enviando comando", e)
            false
        }
    }

    fun isConnected(): Boolean = socket?.isConnected == true

    fun disconnect() {
        closeConnection()
    }

    private fun closeConnection() {
        try {
            socket?.close()
        } catch (e: IOException) {
            Log.e("BluetoothManager", "Error cerrando socket", e)
        }
        socket = null
        inputStream = null
        outputStream = null
    }
}
