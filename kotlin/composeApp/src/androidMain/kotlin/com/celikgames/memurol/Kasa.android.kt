package com.celikgames.memurol

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.Executors

actual object Kasa {
    private val klasor get() = File(AndroidBaglam.ctx.filesDir, "kasa").apply { mkdirs() }
    private val isci = Executors.newSingleThreadExecutor()
    private val ana = android.os.Handler(android.os.Looper.getMainLooper())

    /** MainActivity fotoğraf seçiciyi açar, seçilen adresi verir (null = vazgeçti) */
    var seciciAc: (((Uri?) -> Unit) -> Unit)? = null

    actual fun resimSec(sonuc: (KasaResim?) -> Unit) {
        val ac = seciciAc ?: run { sonuc(null); return }
        ac { uri ->
            if (uri == null) { sonuc(null); return@ac }
            isci.execute {
                val r = runCatching { hazirla(uri) }.getOrNull()
                ana.post { sonuc(r) }
            }
        }
    }

    private fun hazirla(uri: Uri): KasaResim? {
        val cr = AndroidBaglam.ctx.contentResolver
        val ham = cr.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (ham.size > 40 * 1024 * 1024) return null   // 40 MB üstü fotoğraf değil
        // Önce yalnız boyut: bellek taşmasın diye 2'nin katlarıyla küçülterek çöz
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(ham, 0, ham.size, o)
        if (o.outWidth <= 0) return null
        var ornek = 1
        while (maxOf(o.outWidth, o.outHeight) / (ornek * 2) >= 1600) ornek *= 2
        var bmp = BitmapFactory.decodeByteArray(ham, 0, ham.size, BitmapFactory.Options().apply { inSampleSize = ornek }) ?: return null
        // Telefonun kaydettiği yön (EXIF) düzeltilir
        val yon = runCatching { android.media.ExifInterface(ham.inputStream()).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)
        val derece = when (yon) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
        if (derece != 0f) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(derece) }, true)
        val buyuk = olcekle(bmp, 1600)
        val kucuk = olcekle(bmp, 320)
        return KasaResim(jpeg(buyuk, 85), jpeg(kucuk, 75))
    }

    private fun olcekle(b: Bitmap, en: Int): Bitmap {
        val m = maxOf(b.width, b.height)
        if (m <= en) return b
        val k = en.toFloat() / m
        return Bitmap.createScaledBitmap(b, (b.width * k).toInt().coerceAtLeast(1), (b.height * k).toInt().coerceAtLeast(1), true)
    }

    private fun jpeg(b: Bitmap, kalite: Int) = ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, kalite, it) }.toByteArray()

    private fun dosya(ad: String) = File(klasor, ad.filter { it.isLetterOrDigit() || it == '_' || it == '.' })

    actual fun yaz(ad: String, veri: ByteArray): Boolean = runCatching { dosya(ad).writeBytes(veri); true }.getOrDefault(false)
    actual fun oku(ad: String): ByteArray? = runCatching { dosya(ad).takeIf { it.exists() }?.readBytes() }.getOrNull()
    actual fun sil(ad: String) { runCatching { dosya(ad).delete() } }

    actual fun coz(veri: ByteArray): ImageBitmap? = runCatching { BitmapFactory.decodeByteArray(veri, 0, veri.size)?.asImageBitmap() }.getOrNull()

    actual fun paylas(ad: String, baslik: String) {
        runCatching {
            val f = dosya(ad).takeIf { it.exists() } ?: return
            val ctx = AndroidBaglam.ctx
            val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".kasa", f)
            val i = Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, u).putExtra(Intent.EXTRA_SUBJECT, baslik)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            ctx.startActivity(Intent.createChooser(i, "Paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }
    }
}
