# MZLS Engine

**Experimental HTTP Engine & Computational Research Platform**<br>
**Экспериментальный HTTP-движок и исследовательская платформа**

[English](#english) · [Русский](#русский) · [Wiki](https://github.com/kshakirov/MZLS-engine/wiki)

---

## English

### About the project

MZLS Engine is an experimental HTTP engine implemented in Java. It explores
the construction of network software from explicit computational models,
byte-oriented state machines, compact data representations, and controlled
resource consumption.

The project combines practical software engineering with research into the
relationship between mathematical models, algorithms, programming languages,
and their execution on real hardware. Its objective is not merely to build
another HTTP server, but to understand how such systems can be assembled from
simple, predictable, measurable, and verifiable computational primitives.

### Engineering principles

- Explicit computational models and state transitions.
- Streaming, byte-oriented data processing.
- Compact binary representations and half-open ranges.
- Minimal allocation on critical execution paths.
- Formal modelling and verification where applicable.
- Experimental validation through profiling and benchmarking.
- Simplicity before optimisation.

### Architecture and research areas

| Area | Description |
|---|---|
| HTTP Engine | Unix-domain socket server, request dispatch, and execution lifecycle |
| HTTP Parsing Automata | Streaming processing of request lines, headers, fixed-length bodies, and chunked bodies |
| BitRoute | Experimental binary route tape with hash-and-mask candidate filtering; exact byte comparison is under development |
| Buffer and Memory Layout | Explicit offsets, arenas, compact records, and allocation control |
| Formal Modelling | State-transition models and model checking with nuXmv |
| Performance Engineering | Reproducible load tests, baselines, JFR profiling, and runtime analysis |
| Java Runtime Research | JVM execution, memory behaviour, virtual threads, and concurrency mechanisms |

The current HTTP pipeline and the experimental router are documented
separately. BitRoute is not yet integrated into the server pipeline.

### Research philosophy

Mathematical models should not remain isolated abstractions. They should guide
the construction of executable systems whose behaviour can be observed,
measured, and verified.

Every unnecessary abstraction introduces complexity. Every optimisation
requires experimental justification.

**Simplicity is a design principle. Performance is an experimental result.**

### Build and explore

Requirements: Linux, JDK 21, and Maven.

Compile the project:

```bash
mvn test-compile
```

Run the binary-router research stand with Java assertions enabled:

```bash
MAVEN_OPTS='-ea' mvn -q test-compile exec:java \
  -Dexec.mainClass='nano.engine.kernel.TestBitRoute' \
  -Dexec.classpathScope='test'
```

Start the Unix-domain socket stand on `/tmp/.jbc_socket`:

```bash
mvn -q compile exec:java -Dexec.mainClass='nano.engine.Main'
```

The executable classes in `src/test/java` are manual research stands with
`main` methods and Java assertions, not a conventional unit-test suite.

### Documentation

- [Wiki](https://github.com/kshakirov/MZLS-engine/wiki)
- [Architecture](https://github.com/kshakirov/MZLS-engine/wiki/Architecture)
- [Engineering Decisions](https://github.com/kshakirov/MZLS-engine/wiki/Engineering-Decisions)
- [Performance](doc/performance/README.md)
- [Profiling](doc/profiling/README.md)
- [ADR sources](doc/adr)
- [Research and open questions](https://github.com/kshakirov/MZLS-engine/wiki/Research)
- [Development stands](https://github.com/kshakirov/MZLS-engine/wiki/Development)

### Project status

MZLS Engine is under active experimental development. Architecture evolves
through implementation, formal analysis, and controlled experiments. The Wiki
separates implemented facts, accepted decisions, and open research questions.

---

## Русский

### О проекте

MZLS Engine — экспериментальный HTTP-движок на Java. Проект исследует
построение сетевых систем на основе явных вычислительных моделей, побайтовых
машин состояний, компактных представлений данных и контролируемого потребления
ресурсов.

Проект объединяет практическую программную инженерию с исследованием связи
между математическими моделями, алгоритмами, языками программирования и их
исполнением на реальном оборудовании. Его цель — не просто создать очередной
HTTP-сервер, а понять, как строить такие системы из простых, предсказуемых,
измеримых и верифицируемых вычислительных примитивов.

### Инженерные принципы

- Явные вычислительные модели и переходы состояний.
- Потоковая побайтовая обработка данных.
- Компактные бинарные представления и полуоткрытые интервалы.
- Минимизация аллокаций на критических путях исполнения.
- Формальное моделирование и верификация там, где они применимы.
- Экспериментальная проверка посредством профилирования и нагрузочного тестирования.
- Простота прежде оптимизации.

### Архитектура и направления исследований

| Направление | Назначение |
|---|---|
| HTTP Engine | Сервер на Unix domain socket, диспетчеризация запросов и жизненный цикл исполнения |
| HTTP Parsing Automata | Потоковая обработка стартовой строки, заголовков, fixed-length и chunked тела запроса |
| BitRoute | Экспериментальная бинарная лента маршрутов с фильтрацией кандидатов по хэшам и маскам; точное побайтовое сравнение находится в разработке |
| Buffer and Memory Layout | Явные смещения, арены, компактные записи и контроль аллокаций |
| Formal Modelling | Модели переходов состояний и model checking средствами nuXmv |
| Performance Engineering | Воспроизводимые нагрузочные тесты, baseline, JFR-профилирование и анализ поведения системы |
| Java Runtime Research | Исполнение JVM, поведение памяти, виртуальные потоки и механизмы конкурентности |

Текущий HTTP-конвейер и экспериментальный маршрутизатор документируются
раздельно. BitRoute пока не встроен в серверный конвейер.

### Философия исследования

Математические модели не должны оставаться изолированными абстракциями. Они
должны служить основой построения исполняемых систем, поведение которых можно
наблюдать, измерять и верифицировать.

Каждая избыточная абстракция увеличивает сложность. Каждая оптимизация требует
экспериментального обоснования.

**Простота — принцип проектирования. Производительность — результат эксперимента.**

### Сборка и исследовательские стенды

Требования: Linux, JDK 21 и Maven.

Сборка проекта:

```bash
mvn test-compile
```

Запуск стенда бинарного маршрутизатора с включёнными Java assertions:

```bash
MAVEN_OPTS='-ea' mvn -q test-compile exec:java \
  -Dexec.mainClass='nano.engine.kernel.TestBitRoute' \
  -Dexec.classpathScope='test'
```

Запуск стенда на Unix domain socket `/tmp/.jbc_socket`:

```bash
mvn -q compile exec:java -Dexec.mainClass='nano.engine.Main'
```

Исполняемые классы в `src/test/java` — ручные исследовательские стенды с
методами `main` и Java assertions, а не традиционный набор unit-тестов.

### Документация

- [Wiki](https://github.com/kshakirov/MZLS-engine/wiki)
- [Архитектура](https://github.com/kshakirov/MZLS-engine/wiki/Architecture)
- [Инженерные решения](https://github.com/kshakirov/MZLS-engine/wiki/Engineering-Decisions)
- [Нагрузочное тестирование](doc/performance/README.md)
- [Профилирование](doc/profiling/README.md)
- [Исходники ADR](doc/adr)
- [Исследования и открытые вопросы](https://github.com/kshakirov/MZLS-engine/wiki/Research)
- [Исследовательские стенды](https://github.com/kshakirov/MZLS-engine/wiki/Development)

### Состояние проекта

MZLS Engine находится в стадии активной экспериментальной разработки.
Архитектура развивается посредством реализации, формального анализа и
контролируемых экспериментов. В Wiki отдельно документируются реализованные
факты, принятые решения и открытые исследовательские вопросы.

---

**MZLS Engine — From Computational Models to Executable Systems.**<br>
**MZLS Engine — От вычислительных моделей к исполняемым системам.**
