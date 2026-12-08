package dev.andrei.alauncher.data.torch

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Turns the flashlight on/off via [CameraManager.setTorchMode] (no CAMERA permission needed)
 * and mirrors the real torch state, so the button stays right when the torch is toggled
 * from Quick Settings or another app.
 */
class TorchController(context: Context) {

    private val cameraManager = context.getSystemService(CameraManager::class.java)

    /** Back-facing camera with a flash unit, or null if the device has none. */
    private val cameraId: String? = runCatching {
        cameraManager.cameraIdList.firstOrNull { id ->
            val c = cameraManager.getCameraCharacteristics(id)
            c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    val isAvailable: Boolean get() = cameraId != null

    private val _isOn = MutableStateFlow(false)
    val isOn: StateFlow<Boolean> = _isOn.asStateFlow()

    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id == cameraId) _isOn.value = enabled
        }
        override fun onTorchModeUnavailable(id: String) {
            // Camera in use by another app: torch is off and can't be toggled right now.
            if (id == cameraId) _isOn.value = false
        }
    }

    init {
        if (cameraId != null) cameraManager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
    }

    /** Returns false if the torch couldn't be toggled (no flash, or camera busy). */
    fun toggle(): Boolean {
        val id = cameraId ?: return false
        return runCatching { cameraManager.setTorchMode(id, !_isOn.value) }.isSuccess
    }
}
