package com.example.robotqc.plantillas

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.robotqc.ui.viewmodel.RobotScreen
import com.example.robotqc.ui.viewmodel.RobotViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import androidx.compose.ui.tooling.preview.Preview as ComposePreview

/**
 * PANTALLA PRINCIPAL DE CONTROL DEL ROBOT
 * Con Navegación Inferior para dividir funciones.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun RobotControlScreen(viewModel: RobotViewModel) {
    val isPreview = LocalInspectionMode.current
    val cameraPermissionState = if (isPreview) null else rememberPermissionState(Manifest.permission.CAMERA)
    
    RobotControlContent(
        viewModel = viewModel,
        hasCameraPermission = cameraPermissionState?.status?.isGranted ?: true,
        onRequestCameraPermission = { cameraPermissionState?.launchPermissionRequest() }
    )
}

@Composable
fun RobotControlContent(
    viewModel: RobotViewModel,
    hasCameraPermission: Boolean,
    onRequestCameraPermission: () -> Unit
) {
    val currentScreen by viewModel.currentScreen.collectAsState()

    IndustrialScaffold(
        titulo = "SCORBOT-ER V PLUS",
        subtitulo = when(currentScreen) {
            RobotScreen.CONTROLES -> "PANEL DE CONTROL"
            RobotScreen.CAMARA -> "VISIÓN ARTIFICIAL"
            RobotScreen.CONEXION -> "CONFIGURACIÓN BLUETOOTH"
        },
        barraInferior = {
            NavigationBar(
                containerColor = IndustrialTheme.Tarjeta,
                contentColor = Color.White,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = currentScreen == RobotScreen.CONEXION,
                    onClick = { viewModel.setScreen(RobotScreen.CONEXION) },
                    icon = { Icon(Icons.Default.Bluetooth, null) },
                    label = { Text("Conexión", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IndustrialTheme.Primario,
                        unselectedIconColor = Color.Gray,
                        indicatorColor = IndustrialTheme.Primario.copy(alpha = 0.1f)
                    )
                )
                NavigationBarItem(
                    selected = currentScreen == RobotScreen.CONTROLES,
                    onClick = { viewModel.setScreen(RobotScreen.CONTROLES) },
                    icon = { Icon(Icons.Default.SettingsRemote, null) },
                    label = { Text("Controles", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IndustrialTheme.Primario,
                        unselectedIconColor = Color.Gray,
                        indicatorColor = IndustrialTheme.Primario.copy(alpha = 0.1f)
                    )
                )
                NavigationBarItem(
                    selected = currentScreen == RobotScreen.CAMARA,
                    onClick = { viewModel.setScreen(RobotScreen.CAMARA) },
                    icon = { Icon(Icons.Default.Videocam, null) },
                    label = { Text("Cámara", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IndustrialTheme.Primario,
                        unselectedIconColor = Color.Gray,
                        indicatorColor = IndustrialTheme.Primario.copy(alpha = 0.1f)
                    )
                )
            }
        }
    ) { padding ->
        // Solo componemos la cámara después de que el usuario visite la pestaña por primera vez
        // Esto evita que el hardware de la cámara o su lógica se inicien al abrir la app.
        var cameraEverVisited by remember { mutableStateOf(false) }
        val isCamaraTab = currentScreen == RobotScreen.CAMARA
        
        if (isCamaraTab) {
            cameraEverVisited = true
        }

        Box(modifier = Modifier.padding(padding)) {
            // Pantallas volátiles (Controles y Conexión): se recrean normalmente
            when (currentScreen) {
                RobotScreen.CONTROLES -> PanelControlScreen(viewModel)
                RobotScreen.CONEXION -> ConexionBluetoothScreen(viewModel)
                else -> { /* Espacio para la cámara persistente */ }
            }

            // Capa persistente para la Cámara:
            // Se mantiene en el árbol de composición tras la primera visita para evitar reinicios,
            // pero se oculta y desplaza fuera de la pantalla cuando no estamos en su pestaña.
            if (cameraEverVisited) {
                Box(Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = if (isCamaraTab) 1f else 0f
                        // Desplazamos la capa muy lejos para que no bloquee interacciones táctiles
                        translationX = if (isCamaraTab) 0f else 30000f
                    }
                ) {
                    CameraScreen(viewModel, hasCameraPermission, onRequestCameraPermission)
                }
            }
        }
    }
}

@Composable
fun PanelControlScreen(viewModel: RobotViewModel) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    
    val bluetoothConectado by viewModel.isConnected.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val isSequenceRunning by viewModel.isSequenceRunning.collectAsState()
    val delayMultiplier by viewModel.sequenceDelayMultiplier.collectAsState()

    val contentModifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp, vertical = 8.dp)

    if (isLandscape) {
        Row(modifier = contentModifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ControlEstadoCard(
                    conectado = bluetoothConectado, 
                    onBluetoothClick = { viewModel.setScreen(RobotScreen.CONEXION) }, 
                    onHomeClick = { viewModel.runProgram("HOME") },
                    onResetClick = { viewModel.stopRobot() }
                ) 
                ProgramasCard(onProgramClick = { viewModel.runProgram(it) })
            }
            Column(modifier = Modifier.weight(1f)) {
                SecuenciaAutomaticaCard(
                    isRunning = isSequenceRunning,
                    delayMultiplier = delayMultiplier,
                    onMultiplierChange = { viewModel.setDelayMultiplier(it) },
                    onStartClick = { viewModel.startAutomaticSequence() }
                )
                Spacer(Modifier.height(8.dp))
                SeccionLog(logs = logs, modifier = Modifier.weight(1f))
            }
        }
    } else {
        LazyColumn(
            contentModifier,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { 
                ControlEstadoCard(
                    conectado = bluetoothConectado, 
                    onBluetoothClick = { viewModel.setScreen(RobotScreen.CONEXION) },
                    onHomeClick = { viewModel.runProgram("HOME") },
                    onResetClick = { viewModel.stopRobot() }
                ) 
            }
            item { 
                SecuenciaAutomaticaCard(
                    isRunning = isSequenceRunning,
                    delayMultiplier = delayMultiplier,
                    onMultiplierChange = { viewModel.setDelayMultiplier(it) },
                    onStartClick = { viewModel.startAutomaticSequence() }
                ) 
            }
            item { ProgramasCard(onProgramClick = { viewModel.runProgram(it) }) }
            item { SeccionLog(logs = logs, modifier = Modifier.height(300.dp)) }
        }
    }
}

@Composable
fun CameraScreen(viewModel: RobotViewModel, hasCameraPermission: Boolean, onRequestCameraPermission: () -> Unit) {
    val cameraActiva by viewModel.isCameraActive.collectAsState()
    val expandida by viewModel.isCameraExpanded.collectAsState()
    
    Box(Modifier.fillMaxSize().padding(16.dp)) {
        if (hasCameraPermission) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Switch para activar/desactivar cámara
                IndustrialCard(titulo = "Control de Cámara", icono = Icons.Default.Camera) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Estado de la Cámara", color = Color.White)
                        Switch(
                            checked = cameraActiva,
                            onCheckedChange = { viewModel.setCameraActive(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = IndustrialTheme.Primario,
                                checkedTrackColor = IndustrialTheme.Primario.copy(alpha = 0.5f)
                            )
                        )
                    }
                }

                if (cameraActiva) {
                    SeccionCamara(
                        modifier = Modifier.weight(1f),
                        expandida = expandida,
                        onExpandirClick = { viewModel.setCameraExpanded(!expandida) },
                        onCerrar = { viewModel.setCameraActive(false) }
                    )
                } else {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("CÁMARA DESACTIVADA", color = Color.Gray)
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                IndustrialActionButton(
                    texto = "DAR PERMISO CÁMARA",
                    icono = Icons.Default.Camera,
                    onClick = onRequestCameraPermission
                )
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun ConexionBluetoothScreen(viewModel: RobotViewModel) {
    val dispositivos by viewModel.pairedDevices.collectAsState()
    val conectado by viewModel.isConnected.collectAsState()

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        IndustrialCard(titulo = "Dispositivos Vinculados", icono = Icons.Default.Bluetooth) {
            Button(
                onClick = { viewModel.refreshPairedDevices() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = IndustrialTheme.Primario)
            ) {
                Icon(Icons.Default.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text("BUSCAR VINCULADOS")
            }
            
            Spacer(Modifier.height(12.dp))
            
            if (dispositivos.isEmpty()) {
                Text("No hay dispositivos vinculados", color = Color.Gray, modifier = Modifier.padding(16.dp))
            } else {
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(dispositivos.size) { index ->
                        val device = dispositivos[index]
                        DeviceRow(
                            device = device,
                            onClick = { viewModel.toggleBluetooth(device.address) }
                        )
                        HorizontalDivider(color = Color.DarkGray, thickness = 0.5.dp)
                    }
                }
            }
        }
        
        if (conectado) {
            Spacer(Modifier.height(16.dp))
            IndustrialCard(titulo = "Estado de Conexión", icono = Icons.Default.CheckCircle) {
                Text("CONECTADO", color = Color.Green, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.toggleBluetooth("") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = IndustrialTheme.Error)
                ) {
                    Text("DESCONECTAR")
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun DeviceRow(device: BluetoothDevice, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.BluetoothConnected, null, tint = IndustrialTheme.Primario)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(device.name ?: "Dispositivo Desconocido", color = Color.White, fontWeight = FontWeight.Bold)
            Text(device.address, color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
fun SeccionCamara(
    modifier: Modifier = Modifier, 
    expandida: Boolean, 
    onExpandirClick: () -> Unit, 
    onCerrar: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    
    // Asegurar que la cámara se desvincula cuando el componente se destruye
    DisposableEffect(lifecycleOwner) {
        onDispose {
            try {
                val cameraProvider = cameraProviderFuture.get()
                cameraProvider.unbindAll()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    IndustrialCard(titulo = "Vista Previa del Robot", icono = Icons.Default.Videocam) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(Color.Black, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val executor = ContextCompat.getMainExecutor(ctx)
                            cameraProviderFuture.addListener({
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }

                                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                                try {
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(
                                        lifecycleOwner, 
                                        cameraSelector, 
                                        preview
                                    )
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }, executor)
                            previewView
                        },
                        modifier = Modifier.fillMaxSize(),
                        update = { /* No-op to avoid recomposition restart */ }
                    )
            
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onExpandirClick, modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)) {
                    Icon(if (expandida) Icons.Default.FullscreenExit else Icons.Default.Fullscreen, null, tint = Color.White)
                }
                IconButton(onClick = onCerrar, modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)) {
                    Icon(Icons.Default.Close, null, tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun ControlEstadoCard(
    conectado: Boolean, 
    onBluetoothClick: () -> Unit,
    onHomeClick: () -> Unit,
    onResetClick: () -> Unit
) {
    IndustrialCard(titulo = "Estado y Conexión", icono = Icons.Default.SettingsInputAntenna) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).background(if (conectado) Color.Green else Color.Gray, CircleShape))
            Spacer(Modifier.width(8.dp))
            Text("Bluetooth", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(if (conectado) "CONECTADO" else "DESCONECTADO", color = Color.Gray, fontSize = 10.sp)
        }
        
        Spacer(Modifier.height(8.dp))
        
        Button(
            onClick = onBluetoothClick,
            modifier = Modifier.fillMaxWidth().height(36.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (conectado) IndustrialTheme.Error else IndustrialTheme.Primario
            ),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(
                if (conectado) Icons.Default.BluetoothDisabled else Icons.Default.Bluetooth, 
                null, 
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(if (conectado) "GESTIONAR CONEXIÓN" else "CONFIGURAR BLUETOOTH", fontSize = 11.sp)
        }

        Spacer(Modifier.height(8.dp))
        
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onHomeClick, 
                modifier = Modifier.weight(1f).height(32.dp), 
                contentPadding = PaddingValues(0.dp)
            ) { 
                Text("HOME", fontSize = 10.sp, color = Color.White) 
            }
            Button(
                onClick = onResetClick, 
                modifier = Modifier.weight(1f).height(32.dp), 
                colors = ButtonDefaults.buttonColors(containerColor = IndustrialTheme.Error), 
                contentPadding = PaddingValues(0.dp)
            ) { 
                Text("STOP", fontSize = 10.sp) 
            }
        }
    }
}

@Composable
fun SecuenciaAutomaticaCard(
    isRunning: Boolean, 
    delayMultiplier: Float = 1.0f,
    onMultiplierChange: (Float) -> Unit = {},
    onStartClick: () -> Unit
) {
    IndustrialCard(titulo = "Secuencia", icono = Icons.Default.AutoMode) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onStartClick,
                enabled = !isRunning,
                modifier = Modifier.fillMaxWidth().height(40.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) Color.Gray else Color(0xFF4CAF50)
                )
            ) {
                Icon(
                    if (isRunning) Icons.Default.HourglassBottom else Icons.Default.PlayArrow, 
                    null, 
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(if (isRunning) "EJECUTANDO..." else "INICIAR SECUENCIA", fontSize = 12.sp)
            }
            
            if (!isRunning) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Velocidad:", color = Color.Gray, fontSize = 10.sp)
                    Slider(
                        value = delayMultiplier,
                        onValueChange = onMultiplierChange,
                        valueRange = 0.5f..2.0f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = IndustrialTheme.Primario,
                            activeTrackColor = IndustrialTheme.Primario
                        )
                    )
                    Text("${(1/delayMultiplier).format(1)}x", color = Color.White, fontSize = 10.sp)
                }
            }
        }
    }
}

// Extensión simple para formatear decimales
fun Float.format(digits: Int) = "%.${digits}f".format(this)

@Composable
fun ProgramasCard(onProgramClick: (String) -> Unit) {
    IndustrialCard(titulo = "Programas Directos", icono = Icons.AutoMirrored.Filled.ListAlt) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val programs = listOf("SR1", "SR2", "SR3", "SR4")
            programs.forEach { p ->
                OutlinedButton(
                    onClick = { onProgramClick(p) },
                    modifier = Modifier.weight(1f).height(32.dp),
                    contentPadding = PaddingValues(0.dp),
                    border = BorderStroke(0.5.dp, Color.Gray)
                ) {
                    Text(p, fontSize = 10.sp, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun SeccionLog(logs: List<String>, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    
    // Auto-scroll automático al final cuando llega un nuevo log
    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.size - 1)
        }
    }

    IndustrialCard(titulo = "Log de Operaciones", icono = Icons.Default.History) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(Color(0xFF0A0A0A), RoundedCornerShape(4.dp))
                .padding(6.dp)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize()
            ) {
                items(logs.size) { index ->
                    Text(
                        logs[index],
                        color = if (logs[index].contains("✗") || logs[index].contains("Error")) Color.Red 
                                else if (logs[index].contains("✓")) Color.Cyan 
                                else Color.Green,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ProgramRow(nombre: String, descripcion: String) {
    // Mantengo la estructura por si se usa en vertical, pero en horizontal usaremos botones compactos
}

@ComposePreview(showBackground = true, device = "spec:width=411dp,height=891dp,orientation=portrait", showSystemUi = true)
@Composable
fun RobotControlPortraitPreview() {
    val viewModel = RobotViewModel(com.example.robotqc.bluetooth.BluetoothManager(null), null)
    RobotControlContent(
        viewModel = viewModel,
        hasCameraPermission = true,
        onRequestCameraPermission = {}
    )
}

@ComposePreview(showBackground = true, device = "spec:width=891dp,height=411dp,orientation=landscape", showSystemUi = true)
@Composable
fun RobotControlLandscapePreview() {
    val viewModel = RobotViewModel(com.example.robotqc.bluetooth.BluetoothManager(null), null)
    RobotControlContent(
        viewModel = viewModel,
        hasCameraPermission = true,
        onRequestCameraPermission = {}
    )
}
