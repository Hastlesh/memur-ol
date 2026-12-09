package com.celikgames.memurol

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope

class MainActivity : ComponentActivity() {
    private lateinit var durum: UygulamaDurum
    private var izinSonuc: ((Boolean) -> Unit)? = null
    private val izinPenceresi = registerForActivityResult(ActivityResultContracts.RequestPermission()) { izin ->
        izinSonuc?.invoke(izin && Telefon.bildirimIzni()); izinSonuc = null
    }

    private var kilitSonuc: ((Boolean) -> Unit)? = null
    private val kilitPenceresi = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        kilitSonuc?.invoke(r.resultCode == RESULT_OK); kilitSonuc = null
    }

    // Belge kasası: Android'in fotoğraf seçicisi (izin istemez)
    private var resimSonuc: ((android.net.Uri?) -> Unit)? = null
    private val resimSecici = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        resimSonuc?.invoke(uri); resimSonuc = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AndroidBaglam.ctx = applicationContext
        AndroidBaglam.etkinlik = java.lang.ref.WeakReference(this)
        Kasa.seciciAc = { sonuc ->
            resimSonuc = sonuc
            resimSecici.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        AndroidBaglam.kilitIsteyici = { neden, sonuc ->
            @Suppress("DEPRECATION")
            val i = (getSystemService(KEYGUARD_SERVICE) as android.app.KeyguardManager).createConfirmDeviceCredentialIntent("Memur Ol", neden)
            if (i == null) sonuc(false) else { kilitSonuc = sonuc; kilitPenceresi.launch(i) }
        }
        Telefon.izinIsteyici = { sonuc ->
            if (Build.VERSION.SDK_INT >= 33) { izinSonuc = sonuc; izinPenceresi.launch(Manifest.permission.POST_NOTIFICATIONS) } else sonuc(Telefon.bildirimIzni())
        }
        Telefon.kanalKur(); Telefon.kisayollariKur()
        if (Istatistik.izin) runCatching { Analitik.etkin(true) }
        AdMob.baslat(this)
        durum = UygulamaDurum(lifecycleScope)
        hedef(intent)
        // Geri tuşu: uygulama içi ekran yığını; en baştaysa uygulamadan çık
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!durum.geri()) { isEnabled = false; onBackPressedDispatcher.onBackPressed(); isEnabled = true }
            }
        })
        setContent { App(durum) }
    }

    // Uygulama kilidi: 2 dakikadan uzun arka planda kaldıysa yeniden sorulur
    private var arkaPlan = 0L
    override fun onStop() { super.onStop(); arkaPlan = System.currentTimeMillis() }
    override fun onStart() {
        super.onStart()
        if (arkaPlan > 0 && System.currentTimeMillis() - arkaPlan > 120_000 && ::durum.isInitialized) durum.ek.kilitAcik = false
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); hedef(intent) }

    /** Bildirim / kısayol / parçacıktan gelen hedef. Yalnız bilinen sekmeler; ilan kimliği listede yoksa ekran zaten "artık listede yok" der. */
    private fun hedef(i: Intent?) {
        if (i == null) return
        val sekme = i.getStringExtra("sekme")?.takeIf { it in setOf("uygun", "ilanlar", "profil") } ?: return
        val ilan = i.getStringExtra("ilan")?.takeIf { it.length in 1..200 }
        val poz = i.getStringExtra("poz")?.takeIf { it.length in 1..220 }
        durum.hedefAc(ilan, poz, sekme)
        i.removeExtra("sekme")
    }

    override fun onDestroy() { durum.cekirdek.kapat(); super.onDestroy() }
}
