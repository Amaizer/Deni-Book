package com.example.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.domain.PhoneUtils

object ReminderLauncher {

    fun openWhatsApp(context: Context, rawPhone: String, message: String): Boolean {
        val waDigits = PhoneUtils.toWhatsAppWaMeDigits(rawPhone) ?: return false
        val encoded = Uri.encode(message)
        val uri = Uri.parse("https://wa.me/$waDigits?text=$encoded")

        // Prefer WhatsApp if installed, fall back to any handler (e.g., WhatsApp Business or browser).
        val specific = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(specific)
            true
        } catch (_: ActivityNotFoundException) {
            val generic = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(generic)
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }

    fun openSms(context: Context, rawPhone: String, message: String): Boolean {
        val smsAddress = PhoneUtils.toSmsAddress(rawPhone) ?: return false
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${Uri.encode(smsAddress)}")
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun copyToClipboard(context: Context, message: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Deni Book Reminder", message))
    }
}
