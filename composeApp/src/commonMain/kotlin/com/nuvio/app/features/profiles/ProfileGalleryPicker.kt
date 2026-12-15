package com.nuvio.app.features.profiles

import androidx.compose.runtime.Composable

@Composable
internal expect fun ProfileGalleryPicker(onImageSaved: (String) -> Unit)
