# Arayan Notu (Caller Note)

Gelen aramada, arayan kişinin rehberdeki notunu ve seçilen diğer bilgilerini ekranın üstünde banner olarak gösteren Android uygulaması.

Paket: `com.natchatt.callerinfo` · Sürüm: 1.0.0 (henüz yayımlanmadı) · Android 10+ (minSdk 29, targetSdk 36)

## Ne yapar
- Telefon çalarken ve/veya arama açılınca kişinin seçilen rehber bilgilerini gösterir (ayarlardan seçilir, ikisi de varsayılan açık).
- Banner kaydırılabilir, başlığından dikey sürüklenebilir, X ile kapatılır; arama bitince otomatik kapanır (telefon durumu izni yoksa 60 sn sonra).
- Alanlar: fotoğraf, ad, not, şirket, ünvan (varsayılan açık); takma ad, gruplar, e-posta, adres, doğum günü, web sitesi, ilişki, numara etiketi (varsayılan kapalı).
- Fotoğraf ve ad dışında seçili alanlardan en az biri doluysa gösterilir. "Yalnızca notu olan kişilerde göster" seçeneği vardır. Giden aramalarda gösterilmez.
- "Test et" ile rehberden kişi seçip banner'ı 10 sn görebilirsiniz.

## Kurulum (APK)
Şu an indirilebilen tek sürüm v0.1.0 önizlemesidir.

1. [v0.1.0 sürüm sayfasından](https://github.com/drascom/arayan-notu/releases/tag/v0.1.0) `arayan-notu-v0.1.0.apk` dosyasını indirin.
2. Android'de istendiğinde tarayıcı/dosya yöneticisi için **"Bilinmeyen kaynaklardan yükleme"**ye izin verin.
3. APK'yı açıp kurun, uygulamayı açın ve istenen izinleri verin.

> v0.1.0 **debug imzalı bir önizlemedir** ve eski paket adını (`com.drascom.arayannotu`) kullanır. 1.0.0'ın paket adı farklı olduğundan v0.1.0 ona güncellenmez; yeni sürüm ayrı uygulama olarak kurulur. Yeni sürüme geçerken v0.1.0'ı kaldırın. Ayarlar aktarılmaz.

**Huawei / Xiaomi (ve benzeri) cihazlar:** Ayarlar'da uygulama için **"Uygulama başlatma" / "Otomatik başlatma"** iznini açın (ve pil kısıtlamasını kaldırın); aksi halde sistem uygulamayı durdurabilir ve banner görünmeyebilir.

## Nasıl çalışır
- `CallerScreeningService` (arayan kimliği/spam rolü): gelen numarayı alır, aramayı **asla engellemez**.
- `PhoneStateReceiver` (manifest, `PHONE_STATE`): çalma/açılma/bitiş durumlarını izler. Foreground service kullanılmaz (bildirim yok, Play FGS politikası gerekmez).
- Kişi `ContactsContract.PhoneLookup` ile bulunur, alanları `Data` ve `Groups` tablolarından okunur; yalnızca seçili alanların kayıt türleri sorgulanır, birden fazla değer varsa birleştirilir.

## İzinler
| İzin | Neden |
|---|---|
| `READ_CONTACTS` | Arayan kişiyi bulmak ve rehber alanlarını okumak |
| `READ_PHONE_STATE` | Aramanın çalması/açılması/bitmesini izlemek |
| `SYSTEM_ALERT_WINDOW` | Banner'ı arama ekranının üstünde göstermek |
| Call screening rolü | Gelen numarayı almak (aramalar engellenmez) |
| Pil optimizasyonu muafiyeti (isteğe bağlı) | Bazı üreticilerde güvenilirlik |

`READ_CALL_LOG` ve `INTERNET` izinleri **yoktur**. Ayrıntı: [Gizlilik politikası](https://natchatt.com/tr/caller-note/privacy) ([English](https://natchatt.com/caller-note/privacy)), kaynak metin: [PRIVACY.md](PRIVACY.md). İletişim: support@natchatt.com

## Build
Gereken: JDK 17, Android SDK (compileSdk 36). `local.properties` içinde `sdk.dir=...`.

```sh
./gradlew assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew lint
```

## Play Store için AAB
Repo köküne `keystore.properties` oluşturun (git'e girmez):

```properties
storeFile=/yol/upload-key.jks
storePassword=...
keyAlias=...
keyPassword=...
```

```sh
./gradlew bundleRelease      # app/build/outputs/bundle/release/app-release.aab
```

`keystore.properties` yoksa release imzasız derlenir.

## Lisans
MIT — bkz. [LICENSE](LICENSE).
