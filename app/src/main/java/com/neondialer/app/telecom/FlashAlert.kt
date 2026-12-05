package com.neondialer.app.telecom

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper

/**
 * Blinks the camera torch while a call is ringing (setting "Flash alert"). Uses
 * CameraManager.setTorchMode, which needs no CAMERA permission. Stops as soon as no call is
 * ringing any more (answered, declined, missed) and never leaves the torch on.
 */
object FlashAlert {
    private val handler = Handler(Looper.getMainLooper())
    private var cameraId: String? = null
    private var manager: CameraManager? = null
    private var running = false
    private var on = false
    private var available = true

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeUnavailable(id: String) { if (id == cameraId) available = false }
        override fun onTorchModeChanged(id: String, enabled: Boolean) { if (id == cameraId) available = true }
    }

    private fun findTorch(cm: CameraManager): String? = runCatching {
        cm.cameraIdList.firstOrNull { id ->
            val c = cm.getCameraCharacteristics(id)
            c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: cm.cameraIdList.firstOrNull { id -> cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
    }.getOrNull()

    fun hasFlash(context: Context): Boolean {
        val cm = context.getSystemService(CameraManager::class.java) ?: return false
        return findTorch(cm) != null
    }

    private val blink = object : Runnable {
        override fun run() {
            if (!running) return
            val id = cameraId ?: return
            on = !on
            val ok = runCatching { manager?.setTorchMode(id, on) }.isSuccess
            if (!ok || !available) { on = false }
            handler.postDelayed(this, if (on) 220L else 380L)
        }
    }

    fun start(context: Context) {
        if (running) return
        val cm = context.applicationContext.getSystemService(CameraManager::class.java) ?: return
        val id = findTorch(cm) ?: return
        manager = cm
        cameraId = id
        runCatching { cm.registerTorchCallback(torchCallback, handler) }
        running = true
        on = false
        handler.post(blink)
    }

    fun stop() {
        if (!running) return
        running = false
        handler.removeCallbacks(blink)
        val id = cameraId
        if (id != null && on) runCatching { manager?.setTorchMode(id, false) }
        on = false
        runCatching { manager?.unregisterTorchCallback(torchCallback) }
    }
}
