# MediaWave

<div align="center">

**Сучасний завантажувач і плеєр медіа для Android**

Завантажуйте відео та аудіо з YouTube, TikTok, Instagram і понад 1800 інших сайтів

![Android](https://img.shields.io/badge/Android-10%2B-brightgreen?logo=android)
![Version](https://img.shields.io/badge/Version-1.1.0-blue)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-purple?logo=kotlin)
[![Download APK](https://img.shields.io/badge/Download-APK-green?style=flat&logo=android)](https://github.com/vadf34/MediaWave/releases/latest)

**🌍 [English](README.md) · Українська · [Русский](README.ru.md)**

</div>

---

## 📱 Скриншоти

<div align="center">

| Головна | Історія | Розбір профілю | Вибір платформи | Налаштування |
|:-------:|:-------:|:--------------:|:---------------:|:---------:|
| <img src="docs/screenshots/screen_home.png?v=2" width="140"/> | <img src="docs/screenshots/screen_history.png?v=2" width="140"/> | <img src="docs/screenshots/screen_parser.png?v=2" width="140"/> | <img src="docs/screenshots/screen_parser_select.png?v=2" width="140"/> | <img src="docs/screenshots/screen_settings.png?v=2" width="140"/> |

</div>

---

## ✨ Можливості

### ▶️ Вбудований плеєр
Відкривайте будь-який завантажений файл прямо з **Історії** й дивіться або слухайте, не виходячи із застосунку. Плеєр підтримує:

- чергу з усіх завершених локально завантажених файлів;
- перехід до попереднього/наступного треку;
- seek-бар, перемотування на ±10 секунд і швидкість відтворення (0.5×–2×);
- плейлист із мініатюрами;
- лише локальні файли — без відтворення за прямим URL чи стрімінгу.

Зовнішні плеєри й далі доступні в меню елемента через **Відкрити в іншому застосунку**.

### 🔗 Завантаження за посиланням
Скопіюйте посилання на будь-яке відео чи пост і вставте його в застосунок, або увімкніть **Автовставку**, щоб поле заповнювалося з буфера обміну під час запуску. Рушій завантажень — yt-dlp, який можна оновити в Налаштуваннях.

### 👤 Розбір профілю
Введіть ім'я користувача або URL акаунта, щоб переглянути відео та фото з профілю. Підтримувані платформи: Instagram, TikTok, YouTube, Twitter/X, Facebook, VKontakte, Reddit, Pinterest, Twitch і Rumble. Виберіть потрібні файли та завантажте їх разом.

### 📋 Історія завантажень
Кожне завантаження зберігається зі статусом, мініатюрою, автором, часом і розміром файлу. Фільтруйте бібліотеку за **Усі / Відео / Аудіо**, відтворюйте завершені файли у вбудованому плеєрі, копіюйте посилання-джерело, діліться файлом або видаляйте його.

### 🎬 Ручний вибір формату та якості
Перед завантаженням MediaWave може отримати реальні формати через yt-dlp і дозволити обрати саме те, що потрібно:

- **Швидкі пресети** — HD, Standard, Лише аудіо (MP3);
- **Ручні формати** — конкретний відео/аудіо формат (роздільність, контейнер, fps, кодек, приблизний розмір);
- **Субтитри** — завантаження доступних/авто субтитрів та опційне вбудовування у відео.

### 🍪 Профілі cookie
Імпортуйте cookie з браузера, щоб завантажувати приватний або авторизований контент. Підтримується кілька профілів, і для відповідних завантажень використовуються лише увімкнені.

### ⚡ Фонові завантаження
Завантаження продовжуються у Foreground Service, коли застосунок згорнуто. Постійне сповіщення показує прогрес і швидкість, а завершені чи невдалі завантаження отримують окреме сповіщення. Посилання, надіслані в MediaWave, можуть почати завантаження навіть коли застосунок не був відкритий.

### 🎨 Тема й дизайн
Темний за замовчуванням інтерфейс Material 3 із глибшими поверхнями, акцентним градієнтом, плаваючою навігацією, оновленими картками та плавними переходами. Світла тема також підтримується.

### 🌍 Мови
Інтерфейс можна перемикати між **українською, російською, англійською, німецькою, іспанською, французькою, португальською та китайською**. Українська, російська та англійська перекладені повністю; для новіших рядків інші локалі використовують англійську.

---

## 📂 Розташування файлів

| Тип | Публічна тека | Запасна тека без доступу до всіх файлів |
|-----|------------------|-----------------------------------|
| 🎬 Відео | `Movies/MediaWave` | `Android/data/com.mediawave.downloader/files/Movies/MediaWave` |
| 🎵 Аудіо | `Music/MediaWave` | `Android/data/com.mediawave.downloader/files/Music/MediaWave` |
| 👤 Завантаження з профілю | `Movies/MediaWave/<Platform>_<username>` або `Music/MediaWave/<Platform>_<username>` | власні теки застосунку `Movies` / `Music` |

Debug-збірка використовує пакет `com.mediawave.downloader.debug`, тому її запасний шлях містить `.debug`.

---

## 🛠️ Технології

| Компонент | Технологія |
|-----------|-----------|
| Мова | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Архітектура | MVVM + Repository |
| DI | Hilt |
| База даних | Room |
| Рушій завантажень | youtubedl-android (yt-dlp, FFmpeg, Aria2c) |
| Відтворення медіа | AndroidX Media3 / ExoPlayer |
| Навігація | Navigation Compose |
| Налаштування | DataStore Preferences |
| Завантаження зображень | Coil |
| Серіалізація | Kotlinx Serialization |

---

## 📋 Вимоги

- Android **10+** (API 29)
- Підключення до інтернету
- ~50 МБ вільного місця для бінарника yt-dlp (завантажується автоматично під час першого запуску)
- JDK 17 та Android SDK 34 для збірки з вихідного коду

---

## 🚀 Інструкції зі збірки

1. Клонуйте репозиторій.
2. Відкрийте проєкт в **Android Studio Hedgehog** або новішій.
3. Синхронізуйте Gradle.
4. Запустіть на фізичному пристрої або емуляторі (API 29+).

З командного рядка:

```bash
git clone https://github.com/vadf34/MediaWave.git
cd MediaWave
./gradlew assembleDebug
```

Debug APK записується в `app/build/outputs/apk/debug/`.

---

## 📁 Структура проєкту

```
app/src/main/java/com/mediawave/downloader/
├── MainActivity.kt                  — точка входу та навігація
├── MediaWaveApp.kt                  — клас Application (Hilt)
├── data/
│   ├── db/                          — база даних Room і DAO
│   ├── model/                       — моделі даних
│   └── repository/                  — репозиторії та DataStore
├── di/                              — модулі Hilt
├── download/
│   ├── DownloadManager.kt           — черга завантажень та інтеграція yt-dlp
│   └── DownloadService.kt           — foreground-сервіс і сповіщення
├── ui/
│   ├── screens/
│   │   ├── home/                    — екран введення URL і завантаження
│   │   ├── history/                 — бібліотека, фільтри та точка входу у відтворення
│   │   ├── player/                  — вбудований плеєр Media3 і черга
│   │   ├── profile/                 — розбір профілю
│   │   ├── settings/                — налаштування застосунку та резервні копії
│   │   └── cookies/                 — керування cookie
│   └── theme/                       — тема Material 3, кольори та градієнти
└── util/
    ├── BackupManager.kt             — резервне копіювання та відновлення налаштувань/історії
    └── LocaleHelper.kt              — перемикання локалі/мови
```

---

## ☕ Підтримати проєкт

Якщо вам подобається MediaWave і ви хочете підтримати його розробку, можете зробити це тут:

[![Donate](https://img.shields.io/badge/Donate-Donatello-5865F2?style=for-the-badge&logo=ko-fi&logoColor=white)](https://donatello.to/nexid)

[![Support me on Ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/nexid)

![USDT](https://img.shields.io/badge/USDT%20(TRC20)-26A17B?style=for-the-badge&logo=tether&logoColor=white) `TQfyjiAByrvJDke6dGgvzC8NN8TKifkCMY`

Будь-яка підтримка мотивує швидше виправляти помилки! ✨
