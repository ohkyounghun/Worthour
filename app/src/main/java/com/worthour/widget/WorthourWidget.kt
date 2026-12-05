package com.worthour.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.worthour.MainActivity
import com.worthour.R
import com.worthour.data.AppDatabase
import com.worthour.data.ExchangeRateRepository
import com.worthour.data.SubscriptionCalculator
import com.worthour.data.SubscriptionRepository
import com.worthour.ui.home.SubscriptionLogoMapper
import com.worthour.ui.home.UpcomingPaymentItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class WorthourWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val database = AppDatabase.getDatabase(context)
        val repository = SubscriptionRepository(database.subscriptionDao())
        val exchangeRateRepo = ExchangeRateRepository(context)

        provideContent {
            val subscriptions by repository.getAllSubscriptions().collectAsState(initial = emptyList())
            val today = LocalDate.now()
            val monthName = remember(today) {
                today.format(DateTimeFormatter.ofPattern("MMMM", Locale.US)).uppercase(Locale.US)
            }
            val rate = exchangeRateRepo.getSavedUsdToKrwRate()
            val totalMonthlySpendingText = SubscriptionCalculator.calculateMonthlyTotalText(subscriptions, today, rate)
            val upcoming = SubscriptionCalculator.findUpcomingPayment(subscriptions, today)

            WidgetContent(
                context = context,
                monthName = monthName,
                totalMonthlySpendingText = totalMonthlySpendingText,
                upcoming = upcoming
            )
        }
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        monthName: String,
        totalMonthlySpendingText: String,
        upcoming: UpcomingPaymentItem?
    ) {
        val backgroundColor = ColorProvider(day = Color.White, night = Color.White)
        val primaryTextColor = ColorProvider(day = Color(0xFF1E1B4B), night = Color(0xFF1E1B4B))
        val secondaryTextColor = ColorProvider(day = Color(0xFF6B7280), night = Color(0xFF6B7280))
        val accentColor = ColorProvider(day = Color(0xFF4F46E5), night = Color(0xFF4F46E5))
        val badgeBgColor = ColorProvider(day = Color(0xFFEEF2FF), night = Color(0xFFEEF2FF))
        val dividerColor = ColorProvider(day = Color(0xFFE5E7EB), night = Color(0xFFE5E7EB))

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(18.dp)
                .background(backgroundColor)
                .padding(16.dp)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            Column(
                modifier = GlanceModifier.fillMaxSize()
            ) {
                // Header Row: Logo, Title, Month Name
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            provider = ImageProvider(R.mipmap.ic_launcher_round),
                            contentDescription = "Logo",
                            modifier = GlanceModifier.size(22.dp)
                        )
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Text(
                            text = "Worthour",
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                        )
                    }

                    Spacer(modifier = GlanceModifier.defaultWeight())

                    Text(
                        text = monthName,
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = secondaryTextColor
                        )
                    )
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                // Monthly Spending Section
                Text(
                    text = "Monthly Spending",
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = secondaryTextColor
                    )
                )

                Text(
                    text = totalMonthlySpendingText,
                    style = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )
                )

                Spacer(modifier = GlanceModifier.defaultWeight())

                // Divider line
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(dividerColor)
                ) {}

                Spacer(modifier = GlanceModifier.height(8.dp))

                // Next Payment Row
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (upcoming != null) {
                        val subName = upcoming.subscription.name
                        val logoResId = SubscriptionLogoMapper.getLogoResId(context, subName)

                        if (logoResId != null) {
                            Image(
                                provider = ImageProvider(logoResId),
                                contentDescription = subName,
                                modifier = GlanceModifier
                                    .size(28.dp)
                                    .cornerRadius(8.dp)
                            )
                        } else {
                            val normalized = subName.lowercase()
                            val (bgColor, textColor, label) = when {
                                normalized.contains("netflix") -> Triple(
                                    ColorProvider(day = Color(0xFF141414), night = Color(0xFF141414)),
                                    ColorProvider(day = Color(0xFFE50914), night = Color(0xFFE50914)),
                                    "N"
                                )
                                normalized.contains("youtube") -> Triple(
                                    ColorProvider(day = Color(0xFFFFEBEB), night = Color(0xFFFFEBEB)),
                                    ColorProvider(day = Color(0xFFFF0000), night = Color(0xFFFF0000)),
                                    "▶"
                                )
                                normalized.contains("spotify") -> Triple(
                                    ColorProvider(day = Color(0xFF1DB954), night = Color(0xFF1DB954)),
                                    ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFFFFFFFF)),
                                    "S"
                                )
                                normalized.contains("disney") -> Triple(
                                    ColorProvider(day = Color(0xFF113CCF), night = Color(0xFF113CCF)),
                                    ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFFFFFFFF)),
                                    "D+"
                                )
                                else -> Triple(
                                    ColorProvider(day = Color(0xFFEEF2FF), night = Color(0xFFEEF2FF)),
                                    ColorProvider(day = Color(0xFF4F46E5), night = Color(0xFF4F46E5)),
                                    subName.take(1).uppercase()
                                )
                            }

                            Box(
                                modifier = GlanceModifier
                                    .size(28.dp)
                                    .cornerRadius(8.dp)
                                    .background(bgColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                )
                            }
                        }

                        Spacer(modifier = GlanceModifier.width(8.dp))
                    }

                    Column(
                        modifier = GlanceModifier.defaultWeight()
                    ) {
                        Text(
                            text = "Next Payment",
                            style = TextStyle(
                                fontSize = 10.sp,
                                color = secondaryTextColor
                            )
                        )
                        Text(
                            text = upcoming?.subscription?.name ?: context.getString(R.string.widget_no_upcoming),
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                        )
                    }

                    if (upcoming != null) {
                        Box(
                            modifier = GlanceModifier
                                .cornerRadius(12.dp)
                                .background(badgeBgColor)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = upcoming.dDayText,
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
