package com.celikgames.memurol

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

@Serializable
data class KasaBelge(val id: String, val ad: String, val eklendi: String = "")

private const val KASA_EN_COK = 40

/** Başvurularda en çok istenen belgeler (ad önerisi; kişi değiştirebilir) */
private val KASA_TURLERI = listOf(
    "Kimlik (ön)", "Kimlik (arka)", "Diploma", "Transkript", "KPSS sonuç belgesi", "Vesikalık", "Ehliyet",
    "Askerlik durum belgesi", "Adli sicil kaydı", "Sağlık raporu", "Yabancı dil belgesi", "Sertifika",
)

/** Belge listesi (yalnız adlar ve kimlikler; fotoğraflar ayrı dosyalarda) */
object KasaListe {
    private val S = ListSerializer(KasaBelge.serializer())
    var liste by mutableStateOf(runCatching { Depo.oku("kasa")?.let { JSON.decodeFromString(S, it) } }.getOrNull() ?: emptyList())
        private set
    private fun kaydet() = Depo.yaz("kasa", JSON.encodeToString(S, liste))
    fun ekle(b: KasaBelge) { liste = liste + b; kaydet() }
    fun sil(b: KasaBelge) { Kasa.sil(b.id + ".jpg"); Kasa.sil(b.id + "_k.jpg"); liste = liste.filter { it.id != b.id }; kaydet() }
    fun adDegis(b: KasaBelge, ad: String) { liste = liste.map { if (it.id == b.id) it.copy(ad = ad) else it }; kaydet() }
}

/** Dosyayı arka planda okuyup çözer (ana iş parçacığı donmasın) */
@Composable
private fun kasaResmi(dosya: String): State<ImageBitmap?> = produceState<ImageBitmap?>(null, dosya) {
    value = withContext(Dispatchers.Default) { Kasa.oku(dosya)?.let { Kasa.coz(it) } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasaEkrani(d: UygulamaDurum) {
    val liste = KasaListe.liste
    var adSor by remember { mutableStateOf(false) }
    var hazirlaniyor by remember { mutableStateOf(false) }
    var hata by remember { mutableStateOf<String?>(null) }
    var acik by remember { mutableStateOf<KasaBelge?>(null) }
    val kapsam = rememberCoroutineScope()

    fun ekle(ad: String) {
        hata = null
        Kasa.resimSec { r ->
            if (r == null) return@resimSec
            hazirlaniyor = true
            kapsam.launch {
                val id = "b" + simdiIso().filter { it.isDigit() }.take(17) + (0..999).random()
                val tamam = withContext(Dispatchers.Default) { Kasa.yaz("$id.jpg", r.buyuk) && Kasa.yaz("${id}_k.jpg", r.kucuk) }
                if (tamam) KasaListe.ekle(KasaBelge(id, ad, bugunTr().toString())) else { Kasa.sil("$id.jpg"); hata = "Fotoğraf kaydedilemedi. Telefonda yer kalmamış olabilir." }
                hazirlaniyor = false
            }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Belge kasam") }, navigationIcon = { IconButton(onClick = { d.geri() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") } }) },
        floatingActionButton = {
            if (liste.size < KASA_EN_COK) ExtendedFloatingActionButton(onClick = { if (!hazirlaniyor) adSor = true }, icon = { Icon(Icons.Rounded.AddAPhoto, null) }, text = { Text("Belge ekle") })
        },
    ) { ic ->
        LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.padding(ic), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Kart {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Başvuruda istenen belgelerinin fotoğrafı elinin altında olsun.", fontWeight = FontWeight.SemiBold)
                        }
                        Soluk("Fotoğraflar yalnız bu telefonda, uygulamanın kendi klasöründe durur; internete gönderilmez, yedeğe girmez. Uygulamayı silersen bunlar da silinir.")
                    }
                    if (!d.ek.kilit) Kart(tikla = { d.git(Ekran.Ayarlar) }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Lock, null, tint = LocalDurum.current.yok)
                            Column(Modifier.weight(1f)) {
                                Text("Uygulama kilidini aç", fontWeight = FontWeight.Bold)
                                Soluk("Kimlik fotoğrafı gibi belgeler var; telefonun başkasının elindeyken görülmesin. Ayarlar'a gitmek için dokun.")
                            }
                        }
                    }
                    if (hazirlaniyor) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp); Soluk("Fotoğraf hazırlanıyor…")
                    }
                    hata?.let { Text(it, color = LocalDurum.current.yok, fontSize = 13.sp) }
                    if (liste.isEmpty() && !hazirlaniyor) Soluk("Henüz belge yok. \"Belge ekle\"ye dokun, galeriden fotoğrafını seç.")
                    if (liste.size >= KASA_EN_COK) Soluk("En çok $KASA_EN_COK belge saklanabilir. Yenisi için birini sil.")
                }
            }
            items(liste, key = { it.id }) { b -> KasaKutu(b) { acik = b } }
        }
    }

    if (adSor) BelgeAdiPenceresi(baslangic = "", onay = "Fotoğraf seç", kapat = { adSor = false }) { ad -> adSor = false; ekle(ad) }
    acik?.let { b -> BelgeGorunumu(KasaListe.liste.firstOrNull { it.id == b.id } ?: b) { acik = null } }
}

@Composable
private fun KasaKutu(b: KasaBelge, tikla: () -> Unit) {
    val resim by kasaResmi(b.id + "_k.jpg")
    Kart(tikla = tikla) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.3f).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            resim?.let { Image(it, b.ad, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } ?: Icon(Icons.Rounded.Description, null)
        }
        Text(b.ad, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        gunCozTers(b.eklendi)?.let { Soluk(it) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BelgeAdiPenceresi(baslangic: String, onay: String, kapat: () -> Unit, tamam: (String) -> Unit) {
    var ad by remember { mutableStateOf(baslangic) }
    AlertDialog(
        onDismissRequest = kapat,
        title = { Text("Hangi belge?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(ad, { ad = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Belgenin adı") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KASA_TURLERI.forEach { t -> SuggestionChip(onClick = { ad = t }, label = { Text(t, fontSize = 12.sp) }) }
                }
            }
        },
        confirmButton = { Button(onClick = { tamam(ad.trim().ifBlank { "Belge" }) }) { Text(onay) } },
        dismissButton = { TextButton(onClick = kapat) { Text("Vazgeç") } },
    )
}

@Composable
private fun BelgeGorunumu(b: KasaBelge, kapat: () -> Unit) {
    val resim by kasaResmi(b.id + ".jpg")
    var silSor by remember { mutableStateOf(false) }
    var adDegis by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = kapat, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = kapat) { Icon(Icons.Rounded.Close, "Kapat") }
                    Text(b.ad, Modifier.weight(1f), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { adDegis = true }) { Icon(Icons.Rounded.Edit, "Adını değiştir") }
                    IconButton(onClick = { Kasa.paylas(b.id + ".jpg", b.ad) }) { Icon(Icons.Rounded.Share, "Paylaş") }
                    IconButton(onClick = { silSor = true }) { Icon(Icons.Rounded.Delete, "Sil") }
                }
                Box(Modifier.weight(1f).fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                    resim?.let { Image(it, b.ad, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } ?: CircularProgressIndicator()
                }
            }
        }
    }
    if (silSor) AlertDialog(
        onDismissRequest = { silSor = false },
        title = { Text("\"${b.ad}\" silinsin mi?") },
        text = { Text("Fotoğraf bu telefondan kalıcı olarak silinir, geri alınamaz. Telefonunun galerisindeki aslı silinmez.") },
        confirmButton = { Button(onClick = { silSor = false; KasaListe.sil(b); kapat() }) { Text("Sil") } },
        dismissButton = { TextButton(onClick = { silSor = false }) { Text("Vazgeç") } },
    )
    if (adDegis) BelgeAdiPenceresi(baslangic = b.ad, onay = "Kaydet", kapat = { adDegis = false }) { ad -> adDegis = false; KasaListe.adDegis(b, ad) }
}
