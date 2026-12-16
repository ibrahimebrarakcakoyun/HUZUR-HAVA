package com.example.domain

import com.example.model.AppLanguage
import com.example.model.QuranAyah
import com.example.model.QuranJuzMeta
import com.example.model.QuranSurahContent
import com.example.model.QuranSurahMeta
import com.example.model.RevelationType
import java.util.Locale

object QuranCatalog {

  val SURAHS: List<QuranSurahMeta> = listOf(
    QuranSurahMeta(1, "الفاتحة", "Fâtiha", "Açılış", "Al-Fatiha", "The Opening", 7, RevelationType.MECCAN, 1),
    QuranSurahMeta(2, "البقرة", "Bakara", "İnek", "Al-Baqarah", "The Cow", 286, RevelationType.MEDINAN, 1),
    QuranSurahMeta(3, "آل عمران", "Âl-i İmrân", "İmrân Ailesi", "Ali 'Imran", "Family of Imran", 200, RevelationType.MEDINAN, 3),
    QuranSurahMeta(4, "النساء", "Nisâ", "Kadınlar", "An-Nisa", "The Women", 176, RevelationType.MEDINAN, 4),
    QuranSurahMeta(5, "المائدة", "Mâide", "Sofra", "Al-Ma'idah", "The Table Spread", 120, RevelationType.MEDINAN, 6),
    QuranSurahMeta(6, "الأنعام", "En'âm", "Hayvanlar", "Al-An'am", "The Cattle", 165, RevelationType.MECCAN, 7),
    QuranSurahMeta(7, "الأعراف", "A'râf", "Yüksek Yerler", "Al-A'raf", "The Heights", 206, RevelationType.MECCAN, 8),
    QuranSurahMeta(8, "الأنفال", "Enfâl", "Ganimetler", "Al-Anfal", "The Spoils of War", 75, RevelationType.MEDINAN, 9),
    QuranSurahMeta(9, "التوبة", "Tevbe", "Tövbe / Berae", "At-Tawbah", "The Repentance", 129, RevelationType.MEDINAN, 10),
    QuranSurahMeta(10, "يونس", "Yûnus", "Hz. Yûnus", "Yunus", "Jonah", 109, RevelationType.MECCAN, 11),
    QuranSurahMeta(11, "هود", "Hûd", "Hz. Hûd", "Hud", "Hud", 123, RevelationType.MECCAN, 11),
    QuranSurahMeta(12, "يوسف", "Yûsuf", "Hz. Yûsuf", "Yusuf", "Joseph", 111, RevelationType.MECCAN, 12),
    QuranSurahMeta(13, "الرعد", "Ra'd", "Gök Gürültüsü", "Ar-Ra'd", "The Thunder", 43, RevelationType.MEDINAN, 13),
    QuranSurahMeta(14, "ابراهيم", "İbrâhîm", "Hz. İbrâhîm", "Ibrahim", "Abraham", 52, RevelationType.MECCAN, 13),
    QuranSurahMeta(15, "الحجر", "Hicr", "Hicr Bölgesi", "Al-Hijr", "The Rocky Tract", 99, RevelationType.MECCAN, 14),
    QuranSurahMeta(16, "النحل", "Nahl", "Bal Arısı", "An-Nahl", "The Bee", 128, RevelationType.MECCAN, 14),
    QuranSurahMeta(17, "الإسراء", "İsrâ", "Gece Yürüyüşü", "Al-Isra", "The Night Journey", 111, RevelationType.MECCAN, 15),
    QuranSurahMeta(18, "الكهف", "Kehf", "Mağara", "Al-Kahf", "The Cave", 110, RevelationType.MECCAN, 15),
    QuranSurahMeta(19, "مريم", "Meryem", "Hz. Meryem", "Maryam", "Mary", 98, RevelationType.MECCAN, 16),
    QuranSurahMeta(20, "طه", "Tâhâ", "Tâ-Hâ", "Taha", "Ta-Ha", 135, RevelationType.MECCAN, 16),
    QuranSurahMeta(21, "الأنبياء", "Enbiyâ", "Peygamberler", "Al-Anbya", "The Prophets", 112, RevelationType.MECCAN, 17),
    QuranSurahMeta(22, "الحج", "Hac", "Hac İbadeti", "Al-Hajj", "The Pilgrimage", 78, RevelationType.MEDINAN, 17),
    QuranSurahMeta(23, "المؤمنون", "Mü'minûn", "Müminler", "Al-Mu'minun", "The Believers", 118, RevelationType.MECCAN, 18),
    QuranSurahMeta(24, "النور", "Nûr", "Işık / Nur", "An-Nur", "The Light", 64, RevelationType.MEDINAN, 18),
    QuranSurahMeta(25, "الفرقان", "Furkân", "Hak ile Bâtılı Ayıran", "Al-Furqan", "The Criterion", 77, RevelationType.MECCAN, 18),
    QuranSurahMeta(26, "الشعراء", "Şuarâ", "Şairler", "Ash-Shu'ara", "The Poets", 227, RevelationType.MECCAN, 19),
    QuranSurahMeta(27, "النمل", "Neml", "Karınca", "An-Naml", "The Ant", 93, RevelationType.MECCAN, 19),
    QuranSurahMeta(28, "القصص", "Kasas", "Kıssalar", "Al-Qasas", "The Stories", 88, RevelationType.MECCAN, 20),
    QuranSurahMeta(29, "العنكبوت", "Ankebût", "Örümcek", "Al-'Ankabut", "The Spider", 69, RevelationType.MECCAN, 20),
    QuranSurahMeta(30, "الروم", "Rûm", "Romalılar", "Ar-Rum", "The Romans", 60, RevelationType.MECCAN, 21),
    QuranSurahMeta(31, "لقمان", "Lokmân", "Hz. Lokmân", "Luqman", "Luqman", 34, RevelationType.MECCAN, 21),
    QuranSurahMeta(32, "السجدة", "Secde", "Secde", "As-Sajdah", "The Prostration", 30, RevelationType.MECCAN, 21),
    QuranSurahMeta(33, "الأحزاب", "Ahzâb", "Gruplar / Birlikler", "Al-Ahzab", "The Combined Forces", 73, RevelationType.MEDINAN, 21),
    QuranSurahMeta(34, "سبإ", "Sebe'", "Sebe Halkı", "Saba", "Sheba", 54, RevelationType.MECCAN, 22),
    QuranSurahMeta(35, "فاطر", "Fâtır", "Yaratan", "Fatir", "Originator", 45, RevelationType.MECCAN, 22),
    QuranSurahMeta(36, "يس", "Yâsîn", "Yâ-Sîn", "Ya-Sin", "Ya Sin", 83, RevelationType.MECCAN, 22),
    QuranSurahMeta(37, "الصافات", "Sâffât", "Saf Tutanlar", "As-Saffat", "Those Who Set the Ranks", 182, RevelationType.MECCAN, 23),
    QuranSurahMeta(38, "ص", "Sâd", "Sâd", "Sad", "The Letter Sad", 88, RevelationType.MECCAN, 23),
    QuranSurahMeta(39, "الزمر", "Zümer", "Topluluklar", "Az-Zumar", "The Troops", 75, RevelationType.MECCAN, 23),
    QuranSurahMeta(40, "غافر", "Mü'min (Gâfir)", "Bağışlayan", "Ghafir", "The Forgiver", 85, RevelationType.MECCAN, 24),
    QuranSurahMeta(41, "فصلت", "Fussilet", "Açıklanmış", "Fussilat", "Explained in Detail", 54, RevelationType.MECCAN, 24),
    QuranSurahMeta(42, "الشورى", "Şûrâ", "Danışma", "Ash-Shuraa", "The Consultation", 53, RevelationType.MECCAN, 25),
    QuranSurahMeta(43, "الزخرف", "Zuhruf", "Süs / Gösteriş", "Az-Zukhruf", "The Ornaments of Gold", 89, RevelationType.MECCAN, 25),
    QuranSurahMeta(44, "الدخان", "Duhân", "Duman", "Ad-Dukhan", "The Smoke", 59, RevelationType.MECCAN, 25),
    QuranSurahMeta(45, "الجاثية", "Câsiye", "Diz Çöken", "Al-Jathiyah", "The Crouching", 37, RevelationType.MECCAN, 25),
    QuranSurahMeta(46, "الأحقاف", "Ahkâf", "Kum Tepeleri", "Al-Ahqaf", "The Wind-Curved Sandhills", 35, RevelationType.MECCAN, 26),
    QuranSurahMeta(47, "محمد", "Muhammed", "Hz. Muhammed (s.a.v.)", "Muhammad", "Muhammad", 38, RevelationType.MEDINAN, 26),
    QuranSurahMeta(48, "الفتح", "Fetih", "Fetih / Zafer", "Al-Fath", "The Victory", 29, RevelationType.MEDINAN, 26),
    QuranSurahMeta(49, "الحجرات", "Hucurât", "Odalar", "Al-Hujurat", "The Rooms", 18, RevelationType.MEDINAN, 26),
    QuranSurahMeta(50, "ق", "Kâf", "Kâf", "Qaf", "The Letter Qaf", 45, RevelationType.MECCAN, 26),
    QuranSurahMeta(51, "الذاريات", "Zâriyât", "Savuran Rüzgarlar", "Adh-Dhariyat", "The Winnowing Winds", 60, RevelationType.MECCAN, 26),
    QuranSurahMeta(52, "الطور", "Tûr", "Tûr Dağı", "At-Tur", "The Mount", 49, RevelationType.MECCAN, 27),
    QuranSurahMeta(53, "النجم", "Necm", "Yıldız", "An-Najm", "The Star", 62, RevelationType.MECCAN, 27),
    QuranSurahMeta(54, "القمر", "Kamer", "Ay", "Al-Qamar", "The Moon", 55, RevelationType.MECCAN, 27),
    QuranSurahMeta(55, "الرحمن", "Rahmân", "Çok Merhametli", "Ar-Rahman", "The Beneficent", 78, RevelationType.MEDINAN, 27),
    QuranSurahMeta(56, "الواقعة", "Vâkıa", "Kıyamet Olayı", "Al-Waqi'ah", "The Inevitable", 96, RevelationType.MECCAN, 27),
    QuranSurahMeta(57, "الحديد", "Hadîd", "Demir", "Al-Hadid", "The Iron", 29, RevelationType.MEDINAN, 27),
    QuranSurahMeta(58, "المجادلة", "Mücâdele", "Tartışan Kadın", "Al-Mujadila", "The Pleading Woman", 22, RevelationType.MEDINAN, 28),
    QuranSurahMeta(59, "الحشر", "Haşr", "Toplanma / Sürgün", "Al-Hashr", "The Exile", 24, RevelationType.MEDINAN, 28),
    QuranSurahMeta(60, "الممتحنة", "Mümtehine", "İmtihan Edilen", "Al-Mumtahanah", "She That Is to Be Examined", 13, RevelationType.MEDINAN, 28),
    QuranSurahMeta(61, "الصف", "Saf", "Saf Bağlayanlar", "As-Saf", "The Ranks", 14, RevelationType.MEDINAN, 28),
    QuranSurahMeta(62, "الجمعة", "Cuma", "Cuma Günü", "Al-Jumu'ah", "The Congregation", 11, RevelationType.MEDINAN, 28),
    QuranSurahMeta(63, "المنافقون", "Münâfikûn", "Münafıklar", "Al-Munafiqun", "The Hypocrites", 11, RevelationType.MEDINAN, 28),
    QuranSurahMeta(64, "التغابن", "Tegâbün", "Aldanmanın Açığa Çıkması", "At-Taghabun", "The Mutual Disillusion", 18, RevelationType.MEDINAN, 28),
    QuranSurahMeta(65, "الطلاق", "Talâk", "Boşanma", "At-Talaq", "The Divorce", 12, RevelationType.MEDINAN, 28),
    QuranSurahMeta(66, "التحريم", "Tahrîm", "Yasaklama", "At-Tahrim", "The Prohibition", 12, RevelationType.MEDINAN, 28),
    QuranSurahMeta(67, "الملك", "Mülk", "Hükümranlık", "Al-Mulk", "The Sovereignty", 30, RevelationType.MECCAN, 29),
    QuranSurahMeta(68, "القلم", "Kalem", "Kalem", "Al-Qalam", "The Pen", 52, RevelationType.MECCAN, 29),
    QuranSurahMeta(69, "الحاقة", "Hâkka", "Gerçekleşecek Olan", "Al-Haqqah", "The Reality", 52, RevelationType.MECCAN, 29),
    QuranSurahMeta(70, "المعارج", "Meâric", "Yükselme Dereceleri", "Al-Ma'arij", "The Ascending Stairways", 44, RevelationType.MECCAN, 29),
    QuranSurahMeta(71, "نوح", "Nûh", "Hz. Nûh", "Nuh", "Noah", 28, RevelationType.MECCAN, 29),
    QuranSurahMeta(72, "الجن", "Cin", "Cinler", "Al-Jinn", "The Jinn", 28, RevelationType.MECCAN, 29),
    QuranSurahMeta(73, "المزمل", "Müzzemmil", "Örtüsüne Bürünen", "Al-Muzzammil", "The Enshrouded One", 20, RevelationType.MECCAN, 29),
    QuranSurahMeta(74, "المدثر", "Müddessir", "Bürünüp Sarınan", "Al-Muddaththir", "The Cloaked One", 56, RevelationType.MECCAN, 29),
    QuranSurahMeta(75, "القيامة", "Kıyâme", "Kıyamet", "Al-Qiyamah", "The Resurrection", 40, RevelationType.MECCAN, 29),
    QuranSurahMeta(76, "الانسان", "İnsân", "İnsan", "Al-Insan", "The Man", 31, RevelationType.MEDINAN, 29),
    QuranSurahMeta(77, "المرسلات", "Mürselât", "Gönderilenler", "Al-Mursalat", "The Emissaries", 50, RevelationType.MECCAN, 29),
    QuranSurahMeta(78, "النبإ", "Nebe'", "Büyük Haber", "An-Naba", "The Tidings", 40, RevelationType.MECCAN, 30),
    QuranSurahMeta(79, "النازعات", "Nâziât", "Söküp Çıkaranlar", "An-Nazi'at", "Those Who Drag Forth", 46, RevelationType.MECCAN, 30),
    QuranSurahMeta(80, "عبس", "Abese", "Yüzünü Ekşitti", "Abasa", "He Frowned", 42, RevelationType.MECCAN, 30),
    QuranSurahMeta(81, "التكوير", "Tekvîr", "Dürülüp Katlanma", "At-Takwir", "The Overthrowing", 29, RevelationType.MECCAN, 30),
    QuranSurahMeta(82, "الإنفطار", "İnfitâr", "Yarılma", "Al-Infitar", "The Cleaving", 19, RevelationType.MECCAN, 30),
    QuranSurahMeta(83, "المطففين", "Mutaffifîn", "Ölçüde Hile Yapanlar", "Al-Mutaffifin", "The Defrauding", 36, RevelationType.MECCAN, 30),
    QuranSurahMeta(84, "الإنشقاق", "İnşikâk", "Parçalanma", "Al-Inshiqaq", "The Sundering", 25, RevelationType.MECCAN, 30),
    QuranSurahMeta(85, "البروج", "Burûc", "Burçlar", "Al-Buruj", "The Mansions of the Stars", 22, RevelationType.MECCAN, 30),
    QuranSurahMeta(86, "الطارق", "Târık", "Gece Gelen Yıldız", "At-Tariq", "The Nightcomer", 17, RevelationType.MECCAN, 30),
    QuranSurahMeta(87, "الأعلى", "A'lâ", "En Yüce", "Al-A'la", "The Most High", 19, RevelationType.MECCAN, 30),
    QuranSurahMeta(88, "الغاشية", "Gâşiye", "Kaplayıp Bürünen", "Al-Ghashiyah", "The Overwhelming", 26, RevelationType.MECCAN, 30),
    QuranSurahMeta(89, "الفجر", "Fecr", "Şafak Vakti", "Al-Fajr", "The Dawn", 30, RevelationType.MECCAN, 30),
    QuranSurahMeta(90, "البلد", "Beled", "Şehir (Mekke)", "Al-Balad", "The City", 20, RevelationType.MECCAN, 30),
    QuranSurahMeta(91, "الشمس", "Şems", "Güneş", "Ash-Shams", "The Sun", 15, RevelationType.MECCAN, 30),
    QuranSurahMeta(92, "الليل", "Leyl", "Gece", "Al-Layl", "The Night", 21, RevelationType.MECCAN, 30),
    QuranSurahMeta(93, "الضحى", "Duhâ", "Kuşluk Vakti", "Ad-Duhaa", "The Morning Hours", 11, RevelationType.MECCAN, 30),
    QuranSurahMeta(94, "الشرح", "İnşirâh", "Ferahlık Verme", "Ash-Sharh", "The Relief", 8, RevelationType.MECCAN, 30),
    QuranSurahMeta(95, "التين", "Tîn", "İncir", "At-Tin", "The Fig", 8, RevelationType.MECCAN, 30),
    QuranSurahMeta(96, "العلق", "Alak", "Asılıp Tutunan / Okuma Emri", "Al-'Alaq", "The Clot", 19, RevelationType.MECCAN, 30),
    QuranSurahMeta(97, "القدر", "Kadir", "Kadir Gecesi", "Al-Qadr", "The Power", 5, RevelationType.MECCAN, 30),
    QuranSurahMeta(98, "البينة", "Beyyine", "Açık Delil", "Al-Bayyinah", "The Clear Proof", 8, RevelationType.MEDINAN, 30),
    QuranSurahMeta(99, "الزلزلة", "Zilzâl", "Deprem / Sarsıntı", "Az-Zalzalah", "The Earthquake", 8, RevelationType.MEDINAN, 30),
    QuranSurahMeta(100, "العاديات", "Âdiyât", "Koşan Atlar", "Al-'Adiyat", "The Courser", 11, RevelationType.MECCAN, 30),
    QuranSurahMeta(101, "القارعة", "Kâria", "Çarpacak Kıyamet", "Al-Qari'ah", "The Calamity", 11, RevelationType.MECCAN, 30),
    QuranSurahMeta(102, "التكاثر", "Tekâsür", "Çoğalma Yarışı", "At-Takathur", "The Rivalry in World Increase", 8, RevelationType.MECCAN, 30),
    QuranSurahMeta(103, "العصر", "Asr", "Zaman / İkindi", "Al-'Asr", "The Declining Day", 3, RevelationType.MECCAN, 30),
    QuranSurahMeta(104, "الهمزة", "Hümeze", "Dedikoducu / Ayıplayan", "Al-Humazah", "The Traducer", 9, RevelationType.MECCAN, 30),
    QuranSurahMeta(105, "الفيل", "Fîl", "Fil", "Al-Fil", "The Elephant", 5, RevelationType.MECCAN, 30),
    QuranSurahMeta(106, "قريش", "Kureyş", "Kureyş Kabilesi", "Quraysh", "Quraysh", 4, RevelationType.MECCAN, 30),
    QuranSurahMeta(107, "الماعون", "Mâûn", "Yardım / Zekât", "Al-Ma'un", "The Small Kindnesses", 7, RevelationType.MECCAN, 30),
    QuranSurahMeta(108, "الكوثر", "Kevser", "Bol Nimet / Kevser", "Al-Kawthar", "The Abundance", 3, RevelationType.MECCAN, 30),
    QuranSurahMeta(109, "الكافرون", "Kâfirûn", "İnkârcılar", "Al-Kafirun", "The Disbelievers", 6, RevelationType.MECCAN, 30),
    QuranSurahMeta(110, "النصر", "Nasr", "Yardım / Zafer", "An-Nasr", "The Divine Support", 3, RevelationType.MEDINAN, 30),
    QuranSurahMeta(111, "المسد", "Tebbet (Mesed)", "Bükülmüş Hurma Lifi", "Al-Masad", "The Palm Fiber", 5, RevelationType.MECCAN, 30),
    QuranSurahMeta(112, "الإخلاص", "İhlâs", "Samimiyet / Tevhid", "Al-Ikhlas", "The Sincerity", 4, RevelationType.MECCAN, 30),
    QuranSurahMeta(113, "الفلق", "Felak", "Sabah Aydınlığı", "Al-Falaq", "The Daybreak", 5, RevelationType.MECCAN, 30),
    QuranSurahMeta(114, "الناس", "Nâs", "İnsanlar", "An-Nas", "Mankind", 6, RevelationType.MECCAN, 30),
  )

  val JUZ_LIST: List<QuranJuzMeta> = listOf(
    QuranJuzMeta(1, 1, 1, "1. Cüz • Fâtiha 1 – Bakara 141", "Juz 1 • Al-Fatiha 1 – Al-Baqarah 141"),
    QuranJuzMeta(2, 2, 142, "2. Cüz • Bakara 142 – 252", "Juz 2 • Al-Baqarah 142 – 252"),
    QuranJuzMeta(3, 2, 253, "3. Cüz • Bakara 253 – Âl-i İmrân 92", "Juz 3 • Al-Baqarah 253 – Ali 'Imran 92"),
    QuranJuzMeta(4, 3, 93, "4. Cüz • Âl-i İmrân 93 – Nisâ 23", "Juz 4 • Ali 'Imran 93 – An-Nisa 23"),
    QuranJuzMeta(5, 4, 24, "5. Cüz • Nisâ 24 – 147", "Juz 5 • An-Nisa 24 – 147"),
    QuranJuzMeta(6, 4, 148, "6. Cüz • Nisâ 148 – Mâide 81", "Juz 6 • An-Nisa 148 – Al-Ma'idah 81"),
    QuranJuzMeta(7, 5, 82, "7. Cüz • Mâide 82 – En'âm 110", "Juz 7 • Al-Ma'idah 82 – Al-An'am 110"),
    QuranJuzMeta(8, 6, 111, "8. Cüz • En'âm 111 – A'râf 87", "Juz 8 • Al-An'am 111 – Al-A'raf 87"),
    QuranJuzMeta(9, 7, 88, "9. Cüz • A'râf 88 – Enfâl 40", "Juz 9 • Al-A'raf 88 – Al-Anfal 40"),
    QuranJuzMeta(10, 8, 41, "10. Cüz • Enfâl 41 – Tevbe 92", "Juz 10 • Al-Anfal 41 – At-Tawbah 92"),
    QuranJuzMeta(11, 9, 93, "11. Cüz • Tevbe 93 – Hûd 5", "Juz 11 • At-Tawbah 93 – Hud 5"),
    QuranJuzMeta(12, 11, 6, "12. Cüz • Hûd 6 – Yûsuf 52", "Juz 12 • Hud 6 – Yusuf 52"),
    QuranJuzMeta(13, 12, 53, "13. Cüz • Yûsuf 53 – İbrâhîm 52", "Juz 13 • Yusuf 53 – Ibrahim 52"),
    QuranJuzMeta(14, 15, 1, "14. Cüz • Hicr 1 – Nahl 128", "Juz 14 • Al-Hijr 1 – An-Nahl 128"),
    QuranJuzMeta(15, 17, 1, "15. Cüz • İsrâ 1 – Kehf 74", "Juz 15 • Al-Isra 1 – Al-Kahf 74"),
    QuranJuzMeta(16, 18, 75, "16. Cüz • Kehf 75 – Tâhâ 135", "Juz 16 • Al-Kahf 75 – Taha 135"),
    QuranJuzMeta(17, 21, 1, "17. Cüz • Enbiyâ 1 – Hac 78", "Juz 17 • Al-Anbya 1 – Al-Hajj 78"),
    QuranJuzMeta(18, 23, 1, "18. Cüz • Mü'minûn 1 – Furkân 20", "Juz 18 • Al-Mu'minun 1 – Al-Furqan 20"),
    QuranJuzMeta(19, 25, 21, "19. Cüz • Furkân 21 – Neml 55", "Juz 19 • Al-Furqan 21 – An-Naml 55"),
    QuranJuzMeta(20, 27, 56, "20. Cüz • Neml 56 – Ankebût 45", "Juz 20 • An-Naml 56 – Al-'Ankabut 45"),
    QuranJuzMeta(21, 29, 46, "21. Cüz • Ankebût 46 – Ahzâb 30", "Juz 21 • Al-'Ankabut 46 – Al-Ahzab 30"),
    QuranJuzMeta(22, 33, 31, "22. Cüz • Ahzâb 31 – Yâsîn 27", "Juz 22 • Al-Ahzab 31 – Ya-Sin 27"),
    QuranJuzMeta(23, 36, 28, "23. Cüz • Yâsîn 28 – Zümer 31", "Juz 23 • Ya-Sin 28 – Az-Zumar 31"),
    QuranJuzMeta(24, 39, 32, "24. Cüz • Zümer 32 – Fussilet 46", "Juz 24 • Az-Zumar 32 – Fussilat 46"),
    QuranJuzMeta(25, 41, 47, "25. Cüz • Fussilet 47 – Câsiye 37", "Juz 25 • Fussilat 47 – Al-Jathiyah 37"),
    QuranJuzMeta(26, 46, 1, "26. Cüz • Ahkâf 1 – Zâriyât 30", "Juz 26 • Al-Ahqaf 1 – Adh-Dhariyat 30"),
    QuranJuzMeta(27, 51, 31, "27. Cüz • Zâriyât 31 – Hadîd 29", "Juz 27 • Adh-Dhariyat 31 – Al-Hadid 29"),
    QuranJuzMeta(28, 58, 1, "28. Cüz • Mücâdele 1 – Tahrîm 12", "Juz 28 • Al-Mujadila 1 – At-Tahrim 12"),
    QuranJuzMeta(29, 67, 1, "29. Cüz • Mülk 1 – Mürselât 50", "Juz 29 • Al-Mulk 1 – Al-Mursalat 50"),
    QuranJuzMeta(30, 78, 1, "30. Cüz • Nebe' 1 – Nâs 6", "Juz 30 • An-Naba 1 – An-Nas 6"),
  )

  val FEATURED_SURAH_NUMBERS: List<Int> = listOf(1, 36, 18, 55, 56, 67, 112, 113, 114)

  fun findSurah(number: Int): QuranSurahMeta? =
    SURAHS.firstOrNull { it.number == number }

  private fun normalizeForSearch(input: String): String =
    CityCatalog.normalizeTurkishAscii(
      input
        .replace('â', 'a').replace('Â', 'a')
        .replace('î', 'i').replace('Î', 'i')
        .replace('û', 'u').replace('Û', 'u')
    )
      .replace("'", "")
      .replace("’", "")
      .replace("-", "")
      .trim()

  fun searchSurahs(
    query: String,
    revelationFilter: RevelationType? = null,
    shortOnly: Boolean = false,
  ): List<QuranSurahMeta> {
    val normQuery = normalizeForSearch(query)
    return SURAHS.filter { surah ->
      if (revelationFilter != null && surah.revelationType != revelationFilter) return@filter false
      if (shortOnly && surah.ayahCount > 25) return@filter false
      if (normQuery.isBlank()) return@filter true

      val matchesNum = surah.number.toString() == normQuery
      val trName = normalizeForSearch(surah.nameTr)
      val trMeaning = normalizeForSearch(surah.meaningTr)
      val enName = normalizeForSearch(surah.nameEn)
      val enMeaning = normalizeForSearch(surah.meaningEn)
      matchesNum ||
        trName.contains(normQuery) ||
        trMeaning.contains(normQuery) ||
        enName.contains(normQuery) ||
        enMeaning.contains(normQuery)
    }
  }

  /**
   * Authentic offline fallback content for core short surahs (used when offline and not yet cached).
   */
  fun offlineSurahOrNull(surahNumber: Int): QuranSurahContent? = when (surahNumber) {
    1 -> QuranSurahContent(
      surahNumber = 1,
      isFromCache = true,
      ayahs = listOf(
        QuranAyah(
          1,
          "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
          "Rahmân ve Rahîm olan Allah'ın adıyla.",
          "In the name of Allah, the Entirely Merciful, the Especially Merciful.",
          juz = 1,
          page = 1,
        ),
        QuranAyah(
          2,
          "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ",
          "Hamd, âlemlerin Rabbi olan Allah'a mahsustur.",
          "All praise is due to Allah, Lord of the worlds.",
          juz = 1,
          page = 1,
        ),
        QuranAyah(
          3,
          "ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
          "O, Rahmân ve Rahîm'dir.",
          "The Entirely Merciful, the Especially Merciful.",
          juz = 1,
          page = 1,
        ),
        QuranAyah(
          4,
          "مَٰلِكِ يَوْمِ ٱلدِّينِ",
          "Din (hesap) gününün sahibidir.",
          "Sovereign of the Day of Recompense.",
          juz = 1,
          page = 1,
        ),
        QuranAyah(
          5,
          "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
          "Yalnız sana ibadet eder ve yalnız senden yardım dileriz.",
          "It is You we worship and You we ask for help.",
          juz = 1,
          page = 1,
        ),
        QuranAyah(
          6,
          "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ",
          "Bizi dosdoğru yola ilet.",
          "Guide us to the straight path.",
          juz = 1,
          page = 1,
        ),
        QuranAyah(
          7,
          "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ ٱلْمَغْضُوبِ عَلَيْهِمْ وَلَا ٱلضَّآلِّينَ",
          "Kendilerine nimet verdiklerinin yoluna; gazaba uğramışların ve sapmışların yoluna değil.",
          "The path of those upon whom You have bestowed favor, not of those who have evoked anger or of those who are astray.",
          juz = 1,
          page = 1,
        ),
      ),
    )
    103 -> QuranSurahContent(
      surahNumber = 103,
      isFromCache = true,
      ayahs = listOf(
        QuranAyah(1, "وَٱلْعَصْرِ", "Asra (zamana) andolsun ki,", "By time,", juz = 30, page = 601),
        QuranAyah(2, "إِنَّ ٱلْإِنسَٰنَ لَفِى خُسْرٍ", "İnsan gerçekten ziyan içindedir.", "Indeed, mankind is in loss,", juz = 30, page = 601),
        QuranAyah(
          3,
          "إِلَّا ٱلَّذِينَ ءَامَنُوا۟ وَعَمِلُوا۟ ٱلصَّٰلِحَٰتِ وَتَوَاصَوْا۟ بِٱلْحَقِّ وَتَوَاصَوْا۟ بِٱلصَّبْرِ",
          "Ancak iman edip salih amel işleyenler, birbirlerine hakkı tavsiye edenler ve birbirlerine sabrı tavsiye edenler başka.",
          "Except for those who have believed and done righteous deeds and advised each other to truth and advised each other to patience.",
          juz = 30,
          page = 601,
        ),
      ),
    )
    108 -> QuranSurahContent(
      surahNumber = 108,
      isFromCache = true,
      ayahs = listOf(
        QuranAyah(1, "إِنَّآ أَعْطَيْنَٰكَ ٱلْكَوْثَرَ", "Şüphesiz biz sana Kevser'i verdik.", "Indeed, We have granted you, [O Muhammad], al-Kawthar.", juz = 30, page = 602),
        QuranAyah(2, "فَصَلِّ لِرَبِّكَ وَٱنْحَرْ", "Öyleyse Rabbin için namaz kıl ve kurban kes.", "So pray to your Lord and sacrifice [to Him alone].", juz = 30, page = 602),
        QuranAyah(3, "إِنَّ شَانِئَكَ هُوَ ٱلْأَبْتَرُ", "Doğrusu asıl soyu kesik olan, sana buğzedendir.", "Indeed, your enemy is the one cut off.", juz = 30, page = 602),
      ),
    )
    112 -> QuranSurahContent(
      surahNumber = 112,
      isFromCache = true,
      ayahs = listOf(
        QuranAyah(1, "قُلْ هُوَ ٱللَّهُ أَحَدٌ", "De ki: O Allah birdir.", "Say, \"He is Allah, [who is] One,", juz = 30, page = 604),
        QuranAyah(2, "ٱللَّهُ ٱلصَّمَدُ", "Allah Samed'dir (her şey O'na muhtaçtır, O hiçbir şeye muhtaç değildir).", "Allah, the Eternal Refuge.", juz = 30, page = 604),
        QuranAyah(3, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "O doğurmamış ve doğmamıştır.", "He neither begets nor is born,", juz = 30, page = 604),
        QuranAyah(4, "وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ", "O'nun hiçbir dengi yoktur.", "Nor is there to Him any equivalent.\"", juz = 30, page = 604),
      ),
    )
    113 -> QuranSurahContent(
      surahNumber = 113,
      isFromCache = true,
      ayahs = listOf(
        QuranAyah(1, "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ", "De ki: Sabahın Rabbine sığınırım.", "Say, \"I seek refuge in the Lord of daybreak", juz = 30, page = 604),
        QuranAyah(2, "مِن شَرِّ مَا خَلَقَ", "Yarattığı şeylerin şerrinden,", "From the evil of that which He created", juz = 30, page = 604),
        QuranAyah(3, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "Karanlığı çöktüğü zaman gecenin şerrinden,", "And from the evil of darkness when it settles", juz = 30, page = 604),
        QuranAyah(4, "وَمِن شَرِّ ٱلنَّفَّٰثَٰتِ فِى ٱلْعُقَدِ", "Düğümlere üfüren büyücülerin şerrinden,", "And from the evil of the blowers in knots", juz = 30, page = 604),
        QuranAyah(5, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "Ve haset ettiği zaman hasetçinin şerrinden.", "And from the evil of an envier when he envies.\"", juz = 30, page = 604),
      ),
    )
    114 -> QuranSurahContent(
      surahNumber = 114,
      isFromCache = true,
      ayahs = listOf(
        QuranAyah(1, "قُلْ أَعُوذُ بِرَبِّ ٱلنَّاسِ", "De ki: İnsanların Rabbine sığınırım.", "Say, \"I seek refuge in the Lord of mankind,", juz = 30, page = 604),
        QuranAyah(2, "مَلِكِ ٱلنَّاسِ", "İnsanların hükümdarına,", "The Sovereign of mankind.", juz = 30, page = 604),
        QuranAyah(3, "إِلَٰهِ ٱلنَّاسِ", "İnsanların ilâhına,", "The God of mankind,", juz = 30, page = 604),
        QuranAyah(4, "مِن شَرِّ ٱلْوَسْوَاسِ ٱلْخَنَّاسِ", "Sinsi vesvesecinin şerrinden.", "From the evil of the retreating whisperer -", juz = 30, page = 604),
        QuranAyah(5, "ٱلَّذِى يُوَسْوِسُ فِى صُدُورِ ٱلنَّاسِ", "O ki insanların göğüslerine vesvese verir.", "Who whispers [evil] into the breasts of mankind -", juz = 30, page = 604),
        QuranAyah(6, "مِنَ ٱلْجِنَّةِ وَٱلنَّاسِ", "Gerek cinlerden, gerek insanlardan.", "From among the jinn and mankind.\"", juz = 30, page = 604),
      ),
    )
    else -> null
  }
}
