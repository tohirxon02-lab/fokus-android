# FOKUS — kunlik nazorat (Android)

Checklist, fokus rejimi (Pomodoro) va **avtomatik telefon monitoringi**:
ekran vaqti, eng ko'p ishlatilgan ilovalar va blokdan ochish (unlock) soni
`UsageStatsManager` orqali to'g'ridan-to'g'ri tizimdan o'qiladi.

## APK ni olish (kompyutersiz)

1. GitHub'da yangi **repository** oching (Public bo'lsa ham bo'ladi).
2. `fokus-android-src.zip` faylini repoga yuklang (Add file -> Upload files).
3. `.github/workflows/build.yml` faylini yarating va shu repodagi nusxasini joylang.
4. **Actions** bo'limiga kiring -> "Build FOKUS APK" -> ishga tushadi (~3-5 daqiqa).
5. Tugagach, sahifa pastidagi **Artifacts -> FOKUS-apk** ni yuklab oling.
6. Zipni oching, `app-debug.apk` ni telefonda o'rnating
   (Sozlamalar -> "Noma'lum manbalardan o'rnatish" ga ruxsat bering).

## Birinchi ishga tushirish

Ilovani oching -> **Monitoring** -> *Ruxsat berish (Usage access)* ->
ro'yxatdan **FOKUS** ni toping va yoqing -> orqaga qayting.
Shundan keyin statistika o'zi to'ladi (oxirgi 14 kun ham).

## Nima o'qiydi

- ilovalarning old planda turgan vaqti (ekran vaqti shundan hisoblanadi)
- ilova nomlari va har biriga ketgan daqiqalar
- KEYGUARD_HIDDEN hodisalari = blokdan ochish soni

Ichki kontent, xabarlar yoki shaxsiy ma'lumot o'qilmaydi.
Hech narsa internetga yuborilmaydi — hammasi telefonda qoladi.
