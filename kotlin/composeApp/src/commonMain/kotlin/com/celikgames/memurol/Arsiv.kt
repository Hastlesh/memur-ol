package com.celikgames.memurol

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.*
import memurol.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/*
 * ÖSYM'nin yayımladığı KPSS merkezî yerleştirme sonuçları (en küçük / en büyük puanlar) ve
 * tercih kılavuzundaki nitelik kodları. Veri uygulamayla gelir (çevrimdışı); kaynak:
 * SartimTamam\veri_osym\ayikla.py → composeResources/files/{taban_arsiv,nitelik}.json
 */

/** L lisans · O ön lisans · M ortaöğretim */
private val DUZEY_AD = mapOf("L" to "Lisans", "O" to "Ön lisans", "M" to "Ortaöğretim", "K" to "Özel koşul")
private val DUZEY_PUAN = mapOf("L" to "P3", "O" to "P93", "M" to "P94")

private fun okulDuzey(okul: Int?): String? = when (okul) { null -> null; 2 -> "M"; 3 -> "O"; else -> "L" }

data class ArsivDonem(val ad: String, val duzey: String, val kaynak: String)
data class ArsivSatir(val donem: Int, val kurum: String, val il: String, val yer: String, val unvan: String,
                      val kontenjan: Int, val yerlesen: Int, val enKucuk: Double, val enBuyuk: Double, val arama: String)
class TabanArsiv(val donemler: List<ArsivDonem>, val satirlar: List<ArsivSatir>)

/** Türkçe büyük/küçük harf farkını ve İ/ı sorununu yok sayan arama anahtarı */
fun aramaAnahtari(s: String): String = buildString {
    for (c in s) append(when (c) {
        'İ', 'I', 'ı', 'i' -> 'i'; 'Ş', 'ş' -> 's'; 'Ğ', 'ğ' -> 'g'; 'Ü', 'ü' -> 'u'; 'Ö', 'ö' -> 'o'; 'Ç', 'ç' -> 'c'
        else -> c.lowercaseChar()
    })
}

/** "ADALET BAKANLIĞI" → "Adalet Bakanlığı" (kısaltmalar korunur) */
private val KISALTMALAR = setOf("A.Ş.", "A.Ş", "T.C.", "PTT", "TCDD", "SGK", "TRT", "AFAD", "MEB", "TÜİK", "BOTAŞ", "TPAO", "TMO", "ÇAYKUR", "TOKİ", "DSİ", "MTA", "KİT",
    "GAP", "KOSGEB", "SPK", "BDDK", "EPDK", "RTÜK", "YÖK", "TBMM", "TSE", "TÜBİTAK", "ÖSYM", "DHMİ", "TEİAŞ", "TEDAŞ", "EÜAŞ",
    "ASKİ", "İSKİ", "BUSKİ", "TİGEM", "TCMB", "MİT", "KKTC", "BİLGEM", "ASELSAN", "TÜRKSAT", "MKE", "TEMSAN", "TKİ", "TTK", "ÇEDAŞ")

fun duzgunYaz(s: String): String =
    // "T.C.DEVLET" gibi bitişik yazılmış öneki ayır: "T.C. Devlet"
    s.replace(Regex("^T\\.C\\.(?=\\S)"), "T.C. ").split(' ').joinToString(" ") { w ->
        if (w in KISALTMALAR) w
        else if (w in BAGLACLAR) BAGLACLAR[w]!!
        // Kelimenin ilk harfi ve "(", "-", "/" sonrası büyük kalır; gerisi Türkçe kurala göre küçülür (I → ı, İ → i)
        else buildString {
            var bas = true
            for (c in w) {
                if (!c.isLetter()) { append(c); bas = c in "(-/"; continue }
                append(if (bas) c else when (c) { 'I' -> 'ı'; 'İ' -> 'i'; else -> c.lowercaseChar() })
                bas = false
            }
        }
    }

// "İLE".lowercase() noktalı i üretir; elle yazıldı
private val BAGLACLAR = mapOf("VE" to "ve", "İLE" to "ile", "VEYA" to "veya", "DA" to "da", "DE" to "de")

object ArsivDeposu {
    private var arsiv: TabanArsiv? = null
    private var nitelik: Map<String, Map<String, String>>? = null
    var nitelikKaynak: String = ""; private set
    /** Nitelik kodlarının alındığı kılavuz (ör. KPSS-2026/2) */
    var nitelikDonem: String = ""; private set

    @OptIn(ExperimentalResourceApi::class)
    suspend fun arsiv(): TabanArsiv = arsiv ?: run {
        val j = Json.parseToJsonElement(Res.readBytes("files/taban_arsiv.json").decodeToString()).jsonObject
        val dn = j["donemler"]!!.jsonArray.map { o -> o.jsonObject.let { ArsivDonem(it["ad"]!!.jsonPrimitive.content, it["duzey"]!!.jsonPrimitive.content, it["kaynak"]!!.jsonPrimitive.content) } }
        val st = j["s"]!!.jsonArray.map { r ->
            val a = r.jsonArray
            val kurum = duzgunYaz(a[1].jsonPrimitive.content); val il = duzgunYaz(a[2].jsonPrimitive.content)
            val unvan = duzgunYaz(a[4].jsonPrimitive.content)
            ArsivSatir(a[0].jsonPrimitive.int, kurum, il, duzgunYaz(a[3].jsonPrimitive.content), unvan,
                a[5].jsonPrimitive.int, a[6].jsonPrimitive.int, a[7].jsonPrimitive.double, a[8].jsonPrimitive.double,
                aramaAnahtari("$kurum $il $unvan"))
        }
        TabanArsiv(dn, st).also { arsiv = it }
    }

    @OptIn(ExperimentalResourceApi::class)
    /** Önce siteden indirilmiş son kılavuz (varsa ve geçerliyse), yoksa uygulamayla gelen kopya. */
    suspend fun nitelikler(): Map<String, Map<String, String>> = nitelik ?: run {
        Depo.oku("nitelikJson")?.let { nitelikCoz(it) } ?: nitelikCoz(Res.readBytes("files/nitelik.json").decodeToString())!!
    }

    /**
     * Yeni tercih kılavuzu çıkınca kodlar uygulama güncellemesi beklemeden siteden gelir
     * (veri_osym\nitelik_yap.py → docs/nitelik.json). Değiştiyse yeni tabloyu döndürür, değişmediyse/olmadıysa null.
     */
    suspend fun nitelikGuncelle(): Map<String, Map<String, String>>? {
        val metin = indir(NITELIK_ADRES)?.takeIf { it.length in 1000..3_000_000 } ?: return null
        val eski = Depo.oku("nitelikJson")
        if (metin == eski) return null
        val tablo = nitelikCoz(metin) ?: return null
        Depo.yaz("nitelikJson", metin)
        return tablo
    }

    private fun nitelikCoz(metin: String): Map<String, Map<String, String>>? = runCatching {
        val j = Json.parseToJsonElement(metin).jsonObject
        val t = listOf("L", "O", "M", "K").filter { j[it] != null }.associateWith { k -> j[k]!!.jsonObject.mapValues { it.value.jsonPrimitive.content } }
        // bozuk ya da eksik dosya eldekinin yerine geçmez
        check(listOf("L", "O", "M").all { (t[it]?.size ?: 0) >= 20 })
        nitelikKaynak = j["kaynak"]?.jsonPrimitive?.content ?: ""
        nitelikDonem = j["donem"]?.jsonPrimitive?.content ?: ""
        nitelik = t
        t
    }.getOrNull()

    private const val NITELIK_ADRES = "https://hastlesh.github.io/memur-ol/nitelik.json"
}

private fun puanYaz(p: Double): String {
    val n = kotlin.math.round(p * 100).toLong()
    return "${n / 100},${(n % 100).toString().padStart(2, '0')}"
}

// ======================= Taban puan arşivi =======================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabanArsivEkrani(d: UygulamaDurum) {
    val arsiv by produceState<TabanArsiv?>(null) { value = runCatching { ArsivDeposu.arsiv() }.getOrNull() }
    val pr = d.profil
    var duzey by remember { mutableStateOf(okulDuzey(pr?.okul) ?: "L") }
    var donem by remember { mutableStateOf(-1) }   // -1 = tüm dönemler
    var ara by remember { mutableStateOf("") }
    var siralama by remember { mutableStateOf(0) } // 0 düşük taban önce · 1 yüksek önce · 2 kuruma göre
    val puanTur = DUZEY_PUAN[duzey]!!
    val benimPuan = pr?.puanlar?.firstOrNull { it.tur == puanTur }?.puan?.replace(',', '.')?.toDoubleOrNull()

    val liste = remember(arsiv, duzey, donem, ara, siralama) {
        val a = arsiv ?: return@remember emptyList()
        val k = aramaAnahtari(ara.trim()).split(' ').filter { it.isNotBlank() }
        val donemAd = if (donem < 0) null else a.donemler.map { it.ad }.distinct().getOrNull(donem)
        a.satirlar.filter { s -> a.donemler[s.donem].duzey == duzey && (donemAd == null || a.donemler[s.donem].ad == donemAd) && k.all { s.arama.contains(it) } }
            .let { L -> when (siralama) { 0 -> L.sortedBy { it.enKucuk }; 1 -> L.sortedByDescending { it.enKucuk }; else -> L.sortedBy { it.kurum } } }
    }
    val donemAdlari = arsiv?.donemler?.map { it.ad }?.distinct().orEmpty()

    Scaffold(topBar = {
        TopAppBar(title = { Text("Taban puan arşivi") }, navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } })
    }) { ic ->
        LazyColumn(Modifier.padding(ic).fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Soluk("ÖSYM'nin KPSS merkezî yerleştirmelerinde her kadroya yerleşen adayların en düşük ve en yüksek puanları. Puanının nereye yettiğini görmek için ara.")
                    OutlinedTextField(ara, { ara = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, null) }, placeholder = { Text("Kurum, unvan ya da il (ör. memur ankara)") })
                }
            }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("L", "O", "M")) { k -> FilterChip(duzey == k, { duzey = k }, { Text("${DUZEY_AD[k]} (${DUZEY_PUAN[k]})") }) }
                }
            }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(donem < 0, { donem = -1 }, { Text("Tüm dönemler") }) }
                    items(donemAdlari.size) { i -> FilterChip(donem == i, { donem = i }, { Text(donemAdlari[i]) }) }
                    item { FilterChip(siralama == 0, { siralama = 0 }, { Text("Düşük taban önce") }) }
                    item { FilterChip(siralama == 1, { siralama = 1 }, { Text("Yüksek taban önce") }) }
                    item { FilterChip(siralama == 2, { siralama = 2 }, { Text("Kuruma göre") }) }
                }
            }
            item {
                Kart(Modifier.padding(horizontal = 16.dp)) {
                    if (benimPuan != null) {
                        val yeter = liste.count { benimPuan >= it.enKucuk }
                        Text("$puanTur puanın: ${puanYaz(benimPuan)}", fontWeight = FontWeight.Bold)
                        Soluk("Listelenen ${kisiYaz(liste.size)} kadronun ${kisiYaz(yeter)} tanesinde bu puan o dönemki en düşük yerleşme puanına eşit ya da üstündeydi.")
                    } else {
                        Text("${kisiYaz(liste.size)} kadro", fontWeight = FontWeight.Bold)
                        Soluk("Profiline $puanTur puanını girersen her kadroda puanının yetip yetmeyeceğini işaretleriz.")
                    }
                }
            }
            if (arsiv == null) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            items(liste.take(300), key = { "${it.donem}|${it.kurum}|${it.il}|${it.yer}|${it.unvan}|${it.enKucuk}" }) { s ->
                ArsivSatirKart(s, arsiv!!.donemler[s.donem].ad, benimPuan)
            }
            if (liste.size > 300) item { Soluk("İlk 300 kadro gösteriliyor. Daha az sonuç için aramayı daralt.", Modifier.padding(horizontal = 20.dp)) }
            if (arsiv != null && liste.isEmpty()) item { Soluk("Bu aramayla kadro bulunamadı.", Modifier.padding(horizontal = 20.dp)) }
            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Soluk("Kaynak: ÖSYM, KPSS yerleştirme sonuçlarına ilişkin en küçük ve en büyük puanlar. Geçmiş puanlar gelecek yerleştirmede aynı çıkacak demek değildir; kontenjan ve aday sayısı her dönem değişir.")
                    arsiv?.donemler?.distinctBy { it.ad }?.forEach { dn ->
                        TextButton(onClick = { disAc(dn.kaynak) }) { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("${dn.ad} sonuçları (osym.gov.tr)") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArsivSatirKart(s: ArsivSatir, donem: String, benim: Double?) {
    val dr = LocalDurum.current
    Kart(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(s.unvan, fontWeight = FontWeight.Bold)
                Soluk("${s.kurum}")
                Soluk("${s.il} · ${s.yer} · $donem")
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(puanYaz(s.enKucuk), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                Soluk("en düşük")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Soluk("En yüksek ${puanYaz(s.enBuyuk)} · ${s.kontenjan} kontenjan, ${s.yerlesen} yerleşen", Modifier.weight(1f))
            if (benim != null) {
                val fark = benim - s.enKucuk
                if (fark >= 0) DurumHap("tamam", "Puanın yeterdi") else DurumHap("yok", "${puanYaz(-fark)} eksik")
            }
        }
        if (s.enBuyuk > s.enKucuk) {
            // Puan aralığı çubuğu: 60–100 ölçeğinde en düşük–en yüksek
            val bas = ((s.enKucuk - 60) / 40).toFloat().coerceIn(0f, 1f); val son = ((s.enBuyuk - 60) / 40).toFloat().coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Row(Modifier.fillMaxSize()) {
                    if (bas > 0f) Spacer(Modifier.weight(bas))
                    Box(Modifier.weight((son - bas).coerceAtLeast(0.01f)).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(dr.tamam))
                    if (son < 1f) Spacer(Modifier.weight(1f - son))
                }
            }
        }
    }
}

// ======================= Nitelik kodu çözücü =======================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NitelikEkrani(d: UygulamaDurum) {
    val tablo by produceState<Map<String, Map<String, String>>?>(null) {
        value = runCatching { ArsivDeposu.nitelikler() }.getOrNull()
        // ekrandakini gösterirken siteden yeni kılavuz kodlarını dene
        runCatching { ArsivDeposu.nitelikGuncelle() }.getOrNull()?.let { value = it }
    }
    var duzey by remember { mutableStateOf(okulDuzey(d.profil?.okul) ?: "L") }
    var ara by remember { mutableStateOf("") }
    val liste = remember(tablo, duzey, ara) {
        val t = tablo ?: return@remember emptyList()
        val q = ara.trim()
        // Kod yazıldıysa (ör. 4001) her düzeyde ara; değilse seçili düzeyde metin ara
        if (q.isNotEmpty() && q.all { it.isDigit() || it == ' ' || it == ',' }) {
            val kodlar = q.split(' ', ',').filter { it.isNotBlank() }
            t.flatMap { (dz, m) -> m.filterKeys { k -> kodlar.any { k.startsWith(it) } }.map { Triple(dz, it.key, it.value) } }.sortedBy { it.second }
        } else {
            val k = aramaAnahtari(q).split(' ').filter { it.isNotBlank() }
            t[duzey].orEmpty().filter { (_, v) -> aramaAnahtari(v).let { a -> k.all { a.contains(it) } } }.map { Triple(duzey, it.key, it.value) }
        }
    }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Nitelik kodu çözücü") }, navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } })
    }) { ic ->
        LazyColumn(Modifier.padding(ic).fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Soluk("KPSS tercih kılavuzundaki kadroların yanında yazan dört haneli kodlar (ör. 4001, 3001, 2001) hangi okul/bölüm şartını; 1101, 6xxx, 7xxx gibi kodlar cinsiyet, sertifika, ehliyet ve kuruma özel şartları gösterir. Kodları yaz (birden çok kodu boşlukla ayır) ya da bölümünü ara.")
                    OutlinedTextField(ara, { ara = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, null) }, placeholder = { Text("Kod (4001) ya da bölüm (hukuk)") })
                }
            }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("L", "O", "M", "K").filter { tablo?.containsKey(it) ?: (it != "K") }) { k -> FilterChip(duzey == k, { duzey = k }, { Text(DUZEY_AD[k]!! + " (${tablo?.get(k)?.size ?: 0})") }) }
                }
            }
            if (tablo == null) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            items(liste.take(200), key = { it.first + it.second }) { (dz, kod, metin) ->
                Kart(Modifier.padding(horizontal = 16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        Box(Modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(kod, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(metin)
                            Soluk(DUZEY_AD[dz]!!)
                        }
                    }
                }
            }
            if (tablo != null && liste.isEmpty()) item { Soluk("Eşleşen kod bulunamadı.", Modifier.padding(horizontal = 20.dp)) }
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Soluk("Kaynak: ÖSYM, ${ArsivDeposu.nitelikDonem.ifEmpty { "KPSS" }} tercih kılavuzu nitelik kodları. Kodlar her kılavuzda güncellenebilir; tercih yapmadan önce o dönemin kılavuzuna bak.")
                    if (ArsivDeposu.nitelikKaynak.isNotEmpty()) TextButton(onClick = { disAc(ArsivDeposu.nitelikKaynak) }) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Kılavuzu aç (osym.gov.tr)")
                    }
                }
            }
        }
    }
}

// ======================= Resmî kaynaklar =======================
val RESMI_KAYNAKLAR = listOf(
    Triple("Kariyer Kapısı", "Kamu iş ilanları ve başvuruların resmî adresi", "https://www.kariyerkapisi.gov.tr"),
    Triple("Kamu İlanları (SBB)", "Strateji ve Bütçe Başkanlığı kamu personel ilanları listesi", "https://kamuilan.sbb.gov.tr"),
    Triple("Resmî Gazete", "Kurumların resmî ilan metinleri (Çeşitli İlanlar)", "https://www.resmigazete.gov.tr"),
    Triple("ÖSYM", "KPSS sınav takvimi, sonuçlar, tercih kılavuzları ve yerleştirme puanları", "https://www.osym.gov.tr"),
    Triple("ÖSYM Aday İşlemleri (AİS)", "Başvuru, sonuç belgesi ve tercih işlemleri", "https://ais.osym.gov.tr"),
    Triple("e-Devlet", "Mezuniyet, adli sicil, askerlik gibi belgeler", "https://www.turkiye.gov.tr"),
    Triple("İŞKUR", "Kamuda sürekli işçi alımları", "https://www.iskur.gov.tr"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaynaklarEkrani(d: UygulamaDurum) {
    Scaffold(topBar = {
        TopAppBar(title = { Text("Resmî kaynaklar") }, navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } })
    }) { ic ->
        LazyColumn(Modifier.padding(ic).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Soluk(RESMI_DEGIL + " Bir ilana başvurmadan önce her zaman aşağıdaki resmî kaynaklardan ilanın aslını kontrol et.") }
            items(RESMI_KAYNAKLAR) { (ad, alt, adres) ->
                Kart(tikla = { disAc(adres) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(ad, fontWeight = FontWeight.Bold); Soluk(alt)
                            Text(adres.removePrefix("https://"), color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                        }
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, "Aç")
                    }
                }
            }
            item { Soluk("Taban puan arşivi ve nitelik kodları ÖSYM'nin yayımladığı belgelerden alınmıştır. Uygulamadaki ilan metinleri kurumların Resmî Gazete'de ve kendi sitelerinde yayımladığı ilanlardan derlenir; her ilan sayfasında kaynağına bağlantı vardır.") }
        }
    }
}
