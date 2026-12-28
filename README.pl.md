# TMF621 Trouble Ticket API

[English version](README.md)

[![CI](https://github.com/JacekOrlowski/TMF621-Trouble-Ticket-API/actions/workflows/ci.yml/badge.svg?branch=main&event=push)](https://github.com/JacekOrlowski/TMF621-Trouble-Ticket-API/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 3.5.8](https://img.shields.io/badge/Spring%20Boot-3.5.8-brightgreen)
![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL-16-blue)
[![Licencja Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-blue)](LICENSE)

Usługa do obsługi zgłoszeń awarii z izolacją danych poszczególnych klientów (tenantów).
Wykorzystuje Javę 21, Spring Boot 3.5, PostgreSQL 16 oraz mechanizm OAuth2
`client_credentials`.

## Uproszczony kontrakt API na podstawie TMF621 v5.0.1

W repozytorium została zachowana niezmieniona kopia oficjalnej
[specyfikacji TMF621 v5.0.1](microservices/trouble-ticket-api/trouble-ticket-adapters/src/main/resources/openapi/TMF621-Trouble_Ticket-v5.0.1.oas.yaml).
Już w wersji **1.0.0 projektu** na jej podstawie przygotowano uproszczony kontrakt API
w pliku [`trouble-ticket.yaml`](microservices/trouble-ticket-api/trouble-ticket-adapters/src/main/resources/static/openapi/trouble-ticket.yaml).
Modele danych dostosowano do pięciu operacji obsługiwanych przez usługę.
Metodę `PATCH` ograniczono do zamykania zgłoszeń, a do dodawania notatek
wprowadzono osobną operację `POST /troubleTicket/{id}/note`.

Pierwszej wersji uproszczonego kontraktu nadano numer **1.0.0** (pole `info.version`).
Numer **5.0.1** oznacza wersję specyfikacji TM Forum, a **2.0.0** to wersja projektu.
W wersji 2.0.0 przebudowano architekturę aplikacji, zachowując kontrakt API z wersji 1.0.0.

Na podstawie pliku `trouble-ticket.yaml` OpenAPI Generator tworzy interfejs REST
i modele danych w Javie. Swagger UI korzysta z tego samego pliku, aby wyświetlić
dostępne operacje.

## Uruchomienie lokalne

W katalogu głównym repozytorium wykonaj `docker compose up --build`. Docker udostępnia
usługi na interfejsie lokalnym (localhost). PostgreSQL działa na porcie 5432,
serwer autoryzacji na porcie 9000, a API na porcie 8080.

**Plik `.env` jest opcjonalny.** Do lokalnego uruchomienia projektu wystarczą
wartości domyślne z `compose.yaml`. Gdy wykonujesz powyższe polecenie w katalogu
głównym repozytorium, Docker Compose automatycznie odczytuje z niego plik `.env`,
jeśli istnieje. Aby zmienić ustawienia, edytuj `.env` lub utwórz go na podstawie
`.env.example`. Demonstracyjnych danych uwierzytelniających używaj wyłącznie
do testów lokalnych.

1. Pobierz token dostępu, korzystając z danych demonstracyjnego klienta OAuth2.

   ```sh
   curl -sS -u ticket-client:demo-secret \
     -d grant_type=client_credentials \
     --data-urlencode 'scope=tickets.read tickets.write' \
     http://localhost:9000/oauth2/token
   ```

2. Otwórz [Swagger UI](http://localhost:8080/swagger-ui/index.html), kliknij **Authorize**
   i wklej wartość pola `access_token` bez cudzysłowów i prefiksu `Bearer`.
3. Utwórz zgłoszenie. Skopiuj zwrócony identyfikator `id` i użyj go w kolejnych żądaniach.

   ```json
   {
     "description": "No internet connection since 08:00",
     "severity": "Major",
     "ticketType": "Incident",
     "priority": "High",
     "relatedEntity": [{"role": "affectedService", "entity": {"id": "S1", "@referredType": "Service"}}],
     "relatedParty": [{"role": "customer", "partyOrPartyRole": {"id": "P1", "@type": "PartyRef"}}],
     "externalIdentifier": [{"owner": "CRM", "id": "INC-42"}]
   }
   ```

4. Dodaj notatkę, wysyłając `{"text":"Restarted router"}`. Następnie zamknij zgłoszenie
   za pomocą `{"status":"closed","statusChangeReason":"Connection restored"}`
   i pobierz jego szczegóły, aby sprawdzić pola `note` oraz `statusChangeHistory`.

Aby zatrzymać usługi, wykonaj `docker compose down`. Wolumen z danymi bazy pozostanie
na dysku. Demonstracyjny serwer autoryzacji przy każdym uruchomieniu generuje nowy
klucz do podpisywania tokenów. Po ponownym uruchomieniu serwera pobierz nowy token.

## Zakres API

Wszystkie ścieżki są względne wobec `/tmf-api/troubleTicket/v5`.

| Metoda | Ścieżka | Odpowiedź |
| --- | --- | --- |
| POST | `/troubleTicket` | 201 — zgłoszenie ze statusem `acknowledged` i nagłówek `Location` |
| GET | `/troubleTicket` | 200 — zgłoszenia tenanta od najnowszego do najstarszego |
| GET | `/troubleTicket/{id}` | 200 — szczegóły zgłoszenia |
| PATCH | `/troubleTicket/{id}` | 200 — zamknięte zgłoszenie |
| POST | `/troubleTicket/{id}/note` | 201 — notatka z datą nadaną przez serwer i autorem wskazanym w polu `sub` tokenu JWT |

- **Tworzenie zgłoszeń.** Jeśli dwa razy wyślesz to samo żądanie `POST /troubleTicket`
  i oba wywołania się powiodą, powstaną dwa osobne zgłoszenia. Zewnętrzny identyfikator
  służy jedynie do powiązania zgłoszenia z rekordem w innym systemie, np. w CRM.
- **Zamykanie zgłoszeń.** W tym API metoda `PATCH` służy wyłącznie do zamykania
  zgłoszeń. Dane wysyłasz w formacie `application/json`. Jeśli ponownie zamkniesz
  zgłoszenie, API zachowa pierwotny powód zamknięcia i nie doda wpisu do historii.
- **Dodawanie notatek.** Aby dodać notatkę, użyj `POST /troubleTicket/{id}/note`.
  Notatki można dodawać również do zamkniętych zgłoszeń. W projekcie udostępniono
  osobny endpoint do dodawania notatek, podczas gdy specyfikacja TMF621 przedstawia
  tę operację jako aktualizację zgłoszenia metodą `PATCH`.

Metoda GET wymaga zakresu `tickets.read`, a POST i PATCH wymagają `tickets.write`.
O dostępie decyduje pole `tenant_id` w tokenie JWT, niezależnie od przesłanej
wartości `relatedParty`. Dla zgłoszenia należącego do innego tenanta API zwraca 404.
Serwer demonstracyjny wydaje tokeny dla jednego tenanta. Testy integracyjne
obejmują wielu tenantów.

## Architektura

![Architektura heksagonalna systemu zgłoszeń, jego porty i adaptery](docs/architecture/hexagonal-architecture.svg)

Ciągłe strzałki wskazują komponenty, z których korzysta dany element systemu.
Strzałki przerywane prowadzą od implementacji do odpowiednich portów.
Strzałka kropkowana pokazuje, jak zdarzenia trafiają do odbiorcy za pośrednictwem Springa.
Warstwa aplikacyjna definiuje zarówno porty wejściowe, jak i wyjściowe.
Domena zależy wyłącznie od Javy.

Aby korzystać ze Swagger UI, pobierz token za pomocą `curl` i wklej go w oknie
**Authorize**. Spring Security weryfikuje token lokalnie za pomocą kluczy
publicznych serwera autoryzacji.

Kontroler REST implementuje interfejs wygenerowany na podstawie specyfikacji OpenAPI.
Z danych żądania i tokenu JWT tworzy polecenie lub zapytanie. Na przykład przy
dodawaniu notatki pobiera jej treść z żądania, a identyfikator tenanta i autora
z tokenu.

Każda z pięciu operacji API ma własny interfejs w warstwie aplikacji, czyli
**port wejściowy**. Przez ten interfejs kontroler wywołuje jeden z dwóch serwisów.

- **Serwis poleceń** tworzy i zamyka zgłoszenia oraz dodaje notatki.
  Spring wykonuje te operacje w transakcji (`@Transactional`).
- **Serwis zapytań** pobiera listę zgłoszeń lub szczegóły jednego zgłoszenia.
  Spring wykonuje te operacje w transakcji tylko do odczytu (`@Transactional(readOnly = true)`).

Dzięki adnotacji `@Service` Spring automatycznie wykrywa oba serwisy. Gdy kontroler
wywołuje metodę serwisu, Spring za pośrednictwem obiektu proxy rozpoczyna
odpowiednią transakcję lub dołącza do już istniejącej.

Adapter JPA odczytuje z bazy tylko zgłoszenia tenanta wskazanego w tokenie JWT.
Z zapisanych danych odtwarza **agregat** `TroubleTicket`, czyli obiekt, który
łączy dane zgłoszenia z regułami jego obsługi. Przy zapisie adapter zachowuje
kolejność notatek i zmian statusu.

**Blokada optymistyczna** chroni przed nadpisaniem cudzych zmian. Załóżmy, że
API obsługuje jednocześnie dwa żądania zmiany zgłoszenia. Oba odczytują z bazy
wersję 3. Pierwszy zapis tworzy wersję 4. Drugi zapis dotyczy już nieaktualnej
wersji 3, więc API odrzuca go i zwraca `HTTP 409 Conflict`.

Przy uruchomieniu aplikacji Hibernate aktualizuje schemat lokalnej bazy demonstracyjnej.

### Przepływ zdarzeń domenowych

```text
TroubleTicketCommandService
             │
             ▼
DomainEventPublisher                 ← port wyjściowy
             △
             ┆ implements
SpringDomainEventPublisher           ← adapter wyjściowy
             │
             ▼
ApplicationEventPublisher            ← mechanizm Springa
             ⋮
             ⋮ AFTER_COMMIT
             ▼
TroubleTicketEventListener           ← odbiorca zdarzenia
```

Przy pierwszym zamknięciu zgłoszenia agregat rejestruje zdarzenie `TroubleTicketClosed`.
Serwis poleceń zleca zapis zgłoszenia i przekazuje zdarzenie przez port
`DomainEventPublisher`. Adapter `SpringDomainEventPublisher` wywołuje
`ApplicationEventPublisher.publishEvent()` jeszcze w trakcie transakcji.
To Spring odpowiada za wywołanie odbiorcy.

Adnotacja `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`
określa, kiedy Spring wywoła metodę `TroubleTicketEventListener.handle()`.

- **Po zatwierdzeniu transakcji** odbiorca zapisuje w logach typ i identyfikator zdarzenia.
- **Po wycofaniu transakcji** Spring pomija odbiorcę. W logach nie pojawia się wpis
  o zamknięciu zgłoszenia.

Zdarzenia są obsługiwane lokalnie, bez trwałego mechanizmu ponawiania prób.

## Ewolucja architektury

W kolejnych etapach rozwoju architektury punktem odniesienia pozostaje pięć operacji
REST wraz z testami integracyjnymi. Poniższe numery wersji oznaczają etapy rozwoju
projektu. Specyfikacją referencyjną pozostaje TMF621 v5.0.1.

| Wersja | Architektura | Kluczowe koncepcje | Status |
| --- | --- | --- | --- |
| v1.0.0 | Architektura warstwowa | Anemiczny model domenowy, logika biznesowa w serwisach, trwałość danych z użyciem JPA | Ukończono |
| v2.0.0 | Architektura heksagonalna z Domain-Driven Design (DDD) | Porty i adaptery, bogaty model domenowy, lokalne zdarzenia domenowe | Ukończono |
| v3.0.0 | Mikroserwisy sterowane zdarzeniami | Apache Kafka, wzorzec Transactional Outbox, komunikacja asynchroniczna | W planach |

W wersji **v2.0.0** agregat `TroubleTicket` napisany w czystej Javie obsługuje
tworzenie i zamykanie zgłoszeń oraz dodawanie notatek. Ponowne zamknięcie zachowuje
pierwotny powód zamknięcia i znaczniki czasu. Po zamknięciu nadal można dodawać
notatki. Agregat zapisuje w pamięci zdarzenia `TroubleTicketCreated`,
`TroubleTicketClosed` i `TroubleTicketNoteAdded`. Odtworzenie zgłoszenia z bazy
nie generuje zdarzeń.

W wersji **v3.0.0** aplikacja będzie zapisywać zdarzenia integracyjne w PostgreSQL
w tej samej transakcji co zmiany w zgłoszeniu. Komponent pośredniczący opublikuje
zdarzenia w Apache Kafka, skąd odbierze je osobna usługa powiadomień.

## Moduły Maven

Cztery moduły w katalogu `microservices/trouble-ticket-api` tworzą jedną usługę.

| Moduł | Za co odpowiada? |
| --- | --- |
| `trouble-ticket-domain` | Określa zasady tworzenia i zamykania zgłoszeń oraz dodawania notatek. |
| `trouble-ticket-application` | Koordynuje pięć operacji API. Wywołuje logikę domeny i decyduje, kiedy zapisać zmiany oraz opublikować zdarzenia. |
| `trouble-ticket-adapters` | Obsługuje żądania REST, odczytuje i zapisuje dane w PostgreSQL oraz przekazuje zdarzenia do Springa. |
| `trouble-ticket-boot` | Łączy komponenty, konfiguruje i uruchamia usługę. Zawiera też testy integracyjne i testy architektury. |

Do działania moduł domeny potrzebuje tylko Javy 21. Moduł aplikacji korzysta
z domeny oraz dwóch bibliotek Springa. Dzięki `spring-context` Spring wykrywa
serwisy, a `spring-tx` pozwala określić granice transakcji.

Dzięki zależnościom Maven modułu `trouble-ticket-boot` klasy z pozostałych modułów
są dostępne na ścieżce klas aplikacji (classpath). Klasa startowa
`TroubleTicketApiApplication` z adnotacją `@SpringBootApplication` znajduje się
w pakiecie `tmf621.ticket`. Spring skanuje ten pakiet i jego podpakiety, dzięki
czemu wykrywa komponenty takie jak `SpringDomainEventPublisher`.

## Budowanie i testy

GitHub Actions uruchamia [proces ciągłej integracji](.github/workflows/ci.yml)
po wypchnięciu zmian do gałęzi `main` oraz dla pull requestów kierowanych do `main`.
Proces buduje obie usługi przy użyciu Javy 21 i uruchamia testy integracyjne
z tymczasową instancją PostgreSQL 16 zarządzaną przez Testcontainers.

Testy ArchUnit w module `trouble-ticket-boot` sprawdzają, czy kod wszystkich
czterech modułów przestrzega trzech zasad architektury.

- **Domena** może korzystać tylko z własnego kodu i pakietów `java.*`.
- **Warstwa aplikacji** może dodatkowo korzystać z kodu domeny. Ze Springa
  może używać tylko adnotacji `@Service` i `@Transactional` w pakiecie serwisów.
- **Adaptery wejściowe i wyjściowe** nie mogą zależeć od siebie nawzajem.
  ArchUnit traktuje interfejsy i modele wygenerowane z OpenAPI jako część adaptera REST.

Otwórz `TMF621-Trouble-Ticket-API/pom.xml` jako projekt w IntelliJ IDEA.
Ustaw zmienną `JAVA_HOME` tak, aby wskazywała na JDK 21. Uruchom Dockera,
aby Testcontainers mógł uruchomić PostgreSQL na potrzeby testów.
W katalogu głównym repozytorium uruchom Maven Wrapper.

```sh
./mvnw clean verify
```

W systemie Windows użyj `mvnw.cmd clean verify`. Aby zbudować jedną usługę
wraz z jej zależnościami, dodaj `-pl :trouble-ticket-boot -am` lub
`-pl :auth-server -am`. Wykonywalne pliki JAR trafiają odpowiednio do katalogów
`microservices/trouble-ticket-api/trouble-ticket-boot/target/`
oraz `microservices/auth-server/target/`.

## Licencja

Projekt jest udostępniany na warunkach [licencji Apache w wersji 2.0](LICENSE).
[Informacje o składnikach zewnętrznych](THIRD_PARTY_NOTICES.md) zawierają dane
o autorstwie i licencjach specyfikacji TMF621 oraz narzędzia Apache Maven Wrapper.

## Zastrzeżenie

To niezależny projekt o otwartym kodzie źródłowym, który implementuje część
specyfikacji TM Forum TMF621 Trouble Ticket Management API v5.0.1.
Organizacja TM Forum nie jest związana z projektem. Nie udzieliła mu oficjalnego
poparcia ani nie przyznała mu certyfikatu.
