package com.celikgames.memurol

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSData
import platform.Foundation.NSDataWritingFileProtectionComplete
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy

/** Fotoğraf seçici kapanınca: seçileni arka planda küçültür (seçici delegesi zayıf tutulur → güçlü referans aşağıda) */
private class KasaDelegeSinif : NSObject(), PHPickerViewControllerDelegateProtocol {
    var sonuc: ((KasaResim?) -> Unit)? = null
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, null)
        val geri = sonuc ?: return
        sonuc = null
        val r = didFinishPicking.firstOrNull() as? PHPickerResult
        if (r == null) { geri(null); return }
        r.itemProvider.loadDataRepresentationForTypeIdentifier("public.image") { veri, _ ->
            // Bu blok arka plan iş parçacığında çalışır: ağır iş burada, sonuç ana iş parçacığına
            val sonucResim = veri?.let { runCatching { Kasa.hazirla(it) }.getOrNull() }
            dispatch_async(dispatch_get_main_queue()) { geri(sonucResim) }
        }
    }
}
private val KasaDelege = KasaDelegeSinif()

@OptIn(ExperimentalForeignApi::class)
actual object Kasa {
    actual fun resimSec(sonuc: (KasaResim?) -> Unit) {
        val kok = UIApplication.sharedApplication.keyWindow?.rootViewController ?: run { sonuc(null); return }
        val ayar = PHPickerConfiguration()
        ayar.filter = PHPickerFilter.imagesFilter
        ayar.selectionLimit = 1
        val s = PHPickerViewController(configuration = ayar)
        KasaDelege.sonuc = sonuc
        s.delegate = KasaDelege
        (kok.presentedViewController ?: kok).presentViewController(s, true, null)
    }

    internal fun hazirla(veri: NSData): KasaResim? {
        val img = UIImage.imageWithData(veri) ?: return null
        val buyuk = olcekle(img, 1600.0)?.let { UIImageJPEGRepresentation(it, 0.85) } ?: return null
        val kucuk = olcekle(img, 320.0)?.let { UIImageJPEGRepresentation(it, 0.75) } ?: return null
        return KasaResim(buyuk.bayt(), kucuk.bayt())
    }

    /** Yönü düzeltilmiş (çizim sırasında), en uzun kenarı en çok `en` piksel */
    private fun olcekle(img: UIImage, en: Double): UIImage? {
        val (w, h) = img.size.useContents { width to height }
        if (w <= 0.0 || h <= 0.0) return null
        val k = minOf(1.0, en / maxOf(w, h))
        val yw = (w * k).coerceAtLeast(1.0); val yh = (h * k).coerceAtLeast(1.0)
        val bicim = UIGraphicsImageRendererFormat.defaultFormat()
        bicim.scale = 1.0
        val r = UIGraphicsImageRenderer(size = CGSizeMake(yw, yh), format = bicim)
        return r.imageWithActions { _ -> img.drawInRect(CGRectMake(0.0, 0.0, yw, yh)) }
    }

    private fun NSData.bayt(): ByteArray {
        val n = length.toInt()
        val b = ByteArray(n)
        if (n > 0) b.usePinned { memcpy(it.addressOf(0), bytes, length) }
        return b
    }

    private fun ByteArray.nsData(): NSData =
        if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

    private fun klasor(): String {
        val fm = NSFileManager.defaultManager
        val u = fm.URLsForDirectory(NSApplicationSupportDirectory, NSUserDomainMask).firstOrNull() as? NSURL
        val yol = (u?.path ?: "") + "/kasa"
        fm.createDirectoryAtPath(yol, true, null, null)
        return yol
    }

    private fun yol(ad: String) = klasor() + "/" + ad.filter { it.isLetterOrDigit() || it == '_' || it == '.' }

    // NSDataWritingFileProtectionComplete: telefon kilitliyken dosya şifreli, okunamaz
    actual fun yaz(ad: String, veri: ByteArray): Boolean = veri.nsData().writeToFile(yol(ad), NSDataWritingFileProtectionComplete, null)
    actual fun oku(ad: String): ByteArray? = NSData.dataWithContentsOfFile(yol(ad))?.bayt()
    actual fun sil(ad: String) { NSFileManager.defaultManager.removeItemAtPath(yol(ad), null) }

    actual fun coz(veri: ByteArray): ImageBitmap? = runCatching { org.jetbrains.skia.Image.makeFromEncoded(veri).toComposeImageBitmap() }.getOrNull()

    actual fun paylas(ad: String, baslik: String) {
        val kok = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return
        val dosya = NSURL.fileURLWithPath(yol(ad))
        kok.presentViewController(UIActivityViewController(listOf(dosya), null), true, null)
    }
}
