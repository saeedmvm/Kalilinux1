package com.kalimobile.app

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private fun granted(context: Context, permission: String) =
    context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

/** Camera, microphone and sensors run only while this screen is open. */
@Composable
fun CameraScreen(modifier: Modifier) {
    ScreenList(R.string.tool_camera, modifier) {
        item { CameraSection() }
        item { MicrophoneSection() }
        item { SensorSection() }
    }
}

@Composable
private fun CameraSection() {
    val activity = LocalActivity.current as ComponentActivity
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(granted(context, Manifest.permission.CAMERA)) }
    var on by remember { mutableStateOf(false) }
    var front by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val controller = remember { LifecycleCameraController(context.applicationContext) }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = it
        on = it
        Bridge.record(context.applicationContext, "camera permission: ${if (it) "granted" else "denied"}")
    }

    if (on && allowed) {
        DisposableEffect(Unit) {
            controller.bindToLifecycle(activity)
            Bridge.record(context.applicationContext, "camera on")
            onDispose {
                controller.unbind()
                Bridge.record(context.applicationContext, "camera off")
            }
        }
    }

    Section(R.string.camera_title) {
        if (!on) {
            Button(onClick = {
                allowed = granted(context, Manifest.permission.CAMERA)
                if (allowed) on = true else permission.launch(Manifest.permission.CAMERA)
            }) { Text(stringResource(R.string.camera_start)) }
        } else {
            AndroidView(
                modifier = Modifier.fillMaxWidth().height(360.dp),
                factory = { viewContext ->
                    PreviewView(viewContext).also {
                        // A TextureView scrolls correctly inside a list.
                        it.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        it.controller = controller
                    }
                },
            )
            Row {
                Button(onClick = { takePhoto(context, controller) { message = it } }) {
                    Text(stringResource(R.string.take_photo))
                }
                TextButton(onClick = {
                    val selector = if (front) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                    try {
                        controller.cameraSelector = selector
                        front = !front
                    } catch (e: IllegalStateException) {
                        message = e.message
                    } catch (e: IllegalArgumentException) {
                        message = e.message
                    }
                }) { Text(stringResource(R.string.switch_camera)) }
                TextButton(onClick = { on = false }) { Text(stringResource(R.string.stop)) }
            }
        }
        message?.let { Text(it) }
    }
}

/** Saved through MediaStore into Pictures/KaliMobile, so no storage permission is needed. */
private fun takePhoto(context: Context, controller: LifecycleCameraController, report: (String) -> Unit) {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "kali-${System.currentTimeMillis()}.jpg")
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KaliMobile")
    }
    val options = ImageCapture.OutputFileOptions.Builder(
        context.contentResolver,
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        values,
    ).build()
    val saved = context.getString(R.string.photo_saved)
    try {
        controller.takePicture(
            options,
            context.mainExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    Bridge.record(context.applicationContext, "photo saved")
                    report(saved)
                }

                override fun onError(exception: ImageCaptureException) {
                    report(exception.message ?: "camera error")
                }
            },
        )
    } catch (e: IllegalStateException) {
        report(e.message ?: "camera is not ready")
    }
}
