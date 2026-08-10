package com.example.wardround.sdk

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.vision.headset.sdk.enums.GaiaConnectStatus

object VHOHeadsetConnectHelper {

    const val AUTO_NAME_PREFIX = "iFLYBUDS"

    data class BondedDevice(
        val name: String,
        val mac: String,
        val autoMatchByPrefix: Boolean
    )

    fun hasBluetoothPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
        }
        return true
    }

    @SuppressLint("MissingPermission")
    fun listBondedDevices(context: Context): List<BondedDevice> {
        if (!hasBluetoothPermission(context)) return emptyList()
        val adapter = bluetoothAdapter(context) ?: return emptyList()
        if (!adapter.isEnabled) return emptyList()
        return adapter.bondedDevices
            .orEmpty()
            .map { device -> toBondedDevice(device) }
            .sortedWith(
                compareByDescending<BondedDevice> { it.autoMatchByPrefix }
                    .thenBy { it.name.lowercase() }
            )
    }

    @SuppressLint("MissingPermission")
    private fun toBondedDevice(device: BluetoothDevice): BondedDevice {
        val name = device.name?.trim().orEmpty().ifBlank { "（无名称）" }
        val mac = device.address.orEmpty()
        val autoMatchByPrefix = name.uppercase().startsWith(AUTO_NAME_PREFIX.uppercase())
        return BondedDevice(name, mac, autoMatchByPrefix)
    }

    fun bluetoothAdapter(context: Context): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    fun explainConnectChange(status: GaiaConnectStatus?, info: String?): String {
        val base = when (status) {
            GaiaConnectStatus.CONNECTING -> "连接中…"
            GaiaConnectStatus.CONNECTED -> "已连接"
            GaiaConnectStatus.CONNECT_ERROR -> "连接失败"
            GaiaConnectStatus.DISCONNECTED -> "已断开"
            GaiaConnectStatus.DISCONNECTING -> "断开中…"
            null -> "（无状态）"
            else -> status.name
        }
        if (status != GaiaConnectStatus.CONNECT_ERROR) return base
        return "$base — ${explainErrorCode(info)}"
    }

    fun explainErrorCode(info: String?): String {
        if (info.isNullOrBlank()) return "（无错误码）"
        return when (info) {
            "600001" -> "600001 经典蓝牙未就绪（系统未配对或经典链路未建立）"
            "600002" -> "600002 连接超时（距离远/在盒内/被占用/系统蓝牙占通道）"
            "600003" -> "600003 SN校验失败（耳机型号或固件与SDK不匹配）"
            "600004" -> "600004 未知连接错误"
            else -> "$info 设备侧自定义错误"
        }
    }
}