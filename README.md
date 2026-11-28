# OurDS

Sade, hızlı araç arayüzü. **Verimli** düzen: tam ekran Google Maps / Waze, üstte saat · hız · menzil · sıcaklık barı,
ince müzik barı (Spotify, YT Music, telefon/Bluetooth), beş tuşlu dock. OBD (ELM327) yalnızca okunur.

- Her `main` gönderiminde GitHub Actions `OurDS.apk` derler ve `v<sürüm>` olarak yayınlar; cihaz Ayarlar → Güncelleme ile alır.
- Uzaktan destek (varsayılan kapalı): `http://<ip>:8088/k?pin=PIN&c=durum`
