package com.proyecto.petpulseia.ui.components

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proyecto.petpulseia.theme.GreenPrimary
import com.proyecto.petpulseia.theme.GreenSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun persistPetPhotoUri(context: android.content.Context, uri: Uri): String {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    } catch (_: SecurityException) {
        // GetContent URIs may not support persistable permission; still store URI string.
    }
    return uri.toString()
}

@Composable
fun rememberPetPhotoBitmap(photoUri: String?): android.graphics.Bitmap? {
    val context = LocalContext.current
    var bitmap by remember(photoUri) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(photoUri) {
        bitmap = withContext(Dispatchers.IO) {
            photoUri?.let { uriStr ->
                try {
                    context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
    return bitmap
}

@Composable
fun rememberPetPhotoPicker(onPhotoSelected: (String?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onPhotoSelected(persistPetPhotoUri(context, uri))
        }
    }
    return remember(launcher) {
        { launcher.launch(arrayOf("image/*")) }
    }
}

@Composable
fun PetPhotoAvatar(
    photoUri: String?,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    onClick: (() -> Unit)? = null,
    showAddHint: Boolean = false,
) {
    val bitmap = rememberPetPhotoBitmap(photoUri)
    val boxModifier = modifier
        .size(size)
        .clip(CircleShape)
        .background(GreenSecondary)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Foto de mascota",
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
        } else if (showAddHint) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.AddAPhoto,
                    contentDescription = "Añadir foto",
                    tint = GreenPrimary,
                    modifier = Modifier.size(size * 0.3f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Añadir foto",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenPrimary,
                )
            }
        } else {
            Icon(
                imageVector = Icons.Default.Pets,
                contentDescription = "Sin foto",
                tint = GreenPrimary,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}
