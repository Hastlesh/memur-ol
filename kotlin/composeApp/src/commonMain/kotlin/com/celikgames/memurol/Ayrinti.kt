package com.celikgames.memurol

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyrintiEkrani(d: UygulamaDurum, ilanId: String, pozAnahtar: String?) {
    val x = d.ilan(ilanId)
    var ayr by remember(ilanId) { mutableStateOf<Ayrinti?>(null) }
    val secili = x?.pozisyonlar?.firstOrNull { it.anahtar == pozAnahtar }
    LaunchedEffect(ilanId, pozAnahtar, x != null) {
        if (x != null) { d.ilanAcildi(x, secili); ayr = runCatching { d.cekirdek.ayrinti(ilanId, secili?.ad, secili?.i ?: -1, d.profil) }.getOrNull() }
    }
    Scaffold(topBar = {
        TopAppBar(title = { Text(x?.kurumKisa ?: "İlan", maxLines = 1) },
            navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } },
            actions = { if (x != null) IlanMenusu(d, x, secili) })
    }) { ic ->
        if (x == null) {
            Box(Modifier.padding(ic).padding(24.dp)) {
                if (d.sonuc == null) CircularProgressIndicator() else Soluk("Bu ilan artık listede yok (süresi geçmiş olabilir).")
            }
            return@Scaffold
        }
        val P = if (secili != null) listOf(secili) + x.pozisyonlar.filter { it !== secili } else x.pozisyonlar
        LazyColumn(Modifier.padding(ic), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(x.konu, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Soluk(x.kurum + (x.ozet.kisi?.let { " · toplam ${kisiYaz(it)} kişi" } ?: ""))
                }
            }
            item { ZamanKart(x) }
            if (x.ozet.ilanNe.isNotBlank()) item { Kart(Modifier.padding(horizontal = 16.dp)) { Baslik("Bu ilan ne?"); Text(x.ozet.ilanNe, fontSize = 15.sp) } }
            val a = ayr
            if (a != null && (secili != null && !a.isNe.isNullOrBlank() || !a.statu.isNullOrBlank() || secili?.ildeki != null || a.taban != null)) item {
                Kart(Modifier.padding(horizontal = 16.dp)) {
                    if (secili != null && !a.isNe.isNullOrBlank()) BilgiSatir(Icons.Rounded.Lightbulb, "Ne iş yapar", a.isNe)
                    if (!a.statu.isNullOrBlank()) BilgiSatir(Icons.Rounded.Work, "Statü", a.statu)
                    secili?.ildeki?.let { BilgiSatir(Icons.Rounded.Place, "Senin illerinde", "$it kişi") }
                    a.taban?.let { t -> BilgiSatir(Icons.Rounded.BarChart, "${t.yil} tabanları", "Puanın ${t.il} ilden ${t.yeter} ilde yeterdi") }
                }
            }
            item { Text(if (P.size > 1) "Kadrolar (${P.size})" else "Şartlar", Modifier.padding(start = 20.dp, top = 6.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold) }
            items(P, key = { it.anahtar }) { z -> SartKart(d, z, acik = z === secili || P.size == 1) }
            item { BasvuruKart(x) }
            val belgeler = ayr?.belgeler.orEmpty()
            if (belgeler.isNotEmpty()) item { HazirlikKart(d, x.id, belgeler) }
            item { BenzerKart(d, x) }
            item { KaynakSatir(x) }
            item { Soluk(RESMI_DEGIL, Modifier.padding(horizontal = 20.dp)) }
        }
    }
}

/** Üst menü: paylaş, karşılaştır, gizle, hata bildir */
@Composable
private fun IlanMenusu(d: UygulamaDurum, x: Ilan, z: Pozisyon?) {
    var acik by remember { mutableStateOf(false) }
    IconButton(onClick = { ilanPaylas(x, z) }) { Icon(Icons.Rounded.Share, "Paylaş") }
    IconButton(onClick = { acik = true }) { Icon(Icons.Rounded.MoreVert, "Diğer") }
    DropdownMenu(acik, { acik = false }) {
        val kVar = x.id in d.ek.karsilastir
        DropdownMenuItem({ Text(if (kVar) "Karşılaştırmadan çıkar" else "Karşılaştırmaya ekle") }, { d.ek.karsilastirDegis(x.id); acik = false }, leadingIcon = { Icon(Icons.Rounded.SwapHoriz, null) })
        if (d.ek.karsilastir.size == 2) DropdownMenuItem({ Text("Karşılaştır (2 ilan)") }, { acik = false; d.git(Ekran.Karsilastir) }, leadingIcon = { Icon(Icons.Rounded.TableChart, null) })
        DropdownMenuItem({ Text(if (x.id in d.ek.gizli) "Gizlemeyi kaldır" else "Bu ilanı gizle") }, { d.ek.gizleDegis(x.id); acik = false }, leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) })
        DropdownMenuItem({ Text("Hatalı bilgi bildir") }, {
            acik = false
            disAc("https://github.com/Hastlesh/memur-ol/issues/new?title=" + urlKodla("Hatalı ilan: " + x.kurumKisa) + "&body=" + urlKodla("İlan: ${x.id}\nKurum: ${x.kurum}\nKonu: ${x.konu}\n\nHata nedir? (kişisel bilgi yazmayın)\n"))
        }, leadingIcon = { Icon(Icons.Rounded.Flag, null) })
    }
}

fun urlKodla(s: String): String = buildString {
    s.encodeToByteArray().forEach { b ->
        val c = b.toInt() and 0xFF
        if (c in 'a'.code..'z'.code || c in 'A'.code..'Z'.code || c in '0'.code..'9'.code || c == '-'.code || c == '.'.code || c == '_'.code) append(c.toChar())
        else append('%').append(c.toString(16).uppercase().padStart(2, '0'))
    }
}

/** WhatsApp vb. için düzenli paylaşım metni */
fun ilanPaylas(x: Ilan, z: Pozisyon?) {
    Istatistik.olay("ilan_paylas", "kurum" to x.kurumKisa)
    paylas(buildString {
        append("📋 ").append(z?.ad ?: x.konuKisa).append('\n')
        append("🏛 ").append(x.kurum).append('\n')
        gunTr(x.sure.son)?.let { append("⏰ Son gün: ${it.dayOfMonth} ${AYLAR[it.monthNumber - 1]} ${it.year}\n") }
        (z?.adet ?: x.ozet.kisi)?.let { append("👥 ${kisiYaz(it)} kişi\n") }
        x.ozet.link?.let { append("🔗 ").append(it).append('\n') }
        append("\nSana uyup uymadığını Memur Ol ile kontrol et: ").append(SITE)
    })
}

/** Aynı türden ya da aynı kadro adını taşıyan diğer açık ilanlar */
@Composable
private fun BenzerKart(d: UygulamaDurum, x: Ilan) {
    val benzer = remember(x.id, d.sonuc) {
        val kelimeler = x.pozisyonlar.flatMap { it.ad.lowercase().split(' ', '(', ')', '/') }.filter { it.length > 4 }.toSet()
        d.sonuc?.ilanlar.orEmpty().filter { it.id != x.id }.map { y ->
            y to (y.pozisyonlar.count { z -> z.ad.lowercase().split(' ', '(', ')', '/').any { it in kelimeler } } * 2 + if (y.ozet.tur == x.ozet.tur) 1 else 0)
        }.filter { it.second >= 2 }.sortedByDescending { it.second }.take(4).map { it.first }
    }
    if (benzer.isEmpty()) return
    Kart(Modifier.padding(horizontal = 16.dp)) {
        Baslik("Benzer ilanlar")
        benzer.forEach { y ->
            Row(Modifier.fillMaxWidth().clickable { d.git(Ekran.IlanAyrinti(y.id)) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) { Text(y.konuKisa, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1); Soluk(y.kurumKisa + " · " + kalanYaz(y.sure)) }
                val u = y.pozisyonlar.count { it.grup == "uygun" }
                if (u > 0) DurumHap("uygun", "$u uygun")
            }
        }
    }
}

/** Kaynak rozeti: ilanın nereden alındığı */
@Composable
private fun KaynakSatir(x: Ilan) {
    val k = x.kaynak ?: return
    val ad = when {
        "resmigazete" in k -> "Resmî Gazete"
        "kariyerkapisi" in k -> "Kariyer Kapısı"
        "kamuilan" in k -> "Kamu İlan (SBB) duyurusu"
        else -> "Kurumun kendi sitesi"
    }
    Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Rounded.Verified, null, Modifier.size(16.dp), tint = LocalDurum.current.tamam)
        Soluk("Kaynak: $ad" + if (x.duyuru) " · yalnız duyuru, ayrıntı için kurumun sitesine bak" else "")
    }
}

@Composable
private fun BilgiSatir(ikon: androidx.compose.ui.graphics.vector.ImageVector, ad: String, yazi: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(ikon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f)) { Text(ad, fontWeight = FontWeight.Bold, fontSize = 14.sp); Text(yazi, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun ZamanKart(x: Ilan) {
    val dr = LocalDurum.current
    Kart(Modifier.padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TarihKutusu(x.sure)
            Text(x.sure.baslik, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = if (x.sure.kod in setOf("bugun", "az")) dr.mercan else MaterialTheme.colorScheme.onSurface)
        }
        x.sure.not.forEach { Soluk("• $it") }
        if (x.sure.son != null && x.sure.kod != "gecti")
            OutlinedButton(onClick = { sonGunuTakvimeEkle(x, null) }, Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.EditCalendar, null); Spacer(Modifier.width(8.dp)); Text("Son günü takvimime ekle")
            }
    }
}

@Composable
private fun SartKart(d: UygulamaDurum, z: Pozisyon, acik: Boolean) {
    var ac by remember(z.anahtar) { mutableStateOf(acik) }
    val dr = LocalDurum.current
    Kart(Modifier.padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().clickable { ac = !ac }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DurumHap(z.grup)
            Text(z.ad, Modifier.weight(1f), fontWeight = FontWeight.Bold)
            z.adet?.let { Soluk("$it kişi") }
            Icon(if (ac) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, if (ac) "Kapat" else "Aç")
        }
        if (z.neden.isNotBlank() && z.grup != "uygun") Text(z.neden, fontSize = 14.sp, color = if (z.grup == "uymuyor") dr.yok else dr.bak)
        if (ac) {
            z.sartlar.forEach { s ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    val (ik, renk) = when (s.durum) { "tamam" -> Icons.Rounded.CheckCircle to dr.tamam; "yok" -> Icons.Rounded.Cancel to dr.yok; else -> Icons.Rounded.Help to dr.bak }
                    Icon(ik, if (s.durum == "tamam") "Tutuyor" else if (s.durum == "yok") "Tutmuyor" else "Kontrol et", Modifier.size(20.dp).padding(top = 1.dp), tint = renk)
                    Column(Modifier.weight(1f)) {
                        Text(s.not, fontSize = 14.sp)
                        // "Neden uymuyorum / ne yapabilirim": tutmayan şartın altında kısa öneri
                        sartOnerisi(s)?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
            if (z.sartlar.isEmpty()) Soluk("Bu ilanın şartlarını otomatik okuyamadım; ilan metnine bak.")
            z.uyumYuzde()?.let { u -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Uyum %$u", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(80.dp)); Cubuk(u / 100f, if (u == 100) dr.tamam else dr.bak)
            } }
            AsamaSecici(d, z)
        }
    }
}

/** Başvuru aşaması (takip → başvurdum → sınav → sonuç) + not + sınav tarihi */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AsamaSecici(d: UygulamaDurum, z: Pozisyon) {
    val t = d.takip[z.anahtar]
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(t == "takip", { d.takipYaz(z.anahtar, if (t == "takip") null else "takip") }, { Text("Takip et") }, leadingIcon = { Icon(Icons.Rounded.Bookmark, null, Modifier.size(16.dp)) })
        FilterChip(t != null && t != "takip", { d.takipYaz(z.anahtar, if (t == "basvurdum") null else "basvurdum") }, { Text(if (t != null && t != "takip") asamaAd(t) else "Başvurdum") },
            leadingIcon = { Icon(Icons.Rounded.Done, null, Modifier.size(16.dp)) })
    }
    if (t != null && t != "takip") {
        Soluk("Başvurunun durumu:")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ASAMALAR.drop(1).forEach { (k, ad) -> FilterChip(t == k, { d.takipYaz(z.anahtar, k) }, { Text(ad, fontSize = 12.sp) }) }
        }
        SinavTarihiSatir(d, z.anahtar)
    }
    if (t != null) NotAlani(d, z.anahtar)
}

@Composable
private fun SinavTarihiSatir(d: UygulamaDurum, anahtar: String) {
    var yazi by remember(anahtar) { mutableStateOf(d.ek.sinavTarihi[anahtar]?.split("-")?.reversed()?.joinToString(".") ?: "") }
    val cozulen = remember(yazi) { gunCoz(yazi) }
    OutlinedTextField(yazi, { yeni ->
        yazi = yeni.filter { it.isDigit() || it == '.' }.take(10)
        val g = gunCoz(yazi); if (g != null || yazi.isBlank()) d.ek.sinavTarihiYaz(anahtar, g)
    }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Sınav / mülakat tarihi (GG.AA.YYYY)") }, isError = yazi.isNotBlank() && cozulen == null,
        supportingText = { Text(if (cozulen != null) "Bir gün önce ve o sabah hatırlatırız." else "Biliyorsan yaz; hatırlatalım.") },
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
}

/** "GG.AA.YYYY" → "YYYY-AA-GG" (geçersizse null) */
fun gunCoz(s: String): String? {
    val p = s.trim().split(".")
    if (p.size != 3) return null
    val g = p[0].toIntOrNull() ?: return null; val a = p[1].toIntOrNull() ?: return null; val y = p[2].toIntOrNull() ?: return null
    if (y !in 1900..2100) return null   // doğum tarihi de bu okuyucudan geçer
    return runCatching { kotlinx.datetime.LocalDate(y, a, g).toString() }.getOrNull()
}

@Composable
private fun NotAlani(d: UygulamaDurum, anahtar: String) {
    var not by remember(anahtar) { mutableStateOf(d.ek.notlar[anahtar] ?: "") }
    OutlinedTextField(not, { not = it.take(2000) }, Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused) d.ek.notYaz(anahtar, not) },
        label = { Text("Notun") }, placeholder = { Text("Başvuru numarası değil; hatırlatma, belge, sınav yeri…") }, minLines = 2, maxLines = 5)
    // Ekrandan çıkarken de kaydet
    val guncel by rememberUpdatedState(not)
    DisposableEffect(anahtar) { onDispose { if (guncel != (d.ek.notlar[anahtar] ?: "")) d.ek.notYaz(anahtar, guncel) } }
}

@Composable
private fun BasvuruKart(x: Ilan) {
    Kart(Modifier.padding(horizontal = 16.dp)) {
        Baslik("Nasıl başvurulur?")
        x.ozet.adimlar.forEachIndexed { i, a ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(24.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Text(a, Modifier.weight(1f), fontSize = 14.sp)
            }
        }
        x.ozet.link?.takeIf { it.startsWith("https://") || it.startsWith("http://") }?.let { l ->
            Button(onClick = { Istatistik.olay("basvuru_sayfasi", "kurum" to x.kurumKisa); disAc(l) }, Modifier.fillMaxWidth()) { Text("Başvuru sayfasını aç"); Spacer(Modifier.width(6.dp)); Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp)) }
        }
        x.kaynak?.takeIf { it.startsWith("https://") }?.let { k ->
            OutlinedButton(onClick = { disAc(k) }, Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Description, null); Spacer(Modifier.width(6.dp)); Text("İlanın aslı (resmî metin)") }
        }
    }
}

@Composable
private fun HazirlikKart(d: UygulamaDurum, ilanId: String, L: List<Belge>) {
    val S = d.hazirlik[ilanId].orEmpty().toSet()
    Kart(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Baslik("Hazırlık listesi"); Spacer(Modifier.weight(1f)); Soluk("${L.count { it.id in S }}/${L.size}") }
        Soluk("İlanda istenen belgeler. Hazırladıklarını işaretle.")
        L.forEach { b ->
            Row(Modifier.fillMaxWidth().clickable { d.belgeDegis(ilanId, b.id) }, verticalAlignment = Alignment.CenterVertically) {
                Checkbox(b.id in S, { d.belgeDegis(ilanId, b.id) }); Text(b.ad, fontSize = 14.sp)
            }
        }
    }
}
