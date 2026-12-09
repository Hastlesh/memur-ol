package com.celikgames.memurol

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ======================= Başvuru panosu =======================
private data class PanoOge(val anahtar: String, val asama: String, val ilan: Ilan?, val poz: Pozisyon?, val arsiv: ArsivKayit?) {
    val ad get() = poz?.let { if (it.i >= 0) it.ad else ilan?.konuKisa } ?: arsiv?.ad ?: "Kayıt"
    val kurum get() = ilan?.kurumKisa ?: arsiv?.kurum ?: ""
    val ilanId get() = ilan?.id ?: arsiv?.ilanId
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanoEkrani(d: UygulamaDurum) {
    // Pano: listedeki (canlı) pozisyonlar + süresi geçip listeden düşmüş arşiv kayıtları
    val ogeler = remember(d.takip, d.sonuc, d.ek.arsiv) {
        val canli = d.tumPozisyonlar().associateBy { it.second.anahtar }
        d.takip.map { (k, a) -> PanoOge(k, a, canli[k]?.first, canli[k]?.second, d.ek.arsiv[k]) }
    }
    var sekme by remember { mutableStateOf(0) }
    val gruplar = listOf("Takipte" to setOf("takip"), "Başvurdum" to setOf("basvurdum", "sinav"), "Sonuçlanan" to setOf("kazandim", "yedek", "olmadi"))
    Scaffold(topBar = {
        TopAppBar(title = { Text("Başvuru panom") }, navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } })
    }) { ic ->
        LazyColumn(Modifier.padding(ic), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { PanoOzet(ogeler) }
            item {
                TabRow(sekme, Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(14.dp))) {
                    gruplar.forEachIndexed { i, (ad, S) -> Tab(sekme == i, { sekme = i }, text = { Text("$ad · ${ogeler.count { it.asama in S }}", fontSize = 13.sp) }) }
                }
            }
            val L = ogeler.filter { it.asama in gruplar[sekme].second }.sortedBy { it.ilan?.sure?.son ?: it.arsiv?.son ?: "9999" }
            if (L.isEmpty()) item {
                Soluk(when (sekme) {
                    0 -> "Takip ettiğin ilan yok. İlan ayrıntısında \"Takip et\"e dokun."
                    1 -> "Başvurduğun ilan yok. Başvurunca ilan ayrıntısında \"Başvurdum\" de; sınav tarihini yaz, hatırlatalım."
                    else -> "Sonuçlanan başvurun yok. Sonuç gelince durumunu \"Kazandım / Yedek / Olmadı\" yap."
                }, Modifier.padding(horizontal = 20.dp))
            }
            items(L, key = { it.anahtar }) { o -> PanoKart(d, o) }
        }
    }
}

@Composable
private fun PanoOzet(L: List<PanoOge>) {
    val dr = LocalDurum.current
    Kart(Modifier.padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple("Takip", L.count { it.asama == "takip" }, MaterialTheme.colorScheme.primary),
                Triple("Başvuru", L.count { it.asama in BASVURU_SONRASI }, dr.bak),
                Triple("Kazanılan", L.count { it.asama == "kazandim" }, dr.tamam),
            ).forEach { (ad, n, renk) ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$n", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = renk); Text(ad, fontSize = 12.sp)
                }
            }
        }
        val sonuc = L.count { it.asama in setOf("kazandim", "yedek", "olmadi") }
        if (sonuc > 0) Soluk("Sonuçlanan $sonuc başvurunun ${L.count { it.asama == "kazandim" }} tanesini kazandın, ${L.count { it.asama == "yedek" }} tanesinde yedeksin.")
    }
}

@Composable
private fun PanoKart(d: UygulamaDurum, o: PanoOge) {
    var menu by remember { mutableStateOf(false) }
    val sinav = d.ek.sinavTarihi[o.anahtar]
    val not = d.ek.notlar[o.anahtar]
    Kart(Modifier.padding(horizontal = 16.dp), tikla = o.ilan?.let { x -> { d.git(Ekran.IlanAyrinti(x.id, o.poz?.anahtar)) } }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DurumHap(if (o.asama == "kazandim") "uygun" else if (o.asama == "olmadi") "uymuyor" else "bak", asamaAd(o.asama))
            Spacer(Modifier.weight(1f))
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.SwapVert, "Durumu değiştir") }
                DropdownMenu(menu, { menu = false }) {
                    ASAMALAR.forEach { (k, ad) -> DropdownMenuItem({ Text(ad) }, { d.takipYaz(o.anahtar, k); menu = false }) }
                    DropdownMenuItem({ Text("Panodan kaldır") }, { d.takipYaz(o.anahtar, null); menu = false }, leadingIcon = { Icon(Icons.Rounded.Delete, null) })
                }
            }
        }
        Text(o.ad, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Soluk(o.kurum + (o.ilan?.let { " · " + kalanYaz(it.sure) } ?: " · listeden kalktı (süresi geçmiş)"))
        sinav?.let { g -> gunCozTers(g)?.let { Text("Sınav / mülakat: $it", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) } }
        if (!not.isNullOrBlank()) Text("📝 $not", fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** "YYYY-AA-GG" → "12 Ara 2026" */
fun gunCozTers(iso: String): String? = runCatching { kotlinx.datetime.LocalDate.parse(iso) }.getOrNull()?.let { "${it.dayOfMonth} ${AYLAR[it.monthNumber - 1]} ${it.year}" }

// ======================= İki ilanı karşılaştır =======================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KarsilastirEkrani(d: UygulamaDurum) {
    val L = d.ek.karsilastir.mapNotNull { d.ilan(it) }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Karşılaştır") }, navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } })
    }) { ic ->
        if (L.size < 2) { Soluk("Karşılaştırmak için iki ilanın menüsünden \"Karşılaştırmaya ekle\"yi seç.", Modifier.padding(ic).padding(20.dp)); return@Scaffold }
        val satirlar: List<Pair<String, (Ilan) -> String>> = listOf(
            "Kurum" to { x -> x.kurumKisa },
            "Konu" to { x -> x.konuKisa },
            "Kadro türü" to { x -> x.ozet.turAd ?: "—" },
            "Toplam kişi" to { x -> (x.ozet.kisi ?: x.pozisyonlar.sumOf { it.adet ?: 0 }).takeIf { it > 0 }?.let { kisiYaz(it) } ?: "—" },
            "Son gün" to { x -> gunTr(x.sure.son)?.let { "${it.dayOfMonth} ${AYLAR[it.monthNumber - 1]}" } ?: "—" },
            "Kalan" to { x -> kalanYaz(x.sure) },
            "KPSS" to { x -> if (x.kpssIster()) "İstiyor" else "İstemiyor" },
            "Sınav" to { x -> x.ozet.etiketler.joinToString().ifBlank { "Yazılı değil" } },
            "Başvuru" to { x -> x.ozet.yer.ifBlank { "İlan metninde" } },
            "Sana uygun" to { x -> "${x.pozisyonlar.count { it.grup == "uygun" }} / ${x.pozisyonlar.size} kadro" },
            "Kontrol et" to { x -> "${x.pozisyonlar.count { it.grup == "bak" }} kadro" },
        )
        LazyColumn(Modifier.padding(ic), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(satirlar) { (ad, f) ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surface).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(ad, Modifier.width(92.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    L.forEach { x -> Text(f(x), Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                }
            }
            item {
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    L.forEach { x -> OutlinedButton(onClick = { d.git(Ekran.IlanAyrinti(x.id)) }, Modifier.weight(1f)) { Text(x.kurumKisa, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
                }
            }
            item { TextButton(onClick = { L.forEach { d.ek.karsilastirDegis(it.id) }; d.geri() }) { Text("Karşılaştırmayı temizle") } }
        }
    }
}
