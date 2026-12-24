# iFFalcon Kumanda – ilk deneme

Bu proje, Android telefonu Bluetooth HID klavye/kumanda gibi tanıtmayı deneyen ilk prototiptir.

## Önemli
- Bu henüz doğrulanmış/garantili çalışan bir kumanda değildir. Poco X6 Pro'nun Android sürümü HID Device rolünü desteklemeli; televizyon da telefonu Bluetooth klavye/kumanda olarak kabul etmelidir.
- Telefonun normal Bluetooth ayarlarından eşleşmesi tek başına yeterli olmayabilir.
- Netflix / Prime / TV+ tuşları deneme tuşlarıdır. Uygulamaları açmaları garanti değildir; televizyonun bu HID tuşlarını nasıl yorumladığına bağlıdır.
- Android'de bazı üreticiler HID Device profilini kısıtlayabilir. Böyle bir durumda uygulama koduyla aşılması mümkün olmayabilir.

## GitHub'a yerleştirme
Bu ZIP'in içindeki dosya ve klasörleri `eduuuk/iffalcon-kumanda` deposunun ana dizinine yükleyin. `.github` klasörünü de dahil edin.

## APK alma
Dosyaları yükledikten sonra GitHub deposunda **Actions** sekmesini açın. `APK oluştur` iş akışını seçip **Run workflow** düğmesine basın. İşlem bitince çalışmanın altındaki **Artifacts** bölümünden `iffalkon-kumanda-apk` dosyasını indirin. ZIP içindeki `app-debug.apk` dosyasını telefona kurun.

## İlk kullanım
1. Telefonda Bluetooth'u açın.
2. Uygulamayı açıp Bluetooth iznini verin.
3. TV'de Ayarlar > Kumandalar ve Aksesuarlar bölümünden yeni Bluetooth cihazı aratın.
4. Telefon görünürse eşleştirin.
5. Önce yön tuşları ve OK ile deneyin.

Bağlantı olmazsa uygulama ekranındaki durumu ve TV'de görünen cihaz adını paylaşın.
