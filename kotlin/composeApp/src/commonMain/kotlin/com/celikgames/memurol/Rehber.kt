package com.celikgames.memurol

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Rehber: ilan olmasa da her zaman dolu, bizim yazdığımız bilgilendirici içerik
 * (memurluk yolu, KPSS, atama süreci, kurumlar, terimler, SSS). Kaynak: kamuya açık
 * genel bilgi; kesin kural her zaman ilan metni ve resmî mevzuattır.
 *
 * Gövde satır biçimi: "## " alt başlık, "• " madde, düz metin paragraf.
 */
data class RehberYazi(val id: String, val baslik: String, val ozet: String, val govde: List<String>)
data class RehberKategori(val ad: String, val aciklama: String, val yazilar: List<RehberYazi>)

fun rehberYazi(id: String): RehberYazi? = REHBER.flatMap { it.yazilar }.firstOrNull { it.id == id }

val REHBER: List<RehberKategori> = listOf(
    RehberKategori("Nereden başlamalı", "Memurluğa giden yolun tamamı, sade anlatımla.", listOf(
        RehberYazi("yol", "Memur nasıl olunur? 6 adım", "Sınavdan göreve kadar yolun tamamı.", listOf(
            "Kamuda kadrolu memurluğun (657 sayılı Kanun'a göre) genel yolu altı adımda özetlenebilir. Her kurumun kendi kuralları olabilir; aşağıdakiler en sık karşılaşılan akıştır.",
            "## 1. Şartları öğren",
            "Eğitim düzeyi (lise, ön lisans, lisans), bölüm, yaş, askerlik, boy-kilo gibi şartlar kadroya göre değişir. İlan metnindeki 'özel şartlar' bölümü en kritik yerdir.",
            "## 2. KPSS'ye gir",
            "B grubu kadroların çoğu için KPSS puanı şarttır. Puan türü (ör. KPSSP3) ve düzeyin (lisans / ön lisans / ortaöğretim) ilana uymalıdır. KPSS puanı 2 yıl geçerlidir.",
            "## 3. İlanları takip et",
            "İlanlar Resmî Gazete (Çeşitli İlanlar), Kariyer Kapısı ve kurumların kendi sitelerinde yayımlanır. Memur Ol bunları derleyip profiline uyanları öne çıkarır.",
            "## 4. Başvur",
            "Başvurular çoğunlukla Kariyer Kapısı (e-Devlet) üzerinden ya da kurumun kendi sisteminden yapılır. Son güne bırakma; belge eksikliği eleme sebebidir.",
            "## 5. Sınav / mülakat",
            "Doğrudan yerleştirmede ek sınav olmaz; KPSS puanı ve tercih yeterlidir. Bazı kadrolarda (ör. zabıta, itfaiye) sözlü ve uygulamalı sınav bulunur.",
            "## 6. Atama ve göreve başlama",
            "Yerleştikten sonra istenen belgeler ve gerekli ise güvenlik soruşturması / arşiv araştırması tamamlanır, ardından göreve başlanır.",
            "Not: Bu genel bir özettir; kesin kural her zaman ilanın kendi metnidir.",
        )),
        RehberYazi("gruplar", "A grubu mu, B grubu mu?", "İki temel kadro grubu ve farkları.", listOf(
            "Kamu personel alımında kadrolar genelde iki grupta anılır.",
            "## B grubu",
            "KPSS puanıyla alınan kadrolar. Yerleştirme ya merkezi tercihle (ÖSYM / Kariyer Kapısı), ya da kurumun kendi ilanıyla (bazen ek sözlü / uygulamalı sınav) yapılır. Memur, VHKİ, tekniker, zabıta, büro personeli gibi birçok kadro bu gruptadır.",
            "## A grubu",
            "Kurumların kendi giriş sınavlarıyla alınan uzman / müfettiş / denetçi kadroları (ör. uzman yardımcısı, müfettiş yardımcısı, kaymakam adayı). KPSS belirli bir taban puan şartı olarak istenir; asıl eleme kurumun yazılı + sözlü sınavıdır.",
            "Hangi grupta olduğunu ilan metni ve kadro unvanı belli eder.",
        )),
    )),
    RehberKategori("KPSS rehberi", "Sınavın ne olduğu, puan türleri ve takvim.", listOf(
        RehberYazi("kpss-nedir", "KPSS nedir?", "Kamu Personeli Seçme Sınavı'nın temelleri.", listOf(
            "KPSS (Kamu Personeli Seçme Sınavı), kamu kurumlarına personel alımında kullanılan merkezi sınavdır; ÖSYM tarafından yapılır.",
            "Üç eğitim düzeyinde uygulanır: ortaöğretim (lise), ön lisans ve lisans. Hangisine gireceğin mezuniyet düzeyine bağlıdır.",
            "Genel Yetenek (Türkçe, Matematik) ve Genel Kültür (Tarih, Coğrafya, Vatandaşlık, güncel bilgiler) testleri ortaktır. Lisans düzeyinde ayrıca eğitim bilimleri veya A grubu / öğretmenlik için alan sınavları olabilir.",
            "KPSS puanı, açıklandığı tarihten itibaren 2 yıl geçerlidir. Süre dolmadan yeni sınava girip puanını yenileyebilirsin.",
            "Kesin takvim, konu dağılımı ve başvuru için ÖSYM kılavuzlarını esas al.",
        )),
        RehberYazi("kpss-puan", "KPSS puan türleri", "P3, P93, P94... hangisi ne?", listOf(
            "KPSS tek bir puan değil, farklı test ağırlıklarıyla hesaplanan birden çok puan türü üretir. Her kadro, hangi puan türünü istediğini ilanında belirtir.",
            "## Lisans",
            "B grubu kadrolarda en çok kullanılan tür KPSSP3'tür. Öğretmenlik için KPSSP10 ve alan sınavı (ÖABT) kullanılır. A grubu kadrolar farklı puan türleri isteyebilir.",
            "## Ön lisans",
            "Ön lisans mezunları için temel puan türü KPSSP93'tür.",
            "## Ortaöğretim (lise)",
            "Lise mezunları için temel puan türü KPSSP94'tür.",
            "İlan 'KPSSP3' diyorsa, lisans düzeyinde o puan türüne sahip olman gerekir; ön lisans / ortaöğretim puanın o ilana uymaz. Memur Ol, girdiğin puan türünü ilanın istediğiyle karşılaştırır.",
        )),
        RehberYazi("kpss-takvim", "KPSS ne zaman, kaç yılda bir?", "Sınav sıklığı ve geçerlilik.", listOf(
            "Lisans KPSS genelde her yıl yapılır. Ön lisans ve ortaöğretim KPSS ise genelde iki yılda bir, dönüşümlü uygulanır. Takvim değişebildiği için ÖSYM yıllık sınav takvimini kontrol et.",
            "Puan 2 yıl geçerli olduğu için, iki yılda bir yapılan düzeylerde puanın bir sonraki sınava kadar geçerliliğini korur.",
            "Başvuru ve ücret dönemlerini kaçırmamak için ÖSYM'den SMS / e-posta bildirimlerini açık tut.",
        )),
    )),
    RehberKategori("Atama süreci", "İlandan göreve: başvuru, yerleştirme, soruşturma.", listOf(
        RehberYazi("basvuru", "Başvuru nasıl yapılır?", "Kariyer Kapısı, belgeler, dikkat edilecekler.", listOf(
            "Çoğu kamu ilanına başvuru, e-Devlet üzerinden Kariyer Kapısı ile yapılır. Bazı kurumlar kendi başvuru sistemini kullanır; ilan hangisini söylüyorsa o geçerlidir.",
            "## Gereken tipik belgeler",
            "• Diploma / mezun belgesi (e-Devlet'ten alınabilir)",
            "• KPSS sonuç belgesi",
            "• Kimlik ve adli sicil kaydı (çoğu e-Devlet'ten)",
            "• Askerlik durum belgesi (erkek adaylar)",
            "• Bazı kadrolarda sertifika, ehliyet veya sağlık raporu",
            "## Dikkat",
            "Son güne bırakma; sistem yoğunluğu ve belge eksikliği başvuruyu riske atar. Bölüm, puan türü ve yıl bilgilerinin ilanla birebir uyduğundan emin ol.",
        )),
        RehberYazi("yerlestirme", "Yerleştirme, asıl ve yedek", "Sıralama, asıl / yedek liste, tercih.", listOf(
            "Doğrudan yerleştirmede adaylar KPSS puanına göre sıralanır; kadro sayısı kadar aday 'asıl', sonrakiler 'yedek' listeye girer.",
            "Asıl adaylardan göreve başlamayan ya da şartları tutmayan olursa, yedek listeden sırayla çağrılır.",
            "Kurumun kendi sınavı olan kadrolarda, KPSS puanı genelde kadro sayısının birkaç katı adayı sözlü / uygulamalı sınava çağırmak için kullanılır; nihai sıralama sınav sonucuna göre yapılır.",
        )),
        RehberYazi("sorusturma", "Güvenlik soruşturması ve göreve başlama", "Son adımlar ve süreler.", listOf(
            "Yerleşen adaylardan atama için belgeler istenir (sağlık raporu, gerekli ise güvenlik soruşturması / arşiv araştırması formu vb.).",
            "Güvenlik soruşturması ve arşiv araştırması, görevin gerektirdiği durumlarda yapılır ve tamamlanması zaman alabilir.",
            "Belgeler ve soruşturma tamamlanınca atama kararı çıkar; göreve başlama tarihi tebliğ edilir. Verilen sürelere uymak önemlidir, süre kaçırmak hak kaybı doğurabilir.",
        )),
    )),
    RehberKategori("Kurum rehberi", "Hangi kurum kimleri, nasıl alır?", listOf(
        RehberYazi("belediye", "Belediyeler", "Zabıta, itfaiye, memur, tekniker...", listOf(
            "Belediyeler; zabıta memuru, itfaiye eri, memur (VHKİ, büro), mühendis, tekniker, avukat gibi kadrolar alır.",
            "Zabıta ve itfaiye alımlarında KPSS puanının yanında genelde boy-kilo şartı ve sözlü / uygulamalı (dayanıklılık) sınav bulunur.",
            "İlanlar belediyenin kendi sitesinde ve Resmî Gazete'de yayımlanır.",
        )),
        RehberYazi("bakanlik", "Bakanlıklar ve bağlı kuruluşlar", "VHKİ, memur, uzman yardımcısı...", listOf(
            "Bakanlıklar ve bağlı / ilgili kuruluşlar (ör. SGK, vergi daireleri, tapu) hem B grubu (memur, VHKİ, tekniker) hem A grubu (uzman yardımcısı, müfettiş yardımcısı) alımları yapar.",
            "B grubu kadrolar KPSS puanı ve çoğunlukla sözlü sınavla; A grubu kadrolar yazılı + sözlü giriş sınavıyla alınır.",
        )),
        RehberYazi("adliye", "Adalet Bakanlığı / Adliyeler", "Zabıt kâtibi, icra kâtibi, mübaşir.", listOf(
            "Adliyelerde en çok alınan kadrolar zabıt kâtibi, icra kâtibi ve mübaşirdir.",
            "Zabıt kâtipliğinde KPSS puanı, çoğu zaman klavye (hız) uygulama sınavı ve sözlü sınav birlikte değerlendirilir. Belirli bir yazma hızı şartı olabilir.",
        )),
        RehberYazi("universite", "Üniversiteler", "İdari personel ve akademik kadrolar.", listOf(
            "Üniversiteler, 657'ye tabi idari personel (memur, bilgisayar işletmeni, tekniker, hemşire, sekreter) ile akademik personel (araştırma görevlisi, öğretim görevlisi) alır.",
            "İdari kadrolar KPSS (B grubu) ile; akademik kadrolar ALES, yabancı dil ve kurumun kendi değerlendirmesiyle alınır. Memur Ol öğretim üyesi / elemanı ilanlarını kapsam dışında tutar.",
        )),
    )),
    RehberKategori("Terimler sözlüğü", "Kamu ilanlarında sık geçen kısaltma ve kavramlar.", listOf(
        RehberYazi("terimler", "Sık geçen terimler", "4/A, 4/B, GİH, naklen atama...", listOf(
            "## İstihdam türleri (657 sayılı Kanun)",
            "• 4/A – Kadrolu memur: Devlet memuru kadrosunda, iş güvenceli.",
            "• 4/B – Sözleşmeli personel: Belirli pozisyonda, sözleşmeyle çalışan personel.",
            "• 4/D – Sürekli işçi: İş Kanunu'na tabi işçi kadrosu.",
            "## Hizmet sınıfları",
            "• GİH – Genel İdare Hizmetleri (memur, VHKİ, şef...).",
            "• THS – Teknik Hizmetler (mühendis, tekniker, teknisyen).",
            "• SHS – Sağlık Hizmetleri (hemşire, sağlık teknikeri).",
            "• YHS – Yardımcı Hizmetler.",
            "## Atama türleri",
            "• Açıktan atama: İlk kez ya da kamudan ayrılmış birinin yeniden atanması.",
            "• Naklen atama: Hâlihazırda memur olan birinin başka kuruma geçmesi.",
            "• Muvafakat: Memurun mevcut kurumunun, başka kuruma geçişine izni.",
            "## Diğer",
            "• VHKİ: Veri Hazırlama ve Kontrol İşletmeni.",
            "• Asıl / Yedek: Kadroya hak kazanan ve sıradaki bekleyen adaylar.",
            "• Güvenlik soruşturması / arşiv araştırması: Atama öncesi yapılan inceleme.",
            "• EKPSS: Engelli adaylar için Kamu Personel Seçme Sınavı.",
        )),
    )),
    RehberKategori("İpuçları ve SSS", "Pratik öneriler ve sık sorulan sorular.", listOf(
        RehberYazi("ipuclari", "Başvuru ipuçları", "Sık yapılan hatalar ve pratik öneriler.", listOf(
            "• İlanın 'özel şartlar' kısmını satır satır oku; eleme en çok burada olur.",
            "• Bölüm adının tam eşleşmesine dikkat et; 'veya dengi' ifadesi yoksa yakın bölüm kabul edilmeyebilir.",
            "• KPSS puan türü ve yılının geçerli olduğundan emin ol (2 yıl).",
            "• Belgeleri önceden e-Devlet'ten hazırla; son güne bırakma.",
            "• Birden çok ilana uyuyorsan, son günlere göre takvimle; Memur Ol 'Yaklaşan son günler' bölümünde hatırlatır.",
            "• Başvuru sonrası dekont / başvuru çıktısını sakla.",
        )),
        RehberYazi("sss", "Sıkça sorulan sorular", "KPSS'siz alım, yaş, puan...", listOf(
            "## KPSS'siz memur olunur mu?",
            "Bazı istisnai alımlar (ör. bazı sürekli işçi / 4-D alımları İŞKUR üzerinden, bazı sözleşmeli sağlık veya din görevlisi alımları) KPSS şartı olmadan ya da farklı kriterlerle yapılabilir. Çoğu memur kadrosu için KPSS gerekir.",
            "## Kaç yaşına kadar memur olunabilir?",
            "Genel şart 18 yaşını doldurmaktır; üst yaş sınırı kadroya göre değişir. Çoğu genel kadroda belirgin bir üst sınır olmayabilir, ama zabıta / itfaiye gibi kadrolarda ör. 30 yaş sınırı konabilir. İlan ne diyorsa o geçerlidir.",
            "## KPSS puanım kaç olmalı?",
            "Sabit bir baraj yoktur; yerleşme, o kadroya başvuran adayların puan sıralamasına göre oluşan 'taban puana' bağlıdır. Taban puanlar her yıl değişir.",
            "## Mezun olmadan başvurabilir miyim?",
            "Genelde başvuru / atama anında mezun olma şartı aranır. İlandaki tarihe dikkat et.",
            "Bu cevaplar genel bilgilendirmedir; kesin kural ilan metni ve resmî mevzuattır.",
        )),
    )),
) + REHBER_EK

// ---------------- Rehber sekmesi (kategoriler + yazı listesi) ----------------
@Composable
fun RehberSekmesi(d: UygulamaDurum) {
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Marka()
                Text("Rehber ve araçlar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Soluk("Başvuru takvimi, KPSS net hesaplayıcı ve memurluk yolu, KPSS, atama süreci, kamu terimleri üzerine kısa, anlaşılır anlatımlar.")
            }
        }
        item { AraclarBolumu(d) }
        REHBER.forEach { kat ->
            item {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(kat.ad, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Soluk(kat.aciklama)
                }
            }
            items(kat.yazilar, key = { it.id }) { y ->
                Kart(Modifier.padding(horizontal = 16.dp), tikla = { d.git(Ekran.RehberYazi(y.id)) }) {
                    Text(y.baslik, fontWeight = FontWeight.Bold)
                    Soluk(y.ozet)
                }
            }
        }
        item { Soluk(RESMI_DEGIL, Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
    }
}

// ---------------- Rehber yazı ekranı (tam ekran, geri tuşlu) ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RehberYaziEkrani(d: UygulamaDurum, id: String) {
    val y = rehberYazi(id)
    Scaffold(topBar = {
        TopAppBar(title = { Text(y?.baslik ?: "Rehber", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } },
            actions = { if (y != null) IconButton(onClick = { paylas(y.baslik + "\n\n" + y.govde.joinToString("\n") { it.removePrefix("## ") } + "\n\n— Memur Ol") }) {
                Icon(Icons.Rounded.Share, "Paylaş / kopyala") } })
    }) { ic ->
        if (y == null) {
            Box(Modifier.padding(ic).padding(24.dp)) { Soluk("Yazı bulunamadı.") }
            return@Scaffold
        }
        LazyColumn(Modifier.padding(ic), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text(y.baslik, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold) }
            item { Text(y.ozet, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp) }
            items(y.govde) { par -> RehberParagraf(par) }
            item { Soluk(RESMI_DEGIL, Modifier.padding(top = 12.dp)) }
        }
    }
}

@Composable
private fun RehberParagraf(p: String) {
    when {
        p.startsWith("## ") -> Text(p.removePrefix("## "), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
        p.startsWith("• ") -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("•", fontSize = 15.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(p.removePrefix("• "), Modifier.weight(1f), fontSize = 15.sp, lineHeight = 22.sp)
        }
        else -> Text(p, fontSize = 15.sp, lineHeight = 22.sp)
    }
}
