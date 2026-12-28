package com.example.domain

import com.example.model.AppLanguage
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

data class RamadanIftarAlertSlot(
  val triggerAtMillis: Long,
  val remainingMinutes: Int,
  val iftarTimeFormatted: String,
  val iftarEpochMillis: Long,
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

  private val QUOTES_EN = listOf(
    DailyQuote("Make things easy and do not make them difficult; cheer people up and do not drive them away.", "Bukhari, Ilm 11"),
    DailyQuote("Indeed, with every hardship comes ease.", "Surah Ash-Sharh, 5"),
    DailyQuote("The best of people are those most beneficial to others.", "Hadith"),
    DailyQuote("Verily, in the remembrance of Allah do hearts find rest.", "Surah Ar-Ra'd, 28"),
    DailyQuote("A believer is one from whose tongue and hands others are safe.", "Tirmidhi, Iman 12"),
    DailyQuote("Seek help through patience and prayer.", "Surah Al-Baqarah, 45"),
    DailyQuote("Meeting others with a cheerful face and speaking a good word is charity.", "Muslim, Zakat 56"),
    DailyQuote("Allah loves that when one of you does a job, they do it with excellence.", "Tabarani"),
    DailyQuote("An hour of reflection is better than a year of voluntary worship.", "Wisdom"),
    DailyQuote("And He is with you wherever you are.", "Surah Al-Hadid, 4"),
    DailyQuote("Time is the most precious trust; whoever spends it in goodness finds blessing.", "Daily Note"),
    DailyQuote("He is not one of us who sleeps full while his neighbor goes hungry.", "Hakim, Mustadrak"),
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

  private val ESMA_LIST_EN = listOf(
    EsmaEntry("يَا رَحْمٰنُ", "Ya Rahman", "The Entirely Merciful, who extends compassion to all creation in this world.", 99),
    EsmaEntry("يَا رَحِيمُ", "Ya Rahim", "The Especially Merciful, who bestows eternal mercy upon the believers.", 99),
    EsmaEntry("يَا سَلَامُ", "Ya Salam", "The Source of Peace and Perfection, granting safety and serenity.", 131),
    EsmaEntry("يَا حَفِيظُ", "Ya Hafiz", "The Preserver and Protector who watches over all of creation.", 99),
    EsmaEntry("يَا لَطِيفُ", "Ya Latif", "The Subtle One, infinitely kind and aware of the finest details.", 129),
    EsmaEntry("يَا شَافِي", "Ya Shafi", "The Healer of all physical and spiritual ailments.", 99),
    EsmaEntry("يَا رَزَّاقُ", "Ya Razzaq", "The Provider who continuously sustains every living creature.", 99),
    EsmaEntry("يَا فَتَّاحُ", "Ya Fattah", "The Opener of every door of goodness, mercy, and relief.", 99),
    EsmaEntry("يَا وَكِيلُ", "Ya Wakil", "The Disposer of Affairs for those who place their trust in Him.", 66),
    EsmaEntry("يَا وَدُودُ", "Ya Wadud", "The Most Loving, whose love surrounds righteous servants.", 99),
    EsmaEntry("يَا صَبُورُ", "Ya Sabur", "The Most Patient, who grants respite and inspires perseverance.", 99),
    EsmaEntry("يَا غَفَّارُ", "Ya Ghaffar", "The Repeatedly Forgiving, who conceals faults and pardons sins.", 100),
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

  private val SHORT_DUAS_EN = listOf(
    ShortDuaEntry(
      category = "Travel",
      title = "Travel Supplication",
      arabic = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هٰذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ",
      turkishMeaning = "Glory be to Him who has subjected this to us, and we could never have done it on our own. Surely to our Lord we shall return.",
      spokenText = "Travel supplication. Glory be to Him who has subjected this to us, and we could never have done it on our own. May our journey be safe and blessed.",
    ),
    ShortDuaEntry(
      category = "Rain",
      title = "During Rainfall",
      arabic = "اَللّٰهُمَّ صَيِّبًا نَافِعًا",
      turkishMeaning = "O Allah, make this a beneficial, abundant, and blessed rain.",
      spokenText = "Supplication for rain. O Allah, make this a beneficial and blessed rain.",
    ),
    ShortDuaEntry(
      category = "Wind / Storm",
      title = "During Strong Wind",
      arabic = "اَللّٰهُمَّ إِنِّي أَسْأَلُكَ خَيْرَهَا وَأَعُوذُ بِكَ مِنْ شَرِّهَا",
      turkishMeaning = "O Allah, I ask You for the good of this wind and seek refuge in You from its harm.",
      spokenText = "Supplication for strong wind. O Allah, I ask You for the good of this wind and seek refuge in You from its harm.",
    ),
    ShortDuaEntry(
      category = "Morning / Evening",
      title = "Peace & Reliance",
      arabic = "حَسْبِيَ اللّٰهُ لَا إِلٰهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ",
      turkishMeaning = "Allah is sufficient for me; there is no deity except Him. In Him alone I put my trust.",
      spokenText = "Morning and evening supplication. Allah is sufficient for me, there is no deity except Him, in Him I put my trust.",
    ),
    ShortDuaEntry(
      category = "Gratitude",
      title = "Gratitude in All States",
      arabic = "اَلْحَمْدُ لِلّٰهِ رَبِّ الْعَالَمِينَ عَلَى كُلِّ حَالٍ",
      turkishMeaning = "All praise is due to Allah, Lord of the worlds, in every circumstance.",
      spokenText = "Supplication of gratitude. All praise is due to Allah, Lord of the worlds, in every circumstance.",
    ),
  )

  fun shortDuas(language: AppLanguage = AppLanguage.TURKISH): List<ShortDuaEntry> =
    if (language == AppLanguage.ENGLISH) SHORT_DUAS_EN else SHORT_DUAS

  fun dailyQuoteForToday(language: AppLanguage = AppLanguage.TURKISH): DailyQuote {
    val list = if (language == AppLanguage.ENGLISH) QUOTES_EN else QUOTES
    val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    return list[dayOfYear % list.size]
  }

  fun dailyEsmaForToday(
    dayOfYear: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR),
    language: AppLanguage = AppLanguage.TURKISH,
  ): EsmaEntry {
    val list = if (language == AppLanguage.ENGLISH) ESMA_LIST_EN else ESMA_LIST
    val idx = ((dayOfYear % list.size) + list.size) % list.size
    return list[idx]
  }

  fun computeWeeklyPrayerSummary(
    tracker: PrayerTrackerState,
    days: Int = 7,
    referenceTimeMillis: Long = System.currentTimeMillis(),
    language: AppLanguage = AppLanguage.TURKISH,
  ): WeeklyPrayerSummary {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayFmt = SimpleDateFormat("EEE", language.locale)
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
        language.pick("Bugün", "Today")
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

  fun computeKerahatStatus(
    prayers: List<PrayerTimeEntry>,
    nowMillis: Long,
    language: AppLanguage = AppLanguage.TURKISH,
  ): KerahatStatus? {
    val gunes = prayers.firstOrNull { it.name == PrayerName.GUNES } ?: return null
    val ogle = prayers.firstOrNull { it.name == PrayerName.OGLE } ?: return null
    val aksam = prayers.firstOrNull { it.name == PrayerName.AKSAM } ?: return null

    val windowMs = 45 * 60_000L
    val windows = listOf(
      Triple(
        gunes.epochMillis,
        gunes.epochMillis + windowMs,
        language.pick("İşrak / Güneş Doğuşu Kerahati", "Post-Sunrise Makruh Window"),
      ),
      Triple(
        ogle.epochMillis - windowMs,
        ogle.epochMillis,
        language.pick("Öğle Öncesi (İstiva) Kerahati", "Solar Noon (Istiwa) Makruh Window"),
      ),
      Triple(
        aksam.epochMillis - windowMs,
        aksam.epochMillis,
        language.pick("Akşam Öncesi (Gurub) Kerahati", "Pre-Sunset Makruh Window"),
      ),
    )

    windows.forEach { (start, end, title) ->
      if (nowMillis in start..end) {
        val mins = (((end - nowMillis) / 60_000L) + 1).toInt().coerceAtLeast(1)
        val detail = if (language == AppLanguage.ENGLISH) {
          "Currently in a discouraged (makruh) prayer time. Wait $mins min for voluntary prayers."
        } else {
          "Kerahat vakti içerisindesiniz. Nafile namaz için $mins dk bekleyiniz."
        }
        return KerahatStatus(
          isInKerahat = true,
          title = title,
          detail = detail,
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
    language: AppLanguage = AppLanguage.TURKISH,
  ): SpecialDayInfo? {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val isFriday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
    val isRamadan = hijriDate.contains("Ramazan", ignoreCase = true) ||
      hijriDate.contains("Ramadan", ignoreCase = true)

    val imsak = prayers.firstOrNull { it.name == PrayerName.IMSAK }
    val aksam = prayers.firstOrNull { it.name == PrayerName.AKSAM }

    val ramadanHighlight = if (isRamadan && imsak != null && aksam != null) {
      when {
        nowMillis < imsak.epochMillis -> {
          val rem = PrayerCalculator.formatCountdownShort(imsak.epochMillis - nowMillis, language)
          if (language == AppLanguage.ENGLISH) {
            "$rem until Suhoor / Fajr (${imsak.timeFormatted})"
          } else {
            "Sahura / İmsaka $rem (${imsak.timeFormatted})"
          }
        }
        nowMillis < aksam.epochMillis -> {
          val rem = PrayerCalculator.formatCountdownShort(aksam.epochMillis - nowMillis, language)
          if (language == AppLanguage.ENGLISH) {
            "$rem until Iftar (${aksam.timeFormatted})"
          } else {
            "İftara $rem (${aksam.timeFormatted})"
          }
        }
        else -> if (language == AppLanguage.ENGLISH) {
          "Iftar has begun • Tomorrow Suhoor at ${imsak.timeFormatted}"
        } else {
          "İftar vakti girdi • Yarın sahur saat ${imsak.timeFormatted}"
        }
      }
    } else null

    val dayMatch = Regex("^(\\d{1,2})\\s+").find(hijriDate.trim())?.groupValues?.getOrNull(1)?.toIntOrNull()
    val kandilOrHoliday = when {
      (hijriDate.contains("Ramazan", true) || hijriDate.contains("Ramadan", true)) && dayMatch == 27 ->
        language.pick("Kadir Gecesi Mübarek Olsun", "Blessed Laylat al-Qadr")
      (hijriDate.contains("Şevval", true) || hijriDate.contains("Shawwal", true)) && dayMatch in 1..3 ->
        language.pick("Ramazan Bayramınız Mübarek Olsun", "Eid al-Fitr Mubarak")
      (hijriDate.contains("Zilhicce", true) || hijriDate.contains("Hijjah", true)) && dayMatch in 10..13 ->
        language.pick("Kurban Bayramınız Mübarek Olsun", "Eid al-Adha Mubarak")
      (hijriDate.contains("Muharrem", true) || hijriDate.contains("Muharram", true)) && dayMatch == 10 ->
        language.pick("Aşure Günü", "Day of Ashura")
      (hijriDate.contains("Rebiülevvel", true) || hijriDate.contains("Awwal", true)) && dayMatch == 12 ->
        language.pick("Mevlid Kandili", "Mawlid al-Nabi")
      (hijriDate.contains("Recep", true) || hijriDate.contains("Rajab", true)) && dayMatch == 27 ->
        language.pick("Miraç Kandili", "Isra and Mi'raj")
      (hijriDate.contains("Şaban", true) || hijriDate.contains("Sha'ban", true)) && dayMatch == 15 ->
        language.pick("Berat Kandili", "Mid-Sha'ban (Laylat al-Bara'ah)")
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
        badgeTitle = if (isFriday) {
          language.pick("Ramazan Cuması", "Blessed Ramadan Friday")
        } else {
          language.pick("Mübarek Ramazan", "Blessed Ramadan")
        },
        subtitle = hijriDate,
        isRamadan = true,
        ramadanHighlight = ramadanHighlight,
      )
      isFriday -> SpecialDayInfo(
        badgeTitle = language.pick("Hayırlı Cumalar", "Jumu'ah Mubarak"),
        subtitle = if (language == AppLanguage.ENGLISH) {
          "Friday prayer at Dhuhr (${prayers.firstOrNull { it.name == PrayerName.OGLE }?.timeFormatted ?: "--:--"})"
        } else {
          "Cuma namazı vakti öğle (${prayers.firstOrNull { it.name == PrayerName.OGLE }?.timeFormatted ?: "--:--"})"
        },
        isRamadan = false,
      )
      else -> null
    }
  }

  fun computeDaylightSummary(
    prayers: List<PrayerTimeEntry>,
    nowMillis: Long,
    language: AppLanguage = AppLanguage.TURKISH,
  ): DaylightSummary? {
    val gunes = prayers.firstOrNull { it.name == PrayerName.GUNES } ?: return null
    val aksam = prayers.firstOrNull { it.name == PrayerName.AKSAM } ?: return null
    val total = (aksam.epochMillis - gunes.epochMillis).coerceAtLeast(1L)
    val progress = ((nowMillis - gunes.epochMillis).toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val totalMins = total / 60_000L
    val hours = totalMins / 60
    val mins = totalMins % 60
    val durationText = if (language == AppLanguage.ENGLISH) {
      "${hours}h ${mins}m daylight"
    } else {
      "$hours sa $mins dk gün ışığı"
    }
    return DaylightSummary(
      sunriseLabel = gunes.timeFormatted,
      sunsetLabel = aksam.timeFormatted,
      progress = progress,
      daylightDurationText = durationText,
      isDaylightNow = nowMillis in gunes.epochMillis..aksam.epochMillis,
    )
  }

  fun computeWeatherPracticalAdvice(
    weather: WeatherData,
    nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
    language: AppLanguage = AppLanguage.TURKISH,
  ): WeatherPracticalAdvice {
    val uvVal = weather.uvIndexMax.roundToInt()
    val uvLabel = when {
      weather.uvIndexMax >= 8.0 -> language.pick(
        "Çok Yüksek ($uvVal) • Güneş koruması önerilir",
        "Very High ($uvVal) • Sun protection recommended",
      )
      weather.uvIndexMax >= 6.0 -> language.pick(
        "Yüksek ($uvVal) • Gözlük/şapka faydalı",
        "High ($uvVal) • Sunglasses & hat advised",
      )
      weather.uvIndexMax >= 3.0 -> language.pick("Orta ($uvVal)", "Moderate ($uvVal)")
      else -> language.pick("Düşük ($uvVal)", "Low ($uvVal)")
    }

    val clothingTip = when {
      weather.apparentTempC <= 4.0 -> language.pick(
        "Soğuk hava: Kalın mont, atkı ve eldiven önerilir.",
        "Cold weather: Heavy coat, scarf, and gloves advised.",
      )
      weather.apparentTempC <= 13.0 -> language.pick(
        "Serin: Ceket veya hırka giymeniz iyi olur.",
        "Cool: A jacket or light coat is recommended.",
      )
      weather.apparentTempC <= 23.0 -> language.pick(
        "Ilıman: İnce uzun kollu veya mevsimlik giyim ideal.",
        "Mild: Light layers or long sleeves are ideal.",
      )
      else -> language.pick(
        "Sıcak: Ferah, açık renkli ve nefes alan kıyafetler tercih edin.",
        "Warm: Wear light, breathable clothing.",
      )
    }

    val nextRainHour = weather.upcomingHourly(nowEpochSeconds).take(6).firstOrNull {
      it.precipProb >= 45 || it.condition == WeatherCondition.RAIN ||
        it.condition == WeatherCondition.THUNDERSTORM || it.condition == WeatherCondition.DRIZZLE
    }
    val umbrellaTip = when {
      weather.condition == WeatherCondition.RAIN || weather.condition == WeatherCondition.THUNDERSTORM ->
        language.pick(
          "Şu an yağış var, şemsiye veya yağmurluk alın.",
          "It is raining now, bring an umbrella or raincoat.",
        )
      weather.condition == WeatherCondition.SNOW ->
        language.pick(
          "Kar yağışı etkili, su geçirmez bot ve kalın kıyafet önerilir.",
          "Snowfall active, waterproof boots and warm gear advised.",
        )
      nextRainHour != null -> if (language == AppLanguage.ENGLISH) {
        "${nextRainHour.precipProb}% rain chance around ${nextRainHour.timeLabel}."
      } else {
        "${nextRainHour.timeLabel} civarında %${nextRainHour.precipProb} yağış olasılığı var."
      }
      else ->
        language.pick(
          "Önümüzdeki 6 saat boyunca yağış beklenmiyor.",
          "No rain expected over the next 6 hours.",
        )
    }

    val dryDays = weather.daily.take(3).count {
      it.precipProbMax < 35 && it.condition != WeatherCondition.RAIN &&
        it.condition != WeatherCondition.SNOW && it.condition != WeatherCondition.THUNDERSTORM
    }
    val carWashTip = when {
      weather.condition == WeatherCondition.RAIN || weather.condition == WeatherCondition.SNOW ||
        weather.condition == WeatherCondition.THUNDERSTORM ->
        language.pick(
          "Şu an yağışlı hava hakim, araç yıkamak için uygun değil.",
          "Rain/snow right now, not a good time to wash your car.",
        )
      dryDays >= 3 ->
        language.pick(
          "Önümüzdeki 3 gün yağış beklenmiyor; araç yıkamak ve açık hava planları için ideal.",
          "No rain expected for the next 3 days; ideal for a car wash and outdoor plans.",
        )
      dryDays >= 1 ->
        language.pick(
          "Bugün açık fakat yakın günlerde yağış ihtimali bulunuyor.",
          "Clear today, though rain is possible in the coming days.",
        )
      else ->
        language.pick(
          "Önümüzdeki günlerde yağış ihtimali yüksek, araç yıkamayı erteleyebilirsiniz.",
          "High rain chance ahead, consider postponing a car wash.",
        )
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

  fun formatDistanceMeters(meters: Int, language: AppLanguage = AppLanguage.TURKISH): String =
    if (meters < 1000) "$meters m" else String.format(language.locale, "%.1f km", meters / 1000.0)

  fun windCompassShortTr(degrees: Double): String =
    windCompassShort(degrees, AppLanguage.TURKISH)

  fun windCompassShort(degrees: Double, language: AppLanguage = AppLanguage.TURKISH): String {
    val norm = ((degrees % 360.0) + 360.0) % 360.0
    val dirs = if (language == AppLanguage.ENGLISH) {
      listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    } else {
      listOf("K", "KD", "D", "GD", "G", "GB", "B", "KB")
    }
    val index = ((norm + 22.5) / 45.0).toInt() % 8
    return dirs[index]
  }

  fun windCompassFullTr(degrees: Double): String =
    windCompassFull(degrees, AppLanguage.TURKISH)

  fun windCompassFull(degrees: Double, language: AppLanguage = AppLanguage.TURKISH): String {
    val norm = ((degrees % 360.0) + 360.0) % 360.0
    val dirs = if (language == AppLanguage.ENGLISH) {
      listOf(
        "North (N)",
        "Northeast (NE)",
        "East (E)",
        "Southeast (SE)",
        "South (S)",
        "Southwest (SW)",
        "West (W)",
        "Northwest (NW)",
      )
    } else {
      listOf(
        "Kuzey (K)",
        "Kuzeydoğu (KD)",
        "Doğu (D)",
        "Güneydoğu (GD)",
        "Güney (G)",
        "Güneybatı (GB)",
        "Batı (B)",
        "Kuzeybatı (KB)",
      )
    }
    val index = ((norm + 22.5) / 45.0).toInt() % 8
    return dirs[index]
  }

  fun generateMonthlyImsakiye(
    latitude: Double,
    longitude: Double,
    method: CalculationMethod,
    days: Int = 30,
    language: AppLanguage = AppLanguage.TURKISH,
  ): List<MonthlyImsakiyeDay> {
    val fmt = SimpleDateFormat("d MMM EEE", language.locale)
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

  fun isRamadanDate(
    epochMillis: Long = System.currentTimeMillis(),
    hijriDateHint: String = "",
  ): Boolean {
    if (hijriDateHint.isNotBlank()) {
      return hijriDateHint.contains("Ramazan", ignoreCase = true) ||
        hijriDateHint.contains("Ramadan", ignoreCase = true)
    }
    val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
    val hijri = gregorianToHijri(
      year = cal.get(Calendar.YEAR),
      month1Based = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
    )
    return hijri.month == 9
  }

  fun daysUntilRamadan(
    nowMillis: Long = System.currentTimeMillis(),
    hijriDateHint: String = "",
    maxDaysAhead: Int = 370,
  ): Int? {
    if (isRamadanDate(nowMillis, hijriDateHint)) return 0
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    for (offset in 1..maxDaysAhead) {
      cal.add(Calendar.DAY_OF_YEAR, 1)
      val hijri = gregorianToHijri(
        year = cal.get(Calendar.YEAR),
        month1Based = cal.get(Calendar.MONTH) + 1,
        day = cal.get(Calendar.DAY_OF_MONTH),
      )
      if (hijri.month == 9) return offset
    }
    return null
  }

  fun formatIftarRemainingLabel(
    remainingMinutes: Int,
    language: AppLanguage = AppLanguage.TURKISH,
  ): String {
    val safeMins = remainingMinutes.coerceAtLeast(0)
    val hours = safeMins / 60
    val mins = safeMins % 60
    return when {
      hours > 0 && mins > 0 -> language.pick("$hours saat $mins dk", "$hours hr $mins min")
      hours > 0 -> language.pick("$hours saat", "$hours hr")
      else -> language.pick("$mins dk", "$mins min")
    }
  }

  fun computeNextRamadanIftarSlot(
    nowMillis: Long,
    prayers: List<PrayerTimeEntry>,
    intervalMinutes: Int,
    isTodayRamadan: Boolean,
  ): RamadanIftarAlertSlot? {
    if (!isTodayRamadan) return null
    val aksam = prayers.firstOrNull { it.name == PrayerName.AKSAM } ?: return null
    val imsak = prayers.firstOrNull { it.name == PrayerName.IMSAK }

    if (aksam.epochMillis <= nowMillis + 5_000L) return null

    if (intervalMinutes <= 0) {
      return RamadanIftarAlertSlot(
        triggerAtMillis = aksam.epochMillis,
        remainingMinutes = 0,
        iftarTimeFormatted = aksam.timeFormatted,
        iftarEpochMillis = aksam.epochMillis,
      )
    }

    val safeInterval = intervalMinutes.coerceIn(15, 360)
    val morningFloor = Calendar.getInstance().apply {
      timeInMillis = aksam.epochMillis
      set(Calendar.HOUR_OF_DAY, 7)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val earliestTick = maxOf(imsak?.epochMillis ?: 0L, morningFloor)

    val slots = mutableListOf<RamadanIftarAlertSlot>()
    slots.add(
      RamadanIftarAlertSlot(
        triggerAtMillis = aksam.epochMillis,
        remainingMinutes = 0,
        iftarTimeFormatted = aksam.timeFormatted,
        iftarEpochMillis = aksam.epochMillis,
      )
    )

    var step = 1
    while (step <= 48) {
      val remMins = step * safeInterval
      val triggerAt = aksam.epochMillis - remMins * 60_000L
      if (triggerAt < earliestTick) break
      slots.add(
        RamadanIftarAlertSlot(
          triggerAtMillis = triggerAt,
          remainingMinutes = remMins,
          iftarTimeFormatted = aksam.timeFormatted,
          iftarEpochMillis = aksam.epochMillis,
        )
      )
      step++
    }

    return slots
      .filter { it.triggerAtMillis > nowMillis + 5_000L }
      .minByOrNull { it.triggerAtMillis }
  }

  fun upcomingReligiousDays(
    limit: Int = 8,
    language: AppLanguage = AppLanguage.TURKISH,
  ): List<ReligiousDayEntry> {
    val fmt = SimpleDateFormat("d MMMM yyyy", language.locale)
    val baseCal = Calendar.getInstance()
    val milestones = if (language == AppLanguage.ENGLISH) {
      mapOf(
        (7 to 27) to "Isra and Mi'raj",
        (8 to 15) to "Mid-Sha'ban (Laylat al-Bara'ah)",
        (9 to 1) to "Start of Ramadan",
        (9 to 27) to "Laylat al-Qadr",
        (10 to 1) to "Eid al-Fitr (Day 1)",
        (12 to 9) to "Day of Arafah",
        (12 to 10) to "Eid al-Adha (Day 1)",
        (1 to 1) to "Islamic New Year",
        (1 to 10) to "Day of Ashura",
        (3 to 12) to "Mawlid al-Nabi",
        (7 to 1) to "Start of Sacred Months",
        (7 to 4) to "Laylat al-Raghaib",
      )
    } else {
      mapOf(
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
    }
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
        val monthName = PrayerCalculator.hijriMonthName(hijri.month, language)
        results.add(
          ReligiousDayEntry(
            title = title,
            gregorianDateLabel = fmt.format(cal.time),
            hijriLabel = "${hijri.day} $monthName ${hijri.year}",
            daysAway = offset,
          )
        )
        if (results.size >= limit) break
      }
    }
    return results
  }
}
