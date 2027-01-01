package com.example.domain

import com.example.data.AppLanguage

object ReminderFormatter {

    /**
     * Generates a short, warm, polite reminder message with no threats or shaming.
     */
    fun buildPoliteReminder(
        customerName: String,
        balanceCents: Long,
        dueDateEpochDay: Long?,
        language: AppLanguage,
    ): String {
        val name = customerName.trim().ifEmpty {
            if (language == AppLanguage.SW) "rafiki" else "friend"
        }
        val balance = MoneyUtils.formatKsh(balanceCents)
        val dueText = dueDateEpochDay?.let { DateUtils.formatShortDate(it, language) }

        return when (language) {
            AppLanguage.EN -> {
                if (dueText != null) {
                    "Hello $name, I hope you are doing well. This is a friendly reminder about your balance of $balance at my shop, due on $dueText. Kindly let me know when it is convenient to settle. Thank you very much!"
                } else {
                    "Hello $name, I hope you are doing well. This is a friendly reminder about your balance of $balance at my shop. Kindly let me know when it is convenient to settle. Thank you very much!"
                }
            }
            AppLanguage.SW -> {
                if (dueText != null) {
                    "Habari $name, natumai uko salama. Hii ni kukumbusha kwa heshima kuhusu salio lako la $balance dukani kwangu, tarehe ya malipo ni $dueText. Tafadhali nijulishe ukipata nafasi ya kulipa. Asante sana!"
                } else {
                    "Habari $name, natumai uko salama. Hii ni kukumbusha kwa heshima kuhusu salio lako la $balance dukani kwangu. Tafadhali nijulishe ukipata nafasi ya kulipa. Asante sana!"
                }
            }
        }
    }
}
