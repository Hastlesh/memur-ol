package com.celikgames.memurol

/** iPhone'da istatistik toplanmaz (Apple 5.1.1(iv), 2026-12-11 reddi). Firebase iOS'tan kaldırıldı. */
actual object Analitik {
    actual val destekli: Boolean = false
    actual fun etkin(acik: Boolean) {}
    actual fun olay(ad: String, prm: Map<String, String>) {}
    actual fun ozellik(ad: String, deger: String?) {}
}
