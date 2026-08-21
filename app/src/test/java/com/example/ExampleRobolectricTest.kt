package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.SmsParserEngine
import com.example.engine.OcrEngine
import com.example.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Smart AI Tracker", appName)
  }

  @Test
  fun `test bank sms parsing with swiggy and hdfc`() {
    val rawSms = "Paid Rs. 1,450.00 to Swiggy UPI id swiggy@icici on 19-Aug-2026 ref 49201948 from HDFC A/c xx4921."
    val result = SmsParserEngine.parseSms(rawSms)
    assertTrue(result.isValid)
    assertEquals(1450.0, result.amount, 0.01)
    assertEquals(TransactionType.EXPENSE, result.type)
    assertEquals("Food", result.category)
    assertEquals("HDFC Bank", result.bank)
    assertEquals(false, result.isAnomaly)
  }

  @Test
  fun `test high value anomaly detection threshold`() {
    val highValSms = "Debited INR 45,000.00 from ICICI Credit Card xx8021 at Apple Store BKC Mumbai on 18-Aug-2026."
    val result = SmsParserEngine.parseSms(highValSms)
    assertTrue(result.isValid)
    assertEquals(45000.0, result.amount, 0.01)
    assertEquals(true, result.isAnomaly)
  }

  @Test
  fun `test receipt ocr multi-currency conversion`() {
    val usdRate = OcrEngine.getRate("USD")
    assertEquals(86.50, usdRate, 0.01)
    val parsed = OcrEngine.parseReceiptText("STARBUCKS COFFEE\nTOTAL: $24.50\nDate: 18-Aug-2026", "USD")
    assertEquals(24.50, parsed.totalAmount, 0.01)
    assertEquals(24.50 * 86.50, parsed.convertedAmountInr, 0.01)
    assertEquals("Food", parsed.category)
  }

  @Test
  fun `test camera scanned receipt parsing`() {
    val scannedText = "WALMART SUPERCENTER\nSTORE #1234\nGROCERIES 45.20\nTAX 3.80\nTOTAL $49.00\nDATE 15/08/2026"
    val parsed = OcrEngine.parseReceiptText(scannedText, "USD")
    assertEquals(49.00, parsed.totalAmount, 0.01)
    assertEquals("WALMART SUPERCENTER", parsed.merchantName)
    assertEquals("Shopping", parsed.category)
  }

  @Test
  fun `test voice expense parsing in hindi and english`() {
    val speech1 = "Chai aur samosa 40 rupees cash diya"
    val parsed1 = com.example.engine.VoiceExpenseEngine.parseSpokenText(speech1)
    assertEquals(40.0, parsed1.amount, 0.01)
    assertEquals("Food", parsed1.category)
    assertEquals("Cash", parsed1.paymentMode)

    val speech2 = "Petrol 500 rs"
    val parsed2 = com.example.engine.VoiceExpenseEngine.parseSpokenText(speech2)
    assertEquals(500.0, parsed2.amount, 0.01)
    assertEquals("Travel", parsed2.category)

    val speech3 = "Paid 1250 rupees for amazon shopping"
    val parsed3 = com.example.engine.VoiceExpenseEngine.parseSpokenText(speech3)
    assertEquals(1250.0, parsed3.amount, 0.01)
    assertEquals("Shopping", parsed3.category)
  }
}
