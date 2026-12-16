package com.celikgames.memurol

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun App(d: UygulamaDurum) {
    val yogunluk = androidx.compose.ui.platform.LocalDensity.current
    MemurOlTema(d.tema, d.ek.karsitlik) {
      // Yazı boyutu ayarı: telefonun kendi ölçeğinin üstüne çarpılır
      androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides
          androidx.compose.ui.unit.Density(yogunluk.density, yogunluk.fontScale * d.ek.yaziOlcek)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            // iPad / geniş ekran: içerik ortada, okunur genişlikte (telefonda etkisiz)
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.TopCenter) {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().widthIn(max = 760.dp)) { Icerik(d) }
            }
        }
      }
    }
}

@Composable
private fun Icerik(d: UygulamaDurum) {
            // İlk açılış: kısa tanıtım (yeni kullanıcı). Var olan kullanıcıya bir kez "yenilikler".
            // Uygulama kilidi: açılışta telefonun parmak izi/yüz/şifre penceresi
            if (d.ek.kilit && !d.ek.kilitAcik) { KilitEkrani(d); return }
            if (d.profil == null && !d.ek.tanitimGoruldu) { TanitimTuru(d); return }
            if (d.profil != null && !d.ek.yeniliklerGoruldu && !d.ornek && d.istatistikSoruldu) YeniliklerPenceresi(d)
            when (val e = d.ekran) {
                Ekran.Karsilama -> KarsilamaEkrani(d)
                is Ekran.Sihirbaz -> SihirbazEkrani(d, e.adim)
                Ekran.Ana -> AnaEkran(d)
                is Ekran.IlanAyrinti -> AyrintiEkrani(d, e.ilanId, e.pozAnahtar)
                is Ekran.RehberYazi -> RehberYaziEkrani(d, e.id)
                Ekran.Takvim -> TakvimEkrani(d)
                Ekran.NetHesap -> NetHesapEkrani(d)
                Ekran.Karsilastir -> KarsilastirEkrani(d)
                Ekran.Pano -> PanoEkrani(d)
                Ekran.TabanArsiv -> TabanArsivEkrani(d)
                Ekran.Nitelik -> NitelikEkrani(d)
                Ekran.Kaynaklar -> KaynaklarEkrani(d)
                is Ekran.Hesap -> HesapEkrani(d, e.tur)
                Ekran.Ayarlar -> AyarlarEkrani(d)
                Ekran.Kasa -> KasaEkrani(d)
            }
            if (!d.istatistikSoruldu) IstatistikIzni(d)
}

@Composable
private fun KilitEkrani(d: UygulamaDurum) {
    var hata by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val ac = {
        // Telefonda kilit kaldırıldıysa kişi dışarıda kalmasın: uygulama kilidi de kapanır
        if (!cihazKilitli()) { d.ek.kilitYaz(false); d.ek.kilitAcik = true }
        else kimlikDogrula("Memur Ol'u açmak için doğrula") { ok -> if (ok) d.ek.kilitAcik = true else hata = true }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { ac() }
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Lock, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
        androidx.compose.foundation.layout.Spacer(Modifier.size(16.dp))
        Text("Memur Ol kilitli", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        Soluk(if (hata) "Doğrulama yapılmadı. Yeniden dene." else "Parmak izi, yüz ya da telefon şifrenle aç.")
        androidx.compose.foundation.layout.Spacer(Modifier.size(16.dp))
        Button(onClick = { hata = false; ac() }) { Text("Kilidi aç") }
    }
}

/** İlk açılışta bir kez: anonim istatistik izni (KVKK açık rıza). Dışarı dokununca kapanmaz; iki seçenek eşit ağırlıkta. */
@Composable
private fun IstatistikIzni(d: UygulamaDurum) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Uygulamayı birlikte geliştirelim", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Memur Ol'u daha iyi yapmak için anonim kullanım istatistiği gönderilsin mi?")
                Soluk("Gidenler: yaş aralığı, okul düzeyi, bölüm, yaşadığın il, cinsiyet, KPSS puan aralığı, kaç ilana uyduğun ve hangi ilanlara baktığın.")
                Soluk("Gitmeyenler: adın, kesin doğum tarihin, tam puanın, kimlik bilgisi. Profil › Anonim istatistik'ten istediğin zaman kapatabilirsin.")
            }
        },
        confirmButton = { Button(onClick = { d.istatistikSec(true) }) { Text("Evet, gönderilsin") } },
        dismissButton = { TextButton(onClick = { d.istatistikSec(false) }) { Text("Hayır") } },
    )
}
