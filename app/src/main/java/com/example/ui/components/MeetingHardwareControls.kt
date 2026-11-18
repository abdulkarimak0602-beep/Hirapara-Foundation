package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

private const val TAG = "MeetingHardware"

@Composable
fun LiveCameraPreview(
  useFrontCamera: Boolean,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val previewView =
    remember(context) {
      PreviewView(context).apply {
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        scaleType = PreviewView.ScaleType.FILL_CENTER
      }
    }

  DisposableEffect(lifecycleOwner, useFrontCamera, previewView) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    var boundProvider: ProcessCameraProvider? = null
    val executor = ContextCompat.getMainExecutor(context)

    cameraProviderFuture.addListener(
      {
        runCatching {
            val provider = cameraProviderFuture.get()
            boundProvider = provider
            val preview =
              Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
              }
            val preferred =
              if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
              else CameraSelector.DEFAULT_BACK_CAMERA
            val fallback =
              if (useFrontCamera) CameraSelector.DEFAULT_BACK_CAMERA
              else CameraSelector.DEFAULT_FRONT_CAMERA
            val selector =
              when {
                provider.hasCamera(preferred) -> preferred
                provider.hasCamera(fallback) -> fallback
                else -> return@runCatching
              }
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, selector, preview)
          }
          .onFailure { e -> Log.w(TAG, "CameraX bind failed", e) }
      },
      executor,
    )

    onDispose {
      runCatching { boundProvider?.unbindAll() }
    }
  }

  AndroidView(
    factory = { previewView },
    modifier = modifier.fillMaxSize(),
  )
}

@SuppressLint("MissingPermission")
@Composable
fun rememberLiveAudioLevel(
  isMicActive: Boolean,
  hasAudioPermission: Boolean,
): Float {
  var audioLevel by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(isMicActive, hasAudioPermission) {
    if (!isMicActive || !hasAudioPermission) {
      audioLevel = 0f
      return@LaunchedEffect
    }

    withContext(Dispatchers.IO) {
      val sampleRate = 16_000
      val channelConfig = AudioFormat.CHANNEL_IN_MONO
      val audioFormat = AudioFormat.ENCODING_PCM_16BIT
      val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
      if (minBuf <= 0) {
        audioLevel = 0f
        return@withContext
      }

      var recorder: AudioRecord? = null
      try {
        recorder =
          AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            sampleRate,
            channelConfig,
            audioFormat,
            minBuf.coerceAtLeast(2048),
          )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
          audioLevel = 0f
          return@withContext
        }
        recorder.startRecording()
        val buffer = ShortArray(1024)
        while (isActive) {
          val readCount = recorder.read(buffer, 0, buffer.size)
          if (readCount > 0) {
            var sumSq = 0.0
            for (i in 0 until readCount) {
              val v = buffer[i].toDouble()
              sumSq += v * v
            }
            val rms = sqrt(sumSq / readCount)
            val normalized = (rms / 6500.0).toFloat().coerceIn(0f, 1f)
            audioLevel = normalized
          }
        }
      } catch (e: Exception) {
        Log.w(TAG, "AudioRecord capture error", e)
        audioLevel = 0f
      } finally {
        runCatching {
          if (recorder?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
            recorder.stop()
          }
          recorder?.release()
        }
        audioLevel = 0f
      }
    }
  }

  return audioLevel
}

object MeetingAudioRouter {
  @Suppress("DEPRECATION")
  fun applyAudioRoute(context: Context, speakerOn: Boolean) {
    runCatching {
      val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
      am.mode = AudioManager.MODE_IN_COMMUNICATION
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (speakerOn) {
          val speaker =
            am.availableCommunicationDevices.firstOrNull {
              it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            }
          if (speaker != null) {
            am.setCommunicationDevice(speaker)
          } else {
            am.isSpeakerphoneOn = true
          }
        } else {
          am.clearCommunicationDevice()
          am.isSpeakerphoneOn = false
        }
      } else {
        am.isSpeakerphoneOn = speakerOn
      }
    }
  }

  @Suppress("DEPRECATION")
  fun resetAudioRoute(context: Context) {
    runCatching {
      val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        am.clearCommunicationDevice()
      }
      am.isSpeakerphoneOn = false
      am.mode = AudioManager.MODE_NORMAL
    }
  }
}
