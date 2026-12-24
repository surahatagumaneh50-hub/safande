package com.example.keyboard

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager

data class KeyboardSystemStatus(
    val isEnabled: Boolean,
    val isDefaultSelected: Boolean
)

object KeyboardStatusHelper {
    fun getStatus(context: Context): KeyboardSystemStatus {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            ?: return KeyboardSystemStatus(isEnabled = false, isDefaultSelected = false)

        val packageName = context.packageName
        val serviceClass = SoninkeKeyboardService::class.java.name
        val expectedId = "$packageName/$serviceClass"

        val isEnabled = imm.enabledInputMethodList.any { info ->
            info.packageName == packageName && (info.serviceName == serviceClass || info.id == expectedId)
        }

        val defaultIme = try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        } catch (_: Exception) {
            null
        }
        val isDefault = defaultIme == expectedId ||
            (defaultIme?.startsWith("$packageName/") == true && defaultIme.endsWith("SoninkeKeyboardService"))

        return KeyboardSystemStatus(
            isEnabled = isEnabled,
            isDefaultSelected = isDefault
        )
    }

    fun openInputMethodSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun showInputMethodPicker(context: Context): Boolean {
        return try {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                ?: return false
            imm.showInputMethodPicker()
            true
        } catch (_: Exception) {
            false
        }
    }
}
