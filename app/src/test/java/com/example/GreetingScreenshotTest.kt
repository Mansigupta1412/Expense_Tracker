package com.example

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.ui.components.FintechHeaderMetrics
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MetricSummary
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun greeting_screenshot() {
    composeTestRule.setContent {
      MyApplicationTheme {
        FintechHeaderMetrics(
          metrics = MetricSummary(
            totalIncome = 95000.0,
            totalExpense = 52000.0,
            netBalance = 43000.0,
            totalBudgetLimit = 60000.0,
            budgetSpendPercent = 0.86f,
            activeSubscriptionsCount = 5,
            monthlySubscriptionCost = 6927.0,
            anomalyCount = 1,
            anomalyTotalAmount = 45000.0
          )
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
