# Выпуск в App Store и Google Play

| | iOS | Android |
|---|---|---|
| Название в сторе | Swipe & Clean Photos | то же |
| Название под иконкой | Swipe & Clean (`CFBundleDisplayName` в `ios/project.yml` и `InfoPlist.xcstrings`) | Swipe & Clean (`app_name` в `res/values/themes.xml`) |
| Идентификатор | `com.swipe-gallery.app` | `com.swipe.gallery.app` |
| Версия | `MARKETING_VERSION` 1.0.0, `CURRENT_PROJECT_VERSION` 1 (`ios/project.yml`) | `versionName` 1.0.0, `versionCode` 1 (`android/app/build.gradle.kts`) |
| Минимальная ОС | iOS 16 | Android 8.0 (API 26) |
| SDK сборки | Xcode 26+ (требование App Store с 28.04.2026) | compile/target SDK 36 (требование Google Play с 31.08.2026) |
| Иконка | `ios/SwipeGallery/Resources/AppIcon.xcassets` (светлая, тёмная, тонированная) | `res/mipmap-*` (adaptive + monochrome), для Play — `design/icon/play-store-icon-512.png` |
| Privacy Policy URL | https://dulatheo.github.io/swipegallery/privacy | то же |
| Terms of Use (EULA) | https://dulatheo.github.io/swipegallery/terms | то же |
| Support URL | https://dulatheo.github.io/swipegallery/support | то же (Website / email: d.yessilbayev@gmail.com) |

Пакет Kotlin-кода и `namespace` остались `app.swipegallery`: на Android они не связаны с `applicationId`.

Перед каждой новой загрузкой в стор увеличивайте номер сборки (`CURRENT_PROJECT_VERSION` / `versionCode`).

## Что сделать до первой отправки

1. Страницы политики, условий и поддержки лежат в репозитории [Dulatheo.github.io](https://github.com/Dulatheo/Dulatheo.github.io), папка `swipegallery/`. Политика открывается и из приложения (онбординг, меню альбомов); если адрес поменяется, обновите `PrivacyPolicyLink` на обеих платформах.
2. iOS: в Xcode выбрать команду (Signing & Capabilities → Team) или задать `DEVELOPMENT_TEAM` в `ios/project.yml`; в App Store Connect создать приложение с Bundle ID `com.swipe-gallery.app`.
3. Android: создать ключ загрузки и `android/keystore.properties` (ниже); в Play Console создать приложение, включить Play App Signing.

## iOS: сборка и загрузка

```bash
cd ios && xcodegen generate && open SwipeGallery.xcodeproj
```

Product → Archive → Distribute App → App Store Connect. Или из терминала (с выбранной командой):

```bash
cd ios && xcodebuild -scheme SwipeGallery -configuration Release -destination 'generic/platform=iOS' -archivePath build/SwipeGallery.xcarchive archive
```

### Ответы в App Store Connect

- **App Privacy:** «Data Not Collected» (приложение ничего не собирает и не отправляет). Privacy manifest лежит в `ios/SwipeGallery/Resources/PrivacyInfo.xcprivacy` (только UserDefaults, причина CA92.1).
- **Export Compliance:** шифрование не используется — уже задано `ITSAppUsesNonExemptEncryption = NO`, вопрос при загрузке не появится.
- **Age Rating:** на все вопросы «None/No» → 4+.
- **Category:** Photo & Video (основная), Utilities (дополнительная).
- **Content Rights:** приложение не показывает чужой контент — только фото пользователя.
- **Устройства:** только iPhone (на iPad запускается в режиме совместимости).
- **Скриншоты:** обязателен набор 6.9" (1320 × 2868 или 1290 × 2796). Можно снять с симулятора iPhone 17 Pro Max на демо-галерее: `TEST_RUNNER_SG_SCREENSHOTS=1` (см. README).
- **App Review Information → Notes** (текст ниже). Демо-аккаунт не нужен.

```
Swipe & Clean Photos has no accounts and no network features. To review:
1. Allow access to photos (Full Access or Limited both work).
2. Swipe right to keep, left to mark for deletion; tap the card to undo.
3. Tap the round check button to open the "To delete" sheet, then "Delete all".
   iOS shows its own confirmation; deleted items go to Recently Deleted.
Nothing is deleted without that system confirmation.
```

## Android: подпись, сборка и загрузка

Ключ загрузки создаёте вы (пароли никому не передавайте, файл — не в git, он уже в `.gitignore`):

```bash
keytool -genkeypair -v -keystore ~/keys/swipegallery-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

`android/keystore.properties`:

```properties
storeFile=/Users/<you>/keys/swipegallery-upload.jks
storePassword=…
keyAlias=upload
keyPassword=…
```

Вместо файла можно задать переменные окружения `SG_UPLOAD_STORE_FILE`, `SG_UPLOAD_STORE_PASSWORD`, `SG_UPLOAD_KEY_ALIAS`, `SG_UPLOAD_KEY_PASSWORD` (например, в CI). Без них релиз собирается неподписанным.

```bash
cd android && ./gradlew bundleRelease
```

Файл для Play: `android/app/build/outputs/bundle/release/app-release.aab`. Ключ и файл паролей храните в надёжном месте: потеряв ключ загрузки, придётся просить Google его сбросить.

Проверено для 1.0.0: R8 (minify + shrink) не ломает приложение, нативная библиотека (`libandroidx.graphics.path.so` из Compose) выровнена под 16 КБ, демо-код в релиз не попадает, разрешения `INTERNET` нет.

### Ответы в Play Console

- **Политика в отношении разрешений на доступ к фото и видео** (декларация для `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO`). Основная функция — управление галереей, Photo Picker не подходит:

  ```
  Swipe & Clean Photos is a gallery cleaner. Its core and only function is to go through the
  user's whole photo and video library one item at a time, newest first, so the user
  can decide what to keep and what to delete, and to show the user's albums (folders)
  with item counts. This needs persistent read access to all photos and videos: the
  Android Photo Picker only returns items the user has already chosen, so it cannot
  present the library for review. Deletion goes through MediaStore.createTrashRequest,
  so the system asks the user to confirm. No media or data leaves the device; the app
  has no INTERNET permission. Partial access (READ_MEDIA_VISUAL_USER_SELECTED) is
  supported: the app then sorts only the items the user selected.
  ```

  Видео для декларации: запись экрана 20–30 с — запрос доступа, свайпы, шторка «К удалению», системное подтверждение удаления.
- **Data safety:** «Не собирает и не передаёт данные» (No data collected, no data shared). Шифрование при передаче — не применимо. Удаление данных — данные удаляются вместе с приложением.
- **Реклама:** нет. **Доступ к приложению:** без ограничений (без входа).
- **Content rating (IARC):** категория «Utility/Productivity», на все вопросы «Нет».
- **Целевая аудитория:** 18+ (или 13+); не для детей.
- **Category:** Photography.
- **Ресурсы:** иконка 512 × 512 (`design/icon/play-store-icon-512.png`), feature graphic 1024 × 500 (нужно сделать), минимум 2 скриншота телефона.
- **Тестирование:** для нового личного аккаунта разработчика Play требует закрытое тестирование (12+ тестировщиков, 14 дней) перед выходом в продакшен.

## Тексты для сторов

### App Store

Слова из названия и подзаголовка в Keywords не повторяем: Apple и так учитывает их в поиске.

| Поле (лимит) | English | Русский |
|---|---|---|
| Name (30) | Swipe & Clean Photos | Swipe & Clean Photos |
| Subtitle (30) | Free up storage in minutes | Освободите память за минуты |
| Keywords (100) | cleaner,cleanup,delete,gallery,camera roll,free space,sort,declutter,album,video,tidy | очистка,удалить,галерея,место,свайп,разбор,фотопленка,чистка,хранилище,снимки,видео |
| Promotional text (170) | Free up space in minutes: swipe right to keep, left to delete. Nothing is deleted until you confirm. | Освободите место за пару минут: вправо — оставить, влево — удалить. Ничего не удаляется без вашего подтверждения. |

**Description (EN)**

```
Swipe & Clean Photos turns cleaning up your photo library into a quick game of swipes.

• Swipe right to keep, swipe left to mark for deletion. Tap the card to undo.
• Nothing is deleted right away. Review everything you marked, keep what you changed your mind about, then delete the rest in one go.
• See how much space your deleted photos and videos take up — for this session and all time. Deleted items stay in Recently Deleted for 30 days; empty it to get the space back right away.
• Sort your whole library or one album at a time.
• Videos play right in the card, muted by default.
• Dark mode, large text and VoiceOver support.

Private by design: no accounts, no ads, no tracking. Your photos never leave your phone.
```

**Описание (RU)**

```
Swipe & Clean Photos превращает уборку в галерее в быструю игру свайпами.

• Вправо — оставить, влево — отметить к удалению. Касание карточки — вернуть.
• Ничего не удаляется сразу. Проверьте отмеченное, верните то, что передумали удалять, и удалите остальное разом.
• Видно, сколько места занимали удалённые фото и видео — за сеанс и за всё время. Удалённое 30 дней лежит в «Недавно удалённых»; очистите альбом, чтобы место освободилось сразу.
• Разбирайте всю галерею или один альбом.
• Видео играют прямо в карточке, по умолчанию без звука.
• Тёмная тема, крупный шрифт и VoiceOver.

Без аккаунтов, рекламы и слежки. Фото не покидают телефон.
```

### Google Play

| Поле (лимит) | English | Русский |
|---|---|---|
| App name (30) | Swipe & Clean Photos | Swipe & Clean Photos |
| Short description (80) | Swipe right to keep, left to delete. Free up space in minutes. | Вправо — оставить, влево — удалить. Освободите место за пару минут. |

Полное описание — как для App Store, с заменами: «VoiceOver» → «TalkBack»; «Sort your whole library or one album at a time» → «Sort your whole gallery or one folder at a time» / «Разбирайте всю галерею или одну папку». Строку про «Недавно удалённые» замените на: «On Android 11 and later, deleted items stay in the gallery trash for 30 days» / «На Android 11 и новее удалённое 30 дней лежит в корзине галереи».
