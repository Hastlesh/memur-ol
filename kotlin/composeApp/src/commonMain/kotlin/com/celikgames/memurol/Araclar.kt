package com.celikgames.memurol

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

// ======================= Araçlar (Rehber sekmesinin başında) =======================
@Composable
fun AraclarBolumu(d: UygulamaDurum) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Araçlar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        AracKart(Icons.Rounded.Leaderboard, "Taban puan arşivi", "ÖSYM yerleştirmelerinde 2.900+ kadronun en düşük ve en yüksek puanı; puanın nereye yeterdi?") { d.git(Ekran.TabanArsiv) }
        AracKart(Icons.Rounded.QrCode, "Nitelik kodu çözücü", "Tercih kılavuzundaki 4001, 3001, 2001 gibi kodların hangi bölümü istediği.") { d.git(Ekran.Nitelik) }
        AracKart(Icons.Rounded.Dashboard, "Başvuru panom", "Takip, başvuru, sınav ve sonuçların tek yerde; notların ve sınav tarihlerin.") { d.git(Ekran.Pano) }
        AracKart(Icons.Rounded.FolderShared, "Belge kasam", "Kimlik, diploma, KPSS sonuç belgesi… fotoğrafları yalnız bu telefonda, elinin altında.") { d.git(Ekran.Kasa) }
        AracKart(Icons.Rounded.CalendarMonth, "Başvuru takvimi", "Açık ilanların son günleri ay ay; dokun, takvimine ekle.") { d.git(Ekran.Takvim) }
        AracKart(Icons.Rounded.Calculate, "KPSS net hesaplayıcı", "Ders ders doğru-yanlışını gir, netini gör; denemelerini kaydet, gelişimini izle.") { d.git(Ekran.NetHesap) }
        var hepsi by remember { mutableStateOf(false) }
        (if (hepsi) HESAPLAYICILAR else HESAPLAYICILAR.take(2)).forEach { (k, v) ->
            AracKart(Icons.Rounded.Functions, v.first, v.second) { d.git(Ekran.Hesap(k)) }
        }
        if (!hepsi) TextButton(onClick = { hepsi = true }) { Text("Tüm hesaplayıcılar (${HESAPLAYICILAR.size})") }
        AracKart(Icons.Rounded.VerifiedUser, "Resmî kaynaklar", "Kariyer Kapısı, Resmî Gazete, ÖSYM, e-Devlet: ilanın aslını buradan kontrol et.") { d.git(Ekran.Kaynaklar) }
    }
}

@Composable
private fun AracKart(ikon: ImageVector, baslik: String, alt: String, tikla: () -> Unit) {
    Kart(tikla = tikla) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(ikon, null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f)) { Text(baslik, fontWeight = FontWeight.Bold); Soluk(alt) }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
        }
    }
}

// ======================= Başvuru takvimi =======================
private data class TakvimOge(val ilan: Ilan, val poz: Pozisyon?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TakvimEkrani(d: UygulamaDurum) {
    val bugun = remember { bugunTr() }
    var benim by remember { mutableStateOf(d.profil != null) }
    var ay by remember { mutableStateOf(LocalDate(bugun.year, bugun.monthNumber, 1)) }
    val s = d.sonuc
    // Gün → o gün son günü olanlar. "Benim için": uygun / kontrol / takip (başvurdukların hariç) · "Tümü": ilan ilan
    val harita: Map<LocalDate, List<TakvimOge>> = remember(s, d.takip, benim) {
        val L = s?.ilanlar.orEmpty().filter { it.sure.son != null }
        val ogeler = if (benim) L.flatMap { x ->
            x.pozisyonlar.filter { z -> (z.grup != "uymuyor" || d.takip[z.anahtar] == "takip") && d.takip[z.anahtar] !in BASVURU_SONRASI }.map { TakvimOge(x, it) }
        } else L.map { TakvimOge(it, null) }
        ogeler.mapNotNull { o -> gunTr(o.ilan.sure.son)?.let { it to o } }.groupBy({ it.first }, { it.second })
    }
    var secili by remember(harita) { mutableStateOf(harita.keys.filter { it >= bugun }.minOrNull() ?: bugun) }
    LaunchedEffect(secili) { if (secili.year != ay.year || secili.monthNumber != ay.monthNumber) ay = LocalDate(secili.year, secili.monthNumber, 1) }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Başvuru takvimi") }, navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } })
    }) { ic ->
        LazyColumn(Modifier.padding(ic), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (d.profil != null) FilterChip(benim, { benim = true }, { Text("Benim için") })
                    FilterChip(!benim, { benim = false }, { Text("Tüm ilanlar") })
                }
            }
            item { AyIzgara(ay, bugun, secili, harita, { ay = it }, { secili = it }) }
            val L = harita[secili].orEmpty()
            item {
                Text("${secili.dayOfMonth} ${AYLAR[secili.monthNumber - 1]} · " + if (L.isEmpty()) "bu gün biten başvuru yok" else "${L.size} başvurunun son günü",
                    Modifier.padding(horizontal = 20.dp), fontWeight = FontWeight.Bold)
            }
            items(L, key = { it.ilan.id + "|" + (it.poz?.anahtar ?: "") }) { o -> TakvimSatir(d, o) }
            if (harita.isEmpty() && s != null) item { Soluk(if (benim) "Sana uyan ya da takip ettiğin pozisyon yok. \"Tüm ilanlar\"a geç." else "Açık ilan yok.", Modifier.padding(horizontal = 20.dp)) }
            item { Soluk("Koyu renkli günler: o gün başvurusu biten ilan var. Sayı: kaç başvuru. Tarihler ilan metninden okunur; kesin tarih için ilanın aslına bak.", Modifier.padding(horizontal = 20.dp)) }
        }
    }
}

@Composable
private fun AyIzgara(ay: LocalDate, bugun: LocalDate, secili: LocalDate, harita: Map<LocalDate, List<TakvimOge>>, ayDegis: (LocalDate) -> Unit, sec: (LocalDate) -> Unit) {
    val AY_TAM = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
    val gunSayisi = ay.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1)).dayOfMonth
    val bosluk = ay.dayOfWeek.ordinal   // Pazartesi = 0
    val dr = LocalDurum.current
    Kart(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { ayDegis(ay.minus(DatePeriod(months = 1))) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Önceki ay") }
            val n = harita.filterKeys { it.year == ay.year && it.monthNumber == ay.monthNumber }.values.sumOf { it.size }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${AY_TAM[ay.monthNumber - 1]} ${ay.year}", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Soluk(if (n > 0) "$n son gün" else "bu ay son gün yok")
            }
            IconButton(onClick = { ayDegis(ay.plus(DatePeriod(months = 1))) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Sonraki ay") }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz").forEach { Text(it, Modifier.weight(1f), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        }
        val hucreler = List(bosluk) { null } + (1..gunSayisi).map { LocalDate(ay.year, ay.monthNumber, it) }
        hucreler.chunked(7).forEach { hafta ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (0 until 7).forEach { i ->
                    val g = hafta.getOrNull(i)
                    Box(Modifier.weight(1f).aspectRatio(1f)) {
                        if (g != null) {
                            val n = harita[g]?.size ?: 0
                            val sec = g == secili
                            val zemin = when { sec -> MaterialTheme.colorScheme.primary; n > 0 -> MaterialTheme.colorScheme.primaryContainer; else -> MaterialTheme.colorScheme.surface }
                            val yazi = if (sec) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            Column(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(zemin)
                                .then(if (g == bugun && !sec) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)) else Modifier)
                                .clickableNoRipple { sec(g) },
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text("${g.dayOfMonth}", fontWeight = if (n > 0) FontWeight.ExtraBold else FontWeight.Normal, fontSize = 15.sp,
                                    color = if (g < bugun && !sec) yazi.copy(alpha = .4f) else yazi)
                                if (n > 0) Text("$n", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (sec) yazi else dr.mercan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TakvimSatir(d: UygulamaDurum, o: TakvimOge) {
    val x = o.ilan; val z = o.poz
    Kart(Modifier.padding(horizontal = 16.dp), tikla = { d.git(Ekran.IlanAyrinti(x.id, z?.anahtar)) }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (z != null) DurumHap(z.grup, when { d.takip[z.anahtar] == "takip" -> "Takipte"; z.grup == "uygun" -> "Uygun"; z.grup == "bak" -> "Kontrol"; else -> "Takip" })
                    else { val u = x.pozisyonlar.count { it.grup == "uygun" }; if (u > 0) DurumHap("uygun", "$u uygun") }
                }
                Text(z?.ad ?: x.konuKisa, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Soluk(x.kurumKisa)
            }
            IconButton(onClick = { sonGunuTakvimeEkle(x, z) }) { Icon(Icons.Rounded.EditCalendar, "Takvimime ekle", tint = MaterialTheme.colorScheme.primary) }
        }
    }
}

/** Son günü telefonun takvimine ekler (kişi kaydetmeden önce görür) */
fun sonGunuTakvimeEkle(x: Ilan, z: Pozisyon?) {
    val son = x.sure.son ?: return
    val gun = gunTr(son)?.toString() ?: son.take(10)
    Istatistik.olay("takvime_ekle", "kurum" to x.kurumKisa)
    takvimeEkle("Son gün: " + (z?.ad ?: x.konuKisa) + " · " + x.kurumKisa,
        x.kurum + "\n" + x.konu + "\n\n" + (x.ozet.link ?: x.kaynak ?: "") + "\n\nMemur Ol ile eklendi. Kesin tarih için ilanın aslına bak.", gun)
}

// ======================= KPSS net hesaplayıcı =======================
private data class Ders(val ad: String, val soru: Int, val gy: Boolean)
private val DERSLER = listOf(Ders("Türkçe", 30, true), Ders("Matematik", 30, true), Ders("Tarih", 27, false), Ders("Coğrafya", 18, false), Ders("Vatandaşlık", 9, false), Ders("Güncel bilgiler", 6, false))

@Serializable data class Deneme(val tarih: String, val gy: Double, val gk: Double)

private fun netYaz(n: Double): String { val r = kotlin.math.round(n * 100) / 100; return r.toString().removeSuffix(".0").replace('.', ',') }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetHesapEkrani(d: UygulamaDurum) {
    val dogru = remember { mutableStateListOf(*Array(DERSLER.size) { "" }) }
    val yanlis = remember { mutableStateListOf(*Array(DERSLER.size) { "" }) }
    var gecmis by remember { mutableStateOf(Depo.oku("denemeler")?.let { runCatching { JSON.decodeFromString(ListSerializer(Deneme.serializer()), it) }.getOrNull() } ?: emptyList()) }
    fun sayi(s: String) = s.toIntOrNull() ?: 0
    val netler = DERSLER.indices.map { i -> sayi(dogru[i]) - sayi(yanlis[i]) / 4.0 }
    val hatali = DERSLER.indices.map { i -> sayi(dogru[i]) + sayi(yanlis[i]) > DERSLER[i].soru }
    val gy = DERSLER.indices.filter { DERSLER[it].gy }.sumOf { netler[it] }
    val gk = DERSLER.indices.filter { !DERSLER[it].gy }.sumOf { netler[it] }
    val bos = DERSLER.indices.sumOf { (DERSLER[it].soru - sayi(dogru[it]) - sayi(yanlis[it])).coerceAtLeast(0) }
    val girildi = DERSLER.indices.any { dogru[it].isNotBlank() || yanlis[it].isNotBlank() }

    Scaffold(topBar = {
        TopAppBar(title = { Text("KPSS net hesaplayıcı") }, navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } })
    }) { ic ->
        LazyColumn(Modifier.padding(ic).imePadding(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Kart(Modifier.padding(horizontal = 16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NetKutu("Genel Yetenek", gy, 60, Modifier.weight(1f)); NetKutu("Genel Kültür", gk, 60, Modifier.weight(1f)); NetKutu("Toplam", gy + gk, 120, Modifier.weight(1f))
                    }
                    Soluk("Boş: $bos soru · 4 yanlış 1 doğruyu götürür.")
                }
            }
            items(DERSLER.size) { i ->
                val ders = DERSLER[i]
                Kart(Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(ders.ad, fontWeight = FontWeight.Bold); Soluk("${ders.soru} soru · " + if (ders.gy) "Genel Yetenek" else "Genel Kültür") }
                        Text(netYaz(netler[i]) + " net", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SayiAlan("Doğru", dogru[i], Modifier.weight(1f), hatali[i]) { dogru[i] = it }
                        SayiAlan("Yanlış", yanlis[i], Modifier.weight(1f), hatali[i]) { yanlis[i] = it }
                    }
                    if (hatali[i]) Text("Doğru + yanlış ${ders.soru}'u geçemez.", color = LocalDurum.current.yok, fontSize = 13.sp)
                }
            }
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val yeni = (listOf(Deneme(simdiIso(), gy, gk)) + gecmis).take(30)
                        gecmis = yeni; Depo.yaz("denemeler", JSON.encodeToString(ListSerializer(Deneme.serializer()), yeni))
                        Istatistik.olay("net_kaydet")
                        DERSLER.indices.forEach { dogru[it] = ""; yanlis[it] = "" }
                    }, Modifier.fillMaxWidth().height(52.dp), enabled = girildi && hatali.none { it }) {
                        Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(8.dp)); Text("Denemeyi kaydet")
                    }
                    Soluk("KPSS puanı, ÖSYM'nin o yılki ortalama ve standart sapmasıyla hesaplanır; bu yüzden netten kesin puan çıkarılamaz. Burada netini ve gelişimini görürsün.")
                }
            }
            if (gecmis.isNotEmpty()) {
                item { GelisimKart(gecmis) }
                items(gecmis.size) { i ->
                    val g = gecmis[i]
                    Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(zamanTr(g.tarih) ?: g.tarih.take(10), Modifier.weight(1f), fontSize = 14.sp)
                        Soluk("GY ${netYaz(g.gy)} · GK ${netYaz(g.gk)}  ")
                        Text(netYaz(g.gy + g.gk), fontWeight = FontWeight.Bold)
                        IconButton(onClick = {
                            val yeni = gecmis.toMutableList().apply { removeAt(i) }
                            gecmis = yeni; Depo.yaz("denemeler", JSON.encodeToString(ListSerializer(Deneme.serializer()), yeni))
                        }) { Icon(Icons.Rounded.Close, "Sil", Modifier.size(18.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NetKutu(ad: String, net: Double, tavan: Int, m: Modifier) {
    Column(m.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(netYaz(net), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
        Text(ad, fontSize = 12.sp); Text("/ $tavan", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SayiAlan(ad: String, deger: String, m: Modifier, hata: Boolean, degis: (String) -> Unit) =
    OutlinedTextField(deger, { yeni -> degis(yeni.filter { it.isDigit() }.take(2)) }, m, label = { Text(ad) }, singleLine = true, isError = hata,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp))

/** Son denemelerin toplam neti: çubuk grafik (eskiden yeniye) */
@Composable
private fun GelisimKart(L: List<Deneme>) {
    val son = L.take(10).reversed()
    val enCok = son.maxOf { it.gy + it.gk }.coerceAtLeast(1.0)
    Kart(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Baslik("Gelişimin"); Spacer(Modifier.weight(1f))
            if (L.size >= 2) { val fark = (L[0].gy + L[0].gk) - (L[1].gy + L[1].gk); Soluk((if (fark >= 0) "+" else "") + netYaz(fark) + " net (son deneme)") }
        }
        Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            son.forEach { g ->
                val t = g.gy + g.gk
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(netYaz(t), fontSize = 10.sp, maxLines = 1)
                    Box(Modifier.fillMaxWidth().height((90 * (t / enCok)).coerceAtLeast(2.0).dp).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).background(MaterialTheme.colorScheme.primary))
                }
            }
        }
        Soluk("Son ${son.size} denemenin toplam neti")
    }
}
