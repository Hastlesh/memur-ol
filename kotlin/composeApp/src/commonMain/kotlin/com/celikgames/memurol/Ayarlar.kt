package com.celikgames.memurol

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyarlarEkrani(d: UygulamaDurum) {
    Scaffold(topBar = {
        TopAppBar(title = { Text("Ayarlar") }, navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } })
    }) { ic ->
        LazyColumn(Modifier.padding(ic).imePadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { GorunumKart(d) }
            item { BildirimAyarKart(d) }
            item { KilitKart(d) }
            item { ProfillerKart(d) }
            item { YedekKart(d) }
            item {
                Kart {
                    Baslik("Tanıtım")
                    OutlinedButton(onClick = { d.ek.tanitimSifirla() }, Modifier.fillMaxWidth()) { Text("Tanıtım turunu yeniden göster") }
                }
            }
        }
    }
}

@Composable
private fun GorunumKart(d: UygulamaDurum) {
    Kart {
        Baslik("Görünüm")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("oto" to "Otomatik", "acik" to "Açık", "koyu" to "Koyu").forEach { (k, ad) -> FilterChip(d.tema == k, { d.temaDegis(k) }, { Text(ad) }) }
        }
        Text("Yazı boyutu: %${(d.ek.yaziOlcek * 100).toInt()}", fontSize = 14.sp)
        Slider(d.ek.yaziOlcek, { d.ek.yaziOlcekYaz((it * 20).toInt() / 20f) }, valueRange = 0.85f..1.4f, steps = 10)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("Yüksek karşıtlık", fontWeight = FontWeight.SemiBold); Soluk("Soluk yazıları koyulaştırır, kenarları belirginleştirir.") }
            Switch(d.ek.karsitlik, { d.ek.karsitlikYaz(it) })
        }
    }
}

@Composable
private fun BildirimAyarKart(d: UygulamaDurum) {
    Kart {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Baslik("Bildirimler"); Soluk("Uygun yeni ilan, son gün, kayıtlı arama ve sınav hatırlatmaları.") }
            Switch(d.bildirimAcik, { d.bildirimDegis(it) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("Sessiz saatler", fontWeight = FontWeight.SemiBold); Soluk("22.00–08.00 arası bildirim gelmez; sabah toplu gelir.") }
            Switch(d.ek.sessiz, { d.ek.sessizYaz(it) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("Haftalık özet", fontWeight = FontWeight.SemiBold); Soluk("Haftada bir: kaç kadroya uyduğun, o hafta biten başvurular.") }
            Switch(d.ek.haftalik, { d.ek.haftalikYaz(it) })
        }
    }
}

@Composable
private fun KilitKart(d: UygulamaDurum) {
    val kilitli = remember { cihazKilitli() }
    var uyari by remember { mutableStateOf<String?>(null) }
    Kart {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Baslik("Uygulama kilidi")
                Soluk("Açılışta parmak izi, yüz ya da telefon şifresi sorulur. Puanın, notların ve başvuruların başkası görmesin.")
            }
            Switch(d.ek.kilit, { yeni ->
                if (!yeni) { d.ek.kilitYaz(false); uyari = null }
                else if (!kilitli) uyari = "Telefonunda ekran kilidi (şifre, desen, parmak izi ya da yüz) kurulu değil. Önce telefon ayarlarından kur."
                // Açmadan önce bir kez doğrulat: kişi kendi telefonunda kendini dışarıda bırakmasın
                else kimlikDogrula("Uygulama kilidini açmak için doğrula") { ok -> if (ok) { d.ek.kilitYaz(true); uyari = null } else uyari = "Doğrulama yapılmadı, kilit açılmadı." }
            })
        }
        uyari?.let { Text(it, fontSize = 13.sp, color = LocalDurum.current.yok) }
    }
}

@Composable
private fun ProfillerKart(d: UygulamaDurum) {
    var yeniAd by remember { mutableStateOf("") }
    Kart {
        Baslik("Profiller")
        Soluk("Kardeşin, eşin ya da arkadaşın için de bak. Şu an: ${d.profil?.ad ?: "—"}. Takip ve notlar tüm profillerde ortaktır.")
        d.ek.profiller.filter { it.ad != d.profil?.ad }.forEach { k ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Person, null); Spacer(Modifier.width(8.dp))
                Text(k.ad, Modifier.weight(1f))
                TextButton(onClick = { d.profilGec(k) }) { Text("Geç") }
                IconButton(onClick = { d.ek.profilKaldir(k.ad) }) { Icon(Icons.Rounded.Delete, "${k.ad} profilini sil") }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(yeniAd, { yeniAd = it.take(20) }, Modifier.weight(1f), singleLine = true, label = { Text("Yeni profil adı") })
            Button(onClick = { d.baskasiIcin(yeniAd); yeniAd = "" }, enabled = d.profil != null) { Text("Ekle") }
        }
    }
}

@Composable
private fun YedekKart(d: UygulamaDurum) {
    var metin by remember { mutableStateOf("") }
    var sonuc by remember { mutableStateOf<String?>(null) }
    Kart {
        Baslik("Yedekle / yeni telefona taşı")
        Soluk("Bilgilerin, takiplerin, notların ve çalışma kayıtların tek bir metin olarak paylaşılır. Kendine (ör. e-posta, Notlar) gönder; yeni telefonda buraya yapıştır. Metin kişisel bilgi içerir, başkasıyla paylaşma.")
        Button(onClick = { paylas(Yedek.disaAktar()) }, Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Upload, null); Spacer(Modifier.width(8.dp)); Text("Yedeği paylaş") }
        OutlinedTextField(metin, { metin = it }, Modifier.fillMaxWidth(), label = { Text("Yedek metnini yapıştır") }, minLines = 2, maxLines = 4)
        OutlinedButton(onClick = {
            val n = d.yedektenYukle(metin)
            sonuc = if (n == null) "Bu metin bir Memur Ol yedeği değil." else "$n kayıt geri yüklendi."
            if (n != null) metin = ""
        }, Modifier.fillMaxWidth(), enabled = metin.isNotBlank()) { Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(8.dp)); Text("Yedekten geri yükle") }
        sonuc?.let { Text(it, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary) }
    }
}

// ======================= Tanıtım turu (ilk açılışta bir kez) =======================
private val TANITIM: List<Triple<ImageVector, String, String>> = listOf(
    Triple(Icons.Rounded.TaskAlt, "Sana uyan kadroları bul", "Okulunu, bölümünü ve KPSS puanını gir; açık ilanlardaki her kadroyu şart şart kontrol edelim."),
    Triple(Icons.Rounded.CalendarMonth, "Son günü kaçırma", "Takip ettiğin ilanların son günleri takviminde; bir gün önce ve o sabah hatırlatırız."),
    Triple(Icons.Rounded.Dashboard, "Başvurularını yönet", "Panoda takip, başvuru, sınav ve sonuçların tek yerde. Notlarını ve sınav tarihini ekle."),
    Triple(Icons.Rounded.Leaderboard, "Puanın nereye yeter?", "ÖSYM yerleştirmelerinden 2.900+ kadronun taban puanı, nitelik kodu çözücü, mülakat soruları ve rehberler."),
)

@Composable
fun TanitimTuru(d: UygulamaDurum) {
    var i by remember { mutableStateOf(0) }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding().padding(24.dp)) {
        TextButton(onClick = { d.ek.tanitimBitti() }, Modifier.align(Alignment.TopEnd)) { Text("Geç") }
        val (ik, b, a) = TANITIM[i]
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.size(120.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(ik, null, Modifier.size(60.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Text(b, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Text(a, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TANITIM.indices.forEach { k -> Box(Modifier.size(if (k == i) 22.dp else 8.dp, 8.dp).clip(CircleShape).background(if (k == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)) }
            }
            Button(onClick = { if (i < TANITIM.lastIndex) i++ else d.ek.tanitimBitti() }, Modifier.fillMaxWidth().height(54.dp)) {
                Text(if (i < TANITIM.lastIndex) "İleri" else "Başlayalım", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Güncellemeden sonra bir kez: bu sürümdeki yenilikler */
@Composable
fun YeniliklerPenceresi(d: UygulamaDurum) {
    AlertDialog(onDismissRequest = { d.ek.yeniliklerBitti() },
        title = { Text("Memur Ol $YENILIK_SURUM'de yeni", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Taban puan arşivi: ÖSYM yerleştirmelerinde 2.900+ kadronun en düşük ve en yüksek puanı", "Nitelik kodu çözücü: 4001, 3001, 2001… kodlar ne istiyor",
                    "Resmî kaynaklar: Kariyer Kapısı, Resmî Gazete, ÖSYM bağlantıları", "iPad desteği",
                    "Belge kasası: başvuru belgelerinin fotoğrafları yalnız telefonunda", "Uygulama kilidi: parmak izi, yüz ya da telefon şifresi",
                    "KPSS 2027 sınav takvimi ve memur maaşı hesaplayıcı", "Başvuru panosu: takip, başvuru, sınav ve sonuç", "Başvuru takvimi ve son günü takvime ekleme", "Süzgeçler, sıralama ve kayıtlı aramalar",
                    "İki ilanı karşılaştırma, benzer ilanlar",
                    "Hesaplayıcılar: yaş, net, derece-kademe, izin, boy-kilo", "Mülakat soruları, dilekçe örnekleri, belge rehberi",
                    "Birden çok profil, yedekleme, yazı boyutu ve yüksek karşıtlık").forEach { Text("• $it", fontSize = 14.sp) }
            }
        },
        confirmButton = { Button(onClick = { d.ek.yeniliklerBitti() }) { Text("Tamam") } })
}
