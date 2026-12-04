package com.example.safezone

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File

data class Reporte(
    val id: Long = System.currentTimeMillis(),
    val titulo: String,
    val categoria: String,
    val descripcion: String,
    val ubicacion: String,
    val fotoPath: String? = null,
    val estado: String = "Pendiente"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SafeZoneApp()
        }
    }
}

@Composable
fun SafeZoneApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("safezone", Context.MODE_PRIVATE) }

    var usuario by remember { mutableStateOf(prefs.getString("nombre", "") ?: "") }
    var telefono by remember { mutableStateOf(prefs.getString("telefono", "") ?: "") }
    var pantalla by remember {
        mutableStateOf(if (usuario.isNotBlank()) "home" else "registro")
    }

    val reportes = remember {
        mutableStateListOf(
            Reporte(
                id = 1,
                titulo = "Alumbrado público dañado",
                categoria = "Alumbrado",
                descripcion = "Una luminaria no funciona.",
                ubicacion = "Calle principal"
            ),
            Reporte(
                id = 2,
                titulo = "Acumulación de basura",
                categoria = "Limpieza",
                descripcion = "Hay basura acumulada en la vía pública.",
                ubicacion = "Parque central"
            )
        )
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF176B87),
            secondary = Color(0xFF64CCC5),
            background = Color(0xFFF3F7FA),
            surface = Color.White
        )
    ) {
        when (pantalla) {
            "registro" -> RegistroScreen(
                onContinuar = { nombre, tel ->
                    usuario = nombre
                    telefono = tel
                    prefs.edit()
                        .putString("nombre", nombre)
                        .putString("telefono", tel)
                        .apply()
                    pantalla = "home"
                }
            )

            "home" -> HomeScreen(
                usuario = usuario,
                totalReportes = reportes.size,
                onCreate = { pantalla = "create" },
                onReports = { pantalla = "reports" },
                onProfile = { pantalla = "profile" }
            )

            "create" -> CreateReportScreen(
                onSave = { nuevoReporte ->
                    reportes.add(0, nuevoReporte)
                    pantalla = "reports"
                },
                onBack = { pantalla = "home" }
            )

            "reports" -> ReportsScreen(
                reportes = reportes,
                onResolver = { reporte ->
                    val i = reportes.indexOfFirst { it.id == reporte.id }
                    if (i >= 0) {
                        reportes[i] = reporte.copy(estado = "Resuelto")
                    }
                },
                onEliminar = { reporte ->
                    reporte.fotoPath?.let { File(it).delete() }
                    reportes.remove(reporte)
                },
                onBack = { pantalla = "home" }
            )

            "profile" -> ProfileScreen(
                usuario = usuario,
                telefono = telefono,
                onCambiar = {
                    prefs.edit().clear().apply()
                    usuario = ""
                    telefono = ""
                    pantalla = "registro"
                },
                onBack = { pantalla = "home" }
            )
        }
    }
}

@Composable
fun RegistroScreen(onContinuar: (String, String) -> Unit) {
    var nombre by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "SAFEZONE",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Text("Seguridad para tu comunidad")

            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = telefono,
                onValueChange = { nuevo -> telefono = nuevo.filter { it.isDigit() } },
                label = { Text("Número de teléfono") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )

            if (error.isNotEmpty()) {
                Text(error, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    if (nombre.isNotBlank() && telefono.length >= 10) {
                        onContinuar(nombre.trim(), telefono)
                    } else {
                        error = "Escribe tu nombre y un teléfono de 10 dígitos."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Entrar")
            }
        }
    }
}

@Composable
fun HomeScreen(
    usuario: String,
    totalReportes: Int,
    onCreate: () -> Unit,
    onReports: () -> Unit,
    onProfile: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text(
            "SAFEZONE",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text("Hola, $usuario", fontSize = 25.sp, fontWeight = FontWeight.Bold)

        Text("Bienvenido a tu comunidad.")

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Reportes registrados")
                Text(
                    "$totalReportes",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text("¿Qué deseas hacer?", fontSize = 20.sp, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(12.dp))

        Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) {
            Text(" + Crear nuevo reporte")
        }

        OutlinedButton(onClick = onReports, modifier = Modifier.fillMaxWidth()) {
            Text("Consultar reportes")
        }

        OutlinedButton(onClick = onProfile, modifier = Modifier.fillMaxWidth()) {
            Text("Mi perfil")
        }
    }
}

@Composable
fun CreateReportScreen(
    onSave: (Reporte) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var titulo by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var ubicacion by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("Alumbrado") }
    var error by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    // Foto
    var fotoPath by remember { mutableStateOf<String?>(null) }
    var fotoPendiente by remember { mutableStateOf<File?>(null) }
    var fotoUri by remember { mutableStateOf<Uri?>(null) }

    val tomarFoto = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { exito ->
        if (exito) {
            fotoPath = fotoPendiente?.absolutePath
        } else {
            fotoPendiente?.delete()
        }
    }

    val categorias = listOf(
        "Alumbrado", "Limpieza", "Calles",
        "Señalamientos", "Espacios públicos", "Otros"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("Crear reporte", fontSize = 27.sp, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = titulo,
            onValueChange = { titulo = it },
            label = { Text("Título del reporte") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text("Categoría")

        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(categoria)
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                categorias.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(opcion) },
                        onClick = {
                            categoria = opcion
                            expanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            label = { Text("Descripción del problema") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = ubicacion,
            onValueChange = { ubicacion = it },
            label = { Text("Ubicación del incidente") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // ---- Foto ----
        fotoPath?.let { FotoReporte(it) }

        OutlinedButton(
            onClick = {
                val carpeta = File(context.filesDir, "fotos").apply { mkdirs() }
                val archivo = File(carpeta, "reporte_${System.currentTimeMillis()}.jpg")
                fotoPendiente = archivo
                fotoUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    archivo
                )
                tomarFoto.launch(fotoUri!!)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (fotoPath == null) "📷 Tomar foto" else "📷 Tomar otra foto")
        }

        if (error.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                if (titulo.isNotBlank() &&
                    descripcion.isNotBlank() &&
                    ubicacion.isNotBlank()
                ) {
                    onSave(
                        Reporte(
                            titulo = titulo,
                            categoria = categoria,
                            descripcion = descripcion,
                            ubicacion = ubicacion,
                            fotoPath = fotoPath
                        )
                    )
                } else {
                    error = "Completa título, descripción y ubicación."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar reporte")
        }

        TextButton(onClick = onBack) {
            Text("Cancelar")
        }
    }
}

@Composable
fun FotoReporte(path: String) {
    val bitmap = remember(path) {
        val opciones = BitmapFactory.Options().apply { inSampleSize = 4 }
        BitmapFactory.decodeFile(path, opciones)
    }

    bitmap?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = "Foto del reporte",
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun ReportsScreen(
    reportes: List<Reporte>,
    onResolver: (Reporte) -> Unit,
    onEliminar: (Reporte) -> Unit,
    onBack: () -> Unit
) {
    var reporteAEliminar by remember { mutableStateOf<Reporte?>(null) }

    val verdeFondo = Color(0xFFDFF5E1)
    val verdeTexto = Color(0xFF1B7F3B)

    reporteAEliminar?.let { reporte ->
        AlertDialog(
            onDismissRequest = { reporteAEliminar = null },
            title = { Text("Eliminar reporte") },
            text = { Text("¿Quieres eliminar \"${reporte.titulo}\" de la lista?") },
            confirmButton = {
                TextButton(onClick = {
                    onEliminar(reporte)
                    reporteAEliminar = null
                }) {
                    Text("Sí, eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { reporteAEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Text("Reportes comunitarios", fontSize = 26.sp, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(16.dp))

        if (reportes.isEmpty()) {
            Text("Todavía no hay reportes registrados.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(reportes, key = { it.id }) { reporte ->
                    val resuelto = reporte.estado == "Resuelto"

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (resuelto) verdeFondo
                            else MaterialTheme.colorScheme.surface
                        ),
                        border = if (resuelto) BorderStroke(2.dp, verdeTexto) else null
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            reporte.fotoPath?.let { FotoReporte(it) }

                            Text(
                                reporte.titulo,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )

                            Text("Categoría: ${reporte.categoria}")
                            Text("Ubicación: ${reporte.ubicacion}")
                            Text(
                                "Estado: ${reporte.estado}",
                                fontWeight = FontWeight.Bold,
                                color = if (resuelto) verdeTexto
                                else MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(reporte.descripcion)

                            Spacer(modifier = Modifier.height(8.dp))

                            if (!resuelto) {
                                Button(
                                    onClick = { onResolver(reporte) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = verdeTexto
                                    )
                                ) {
                                    Text("✔ Marcar como resuelto")
                                }
                            }

                            OutlinedButton(
                                onClick = { reporteAEliminar = reporte },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("🗑 Eliminar")
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(onClick = onBack) {
            Text("Volver al inicio")
        }
    }
}

@Composable
fun ProfileScreen(
    usuario: String,
    telefono: String,
    onCambiar: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Mi perfil", fontSize = 28.sp, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(30.dp))

        Text("Nombre: $usuario", fontSize = 18.sp)

        Spacer(modifier = Modifier.height(12.dp))

        Text("Teléfono: $telefono", fontSize = 16.sp)

        Spacer(modifier = Modifier.height(30.dp))

        Button(onClick = onCambiar, modifier = Modifier.fillMaxWidth()) {
            Text("Cambiar datos")
        }

        TextButton(onClick = onBack) {
            Text("Volver al inicio")
        }
    }
}