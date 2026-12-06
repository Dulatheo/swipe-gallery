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

Тесты:

```bash
cd ios && xcodebuild -scheme SwipeGallery -destination 'platform=iOS Simulator,name=iPhone 18 Pro' test
```

### Android

Нужны JDK 17+ и Android SDK (путь в `android/local.properties` или `ANDROID_HOME`).

```bash
cd android && ./gradlew assembleDebug
```

Тесты:

```bash
cd android && ./gradlew testDebugUnitTest
```

### Токены, строки, иконки

Источник правды — `design/tokens/`, `design/strings/`, `design/icons/`, `design/fonts/`. После правки перегенерируйте платформенный код (сгенерированные файлы руками не правим):

```bash
python3 design/tools/generate.py
```

## Продуктовые решения

- **Звук видео.** Видео играет без звука. Если включить звук, следующие видео в этой сессии тоже играют со звуком. Перечёркнутый динамик — звук выключен.
- **Удаление на iOS.** `PHPhotoLibrary.performChanges` + `PHAssetChangeRequest.deleteAssets`. Удалённое 30 дней лежит в «Недавно удалённых».
- **Удаление на Android.** API 30+: `MediaStore.createTrashRequest` (корзина на 30 дней). API 29: `RecoverableSecurityException` (удаление насовсем). API 26–28: `ContentResolver.delete`.
- **Альбомы** берутся из галереи пользователя: «Все фото» и реальные альбомы (iOS) или папки (Android).
- **Избранное** (сердечко) есть только на iOS.
- **Языки:** русский и английский.
- Счётчик «N подряд» из макета не используется.

## Лицензия

Проприетарная, все права защищены. См. [LICENSE](LICENSE). Шрифты — SIL OFL 1.1.
