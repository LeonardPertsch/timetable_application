# Dienstplan — Automatische Dienstplanung für Pflegeeinrichtungen

Eine vollständige Web-Anwendung zur automatischen und manuellen Dienstplanung für Pflegeeinrichtungen.

## Voraussetzungen

- Java 21 oder höher
- Maven 3.9+
- (Optional für Produktion) PostgreSQL 14+

## Start mit H2 (lokale Entwicklung)

```bash
cd timetable_application
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Die Anwendung startet auf **http://localhost:8080**

## Start mit PostgreSQL (Produktion)

1. Datenbank anlegen:
```sql
CREATE DATABASE dienstplan;
CREATE USER dienstplan WITH PASSWORD 'dienstplan';
GRANT ALL PRIVILEGES ON DATABASE dienstplan TO dienstplan;
```

2. Anwendung starten:
```bash
mvn spring-boot:run
```

Oder als JAR:
```bash
mvn package -DskipTests
java -jar target/dienstplan-1.0.0.jar
```

## Test-Accounts

| Benutzername | Passwort    | Rolle       |
|--------------|-------------|-------------|
| admin        | admin123    | Administrator |
| planer       | planer123   | Planer      |
| mueller      | mueller123  | Mitarbeiter |

## Maven-Befehle

```bash
# Kompilieren
mvn compile

# Tests ausführen
mvn test -Dspring-boot.run.profiles=dev

# JAR bauen
mvn package -DskipTests

# Starten (Dev-Profil)
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## Wichtigste Funktionen

### Automatische Dienstplanberechnung
Der Planungsalgorithmus beachtet folgende **harte Regeln** (werden nie gebrochen):
- Kein Dienst während genehmigten Urlaubs
- Kein Dienst bei Krankmeldung
- Keine Frühschicht direkt nach Nachtschicht
- Mindestens 11 Stunden Ruhezeit zwischen zwei Diensten
- Maximale aufeinanderfolgende Arbeitstage
- Qualifikationsanforderungen pro Diensttyp
- Maximale Dienste pro Woche

Sowie **weiche Regeln** (werden nach Möglichkeit beachtet):
- Wunschfrei und Wunschdienst
- Faire Verteilung von Nachtdiensten
- Faire Verteilung von Wochenenddiensten
- Wochenstunden-Balance

### Rollen
- **Administrator**: Voller Zugriff, Benutzerverwaltung
- **Planer**: Dienstpläne erstellen, Mitarbeiter verwalten
- **Mitarbeiter**: Eigene Verfügbarkeit und Wünsche eintragen

### H2-Konsole (nur Dev)
Erreichbar unter http://localhost:8080/h2-console
- JDBC URL: `jdbc:h2:mem:dienstplan`
- Benutzername: `sa`
- Passwort: (leer)
