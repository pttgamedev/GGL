package com.ggl.girlguylove.share

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

object SmsShareHelper {
    /**
     * Opens the Android Share Sheet (WhatsApp, SMS, Telegram, Signal, etc.)
     * with a pre-filled text body. Requires zero extra permissions.
     */
    fun shareMessage(context: Context, messageBody: String, chooserTitle: String? = null) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, messageBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    /**
     * Opens the device's default SMS app with a pre-filled message body.
     * Requires zero SMS permissions. Falls back to the generic share sheet if no SMS app exists.
     */
    fun openSmsComposer(context: Context, messageBody: String) {
        val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = "smsto:".toUri()
            putExtra("sms_body", messageBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val canHandleSms = smsIntent.resolveActivity(context.packageManager) != null
        if (canHandleSms) {
            context.startActivity(smsIntent)
            return
        }
        shareMessage(context, messageBody)
    }
}
