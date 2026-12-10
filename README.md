# Arayan Notu (Caller Note)

Gelen aramada, arayan kişinin rehberdeki **Not** alanını ekranın üstünde banner olarak gösteren Android uygulaması.

## Ne yapar
- Telefon çalarken ve/veya arama açılınca kişinin adı + notunu gösterir (ayarlardan seçilir, ikisi de varsayılan açık).
- Banner kaydırılabilir, başlığından dikey sürüklenebilir, X ile kapatılır; arama bitince otomatik kapanır.
- Kişinin notu yoksa banner gösterilmez. Giden aramalarda gösterilmez.
- "Test et" ile rehberden kişi seçip notunu 10 sn görebilirsiniz.

## Kurulum (APK)
1. GitHub **Releases** sayfasından `arayan-notu-v0.1.0.apk` dosyasını indirin.
2. Android'de istendiğinde tarayıcı/dosya yöneticisi için **"Bilinmeyen kaynaklardan yükleme"**ye izin verin.
3. APK'yı açıp kurun, uygulamayı açın ve istenen izinleri verin.

> Bu sürüm **debug imzalı bir önizlemedir**. İleride Play Store sürümüne geçerken imza farklı olacağı için bu sürümü **kaldırıp** Play Store'dan yeniden kurmanız gerekir.

**Huawei / Xiaomi (ve benzeri) cihazlar:** Ayarlar'da uygulama için **"Uygulama başlatma" / "Otomatik başlatma"** iznini açın (ve pil kısıtlamasını kaldırın); aksi halde sistem uygulamayı durdurabilir ve banner görünmeyebilir.

## Nasıl çalışır
- `CallerScreeningService` (arayan kimliği/spam rolü): gelen numarayı alır, aramayı **asla engellemez**.
- `PhoneStateReceiver` (manifest, `PHONE_STATE`): çalma/açılma/bitiş durumlarını izler. Foreground service kullanılmaz (bildirim yok, Play FGS politikası gerekmez).
- Not, `ContactsContract.PhoneLookup` + `Data` (Note) tablosundan okunur; birden fazla kayıt varsa birleştirilir.

## İzinler
| İzin | Neden |
|---|---|
| `READ_CONTACTS` | Kişi adı ve notunu okumak |
| `READ_PHONE_STATE` | Aramanın çalması/açılması/bitmesini izlemek |
| `SYSTEM_ALERT_WINDOW` | Banner'ı arama ekranının üstünde göstermek |
| Call screening rolü | Gelen numarayı almak (aramalar engellenmez) |
| Pil optimizasyonu muafiyeti (isteğe bağlı) | Bazı üreticilerde güvenilirlik |

`READ_CALL_LOG` ve `INTERNET` izinleri **yoktur**. Ayrıntı: [PRIVACY.md](PRIVACY.md).

## Build
Gereken: JDK 17, Android SDK (compileSdk 35). `local.properties` içinde `sdk.dir=...`.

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
