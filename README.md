# SwipeGallery

Быстрый разбор галереи свайпами. Нативные приложения для iOS и Android в одном репозитории.

Пользователь видит фото и видео по одному, от новых к старым:

- свайп влево — отметить на удаление;
- свайп вправо — оставить (запоминается навсегда, снимок больше не показывается);
- касание фото — вернуть последнее решение.

Ничего не удаляется сразу. Отмеченное копится; круглая кнопка с галочкой открывает шторку проверки: удалить всё, оставить всё или выбрать выборочно. Удаление всегда подтверждает сама система. После удаления — экран «Готово» с освобождённым местом.

Без аналитики, рекламы и подписок. Все данные хранятся только на устройстве.

## Структура

| Папка | Что внутри |
|---|---|
| `ios/` | Swift, SwiftUI, Photos framework, iOS 16+. Проект генерируется XcodeGen из `project.yml` |
| `android/` | Kotlin, Jetpack Compose, MediaStore, Room, Media3, minSdk 26 |
| `design/` | Спецификация дизайна (`DESIGN.md`), токены, тексты, исходники макетов, макеты новых экранов, шрифты |
| `docs/` | Решения и отличия от макета |

Общего кода у платформ нет: общие только дизайн-токены (`design/tokens/design-tokens.json` → генерируются `SGTokens.swift` и `SGTokens.kt`) и ключи строк.

## Архитектура

MVVM на обеих платформах: **View → ViewModel → Domain ← Data**.

- View (SwiftUI / Compose) только рисует состояние и передаёт действия во ViewModel.
- ViewModel держит неизменяемое состояние экрана.
- Domain — модели и логика решений (`DecisionEngine`), интерфейсы источников данных.
- Data — Photos / MediaStore, SQLite / Room, платформенное удаление.
- Зависимости собираются вручную в `AppContainer`.

## Сборка

### iOS

Нужны Xcode 16+ и [XcodeGen](https://github.com/yonaskolb/XcodeGen) (`brew install xcodegen`).

```bash
cd ios && xcodegen generate && open SwipeGallery.xcodeproj
```

Тесты (юнит и UI; UI-тесты работают на демо-галерее, см. ниже):

```bash
cd ios && xcodebuild -scheme SwipeGallery -destination 'platform=iOS Simulator,name=iPhone 18 Pro' test
```

Скриншоты всех экранов (светлая/тёмная, ru/en, крупный шрифт) и замер на 50 000 файлов запускаются по требованию:

```bash
cd ios && TEST_RUNNER_SG_SCREENSHOTS=1 xcodebuild -scheme SwipeGallery -destination 'platform=iOS Simulator,name=iPhone 18 Pro' -only-testing:SwipeGalleryUITests/ScreenshotTests -resultBundlePath build/shots.xcresult test
```

```bash
cd ios && TEST_RUNNER_SG_PERF=1 xcodebuild -scheme SwipeGallery -destination 'platform=iOS Simulator,name=iPhone 18 Pro' -only-testing:SwipeGalleryUITests/LargeLibraryPerformanceTests test
```

### Android

Нужны JDK 17+ и Android SDK (путь в `android/local.properties` или `ANDROID_HOME`).

```bash
cd android && ./gradlew assembleDebug
```

Тесты (юнит; UI-тесты — на запущенном эмуляторе или устройстве):

```bash
cd android && ./gradlew testDebugUnitTest
```

```bash
cd android && ./gradlew connectedDebugAndroidTest
```

### Демо-галерея (только debug-сборки)

Сгенерированные карточки вместо настоящих фото — для UI-тестов, скриншотов и проверки на больших объёмах. Настоящая галерея при этом не читается и не меняется.

- iOS: аргументы запуска `-demo`, `-demoCount N`, `-demoPending N`, `-demoAccess full|limited|denied|notDetermined`, `-demoHint`, `-demoAlbums`, `-demoAppearance light|dark` (`ios/SwipeGallery/App/Demo/`).
- Android: те же параметры как extras интента (`android/app/src/debug/java/app/swipegallery/app/demo/`):

```bash
adb shell am start -n com.swipe.gallery.app/app.swipegallery.app.MainActivity --ez demo true --ei demoCount 50000
```

### Токены, строки, иконки

Источник правды — `design/tokens/`, `design/strings/`, `design/icons/`, `design/fonts/`. После правки перегенерируйте платформенный код (сгенерированные файлы руками не правим):

```bash
python3 design/tools/generate.py
```

Иконка приложения не генерируется: исходники в `design/icon/`, готовые файлы — `ios/SwipeGallery/Resources/AppIcon.xcassets` и `android/app/src/main/res/mipmap-*`.

## Релиз

Bundle ID iOS — `com.swipe-gallery.app`, applicationId Android — `com.swipe.gallery.app`. Подпись, сборка для сторов, ответы на анкеты App Store Connect и Play Console, тексты для сторов — в [docs/RELEASE.md](docs/RELEASE.md). Политика конфиденциальности, условия использования и поддержка — на [dulatheo.github.io/swipegallery](https://dulatheo.github.io/swipegallery/support) (репозиторий [Dulatheo.github.io](https://github.com/Dulatheo/Dulatheo.github.io), папка `swipegallery/`).

## Продуктовые решения

- **Звук видео.** Видео играет без звука и не прерывает музыку других приложений. Если включить звук, следующие видео в этой сессии тоже играют со звуком; после перезапуска приложения снова без звука. Перечёркнутый динамик — звук выключен. Играет только верхняя карточка; под меню, шторкой и «Готово» видео на паузе.
- **Подсказка.** При первом запуске верхняя карточка два раза показывает свайп вправо и влево; первое касание экрана её останавливает. При «Уменьшить движение» (iOS) или выключенных анимациях (Android) подсказки нет.
- **Удаление на iOS.** `PHPhotoLibrary.performChanges` + `PHAssetChangeRequest.deleteAssets`. Удалённое 30 дней лежит в «Недавно удалённых».
- **Удаление на Android.** API 30+: `MediaStore.createTrashRequest` (корзина на 30 дней). API 29: `RecoverableSecurityException` (удаление насовсем). API 26–28: `ContentResolver.delete`.
- **Альбомы** берутся из галереи пользователя: «Все фото» и реальные альбомы (iOS) или папки (Android). Решения общие для всех альбомов: оставленное в одном альбоме не появится в другом.
- **Избранное** (сердечко) есть только на iOS.
- **Языки:** русский и английский.
- Счётчик «N подряд» из макета не используется.

## Лицензия

Проприетарная, все права защищены. См. [LICENSE](LICENSE). Шрифты — SIL OFL 1.1.
