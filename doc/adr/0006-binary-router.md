# ADR-0006 — Binary Route Tape and Frozen Symbols / Бинарная лента маршрутов и замороженные символы

Status: Accepted

## English

### Context

The router must register parameterised HTTP paths and later match raw request
bytes without trees, regular expressions, reflection, or an object per segment
in the lookup path. A 32-bit FNV-1a segment hash is useful as a fast filter but
is not sufficient proof of literal equality because collisions are possible.

Registration and lookup have different memory requirements. Registration may
use mutable builders; lookup should operate on compact, stable primitive
arrays.

### Decision

Parameterised route templates are appended to one binary `byte[]` tape by
linear allocation. `nextFreeOffset` identifies the first unused byte. Each
record contains a 12-byte header followed by five bytes per segment: one mask
byte and four bytes of hash storage.

All multi-byte fields in the current tape format are encoded big-endian. This
matches the existing byte writers and readers. The tape is an internal runtime
representation and is not currently a persistent or interchange format.

Header byte 3 is a flags field. Bit 0 (`HAS_PARAMETER`) is set when the route
contains at least one parameter segment. The remaining flag bits are reserved.

The mutable registration tape may have spare capacity. When registration is
finished, only its occupied half-open range `[0, nextFreeOffset)` is copied into
the compiled tape. Therefore `compiledTape.length` is the exact logical length
used by lookup; unused capacity and a zero-valued sentinel are not part of the
binary format.

Candidate lookup proceeds in two stages:

1. Filter records by segment count and compare segment hashes under the route
   mask.
2. Return every matching record index for later collision validation, parameter
   extraction, and conflict resolution.

A literal segment uses mask `0xFF`; a parameter segment uses mask `0x00`.
Therefore the candidate predicate is:

```java
(routeMask & requestHash) == (routeMask & templateHash)
```

Original template symbols are built during registration and then frozen into
`byte[][][] compiledSymbols`. Its dimensions are route, segment, and byte. A
literal stores its original bytes; a parameter stores the one-byte marker
`'{'`. The route index in `compiledSymbols` must correspond to the record order
in the binary tape.

The 32-bit hash is only a candidate filter. The final collision-validation
policy is a separate decision; this ADR does not choose between exact literal
comparison and a probabilistic witness policy.

Matching record indices are accumulated in one primitive 64-bit word. Bits
0–31 represent parameterised candidates and bits 32–63 represent fully static
candidates. Bit position is the record ordinal in the compiled tape, not the
handler identifier. After the scan, a non-zero upper half selects all static
candidates and discards the lower half; otherwise the lower half is selected.
The selected half is shifted or masked back to bits 0–31. `Long.bitCount`
reports the remaining alternative count, and `Long.numberOfTrailingZeros`
enumerates their record indices without boxing.

This single-word resolver is valid only for record ordinals 0–31. The limit of
32 registered route records belongs to the current resolver representation,
not to the binary tape format. Registration or resolution must reject a record
outside this range rather than allow Java's shift-distance masking to place its
bit in the wrong half.

### Rationale

The binary tape provides sequential traversal and compact append-only
registration. The mask makes literal and parameter segments share one
comparison operation. Freezing the symbol builder removes boxed collections
from the lookup representation while retaining source bytes for parameter
extraction and the future collision-validation policy. The two-half candidate
word implements static-over-parameter precedence as primitive bit operations,
without a case analysis over one, two, or many alternatives.

### Consequences

- Lookup can operate on primitive arrays, indices, and offsets.
- Registration may allocate temporary boxed collections; they are not the
  runtime lookup representation.
- Freezing performs one allocation and one copy outside the lookup path.
- Hash matches produce candidates, not final matches.
- Fully static candidates have priority over every parameterised candidate.
- Priority among multiple parameterised candidates and parameter delivery
  remain separate decisions.
- The current single-word resolver supports at most 32 route records.
- Registration must finish and symbols must be frozen before lookup.
- The current binary layout may require a superseding ADR if its header or hash
  width changes.

## Русский

### Контекст

Маршрутизатор должен регистрировать параметрические HTTP-пути и затем
сопоставлять сырые байты запроса без деревьев, регулярных выражений, рефлексии
и отдельного объекта на каждый сегмент в горячем пути. 32-битный хэш сегмента
FNV-1a пригоден как быстрый фильтр, но не доказывает равенство литералов из-за
возможных коллизий.

Регистрация и поиск предъявляют разные требования к памяти. При регистрации
допустим изменяемый построитель, а поиск должен работать с компактными и
неизменяемыми массивами примитивов.

### Решение

Шаблоны параметрических маршрутов последовательно добавляются в одну бинарную
ленту `byte[]` посредством линейного выделения памяти. `nextFreeOffset`
указывает на первый свободный байт. Каждая запись содержит 12-байтовый заголовок
и пять байтов на сегмент: один байт маски и четыре байта поля хэша.

Все многобайтовые поля текущего формата ленты записываются в порядке
big-endian. Это соответствует существующим процедурам записи и чтения байтов.
Лента является внутренним представлением времени исполнения и пока не служит
форматом хранения или обмена.

Байт 3 заголовка является полем флагов. Бит 0 (`HAS_PARAMETER`) устанавливается,
если маршрут содержит хотя бы один параметрический сегмент. Остальные биты
зарезервированы.

Рабочая лента регистрации может иметь свободную ёмкость. После завершения
регистрации в скомпилированную ленту копируется только занятый полуинтервал
`[0, nextFreeOffset)`. Поэтому `compiledTape.length` является точной логической
длиной для поиска; незанятая ёмкость и нулевой терминатор не входят в бинарный
формат.

Поиск кандидатов выполняется в два этапа:

1. Записи фильтруются по количеству сегментов, затем хэши сегментов
   сравниваются под маской маршрута.
2. Возвращаются индексы всех совпавших записей для последующей проверки
   коллизий, извлечения параметров и разрешения конфликтов.

Маска литерального сегмента равна `0xFF`, маска параметра — `0x00`. Поэтому
предикат отбора кандидата имеет вид:

```java
(routeMask & requestHash) == (routeMask & templateHash)
```

Исходные символы шаблонов строятся при регистрации, а затем замораживаются в
`byte[][][] compiledSymbols`. Измерения массива соответствуют маршруту,
сегменту и байту. Литерал хранит исходные байты, параметр — однобайтовый маркер
`'{'`. Индекс маршрута в `compiledSymbols` должен соответствовать порядку
записей в бинарной ленте.

32-битный хэш служит только фильтром кандидатов. Окончательная политика проверки
коллизий является отдельным решением: этот ADR пока не выбирает между точным
сравнением литералов и вероятностной проверкой по контрольным байтам.

Индексы совпавших записей накапливаются в одном примитивном 64-битном слове.
Биты 0–31 представляют параметрические кандидатуры, биты 32–63 — полностью
статические. Позиция бита соответствует порядковому индексу записи в
скомпилированной ленте, а не идентификатору обработчика. После обхода ненулевая
старшая половина выбирает все статические кандидатуры и отбрасывает младшую;
иначе выбирается младшая половина. Выбранная половина сдвигается или маскируется
обратно в биты 0–31. `Long.bitCount` сообщает число оставшихся альтернатив, а
`Long.numberOfTrailingZeros` перечисляет индексы записей без boxing.

Такой однословный решатель корректен только для индексов записей 0–31.
Ограничение в 32 зарегистрированных маршрута относится к текущему представлению
решателя, а не к формату бинарной ленты. Регистрация или разрешение обязаны
отклонить индекс вне этого диапазона, иначе маскирование расстояния сдвига в
Java незаметно поместит бит не в ту половину.

### Обоснование

Бинарная лента даёт последовательный обход и компактную дописываемую
регистрацию. Маска позволяет проверять литералы и параметры одной операцией.
Заморозка построителя символов убирает коллекции с boxed-значениями из
представления для поиска, сохраняя исходные байты для извлечения параметров и
будущей политики проверки коллизий. Две половины слова кандидатов реализуют
приоритет статики над параметрами примитивными битовыми операциями, без разбора
отдельных случаев для одной, двух или многих альтернатив.

### Последствия

- Поиск может работать только с массивами примитивов, индексами и смещениями.
- При регистрации допустимы временные boxed-коллекции; они не входят в
  представление горячего пути.
- Заморозка выполняет одну аллокацию и одно копирование вне горячего пути.
- Совпадение хэшей даёт кандидата, а не окончательное совпадение.
- Полностью статические кандидатуры имеют приоритет над всеми параметрическими.
- Приоритет нескольких параметрических кандидатур и передача параметров
  остаются отдельными решениями.
- Текущий однословный решатель поддерживает не более 32 записей маршрутов.
- До начала поиска регистрация должна завершиться, а символы — заморозиться.
- Изменение заголовка записи или ширины хэша может потребовать нового ADR,
  явно заменяющего это решение.
