
https://www.linkedin.com/posts/barishou_ein-gutes-technisches-bewerbungsgespr%C3%A4ch-share-7475429730565959680-9T6h/?utm_source=share&utm_medium=member_desktop&rcm=ACoAAACgVbEBRYLAcNwWV9LbSGESln34FJcSo2E

Ein gutes technisches Bewerbungsgespräch sollte kein künstlicher Stresstest sein.
Aber: Es darf fachlich anspruchsvoll sein.

Gerade bei Senior-Entwicklern möchte ich nicht wissen, ob jemand unter Druck irgendwelche Definitionen auswendig aufsagen kann.

Ich möchte wissen, ob jemand Architektur versteht.
Ob jemand Entscheidungen begründen kann.
Ob jemand Trade-offs erkennt.
Ob jemand in echten Projektsituationen sauber denkt.

Gute Fragen sind für mich zum Beispiel:
Wie würdest du eine Angular-Anwendung strukturieren, wenn mehrere Teams gleichzeitig daran arbeiten und Features unabhängig erweitert werden müssen?
Wo ziehst du die Grenze zwischen Core, Shared, Feature, UI und Data Access?
Wann würdest du NgRx einsetzen – und wann wäre es Overengineering?
Wie würdest du Server-side Filtering, Sorting und Pagination für eine wiederverwendbare Table-Komponente designen?
Wie verhinderst du, dass Komponenten zu viel Businesslogik enthalten?
Wie gehst du mit Race Conditions um, wenn mehrere API-Requests parallel laufen und sich Responses überschneiden?
Wie würdest du Caching im Frontend lösen, ohne dass der Nutzer veraltete Daten sieht?
Wie würdest du eine Spring-Boot-Anwendung modular aufbauen, ohne dass am Ende ein riesiger Service-Layer entsteht?
Wo platzierst du Transaktionen – und warum genau dort?
Wie gehst du mit JPA-Problemen wie N+1 Queries, Lazy Loading, großen Transaktionen oder falschen Cascades um?
Wann würdest du DTOs, Projections, JPQL oder native SQL verwenden?
Wie würdest du eine REST-API designen, die versionierbar, erweiterbar und für das Frontend angenehm nutzbar ist?
Wie standardisierst du Fehler zwischen Backend und Frontend?
Wie würdest du eine langsame PostgreSQL-Query analysieren?
Wann würdest du einen Monolithen bevorzugen und wann Microservices?
Wie schneidest du Service-Grenzen: technisch oder fachlich?
Wie gehst du mit verteilten Transaktionen um?
Wann ist Event-driven Architecture sinnvoll – und wann macht sie ein System unnötig komplex?
Wie würdest du Logging, Monitoring und Tracing aufbauen, damit man Produktionsprobleme wirklich analysieren kann?
Wie testest du eine kritische Businesslogik sinnvoll mit JUnit, Integration Tests und E2E Tests?
Was gehört in Unit Tests, was in Integration Tests und was in Cypress?

Solche Fragen sind nicht einfach.
Und genau das ist der Punkt.
Sie testen nicht, ob jemand nervös wird.
Sie zeigen, wie jemand denkt.
Wie jemand kommuniziert.
Ob jemand Erfahrung aus echten Projekten mitbringt.
Ob jemand technische Schulden erkennt.
Ob jemand pragmatische Entscheidungen treffen kann.
Ob jemand Architektur nicht nur benennt, sondern erklären kann.

Ein Senior muss nicht jede Frage sofort perfekt beantworten.
Aber ein Senior sollte in der Lage sein, über solche Themen sinnvoll zu diskutieren.
Für mich ist ein gutes technisches Interview deshalb kein Verhör.
Es ist ein fachlicher Austausch auf Augenhöhe.
Nicht künstlich stressig.
Aber definitiv tief genug, um echte Erfahrung von Buzzwords zu unterscheiden



Command Query Responsibility Segregation (CQRS) is a software architectural pattern that separates data-modifying operations (Commands) from data-retrieving operations (Queries) using distinct models or interfaces. As Martin Fowler explains, instead of forcing a single model to handle both reads and writes, CQRS uses separate models tailored to each responsibility. [1, 2, 3]
