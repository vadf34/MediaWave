# MediaWave

<div align="center">

**Современный загрузчик и плеер медиа для Android**

Скачивайте видео и аудио с YouTube, TikTok, Instagram и более 1800 других сайтов

![Android](https://img.shields.io/badge/Android-10%2B-brightgreen?logo=android)
![Version](https://img.shields.io/badge/Version-1.1.0-blue)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-purple?logo=kotlin)
[![Download APK](https://img.shields.io/badge/Download-APK-green?style=flat&logo=android)](https://github.com/vadf34/MediaWave/releases/latest)

**🌍 [English](README.md) · [Українська](README.uk.md) · Русский**

</div>

---

## 📱 Скриншоты

<div align="center">

| Главная | История | Разбор профиля | Выбор платформы | Настройки |
|:-------:|:-------:|:--------------:|:---------------:|:---------:|
| <img src="docs/screenshots/screen_home.png?v=2" width="140"/> | <img src="docs/screenshots/screen_history.png?v=2" width="140"/> | <img src="docs/screenshots/screen_parser.png?v=2" width="140"/> | <img src="docs/screenshots/screen_parser_select.png?v=2" width="140"/> | <img src="docs/screenshots/screen_settings.png?v=2" width="140"/> |

</div>

---

## ✨ Возможности

### ▶️ Встроенный плеер
Открывайте любой скачанный файл прямо из **Истории** и смотрите или слушайте, не покидая приложение. Плеер поддерживает:

- очередь из всех завершённых локально скачанных файлов;
- переход к предыдущему/следующему треку;
- seek-бар, перемотку на ±10 секунд и скорость воспроизведения (0.5×–2×);
- плейлист с миниатюрами;
- только локальные файлы — без воспроизведения по прямой ссылке и стриминга.

Внешние плееры по-прежнему доступны в меню элемента через **Открыть в другом приложении**.

### 🔗 Загрузка по ссылке
Скопируйте ссылку на любое видео или пост и вставьте её в приложение, либо включите **Автовставку**, чтобы поле заполнялось из буфера обмена при запуске. Движок загрузок — yt-dlp, который можно обновить в Настройках.

### 👤 Разбор профиля
Введите имя пользователя или URL аккаунта, чтобы просмотреть видео и фото из профиля. Поддерживаемые платформы: Instagram, TikTok, YouTube, Twitter/X, Facebook, VKontakte, Reddit, Pinterest, Twitch и Rumble. Выберите нужные файлы и скачайте их вместе.

### 📋 История загрузок
Каждая загрузка сохраняется со статусом, миниатюрой, автором, временем и размером файла. Фильтруйте библиотеку по **Все / Видео / Аудио**, воспроизводите завершённые файлы во встроенном плеере, копируйте ссылку-источник, делитесь файлом или удаляйте его.

### 🎬 Ручной выбор формата и качества
Перед загрузкой MediaWave может получить реальные форматы через yt-dlp и позволить выбрать именно то, что нужно:

- **Быстрые пресеты** — HD, Standard, Только аудио (MP3);
- **Ручные форматы** — конкретный видео/аудио формат (разрешение, контейнер, fps, кодек, примерный размер);
- **Субтитры** — загрузка доступных/авто субтитров и опциональное встраивание в видео.

### 🍪 Профили cookie
Импортируйте cookie из браузера, чтобы скачивать приватный или требующий авторизации контент. Поддерживается несколько профилей, и для соответствующих загрузок используются только включённые.

### ⚡ Фоновые загрузки
Загрузки продолжаются в Foreground Service, когда приложение свёрнуто. Постоянное уведомление показывает прогресс и скорость, а завершённые или неудачные загрузки получают отдельное уведомление. Ссылки, отправленные в MediaWave, могут начать загрузку даже когда приложение не было открыто.

### 🎨 Тема и дизайн
Тёмный по умолчанию интерфейс Material 3 с более глубокими поверхностями, акцентным градиентом, плавающей навигацией, обновлёнными карточками и плавными переходами. Светлая тема также поддерживается.

### 🌍 Языки
Интерфейс можно переключать между **украинским, русским, английским, немецким, испанским, французским, португальским и китайским**. Украинский, русский и английский переведены полностью; для новых строк остальные локали используют английский.

---

## 📂 Расположение файлов

| Тип | Публичная папка | Запасная папка без доступа ко всем файлам |
|-----|------------------|-----------------------------------|
| 🎬 Видео | `Movies/MediaWave` | `Android/data/com.mediawave.downloader/files/Movies/MediaWave` |
| 🎵 Аудио | `Music/MediaWave` | `Android/data/com.mediawave.downloader/files/Music/MediaWave` |
| 👤 Загрузки из профиля | `Movies/MediaWave/<Platform>_<username>` или `Music/MediaWave/<Platform>_<username>` | собственные папки приложения `Movies` / `Music` |

Debug-сборка использует пакет `com.mediawave.downloader.debug`, поэтому её запасной путь содержит `.debug`.

---

## 🛠️ Технологии

| Компонент | Технология |
|-----------|-----------|
| Язык | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Архитектура | MVVM + Repository |
| DI | Hilt |
| База данных | Room |
| Движок загрузок | youtubedl-android (yt-dlp, FFmpeg, Aria2c) |
| Воспроизведение медиа | AndroidX Media3 / ExoPlayer |
| Навигация | Navigation Compose |
| Настройки | DataStore Preferences |
| Загрузка изображений | Coil |
| Сериализация | Kotlinx Serialization |

---

## 📋 Требования

- Android **10+** (API 29)
- Подключение к интернету
- ~50 МБ свободного места для бинарника yt-dlp (скачивается автоматически при первом запуске)
- JDK 17 и Android SDK 34 для сборки из исходного кода

---

## 🚀 Инструкции по сборке

1. Клонируйте репозиторий.
2. Откройте проект в **Android Studio Hedgehog** или новее.
3. Синхронизируйте Gradle.
4. Запустите на физическом устройстве или эмуляторе (API 29+).

Из командной строки:

```bash
git clone https://github.com/vadf34/MediaWave.git
cd MediaWave
./gradlew assembleDebug
```

Debug APK записывается в `app/build/outputs/apk/debug/`.

---

## 📁 Структура проекта

```
app/src/main/java/com/mediawave/downloader/
├── MainActivity.kt                  — точка входа и навигация
├── MediaWaveApp.kt                  — класс Application (Hilt)
├── data/
│   ├── db/                          — база данных Room и DAO
│   ├── model/                       — модели данных
│   └── repository/                  — репозитории и DataStore
├── di/                              — модули Hilt
├── download/
│   ├── DownloadManager.kt           — очередь загрузок и интеграция yt-dlp
│   └── DownloadService.kt           — foreground-сервис и уведомления
├── ui/
│   ├── screens/
│   │   ├── home/                    — экран ввода URL и загрузки
│   │   ├── history/                 — библиотека, фильтры и точка входа в воспроизведение
│   │   ├── player/                  — встроенный плеер Media3 и очередь
│   │   ├── profile/                 — разбор профиля
│   │   ├── settings/                — настройки приложения и резервные копии
│   │   └── cookies/                 — управление cookie
│   └── theme/                       — тема Material 3, цвета и градиенты
└── util/
    ├── BackupManager.kt             — резервное копирование и восстановление настроек/истории
    └── LocaleHelper.kt              — переключение локали/языка
```

---

## ☕ Поддержать проект

Если вам нравится MediaWave и вы хотите поддержать его разработку, можете сделать это здесь:

[![Donate](https://img.shields.io/badge/Donate-Donatello-5865F2?style=for-the-badge&logo=ko-fi&logoColor=white)](https://donatello.to/nexid)

[![Support me on Ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/nexid)

![USDT](https://img.shields.io/badge/USDT%20(TRC20)-26A17B?style=for-the-badge&logo=tether&logoColor=white) `TQfyjiAByrvJDke6dGgvzC8NN8TKifkCMY`

Любая поддержка мотивирует быстрее исправлять ошибки! ✨
