# ADR-0007 — Header Boundary and Streaming Body Handoff / Граница заголовков и потоковая передача тела

Status: Accepted

## English

### Context

The current experimental server observes `HttpRequestParser.FINISH` only after
the whole logical request has been parsed. For a request with a body, this means
that route selection and handler binding happen only after the body automaton
has consumed the complete body. The server also accumulates the raw request in
a `ByteArrayOutputStream`, while the body automaton writes body bytes into a
separate arena. A request body may therefore be retained twice.

This lifecycle contradicts the intended streaming model. The engine must know
the selected handler before delivering body bytes, and it must not impose
whole-body materialisation. A physical socket fragment may contain both the
final header byte and the first body bytes, so returning at the header boundary
must not discard the unprocessed suffix of that fragment.

### Decision

Header completion and logical-request completion are separate observable
events.

When the first automaton consumes the final `LF` of the empty line terminating
the header section, the request parser returns a header-complete status together
with the number of bytes consumed from the supplied physical fragment. If the
call started at `startPosition`, the first unprocessed byte is:

```text
nextPosition = startPosition + processedLength
```

The consumed interval is half-open:

```text
[startPosition, nextPosition)
```

The terminating `LF` belongs to that interval. The same physical fragment may
then be submitted again at `nextPosition`; its suffix is not copied, rescanned,
or discarded.

At the header boundary the dispatcher obtains the request target from the
header bytes using the parser's `uriStart` and `uriLength`, performs routing,
and binds a handler. Only header bytes may be retained for this operation. The
engine does not append subsequent body bytes to a whole-request accumulator.

After handler binding, the second automaton parses the body while preserving
its framing state across physical fragments. It writes only payload bytes to a
bounded circular arena; fixed-length accounting and chunked control bytes
(chunk sizes and delimiter `CRLF` sequences) remain protocol state and are not
delivered as payload.

After each physical fragment, the payload currently ready in the arena is
handed synchronously to the selected handler. The arena exposes the amount of
ready data through its own occupancy state; the handler is not required to
interpret unused capacity or protocol bookkeeping. Once the handler consumes
the ready payload, the arena marks that storage free and reuses it for later
fragments. Unread bytes must never be overwritten.

The engine does not accumulate a complete body. A handler that needs
materialisation copies incoming payload into a container under its own policy.
A streaming handler may parse, forward, or persist each delivery immediately.
Logical-request completion is reported separately after the body automaton
accepts the final payload and framing bytes, or immediately after header
completion when the request has no body.

### Rationale

Returning the consumed length preserves the unprocessed suffix of a socket
fragment without moving the fragment loop into the byte automata and without
introducing a pending-tail copy. Route selection can occur as soon as the
header is complete, which establishes the body consumer before any body data is
delivered.

A bounded circular arena separates protocol recognition from the handler's
memory policy. The automaton retains only finite framing state, while handlers
choose between immediate processing and explicit materialisation. This avoids
duplicating a potentially unbounded request body inside the engine.

### Consequences

- Header completion and request completion must have distinct statuses.
- Fragment parsing must accept a starting position and report consumed length.
- The dispatcher may resubmit the same fragment at its first unprocessed byte.
- URI routing occurs after header completion and before body delivery.
- The raw-request accumulator is limited to the header data required by the
  current routing and user-header policy; it does not retain the body.
- The body automaton preserves framing state but not the complete body.
- The circular arena is bounded and must implement occupancy, consumption, and
  no-overwrite invariants.
- Body handoff is synchronous unless a handler explicitly copies data into an
  independently owned container.
- The handler, not the engine, decides whether a body is accumulated.
- Pipelined requests and asynchronous backpressure require later contracts but
  must preserve the same consumed-prefix and no-overwrite invariants.

## Русский

### Контекст

Текущий экспериментальный сервак наблюдает `HttpRequestParser.FINISH` только
после разбора всего логического запроса. Если запрос содержит тело, выбор
маршрута и привязка обработчика происходят лишь после того, как автомат тела
поглотил всё тело. Одновременно сервак накапливает сырой запрос в
`ByteArrayOutputStream`, а автомат тела пишет байты тела в отдельную арену.
Поэтому тело запроса может удерживаться в памяти дважды.

Такой жизненный цикл противоречит потоковой модели. Движок должен знать
выбранный обработчик до выдачи байтов тела и не должен навязывать
материализацию всего тела. Один физический socket-фрагмент может содержать и
последний байт заголовка, и первые байты тела, поэтому возврат на границе
заголовков не должен терять необработанный суффикс этого фрагмента.

### Решение

Завершение заголовков и завершение логического запроса являются разными
наблюдаемыми событиями.

Когда первый автомат поглощает финальный `LF` пустой строки, завершающей секцию
заголовков, парсер запроса возвращает статус завершения заголовков и количество
байтов, обработанных в переданном физическом фрагменте. Если вызов начался с
`startPosition`, первый необработанный байт определяется так:

```text
nextPosition = startPosition + processedLength
```

Обработанный диапазон является полуоткрытым:

```text
[startPosition, nextPosition)
```

Завершающий `LF` входит в этот диапазон. После этого тот же физический фрагмент
можно снова передать с позиции `nextPosition`; его суффикс не копируется, не
сканируется повторно и не теряется.

На границе заголовков диспетчер получает request target из байтов заголовка с
помощью `uriStart` и `uriLength`, выполняет маршрутизацию и привязывает
обработчик. Для этой операции могут удерживаться только байты заголовка.
Последующие байты тела движок не добавляет в накопитель полного запроса.

После привязки обработчика второй автомат разбирает тело, сохраняя состояние
framing между физическими фрагментами. В ограниченную кольцевую арену он пишет
только полезные байты: учёт fixed-length, размеры chunked-блоков и служебные
последовательности `CRLF` остаются состоянием протокола и не выдаются как тело.

После каждого физического фрагмента готовые полезные данные из арены синхронно
передаются выбранному обработчику. Количество готовых данных задаётся состоянием
заполненности самой арены; обработчик не обязан интерпретировать свободную
ёмкость или служебные данные протокола. После потребления обработчиком арена
помечает соответствующую память свободной и переиспользует её для следующих
фрагментов. Непрочитанные байты никогда не перезаписываются.

Движок не накапливает полное тело. Если обработчику нужна материализация, он
сам копирует входящие данные в контейнер согласно собственной политике.
Потоковый обработчик может сразу разбирать, пересылать или сохранять каждую
выдачу. Завершение логического запроса сообщается отдельно после принятия
автоматом тела последних полезных и служебных байтов либо сразу после
завершения заголовков, если тела нет.

### Обоснование

Возврат обработанной длины сохраняет необработанный суффикс socket-фрагмента
без переноса цикла по байтам внутрь сетевого сервера и без копии отложенного
хвоста. Маршрут выбирается сразу после завершения заголовков, поэтому получатель
тела определён до выдачи первого байта тела.

Ограниченная кольцевая арена разделяет распознавание протокола и политику памяти
обработчика. Автомат хранит только конечное состояние framing, а обработчики
выбирают между немедленной обработкой и явной материализацией. Потенциально
неограниченное тело не дублируется внутри движка.

### Последствия

- Завершение заголовков и завершение запроса должны иметь разные статусы.
- Разбор фрагмента должен принимать начальную позицию и сообщать обработанную
  длину.
- Диспетчер может повторно передать тот же фрагмент с первого необработанного
  байта.
- Маршрутизация URI выполняется после завершения заголовков и до выдачи тела.
- Накопитель сырого запроса ограничивается данными заголовка, необходимыми для
  текущей политики маршрутизации и пользовательских заголовков; тело в нём не
  удерживается.
- Автомат тела сохраняет состояние framing, но не полное тело.
- Кольцевая арена ограничена и обязана соблюдать инварианты заполненности,
  потребления и запрета перезаписи непрочитанных данных.
- Передача тела синхронна, если обработчик явно не копирует данные в независимо
  принадлежащий ему контейнер.
- Решение о накоплении тела принимает обработчик, а не движок.
- Конвейерные запросы и асинхронный backpressure требуют отдельных контрактов,
  но обязаны сохранять те же инварианты обработанного префикса и запрета
  перезаписи.
