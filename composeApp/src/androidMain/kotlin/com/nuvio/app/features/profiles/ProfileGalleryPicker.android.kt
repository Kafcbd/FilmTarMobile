package com.nuvio.app.features.profiles

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@Composable
internal actual fun ProfileGalleryPicker(onImageSaved: (String) -> Unit) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            val extension = context.contentResolver.getType(uri)
                ?.substringAfter('/', "jpg")
                ?.takeIf { it.matches(Regex("[A-Za-z0-9]{2,5}")) } ?: "jpg"
            val directory = File(context.filesDir, "profile-avatars").apply { mkdirs() }
            val destination = File(directory, "avatar-${UUID.randomUUID()}.$extension")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output) }
            } ?: error("Unable to read selected image")
            Uri.fromFile(destination).toString()
        }.onSuccess(onImageSaved)
    }
    Button(onClick = { launcher.launch("image/*") }) {
        Text("Galéria megnyitása")
    }
}
