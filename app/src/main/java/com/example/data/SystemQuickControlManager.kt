package com.example.data

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Hardware & System Quick Toggles Manager for Kira OS Launcher 6.5 Ultimate.
 * - Real Flashlight via CameraManager.setTorchMode + TorchCallback (ZERO CAMERA permission required on Android 6+).
 * - Real active network state via ConnectivityManager (normal ACCESS_NETWORK_STATE permission).
 * - Play-policy compliant Android Settings Panels for Internet/Wi-Fi & Bluetooth.
 */
class SystemQuickControlManager(context: Context) {

    private val appContext = context.applicationContext
    private val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isFlashlightOn = MutableStateFlow(false)
    val isFlashlightOn: StateFlow<Boolean> = _isFlashlightOn.asStateFlow()

    private val _hasFlashlight = MutableStateFlow(false)
    val hasFlashlight: StateFlow<Boolean> = _hasFlashlight.asStateFlow()

    private val _isWifiConnected = MutableStateFlow(false)
    val isWifiConnected: StateFlow<Boolean> = _isWifiConnected.asStateFlow()

    private val _networkLabel = MutableStateFlow("Đang kiểm tra")
    val networkLabel: StateFlow<String> = _networkLabel.asStateFlow()

    private var torchCameraId: String? = null
    private var torchCallbackRegistered = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (torchCameraId == null || cameraId == torchCameraId) {
                _isFlashlightOn.value = enabled
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == torchCameraId) {
                _isFlashlightOn.value = false
            }
        }
    }

    init {
        discoverTorchCamera()
        registerTorchCallback()
        refreshConnectivity()
    }

    private fun discoverTorchCamera() {
        val cm = cameraManager ?: return
        runCatching {
            val ids = cm.cameraIdList
            val backWithFlash = ids.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lens = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && lens == CameraCharacteristics.LENS_FACING_BACK
            }
            val anyWithFlash = backWithFlash ?: ids.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            torchCameraId = anyWithFlash
            _hasFlashlight.value = anyWithFlash != null
        }
    }

    private fun registerTorchCallback() {
        val cm = cameraManager ?: return
        if (torchCallbackRegistered) return
        runCatching {
            cm.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
            torchCallbackRegistered = true
        }
    }

    fun toggleFlashlight(): Result<Boolean> {
        val cm = cameraManager
            ?: return Result.failure(IllegalStateException("Thiết bị không hỗ trợ điều khiển đèn pin."))
        if (torchCameraId == null) {
            discoverTorchCamera()
        }
        val camId = torchCameraId
            ?: return Result.failure(IllegalStateException("Không tìm thấy đèn Flash khả dụng trên thiết bị này."))

        val desired = !_isFlashlightOn.value
        return runCatching {
            cm.setTorchMode(camId, desired)
            _isFlashlightOn.value = desired
            desired
        }
    }

    fun refreshConnectivity() {
        val cm = connectivityManager
        if (cm == null) {
            _isWifiConnected.value = false
            _networkLabel.value = "Ngoại tuyến"
            return
        }
        runCatching {
            val network = cm.activeNetwork
            val caps = if (network != null) cm.getNetworkCapabilities(network) else null
            when {
                caps == null -> {
                    _isWifiConnected.value = false
                    _networkLabel.value = "Ngoại tuyến"
                }
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                    _isWifiConnected.value = true
                    _networkLabel.value = "Wi-Fi"
                }
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                    _isWifiConnected.value = false
                    _networkLabel.value = "4G/5G"
                }
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> {
                    _isWifiConnected.value = true
                    _networkLabel.value = "Ethernet"
                }
                else -> {
                    _isWifiConnected.value = false
                    _networkLabel.value = "Đã kết nối"
                }
            }
        }.onFailure {
            _isWifiConnected.value = false
            _networkLabel.value = "Mạng"
        }
    }

    fun openInternetPanel(): Boolean {
        return runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            } else {
                Intent(Settings.ACTION_WIFI_SETTINGS)
            }.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                appContext.startActivity(
                    Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            }.getOrDefault(false)
        }
    }

    fun openBluetoothSettings(): Boolean {
        return runCatching {
            appContext.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        }.getOrDefault(false)
    }

    fun release() {
        if (torchCallbackRegistered) {
            runCatching {
                cameraManager?.unregisterTorchCallback(torchCallback)
            }
            torchCallbackRegistered = false
        }
    }
}
