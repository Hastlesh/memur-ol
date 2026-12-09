package com.celikgames.memurol

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.daysUntil

// ======================= KPSS konu listesi (GY-GK) =======================
val KONULAR: List<Pair<String, List<String>>> = listOf(
    "Türkçe" to listOf("Sözcükte anlam", "Cümlede anlam", "Paragraf", "Ses bilgisi", "Yapı bilgisi", "Sözcük türleri", "Cümle ögeleri", "Cümle türleri", "Yazım kuralları", "Noktalama", "Anlatım bozuklukları", "Sözel mantık"),
    "Matematik" to listOf("Temel kavramlar", "Sayı basamakları", "Bölme-bölünebilme", "Asal çarpanlar, EBOB-EKOK", "Rasyonel sayılar", "Üslü-köklü sayılar", "Çarpanlara ayırma", "Oran-orantı", "Denklemler", "Sayı problemleri", "Yaş problemleri", "Yüzde, kâr-zarar, faiz", "İşçi-havuz problemleri", "Hız problemleri", "Kümeler", "Fonksiyonlar", "Permütasyon-kombinasyon-olasılık", "Sayısal mantık", "Tablo-grafik yorumlama", "Geometri: açılar ve üçgenler", "Geometri: dörtgenler ve çember", "Geometri: alan-hacim, analitik"),
    "Tarih" to listOf("İslamiyet öncesi Türk tarihi", "İlk Türk-İslam devletleri", "Osmanlı kuruluş ve yükselme", "Osmanlı kültür ve medeniyeti", "Osmanlı duraklama-gerileme", "Osmanlı dağılma dönemi", "XX. yüzyıl başında Osmanlı", "Kurtuluş Savaşı hazırlık", "Kurtuluş Savaşı cepheler", "Atatürk ilke ve inkılapları", "Atatürk dönemi iç ve dış politika", "Çağdaş Türk ve dünya tarihi"),
    "Coğrafya" to listOf("Türkiye'nin coğrafi konumu", "Yer şekilleri", "İklim ve bitki örtüsü", "Nüfus ve yerleşme", "Tarım ve hayvancılık", "Madenler ve enerji", "Sanayi, ulaşım, ticaret, turizm", "Bölgeler ve çevre sorunları"),
    "Vatandaşlık" to listOf("Hukukun temel kavramları", "Anayasa hukukuna giriş", "1982 Anayasası temel ilkeler", "Temel hak ve ödevler", "Yasama", "Yürütme", "Yargı", "İdare hukuku"),
    "Güncel bilgiler" to listOf("Türkiye ve dünyada güncel olaylar", "Uluslararası kuruluşlar", "Kültür, sanat, spor gelişmeleri"),
)
private val TOPLAM_KONU = KONULAR.sumOf { it.second.size }

// ======================= Bilgi kartları (değişmeyen temel bilgiler) =======================
val KARTLAR: List<Pair<String, List<Pair<String, String>>>> = listOf(
    "Anayasa (1982)" to listOf(
        "Madde sayısı" to "1982 Anayasası 177 madde ve geçici maddelerden oluşur.",
        "Değiştirilemez maddeler" to "İlk üç madde (devletin şekli, nitelikleri, bütünlüğü-dili-bayrağı-marşı-başkenti) değiştirilemez; 4. madde bunu hükme bağlar.",
        "TBMM" to "Türkiye Büyük Millet Meclisi 600 milletvekilinden oluşur; seçimler beş yılda bir yapılır.",
        "Milletvekili seçilme yaşı" to "18 yaşını dolduran her Türk milletvekili seçilebilir (diğer şartlarla).",
        "Cumhurbaşkanı" to "Görev süresi 5 yıl; bir kişi en fazla iki defa seçilebilir. Aday olmak için 40 yaşını doldurmuş ve yükseköğrenim yapmış olmak gerekir.",
        "Anayasa Mahkemesi" to "15 üyeden oluşur.",
        "Hâkimler ve Savcılar Kurulu" to "13 üyeden oluşur.",
    ),
    "Tarih şeridi" to listOf(
        "1071" to "Malazgirt Savaşı: Anadolu'nun kapıları Türklere açıldı.",
        "1299" to "Osmanlı Beyliği'nin kuruluşu (genel kabul).",
        "1453" to "İstanbul'un fethi.",
        "1839" to "Tanzimat Fermanı.",
        "1876" to "Kanun-i Esasi ve I. Meşrutiyet.",
        "1908" to "II. Meşrutiyet.",
        "19 Mayıs 1919" to "Mustafa Kemal Samsun'a çıktı.",
        "23 Nisan 1920" to "TBMM açıldı.",
        "1921" to "Sakarya Meydan Muharebesi; Teşkilat-ı Esasiye.",
        "26–30 Ağustos 1922" to "Büyük Taarruz ve Başkomutanlık Meydan Muharebesi.",
        "24 Temmuz 1923" to "Lozan Antlaşması.",
        "29 Ekim 1923" to "Cumhuriyetin ilanı.",
        "3 Mart 1924" to "Halifeliğin kaldırılması, Tevhid-i Tedrisat.",
        "1 Kasım 1928" to "Yeni Türk harflerinin kabulü.",
        "1934" to "Soyadı Kanunu; 5 Aralık'ta kadınlara milletvekili seçme ve seçilme hakkı.",
    ),
    "Coğrafya" to listOf(
        "İl ve bölge" to "Türkiye'de 81 il ve 7 coğrafi bölge vardır.",
        "Konum" to "36°–42° kuzey enlemleri ile 26°–45° doğu boylamları arasında.",
        "Yerel saat farkı" to "Doğu ile batı uçları arasında 19 boylam, 76 dakika fark vardır.",
        "En yüksek dağ" to "Ağrı Dağı (5137 m).",
        "En büyük göl" to "Van Gölü.",
        "En uzun akarsu" to "Tamamı Türkiye'de akan en uzun akarsu Kızılırmak'tır.",
        "En geniş ova" to "Konya Ovası.",
    ),
    "Matematik formülleri" to listOf(
        "Ardışık sayılar" to "1'den n'ye kadar toplam: n·(n+1)/2",
        "Yüzde" to "a'nın %b'si = a·b/100",
        "Kâr" to "Kâr = Satış − Maliyet; kâr yüzdesi maliyet üzerinden hesaplanır.",
        "Basit faiz" to "Faiz = Ana para · Yıllık oran · Yıl / 100",
        "Hız" to "Yol = Hız · Zaman",
        "İşçi problemi" to "Birlikte süre t için: 1/a + 1/b = 1/t",
        "Üçgen alanı" to "Taban · Yükseklik / 2",
        "Daire" to "Alan πr², çevre 2πr",
    ),
)

// ======================= Ekran =======================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalismaEkrani(d: UygulamaDurum) {
    var sekme by remember { mutableStateOf(0) }
    val sekmeler = listOf("Özet", "Konular", "Odak", "Yanlışlar", "Kartlar")
    Scaffold(topBar = {
        Column {
            TopAppBar(title = { Text("KPSS çalışma") }, navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } })
            ScrollableTabRow(sekme, edgePadding = 12.dp) { sekmeler.forEachIndexed { i, ad -> Tab(sekme == i, { sekme = i }, text = { Text(ad) }) } }
        }
    }) { ic ->
        Box(Modifier.padding(ic).fillMaxSize()) {
            when (sekme) {
                0 -> CalismaOzet(d) { sekme = it }
                1 -> KonuListesi(d)
                2 -> OdakSayaci(d)
                3 -> YanlisDefteri(d)
                else -> BilgiKartlari()
            }
        }
    }
}

/** Arka arkaya çalışılan gün sayısı (bugün ya da dün biten) */
private fun seri(c: Map<String, Int>, bugun: LocalDate): Int {
    var g = if ((c[bugun.toString()] ?: 0) > 0) bugun else bugun.minus(DatePeriod(days = 1))
    var n = 0
    while ((c[g.toString()] ?: 0) > 0 && n < 1000) { n++; g = g.minus(DatePeriod(days = 1)) }
    return n
}

@Composable
private fun CalismaOzet(d: UygulamaDurum, git: (Int) -> Unit) {
    val bugun = remember { bugunTr() }
    val c = d.ek.calisma
    val biten = d.ek.konular.size
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Kart {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("🔥 ${seri(c, bugun)}" to "gün seri", "${c[bugun.toString()] ?: 0} dk" to "bugün", "$biten/$TOPLAM_KONU" to "konu bitti").forEach { (b, a) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(b, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary); Text(a, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        item { PlanKart(d, bugun) }
        item { HaftaGrafik(c, bugun) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { git(2) }, Modifier.weight(1f)) { Icon(Icons.Rounded.Timer, null); Spacer(Modifier.width(6.dp)); Text("Odaklan") }
                OutlinedButton(onClick = { git(1) }, Modifier.weight(1f)) { Text("Konular") }
            }
        }
        item { OutlinedButton(onClick = { d.git(Ekran.NetHesap) }, Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Calculate, null); Spacer(Modifier.width(6.dp)); Text("Deneme netlerini kaydet") } }
    }
}

/** Sınava kalan gün ve günlük konu hedefi */
@Composable
private fun PlanKart(d: UygulamaDurum, bugun: LocalDate) {
    var yazi by remember { mutableStateOf("") }
    val sinav = d.ek.kpssGunu?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    Kart {
        Baslik("Çalışma planı")
        if (sinav != null && sinav >= bugun) {
            val kalan = bugun.daysUntil(sinav)
            val konu = TOPLAM_KONU - d.ek.konular.size
            Text("Sınava $kalan gün", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
            Soluk(if (konu <= 0) "Tüm konular bitti, şimdi deneme ve tekrar zamanı." else if (kalan <= 0) "Bugün sınav günü. Başarılar!"
                  else "Kalan $konu konu için günde yaklaşık ${(konu + kalan - 1) / kalan} konu; son 2 haftayı tekrara ayırırsan günde ${(konu + (kalan - 14).coerceAtLeast(1) - 1) / (kalan - 14).coerceAtLeast(1)}.")
            TextButton(onClick = { d.ek.kpssGunuYaz(null) }) { Text("Sınav tarihini değiştir") }
        } else {
            Soluk("KPSS tarihini ÖSYM takviminden bakıp yaz; kalan güne göre günlük hedefini çıkaralım.")
            OutlinedTextField(yazi, { yazi = it.filter { c -> c.isDigit() || c == '.' }.take(10); gunCoz(yazi)?.let { g -> d.ek.kpssGunuYaz(g) } },
                Modifier.fillMaxWidth(), singleLine = true, label = { Text("Sınav tarihi (GG.AA.YYYY)") },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
        }
    }
}

@Composable
private fun HaftaGrafik(c: Map<String, Int>, bugun: LocalDate) {
    val gunler = (6 downTo 0).map { bugun.minus(DatePeriod(days = it)) }
    val enCok = gunler.maxOf { c[it.toString()] ?: 0 }.coerceAtLeast(30)
    val GUN = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
    Kart {
        Row { Baslik("Son 7 gün", Modifier.weight(1f)); Soluk("${gunler.sumOf { c[it.toString()] ?: 0 }} dk") }
        Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            gunler.forEach { g ->
                val dk = c[g.toString()] ?: 0
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (dk > 0) Text("$dk", fontSize = 10.sp)
                    Box(Modifier.fillMaxWidth().height((80f * dk / enCok).coerceAtLeast(3f).dp).clip(RoundedCornerShape(6.dp))
                        .background(if (dk > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant))
                    Text(GUN[g.dayOfWeek.ordinal], fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun KonuListesi(d: UygulamaDurum) {
    val acik = remember { mutableStateMapOf<String, Boolean>() }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Soluk("Bitirdiğin konuları işaretle. Dağılım ÖSYM'nin GY-GK testindeki ağırlığa göre düzenlenmiştir.") }
        KONULAR.forEach { (ders, L) ->
            val n = L.count { "$ders|$it" in d.ek.konular }
            item(key = ders) {
                Kart(tikla = { acik[ders] = !(acik[ders] ?: false) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ders, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Soluk("$n/${L.size}")
                        Icon(if (acik[ders] == true) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                    }
                    Cubuk(n.toFloat() / L.size, if (n == L.size) LocalDurum.current.tamam else MaterialTheme.colorScheme.primary)
                    if (acik[ders] == true) L.forEach { k ->
                        val id = "$ders|$k"
                        Row(Modifier.fillMaxWidth().clickable { d.ek.konuDegis(id) }, verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(id in d.ek.konular, { d.ek.konuDegis(id) }); Text(k, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

/** Odak sayacı (25 dk çalış / 5 dk mola). Yalnız bu ekran açıkken sayar; çıkınca geçen süre kaydedilir. */
@Composable
private fun OdakSayaci(d: UygulamaDurum) {
    var sure by remember { mutableStateOf(25) }
    var kalan by remember { mutableStateOf(25 * 60) }
    var calisiyor by remember { mutableStateOf(false) }
    var gecen by remember { mutableStateOf(0) }   // kaydedilmemiş saniye
    fun kaydet() { if (gecen >= 60) { d.ek.calismaEkle(bugunTr().toString(), gecen / 60); gecen %= 60 } }
    LaunchedEffect(calisiyor) {
        while (calisiyor && kalan > 0) { delay(1000); kalan--; if (sure != 5) gecen++ }   // mola süresi sayılmaz
        if (calisiyor && kalan == 0) { calisiyor = false; kaydet(); runCatching { Telefon.titret() } }
    }
    val sonGecen by rememberUpdatedState(gecen)
    DisposableEffect(Unit) { onDispose { if (sonGecen >= 60) d.ek.calismaEkle(bugunTr().toString(), sonGecen / 60) } }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(25, 45, 5).forEach { m -> FilterChip(sure == m, { if (!calisiyor) { kaydet(); sure = m; kalan = m * 60 } }, { Text(if (m == 5) "Mola 5" else "$m dk") }) }
        }
        Halka(listOf(((sure * 60 - kalan) * 100 / (sure * 60)).coerceAtLeast(0) to MaterialTheme.colorScheme.primary), 220.dp, 14.dp, MaterialTheme.colorScheme.surfaceVariant) {
            Text("${(kalan / 60).toString().padStart(2, '0')}:${(kalan % 60).toString().padStart(2, '0')}", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { if (kalan == 0) kalan = sure * 60; calisiyor = !calisiyor; if (!calisiyor) kaydet() }, Modifier.height(52.dp)) {
                Icon(if (calisiyor) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text(if (calisiyor) "Duraklat" else "Başlat")
            }
            OutlinedButton(onClick = { calisiyor = false; kaydet(); kalan = sure * 60 }, Modifier.height(52.dp)) { Icon(Icons.Rounded.Replay, null); Spacer(Modifier.width(6.dp)); Text("Sıfırla") }
        }
        Soluk("Bugün: ${d.ek.calisma[bugunTr().toString()] ?: 0} dk çalıştın. Sayaç ekran açıkken çalışır; molalar çalışma süresine eklenmez.")
        if (sure == 5) Soluk("Mola süresi çalışma süresine yazılmaz.")
    }
}

@Composable
private fun YanlisDefteri(d: UygulamaDurum) {
    var ders by remember { mutableStateOf(KONULAR.first().first) }
    var metin by remember { mutableStateOf("") }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Kart {
                Baslik("Yanlış yaptığın soruyu not al")
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(KONULAR.map { it.first }) { k -> FilterChip(ders == k, { ders = k }, { Text(k, fontSize = 12.sp) }) }
                }
                OutlinedTextField(metin, { metin = it.take(1000) }, Modifier.fillMaxWidth(), minLines = 3, placeholder = { Text("Soru ne soruyordu, doğrusu ne, neden yanıldın?") })
                Button(onClick = { d.ek.yanlisEkle(YanlisNot(simdiIso(), ders, metin.trim())); metin = "" }, enabled = metin.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Deftere ekle") }
            }
        }
        if (d.ek.yanlislar.isEmpty()) item { Soluk("Defterin boş. Yanlışlarını yazıp sınavdan önce tekrar et.") }
        items(d.ek.yanlislar.size) { i ->
            val n = d.ek.yanlislar[i]
            Kart {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DurumHap("bak", n.ders); Spacer(Modifier.width(8.dp)); Soluk(zamanTr(n.tarih) ?: ""); Spacer(Modifier.weight(1f))
                    IconButton(onClick = { d.ek.yanlisSil(i) }) { Icon(Icons.Rounded.Delete, "Sil") }
                }
                Text(n.metin, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun BilgiKartlari() {
    var kat by remember { mutableStateOf(0) }
    var i by remember(kat) { mutableStateOf(0) }
    var cevir by remember(kat, i) { mutableStateOf(false) }
    val L = KARTLAR[kat].second
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(KARTLAR.size) { k -> FilterChip(kat == k, { kat = k }, { Text(KARTLAR[k].first) }) }
        }
        val (on, arka) = L[i]
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))
            .background(if (cevir) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface).clickable { cevir = !cevir }.padding(24.dp),
            contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (cevir) arka else on, fontSize = if (cevir) 18.sp else 26.sp, fontWeight = if (cevir) FontWeight.Normal else FontWeight.ExtraBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                if (!cevir) Soluk("Cevabı görmek için dokun")
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { i = (i - 1 + L.size) % L.size }) { Text("Önceki") }
            Text("${i + 1} / ${L.size}", Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Button(onClick = { i = (i + 1) % L.size }) { Text("Sonraki") }
        }
        Soluk("Kartlar değişmeyen temel bilgilerdir; güncel değişiklikler için resmî kaynaklara bak.")
    }
}
