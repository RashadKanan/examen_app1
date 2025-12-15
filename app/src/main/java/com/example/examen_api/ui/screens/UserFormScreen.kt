package com.example.examen_api.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import android.net.Uri
import java.io.File
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.examen_api.data.model.UserRequest
import com.example.examen_api.ui.viewmodel.UserViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserFormScreen(
    userId: Int? = null,
    viewModel: UserViewModel,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    
    val context = LocalContext.current
    
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        imageUri = uri
    }
    
    // Validations logic
    val nameError = name.isNotEmpty() && (name.length < 3 || name.length > 50 || !name.all { it.isLetter() || it.isWhitespace() })
    val emailError = email.isNotEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    val phoneError = phone.isNotEmpty() && (phone.length != 10 || !phone.all { it.isDigit() })

    // Load data if editing
    LaunchedEffect(userId) {
        if (userId != null) {
            viewModel.getUser(userId)
        }
    }
    
    // Update state when currentUser changes (only if editing)
    LaunchedEffect(viewModel.currentUser) {
        if (userId != null && viewModel.currentUser != null && viewModel.currentUser!!.id == userId) {
            name = viewModel.currentUser!!.name
            email = viewModel.currentUser!!.email
            phone = viewModel.currentUser!!.phone ?: ""
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        if (userId == null) "Nuevo Contacto" else "Editar Contacto",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        @Suppress("DEPRECATION")
                        Icon(Icons.Default.ArrowBack, "Atrás", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // iOS Contact Poster Style Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp) // Tall poster look
                    .background(MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Large Circular Avatar Picker
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .clip(CircleShape)
                            .background(Color.LightGray.copy(alpha = 0.3f))
                            .clickable { launcher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (imageUri != null) {
                            val bitmap = remember(imageUri) {
                                try {
                                    context.contentResolver.openInputStream(imageUri!!)?.use {
                                        BitmapFactory.decodeStream(it)
                                    }?.asImageBitmap()
                                } catch (e: Exception) {
                                    null
                                }
                            }
                            
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "Foto de portada",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        } else if (userId != null && viewModel.currentUser?.image != null) {
                             val imageUrl = viewModel.currentUser!!.image!!.let { url ->
                                if (url.contains("localhost") || url.contains("127.0.0.1")) {
                                    url.replace("localhost", "10.0.2.2").replace("127.0.0.1", "10.0.2.2")
                                } else {
                                    url
                                }
                            }
                            coil.compose.AsyncImage(
                                model = imageUrl,
                                contentDescription = "Foto actual",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.Person, 
                                    contentDescription = null, 
                                    modifier = Modifier.size(80.dp),
                                    tint = Color.White.copy(alpha = 0.7f)
                                )
                                Text(
                                    "Agregar Foto",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // Name directly on poster
                    Text(
                        text = if (name.isEmpty()) "Nombre" else name,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // Simple Form Fields (Minimalist)
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Name Input with transparent/minimal looking
                // Name Field
                OutlinedTextField(
                    value = name,
                    onValueChange = { input -> 
                        // Allow only letters and whitespace. Block emojis/numbers.
                        if (input.length <= 50 && input.all { it.isLetter() || it.isWhitespace() }) {
                            name = input
                        }
                    },
                    label = { Text("Nombre") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    isError = nameError,
                    singleLine = true
                )

                // Email Field
                OutlinedTextField(
                    value = email,
                    onValueChange = { input -> 
                        // Block spaces and potential emoji ranges loosely (ascii check for simplicity or standard char)
                        if (input.all { it.code < 1000 && !it.isWhitespace() }) {
                             email = input
                        }
                    },
                    label = { Text("Correo") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                        
                // Phone Field
                OutlinedTextField(
                    value = phone,
                    onValueChange = { input -> 
                        if (input.all { it.isDigit() } && input.length <= 10) phone = input
                    },
                    label = { Text("Móvil") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    isError = phoneError,
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(24.dp))

                if (viewModel.errorMessage != null) {
                    Text(
                        text = viewModel.errorMessage ?: "",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }

                Button(
                    onClick = {
                        if (userId == null) {
                            val file = imageUri?.let { uri ->
                                createTmpFileFromUri(context, uri, "profile_image")
                            }
                            viewModel.createUser(name, email, phone, file) { 
                                android.widget.Toast.makeText(context, "Listo", android.widget.Toast.LENGTH_SHORT).show()
                                onBack() 
                            }
                        } else {
                            val file = imageUri?.let { uri ->
                                createTmpFileFromUri(context, uri, "profile_image_update")
                            }
                            viewModel.updateUser(userId, name, email, phone, file) { 
                                android.widget.Toast.makeText(context, "Actualizado", android.widget.Toast.LENGTH_SHORT).show()
                                onBack() 
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    enabled = name.isNotEmpty() && !nameError && 
                              email.isNotEmpty() && !emailError && 
                              phone.isNotEmpty() && !phoneError && !viewModel.isLoading
                ) {
                    if (viewModel.isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text(
                            text = if (userId == null) "Guardar" else "Actualizar",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

fun createTmpFileFromUri(context: Context, uri: Uri, fileName: String): File? {
    return try {
        val mimeType = context.contentResolver.getType(uri)
        val extension = when {
            mimeType?.contains("png") == true -> ".png"
            mimeType?.contains("gif") == true -> ".gif"
            else -> ".jpg"
        }
        
        val stream = context.contentResolver.openInputStream(uri)
        val file = File.createTempFile(fileName, extension, context.cacheDir)
        stream?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        file
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
