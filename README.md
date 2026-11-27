### 🟢 ESOrder - Tamamen configlenebilir açık kaynak ve tamamen Türkçe order plugini
**ESOrder tamamen yenilikçi ve tamamen configlenebilir bir alım siparişi sistemi pluginidir.**

**Özellikleri:**
- Oyuncular kendi alım siparişlerini oluşturabilir, diğer oyuncular teslim ederek para kazanır!
- Büyü sistemi ile büyülü eşya siparişi verme — kılıç, kazma, yay, elytra ve daha fazlası!
- Vergi sistemi — configden ayarlanabilir, sunucunuzla tam senkronize
- Otomatik süre dolumu — süresi dolan siparişler arşivlenir, para iade edilir
- Bütün mesaj ve yazıları değiştirebilme
- Prefix özelliği
- Sunucunuz ile tamamen senkronize

**Mükemmel Performans ve Veri Güvenliği ile eskimiş YAML veri kaydetme mantığını geride bırakarak SQLite WAL kullanarak 0 gecikme ile çalışarak sunucudaki verileri veritabanında tutar.** 🎉

Tamamen Türkçe item isim desteği bulunmakta. Arama yaparken Türkçe yazmanız yeterli! Tabela ile miktar, fiyat ve arama girişi sayesinde hiç chat kullanmadan tam arayüz üzerinden işlem yapabilirsiniz! ⚔️
> → 300+ item Türkçe karşılığıyla listelenir ve aranabilir.
> → Tabela açılarak miktar ve fiyat yazılır, chat karışmaz.
> → Büyülü eşya siparişinde otomatik büyü seçim ekranı açılır.

### **Nasıl Çalışır?** 💀
> - `/order` yazarak ana menüye ulaşabilirsiniz. Bu menüde tüm aktif alım siparişlerini görebilir, sıralayabilir ve filtreleyebilirsiniz.
> - Siparişe tıklayarak teslim menüsüne geçiş yapılır.
> - Envanterindeki eşyaları teslim envanterine koyarak **Onayla** butonuna basırsın, para anında hesabına geçer.
> - Siparişini oluşturan oyuncu ise Siparişlerim menüsünden ilerlemesini takip eder, dilerse iptal eder.

### **Komutlar ve Yetkiler** ⚙️
> - `/order` → Ana menüyü açar. `esorder.use` LP yetkisidir.
> - `/orders` → Aynı komut (takma ad). `esorder.use` LP yetkisidir.
> - `/siparis` → Türkçe takma ad. `esorder.use` LP yetkisidir.
> - `/esorderadmin reload` → Tüm yapılandırma dosyalarını yeniler. `esorder.admin` LP yetkisidir.
> - `/esorderadmin gui` → Tüm aktif siparişleri admin gözüyle listeler, silebilir. `esorder.admin` LP yetkisidir.
> - `/esorderadmin removeorder <oyuncu> <siparişId>` → Belirli bir siparişi siler, parayı iade eder. `esorder.admin` LP yetkisidir.

### **Destek:** discord.gg/Ev9UmY7MaD
**Espuw Development tarafından geliştirilmiştir. Ücretsiz pluginlerin ardı arkası kesilmeyecektir!** 🛡️
