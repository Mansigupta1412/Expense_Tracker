package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import android.widget.Toast
import com.example.data.ExpenseRepository
import com.example.data.TransactionEntity
import com.example.engine.SmsParserEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            try {
                val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
                val fullBodyBuilder = StringBuilder()
                var sender = ""

                for (msg in messages) {
                    sender = msg.displayOriginatingAddress ?: sender
                    fullBodyBuilder.append(msg.displayMessageBody)
                }

                val fullBody = fullBodyBuilder.toString()
                Log.d("SmsBroadcastReceiver", "SMS received from $sender: $fullBody")

                val parsed = SmsParserEngine.parseSms(fullBody)
                if (parsed.isValid && parsed.amount > 0) {
                    val repo = ExpenseRepository.getInstance(context)
                    CoroutineScope(Dispatchers.IO).launch {
                        val entity = TransactionEntity(
                            title = parsed.title,
                            merchant = parsed.merchant,
                            amount = parsed.amount,
                            type = parsed.type,
                            category = parsed.category,
                            date = parsed.date,
                            bank = parsed.bank,
                            rawSms = fullBody,
                            isAnomaly = parsed.isAnomaly
                        )
                        repo.addTransaction(entity)
                        Log.d("SmsBroadcastReceiver", "Auto-recorded transaction: ₹${parsed.amount} to ${parsed.merchant}")
                    }
                }
            } catch (e: Exception) {
                Log.e("SmsBroadcastReceiver", "Error processing incoming SMS", e)
            }
        }
    }
}
