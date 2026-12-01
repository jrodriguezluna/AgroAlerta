package com.example.agroalerta.ui.register

import android.util.Patterns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.agroalerta.data.local.Rol
import com.example.agroalerta.data.local.etiqueta
import com.example.agroalerta.ui.auth.AuthViewModel

private val TELEFONO_PATTERN = Regex("^\\+?\\d{8,15}$")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    onRegisterOk: () -> Unit,
    onVolver: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    var nombre by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var rol by remember { mutableStateOf(Rol.TECNICO) }
    val cargando by authViewModel.cargando.collectAsState()
    val error by authViewModel.error.collectAsState()
    val eventoExito by authViewModel.eventoExito.collectAsState()

    LaunchedEffect(eventoExito) {
        if (eventoExito != null) {
            authViewModel.consumirEventoExito()
            onRegisterOk()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Crear cuenta") },
                navigationIcon = {
                    TextButton(onClick = onVolver, enabled = !cargando) {
                        Text("Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(24.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it; authViewModel.limpiarError() },
                label = { Text("Nombre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; authViewModel.limpiarError() },
                label = { Text("Correo") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = telefono,
                onValueChange = { telefono = it; authViewModel.limpiarError() },
                label = { Text("Teléfono") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; authViewModel.limpiarError() },
                label = { Text("Contraseña (mínimo 6 caracteres)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirmar,
                onValueChange = { confirmar = it; authViewModel.limpiarError() },
                label = { Text("Confirmar contraseña") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Rol", style = MaterialTheme.typography.labelLarge)
            Rol.entries.forEach { opcion ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = rol == opcion,
                        onClick = {
                            rol = opcion
                            authViewModel.limpiarError()
                        },
                        enabled = !cargando
                    )
                    Text(opcion.etiqueta)
                }
            }

            AnimatedVisibility(visible = error != null) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val emailLimpio = email.trim().lowercase()
                    when {
                        nombre.isBlank() || emailLimpio.isBlank() || telefono.isBlank()
                            || password.isBlank() ->
                            authViewModel.mostrarError("Completa todos los campos")
                        !Patterns.EMAIL_ADDRESS.matcher(emailLimpio).matches() ->
                            authViewModel.mostrarError("El correo no es válido")
                        !TELEFONO_PATTERN.matches(telefono.trim()) ->
                            authViewModel.mostrarError("El teléfono no es válido")
                        password.length < 6 ->
                            authViewModel.mostrarError("La contraseña debe tener al menos 6 caracteres")
                        password != confirmar ->
                            authViewModel.mostrarError("Las contraseñas no coinciden")
                        else -> authViewModel.registro(
                            nombre = nombre,
                            email = emailLimpio,
                            password = password,
                            telefono = telefono.trim(),
                            rol = rol
                        )
                    }
                },
                enabled = !cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (cargando) "Registrando…" else "Registrarme")
            }
        }
    }
}
