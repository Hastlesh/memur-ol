package com.celikgames.memurol

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.periodUntil
import kotlinx.datetime.plus

/** Hesaplayıcı listesi (Rehber › Araçlar) */
val HESAPLAYICILAR = listOf(
    "yas" to ("Yaş sınırı hesaplayıcı" to "İlanın son gününde kaç yaşında olacaksın, sınırı geçiyor musun?"),
    "gecerlilik" to ("KPSS puanı geçerliliği" to "Hangi yılın puanı hangi ilanlarda kullanılır?"),
    "kademe" to ("Derece / kademe ilerlemesi" to "Memuriyette yıllara göre derece ve kademen."),
    "izin" to ("Yıllık izin hakkı" to "Hizmet yılına göre kaç gün iznin var?"),
    "boykilo" to ("Boy-kilo hesaplayıcı" to "Zabıta, itfaiye gibi ilanlardaki boy-kilo şartı ve vücut kitle indeksi."),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HesapEkrani(d: UygulamaDurum, tur: String) {
    val baslik = HESAPLAYICILAR.firstOrNull { it.first == tur }?.second?.first ?: "Hesaplayıcı"
    Scaffold(topBar = {
        TopAppBar(title = { Text(baslik) }, navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } })
    }) { ic ->
        Column(Modifier.padding(ic).imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (tur) {
                "yas" -> YasHesap(d)
                "gecerlilik" -> GecerlilikHesap()
                "kademe" -> KademeHesap()
                "izin" -> IzinHesap()
                else -> BoyKiloHesap(d)
            }
        }
    }
}

@Composable
private fun TarihGir(etiket: String, ilk: String, degis: (LocalDate?) -> Unit) {
    var y by remember { mutableStateOf(ilk) }
    val g = gunCoz(y)
    LaunchedEffect(g) { degis(g?.let { LocalDate.parse(it) }) }
    OutlinedTextField(y, { y = it.filter { c -> c.isDigit() || c == '.' }.take(10) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(etiket) },
        placeholder = { Text("GG.AA.YYYY") }, isError = y.isNotBlank() && g == null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
}

@Composable
private fun SayiGir(etiket: String, deger: String, m: Modifier = Modifier.fillMaxWidth(), degis: (String) -> Unit) =
    OutlinedTextField(deger, { degis(it.filter { c -> c.isDigit() }.take(4)) }, m, singleLine = true, label = { Text(etiket) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

@Composable
private fun Sonuc(buyuk: String, alt: String) {
    Kart {
        Text(buyuk, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
        Soluk(alt)
    }
}

private fun isoGun(l: LocalDate) = "${l.dayOfMonth.toString().padStart(2, '0')}.${l.monthNumber.toString().padStart(2, '0')}.${l.year}"

// --- Yaş sınırı
@Composable
private fun YasHesap(d: UygulamaDurum) {
    var dogum by remember { mutableStateOf<LocalDate?>(null) }
    var hedef by remember { mutableStateOf<LocalDate?>(null) }
    var sinir by remember { mutableStateOf("35") }
    TarihGir("Doğum tarihin", d.profil?.dogum?.let { runCatching { isoGun(LocalDate.parse(it)) }.getOrNull() } ?: "") { dogum = it }
    TarihGir("İlanın son günü (boşsa bugün)", "") { hedef = it }
    SayiGir("İlandaki yaş sınırı (ör. 35)", sinir) { sinir = it }
    val b = dogum ?: run { Soluk("Doğum tarihini yaz."); return }
    val h = hedef ?: bugunTr()
    if (h < b) { Soluk("Tarihler ters görünüyor."); return }
    val p = b.periodUntil(h)
    Sonuc("${p.years} yaş ${p.months} ay ${p.days} gün", "${isoGun(h)} tarihinde")
    sinir.toIntOrNull()?.let { s ->
        val dolar = b.plus(DatePeriod(years = s))
        val uygun = h < dolar
        Kart {
            Text(if (uygun) "✓ $s yaşını doldurmamışsın" else "✗ $s yaşını doldurmuşsun", fontWeight = FontWeight.Bold, color = if (uygun) LocalDurum.current.tamam else LocalDurum.current.yok)
            Soluk("$s yaşını ${isoGun(dolar)} günü doldurursun. \"$s yaşını doldurmamış olmak\" şartı için son gün bu tarihten önce olmalı.")
        }
    }
    Soluk("Not: Bazı ilanlarda askerlik süresi yaş sınırına eklenir ya da yaş hesabı başka bir tarihe (ör. sınav tarihi, yılın ilk günü) göre yapılır. Kesin kural ilan metnindedir.")
}

// --- KPSS geçerliliği
@Composable
private fun GecerlilikHesap() {
    var yil by remember { mutableStateOf("2026") }
    SayiGir("KPSS'ye girdiğin yıl", yil) { yil = it }
    val y = yil.toIntOrNull()
    if (y != null && y in 2000..2100) Sonuc("${y + 2} sonuçlarına kadar", "$y KPSS puanın, genel kurala göre iki yıl sonraki ($y + 2) aynı tür KPSS'nin sonuçları açıklanana kadar kullanılır.")
    Kart {
        Baslik("Bilmen gerekenler")
        listOf(
            "Genel kural: KPSS puanları iki yıl geçerlidir; ancak her ilan hangi yılın sınavının ve hangi puan türünün (P3, P93, P94…) geçerli olduğunu kendisi yazar.",
            "Lisans, ön lisans ve ortaöğretim KPSS'leri farklı yıllarda yapılabilir; kendi düzeyinin takvimine ÖSYM'den bak.",
            "Aynı türde birden çok puanın varsa ilan genelde en günceli değil, ilanda yazılı yılı ister.",
        ).forEach { Text("• $it", fontSize = 14.sp) }
    }
}

// --- Derece / kademe
@Composable
private fun KademeHesap() {
    var derece by remember { mutableStateOf("9") }
    var kademe by remember { mutableStateOf("1") }
    var yil by remember { mutableStateOf("5") }
    Soluk("Başladığın derece/kademeyi atama kararında görürsün. Genel kural (657 DMK md. 64): her yıl bir kademe ilerlersin; aynı derecede üç kademe ilerleyince, kadron uygunsa bir üst dereceye geçersin.")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SayiGir("Başlangıç derece", derece, Modifier.weight(1f)) { derece = it }
        SayiGir("Kademe", kademe, Modifier.weight(1f)) { kademe = it }
    }
    SayiGir("Kaç yıl sonrası?", yil) { yil = it }
    val D = derece.toIntOrNull(); val K = kademe.toIntOrNull(); val Y = yil.toIntOrNull()
    if (D == null || K == null || Y == null || D !in 1..15 || K !in 1..9 || Y > 60) return
    // Basit model: her yıl +1 kademe; kademe 3'ü geçince (ve derece > 1 ise) üst derecenin 1. kademesine geçiş
    var d: Int = D; var k: Int = K
    val adimlar = mutableListOf<String>()
    repeat(Y) { i ->
        if (k >= 3 && d > 1) { d -= 1; k = 1 } else k += 1
        if (i < 12) adimlar += "${i + 1}. yıl: $d/$k"
    }
    Sonuc("$d. derece $k. kademe", "$Y yıl sonra (kadro derecen engel olmazsa, kademe ilerlemesi durdurulmadıysa)")
    Kart { Baslik("Yıl yıl"); adimlar.forEach { Text(it, fontSize = 14.sp) }; if (Y > 12) Soluk("…") }
    Soluk("Yüksek lisans, doktora ve bazı hizmet süreleri ek kademe kazandırabilir. Kesin bilgi için kurumunun personel birimine sor.")
}

// --- Yıllık izin
@Composable
private fun IzinHesap() {
    var yil by remember { mutableStateOf("3") }
    SayiGir("Toplam hizmet yılın", yil) { yil = it }
    val y = yil.toIntOrNull() ?: return
    when {
        y < 1 -> Sonuc("Henüz yok", "Yıllık izin, bir yılı dolduran memura verilir.")
        y <= 10 -> Sonuc("20 gün", "Hizmet süresi 1 yıldan 10 yıla kadar (10 dahil) olan memur (657 DMK md. 102).")
        else -> Sonuc("30 gün", "Hizmet süresi 10 yıldan fazla olan memur (657 DMK md. 102).")
    }
    Soluk("Yol süresi olarak en çok 2 gün eklenebilir; kullanılmayan izin yalnız bir sonraki yıla devreder. Sözleşmeli ve işçi personelde kurallar farklıdır.")
}

// --- Boy-kilo
@Composable
private fun BoyKiloHesap(d: UygulamaDurum) {
    var boy by remember { mutableStateOf(d.profil?.boy ?: "") }
    var kilo by remember { mutableStateOf(d.profil?.kilo ?: "") }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SayiGir("Boy (cm)", boy, Modifier.weight(1f)) { boy = it }
        SayiGir("Kilo (kg)", kilo, Modifier.weight(1f)) { kilo = it }
    }
    val B = boy.toIntOrNull(); val K = kilo.toIntOrNull()
    if (B == null || K == null || B !in 100..230 || K !in 30..250) { Soluk("Boyunu ve kilonu yaz."); return }
    val fark = K - (B - 100)
    val bki = K / ((B / 100.0) * (B / 100.0))
    val bkiYazi = (kotlin.math.round(bki * 10) / 10).toString().replace('.', ',')
    Sonuc("Fark: ${if (fark > 0) "+" else ""}$fark kg", "Boyunun 1 metreden fazlası ${B - 100}; kilonla farkı $fark. Birçok zabıta/itfaiye ilanı bu farkın ±10'u geçmemesini ister.")
    Kart {
        Text(if (kotlin.math.abs(fark) <= 10) "✓ ±10 sınırının içindesin" else "✗ ±10 sınırının dışındasın", fontWeight = FontWeight.Bold,
            color = if (kotlin.math.abs(fark) <= 10) LocalDurum.current.tamam else LocalDurum.current.yok)
        Soluk("Vücut kitle indeksi: $bkiYazi " + when { bki < 18.5 -> "(zayıf)"; bki < 25 -> "(normal)"; bki < 30 -> "(fazla kilolu)"; else -> "(obez)" })
    }
    Soluk("İlanlardaki boy alt sınırları ve kilo kuralları kuruma göre değişir; ölçüm sınav günü yapılır. İlan metnindeki rakamlar esastır.")
}
