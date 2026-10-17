# Project context: Travel tracker (HATEOAS exercise)

A Spring Boot (Maven) REST API with Spring HATEOAS for keeping track of which cities and countries a person has visited.

Base package: `dk.pro3.hateoas_exercise`

## Code style

- Allman braces (opening brace on its own line), 2-space indentation.
- Annotations on the same line as `@Override public ...`.
- Program to interfaces: fields, parameters and return types use `List`, `Map`, `Set`, not `ArrayList`/`HashMap`.
- Return read-only copies of internal collections (`List.copyOf`, `Set.copyOf`).
- Use `java.time.LocalDate`, never `java.util.Date`.
- Use `Optional<T>` for lookups that may find nothing; never return `null` from a repository.
- Validate in constructors/setters and throw `IllegalArgumentException` / `IllegalStateException`; invalid objects must not be able to exist.
- Prefer polymorphism over `instanceof` checks.
- Package names are singular (`controller`, `service`, `repository`).
- Services don't reference HTTP or URLs (no endpoint comments); that belongs in controllers.
- Comments explain concepts, not code: e.g. what a `ConcurrentSkipListMap`, `AtomicLong` or `synchronized` does and why it's used, so the reasoning is clear when re-reading later.

## Domain model

```
Continent 1..* ——— is part of ——— *    Country
Country   1    ——— is part of ——— *    City
Country   0..1 ——— is capital of — 1   City        (a city is capital of at most one country; a country has one capital)
Place {abstract} ← Country, City                   (generalization)
Visit     *    ——— takes place at — 1  Place
Trip      1    ——— consists of ——— 1..* Visit

Place:   name
Country: code (ISO 3166-1 alpha-2)
City:    population
Visit:   arrivalDate, departureDate, journal
Trip:    name, /startDate, /endDate   (derived from visits)
```

### Key design decisions (keep these)

- **Place abstraction.** A visit takes place at a `Place`, which is either a `Country` or a `City`. This gives exactly one path from Visit to Country (a city visit reaches its country via the city), so an impossible state like "Aarhus, France" cannot be expressed and no extra constraint is needed. Do not add a direct Visit → Country association.
- **`Place.getCountry()` is abstract.** `Country` returns `this`, `City` returns its country. Use this instead of `instanceof`.
- **Continent is an enum.** There are seven fixed continents; name and code live together in each constant so they can't be mismatched.
- **Country, City, Visit, Trip are classes**, not enums: they have identity, relationships and data that changes.
- **Country code is the identifier.** Unique and stable; gives readable URLs like `/countries/DK`. Repository methods use `findByCode`, `existsByCode`, `deleteByCode`.
- **A country can span several continents** (`Set<Continent>`, e.g. Russia, Turkey).
- **City registers itself with its country** in its constructor. `Country.addCity` is package-private so only `City` can call it, keeping both sides of the association in sync. `City` is `final` so no subclass can be half-constructed when `this` is passed to `addCity`.
- **A country always has exactly one capital.** The `Country` constructor is private; `Country.create(name, code, continents, capitalName, capitalPopulation)` is the only way to get one. It creates the capital `City` after the constructor has finished (avoids leaking `this`). `setCapital` can move the capital to another city in the country but never to `null`. Saving the country saves the capital too (see aggregates).
- **Removing a city goes through `Country.removeCity`** (public, validated): the city must belong to the country and cannot be the capital. `CityService.deleteCity` also refuses while the city has visits (the domain can't check that, since Country doesn't know about visits).
- **Two aggregates: `Country` (+ its cities) and `Trip` (+ its visits).** Only the roots are stored: `CountryRepository` and `TripRepository` have `save`/`delete`. `CityRepository` and `VisitRepository` are read-only views with no storage of their own; their `InMemory…` implementations get the root repository injected (composition, not inheritance) and flat-map `getCities()` / `getVisits()`. One copy of every object, so nothing has to be kept in sync across repositories. URLs like `/cities/3` and `/visits/5` still exist: resources don't have to map 1:1 to repositories.
- **City, Visit and Trip ids are `Long`, assigned in the constructor** from a `static AtomicLong` (after validation), and `final`. No `setId`; an object never exists without an id. Ids are never reused. Readable URLs for manual testing; tests must not assume specific id values.
- **Derived values are computed, not stored:** `City.isCapital()`, `Visit.getCountry()`, `Trip.getStartDate()` / `getEndDate()` / `getCountries()`.
- **Trip enforces `1..*` visits:** the constructor requires a first visit and the last visit cannot be removed.
- **Visit has no reference to Trip** (navigation is Trip → Visit only).
- **Visit dates are changed together** via `changeDates(...)` so they can be validated as a pair (departure not before arrival).
- **Thread safety.** Beans are shared across request threads. `Country.cities` and `Trip.visits` are `CopyOnWriteArrayList`s; check-then-act methods (`Country.addCity` / `removeCity` / `setCapital` / `getCapital`, `Trip.addVisit` / `removeVisit`) and `Visit.changeDates` + date getters are `synchronized` on their object.
- **Visits are created and removed through `TripService`** (Trip is their aggregate root). `VisitService` only looks up and edits existing visits. A visit's place is given as either a country code or a city id (exactly one); `TripService.findPlace` resolves it.
- **No `updateCountry`:** a country's name, code and continents are `final`; the capital is the only thing that changes (`CountryService.changeCapital`).
- **One `Country` instance per country** (kept in the repository map), so `Set<Country>` deduplicates correctly.
- **Domain classes have no Spring annotations.** Only controllers, services, repositories and assemblers are Spring beans.

## Package structure

```
src/main/java/dk/pro3/hateoas_exercise/
├── HateoasExerciseApplication.java
├── domain/          (plain Java, no Spring; enums/ holds Continent)
├── repository/      (interfaces + InMemory… implementations, @Repository)
├── service/         (use-case logic, throws NotFound exceptions, @Service)
├── exception/       (RuntimeExceptions + ApiExceptionHandler, @RestControllerAdvice)
├── controller/      (to do: @RestController, returns EntityModel / CollectionModel)
└── assembler/       (to do: RepresentationModelAssembler implementations, build links)
```

Request flow: controller → service → repository → controller → assembler adds links → JSON with `_links`.

### Naming conventions

- Repository methods use storage words, following Spring Data: `findAll`, `findByX`, `existsByX`, `save`, `deleteByX`.
- Service methods use use-case words: `getCountry`, `createCountry`, `changeCapital`, `addVisit`, `updatePopulation`, ...
- `save` is an upsert (only on aggregate-root repositories). The service must check `existsByCode` before creating a country, to avoid silently overwriting.
- Implementations are named by how they work: `InMemoryCountryRepository`.

## Existing code

Read the files for details; this is just a map.

**domain/**
- `enums/Continent.java`: enum of the seven continents with code and name.
- `Place.java`: abstract base with `name` and abstract `getCountry()`.
- `Country.java`: aggregate root for cities. Private constructor, `create(...)` factory makes the capital; `removeCity`, `setCapital`.
- `City.java`: `final`, registers itself with its country; `population`, derived `isCapital()`.
- `Visit.java`: place + dates + journal; `changeDates` validates the pair.
- `Trip.java`: aggregate root for visits (1..*); derived start/end dates and countries.

**repository/**
- `CountryRepository` / `InMemoryCountryRepository`: `ConcurrentHashMap` keyed by country code.
- `TripRepository` / `InMemoryTripRepository`: `ConcurrentSkipListMap` keyed by id (creation order).
- `CityRepository` / `InMemoryCityRepository`: read-only view, flat-maps cities from `CountryRepository`.
- `VisitRepository` / `InMemoryVisitRepository`: read-only view, flat-maps visits from `TripRepository`.

**service/**
- `CountryService`: get/list/by continent, `createCountry`, `changeCapital`, `deleteCountry` (refused while visits exist).
- `CityService`: get/list/by name/by country, `createCity`, `updatePopulation`, `deleteCity` (refused for capital or cities with visits).
- `TripService`: get/list/by name, `createTrip`, `renameTrip`, `addVisit`, `removeVisit`, `deleteTrip`; resolves a visit's place from country code or city id.
- `VisitService`: get/list/by country, `changeDates`, `updateJournal`.

**exception/**
- `CountryNotFoundException`, `CountryAlreadyExistsException`, `CityNotFoundException`, `TripNotFoundException`, `VisitNotFoundException`: all `RuntimeException`s with a message built from the code/id.
- `ApiExceptionHandler`: `@RestControllerAdvice` that maps exceptions to 404/409/400 (empty so far; the comment in the file says what it should do).

## Open items / next steps

- **Controllers** returning `EntityModel` / `CollectionModel`, and **assemblers** (`RepresentationModelAssembler`) that add `self`, collection and related-resource links (e.g. city → its country, visit → its place, trip → its visits, country → its capital and cities).
- **Exception handling** with a `@RestControllerAdvice`: `…NotFoundException` → 404, `CountryAlreadyExistsException` and `IllegalStateException` (domain rule refused, e.g. deleting a capital) → 409, `IllegalArgumentException` (invalid input) → 400.
- **Request bodies** for create/update endpoints (e.g. records like `CreateCountryRequest`), since the domain classes can't be deserialized directly (private constructor, required relationships).
- `InMemoryCountryRepository.findAll` returns countries in no particular order (`ConcurrentHashMap`); sort (e.g. by name) if the API needs a stable order. The other repositories already return creation order.
- `CountryService.createCountry` is check-then-act: two simultaneous creates with the same code could overwrite each other. A `saveIfAbsent` using `ConcurrentHashMap.putIfAbsent` would fix it if needed.
- Country codes are case-sensitive (`"dk"` is rejected / not found). Consider `toUpperCase()` in the services.
- **Tests:** `MockMvc` controller tests checking status codes and `_links`; plain unit tests for services and domain rules.
