# Прогулки — документация проекта

> Обновлено: 18.12.2026
>
> Платформа: нативный Android, Kotlin + Jetpack Compose
>
> Аудитория: разработчик, знакомый с основами Kotlin, но впервые открывающий этот проект
>
> Цель документа: объяснить устройство приложения, показать, как его запускать и проверять, и указать безопасные места для изменений.

## Содержание

1. [Что делает приложение](#1-что-делает-приложение)
2. [Технологии и требования](#2-технологии-и-требования)
3. [Быстрый запуск](#3-быстрый-запуск)
4. [Архитектура и поток данных](#4-архитектура-и-поток-данных)
5. [Карта файлов](#5-карта-файлов)
6. [Слой базы данных](#6-слой-базы-данных)
7. [Слой геолокации](#7-слой-геолокации)
8. [ViewModel и состояния](#8-viewmodel-и-состояния)
9. [UI-слой](#9-ui-слой)
10. [Основные сценарии по шагам](#10-основные-сценарии-по-шагам)
11. [Тестирование](#11-тестирование)
12. [Где и что изменять](#12-где-и-что-изменять)
13. [Как добавлять новые возможности](#13-как-добавлять-новые-возможности)
14. [Типичные ошибки и решения](#14-типичные-ошибки-и-решения)
15. [Ограничения и направления развития](#15-ограничения-и-направления-развития)
16. [Шпаргалка](#16-шпаргалка)

---

## 1. Что делает приложение

«Прогулки» позволяет вести список пеших маршрутов и вручную сохранять текущие координаты устройства.

Пользователь может:

- создать прогулку с названием;
- открыть ранее созданную прогулку;
- отметить точку текущего местоположения;
- увидеть координаты и время каждой точки;
- увидеть расстояние от предыдущей точки;
- увидеть суммарную длину маршрута;
- удалить прогулку вместе со всеми её точками;
- завершить работу с открытой прогулкой и вернуться к списку.

### Важные особенности

- Точки добавляются **только по нажатию кнопки**. Непрерывной фоновой записи маршрута нет.
- «Завершить» возвращает пользователя к списку и отменяет активное определение координат. В базе нет поля `endedAt` или признака завершённости.
- Координаты сохраняются в локальной Room БД. Приложение само не отправляет их на сервер; сетевой API карт или геолокации не используется. В Manifest при этом оставлено неиспользуемое текущим кодом разрешение `INTERNET`, а системные правила backup могут допускать резервное копирование данных Android.
- Для расстояний применяется платформенный `Location.distanceBetween(...)`, а не Google Play Services. Итог — сумма прямых сегментов между отмеченными точками, а не расстояние по дорогам.
- Приложение состоит из одной `MainActivity`; переключение между списком и деталью выполняется через состояние `ViewModel`, без Navigation Compose.

### Ограничения учебного задания

В текущей постановке задачи должны оставаться:

- ровно две сущности Room: `walks` и `points`;
- связь `1:N` через внешний ключ, `CASCADE`, индекс и `@Relation`;
- координаты типа `Double`, время типа `Long`;
- разрешения запрашиваются из UI, не из `ViewModel`;
- обращения к БД выполняются через `suspend`/`Flow`;
- `allowMainThreadQueries()` запрещён;
- пакеты `data/db`, `data/location`, `ui`, `ui/viewmodel`.

Рекомендации по добавлению полей и таблиц ниже относятся к **дальнейшему развитию проекта после сдачи текущего варианта**, если ограничения задания будут сняты.

---

## 2. Технологии и требования

### Используемый стек

| Компонент | Версия / настройка | Назначение |
|---|---:|---|
| Kotlin | 2.5.0 | Основной язык |
| Android Gradle Plugin | 9.5.3 | Сборка Android-проекта |
| Gradle Wrapper | 9.6.0 | Воспроизводимый запуск Gradle |
| JDK | 25 | Запуск Gradle и компиляция |
| `compileSdk` | Android 37, minor API 2 | Компиляция против SDK |
| `targetSdk` | 37 | Целевая версия Android |
| `minSdk` | 29 | Минимальная поддерживаемая версия |
| Compose BOM | 2026.12.00 | Согласованные версии Compose |
| Material 3 | Через Compose BOM | UI-компоненты и тема |
| Lifecycle | 2.11.1 | `ViewModel`, lifecycle-aware сбор состояния |
| Room | 2.8.5 | Локальная база SQLite |
| KSP | 2.3.15 | Генерация реализаций Room |
| Coroutines | 1.11.0 | `suspend`, `Flow`, `viewModelScope` |

Точные версии централизованы в [`gradle/libs.versions.toml`](gradle/libs.versions.toml). Настройки модуля находятся в [`app/build.gradle.kts`](app/build.gradle.kts).

### Что желательно знать

**Обязательно для разбора проекта:**

- [Kotlin: классы, data class, sealed interface](https://kotlinlang.org/docs/home.html) — модели и состояния построены на этих конструкциях.
- [Kotlin Coroutines и Flow](https://kotlinlang.org/docs/coroutines-guide.html) — так работают асинхронные операции и реактивные списки.
- [Jetpack Compose](https://developer.android.com/compose) — весь интерфейс декларативный.
- [Room](https://developer.android.com/training/data-storage/room) — хранение прогулок и точек.
- [ViewModel](https://developer.android.com/topic/libraries/architecture/viewmodel) — состояние переживает поворот экрана.

**Полезно, но не обязательно перед первым чтением:**

- [Activity Result API](https://developer.android.com/training/basics/intents/result) — используется для запроса разрешений.
- [SQLite foreign keys](https://sqlite.org/foreignkeys.html) — помогает понять каскадное удаление.
- [KSP](https://kotlinlang.org/docs/ksp-overview.html) — объясняет, откуда берётся сгенерированный код Room.

### Необходимые инструменты

1. Android Studio с Android SDK.
2. JDK 25. Можно использовать JBR, поставляемый с Android Studio, если его версия соответствует требованию.
3. Android SDK Platform, соответствующая конфигурации проекта.
4. Для запуска: физическое устройство с Android 10+ или эмулятор с подходящим системным образом.
5. Для device-тестов: Android Platform Tools (`adb`).

Установку SDK, Build Tools, Platform Tools и системных образов удобнее выполнять через **Android Studio → Settings/Setup Wizard → SDK Manager**.

### Проверка окружения в Windows PowerShell

Проверьте Java:

```powershell
java -version
```

Ожидается OpenJDK/JBR основной версии 25. Если Java установлена, но не найдена, задайте `JAVA_HOME` на каталог JDK, например:

```powershell
[Environment]::SetEnvironmentVariable(
    "JAVA_HOME",
    "C:\Program Files\Android\Android Studio\jbr",
    "User"
)
```

После изменения пользовательской переменной перезапустите терминал или Android Studio.

Проверьте Gradle Wrapper из корня проекта:

```powershell
.\gradlew.bat --version
```

Проверьте ADB:

```powershell
adb --version
adb devices
```

Если `adb` не находится через `PATH`, используйте полный путь к `platform-tools\adb.exe` из установленного Android SDK.

---

## 3. Быстрый запуск

Все команды ниже выполняются из корня репозитория.

### Вариант 1: Android Studio

1. Откройте корневой каталог проекта.
2. Дождитесь Gradle Sync.
3. Выберите устройство или создайте эмулятор через Device Manager.
4. Запустите конфигурацию `app`.
5. В приложении нажмите **«Начать прогулку»**.

### Вариант 2: командная строка

Соберите debug APK:

```powershell
.\gradlew.bat :app:assembleDebug
```

Ожидаемый результат: `BUILD SUCCESSFUL`. APK должен появиться по пути:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Запустите JVM-тесты:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Запустите instrumented-тесты на уже подключённом и выбранном устройстве:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

Перед последней командой убедитесь, что `adb devices` показывает устройство со статусом `device`, а не `offline` или `unauthorized`.

### Database Inspector

Для просмотра таблиц:

1. Запустите приложение из Android Studio на устройстве/эмуляторе.
2. Откройте **App Inspection → Database Inspector**.
3. Выберите процесс приложения.
4. Откройте базу `walks.db`.
5. Проверьте таблицы `walks` и `points`.

---

## 4. Архитектура и поток данных

### Общая схема

```mermaid
flowchart LR
    Activity[MainActivity] --> App[WalksApp]
    App --> ListUI[WalkListScreen]
    App --> DetailUI[WalkDetailScreen]
    ListUI --> VM[WalkViewModel]
    DetailUI --> VM
    VM --> DAO[WalkDao]
    DAO --> DB[(Room / SQLite)]
    DB --> DAO
    DAO -->|Flow| VM
    VM -->|StateFlow| ListUI
    VM -->|StateFlow| DetailUI
    DetailUI -->|FINE + COARSE| System[Системный диалог разрешений]
    DetailUI -->|addPoint| VM
    VM --> Tracker[LocationTracker]
    Tracker --> LM[LocationManager]
```

### Основные правила архитектуры

- **UI** отображает состояние и отправляет действия пользователя.
- **ViewModel** владеет выбранной прогулкой, операциями и состоянием определения координат.
- **DAO** описывает чтение и запись Room.
- **LocationTracker** изолирует работу с `LocationManager`.
- **Room Flow** автоматически отправляет новые данные после изменения таблиц.
- Кнопки «обновить» не требуется: после записи Room создаёт новую эмиссию, а Compose перерисовывает список.

### Поток добавления точки

```mermaid
sequenceDiagram
    actor User as Пользователь
    participant UI as WalkDetailScreen
    participant VM as WalkViewModel
    participant LT as LocationTracker
    participant LM as LocationManager
    participant DB as Room

    User->>UI: Отметить точку
    alt Нет разрешения
        UI->>UI: Запрос FINE + COARSE одним запросом
    else Разрешение есть
        UI->>VM: addPoint()
        VM->>VM: Проверить, что другой Job не активен
        VM->>LT: getCurrentLocation()
        LT->>LM: getLastKnownLocation(...)
        alt lastKnown == null
            LT->>LM: requestLocationUpdates(...)
            Note over LT,LM: Один фикс, таймаут 10 секунд
            LT->>LM: removeUpdates(...) через awaitClose
        end
        LT-->>VM: Success или Failure
        alt Success
            VM->>DB: insertPoint(...)
            DB-->>VM: Новая эмиссия Flow
            VM-->>UI: Обновлённая деталь прогулки
        else Failure
            VM-->>UI: Понятное сообщение, точка не создаётся
        end
    end
```

### Потоки выполнения

- `viewModelScope` по умолчанию запускает корутины в Main-контексте.
- Room сам выполняет `suspend`-операции и Flow-запросы на своих фоновых исполнителях.
- Блокировать главный поток вручную не нужно.
- `runBlocking` допустим в существующих тестах, но не должен использоваться в UI или `ViewModel`.
- `callbackFlow` в `LocationTracker` связывает callback Android с корутиной; `awaitClose` обязателен для снятия listener.
- `LocationListener` использует main looper. Сортировка и суммирование небольшого списка выполняются во время Compose recomposition на главном потоке; для больших маршрутов вычисления стоит вынести в заранее подготовленное состояние.

---

## 5. Карта файлов

Корневой Kotlin-пакет:

```text
ru.gr09462.geolocationpermissions09_46x
```

### Исходный код

| Файл | Ответственность | Что обычно меняют |
|---|---|---|
| [`MainActivity.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/MainActivity.kt) | Точка входа, тема, `WalksApp` | Параметры темы, стартовый контейнер |
| [`Walk.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/data/db/Walk.kt) | Entity прогулки | Поля прогулки; требуется миграция |
| [`TrackPoint.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/data/db/TrackPoint.kt) | Entity точки, FK и индекс | Поля точки; требуется миграция |
| [`WalkWithPoints.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/data/db/WalkWithPoints.kt) | Связь прогулки со списком точек через `@Relation` | Дополнительные связи |
| [`WalkDao.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/data/db/WalkDao.kt) | Запросы, вставки, удаление | Сортировка, новые запросы |
| [`AppDatabase.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/data/db/AppDatabase.kt) | Настройка и singleton Room | Версия БД, миграции, entities |
| [`LocationTracker.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/data/location/LocationTracker.kt) | Разовое получение координат | Таймаут, провайдеры, обработка ошибок |
| [`WalkDistanceCalculator.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/data/location/WalkDistanceCalculator.kt) | Порядок точек и дистанции | Алгоритм длины маршрута |
| [`WalkViewModel.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/ui/viewmodel/WalkViewModel.kt) | Действия, StateFlow, выбранный ID, Job | Бизнес-правила и операции |
| [`WalkUiState.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/ui/viewmodel/WalkUiState.kt) | Sealed-состояния списка, детали и фикса | Новые состояния UI |
| [`WalksApp.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/ui/WalksApp.kt) | Переключение список ↔ деталь | Простая навигация |
| [`WalkListScreen.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/ui/WalkListScreen.kt) | Список, создание, удаление | Карточка прогулки, диалоги |
| [`WalkDetailScreen.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/ui/WalkDetailScreen.kt) | Деталь, точки, разрешения, ошибки | Экран точек и permission flow |
| [`WalkFormatters.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/ui/WalkFormatters.kt) | Дата, время, координаты, метры/км | Форматы отображения |
| [`Theme.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/ui/theme/Theme.kt) | Material 3 theme | Светлая/тёмная тема |
| [`Color.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/ui/theme/Color.kt) | Базовые цвета | Палитра |
| [`Type.kt`](app/src/main/java/ru/gr09462/geolocationpermissions09_46x/ui/theme/Type.kt) | Типографика | Шрифты и размеры |
| [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) | Разрешения, Activity, features | Новые компоненты и разрешения |
| [`strings.xml`](app/src/main/res/values/strings.xml) | Имя приложения и старые строковые ресурсы | Имя, локализация |

> Актуальные тексты экранов сейчас преимущественно записаны непосредственно в `WalkListScreen.kt` и `WalkDetailScreen.kt`. В `strings.xml` есть ресурсы прежнего экрана геолокации; не все они используются текущей версией.

### Тесты

| Файл | Что проверяет |
|---|---|
| [`WalkFormattersTest.kt`](app/src/test/java/ru/gr09462/geolocationpermissions09_46x/WalkFormattersTest.kt) | Метры/км и пять знаков координат |
| [`WalkDaoTest.kt`](app/src/androidTest/java/ru/gr09462/geolocationpermissions09_46x/WalkDaoTest.kt) | `@Relation`, изоляция точек разных прогулок, каскадное удаление |
| [`WalkDistanceCalculatorTest.kt`](app/src/androidTest/java/ru/gr09462/geolocationpermissions09_46x/WalkDistanceCalculatorTest.kt) | Хронологический порядок, суммарная длина, одна точка |
| [`ExampleUnitTest.kt`](app/src/test/java/ru/gr09462/geolocationpermissions09_46x/ExampleUnitTest.kt) | Шаблонный JVM-тест |
| [`ExampleInstrumentedTest.kt`](app/src/androidTest/java/ru/gr09462/geolocationpermissions09_46x/ExampleInstrumentedTest.kt) | Шаблонная проверка applicationId |

---

## 6. Слой базы данных

### 6.1. `Walk`: прогулка

```kotlin
@Entity(tableName = "walks")
data class Walk(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startedAt: Long,
)
```

- `id = 0` при создании означает, что SQLite автоматически назначит ID.
- `title` нормализуется через `trim()` во `ViewModel`.
- `startedAt` заполняется через `System.currentTimeMillis()`.
- Длительность и завершение не хранятся.

### 6.2. `TrackPoint`: точка маршрута

```kotlin
@Entity(
    tableName = "points",
    foreignKeys = [ForeignKey(
        entity = Walk::class,
        parentColumns = ["id"],
        childColumns = ["walkId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("walkId")],
)
data class TrackPoint(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val walkId: Long,
    val lat: Double,
    val lon: Double,
    val createdAt: Long,
)
```

- `walkId` связывает точку с прогулкой.
- `CASCADE` удаляет точки при удалении родителя.
- `Index("walkId")` ускоряет чтение детей и проверки внешнего ключа.
- Объект `android.location.Location` в базу не передаётся: сохраняются только примитивные значения.

### 6.3. `WalkWithPoints`: связь 1:N

`@Embedded` включает поля `Walk`, а `@Relation(parentColumn = "id", entityColumn = "walkId")` загружает связанные `TrackPoint`.

Важно: порядок `points` не задаётся аннотацией `@Relation`. Поэтому перед расчётом и отображением маршрута используется `WalkDistanceCalculator.orderedPoints(...)`, который сортирует по `createdAt`, затем по `id`.

### 6.4. `WalkDao`

| Метод | Тип | Назначение |
|---|---|---|
| `observeWalksWithPoints()` | `Flow<List<WalkWithPoints>>` | Реактивный список, сортировка по дате и ID |
| `observeWalkWithPoints(walkId)` | `Flow<WalkWithPoints?>` | Реактивная деталь одной прогулки |
| `insertWalk(walk)` | `suspend Long` | Создание и возврат нового ID |
| `insertPoint(point)` | `suspend Long` | Добавление точки |
| `pointCount(walkId)` | `suspend Int` | Проверка каскадного удаления в тестах |
| `deleteWalk(walk)` | `suspend` | Удаление прогулки; точки удаляет SQLite |

`@Transaction` на методах с `@Relation` обеспечивает согласованное чтение родителя и детей.

### 6.5. `AppDatabase`

- Содержит `Walk::class` и `TrackPoint::class`.
- Текущая `version = 1`.
- `exportSchema = false`: JSON-схемы версий не сохраняются.
- Singleton защищён через `@Volatile` и двойную проверку блокировки.
- Имя файла БД: `walks.db`.

При изменении схемы **нельзя просто изменить data class**, оставив версию 1. Нужны новая версия и миграция; подробнее в разделе расширений.

---

## 7. Слой геолокации

### 7.1. Результат операции

`DeviceLocationResult` имеет две формы:

- `Success(lat, lon)` — координаты получены;
- `Failure(error)` — точку создавать нельзя.

`LocationError`:

| Значение | Причина | Реакция UI |
|---|---|---|
| `PERMISSION_DENIED` | Нет разрешения или оно отозвано | Сообщение, точка не добавлена |
| `PROVIDERS_DISABLED` | Нет включённого провайдера | Сообщение и переход к настройкам геолокации |
| `TIMEOUT` | Свежий фикс не получен за 10 секунд | Сообщение о таймауте |
| `UNAVAILABLE` | Провайдер не вернул результат или произошла ошибка аргумента | Сообщение о недоступности |

### 7.2. Алгоритм `getCurrentLocation()`

1. Проверяется наличие хотя бы одного разрешения: FINE или COARSE.
2. Формируется список доступных провайдеров.
3. Для каждого кандидата вызывается `isProviderEnabled(...)`.
4. NETWORK не считается обязательным: приоритет начинается с GPS, затем идут NETWORK, PASSIVE и другие доступные провайдеры.
5. Для включённых провайдеров вызывается `getLastKnownLocation(...)`.
6. Выбирается самое свежее last-known значение по `Location.time`.
7. Если все last-known равны `null`, запускается один `requestLocationUpdates(...)`.
8. `first()` завершает Flow после первого результата.
9. `withTimeoutOrNull(10_000)` ограничивает ожидание.
10. При завершении или отмене `awaitClose` вызывает `removeUpdates(listener)`.

### 7.3. Почему нет утечки listener

Подписка создаётся внутри `callbackFlow`. При получении первого результата, таймауте или отмене `Job` Flow закрывается. Блок `awaitClose` выполняется и снимает listener.

Не удаляйте `awaitClose` и не заменяйте его пустым блоком. Если добавляете ещё один callback, его тоже нужно снимать.

### 7.4. Поворот и выход

- `addPoint()` запускается в `viewModelScope` и переживает смену конфигурации.
- Повторный вызов блокируется, пока предыдущий `pointCaptureJob` активен.
- При повороте UI заново подписывается на существующий `StateFlow`, но не запускает новый фикс автоматически.
- `finishWalk()` и `openWalk()` отменяют прежнюю операцию.
- При уничтожении `ViewModel` её scope отменяется, после чего срабатывает `awaitClose`.

### 7.5. Осознанные ограничения

- Last-known координата может быть старой; текущая задача специально разрешает такой вариант.
- Проверяется один провайдер для свежего фикса — первый из включённого упорядоченного списка.
- Нет постоянной записи в фоне.
- Нет хранения `accuracy`, `altitude`, `provider` или `elapsedRealtimeNanos`.

---

## 8. ViewModel и состояния

### 8.1. `selectedWalkId`

`MutableStateFlow<Long?>` определяет текущий экран:

- `null` — список прогулок;
- не `null` — деталь прогулки с этим ID.

Это состояние переживает поворот вместе с `ViewModel`. После полного уничтожения процесса выбранный ID не восстанавливается; приложение снова открывает список.

### 8.2. `walkListState`

Цепочка:

```text
WalkDao.observeWalksWithPoints()
    → map в Loading / Empty / Content
    → stateIn(viewModelScope, WhileSubscribed(5_000), Loading)
```

- `Loading` — начальное состояние.
- `Empty` — запрос выполнен, список пуст.
- `Content` — есть данные.
- `WhileSubscribed` прекращает активный сбор, когда подписчиков нет.

### 8.3. `walkDetailState`

При смене `selectedWalkId` используется `flatMapLatest`:

- старый DAO Flow отменяется;
- `onStart` сразу отправляет `Loading`, чтобы не показывать предыдущую прогулку под новым ID;
- затем Room отправляет `Content` или `NotFound`.

### 8.4. `pointCaptureState`

| Состояние | Значение |
|---|---|
| `Idle` | Операция не выполняется |
| `Locating` | Показать индикатор и «Определяем координаты…» |
| `Error(error)` | Показать сообщение; вставки не было |

### 8.5. Методы `WalkViewModel`

| Метод | Что делает | Что проверить после изменения |
|---|---|---|
| `startWalk(title)` | Обрезает пробелы, вставляет Walk, открывает деталь | Пустой title не создаёт запись |
| `openWalk(id)` | Отменяет старый фикс, сбрасывает состояние, выбирает ID | Не отображается прежняя прогулка |
| `finishWalk()` | Отменяет фикс и возвращает к списку | Listener снят, точки сохранены |
| `deleteWalk(walk)` | Вызывает DAO удаления | Точки удалились каскадно |
| `addPoint()` | Получает координаты и вставляет одну точку | Нет дублей при повороте/двойном нажатии |

---

## 9. UI-слой

### 9.1. `MainActivity`

Сохраняет простую single-Activity структуру:

- `enableEdgeToEdge()`;
- `GeolocationPermissions0946xTheme`;
- `Surface`;
- `WalksApp()`.

Здесь нет бизнес-логики и обращений к БД.

### 9.2. `WalksApp`

Собирает `selectedWalkId` через `collectAsStateWithLifecycle()` и выбирает один из двух экранов. При появлении третьего экрана можно:

- добавить отдельный sealed route для небольшого приложения;
- или перейти на Navigation Compose, если появятся вложенные переходы, deep links и аргументы.

### 9.3. Список прогулок

`WalkListScreen` содержит:

- `TopAppBar`;
- `FloatingActionButton` «Начать прогулку»;
- состояния загрузки и пустого списка;
- `LazyColumn` карточек;
- диалог названия;
- диалог подтверждения удаления.

Карточка показывает название, дату, количество точек и суммарную дистанцию. Кнопка удаления находится внутри карточки, открытие выполняется нажатием на карточку.

### 9.4. Деталь прогулки

`WalkDetailScreen` отвечает за:

- lifecycle-aware сбор `ViewModel`-состояний;
- запрос FINE и COARSE одним `RequestMultiplePermissions`;
- сохранение `permissionRequested` и `pendingPointRequest` через `rememberSaveable`;
- rationale и переход в настройки приложения;
- предупреждение о приблизительной геолокации;
- кнопку «Отметить точку»;
- индикатор загрузки;
- сообщения ошибок и настройки геолокации;
- список точек;
- кнопку и системную кнопку «назад» для завершения.

Запрос разрешения намеренно находится здесь, а не в `ViewModel`: для него нужны Activity Result API и UI-жизненный цикл.

Признак `permanentlyDenied` вычисляется эвристически через `permissionRequested && !hasLocationPermission && !showRationale`. Это не отдельный системный флаг Android, поэтому редкие случаи вроде прерванного диалога могут классифицироваться неточно. После выдачи разрешения в настройках пользователь повторно нажимает кнопку: автоматическая вставка предусмотрена только после исходного системного запроса с `pendingPointRequest`.

### 9.5. Почему поворот не создаёт дубль

- Операция находится во `ViewModel`, а не в `rememberCoroutineScope`.
- UI не вызывает `addPoint()` из `LaunchedEffect` при каждом входе.
- Активный `Job` служит защёлкой от повторного запуска.
- `pendingPointRequest` переживает recreation при системном диалоге.
- Вставка выполняется один раз после `Success`.

Диалог создания и введённое название используют `rememberSaveable`. Диалог удаления хранится в обычном `remember`, поэтому при повороте он закроется без удаления данных.

### 9.6. Форматирование

`WalkFormatters.kt` использует `Locale.getDefault()` и `DateFormat`:

- менее 1000 м → метры;
- от 1000 м → километры с двумя знаками;
- координаты → пять знаков после разделителя;
- дата и время → текущая локаль устройства.

---

## 10. Основные сценарии по шагам

### Шаг 1: Открыть пустой список

**Действие:** запустите приложение на новом устройстве или с пустой БД.

**Объяснение:** сначала допустимо краткое `Loading`, затем Room отправляет пустой список.

**Проверка:** отображаются «Пока нет прогулок» и кнопка «Начать прогулку»; кнопки обновления нет.

### Шаг 2: Создать прогулку

**Действие:** нажмите «Начать прогулку», введите название и подтвердите.

**Объяснение:** `startWalk()` вставляет запись и использует возвращённый ID для навигации.

**Проверка:** открывается деталь с нулём точек и дистанцией `0 м`. В Database Inspector появилась одна строка `walks`.

### Шаг 3: Выдать разрешение

**Действие:** нажмите кнопку добавления точки и выберите точное или приблизительное местоположение.

**Объяснение:** UI запрашивает FINE + COARSE вместе. Достаточно одного выданного разрешения.

**Проверка:** начинается определение координат. При COARSE-only появляется предупреждение о приблизительной точности.

### Шаг 4: Добавить первую точку

**Действие:** дождитесь завершения определения.

**Объяснение:** координаты и текущее время сохраняются в `points`.

**Проверка:** появилась точка с пятью знаками координат, временем и подписью «Начальная точка маршрута». Общая длина остаётся `0 м`.

### Шаг 5: Добавить вторую точку

**Действие:** измените местоположение устройства и снова нажмите кнопку.

**Проверка:** у второй точки появляется расстояние от первой; итоговая длина равна сумме сегментов. Список обновляется без ручного refresh.

### Шаг 6: Проверить поворот

**Действие:** начните определение точки и поверните устройство до завершения.

**Проверка:** приложение не падает, индикатор/результат сохраняются, после завершения добавлена не более одной точки.

### Шаг 7: Завершить и снова открыть

**Действие:** нажмите «Завершить», затем откройте ту же прогулку из списка.

**Проверка:** данные сохранились. Завершение не удаляет прогулку и не обнуляет маршрут.

### Шаг 8: Проверить каскадное удаление

**Действие:** удалите прогулку через подтверждающий диалог.

**Проверка:** она исчезает из списка. В Database Inspector отсутствуют и строка `walks`, и связанные строки `points`.

### Шаг 9: Проверить отказ и недоступность

**Действие:** отдельно проверьте отказ в разрешении, отзыв разрешения, выключенную геолокацию и отсутствие фикса.

**Проверка:** показывается понятное состояние/сообщение, приложение не падает, новая точка не создаётся.

---

## 11. Тестирование

### 11.1. Автоматические тесты

JVM:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Отчёт:

```text
app/build/reports/tests/testDebugUnitTest/index.html
```

Instrumented:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

Отчёт:

```text
app/build/reports/androidTests/connected/index.html
```

`WalkDaoTest` создаёт отдельную in-memory Room БД и закрывает её после каждого теста. Он не должен изменять файл реальных прогулок пользователя.

### 11.2. Что покрыто

- пять знаков координат;
- формат метров и километров;
- чтение связи `@Relation`;
- отделение точек одной прогулки от другой;
- каскадное удаление;
- хронологический расчёт длины;
- нулевая длина одной точки.

### 11.3. Что нужно проверять на устройстве отдельно

- системный диалог разрешений;
- точное и приблизительное разрешение;
- повторный отказ и переход в настройки;
- реальные `LocationManager`-провайдеры;
- last-known и свежий фикс;
- таймаут и снятие listener;
- поворот во время запроса/фикса;
- визуальные состояния и клавиатуру диалога названия.

### 11.4. Координаты на эмуляторе

Можно использовать Device Manager/Extended Controls или ADB. Порядок аргументов `geo fix`: **долгота, затем широта**.

```powershell
adb emu geo fix 37.6173 55.751244
```

Для второй точки задайте другое положение перед нажатием кнопки:

```powershell
adb emu geo fix 37.6200 55.7520
```

Эти команды предназначены для эмулятора, а не физического телефона.

---

## 12. Где и что изменять

### Быстрая таблица точек изменения

| Задача | Основной файл | Дополнительно проверить |
|---|---|---|
| Изменить имя приложения | `res/values/strings.xml` | `AndroidManifest.xml` использует `app_name` |
| Изменить текст кнопки/сообщения | Соответствующий `Walk*Screen.kt` | Локализацию и длинные строки |
| Изменить цвета | `ui/theme/Color.kt`, `Theme.kt` | Светлую/тёмную темы и контраст; на Android 12+ dynamic color имеет приоритет, для фиксированной палитры передайте `dynamicColor = false` |
| Изменить шрифты | `ui/theme/Type.kt` | Длинные названия и маленькие экраны |
| Изменить таймаут | `LocationTracker.kt`, `LOCATION_TIMEOUT_MS` | Текст ошибки в `WalkDetailScreen.kt` |
| Изменить порядок провайдеров | `LocationTracker.kt`, `enabledProviders()` | GPS-only, network-only, отключённые провайдеры |
| Изменить сортировку прогулок | `WalkDao.kt`, SQL `ORDER BY` | `WalkDaoTest` |
| Изменить сортировку точек | `WalkDistanceCalculator.orderedPoints()` | Расстояния и номера точек |
| Изменить формат дистанции | `WalkFormatters.kt` | `WalkFormattersTest` |
| Изменить правило названия | `WalkViewModel.startWalk()` | Диалог создания |
| Добавить новое состояние фикса | `WalkUiState.kt` | `ViewModel`, `WalkDetailScreen` |
| Добавить кнопку на деталь | `WalkDetailScreen.kt` | Callback в `WalkViewModel` |
| Добавить поле прогулки/точки | Entity | DB version, migration, UI, тесты |
| Добавить таблицу | Новая Entity + DAO | `AppDatabase`, version, migration |
| Добавить экран | `WalksApp.kt` + новый composable | Back behavior и восстановление состояния |
| Сделать фоновую запись | Отдельный foreground service | Manifest, разрешения, жизненный цикл |

### Безопасное изменение таймаута

В `LocationTracker.kt`:

```kotlin
private const val LOCATION_TIMEOUT_MS = 15_000L
```

Синхронно измените текст «за 10 секунд» в `WalkDetailScreen.kt`, иначе UI будет сообщать неверное значение. Ещё лучше — вынести текст в ресурс и передавать длительность параметром.

### Изменение списка прогулок

За SQL-порядок отвечает:

```kotlin
@Query("SELECT * FROM walks ORDER BY startedAt DESC, id DESC")
```

Например, сортировка по названию:

```kotlin
@Query("SELECT * FROM walks ORDER BY title COLLATE NOCASE, id DESC")
```

Проверьте пустой список, русские/английские названия и существующие тесты.

### Изменение расчёта маршрута

`totalDistanceMeters()`:

1. сортирует точки;
2. создаёт пары соседних через `zipWithNext()`;
3. вычисляет каждый сегмент через `Location.distanceBetween`;
4. суммирует результат.

Если нужно игнорировать редкие GPS-выбросы, добавляйте фильтр здесь или в отдельном алгоритме, но сохраните исходные точки в БД. Для фильтра по точности сначала потребуется хранить `accuracy`.

### Вынос текстов в ресурсы

Сейчас это полезный первый рефакторинг:

1. Добавьте строку в `res/values/strings.xml`.
2. В composable используйте `stringResource(R.string.YOUR_STRING)`.
3. Для параметров используйте позиционные placeholders `%1$d`, `%2$s`.
4. Добавьте `values-ru`/`values-en`, если нужна локализация.
5. Проверьте длинный текст, апострофы, `&` и переносы.

### Исправление `Modifier.weight`

Внутри содержимого `Column` используйте:

```kotlin
LazyColumn(modifier = Modifier.weight(1f)) {
    // ...
}
```

Не добавляйте импорт внутреннего свойства `RowColumnParentData.weight`. `weight` должен разрешаться как member-extension текущего `ColumnScope`.

---

## 13. Как добавлять новые возможности

### 13.1. Добавить поле `endedAt` к прогулке

> Для исходной лабораторной это поле не требуется и нарушит заданную схему. Используйте инструкцию только при развитии проекта вне этих ограничений.

1. Добавьте `val endedAt: Long? = null` в `Walk`.
2. Увеличьте `AppDatabase.version`.
3. Добавьте миграцию `ALTER TABLE walks ADD COLUMN endedAt INTEGER`.
4. Добавьте DAO-запрос завершения.
5. Измените `finishWalk()` так, чтобы он записывал время до возврата к списку.
6. Отобразите статус в списке и детали.
7. Добавьте тесты миграции и завершения.

Не используйте удаление и пересоздание БД как незаметную замену миграции: это уничтожит пользовательские маршруты.

### 13.2. Добавить `accuracy` и `provider` к точке

1. Расширьте `DeviceLocationResult.Success`, чтобы переносить нужные значения.
2. Добавьте поля в `TrackPoint`.
3. Увеличьте версию БД и напишите миграцию.
4. Передайте значения в `addPoint()`.
5. Обновите `PointCard`.
6. Добавьте тесты и проверьте приблизительную геолокацию.

### 13.3. Добавить новую таблицу

1. Создайте Entity в `data/db`.
2. Опишите FK и индексы.
3. Добавьте DAO-методы.
4. Зарегистрируйте Entity в `@Database(entities = [...])`.
5. Увеличьте версию и напишите миграцию.
6. Для родительско-дочерней связи добавьте relation data class.
7. Подключите Flow во `ViewModel`.
8. Добавьте UI и instrumented-тесты.

### 13.4. Перейти на непрерывную запись маршрута

Не превращайте существующий разовый метод в бесконечную подписку без разделения API. Лучше:

- оставить `getCurrentLocation()` для разового фикса;
- добавить отдельный Flow для периодических обновлений;
- создать foreground service с явным уведомлением;
- оформить нужные foreground/background location permissions;
- останавливать updates при завершении;
- продумать Doze, точность, интервал и расход батареи.

### 13.5. Сохранить выбранный экран после пересоздания процесса

Сейчас поддерживается поворот, но не восстановление `selectedWalkId` после process death. Для расширения:

- внедрите `SavedStateHandle` во `ViewModel`;
- храните в нём только ID, не список точек;
- данные продолжайте читать из Room;
- проверьте случай, когда сохранённая прогулка уже удалена.

### 13.6. Улучшить тестируемость геолокации

Для unit-тестов `WalkViewModel` можно ввести интерфейс:

```kotlin
interface LocationProvider {
    suspend fun getCurrentLocation(): DeviceLocationResult
}
```

`LocationTracker` будет реализацией для Android, а тест — fake-реализацией с заранее заданными `Success`/`Failure`. Тогда можно проверить timeout-результат, отсутствие вставки и защиту от дублей без реального GPS.

---

## 14. Типичные ошибки и решения

### 14.1. `Cannot access 'val RowColumnParentData?.weight: Float': it is internal in file`

**Причина:** импортировано внутреннее свойство вместо использования `weight` из `ColumnScope`/`RowScope`.

**Решение:** удалите ошибочный `import androidx.compose.foundation.layout.weight`; оставьте `Modifier.weight(1f)` непосредственно внутри содержимого `Column`.

**Проверка:** повторно выполните компиляцию модуля и откройте деталь прогулки.

### 14.2. `Project SDK constraint is unresolved`

**Причина:** внешний проверочный инструмент может не понимать новый DSL `compileSdk { version = release(...) { minorApiLevel = ... } }`.

**Решение:** это не доказывает отсутствие SDK. Проверьте Gradle Sync в Android Studio и установленную платформу в SDK Manager. Не понижайте SDK только ради статуса стороннего проверочного скрипта.

**Проверка:** `.\gradlew.bat :app:assembleDebug` в корректно настроенной среде.

### 14.3. Java не найдена или выбрана несовместимая версия

**Причина:** не задан `JAVA_HOME` либо он указывает не на JDK 25.

**Решение:** выберите установленный JDK 25 через `JAVA_HOME` или настройки Gradle JDK в Android Studio.

**Проверка:** `java -version` и `.\gradlew.bat --version` показывают основную версию 25.

### 14.4. `adb is required` или пустой список устройств

**Причина:** Platform Tools не найдены, устройство не подключено или нет AVD.

**Решение:** установите Platform Tools через SDK Manager, проверьте `adb devices`, авторизуйте отладку на телефоне или создайте эмулятор. Для скриптов можно явно передать путь к ADB через поддерживаемую ими переменную.

**Проверка:** устройство имеет статус `device`.

### 14.5. Разрешение отклонено, системный диалог больше не появляется

**Причина:** Android ограничивает повторные запросы после отказов.

**Решение:** используйте кнопку «Открыть настройки» и вручную выдайте Location permission. Не пытайтесь обойти системное ограничение из `ViewModel`.

**Проверка:** после возврата `LifecycleResumeEffect` обновляет состояние разрешений.

### 14.6. Показывается таймаут, точка не создана

**Причина:** last-known был `null`, а выбранный провайдер не успел дать свежий фикс.

**Решение:** включите геолокацию, проверьте сигнал, для эмулятора задайте координату через `geo fix`. При необходимости увеличьте таймаут и обновите текст UI.

**Проверка:** после успешного фикса появилась ровно одна новая строка `points`.

### 14.7. После изменения Entity Room сообщает о несоответствии схемы

**Причина:** изменены поля без увеличения версии и миграции.

**Решение:** увеличьте `version`, добавьте корректную `Migration`, для серьёзного проекта включите экспорт схем и тест миграции. Не оставляйте старую версию БД.

**Проверка:** установите поверх предыдущей версии, сохраните старые данные и откройте приложение.

### 14.8. Ошибки KSP/Room после обновления Kotlin

**Причина:** версии Kotlin, KSP, Room или AGP могут быть несовместимы.

**Решение:** обновляйте версии согласованно через `libs.versions.toml`, читайте официальную таблицу совместимости KSP и примечания Room/AGP. Не добавляйте второй Kotlin Android plugin: проект использует встроенную поддержку Kotlin в AGP 9.

**Проверка:** очистите только при необходимости и выполните `assembleDebug` и тесты.

---

## 15. Ограничения и направления развития

### Текущие ограничения

- Нет фонового трекинга.
- Нет карты и визуализации линии маршрута.
- Нет экспорта GPX/KML.
- Нет фильтрации GPS-выбросов.
- Нет редактирования названия после создания.
- Нет поля завершения прогулки.
- Нет восстановления выбранного ID после process death.
- UI-строки не полностью вынесены в ресурсы.
- Нет DI; `ViewModel` сама создаёт DAO и tracker через Android-зависимости.
- Ошибки вставки/удаления Room не представлены отдельными UI-состояниями; обрабатываются прежде всего ошибки геолокации.
- Диалог создания закрывается сразу после вызова `startWalk()`, не дожидаясь результата вставки.
- Списки не используют пагинацию: Room загружает все связи, а дистанции пересчитываются в UI.

Это осознанно небольшая учебная MVVM-структура, а не production-каркас.

### Направление 1: Room migrations и схемы | Средний уровень

Включите экспорт JSON-схем, добавьте Room Gradle Plugin и `MigrationTestHelper`. Это важно перед любыми изменениями Entity на устройствах пользователей.

Ресурс: [Room migrations](https://developer.android.com/training/data-storage/room/migrating-db-versions).

### Направление 2: Фоновая геолокация | Продвинутый уровень

Изучите ограничения Android, foreground service, уведомления и разрешения. Фоновая локация затрагивает приватность и требует особенно аккуратного UX.

Ресурс: [Background location](https://developer.android.com/develop/sensors-and-location/location/background).

### Направление 3: Карта маршрута | Средний уровень

Данные уже содержат упорядоченные координаты. Можно добавить карту или собственный Canvas, не меняя формат БД. Внешний картографический SDK потребует отдельной оценки ключей, лицензий и приватности.

### Направление 4: Навигация и восстановление состояния | Средний уровень

При появлении настроек, редактирования и нескольких деталей рассмотрите Navigation Compose и `SavedStateHandle`.

Ресурс: [Navigation with Compose](https://developer.android.com/develop/ui/compose/navigation).

### Направление 5: Надёжные unit-тесты | Средний уровень

Выделите интерфейсы источника координат и часов (`Clock`/provider времени), чтобы тестировать задержки, ошибки и время без реального устройства.

### Практические улучшения

- Вынести все строки и сообщения в ресурсы.
- Добавить редактирование названия.
- Добавить экспорт маршрута в GPX.
- Добавить UI-тесты пустого списка, детали и диалогов.
- Добавить screenshot-проверку светлой/тёмной тем и landscape.

---

## 16. Шпаргалка

### Команды

| Действие | Команда из корня проекта |
|---|---|
| Версия Gradle/JDK | `.\gradlew.bat --version` |
| Debug APK | `.\gradlew.bat :app:assembleDebug` |
| JVM-тесты | `.\gradlew.bat :app:testDebugUnitTest` |
| Device-тесты | `.\gradlew.bat :app:connectedDebugAndroidTest` |
| Устройства | `adb devices` |
| Координата эмулятора | `adb emu geo fix 37.6173 55.751244` |

### Быстрая навигация по коду

| Нужно | Открыть |
|---|---|
| Схема БД | `data/db/Walk.kt`, `TrackPoint.kt` |
| SQL и CRUD | `data/db/WalkDao.kt` |
| Версия/миграции | `data/db/AppDatabase.kt` |
| Разовый фикс | `data/location/LocationTracker.kt` |
| Дистанция | `data/location/WalkDistanceCalculator.kt` |
| Действия и Job | `ui/viewmodel/WalkViewModel.kt` |
| Состояния | `ui/viewmodel/WalkUiState.kt` |
| Навигация | `ui/WalksApp.kt` |
| Создание/удаление | `ui/WalkListScreen.kt` |
| Разрешения/точки | `ui/WalkDetailScreen.kt` |
| Форматы | `ui/WalkFormatters.kt` |
| Зависимости | `gradle/libs.versions.toml` |

### Правила, которые нельзя случайно сломать

| Правило | Где контролируется |
|---|---|
| Разрешения только из UI | `WalkDetailScreen` |
| Один активный фикс | `pointCaptureJob` в `WalkViewModel` |
| Снятие listener | `awaitClose { removeUpdates(...) }` |
| Нет main-thread БД | `suspend`/`Flow`, без `allowMainThreadQueries` |
| Каскадное удаление | FK `CASCADE` в `TrackPoint` |
| Стабильный порядок точек | `orderedPoints()` |
| Нет старой детали под новым ID | `flatMapLatest` + `onStart(Loading)` |
| Пять знаков координат | `formatCoordinate()` |

### Минимальный чеклист после изменения

1. Изменения схемы сопровождены версией и миграцией.
2. Все новые обращения к БД остаются `suspend`/`Flow`.
3. UI не запрашивает разрешения через `ViewModel`.
4. Listener снимается при любом завершении.
5. Поворот не создаёт дубль.
6. Проверены empty/loading/error/no-permission состояния.
7. Запущены соответствующие JVM и device-тесты.
8. При изменении UI проверены длинный текст, тёмная тема и landscape.

---

Если вы разбираете проект впервые, оптимальный порядок чтения: `MainActivity` → `WalksApp` → `WalkViewModel` → `WalkDao` → `Walk`/`TrackPoint` → `LocationTracker` → `WalkListScreen` → `WalkDetailScreen` → тесты.
