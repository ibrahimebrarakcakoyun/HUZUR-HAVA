package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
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
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class VakitHavaCompactWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = VakitHavaCompactWidget()
}

class VakitHavaCompactWidget : GlanceAppWidget() {
  override val sizeMode: SizeMode = SizeMode.Responsive(COMPACT_SIZES)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val helper = VakitHavaWidget()
    val model = withContext(Dispatchers.IO) {
      helper.loadSharedWidgetModel(context)
    }

    provideContent {
      GlanceTheme {
        CompactWidgetContent(
          helper = helper,
          model = model,
          size = LocalSize.current,
        )
      }
    }
  }

  override fun onCompositionError(
    context: Context,
    glanceId: GlanceId,
    appWidgetId: Int,
    throwable: Throwable,
  ) {
    val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
      setTextViewText(android.R.id.text1, "Huzur Hava Mini")
    }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  @Composable
  private fun CompactWidgetContent(
    helper: VakitHavaWidget,
    model: WidgetUiModel,
    size: DpSize,
  ) {
    val context = LocalContext.current
    val pkg = context.packageName
    val isLightGlass = model.themeStyle == "GLASS_LIGHT"
    val isDarkGlass = model.themeStyle == "GLASS_DARK"
    val opacityScale = (1f - (model.transparencyPercent.coerceIn(0, 45) / 100f)).coerceIn(0.50f, 1f)

    val goldColor = ColorProvider(if (isLightGlass) Color(0xFFB45309) else Color(0xFFF6B94E))
    val skyColor = ColorProvider(if (isLightGlass) Color(0xFF0284C7) else Color(0xFF7DD3FC))
    val textPrimary = ColorProvider(if (isLightGlass) Color(0xFF0F172A) else Color(0xFFF8FAFC))
    val textMuted = ColorProvider(if (isLightGlass) Color(0xFF475569) else Color(0xFFCBD5E1))
    val pillColor = when {
      isLightGlass -> ColorProvider(Color(0xFFFFFFFF).copy(alpha = (0.76f * opacityScale).coerceIn(0.45f, 0.88f)))
      isDarkGlass -> ColorProvider(Color(0xFF1E293B).copy(alpha = (0.80f * opacityScale).coerceIn(0.40f, 0.86f)))
      else -> ColorProvider(Color(0xFF14294A).copy(alpha = (0.72f * opacityScale).coerceIn(0.35f, 0.85f)))
    }
    val chronoColorInt = if (isLightGlass) 0xFFB45309.toInt() else 0xFFF6B94E.toInt()

    val bgModifier = when {
      isLightGlass -> GlanceModifier.background(
        ColorProvider(Color(0xFFF1F5F9).copy(alpha = (0.94f * opacityScale).coerceIn(0.52f, 0.94f)))
      )
      isDarkGlass -> GlanceModifier.background(
        ColorProvider(Color(0xFF090F1D).copy(alpha = (0.90f * opacityScale).coerceIn(0.48f, 0.92f)))
      )
      model.transparencyPercent <= 5 -> GlanceModifier.background(
        ImageProvider(helper.weatherBgDrawableRes(model.condition, model.isDay))
      )
      else -> GlanceModifier.background(
        ColorProvider(helper.weatherBgBaseColor(model.condition, model.isDay).copy(alpha = opacityScale))
      )
    }

    val isStrip = size.width >= 190.dp
    val subtitleText = buildString {
      append(model.conditionLabel)
      if (model.showSunriseAndAqi) {
        append(" • ${model.language.pick("Doğuş", "Sunrise")} ${model.sunriseTime}")
        if (model.aqiLabel.isNotBlank()) append(" • ${model.aqiLabel}")
      } else if (model.updatedTimeText.isNotBlank()) {
        append(" • ${model.updatedTimeText}")
      }
    }

    Box(
      modifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(20.dp)
        .then(bgModifier)
        .clickable(actionStartActivity<MainActivity>()),
    ) {
      if (!isLightGlass && !model.performanceMode) {
        Box(
          modifier = GlanceModifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          AndroidRemoteViews(
            remoteViews = RemoteViews(pkg, helper.weatherBgAnimLayoutRes(model.condition, model.isDay)),
          )
        }
      }

      if (isStrip) {
        // 4x1 sleek horizontal strip
        Row(
          modifier = GlanceModifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = GlanceModifier.size(26.dp),
            contentAlignment = Alignment.Center,
          ) {
            if (model.performanceMode) {
              Image(
                provider = ImageProvider(model.condition.carIconRes),
                contentDescription = model.conditionLabel,
                colorFilter = ColorFilter.tint(skyColor),
                modifier = GlanceModifier.size(20.dp),
              )
            } else {
              AndroidRemoteViews(
                remoteViews = RemoteViews(pkg, helper.weatherAnimLayoutRes(model.condition, model.isDay)),
              )
            }
          }
          Spacer(modifier = GlanceModifier.width(8.dp))
          Text(
            text = model.tempText,
            style = TextStyle(color = textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold),
          )
          Spacer(modifier = GlanceModifier.width(8.dp))
          Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
              text = model.cityName,
              style = TextStyle(color = textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
              maxLines = 1,
            )
            Text(
              text = subtitleText,
              style = TextStyle(color = textMuted, fontSize = 10.sp),
              maxLines = 1,
            )
          }
          Row(
            modifier = GlanceModifier
              .cornerRadius(12.dp)
              .background(pillColor)
              .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "${model.nextPrayerLabel} • ${model.nextPrayerTime}",
                style = TextStyle(color = goldColor, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
              )
              val rem = model.remainingMillis
              if (rem != null && rem in 1_000L..86_400_000L) {
                val rv = RemoteViews(pkg, R.layout.widget_prayer_countdown).apply {
                  setTextColor(R.id.widget_prayer_chronometer, chronoColorInt)
                  setChronometerCountDown(R.id.widget_prayer_chronometer, true)
                  setChronometer(
                    R.id.widget_prayer_chronometer,
                    SystemClock.elapsedRealtime() + rem,
                    null,
                    true,
                  )
                }
                AndroidRemoteViews(remoteViews = rv)
              } else {
                Text(
                  text = model.remainingFallbackText,
                  style = TextStyle(color = skyColor, fontSize = 10.sp),
                  maxLines = 1,
                )
              }
            }
          }
        }
      } else {
        // 2x2 mini compact card
        Column(
          modifier = GlanceModifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = GlanceModifier.size(24.dp),
              contentAlignment = Alignment.Center,
            ) {
              if (model.performanceMode) {
                Image(
                  provider = ImageProvider(model.condition.carIconRes),
                  contentDescription = model.conditionLabel,
                  colorFilter = ColorFilter.tint(skyColor),
                  modifier = GlanceModifier.size(19.dp),
                )
              } else {
                AndroidRemoteViews(
                  remoteViews = RemoteViews(pkg, helper.weatherAnimLayoutRes(model.condition, model.isDay)),
                )
              }
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
              text = model.tempText,
              style = TextStyle(color = textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold),
            )
          }
          Spacer(modifier = GlanceModifier.height(2.dp))
          Text(
            text = model.cityName,
            style = TextStyle(color = textMuted, fontSize = 11.sp),
            maxLines = 1,
          )
          if (model.showSunriseAndAqi && model.aqiLabel.isNotBlank()) {
            Text(
              text = model.aqiLabel,
              style = TextStyle(color = skyColor, fontSize = 9.sp),
              maxLines = 1,
            )
          }
          Spacer(modifier = GlanceModifier.defaultWeight())
          Column(
            modifier = GlanceModifier
              .fillMaxWidth()
              .cornerRadius(10.dp)
              .background(pillColor)
              .padding(horizontal = 7.dp, vertical = 4.dp),
          ) {
            Text(
              text = "${model.nextPrayerLabel} • ${model.nextPrayerTime}",
              style = TextStyle(color = goldColor, fontSize = 11.sp, fontWeight = FontWeight.Bold),
              maxLines = 1,
            )
            Text(
              text = model.remainingFallbackText,
              style = TextStyle(color = textPrimary, fontSize = 10.sp),
              maxLines = 1,
            )
          }
        }
      }
    }
  }

  companion object {
    private val COMPACT_SIZES = setOf(
      DpSize(120.dp, 95.dp),
      DpSize(250.dp, 58.dp),
    )
  }
}
