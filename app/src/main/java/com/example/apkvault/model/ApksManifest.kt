package com.example.apkvault.model

import org.json.JSONArray
import org.json.JSONObject

data class ApksManifest(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val backupType: String = "split_apk",
    val createdAt: String,
    val files: List<String>,
    val device: DeviceInfo
) {
    fun toJsonString(): String {
        val json = JSONObject()
        json.put("appName", appName)
        json.put("packageName", packageName)
        json.put("versionName", versionName)
        json.put("versionCode", versionCode)
        json.put("backupType", backupType)
        json.put("createdAt", createdAt)
        
        val filesArray = JSONArray()
        files.forEach { filesArray.put(it) }
        json.put("files", filesArray)
        
        val deviceJson = JSONObject()
        deviceJson.put("sdk", device.sdk)
        
        val abisArray = JSONArray()
        device.abis.forEach { abisArray.put(it) }
        deviceJson.put("abis", abisArray)
        
        deviceJson.put("density", device.density)
        deviceJson.put("locale", device.locale)
        json.put("device", deviceJson)
        
        return json.toString(2)
    }

    companion object {
        fun fromJsonString(jsonStr: String): ApksManifest {
            val json = JSONObject(jsonStr)
            val appName = json.getString("appName")
            val packageName = json.getString("packageName")
            val versionName = json.getString("versionName")
            val versionCode = json.getLong("versionCode")
            val backupType = json.optString("backupType", "split_apk")
            val createdAt = json.getString("createdAt")
            
            val filesArray = json.getJSONArray("files")
            val filesList = mutableListOf<String>()
            for (i in 0 until filesArray.length()) {
                filesList.add(filesArray.getString(i))
            }
            
            val deviceJson = json.getJSONObject("device")
            val sdk = deviceJson.getInt("sdk")
            
            val abisArray = deviceJson.getJSONArray("abis")
            val abisList = mutableListOf<String>()
            for (i in 0 until abisArray.length()) {
                abisList.add(abisArray.getString(i))
            }
            
            val density = deviceJson.optString("density", "")
            val locale = deviceJson.optString("locale", "")
            
            return ApksManifest(
                appName = appName,
                packageName = packageName,
                versionName = versionName,
                versionCode = versionCode,
                backupType = backupType,
                createdAt = createdAt,
                files = filesList,
                device = DeviceInfo(sdk, abisList, density, locale)
            )
        }
    }
}

data class DeviceInfo(
    val sdk: Int,
    val abis: List<String>,
    val density: String,
    val locale: String
)
