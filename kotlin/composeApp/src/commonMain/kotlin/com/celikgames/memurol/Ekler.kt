package com.celikgames.memurol

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

// ======================= Kayıtlı veri modelleri (yalnız bu telefonda) =======================

/** İlan listesi süzgeci. Boş alan = süzme yok. */
@Serializable
data class Suzgec(
    val metin: String = "",
    val kurumTur: String? = null,     // belediye | universite | merkez | diger
    val kadroTur: String? = null,     // memur | sozlesmeli | isci | kariyer
    val kpsssiz: Boolean = false,
    val mulakatsiz: Boolean = false,
    val bolumum: Boolean = false,     // bölüm şartını tuttuğum kadrolar
    val banaUyan: Boolean = false,
    val siralama: String = "son",     // son | yeni | kadro | uyum
) {
    val bos get() = metin.isBlank() && kurumTur == null && kadroTur == null && !kpsssiz && !mulakatsiz && !bolumum && !banaUyan
}

@Serializable data class KayitliArama(val ad: String, val s: Suzgec)

/** Başvuru panosundaki bir kaydın özeti: ilan listeden düşse (süresi geçse) bile pano kaybolmasın */
@Serializable data class ArsivKayit(val ilanId: String, val ad: String, val kurum: String, val son: String? = null)

@Serializable data class YanlisNot(val tarih: String, val ders: String, val metin: String)

@Serializable data class KayitliProfil(val ad: String, val p: Profil)

/** Başvuru aşamaları (takip haritasındaki değerler). "takip" başvuru öncesi; diğerleri başvuru sonrası. */
val ASAMALAR = listOf(
    "takip" to "Takipte", "basvurdum" to "Başvurdum", "sinav" to "Sınav / mülakat bekliyor",
    "kazandim" to "Kazandım", "yedek" to "Yedek", "olmadi" to "Olmadı",
)
val BASVURU_SONRASI = setOf("basvurdum", "sinav", "kazandim", "yedek", "olmadi")
fun asamaAd(k: String?) = ASAMALAR.firstOrNull { it.first == k }?.second ?: "—"

// ======================= Kalıcı durum yardımcısı =======================
private fun <T> oku(k: String, s: KSerializer<T>, v: T): T = Depo.oku(k)?.let { runCatching { JSON.decodeFromString(s, it) }.getOrNull() } ?: v
private fun <T> yaz(k: String, s: KSerializer<T>, d: T) = Depo.yaz(k, JSON.encodeToString(s, d))

private val SS = String.serializer()
private val MAP_SS = MapSerializer(SS, SS)
private val LISTE_S = ListSerializer(SS)

/**
 * Yeni özelliklerin durumu. Hepsi küçük ve yerel: okuma/yazma anında, ağ ve JS motoru yok (donma olmaz).
 */
class Ekler {
    // --- İlan süzgeci + kayıtlı aramalar + gizlenenler
    var suzgec by mutableStateOf(oku("suzgec", Suzgec.serializer(), Suzgec()))
        private set
    fun suzgecDegis(s: Suzgec) { suzgec = s; yaz("suzgec", Suzgec.serializer(), s.copy(metin = "")) }   // arama metni kalıcı değil

    var aramalar by mutableStateOf(oku("aramalar", ListSerializer(KayitliArama.serializer()), emptyList()))
        private set
    fun aramaKaydet(ad: String, s: Suzgec) {
        aramalar = (aramalar.filter { it.ad != ad } + KayitliArama(ad, s)).takeLast(20)
        yaz("aramalar", ListSerializer(KayitliArama.serializer()), aramalar)
    }
    fun aramaSil(ad: String) { aramalar = aramalar.filter { it.ad != ad }; yaz("aramalar", ListSerializer(KayitliArama.serializer()), aramalar) }

    var gizli by mutableStateOf(oku("gizli", LISTE_S, emptyList()).toSet())
        private set
    fun gizleDegis(ilanId: String) { gizli = if (ilanId in gizli) gizli - ilanId else gizli + ilanId; yaz("gizli", LISTE_S, gizli.toList().takeLast(500)) }

    // --- Karşılaştırma (en çok 2 ilan, kalıcı değil)
    var karsilastir by mutableStateOf(emptyList<String>())
        private set
    fun karsilastirDegis(ilanId: String) { karsilastir = if (ilanId in karsilastir) karsilastir - ilanId else (karsilastir + ilanId).takeLast(2) }

    // --- Başvuru panosu: notlar, sınav tarihleri, arşiv
    var notlar by mutableStateOf(oku("notlar", MAP_SS, emptyMap()))
        private set
    fun notYaz(anahtar: String, metin: String) { notlar = notlar.toMutableMap().apply { if (metin.isBlank()) remove(anahtar) else put(anahtar, metin.take(2000)) }; yaz("notlar", MAP_SS, notlar) }

    var sinavTarihi by mutableStateOf(oku("sinavTarihi", MAP_SS, emptyMap()))
        private set
    fun sinavTarihiYaz(anahtar: String, gun: String?) { sinavTarihi = sinavTarihi.toMutableMap().apply { if (gun == null) remove(anahtar) else put(anahtar, gun) }; yaz("sinavTarihi", MAP_SS, sinavTarihi) }

    var arsiv by mutableStateOf(oku("arsiv", MapSerializer(SS, ArsivKayit.serializer()), emptyMap()))
        private set
    fun arsivle(anahtar: String, k: ArsivKayit?) {
        arsiv = arsiv.toMutableMap().apply { if (k == null) remove(anahtar) else put(anahtar, k) }
        yaz("arsiv", MapSerializer(SS, ArsivKayit.serializer()), arsiv)
    }

    // --- Çalışma: konular, yanlış defteri, günlük dakika, KPSS sınav günü
    var konular by mutableStateOf(oku("konular", LISTE_S, emptyList()).toSet())
        private set
    fun konuDegis(id: String) { konular = if (id in konular) konular - id else konular + id; yaz("konular", LISTE_S, konular.toList()) }

    var yanlislar by mutableStateOf(oku("yanlislar", ListSerializer(YanlisNot.serializer()), emptyList()))
        private set
    fun yanlisEkle(n: YanlisNot) { yanlislar = (listOf(n) + yanlislar).take(300); yaz("yanlislar", ListSerializer(YanlisNot.serializer()), yanlislar) }
    fun yanlisSil(i: Int) { yanlislar = yanlislar.toMutableList().apply { if (i in indices) removeAt(i) }; yaz("yanlislar", ListSerializer(YanlisNot.serializer()), yanlislar) }

    /** gün (YYYY-AA-GG) → çalışılan dakika */
    var calisma by mutableStateOf(oku("calisma", MapSerializer(SS, Int.serializer()), emptyMap()))
        private set
    fun calismaEkle(gun: String, dk: Int) {
        if (dk <= 0) return
        calisma = calisma.toMutableMap().apply { put(gun, (get(gun) ?: 0) + dk) }.entries.sortedBy { it.key }.takeLast(400).associate { it.key to it.value }
        yaz("calisma", MapSerializer(SS, Int.serializer()), calisma)
    }

    var kpssGunu by mutableStateOf(Depo.oku("kpssGunu"))
        private set
    fun kpssGunuYaz(g: String?) { kpssGunu = g; Depo.yaz("kpssGunu", g) }

    // --- Görünüm ve bildirim tercihleri
    var yaziOlcek by mutableStateOf(Depo.oku("yaziOlcek")?.toFloatOrNull() ?: 1f)
        private set
    fun yaziOlcekYaz(o: Float) { yaziOlcek = o.coerceIn(0.85f, 1.4f); Depo.yaz("yaziOlcek", yaziOlcek.toString()) }

    var karsitlik by mutableStateOf(Depo.oku("karsitlik") == "1")
        private set
    fun karsitlikYaz(a: Boolean) { karsitlik = a; Depo.yaz("karsitlik", if (a) "1" else null) }

    var sessiz by mutableStateOf(Depo.oku("sessiz") != "0")   // varsayılan açık: 22.00–08.00 bildirim yok
        private set
    fun sessizYaz(a: Boolean) { sessiz = a; Depo.yaz("sessiz", if (a) "1" else "0") }

    var haftalik by mutableStateOf(Depo.oku("haftalik") != "0")
        private set
    fun haftalikYaz(a: Boolean) { haftalik = a; Depo.yaz("haftalik", if (a) "1" else "0") }

    // --- Uygulama kilidi (parmak izi / yüz / telefon şifresi). Kilit telefonun kendi kimlik doğrulamasıdır; uygulama şifre saklamaz.
    var kilit by mutableStateOf(Depo.oku("kilit") == "1")
        private set
    /** Bu açılışta kilit açıldı mı (saklanmaz: her açılışta yeniden sorulur) */
    var kilitAcik by mutableStateOf(false)
    fun kilitYaz(a: Boolean) { kilit = a; Depo.yaz("kilit", if (a) "1" else null); if (a) kilitAcik = true }

    // --- Birden çok profil (aile / arkadaş için bak)
    var profiller by mutableStateOf(oku("profiller", ListSerializer(KayitliProfil.serializer()), emptyList()))
        private set
    fun profilSakla(ad: String, p: Profil) {
        profiller = (profiller.filter { it.ad != ad } + KayitliProfil(ad, p)).takeLast(8)
        yaz("profiller", ListSerializer(KayitliProfil.serializer()), profiller)
    }
    fun profilKaldir(ad: String) { profiller = profiller.filter { it.ad != ad }; yaz("profiller", ListSerializer(KayitliProfil.serializer()), profiller) }

    // --- Tanıtım turu ve "yenilikler" (bir kez)
    var tanitimGoruldu by mutableStateOf(Depo.oku("tanitim") == "1")
        private set
    fun tanitimBitti() { tanitimGoruldu = true; Depo.yaz("tanitim", "1") }
    fun tanitimSifirla() { tanitimGoruldu = false; Depo.yaz("tanitim", null) }
    var yeniliklerGoruldu by mutableStateOf(Depo.oku("yenilikler") == YENILIK_SURUM)
        private set
    fun yeniliklerBitti() { yeniliklerGoruldu = true; Depo.yaz("yenilikler", YENILIK_SURUM) }
}

const val YENILIK_SURUM = "3.1"

// ======================= Yedekleme (dışa / içe aktar) =======================
/** Telefondaki tüm kullanıcı verisi tek metinde. İçe aktarırken yalnız bilinen anahtarlar yazılır. */
object Yedek {
    private val ANAHTARLAR = listOf("profil", "takip", "hazirlik", "notlar", "sinavTarihi", "arsiv", "aramalar", "gizli", "konular",
        "yanlislar", "calisma", "kpssGunu", "denemeler", "profiller", "tema", "yaziOlcek", "karsitlik", "sessiz", "haftalik", "suzgec")

    fun disaAktar(): String = "MEMUROL-YEDEK-1\n" + JSON.encodeToString(MAP_SS, ANAHTARLAR.mapNotNull { k -> Depo.oku(k)?.let { k to it } }.toMap())

    /** Başarılıysa yazılan anahtar sayısı; bozuk metinse null */
    fun iceAktar(metin: String): Int? {
        val g = metin.trim().removePrefix("MEMUROL-YEDEK-1").trim()
        val m = runCatching { JSON.decodeFromString(MAP_SS, g) }.getOrNull() ?: return null
        var n = 0
        m.forEach { (k, v) -> if (k in ANAHTARLAR && v.length < 2_000_000) { Depo.yaz(k, v); n++ } }
        return n
    }
}

// ======================= İlan sınıflandırma (süzgeç için; hesap motoruna dokunmaz) =======================
fun kurumTuru(x: Ilan): String {
    val k = x.kurum.lowercase()
    return when {
        "belediye" in k || "büyükşehir" in k || "il özel idaresi" in k -> "belediye"
        "üniversite" in k || "rektörlü" in k || "enstitü" in k -> "universite"
        "bakanlı" in k || "başkanlı" in k || "genel müdürlü" in k || "kurumu" in k || "müsteşarlı" in k -> "merkez"
        else -> "diger"
    }
}
val KURUM_TURLERI = listOf("belediye" to "Belediye", "universite" to "Üniversite", "merkez" to "Bakanlık / kurum", "diger" to "Diğer")
val KADRO_TURLERI = listOf("memur" to "Memur", "sozlesmeli" to "Sözleşmeli", "isci" to "İşçi", "kariyer" to "Uzman yrd.")

fun Pozisyon.kpssIster() = sartlar.any { it.tur == "kpss" || it.tur == "puanTur" } || kpssPuan != null
fun Ilan.kpssIster() = pozisyonlar.any { it.kpssIster() }
fun Ilan.mulakatli() = ozet.etiketler.any { "Sözlü" in it || "Uygulama" in it }
fun Pozisyon.bolumTutuyor() = sartlar.any { it.tur == "bolum" && it.durum == "tamam" && "fark etmiyor" !in it.not }

/** Pozisyonun şartlarından yüzde kaçını tuttuğu (bilinmeyen şartlar sayılmaz) */
fun Pozisyon.uyumYuzde(): Int? {
    val L = sartlar.filter { it.tur != null && it.tur != "bilinmeyen" }
    if (L.isEmpty()) return null
    return (L.count { it.durum == "tamam" } * 100) / L.size
}

/** Şart tutmuyorsa ne yapılabilir (kısa, genel öneri) */
fun sartOnerisi(s: Sart): String? = if (s.durum == "tamam") null else when (s.tur) {
    "kpss", "puanTur" -> "KPSS puanın yetmiyor ya da istenen puan türü sende yok. Sonraki KPSS'ye girip bu puan türünde sonuç alırsan bu kadroya başvurabilirsin."
    "okul" -> "İstenen okul düzeyi farklı. Bazı ilanlar yalnız tam o düzeyi ister (üst mezun alınmaz); ilan metnine bak."
    "bolum" -> "Bölümün listede yok. İlan metnindeki bölüm listesini kontrol et; denk bölümler bazen kabul edilir."
    "ehliyet" -> "İstenen sürücü belgesi sınıfını alırsan şart tamamlanır. Profiline ehliyetini girmeyi unutma."
    "yasUst", "yasAlt", "dogum" -> "Yaş sınırı. İlanın son günündeki yaşın esas alınır; askerlik süresi bazı ilanlarda yaş sınırına eklenir, ilan metnine bak."
    "boy" -> "Boy-kilo şartı. Ölçüm genellikle sınavda yapılır; ilanda yazan sınırlara bak."
    "askerlik" -> "Askerlik durumu şartı (erkek adaylar). Tecilli ya da muafsan ilan metnine bak."
    "cinsiyet" -> "Bu kadro belirli bir cinsiyet için açılmış."
    "deneyim" -> "Deneyim şartı. SGK hizmet dökümünle belgelenir."
    "belge" -> "Bir belge/sertifika isteniyor. Hazırlık listesinden takip et."
    else -> null
}
