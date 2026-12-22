# Play Console için önerilen cevaplar

22 Aralık 2026 itibarıyla kaynak koda ve Google yardım sayfalarına göre hazırlandı. Kod değişirse yeniden gözden geçirilmeli. **Doğrulanmalı** işaretli maddeler Console'da kontrol edilmeden kesin sayılmamalı.

## Gizlilik politikası
- **Cevap (Console'a girilecek adres):** https://natchatt.com/caller-note/privacy
- **Türkçe sayfa:** https://natchatt.com/tr/caller-note/privacy
- **İletişim:** support@natchatt.com
- **Play'e göndermeden önce yayında olmalı:** İki sayfa da henüz yayında değil. Metin `PRIVACY.md` ile aynı olmalı. PDF olamaz, bölge kısıtlaması bulunamaz.
- **Uygulama içi:** `MainActivity` kısa bir gizlilik metni ve "Gizlilik politikası" bağlantısı gösteriyor. Uygulama dili Türkçe ise Türkçe sayfa, diğer dillerde İngilizce sayfa açılır.

## Data safety
| Soru | Cevap | Gerekçe |
|---|---|---|
| Uygulama kullanıcı verisi topluyor mu? | Hayır | Manifest'te `INTERNET` izni yok; kodda veriyi cihaz dışına gönderen bir işlem yok |
| Uygulama kullanıcı verisi paylaşıyor mu? | Hayır | Üçüncü tarafa aktarım, reklam veya analiz SDK'sı yok |

- **Tanım:** Google "collect" ifadesini verinin uygulamadan cihaz dışına aktarılması olarak tanımlıyor. Yalnızca cihazda işlenen ve dışarı gönderilmeyen veri toplama sayılmıyor. Rehberin okunması ve numaranın `CallStore` içinde yerel tutulması bu yüzden "toplama" değil.
- Veri toplanmasa da form doldurulmalı ve gizlilik politikası verilmeli.
- **Doğrulanmalı:** Yüklenecek AAB'nin birleşik manifest'inde `INTERNET` izni olmadığı. Buradaki inceleme kaynak manifest'e dayanıyor.
- Kaynak: https://support.google.com/googleplay/android-developer/answer/10787469

## App access
- **Cevap:** Tüm işlevler özel erişim olmadan kullanılabilir.
- **Gerekçe:** Giriş, hesap, abonelik veya bölge kısıtı yok.
- **İnceleme ekibine not (alan varsa):**

```text
No login is required. Grant Contacts, Phone state, Display over other apps and the Caller ID & spam app role from the main screen. To see the banner without a call, save a contact with a note, tap "Test (pick a contact)" and select it. For a real call, call the device from that contact's number.
```

## Ads
- **Cevap:** Hayır, reklam içermiyor.
- **Gerekçe:** Bağımlılıklar yalnızca AndroidX, Compose ve DataStore; reklam SDK'sı yok.

## Content rating
- **Kategori:** Oyun olmayan uygulama. Console'daki seçeneğin tam adı **doğrulanmalı**.
- **Cevap:** Şiddet, cinsellik, küfür, uyuşturucu, kumar sorularına hayır.
- Kullanıcılar arası iletişim, kullanıcı içeriği paylaşımı, konum paylaşımı, satın alma: hayır.
- **Gerekçe:** Uygulama yalnızca kullanıcının kendi rehberini kendisine gösterir; içerik yayımlamaz, mesaj veya arama hizmeti sunmaz.
- Derece anket sonunda verilir; önceden varsayılmamalı.

## Target audience
- **Öneri:** 13-15, 16-17 ve 18+ seçilsin. 13 yaş altı gruplar seçilmesin. **Restrict Minor Access** açılmasın.
- **İndirmeyi kısıtlar mı?** Google'ın sayfalarında hedef yaş seçiminin tek başına indirmeyi engellediğine dair bir ifade yok. Belgelenen engel, yalnızca 18+ seçilince ayrıca işaretlenebilen Restrict Minor Access; açılırsa 18 yaş altı uygulamayı arayamaz ve indiremez. Ayrıca IARC derecesine göre ebeveyn denetimi ve bazı bölgelerde mağaza kısıtlaması uygulanabilir. [1][2]
- **Neden tüm yaşlar değil?** Google, çocukları ve yetişkinleri birlikte seçmeyi yalnızca uygulama gerçekten tüm yaşlar için tasarlandıysa istiyor; "herkes indirebilsin" gerekçesini açıkça yeterli saymıyor. [1]
- **13 yaş altı seçilirse:** Families politikası uygulanır. Başlıca yükümlülükler: [3]
  - İçeriğin çocuklara uygun olması ve Console cevaplarının doğru olması.
  - Çocuklardan toplanan kişisel ve hassas verinin açıklanması; COPPA, GDPR ve diğer yasalara uyum.
  - Reklam kimliği, IMEI, SIM seri numarası gibi tanımlayıcıların çocuklardan veya yaşı bilinmeyenlerden aktarılmaması; cihaz telefon numarasının `TelephonyManager` ile istenmemesi.
  - Yalnızca çocuklara yönelik hizmetlerde kullanımı onaylı API ve SDK'lar (karma kitlede yaş ekranı gibi istisnalarla).
  - Reklam varsa çocuklara yalnızca Families Self-Certified reklam SDK'ları ve karma kitlede tarafsız yaş ekranı.
  - Uyulmazsa uygulama kaldırılabilir veya askıya alınabilir.
- **Dikkat:** 13-15 ve 16-17 grupları da bazı ülkelerde çocuk sayılabilir; o durumda Families politikası yine uygulanır. Google, 21 yaş altı hedeflenirse yerel yasaların değerlendirilmesini istiyor. [1] Uygulamada reklam, hesap ve internet izni olmaması yükü azaltır, ancak uyumu garanti etmez. En az yükümlülük için yalnızca 18+ seçilip Restrict Minor Access kapalı bırakılabilir.
- Çocukların ilgisini çekebilir mi: Hayır.
- **Kaynaklar:**
  - [1] https://support.google.com/googleplay/android-developer/answer/9867159
  - [2] https://developer.android.com/distribute/age-appropriate-experiences
  - [3] https://support.google.com/googleplay/android-developer/answer/9893335

## Hassas izinler ve erişimler

### READ_CONTACTS
- **Durum:** Google'ın yeni kuralı Android 17 (API 37) ve üstünü hedefleyen uygulamalar için beyan istiyor; zorunlu uyum tarihi 27 Ocak 2027. Yeni sürüm API 36 hedeflediği için bu beyan şimdilik kapsam dışı görünüyor. Console'da beyan çıkıp çıkmadığı **doğrulanmalı**.
- **İleride:** Hedef API 37'ye çıkarılırsa beyan gerekir. İzin verilen kullanım listesinde "caller ID" adıyla bir madde görülmedi. En uygun seçenek (Call Screening ya da Other) ve kabul edilip edilmeyeceği **doğrulanmalı**.
- **Gerekçe:** `ContactNotes.forNumber` gelen numarayı rehberde arar; `readData` yalnızca seçili alanların kayıt türlerini sorgular. Kişi seçici yetmez, çünkü arayan önceden bilinmez ve arama sırasında kullanıcıdan kişi seçmesi beklenemez.
- **Beyan metni:**

```text
The core feature shows the user's own saved note and selected contact details when a contact calls. The app must look up the incoming number in the address book at the moment the call arrives. The Contact Picker cannot do this because the caller is not known in advance and the user cannot pick a contact while the phone is ringing. Contact data is processed on the device only; the app has no internet permission.
```

- Kaynak: https://support.google.com/googleplay/android-developer/answer/16935362

### Arama kaydı ve SMS
- **Cevap:** Kullanılmıyor, beyan gerekmez.
- **Gerekçe:** Manifest'te `READ_CALL_LOG` veya SMS izni yok. Numara `CallerScreeningService` üzerinden geliyor.

### Arayan kimliği rolü (call screening)
- **Ayrı bir beyan formu:** İncelenen sayfalarda görülmedi; Console'da **doğrulanmalı**.
- **Gerekçe:** Rol kullanıcı onayıyla alınır. `CallerScreeningService` her aramaya varsayılan yanıtı verir; aramayı engellemez veya susturmaz.

### SYSTEM_ALERT_WINDOW
- **Ayrı bir beyan formu:** İncelenen sayfalarda görülmedi; Console'da **doğrulanmalı**.
- **Gerekçe:** Yalnızca arama ve test banner'ı için kullanılır. Kullanıcı sistem ayarına yönlendirilir, banner X ile kapatılabilir.

### READ_PHONE_STATE
- **Ayrı bir beyan formu:** İncelenen sayfalarda görülmedi; Console'da **doğrulanmalı**.
- **Gerekçe:** `PhoneStateReceiver` çalma, açılma ve bitiş durumlarını izler; numarayı buradan okumaz. Bitişte banner kapanır ve kayıtlı numara silinir. İzin yoksa banner 60 saniye sonra kapanır; süresi geçen numara uygulama açılınca veya yeniden okununca silinir.

### Foreground service ve pil muafiyeti
- **Cevap:** Foreground service yok. `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` izni yok; yalnızca sistem ayar listesi açılır.

## Diğer App content beyanları
Bu soruların Console'daki güncel metni **doğrulanmalı**.

| Beyan | Cevap | Gerekçe |
|---|---|---|
| Reklam kimliği | Hayır | Manifest'te `AD_ID` izni ve reklam SDK'sı yok; birleşik manifest'te de kontrol edilmeli |
| Haber uygulaması | Hayır | Haber içeriği yok |
| Finansal özellikler | Yok | İlgili işlev yok |
| Sağlık özellikleri | Yok | İlgili işlev yok |
| Devlet uygulaması | Hayır | Yayıncı NatChatt Ltd. |
