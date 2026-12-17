
# Лабораторна робота №1

## Варіант 11 — Аптека

### Мета роботи
Створити консольну Java-програму для читання,
перевірки та обробки даних із CSV-файлу.

### Використані технології
- Java 21
- Visual Studio Code
- CSV (UTF-8)

### Структура проєкту
- src/Main.java — вихідний код програми
- data/input.csv — вхідні дані
- out/report.txt — файл результатів

### Формат вхідних даних
Кожен рядок містить п'ять полів:

name;form;price;daysToExpire;prescription

Приклад:
Парацетамол;Таблетки;45.50;300;false

Поля розділяються символом крапки з комою (;).
Дробові числа записуються через крапку.

### Компіляція
javac -encoding UTF-8 -d out src/Main.java

### Запуск
java -cp out src.Main

### Довідка
java -cp out src.Main --help

### Власний вхідний та вихідний файл
java -cp out src.Main --input data/input.csv --output out/test.txt

### Обчислювані показники
1. Кількість коректних записів.
2. Середня ціна препаратів.
3. Мінімальна кількість днів до завершення терміну придатності.
4. Кількість рецептурних препаратів.

### Перевірка даних
Програма перевіряє кількість полів, порожні значення,
правильність чисел, невід'ємність ціни та кількості днів,
а також значення true/false.

Некоректні записи пропускаються із повідомленням
про номер рядка та причину помилки.

### Результат для прикладу
Кількість коректних записів: 6
Середня ціна: 95.17 грн
Мінімум днів до завершення терміну: 30
Рецептурних препаратів: 2

Результати виводяться в консоль та записуються
у файл out/report.txt.

## Додаткові перевірки

Програму перевірено на таких випадках:
- шість коректних записів;
- некоректна від'ємна ціна;
- нечислове значення ціни;
- неправильне значення prescription;
- порожній вхідний файл.

Усі виконані перевірки пройдено успішно.

## Перевірка перед здачею

Проведено перевірку структури проєкту,
Java-коду, тестових даних та документації.

---

## Лабораторна робота №2

**Тема:** Класи, record і інкапсуляція в Java-проєкті  
**Варіант:** 11 — «Аптека»  
**Рівень:** 1

### Мета роботи

Рефакторинг програми лабораторної роботи №1 із використанням об'єктно-орієнтованого підходу, інкапсуляції, класів Java та record.

### Структура програми

- `src/Main.java` — головний клас, читання файлу, обчислення статистики та формування звіту.
- `src/Medicine.java` — клас лікарського препарату з приватними незмінними полями, конструктором, валідацією, геттерами, `fromCsv()` і `toString()`.
- `src/ExpiryPrescription.java` — допоміжний незмінний record для терміну придатності та рецептурності.
- `src/MedicineTest.java` — 10 програмних перевірок.
- `data/input.csv` — коректні вхідні дані.
- `data/errors.csv` — дані з помилками.
- `data/empty.csv` — порожній набір даних.

### Компіляція

```powershell
javac -encoding UTF-8 -d out src/Main.java src/Medicine.java src/ExpiryPrescription.java src/MedicineTest.java
```

### Запуск

```powershell
java -cp out src.Main
```

### Запуск перевірок

```powershell
java -cp out src.MedicineTest
```

### Результати

Для стандартного файлу `input.csv`:

- Коректних записів: 6.
- Середня ціна: 95.17 грн.
- Мінімум днів до завершення терміну: 30.
- Рецептурних препаратів: 2.

Програма зберігає результати лабораторної №1 після переходу до об'єктної моделі.

### Тестування

Усі 10 програмних перевірок завершилися успішно. Перевірено коректний CSV, порожню назву, від'ємну ціну, неправильне число, record, від'ємний термін, нульові значення, null, NaN та неправильний boolean.

Перевірки реалізовані без JUnit. Maven Wrapper, JUnit 5 та CI наразі не налаштовані.

### GitHub

Репозиторій: https://github.com/kohana1232/kzp-lab01-kopchekchi

Гілка лабораторної №2: `lab02`.
---

## Лабораторна робота №3

**Тема:** Спадкування, інтерфейси й поліморфізм у Java-проєкті  
**Варіант:** 11 — «Аптека»  
**Версія:** 3.0.0 (Git-тег `v3.0.0`)

### Ієрархія класів

```text
Medicine (abstract)               спільні поля та інваріанти, equals/hashCode
├── PrescriptionMedicine (final)  availabilityScore = max(0, 50 − 0.25 × ціна)
└── FreeMedicine (final)          availabilityScore = max(0, 100 − 0.20 × ціна)

MedicineKind (enum)               PRESCRIPTION («рецептурний»), FREE («безрецептурний»)
ExpiryPrescription (record)       збережено з ЛР №2
```

- `Medicine.fromCsv()` читає той самий формат CSV `name;form;price;daysToExpire;prescription` і створює потрібний підтип.
- Поліморфний метод — `availabilityScore()` (оцінка доступності, 0–100). `Main` викликає його через тип `Medicine` без `if`/`switch` за підтипом.
- Рівність: два препарати рівні, якщо в них однаковий підтип, назва та форма випуску. Перевіряється в `HashSet` і `HashMap`.

### Структура

- `src/Medicine.java` — абстрактний базовий клас.
- `src/PrescriptionMedicine.java`, `src/FreeMedicine.java` — підтипи.
- `src/MedicineKind.java` — enum категорії.
- `src/Main.java` — читання CSV, попередній звіт і новий розділ «Оцінка доступності».
- `tests/MedicineJUnitTest.java` — 10 тестів ЛР №2.
- `tests/MedicineHierarchyTest.java` — 15 тестів ієрархії, enum, поліморфізму та рівності.
- `tests/MainReportTest.java` — 2 тести сумісності звіту.
- `data/duplicates.csv` — дані для демонстрації рівності (дублікати й однакова назва в різних підтипах).

### Збирання та запуск

Windows (PowerShell):

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd verify
.\mvnw.cmd package
java -jar target\apteka-3.0.0.jar
java -jar target\apteka-3.0.0.jar --input data\duplicates.csv --output out\duplicates.txt
```

Ubuntu / macOS:

```bash
./mvnw clean test
./mvnw verify
./mvnw package
java -jar target/apteka-3.0.0.jar
```

### Результат для `data/input.csv`

```text
=== РЕЗУЛЬТАТИ: АПТЕКА ===
Кількість коректних записів: 6
Середня ціна: 95.17 грн
Мінімум днів до завершення терміну: 30
Рецептурних препаратів: 2
--- Оцінка доступності (ЛР №3) ---
Парацетамол (безрецептурний): 90.90
Ібупрофен (безрецептурний): 83.00
Амоксицилін (рецептурний): 20.00
Цетрин (безрецептурний): 84.90
Азитроміцин (рецептурний): 12.50
Но-шпа (безрецептурний): 81.00
Середня оцінка доступності: 62.05
Унікальних препаратів: 6
```

Перші п'ять рядків звіту не змінилися порівняно з ЛР №1–2.


---

## Лабораторна робота №4 — Потокова обробка даних

**Варіант:** 11 — «Аптека». **Версія:** 4.0.0. Java 21, Maven Wrapper, JUnit 5, PMD, SpotBugs, Shade, GitHub Actions.

CSV не змінено: `name;form;price;daysToExpire;prescription`. Відносні терміни задані для контрольної дати 2026-12-17. Поріг — 30 днів включно, N = 5.

| Запит | Метод класу `MedicineQueries` |
|---|---|
| Препарати з терміном 0–30 днів | `expiringSoon`: filter → toList |
| Назви всіх записів | `names`: map → toList |
| Кількість записів за формою | `countByForm`: groupingBy → counting |
| Статистика цін | `priceStatistics`: summarizingDouble |
| Top-5 за найближчим терміном, потім назвою | `topByExpiry`: sorted → limit → toList |
| Пошук за назвою | `findByName`: filter → findFirst (Optional) |

Додатково: `distinct().count()` за equals/hashCode ЛР №3; дворівневе групування за формою та MedicineKind (зірочка). Список не мутується, порядок груп стабільний. Дублікати зберігаються в іменах, статистиці та групуванні; пошук повертає перший збіг. Top-N допускає 0, за завеликого N повертає всі, від'ємне N відхиляється.

Зберігаються всі попередні CSV, класи й 27 попередніх JUnit-тестів. Додано 15 JUnit-тестів у `tests/MedicineQueriesTest.java` та `data/stream-boundaries.csv`. Перевіряються межа 30, однакові терміни, порядок, дублікати, відсутність мутації, порожні колекції та еквівалентність старих розділів.

### Збирання та запуск

Windows (PowerShell):
```powershell
.\mvnw.cmd clean test
.\mvnw.cmd verify
.\mvnw.cmd package
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar target\apteka-4.0.0.jar
java -jar target\apteka-4.0.0.jar --input data\stream-boundaries.csv --output out\boundaries.txt
```

Ubuntu/macOS:
```bash
./mvnw clean test
./mvnw verify
./mvnw package
java -jar target/apteka-4.0.0.jar
```

На стандартному наборі: 6 записів, середня ціна 95.17 грн, мінімум 30 днів, 2 рецептурних, середня оцінка доступності 62.05, 6 унікальних. Новий розділ: Азитроміцин (30 днів), Капсули=2, Таблетки=4, сума 571.00 грн, мінімум 45.50 грн, максимум 150.00 грн. Top-5: Азитроміцин, Амоксицилін, Ібупрофен, Цетрин, Парацетамол. Порожній CSV зберігає старе повідомлення; запити для порожнього списку повертають порожні колекції/Optional та статистику count=0.

Докладні пояснення: [REPORT.md](REPORT.md).


## Лабораторна №5 — Параметризоване сховище, винятки й CSV-експорт

Варіант 11 «Аптека», Java 21. Версія 5.0.0. Збережено старий CSV із роздільником `;` і звіт ЛР №1–4; новий CSV з комами є вихідним форматом для наступного блоку. `Repository<Medicine>` замінює список при завантаженні, `Repository<MedicineRecord>` зберігає плоскі записи для експорту. `MedicineRecord` (record) порівнює **всі** поля; ключ демонстрації — name + form. Дата expiresOn = 2026-12-17 + daysToExpire.

### Запуск
```powershell
.\mvnw.cmd clean verify
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar target/apteka-5.0.0.jar
java -jar target/apteka-5.0.0.jar --input data/duplicates.csv --output out/duplicates.txt --export out/duplicates.csv
java -jar target/apteka-5.0.0.jar --import-records data/medicine-records.csv --export out/roundtrip.csv --json out/medicines.json
```
У Linux/macOS: `./mvnw clean verify`. Прапорці `--input`, `--output` і `--help` збережено. Нові: `--export` (за замовчуванням out/medicines.csv), `--import-records` (окремий імпорт/round-trip нового CSV), `--json` (другий формат через Exporter<T>).

Заголовок за алфавітом Java-імен полів: `придатність,форма,назва,рецепт,ціна`. UTF-8 без BOM; LF між записами на всіх ОС; імпорт приймає LF і CRLF, зберігає перенесення всередині лапок. Експортер працює з будь-яким плоским анотованим класом. Файли `data/medicine-records.csv` (7 записів, включно з комою, лапками і multiline), `data/medicine-records-empty.csv`, `data/medicine-records-invalid.csv` демонструють коректний, порожній і пошкоджений випадки. Неправильні значення й файлові помилки зберігають cause.

Окремий клас CsvStorageTest додає 18 тестів; загалом очікується 60 JUnit-тестів (42 попередні + 18). CI: Ubuntu, Windows, macOS; verify, запуск JAR, перевірка двох round-trip і публікація JAR та CSV/JSON-доказів.

## Лабораторна робота №6 — Python, варіант 11 «Аптека»

Версія Python-пакета: **6.0.0**. Попередній Java-проєкт 5.0.0 залишається без змін; Python-етап розташований у `python/`.

Потрібен Python 3.11 або новіший, рекомендовано 3.12. З кореня репозиторію:

```powershell
cd python
py -3 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -e ".[dev]"
.\.venv\Scripts\python.exe -m kzp_lab06.cli data/input.csv reports/summary.txt
.\.venv\Scripts\python.exe -m pytest -q
.\.venv\Scripts\python.exe -m ruff check .
.\.venv\Scripts\python.exe -m ruff format --check .
.\.venv\Scripts\python.exe -m build
.\.venv\Scripts\python.exe tools/verify_wheel.py
.\.venv\Scripts\python.exe tools/benchmark.py --rows 30000
```

На Linux/macOS: використати `python3 -m venv .venv` і `.venv/bin/python` замість `.venv\Scripts\python.exe`.
Після встановлення доступна також команда `kzp-lab06 data/input.csv reports/summary.txt` в активованому середовищі. Параметр `--stream` запускає потоковий спосіб, `--maximum-days 30` задає поріг (за замовчуванням 30 днів).

- CSV: `name,form,price,days_left,prescription` (UTF-8, число з крапкою, true/false).
- `src/kzp_lab06/`: моделі, loader, analysis, reporting, errors, cli.
- `data/`: коректні, порожні, граничні й некоректні приклади.
- `tests/`: 25 тестів поведінки, які запускаються pytest.
- `reports/expected-summary.txt`: повний очікуваний звіт.
- `tools/`: перевірка wheel у чистому середовищі та вимірювання пам'яті (зірочка).
- `DataError`: код CLI 1, рядок/поле/причина; успіх 0, помилки аргументів 2.
- [Python CI](https://github.com/kohana1232/kzp-labs-kopchekchi/actions/workflows/python-ci.yml): Ubuntu, Windows, macOS, тести, Ruff, wheel, артефакти.

Докладний опис, тести, результати й контрольні питання: [REPORT.md](REPORT.md).

## Лабораторна робота №7 — об'єктно-орієнтована обробка даних у Python

Варіант 11 «Аптека». Версія 7.0.0. У тому самому каталозі `python/` додано пакет `kzp_lab07`; попередній `kzp_lab06` і 25 тестів залишено для регресійної перевірки. Зовнішній формат звіту та CSV незмінні.

```powershell
cd python
python -m venv .venv-lab07
.\.venv-lab07\Scripts\python.exe -m pip install -e ".[dev]"
.\.venv-lab07\Scripts\python.exe -m kzp_lab07.cli data/input.csv reports/summary.txt --scores
.\.venv-lab07\Scripts\python.exe -m pytest -q
.\.venv-lab07\Scripts\python.exe -m ruff check .
.\.venv-lab07\Scripts\python.exe -m ruff format --check .
.\.venv-lab07\Scripts\python.exe -m build --wheel
.\.venv-lab07\Scripts\python.exe tools/verify_wheel07.py
.\.venv-lab07\Scripts\python.exe tools/benchmark_objects.py --rows 30000
```

Для Linux/macOS використовується `.venv-lab07/bin/python`. Доступні обидві точки входу `kzp-lab06` і `kzp-lab07`. Новий CLI підтримує `--stream`, `--maximum-days` і `--scores` (додатковий показник лише в консолі, а не в старому файловому звіті). Формула навчальної оцінки доступності залежить від підтипу, ціни й терміну: множник min(days_left, 30)/30, базові оцінки 100−0.2×price і 50−0.25×price з обмеженням знизу 0. 
- `models.py`: Medicine, FreeMedicine, PrescriptionMedicine, MedicineLike Protocol, ReportSummary frozen dataclass.
- `loader.py`: фабрика CSV → об'єкт із контекстними помилками; `analysis.py` працює через протокол.
- `reporting.py`: незмінний текст і власний контекстний менеджер ReportFile.
- `tests/test_lab07.py`: 25 нових тестів, усього 50 з ЛР №6.
- `data/object-cases.csv`: обидва підтипи, дублікат, нульові й граничні значення, екранований текст.
- [Python CI](https://github.com/kohana1232/kzp-labs-kopchekchi/actions/workflows/python-ci.yml) — три ОС, wheel та результати перевірок. Деталі в [REPORT.md](REPORT.md).
