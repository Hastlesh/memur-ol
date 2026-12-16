package com.celikgames.memurol

import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSProcessInfo

/** iOS uygulamasının giriş noktası (iosApp/Sources/MemurOlApp.swift). kopru: Swift'teki iPhone kütüphaneleri köprüsü. */
fun MainViewController(kopru: IosKopru?) = ComposeUIViewController {
    IosAyar.kopru = kopru
    val kapsam = rememberCoroutineScope()
    val durum = remember {
        gosterimHazirla()
        UygulamaDurum(kapsam).also { d ->
            ortam("MEMUROL_TEMA")?.let { d.temaDegis(it) }
            when (val e = ortam("MEMUROL_EKRAN")) {
                null, "tanitim" -> {}
                "sihirbaz" -> d.sihirbazAc(1)
                "rehber" -> { d.hedefAc(null, null, "uygun"); d.sekme = 3 }
                "takvim" -> { d.hedefAc(null, null, "uygun"); d.git(Ekran.Takvim) }
                "pano" -> { d.hedefAc(null, null, "uygun"); d.git(Ekran.Pano) }
                "calisma", "arsiv" -> { d.hedefAc(null, null, "uygun"); d.git(Ekran.TabanArsiv) }
                "nitelik" -> { d.hedefAc(null, null, "uygun"); d.git(Ekran.Nitelik) }
                "kaynaklar" -> { d.hedefAc(null, null, "uygun"); d.git(Ekran.Kaynaklar) }
                "net" -> { d.hedefAc(null, null, "uygun"); d.git(Ekran.NetHesap) }
                "kasa" -> { d.hedefAc(null, null, "uygun"); d.git(Ekran.Kasa) }
                "ayarlar" -> { d.hedefAc(null, null, "uygun"); d.git(Ekran.Ayarlar) }
                "yas", "maas", "sinav" -> { d.hedefAc(null, null, "uygun"); d.git(Ekran.Hesap(e)) }
                else -> d.hedefAc(null, null, e)
            }
        }
    }
    // Uygulama kilidi: 2 dakikadan uzun arka planda kaldıysa yeniden sorulur
    androidx.compose.runtime.DisposableEffect(Unit) {
        val m = platform.Foundation.NSNotificationCenter.defaultCenter
        var arka: kotlin.time.TimeSource.Monotonic.ValueTimeMark? = null
        val g1 = m.addObserverForName(platform.UIKit.UIApplicationDidEnterBackgroundNotification, null, platform.Foundation.NSOperationQueue.mainQueue) { _ ->
            arka = kotlin.time.TimeSource.Monotonic.markNow()
        }
        val g2 = m.addObserverForName(platform.UIKit.UIApplicationWillEnterForegroundNotification, null, platform.Foundation.NSOperationQueue.mainQueue) { _ ->
            val a = arka
            if (a != null && a.elapsedNow().inWholeSeconds > 120) durum.ek.kilitAcik = false
        }
        onDispose { m.removeObserver(g1); m.removeObserver(g2) }
    }
    App(durum)
}

/**
 * Gösterim modu — YALNIZ simülatör testinde (CI: SIMCTL_CHILD_* ortam değişkenleri). Normal açılışta bu değişkenler yoktur.
 *  MEMUROL_ISTATISTIK_SORMA=1 → izin penceresi gösterilmez (ekran görüntüsü için)
 *  MEMUROL_ORNEK=1            → örnek profil yazılır
 *  MEMUROL_EKRAN=uygun|ilanlar|profil → o sekme açılır
 */
private fun ortam(ad: String): String? = NSProcessInfo.processInfo.environment[ad] as? String

private fun gosterimHazirla() {
    if (ortam("MEMUROL_ISTATISTIK_SORMA") == "1" || ortam("MEMUROL_ORNEK") == "1") Depo.yaz("istatistik", "hayir")
    // Gösterimde tanıtım turu ve "yenilikler" penceresi atlanır (MEMUROL_EKRAN=tanitim hariç)
    if (ortam("MEMUROL_GOSTERIM") == "1") {
        Depo.yaz("tanitim", if (ortam("MEMUROL_EKRAN") == "tanitim") null else "1")
        Depo.yaz("yenilikler", YENILIK_SURUM)
    }
    if (ortam("MEMUROL_ORNEK") == "1") {
        Depo.yaz("bildirim", "kapali")
        Depo.yaz("profil", JSON.encodeToString(Profil.serializer(), Profil(
            okul = 4, bolum = "Kamu Yönetimi", puanYok = false, puanlar = listOf(Puan("P3", "85", "2026")),
            dogum = "1997-01-01", cinsiyet = "E", asker = "yapti", ikamet = "Ankara", ehliyet = "B", ehliyetVar = true,
            belgeler = emptyList(), belgeSoruldu = true, boy = "175", kilo = "72", ogrenci = "degil",
            kadrolu = "hayir", sozlesmeli = "hayir", fesih = "hayir", emekli = "hayir", genel = true,
        )))
    }
}
