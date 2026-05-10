package com.example.robotqc.plantillas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * PLANTILLA DE DISEÑO INDUSTRIAL "CIM-DARK"
 *
 * Referencia para futuras aplicaciones.
 */
object IndustrialTheme {
    val Fondo = Color(0xFF121212)
    val Tarjeta = Color(0xFF1E1E1E)
    val Primario = Color(0xFF42A5F5)
    val Exito = Color(0xFF4CAF50)
    val Error = Color(0xFFF44336)
    val TextoPrincipal = Color.White
    val TextoSecundario = Color.Gray
    val Borde = Color.White.copy(alpha = 0.1f)

    val Esquinas = 12.dp
    val PaddingEstándar = 16.dp
}

@Composable
fun IndustrialScaffold(
    titulo: String,
    subtitulo: String,
    mostrarCabecera: Boolean = true,
    barraInferior: @Composable () -> Unit = {},
    contenido: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        containerColor = IndustrialTheme.Fondo,
        bottomBar = barraInferior,
        topBar = {
            if (mostrarCabecera) {
                Column(Modifier.padding(horizontal = IndustrialTheme.PaddingEstándar, vertical = 8.dp).statusBarsPadding()) {
                    Text(
                        titulo.uppercase(),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = IndustrialTheme.TextoPrincipal
                    )
                    Text(
                        subtitulo,
                        fontSize = 10.sp,
                        color = IndustrialTheme.Primario
                    )
                }
            }
        }
    ) { p -> contenido(p) }
}

@Composable
fun IndustrialCard(
    titulo: String,
    icono: ImageVector,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        colors = CardDefaults.cardColors(containerColor = IndustrialTheme.Tarjeta),
        border = BorderStroke(1.dp, IndustrialTheme.Borde),
        shape = RoundedCornerShape(IndustrialTheme.Esquinas)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icono, null, Modifier.size(20.dp), tint = IndustrialTheme.Primario)
                Spacer(Modifier.width(10.dp))
                Text(titulo, color = IndustrialTheme.TextoPrincipal, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp), thickness = 0.5.dp, color = Color.DarkGray)
            contenido()
        }
    }
}

@Composable
fun IndustrialStatusRow(
    label: String,
    valor: String,
    activo: Boolean = false
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).background(if (activo) IndustrialTheme.Exito else IndustrialTheme.TextoSecundario, CircleShape))
        Spacer(Modifier.width(14.dp))
        Text(label, color = IndustrialTheme.TextoPrincipal, modifier = Modifier.weight(1f), fontSize = 14.sp)
        Text(valor, color = IndustrialTheme.TextoSecundario, fontSize = 12.sp)
    }
}

@Composable
fun IndustrialActionButton(
    texto: String,
    icono: ImageVector,
    colorFondo: Color = IndustrialTheme.Primario,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colorFondo),
        shape = RoundedCornerShape(IndustrialTheme.Esquinas)
    ) {
        Icon(icono, null)
        Spacer(Modifier.width(12.dp))
        Text(texto, fontWeight = FontWeight.Bold)
    }
}
