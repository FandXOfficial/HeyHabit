# HeyHabit · Конспект для защиты

**Главная мысль.** Привычка описывает, что я отслеживаю. Отметка говорит, что произошло в конкретный день. Сравнив ответ с целью привычки, приложение определяет успех. Из одной и той же истории оно строит очередь карточек, виджеты и статистику.

Если до выступления осталось пять минут, прочитай первый раздел, пройди демонстрацию из раздела 9 и произнеси речь в конце. При подготовке открой в Android Studio четыре файла в таком порядке — `CardsScreen.kt`, `HabitViewModel.kt`, `HabitDatabase.kt`, `Habit.kt`. Для поиска файла в Windows нажми **Ctrl+Shift+N**, для перехода к строке — **Ctrl+G**.

## 1. Как объяснить приложение на одном примере

Создадим привычку **«Читал 20 минут?»** и укажем, что засчитывается «Да». Вечером пользователь пишет «Глава 3» и сдвигает карточку вправо. Приложение сохраняет ответ и комментарий за сегодняшний день. Теперь этот день учтён в статистике, а карточка исчезает из очереди. Завтра для той же привычки снова можно ответить.

Что изменится для привычки **«Пил газировку?»**, если цель — отказаться от неё? При создании выбираем «Нет» как хороший ответ. Теперь движение влево означает «Нет» и приносит один зачётный день. Направление жеста всегда означает ответ. Его пользу определяет настройка конкретной привычки.

| Действие для «Пил газировку?» | Что в базе за сегодня | Считается попыткой | Прибавляет зачётный день |
|---|---|---|---|
| Вправо или «Да» | Строка с `answer = true` | Да | Нет |
| Влево или «Нет» | Строка с `answer = false` | Да | Да |
| «Пропустить» | Строки нет | Нет | Нет |

Пропущенную карточку можно вернуть кнопкой «Вернуться к пропущенным». Это хороший момент, чтобы объяснить преподавателю разницу между временным состоянием и постоянными данными.

## 2. Где что находится

В [settings.gradle.kts](settings.gradle.kts#L25) подключён один модуль `:app`. Код написан на Kotlin и лежит в `app/src/main/java/com/messenger/heyhabit/`. Название папки `java` не определяет язык файлов.

| Файл или папка | За что отвечает |
|---|---|
| [app/build.gradle.kts](app/build.gradle.kts#L7) и [gradle/libs.versions.toml](gradle/libs.versions.toml#L1) | Настройки сборки, версии и подключение библиотек. Минимальный API 29, целевой 36. |
| [AndroidManifest.xml](app/src/main/AndroidManifest.xml#L4) | Одна стартовая Activity, портретная ориентация, разрешения и системный получатель событий. |
| [MainActivity.kt](app/src/main/java/com/messenger/heyhabit/MainActivity.kt#L35) | Связывает Android с интерфейсом. Реагирует на смену даты, возвращение в приложение и выдачу разрешений. |
| [HabitViewModel.kt](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L36) | Хранит состояние текущего дня, принимает команды, объединяет данные для экрана. |
| [data/Habit.kt](app/src/main/java/com/messenger/heyhabit/data/Habit.kt#L20) и [data/HabitDatabase.kt](app/src/main/java/com/messenger/heyhabit/data/HabitDatabase.kt#L20) | Модели данных, подсчёт прогресса, запросы и операции с базой. |
| [data/Preferences.kt](app/src/main/java/com/messenger/heyhabit/data/Preferences.kt#L14) и [data/LocalMedia.kt](app/src/main/java/com/messenger/heyhabit/data/LocalMedia.kt#L13) | Настройки, профиль, время напоминания и фотографии. |
| [ui/HeyHabitApp.kt](app/src/main/java/com/messenger/heyhabit/ui/HeyHabitApp.kt#L64) и [ui/HomeControls.kt](app/src/main/java/com/messenger/heyhabit/ui/HomeControls.kt#L64) | Главный компонент, навигация, панель вкладок и переключение режимов. |
| [ui/CardsScreen.kt](app/src/main/java/com/messenger/heyhabit/ui/CardsScreen.kt#L88) и [ui/WidgetsScreen.kt](app/src/main/java/com/messenger/heyhabit/ui/WidgetsScreen.kt#L123) | Два способа работать с одним набором привычек. |
| [ui/HabitEditor.kt](app/src/main/java/com/messenger/heyhabit/ui/HabitEditor.kt#L77), [ui/HabitDetails.kt](app/src/main/java/com/messenger/heyhabit/ui/HabitDetails.kt#L91), [ui/HabitHistory.kt](app/src/main/java/com/messenger/heyhabit/ui/HabitHistory.kt#L70) | Создание, редактирование, статистика и история по дням. |
| [ui/AccountScreens.kt](app/src/main/java/com/messenger/heyhabit/ui/AccountScreens.kt#L55) | Меню, локальный профиль, настройки, справка и отправка текста. |
| [DailyReminderAlarm.kt](app/src/main/java/com/messenger/heyhabit/DailyReminderAlarm.kt#L25) и [HabitNotifications.kt](app/src/main/java/com/messenger/heyhabit/HabitNotifications.kt#L15) | Время следующего сигнала и показ уведомлений. |
| [res/values/strings.xml](app/src/main/res/values/strings.xml#L1), `res/drawable`, `res/font` | Русские подписи и формы слов, изображения и шрифт Involve. |
| `app/src/test`, `app/src/androidTest`, [app/schemas](app/schemas/com.messenger.heyhabit.data.HabitDatabase/2.json) | Локальные тесты, проверки на Android и описание версий базы. |

**Как объяснить выбор технологий.** Kotlin позволяет описать данные через `data class` и явно указывать, когда значение может отсутствовать. Например, `Long?` у идентификатора в `saveHabit()` означает, что при создании у привычки ещё нет номера. Jetpack Compose позволяет описать экран функциями с аннотацией `@Composable`. Material 3 даёт готовые компоненты, например `AlertDialog` при удалении привычки и `SnackbarHost` для сообщений. Внешний вид дополняют собственные стили.

Проект собирает Gradle. В [списке зависимостей](app/build.gradle.kts#L47) видны Compose Foundation, Material 3, Activity Compose, AppCompat, Lifecycle, Room, DataStore и тестовые библиотеки. Через KSP компилятор Room генерирует код по описанию сущностей и запросов. В [каталоге версий](gradle/libs.versions.toml#L9) указаны Kotlin 2.2.10, Compose Foundation 1.10.4, Material 3 1.4.0, Room 2.8.4 и DataStore 1.1.7. На защите важнее знать роль каждой библиотеки, чем заучивать номера.

## 3. Архитектура и запуск

Архитектуру удобно описать как **MVVM** (Model–View–ViewModel). Это разделение обязанностей между классами одного модуля. Чтобы запомнить, как они связаны, проследи за одной отметкой.

```text
Пользователь смахнул карточку
  ↓  CardsScreen передаёт ответ
HabitViewModel.record() проверяет дату и собирает DailyEntry
  ↓  HabitStore.record() применяет правила
HabitDao.insertEntry() записывает строку в SQLite через Room
  ↓  observeHabits() передаёт обновлённый список
HabitUiState заново определяет очередь карточек
  ↓  Compose получает новое состояние
На экране следующая карточка или итог дня
```

- **View** — функции Compose из `ui/`. Показывают текущее состояние и сообщают о действиях. Например, `CardsScreen()` передаёт ответ в `model.record()`.
- **ViewModel** — `HabitViewModel`. Определяет, что делать при ответе, проверяет дату, управляет черновиками и запускает сохранение.
- **Model** — модели и правила из `data/`. `HabitStore` выполняет роль репозитория для привычек. Он объединяет операции с базой, например запись ответа и проверку достижения. `HabitDao` задаёт отдельные запросы. `PreferenceStore` работает с настройками.

[MainActivity.onCreate(), строки 55–87](app/src/main/java/com/messenger/heyhabit/MainActivity.kt#L55) запускает Compose через `setContent` и передаёт модель в `HeyHabitApp()`. Свойство `model` объявлено через `by viewModels()`. Android привязывает его к жизненному циклу Activity. Объект модели может пережить пересоздание экрана при смене конфигурации. После завершения процесса состояние в памяти теряется.

В [HabitViewModel.kt, строки 65–77](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L65) модель создаёт свои хранилища и собирает данные.

```kotlin
val state = combine(store.habits, preferences.settings, session, busy, store.milestones, ::HabitUiState)
    .stateIn(viewModelScope, SharingStarted.Eagerly, null)
```

- **Flow** — поток значений. По запросу `observeHabits()` Room может прислать сначала один список, а после сохранения — обновлённый.
- **combine** берёт последние значения пяти источников. Когда любой из них меняется, получается новый `HabitUiState`. Запись `::HabitUiState` передаёт ссылку на конструктор.
- **stateIn** превращает результат в `StateFlow`, у которого есть текущее значение. Пока данные загружаются, оно равно `null`.
- В [HeyHabitApp.kt, строки 76–87](app/src/main/java/com/messenger/heyhabit/ui/HeyHabitApp.kt#L76) строка `val state by model.state.collectAsStateWithLifecycle()` связывает данные с экраном. Во время начальной загрузки виден индикатор. Дальше Compose повторно выполняет те части интерфейса, которые зависят от изменившегося состояния. Это называется **рекомпозицией**.

**Зачем нужны корутины.** Метод [change()](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L239) запускает действие в `viewModelScope.launch`. Операции `suspend` могут приостанавливаться на время ожидания. Работа с файлами явно перенесена в `Dispatchers.IO`. Само слово `suspend` не создаёт новый поток. Флаг `busy` через `compareAndSet` предотвращает одновременный запуск двух изменений. При ошибке появляется сообщение, а `finally` снимает блокировку.

## 4. Как устроена навигация

В [HeyHabitApp.kt, строки 64–66](app/src/main/java/com/messenger/heyhabit/ui/HeyHabitApp.kt#L64) есть перечисления `Tab` и `Destination`. В [AppContent(), строки 123–145](app/src/main/java/com/messenger/heyhabit/ui/HeyHabitApp.kt#L123) сохраняются вкладка, экран, идентификатор привычки и страница виджетов. `rememberSaveable` помогает восстановить эти небольшие значения при пересоздании экрана Android.

- `Tab` отвечает на вопрос «В каком разделе я нахожусь?» Варианты — меню, главная и профиль.
- `Destination` определяет, что сейчас открыто, например сведения о привычке, редактор, настройки или справка.
- `HomeMode` определяет, как выглядит главная. В [HomeScreen()](app/src/main/java/com/messenger/heyhabit/ui/HomeControls.kt#L64) оператор `when` выбирает `CardsScreen()` или `WidgetsScreen()`.

**Маршрут для показа.** Нажимаю на плитку → обработчик `onOpen` сохраняет `habitId` и ставит `Destination.HABIT` → `AppContent()` находит привычку по номеру → `HabitDetails()` получает её вместе с отметками. При выборе редактирования поверх деталей появляется `HabitEditor()`. Кнопка «Назад» сначала закрывает редактор и возвращает к деталям, затем к вкладке.

Переходы выполняет [AnimatedContent](app/src/main/java/com/messenger/heyhabit/ui/HeyHabitApp.kt#L172), формы выводит [ModalOverlay](app/src/main/java/com/messenger/heyhabit/ui/HeyHabitApp.kt#L241), системную кнопку обрабатывает `BackHandler`. Здесь нет `NavController` и отдельной Activity для каждого экрана. Для небольшого набора переходов достаточно нескольких переменных. Если появятся сложные цепочки переходов или открытие экранов по ссылке, стоит рассмотреть Navigation Compose.

## 5. Что происходит от создания до первого свайпа

### Создание и редактирование

1. В [HabitEditor(), строки 85–94 и 128](app/src/main/java/com/messenger/heyhabit/ui/HabitEditor.kt#L85) форма хранит название, цвет, значок, цель и выбор фотографии. Название ограничено 80 символами. Пустое имя или одни пробелы не позволяют сохранить форму.
2. [Кнопка создания, строки 187–196](app/src/main/java/com/messenger/heyhabit/ui/HabitEditor.kt#L187) вызывает `model.saveHabit()`. Объект `HabitDraft` собирает введённые значения. Фотография передаётся отдельно.
3. [HabitViewModel.saveHabit()](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L145) обновляет дату, готовит фотографию и вызывает [HabitStore.save()](app/src/main/java/com/messenger/heyhabit/data/HabitDatabase.kt#L113).
4. Если `id == null`, выбирается первое свободное место для плитки высотой в одну строку и шириной в две колонки. `insertHabit()` добавляет строку, а база назначает номер. При редактировании `updateHabit()` меняет строку с тем же номером и сохраняет исходную дату создания и расположение.
5. Room сообщает об изменении. У новой привычки ещё нет ответа за сегодня, поэтому она попадает в очередь. Если вручную выбран режим виджетов, на карточки можно переключиться вверху.

### Как формируется очередь

В [HabitUiState, строки 54–60](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L54) есть три списка. Представь, что на сегодня запланированы чтение, прогулка и зарядка.

| Список | Правило | Пример после ответа за чтение и пропуска прогулки |
|---|---|---|
| `due` | Все привычки, созданные не позже сегодняшнего дня | Чтение, прогулка, зарядка |
| `pending` | Из них те, у которых сегодня ещё нет ответа | Прогулка, зарядка |
| `deck` | Очередь для показа с исключением временно отложенных | Зарядка |

На счётчике будет **1 из 3** независимо от того, был ли ответ за чтение успешным. [DeckControls()](app/src/main/java/com/messenger/heyhabit/ui/CardsScreen.kt#L189) считает число ответов как `due.size - pending.size`. Отсюда следует важная тонкость. Надпись «Все привычки отмечены» означает, что пользователь ответил на все вопросы.

Если режим ещё не выбран, наличие привычек без ответа открывает карточки, а пустая очередь `pending` — виджеты. При записи первого ответа [record(), строки 109–112](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L109) закрепляет режим карточек, чтобы после последнего ответа показать итог и кнопку отмены.

### Как работает свайп

[SwipeDeck(), строки 208–252](app/src/main/java/com/messenger/heyhabit/ui/CardsScreen.kt#L208) накапливает горизонтальное смещение `offset`. Порог равен 21 % ширины карточки с минимумом в один пиксель. Например, для ширины 1000 пикселей достаточно 210. При отпускании пальца выполняется строка из исходника.

```kotlin
animateCard(if (abs(offset) >= swipeThreshold) offset > 0 else null, fromSwipe = true)
```

Сначала проверяется расстояние независимо от направления. Если порог пройден, выражение `offset > 0` даёт `true` для движения вправо и `false` для движения влево. Короткий жест даёт `null`, карточка возвращается на место. Кнопки «Да» и «Нет» используют тот же обработчик ответа. При неудачном сохранении положение восстанавливается.

### Как ответ попадает в базу и возвращается на экран

1. [CardsScreen(), строки 96–106](app/src/main/java/com/messenger/heyhabit/ui/CardsScreen.kt#L96) показывает до двух карточек для анимации. `onRecord` передаёт в модель номер верхней привычки, дату, ответ и функцию обратного вызова.
2. [HabitViewModel.record(), строки 101–126](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L101) сверяет дату карточки с текущим днём. Черновик комментария лежит в `session.drafts` под номером привычки. Модель создаёт объект.

```kotlin
val entry = DailyEntry(id, day.toEpochDay(), answer, current.drafts[id].orEmpty().trim())
```

3. [HabitStore.record(), строки 151–158](app/src/main/java/com/messenger/heyhabit/data/HabitDatabase.kt#L151) ищет привычку. Если она существует, дата допустима и запись добавлена, метод при совпадении с целью проверяет достижение. Всё выполняется в `withTransaction`. При исключении изменения в рамках этой транзакции откатываются вместе.
4. [HabitDao.observeHabits()](app/src/main/java/com/messenger/heyhabit/data/HabitDatabase.kt#L22) передаёт обновлённый список. [pendingOn()](app/src/main/java/com/messenger/heyhabit/data/Habit.kt#L105) оставляет только привычки без отметки на указанную дату. Поэтому отвеченная карточка исчезает из очереди, сама привычка остаётся в базе.
5. Модель запоминает последнюю запись для отмены. Если получено достижение, [announceMilestone()](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L177) передаёт короткое сообщение в `SharedFlow` и событие для системного уведомления через `Channel`. Постоянная история достижений хранится в Room.

### Пропуск, отмена и исправление

- [defer() и revisitDeferred()](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L86) добавляют номер в набор отложенных или очищают этот набор. Черновик заметки сохраняется в текущей сессии.
- [undo()](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L128) позволяет отменить последнюю отметку из карточек. [HabitStore.undo()](app/src/main/java/com/messenger/heyhabit/data/HabitDatabase.kt#L160) проверяет совпадение записи с сохранённой копией. Это защищает уже исправленный ответ. При успешной отмене карточка становится первой, комментарий возвращается в черновик.
- [HabitDetails()](app/src/main/java/com/messenger/heyhabit/ui/HabitDetails.kt#L105) выводит сегодня и имеющиеся записи за другие даты в `LazyColumn`. В [HabitHistoryRow()](app/src/main/java/com/messenger/heyhabit/ui/HabitHistory.kt#L115) нажатие на дату открывает выбор ответа. Нажатие на комментарий существующей отметки позволяет его исправить. Свайп влево открывает удаление с подтверждением. Здесь нет календаря, в котором можно выбрать любой пропущенный прошлый день.
- [HabitViewModel.editEntry()](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L165) отклоняет будущие даты. [HabitStore.editEntry()](app/src/main/java/com/messenger/heyhabit/data/HabitDatabase.kt#L166) исключает дни до создания. `@Upsert` вставляет или обновляет запись. Значение `answer == null` в этом методе означает удаление. В самой таблице поле `answer` всегда заполнено.

## 6. Что и где хранится

### Данные за много дней

[HabitDatabase.get()](app/src/main/java/com/messenger/heyhabit/data/HabitDatabase.kt#L95) открывает локальную базу SQLite `heyhabit.db` через Room. При повторном запросе используется уже созданный экземпляр. `@Volatile` и `synchronized` защищают создание экземпляра при обращении из нескольких потоков.

| Таблица | Первичный ключ | Содержимое |
|---|---|---|
| [habits](app/src/main/java/com/messenger/heyhabit/data/Habit.kt#L20) | `id` | Одна строка на привычку. Название, оформление, имя файла, целевой ответ, дата создания, размеры и положение плитки. |
| [daily_entries](app/src/main/java/com/messenger/heyhabit/data/Habit.kt#L34) | `habitId + day` | Одна отметка привычки на дату, ответ и заметка. |
| [habit_milestones](app/src/main/java/com/messenger/heyhabit/data/Habit.kt#L72) | `habitId + days` | Достигнутый рубеж и момент достижения `reachedAt`. |

У одной привычки может быть много отметок и много достижений. `habitId` — внешний ключ, который связывает каждую дочернюю строку с `habits.id`. `onDelete = ForeignKey.CASCADE` удаляет при удалении привычки и её отметки, и достижения. Удаление одной отметки не удаляет привычку.

**Как прочитать аннотации.** `@Entity` описывает таблицу. `@Embedded(prefix = "widget_")` раскладывает объект `WidgetPosition` по четырём столбцам строки привычки. `@Relation` в [HabitWithEntries](app/src/main/java/com/messenger/heyhabit/data/Habit.kt#L53) собирает привычку с её списком ответов. У этой модели нет отдельной таблицы. `@Dao` обозначает интерфейс доступа к данным, `@Query` задаёт SQL-запрос.

**Откуда защита от дублей.** Две разные привычки могут иметь отметки за одну дату. У одной привычки могут быть отметки за разные даты. Две одинаковые пары `(habitId, day)` недопустимы. В [HabitDao, строки 41–45](app/src/main/java/com/messenger/heyhabit/data/HabitDatabase.kt#L41) это сочетается с двумя разными способами записи.

```kotlin
@Insert(onConflict = OnConflictStrategy.IGNORE)
suspend fun insertEntry(entry: DailyEntry): Long

@Upsert
suspend fun saveEntry(entry: DailyEntry)
```

Первая операция игнорирует повторную попытку вставки, метод проверяет результат `-1L`. Вторую используют, когда пользователь явно исправляет историю.

**Обновление схемы.** [HabitMilestonesMigration, строки 77–89](app/src/main/java/com/messenger/heyhabit/data/HabitDatabase.kt#L77) обновляет версию 1 до 2 командой `CREATE TABLE habit_milestones`. Старые привычки и ответы остаются. Старые ответы учитываются в прогрессе, автоматического заполнения прошлых наград эта миграция не делает.

### Настройки, фотографии и память

| Где | Что находится | Почему так |
|---|---|---|
| [Preferences DataStore](app/src/main/java/com/messenger/heyhabit/data/Preferences.kt#L23) | Тема, имя, имя файла аватара, кадрирование, минута напоминания и последний день отправки | Небольшие значения удобно получать по ключу. |
| [LocalMedia.save()](app/src/main/java/com/messenger/heyhabit/data/LocalMedia.kt#L17) | В каталоге `filesDir/photos` лежат JPEG с уникальными именами | В Room и DataStore достаточно хранить имя соответствующего файла. Длинная сторона ограничена 1280 пикселями, качество JPEG — 90. |
| [DailySession](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L38) в памяти | Дата, режим, отложенные карточки, черновики, последняя запись и номер для возврата | Эти данные относятся к текущей сессии. Новая сессия начинает работу с чистой очередью отложенных. |
| [MainActivity.getPreferences()](app/src/main/java/com/messenger/heyhabit/MainActivity.kt#L94) | Один служебный флаг запроса разрешения на уведомления | Помогает не показывать автоматический запрос при каждом достижении. |

Для [выбора фотографии](app/src/main/java/com/messenger/heyhabit/ui/HabitEditor.kt#L271) используется системный `PickVisualMedia`. В [withPhoto()](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L228) при ошибке сохранения данных удаляется новый файл, а после успешной замены — старый. При удалении привычки [deleteHabit()](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L183) отдельно очищает фотографию. Каскад базы действует только на строки.

У HeyHabit нет собственной серверной синхронизации, авторизации и обязательного подключения к интернету. В манифесте разрешён системный механизм резервного копирования Android (`allowBackup="true"`). Эти возможности стоит различать.

## 7. Статистика, цели и смена дня

В [Habit.kt, строки 89–100](app/src/main/java/com/messenger/heyhabit/data/Habit.kt#L89) функция `HabitWithEntries.progress()` выбирает ответы, совпавшие с целевым, и сортирует номера дней по возрастанию.

```kotlin
val matchingDays = entries.filter { it.answer == habit.targetAnswer }.map { it.day }.sorted()
```

Например, для чтения засчитывается «Да». Пользователь ответил так за шесть дней.

| День | 1 | 2 | 3 | 4 | 5 | 6 |
|---|---|---|---|---|---|---|
| Ответ | Да | Да | Нет | Да | Да | Да |
| Длина серии на эту дату | 1 | 2 | 0 | 1 | 2 | 3 |

- **Попыток 6.** [HabitDetails(), строка 181](app/src/main/java/com/messenger/heyhabit/ui/HabitDetails.kt#L181) передаёт `record.entries.size`, то есть все сохранённые ответы.
- **Зачётных дней 5.** Выбраны даты 1, 2, 4, 5, 6.
- **Лучшая серия 3.** Для каждой зачётной даты проверяется, был ли предыдущий зачётный день ровно вчера. Если да, счётчик растёт. Иначе начинается с единицы. В `best` сохраняется максимум.
- **Прогресс 5 из 7.** При двух следующих успешных ответах будет достигнута первая цель. Если бы в третий день ответа не было, попыток стало бы 5, а число успехов и лучшая серия остались бы такими же.

[HabitProgress, строки 65–69](app/src/main/java/com/messenger/heyhabit/data/Habit.kt#L65) выбирает первый рубеж больше текущей суммы. Последовательность — **7, 14, 30, 60, 90, 180, 365**. Успехи могут идти с перерывами. На седьмом зачётном дне следующая цель равна 14, на экране будет 7 из 14. С 365 дней остаётся общий счётчик. [ProgressRing()](app/src/main/java/com/messenger/heyhabit/ui/Style.kt#L241) рисует дугу на `Canvas` по доле `days / goalDays`.

**Почему достижение не дублируется.** [saveReachedMilestone()](app/src/main/java/com/messenger/heyhabit/data/HabitDatabase.kt#L179) вызывает `countGoalDays()`, проверяет попадание в список рубежей и пытается добавить запись. Составной ключ запрещает второй одинаковый рубеж той же привычки. Если отменить седьмой ответ, останется 6 зачётных дней, но факт получения награды сохранится. После нового седьмого ответа повторного уведомления об этой цели не будет.

**Как наступает новый день.** `LocalDate.now()` берёт локальную дату, `toEpochDay()` переводит её в целое число дней от 1 января 1970 года. У соседних дат разница равна единице. [MainActivity](app/src/main/java/com/messenger/heyhabit/MainActivity.kt#L65) слушает события смены даты, времени и часового пояса. При возврате в приложение [onResume()](app/src/main/java/com/messenger/heyhabit/MainActivity.kt#L142) тоже запускает [refreshDate()](app/src/main/java/com/messenger/heyhabit/HabitViewModel.kt#L79). Если дата сменилась, создаётся новая `DailySession`. Старые ответы остаются в истории. Заранее добавлять пустые записи на каждый день не требуется.

## 8. Остальные функции, которые стоит показать

### Перемещение виджетов

Это плитки внутри HeyHabit. [WidgetsScreen()](app/src/main/java/com/messenger/heyhabit/ui/WidgetsScreen.kt#L123) группирует привычки по страницам и показывает их в `HorizontalPager`. Нажатие открывает подробности. После удержания можно сдвинуть плитку, более длительное удержание без движения включает изменение размера.

[WidgetLayout.kt](app/src/main/java/com/messenger/heyhabit/data/WidgetLayout.kt#L5) задаёт сетку из 6 строк и 4 столбцов, размеры в строках и столбцах — 1×1, 1×2, 2×1, 2×2 и 2×4. `firstAvailable()` перебирает страницы, строки и столбцы. `fits()` проверяет границы и пересечение прямоугольников на одной странице. Соседним плиткам можно касаться краями.

В [WidgetGestures.kt](app/src/main/java/com/messenger/heyhabit/ui/WidgetGestures.kt#L66) `destination()` переводит положение пальца в координаты ячейки, `snap()` выбирает ближайший допустимый размер. Перед записью [HabitStore.placeWidget()](app/src/main/java/com/messenger/heyhabit/data/HabitDatabase.kt#L201) ещё раз проверяет начальное положение и свободное место. Это защищает от сохранения устаревшей позиции.

### Профиль и тема

В [ProfileEditor()](app/src/main/java/com/messenger/heyhabit/ui/AccountScreens.kt#L135) задаются имя и фотография. [AvatarCropDialog()](app/src/main/java/com/messenger/heyhabit/ui/ProfilePhoto.kt#L127) позволяет выбрать область, [AvatarCrop.rectangle()](app/src/main/java/com/messenger/heyhabit/data/AvatarCrop.kt#L24) вычисляет квадрат внутри изображения. В настройках сохраняются относительные координаты центра и масштаб. Поэтому обрезку можно воспроизвести на другой копии фотографии.

В [SettingsScreen()](app/src/main/java/com/messenger/heyhabit/ui/AccountScreens.kt#L190) есть шесть оформлений и системный режим. [HeyHabitTheme()](app/src/main/java/com/messenger/heyhabit/ui/Theme.kt#L203) выбирает палитру и передаёт её компонентам через `CompositionLocalProvider`. [ReferenceScale](app/src/main/java/com/messenger/heyhabit/ui/ReferenceLayout.kt#L26) переводит координаты исходного макета 1220 × 2700 в размеры элементов на данном телефоне. [HeyHabitApp()](app/src/main/java/com/messenger/heyhabit/ui/HeyHabitApp.kt#L88) учитывает доступную ширину, высоту и отступы системных панелей.

[sharePlainText()](app/src/main/java/com/messenger/heyhabit/ui/AccountScreens.kt#L82) вызывает системное меню отправки через `Intent.ACTION_SEND`. «Пригласить» отправляет текст с названием привычки. Общей базы друзей или совместного ведения привычек в этой версии нет.

### Уведомления

**Достижение.** При получении нового рубежа [MainActivity.onMilestone()](app/src/main/java/com/messenger/heyhabit/MainActivity.kt#L90) проверяет разрешение и вызывает [HabitNotifications.show()](app/src/main/java/com/messenger/heyhabit/HabitNotifications.kt#L28). Внутри приложения история достижений доступна по колокольчику в [DailyStatusPanel()](app/src/main/java/com/messenger/heyhabit/ui/HomeControls.kt#L126).

**Общее напоминание.** В профиле [DailyReminderSection()](app/src/main/java/com/messenger/heyhabit/ui/DailyReminderSection.kt#L53) проверяет часы и минуты. Время 20:30 хранится как 1230 минут от начала суток, `null` отключает напоминание. При первом открытии редактор предлагает 20:00. Само напоминание по умолчанию выключено.

1. [nextDailyReminder()](app/src/main/java/com/messenger/heyhabit/DailyReminderAlarm.kt#L25) вычисляет ближайшее подходящее время в текущем часовом поясе. Если сегодня уже отправляли напоминание или время наступило, выбирается завтра.
2. [schedule()](app/src/main/java/com/messenger/heyhabit/DailyReminderAlarm.kt#L71) передаёт Android сигнал через `AlarmManager` и `PendingIntent`. Если доступно точное планирование, вызывается `setExactAndAllowWhileIdle()`. Иначе используется `setAndAllowWhileIdle()`, возможна задержка.
3. [DailyReminderReceiver.onReceive()](app/src/main/java/com/messenger/heyhabit/DailyReminderAlarm.kt#L102) получает сигнал и запускает `refresh()`. Проверяются дата, время, актуальность настройки и отсутствие повторной отправки. [showDailyReminder()](app/src/main/java/com/messenger/heyhabit/HabitNotifications.kt#L54) проверяет доступность уведомлений. После успешного показа запоминается день отправки, планируется следующий сигнал.
4. [Манифест](app/src/main/AndroidManifest.xml#L30) перечисляет также перезагрузку устройства, обновление приложения, смену времени и часового пояса. Получатель восстанавливает расписание при этих событиях.

Время задаётся одно для всего приложения. В `DailyReminderAlarm.refresh()` нет запроса, остались ли карточки без ответов. Уведомление может прийти и после всех отметок. Это понятный пример будущего улучшения.

## 9. Проверка и план демонстрации

### Что проверено

Команда `.\gradlew.bat --offline :app:testDebugUnitTest --rerun` успешно выполнила 14 локальных тестов. Из них 13 относятся к функциям приложения, ещё один — стандартная проверка сложения из шаблона.

| Класс | Что проверяет |
|---|---|
| [GoalProgressTest](app/src/test/java/com/messenger/heyhabit/GoalProgressTest.kt#L8) | Переход на следующий рубеж и поведение после 365 дней. |
| [WidgetLayoutTest](app/src/test/java/com/messenger/heyhabit/WidgetLayoutTest.kt#L15) | Переполнение страницы, границы, пересечения, предварительный показ и изменение размера. |
| [DailyReminderAlarmTest](app/src/test/java/com/messenger/heyhabit/DailyReminderAlarmTest.kt#L7) | Выбор следующего времени, повторная отправка за день и переход на летнее время. |
| [AvatarCropTest](app/src/test/java/com/messenger/heyhabit/AvatarCropTest.kt#L8) | Масштаб, обрезка по краям и перенос пропорций на другое разрешение. |
| [HabitPersistenceTest](app/src/androidTest/java/com/messenger/heyhabit/HabitPersistenceTest.kt#L30) | Отдельные тесты на Android для повторного открытия Room, сохранения позиции, смены дня, отмены, миграции и уникальности достижений. В текущий запуск локальных тестов они не входят. |

Дополнительно при подготовке конспекта проверены скомпилированные `progress()` и `pendingOn()`. Для семи дней у каждого дня три состояния — «Да», «Нет», без ответа. У цели два варианта. Всего проверено 2 × 3⁷ = 4 374 комбинации. Число зачётных дней, лучшая серия, следующая цель и наличие привычки в очереди на седьмой день совпали с ожидаемыми значениями. Это разовая проверка, отдельно в проект она не добавлена.

### Что показать за две минуты

1. **Создай** тестовую привычку. На главной выбери режим виджетов и нажми [«+ Привычка»](app/src/main/java/com/messenger/heyhabit/ui/WidgetsScreen.kt#L464). Введи «Пил газировку?» и выбери «Нет» как хороший ответ. Для короткой демонстрации удобнее отдельный эмулятор с одной привычкой.
2. **Покажи отличие пропуска от ответа.** Переключись на карточки вверху слева. На тестовой карточке нажми «Пропустить». Когда больше нет активных карточек, нажми «Вернуться к пропущенным».
3. **Сохрани** комментарий «Выбрал воду» свайпом влево. Открой виджет. В статистике один зачётный день и одна попытка. В истории при этом стоит крестик, обозначающий буквальный ответ «Нет».
4. **Измени** ответ нажатием на дату. После выбора «Да» попытка останется, зачётных дней станет ноль. Верни «Нет». Объясни, почему второй строки не появилось.
5. **Перемести** плитку и покажи выбор темы в настройках. Объясни, что позиция хранится в Room, а выбранная тема — в DataStore.
6. **Открой код** на [строке 90 Habit.kt](app/src/main/java/com/messenger/heyhabit/data/Habit.kt#L90) и покажи `it.answer == habit.targetAnswer`. Это короткая проверка, объясняющая весь эксперимент.

### Что можно улучшить

- Перед отправкой общего напоминания вызывать уже существующий [HabitDao.hasPending()](app/src/main/java/com/messenger/heyhabit/data/HabitDatabase.kt#L66), чтобы не беспокоить пользователя после всех ответов.
- Для многолетней истории загружать записи частями. Сейчас `observeHabits()` читает привычки вместе с отметками, а `progress()` сортирует зачётные даты в памяти. Сначала стоит измерить время при большой истории.
- Добавить автоматические проверки интерфейса для свайпа, возврата пропущенной карточки и редактирования истории. Наличие зависимости Espresso само по себе не доказывает покрытие этих сценариев.
- Продумать изменение цели. Сейчас `targetAnswer` у привычки один, поэтому после его смены старые ответы оцениваются по новому правилу. Если нужно сохранить прежнюю трактовку, можно хранить правило для каждой отметки или историю изменения цели.

## 10. Репетиция · 25 вопросов преподавателя

В режиме предпросмотра Markdown раскрой ответ после того, как попробуешь сформулировать его самостоятельно. В сильном ответе есть конкретное действие, правило и пример из кода.

<details>
<summary><strong>1. Какую задачу решает HeyHabit?</strong></summary>

Помогает ежедневно фиксировать действия и видеть прогресс. Для полезной привычки можно засчитывать «Да», а для отказа от нежелательного действия — «Нет».

</details>

<details>
<summary><strong>2. С чего начинается работа приложения?</strong></summary>

Android запускает MainActivity, указанную в манифесте. В onCreate() через setContent вызывается HeyHabitApp(). Он получает состояние от HabitViewModel и показывает нужный экран.

</details>

<details>
<summary><strong>3. Почему вы называете архитектуру MVVM?</strong></summary>

Функции Compose отвечают за отображение, HabitViewModel принимает действия и готовит состояние, классы data хранят данные и реализуют правила. Например, карточка сообщает об ответе, а транзакцию выполняет HabitStore.

</details>

<details>
<summary><strong>4. Чем Compose отличается от привычной XML-разметки?</strong></summary>

В Compose я описываю, что показать при данном состоянии. Например, пока данные загружаются, виден индикатор. Когда состояние получено, Compose показывает содержимое. Для экранов отдельные XML-макеты здесь не нужны.

</details>

<details>
<summary><strong>5. Зачем нужна ViewModel, если есть база?</strong></summary>

База хранит долгосрочные факты. ViewModel соединяет их с данными текущей сессии, например с отложенными карточками. При пересоздании экрана это состояние может сохраниться, после завершения процесса остаются данные на диске.

</details>

<details>
<summary><strong>6. Чем Flow отличается от StateFlow?</strong></summary>

Flow позволяет получать значения со временем. StateFlow дополнительно имеет доступное текущее значение. В проекте запросы Room дают Flow, а stateIn превращает объединённые данные в состояние экрана.

</details>

<details>
<summary><strong>7. Как экран узнаёт об изменении базы?</strong></summary>

observeHabits() возвращает Flow. Room сообщает об изменении, combine формирует обновлённый HabitUiState, а collectAsStateWithLifecycle() передаёт состояние Compose.

</details>

<details>
<summary><strong>8. Почему используются Room и DataStore одновременно?</strong></summary>

У привычки много ответов и достижений. Для них нужны связи, ограничения и запросы, поэтому используется Room поверх SQLite. Для темы и времени напоминания достаточно нескольких ключей DataStore.

</details>

<details>
<summary><strong>9. Что такое DAO и зачем KSP?</strong></summary>

DAO — интерфейс с методами доступа к базе. Например, countGoalDays() задаёт SQL-запрос подсчёта ответов. Компилятор Room через KSP генерирует реализацию таких методов при сборке.

</details>

<details>
<summary><strong>10. Как данные защищены от двойного нажатия?</strong></summary>

Экран проверяет занятость и анимацию. change() разрешает только одно изменение за раз. Даже если повторный запрос попадёт в базу, ключ из номера привычки и дня вместе с IGNORE не даст создать дубль.

</details>

<details>
<summary><strong>11. Чем транзакция отличается от блокировки кнопки?</strong></summary>

Блокировка уменьшает риск повторного запуска на экране. Транзакция объединяет операции с базой в одно целое. При сбое в середине транзакции база может откатить незавершённое изменение.

</details>

<details>
<summary><strong>12. Почему дата представлена числом?</strong></summary>

Отметка относится к календарному дню. LocalDate.toEpochDay() даёт один номер для всего дня и позволяет легко проверить, что две даты соседние. Точное время отдельно нужно для уведомлений и порядка достижений.

</details>

<details>
<summary><strong>13. Чем пропуск отличается от «Нет»?</strong></summary>

При пропуске номер временно попадает в deferred. Строки в daily_entries нет. Ответ «Нет» создаёт запись, увеличивает число попыток и может быть успешным.

</details>

<details>
<summary><strong>14. Семь зачётных дней должны идти подряд?</strong></summary>

Нет. Для рубежа важна сумма зачётных дней. Соседство дат требуется для лучшей серии. Например, успехи в понедельник, вторник и четверг дают три дня и серию два.

</details>

<details>
<summary><strong>15. Что произойдёт при отмене седьмой отметки?</strong></summary>

Прогресс станет 6 из 7. Запись о достигнутом рубеже останется. Уникальность пары habitId и days не позволит снова выдать то же достижение.

</details>

<details>
<summary><strong>16. Можно ли отменить несколько действий подряд?</strong></summary>

Быстрая отмена хранит одну последнюю отметку с карточек. Ранее сохранённые ответы можно исправлять через историю. При отмене метод проверяет, совпадает ли строка с исходной записью.

</details>

<details>
<summary><strong>17. Почему в Habit есть targetDays и question, если их нет в форме?</strong></summary>

Эти поля есть в схеме. Для новой привычки save() записывает пустой question и первый рубеж в targetDays. Текущая форма задаёт название и targetAnswer, а следующую цель считает HabitProgress по списку рубежей.

</details>

<details>
<summary><strong>18. Что случится при удалении привычки?</strong></summary>

После подтверждения удаляется родительская строка. Внешние ключи с CASCADE удаляют связанные отметки и достижения. Фотографию отдельно удаляет LocalMedia.

</details>

<details>
<summary><strong>19. Зачем нужна миграция?</strong></summary>

Чтобы добавить новую структуру без потери старой истории. Миграция 1 → 2 создаёт таблицу достижений. Существующие отметки остаются и учитываются при подсчёте.

</details>

<details>
<summary><strong>20. Как работает переход между экранами без NavController?</strong></summary>

В AppContent() меняются значения tab, destination и habitId. Compose показывает подходящую функцию. BackHandler описывает возврат, например из редактирования к деталям привычки.

</details>

<details>
<summary><strong>21. Как предотвращается наложение виджетов?</strong></summary>

fits() проверяет границы сетки и пересечения на той же странице. Проверка выполняется и при выборе позиции, и в хранилище перед записью. Виджеты находятся внутри приложения.

</details>

<details>
<summary><strong>22. Сработает ли напоминание, когда экран закрыт?</strong></summary>

Приложение передаёт сигнал системному AlarmManager. Его получает BroadcastReceiver. Показ зависит от разрешений на уведомления, а без точного планирования возможна задержка.

</details>

<details>
<summary><strong>23. Есть ли сервер, аккаунты и совместные привычки?</strong></summary>

Данные и профиль локальные. Для основных действий сеть не нужна. Функция «Пригласить» передаёт текст системному меню отправки. Собственной серверной синхронизации нет.

</details>

<details>
<summary><strong>24. Что проверяют тесты и где границы проверки?</strong></summary>

Локальные тесты охватывают цели, виджеты, вычисление времени и кадрирование. Для Room предусмотрены отдельные проверки на Android. В ходе подготовки прошли локальные тесты. Полный сценарий с реальными жестами и уведомлениями требует проверки на устройстве.

</details>

<details>
<summary><strong>25. Какое улучшение вы сделали бы первым?</strong></summary>

Я бы проверял наличие неотмеченных привычек перед напоминанием. В HabitDao уже есть hasPending(day), поэтому можно использовать готовый запрос и проверить два случая — остались карточки и все ответы уже даны.

</details>

## 11. Речь для защиты · примерно одна минута

Здравствуйте! Я разработал HeyHabit — Android-приложение для отслеживания привычек. Мне хотелось, чтобы ежедневная отметка занимала одно движение, а пользователь мог сам решить, какой ответ считать успехом.

Покажу это на примере. Для привычки «Пил газировку?» я выбираю целевой ответ «Нет». Если сегодня я выбрал воду, достаточно смахнуть карточку влево. В истории появится ответ «Нет», а в статистике прибавится один успешный день.

Приложение написано на Kotlin. Интерфейс я реализовал на Jetpack Compose. За обработку действий отвечает ViewModel. Привычки и историю я храню на устройстве в базе Room. Каждую отметку определяют номер привычки и дата. Благодаря этому за день нельзя случайно записать два ответа на один вопрос.

После сохранения интерфейс получает обновлённые данные. Пользователь сразу видит результат, может исправить ответ и посмотреть лучшую серию. Основные функции доступны без интернета.

В дальнейшем я бы улучшил напоминания, чтобы они приходили только тогда, когда остались привычки без отметки. Спасибо за внимание!
