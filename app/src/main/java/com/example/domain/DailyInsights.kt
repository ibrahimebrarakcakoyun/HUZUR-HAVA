package com.example.domain

import com.example.model.CalculationMethod
import com.example.model.PrayerName
import com.example.model.PrayerTimeEntry
import com.example.model.PrayerTrackerState
import com.example.model.WeatherCondition
import com.example.model.WeatherData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class KerahatStatus(
  val isInKerahat: Boolean,
  val title: String,
  val detail: String,
  val minutesLeft: Int,
)

data class SpecialDayInfo(
  val badgeTitle: String,
  val subtitle: String,
  val isRamadan: Boolean,
  val ramadanHighlight: String? = null,
)

data class DailyQuote(
  val text: String,
  val source: String,
)

data class DaylightSummary(
  val sunriseLabel: String,
  val sunsetLabel: String,
  val progress: Float,
  val daylightDurationText: String,
  val isDaylightNow: Boolean,
)

data class WeatherPracticalAdvice(
  val uvLabel: String,
  val clothingTip: String,
  val carWashTip: String,
  val umbrellaTip: String,
)

data class MonthlyImsakiyeDay(
  val dateLabel: String,
  val imsak: String,
  val gunes: String,
  val ogle: String,
  val ikindi: String,
  val aksam: String,
  val yatsi: String,
  val isToday: Boolean,
)

data class ReligiousDayEntry(
  val title: String,
  val gregorianDateLabel: String,
  val hijriLabel: String,
  val daysAway: Int,
)

data class HijriTriple(
  val year: Int,
  val month: Int,
  val day: Int,
)

data class EsmaEntry(
  val arabic: String,
  val name: String,
  val meaning: String,
  val zikirTarget: Int,
)

data class ShortDuaEntry(
  val category: String,
  val title: String,
  val arabic: String,
  val turkishMeaning: String,
  val spokenText: String,
)

data class WeeklyPrayerDayStat(
  val dateIso: String,
  val dayLabel: String,
  val count: Int,
  val goal: Int,
  val goalMet: Boolean,
  val isToday: Boolean,
)

data class WeeklyPrayerSummary(
  val days: List<WeeklyPrayerDayStat>,
  val totalCompleted: Int,
  val totalTarget: Int,
  val goalMetDays: Int,
)

object DailyInsights {

  val ZIKIR_PHRASES = listOf(
    "Sübhanallah" to 33,
    "Elhamdülillah" to 33,
    "Allahu Ekber" to 33,
    "Lâ ilâhe illallah" to 100,
    "Estağfirullah" to 100,
  )

  private val QUOTES = listOf(
    DailyQuote("Kolaylaştırınız, zorlaştırmayınız; müjdeleyiniz, nefret ettirmeyiniz.", "Buhârî, İlim 11"),
    DailyQuote("Şüphesiz her zorlukla beraber bir kolaylık vardır.", "İnşirah Suresi, 5"),
    DailyQuote("İnsanların en hayırlısı, insanlara en faydalı olanıdır.", "Hadis-i Şerif"),
    DailyQuote("Kalpler ancak Allah'ı anmakla huzur bulur.", "Ra'd Suresi, 28"),
    DailyQuote("Mümin, elinden ve dilinden diğer insanların güvende olduğu kimsedir.", "Tirmizî, Îmân 12"),
    DailyQuote("Sabır ve namaz ile Allah'tan yardım isteyin.", "Bakara Suresi, 45"),
    DailyQuote("Güler yüzle selam vermek ve güzel söz söylemek sadakadır.", "Müslim, Zekât 56"),
    DailyQuote("Allah, işini güzel ve sağlam yapan kulunu sever.", "Taberânî"),
    DailyQuote("Bir saatlik tefekkür, bir yıllık nafile ibadetten hayırlıdır.", "Hikmetli Söz"),
    DailyQuote("Nerede olursanız olun, O sizinle beraberdir.", "Hadîd Suresi, 4"),
    DailyQuote("Vakit, emanetlerin en değerlisidir; hayırla değerlendirene bereket olur.", "Günün Notu"),
    DailyQuote("Komşusu açken tok yatan bizden değildir.", "Hâkim, Müstedrek"),
  )

  val ESMA_LIST = listOf(
    EsmaEntry("يَا رَحْمٰنُ", "Yâ Rahmân", "Dünyada bütün mahlûkata merhamet eden, şefkat gösteren.", 99),
    EsmaEntry("يَا رَحِيمُ", "Yâ Rahîm", "Ahirette yalnızca müminlere sonsuz ikram ve merhamet eden.", 99),
    EsmaEntry("يَا سَلَامُ", "Yâ Selâm", "Her türlü eksiklikten münezzeh, kullarına esenlik ve huzur veren.", 131),
    EsmaEntry("يَا حَفِيظُ", "Yâ Hafîz", "Yarattıklarını koruyup gözeten, her şeyi muhafaza eden.", 99),
    EsmaEntry("يَا لَطِيفُ", "Yâ Latîf", "Lütuf ve keremi bol olan, en ince işlerin bile hikmetini bilen.", 129),
    EsmaEntry("يَا شَافِي", "Yâ Şâfî", "Maddi ve manevi bütün hastalıklara şifa veren.", 99),
    EsmaEntry("يَا رَزَّاقُ", "Yâ Rezzâk", "Bütün canlıların rızkını kesintisiz yaratan ve ulaştıran.", 99),
    EsmaEntry("يَا فَتَّاحُ", "Yâ Fettâh", "Her türlü hayır ve rahmet kapılarını açan, darlıktan kurtaran.", 99),
    EsmaEntry("يَا وَكِيلُ", "Yâ Vekîl", "Kendisine tevekkül edenlerin işlerini en güzel şekilde yoluna koyan.", 66),
    EsmaEntry("يَا وَدُودُ", "Yâ Vedûd", "İyi kullarını çok seven ve sevilmeye en layık olan.", 99),
    EsmaEntry("يَا صَبُورُ", "Yâ Sabûr", "Acele etmeyen, kullarına mühlet veren, sabır ihsan eden.", 99),
    EsmaEntry("يَا غَفَّارُ", "Yâ Gaffâr", "Günahları tekrar tekrar bağışlayan, ayıpları örten.", 100),
  )

  val SHORT_DUAS = listOf(
    ShortDuaEntry(
      category = "Yolculuk",
      title = "Yola Çıkış Duası",
      arabic = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هٰذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ",
      turkishMeaning = "Bunu bizim hizmetimize veren Allah'ı tesbih ederiz; yoksa biz buna güç yetiremezdik. Şüphesiz biz Rabbimize döneceğiz.",
      spokenText = "Yola çıkış duası. Bunu bizim hizmetimize veren Allah'ı tesbih ederiz, yoksa biz buna güç yetiremezdik. Rabbim yolculuğumuzu hayırlı ve emniyetli eylesin.",
    ),
    ShortDuaEntry(
      category = "Yağmur",
      title = "Yağmur Yağarken",
      arabic = "اَللّٰهُمَّ صَيِّبًا نَافِعًا",
      turkishMeaning = "Allah'ım! Bunu faydalı, bereketli ve hayırlı bir yağmur eyle.",
      spokenText = "Yağmur yağarken okunan dua. Allah'ım, bunu faydalı, bereketli ve hayırlı bir yağmur eyle.",
    ),
    ShortDuaEntry(
      category = "Rüzgar / Fırtına",
      title = "Şiddetli Rüzgarda",
      arabic = "اَللّٰهُمَّ إِنِّي أَسْأَلُكَ خَيْرَهَا وَأَعُوذُ بِكَ مِنْ شَرِّهَا",
      turkishMeaning = "Allah'ım! Senden bu rüzgarın hayrını isterim ve şerrinden Sana sığınırım.",
      spokenText = "Rüzgar ve fırtına duası. Allah'ım, senden bu rüzgarın hayrını isterim ve her türlü şerrinden sana sığınırım.",
    ),
    ShortDuaEntry(
      category = "Sabah / Akşam",
      title = "Huzur & Esenlik Duası",
      arabic = "حَسْبِيَ اللّٰهُ لَا إِلٰهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ",
      turkishMeaning = "Allah bana yeter; O'ndan başka ilah yoktur. Yalnız O'na tevekkül ettim.",
      spokenText = "Sabah ve akşam okunan esenlik duası. Allah bana yeter, O'ndan başka ilah yoktur, yalnız O'na tevekkül ettim.",
    ),
    ShortDuaEntry(
      category = "Şükür",
      title = "Nimetlere Şükür",
      arabic = "اَلْحَمْدُ لِلّٰهِ رَبِّ الْعَالَمِينَ عَلَى كُلِّ حَالٍ",
      turkishMeaning = "Her halükarda alemlerin Rabbi olan Allah'a hamdolsun.",
      spokenText = "Şükür duası. Her halükarda alemlerin Rabbi olan Allah'a hamdolsun.",
    ),
  )

  fun dailyQuoteForToday(): DailyQuote {
    val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    return QUOTES[dayOfYear % QUOTES.size]
  }

  fun dailyEsmaForToday(dayOfYear: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)): EsmaEntry {
    val idx = ((dayOfYear % ESMA_LIST.size) + ESMA_LIST.size) % ESMA_LIST.size
    return ESMA_LIST[idx]
  }

  fun computeWeeklyPrayerSummary(
    tracker: PrayerTrackerState,
    days: Int = 7,
    referenceTimeMillis: Long = System.currentTimeMillis(),
  ): WeeklyPrayerSummary {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayFmt = SimpleDateFormat("EEE", Locale("tr", "TR"))
    val goal = tracker.dailyGoal.coerceIn(1, 5)
    val todayCal = Calendar.getInstance().apply { timeInMillis = referenceTimeMillis }
    val todayIso = isoFmt.format(todayCal.time)

    val stats = ((days - 1) downTo 0).map { offset ->
      val cal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
      val iso = isoFmt.format(cal.time)
      val count = if (iso == todayIso) {
        maxOf(tracker.completedPrayers.size, tracker.weeklyHistory[iso] ?: 0)
      } else {
        tracker.weeklyHistory[iso] ?: 0
      }.coerceIn(0, 5)
      val label = if (offset == 0) {
        "Bugün"
      } else {
        dayFmt.format(cal.time).replaceFirstChar { it.uppercase() }.take(3)
      }
      WeeklyPrayerDayStat(
        dateIso = iso,
        dayLabel = label,
        count = count,
        goal = goal,
        goalMet = count >= goal,
        isToday = offset == 0,
      )
    }

    return WeeklyPrayerSummary(
      days = stats,
      totalCompleted = stats.sumOf { it.count },
      totalTarget = days * goal,
      goalMetDays = stats.count { it.goalMet },
    )
  }

  fun computeKerahatStatus(prayers: List<PrayerTimeEntry>, nowMillis: Long): KerahatStatus? {
    val gunes = prayers.firstOrNull { it.name == PrayerName.GUNES } ?: return null
    val ogle = prayers.firstOrNull { it.name == PrayerName.OGLE } ?: return null
    val aksam = prayers.firstOrNull { it.name == PrayerName.AKSAM } ?: return null

    val windowMs = 45 * 60_000L
    val windows = listOf(
      Triple(gunes.epochMillis, gunes.epochMillis + windowMs, "İşrak / Güneş Doğuşu Kerahati"),
      Triple(ogle.epochMillis - windowMs, ogle.epochMillis, "Öğle Öncesi (İstiva) Kerahati"),
      Triple(aksam.epochMillis - windowMs, aksam.epochMillis, "Akşam Öncesi (Gurub) Kerahati"),
    )

    windows.forEach { (start, end, title) ->
      if (nowMillis in start..end) {
        val mins = (((end - nowMillis) / 60_000L) + 1).toInt().coerceAtLeast(1)
        return KerahatStatus(
          isInKerahat = true,
          title = title,
          detail = "Kerahat vakti içerisindesiniz. Nafile namaz için $mins dk bekleyiniz.",
          minutesLeft = mins,
        )
      }
    }
    return null
  }

  fun computeSpecialDayInfo(
    hijriDate: String,
    prayers: List<PrayerTimeEntry>,
    nowMillis: Long,
  ): SpecialDayInfo? {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val isFriday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
    val isRamadan = hijriDate.contains("Ramazan", ignoreCase = true)

    val imsak = prayers.firstOrNull { it.name == PrayerName.IMSAK }
    val aksam = prayers.firstOrNull { it.name == PrayerName.AKSAM }

    val ramadanHighlight = if (isRamadan && imsak != null && aksam != null) {
      when {
        nowMillis < imsak.epochMillis ->
          "Sahura / İmsaka ${PrayerCalculator.formatCountdownShort(imsak.epochMillis - nowMillis)} (${imsak.timeFormatted})"
        nowMillis < aksam.epochMillis ->
          "İftara ${PrayerCalculator.formatCountdownShort(aksam.epochMillis - nowMillis)} (${aksam.timeFormatted})"
        else ->
          "İftar vakti girdi • Yarın sahur saat ${imsak.timeFormatted}"
      }
    } else null

    val dayMatch = Regex("^(\\d{1,2})\\s+").find(hijriDate.trim())?.groupValues?.getOrNull(1)?.toIntOrNull()
    val kandilOrHoliday = when {
      hijriDate.contains("Ramazan", true) && dayMatch == 27 -> "Kadir Gecesi Mübarek Olsun"
      hijriDate.contains("Şevval", true) && dayMatch in 1..3 -> "Ramazan Bayramınız Mübarek Olsun"
      hijriDate.contains("Zilhicce", true) && dayMatch in 10..13 -> "Kurban Bayramınız Mübarek Olsun"
      hijriDate.contains("Muharrem", true) && dayMatch == 10 -> "Aşure Günü"
      hijriDate.contains("Rebiülevvel", true) && dayMatch == 12 -> "Mevlid Kandili"
      hijriDate.contains("Recep", true) && dayMatch == 27 -> "Miraç Kandili"
      hijriDate.contains("Şaban", true) && dayMatch == 15 -> "Berat Kandili"
      else -> null
    }

    return when {
      kandilOrHoliday != null -> SpecialDayInfo(
        badgeTitle = kandilOrHoliday,
        subtitle = hijriDate,
        isRamadan = isRamadan,
        ramadanHighlight = ramadanHighlight,
      )
      isRamadan -> SpecialDayInfo(
        badgeTitle = if (isFriday) "Ramazan Cuması" else "Mübarek Ramazan",
        subtitle = hijriDate,
        isRamadan = true,
        ramadanHighlight = ramadanHighlight,
      )
      isFriday -> SpecialDayInfo(
        badgeTitle = "Hayırlı Cumalar",
        subtitle = "Cuma namazı vakti öğle (${prayers.firstOrNull { it.name == PrayerName.OGLE }?.timeFormatted ?: "--:--"})",
        isRamadan = false,
      )
      else -> null
    }
  }

  fun computeDaylightSummary(
    prayers: List<PrayerTimeEntry>,
    nowMillis: Long,
  ): DaylightSummary? {
    val gunes = prayers.firstOrNull { it.name == PrayerName.GUNES } ?: return null
    val aksam = prayers.firstOrNull { it.name == PrayerName.AKSAM } ?: return null
    val total = (aksam.epochMillis - gunes.epochMillis).coerceAtLeast(1L)
    val progress = ((nowMillis - gunes.epochMillis).toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val totalMins = total / 60_000L
    val hours = totalMins / 60
    val mins = totalMins % 60
    return DaylightSummary(
      sunriseLabel = gunes.timeFormatted,
      sunsetLabel = aksam.timeFormatted,
      progress = progress,
      daylightDurationText = "$hours sa $mins dk gün ışığı",
      isDaylightNow = nowMillis in gunes.epochMillis..aksam.epochMillis,
    )
  }

  fun computeWeatherPracticalAdvice(
    weather: WeatherData,
    nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
  ): WeatherPracticalAdvice {
    val uvLabel = when {
      weather.uvIndexMax >= 8.0 -> "Çok Yüksek (${weather.uvIndexMax.roundToInt()}) • Güneş koruması önerilir"
      weather.uvIndexMax >= 6.0 -> "Yüksek (${weather.uvIndexMax.roundToInt()}) • Gözlük/şapka faydalı"
      weather.uvIndexMax >= 3.0 -> "Orta (${weather.uvIndexMax.roundToInt()})"
      else -> "Düşük (${weather.uvIndexMax.roundToInt()})"
    }

    val clothingTip = when {
      weather.apparentTempC <= 4.0 -> "Soğuk hava: Kalın mont, atkı ve eldiven önerilir."
      weather.apparentTempC <= 13.0 -> "Serin: Ceket veya hırka giymeniz iyi olur."
      weather.apparentTempC <= 23.0 -> "Ilıman: İnce uzun kollu veya mevsimlik giyim ideal."
      else -> "Sıcak: Ferah, açık renkli ve nefes alan kıyafetler tercih edin."
    }

    val nextRainHour = weather.upcomingHourly(nowEpochSeconds).take(6).firstOrNull {
      it.precipProb >= 45 || it.condition == WeatherCondition.RAIN ||
        it.condition == WeatherCondition.THUNDERSTORM || it.condition == WeatherCondition.DRIZZLE
    }
    val umbrellaTip = when {
      weather.condition == WeatherCondition.RAIN || weather.condition == WeatherCondition.THUNDERSTORM ->
        "Şu an yağış var, şemsiye veya yağmurluk alın."
      weather.condition == WeatherCondition.SNOW ->
        "Kar yağışı etkili, su geçirmez bot ve kalın kıyafet önerilir."
      nextRainHour != null ->
        "${nextRainHour.timeLabel} civarında %${nextRainHour.precipProb} yağış olasılığı var."
      else ->
        "Önümüzdeki 6 saat boyunca yağış beklenmiyor."
    }

    val dryDays = weather.daily.take(3).count {
      it.precipProbMax < 35 && it.condition != WeatherCondition.RAIN &&
        it.condition != WeatherCondition.SNOW && it.condition != WeatherCondition.THUNDERSTORM
    }
    val carWashTip = when {
      weather.condition == WeatherCondition.RAIN || weather.condition == WeatherCondition.SNOW ||
        weather.condition == WeatherCondition.THUNDERSTORM ->
        "Şu an yağışlı hava hakim, araç yıkamak için uygun değil."
      dryDays >= 3 ->
        "Önümüzdeki 3 gün yağış beklenmiyor; araç yıkamak ve açık hava planları için ideal."
      dryDays >= 1 ->
        "Bugün açık fakat yakın günlerde yağış ihtimali bulunuyor."
      else ->
        "Önümüzdeki günlerde yağış ihtimali yüksek, araç yıkamayı erteleyebilirsiniz."
    }

    return WeatherPracticalAdvice(
      uvLabel = uvLabel,
      clothingTip = clothingTip,
      carWashTip = carWashTip,
      umbrellaTip = umbrellaTip,
    )
  }

  fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
    val r = 6371000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
      cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
      sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return (r * c).roundToInt()
  }

  fun formatDistanceMeters(meters: Int): String =
    if (meters < 1000) "$meters m" else String.format(Locale("tr", "TR"), "%.1f km", meters / 1000.0)

  fun windCompassShortTr(degrees: Double): String {
    val norm = ((degrees % 360.0) + 360.0) % 360.0
    val dirs = listOf("K", "KD", "D", "GD", "G", "GB", "B", "KB")
    val index = ((norm + 22.5) / 45.0).toInt() % 8
    return dirs[index]
  }

  fun windCompassFullTr(degrees: Double): String {
    val norm = ((degrees % 360.0) + 360.0) % 360.0
    val dirs = listOf(
      "Kuzey (K)",
      "Kuzeydoğu (KD)",
      "Doğu (D)",
      "Güneydoğu (GD)",
      "Güney (G)",
      "Güneybatı (GB)",
      "Batı (B)",
      "Kuzeybatı (KB)",
    )
    val index = ((norm + 22.5) / 45.0).toInt() % 8
    return dirs[index]
  }

  fun generateMonthlyImsakiye(
    latitude: Double,
    longitude: Double,
    method: CalculationMethod,
    days: Int = 30,
  ): List<MonthlyImsakiyeDay> {
    val fmt = SimpleDateFormat("d MMM EEE", Locale("tr", "TR"))
    val baseCal = Calendar.getInstance()
    return (0 until days).map { offset ->
      val dayCal = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
      val entries = PrayerCalculator.calculateLocalDayPrayers(latitude, longitude, method, dayOffset = offset)
      MonthlyImsakiyeDay(
        dateLabel = fmt.format(dayCal.time),
        imsak = entries.firstOrNull { it.name == PrayerName.IMSAK }?.timeFormatted ?: "--:--",
        gunes = entries.firstOrNull { it.name == PrayerName.GUNES }?.timeFormatted ?: "--:--",
        ogle = entries.firstOrNull { it.name == PrayerName.OGLE }?.timeFormatted ?: "--:--",
        ikindi = entries.firstOrNull { it.name == PrayerName.IKINDI }?.timeFormatted ?: "--:--",
        aksam = entries.firstOrNull { it.name == PrayerName.AKSAM }?.timeFormatted ?: "--:--",
        yatsi = entries.firstOrNull { it.name == PrayerName.YATSI }?.timeFormatted ?: "--:--",
        isToday = offset == 0,
      )
    }
  }

  fun gregorianToHijri(year: Int, month1Based: Int, day: Int): HijriTriple {
    val m = if (month1Based > 2) month1Based else month1Based + 12
    val y = if (month1Based > 2) year else year - 1
    val a = y / 100
    val b = 2 - a + (a / 4)
    val jd = floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    val l = floor(jd - 1948439.5 + 10632.0)
    val n = floor((l - 1.0) / 10631.0)
    val l2 = l - 10631.0 * n + 354.0
    val j = floor((10985.0 - l2) / 5316.0) * floor((50.0 * l2) / 17719.0) +
      floor(l2 / 5670.0) * floor((43.0 * l2) / 15238.0)
    val l3 = l2 - floor((30.0 - j) / 15.0) * floor((17719.0 * j) / 50.0) -
      floor(j / 16.0) * floor((15238.0 * j) / 43.0) + 29.0
    val hMonth = floor((24.0 * l3) / 709.0).toInt()
    val hDay = (l3 - floor((709.0 * hMonth) / 24.0)).toInt()
    val hYear = (30.0 * n + j - 30.0).toInt()
    return HijriTriple(hYear, hMonth, hDay)
  }

  fun upcomingReligiousDays(limit: Int = 8): List<ReligiousDayEntry> {
    val fmt = SimpleDateFormat("d MMMM yyyy", Locale("tr", "TR"))
    val baseCal = Calendar.getInstance()
    val milestones = mapOf(
      (7 to 27) to "Miraç Kandili",
      (8 to 15) to "Berat Kandili",
      (9 to 1) to "Ramazan Başlangıcı",
      (9 to 27) to "Kadir Gecesi",
      (10 to 1) to "Ramazan Bayramı (1. Gün)",
      (12 to 9) to "Arefe Günü",
      (12 to 10) to "Kurban Bayramı (1. Gün)",
      (1 to 1) to "Hicri Yılbaşı",
      (1 to 10) to "Aşure Günü",
      (3 to 12) to "Mevlid Kandili",
      (7 to 1) to "Üç Ayların Başlangıcı",
      (7 to 4) to "Regaip Kandili",
    )
    val results = mutableListOf<ReligiousDayEntry>()
    for (offset in 0..366) {
      val cal = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
      val hijri = gregorianToHijri(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
      )
      val title = milestones[hijri.month to hijri.day]
      if (title != null) {
        val monthTr = PrayerCalculator.hijriMonthNameTr(hijri.month)
        results.add(
          ReligiousDayEntry(
            title = title,
            gregorianDateLabel = fmt.format(cal.time),
            hijriLabel = "${hijri.day} $monthTr ${hijri.year}",
            daysAway = offset,
          )
        )
        if (results.size >= limit) break
      }
    }
    return results
  }
}
