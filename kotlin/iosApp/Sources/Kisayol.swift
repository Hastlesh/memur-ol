import AppIntents

/// Siri / Kestirmeler: "Memur Ol'da kaç uygun ilan var?" — uygulamayı açmadan, parçacığın verisinden (App Group) sesli yanıt.
/// Veri her açılışta ve arka plan denetiminde güncellenir (Kopru.pencereYaz).
@available(iOS 16.0, *)
struct UygunIlanlarNiyeti: AppIntent {
    static var title: LocalizedStringResource = "Uygun ilanlarım"
    static var description = IntentDescription("Sana uygun kaç ilan olduğunu ve en yakın son başvuru gününü söyler.")

    func perform() async throws -> some IntentResult & ProvidesDialog {
        let d = UserDefaults(suiteName: "group.com.celikgames.memurol")?.dictionary(forKey: "pencere") ?? [:]
        let veriVar = d["var"] as? Bool ?? false
        let profilVar = d["p"] as? Bool ?? true
        guard veriVar else { return .result(dialog: "Önce Memur Ol uygulamasını bir kez aç.") }
        guard profilVar else { return .result(dialog: "Önce Memur Ol'da bilgilerini gir.") }
        let uygun = d["u"] as? Int ?? 0
        let kontrol = d["b"] as? Int ?? 0
        let son = d["s"] as? String ?? ""
        var cevap = uygun > 0 ? "\(uygun) ilana uyuyorsun." : "Şu an şartlarına tam uyan ilan yok."
        if kontrol > 0 { cevap += " \(kontrol) ilanda şartlara bakman gerekiyor." }
        if !son.isEmpty { cevap += " En yakın son gün: \(son)." }
        return .result(dialog: IntentDialog(stringLiteral: cevap))
    }
}

/// Kurulumsuz kısayol: Siri'ye söylenince ya da Kestirmeler'de hazır görünür
@available(iOS 16.0, *)
struct MemurOlKisayollari: AppShortcutsProvider {
    static var appShortcuts: [AppShortcut] {
        AppShortcut(intent: UygunIlanlarNiyeti(), phrases: [
            "\(.applicationName) uygun ilanlarım",
            "\(.applicationName)'da kaç uygun ilan var",
            "\(.applicationName) ilanlarım",
        ])
    }
}
