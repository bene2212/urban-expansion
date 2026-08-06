# MineColonies: Urban Expansion

Erweitert [MineColonies](https://www.curseforge.com/minecraft/mc-mods/minecolonies) zu einer
vollständigen Städtebau- und Wirtschaftssimulation (NeoForge, Minecraft 1.21.1). Details zu Vision,
Designprinzipien und Phasenplan siehe [CLAUDE.md](CLAUDE.md).

## Status

**Phase 0 – Projektstruktur** (siehe CLAUDE.md).

Umgesetzt:

- Gradle-Projekt mit NeoForge 1.21.1 (ModDevGradle)
- Modulstruktur (`city`, `economy`, `finance`, `land`, `infrastructure`, `citizens`, `ui`,
  `config`, `network`, `save`, `events`)
- Konfigurationssystem (`com.urbanexpansion.config`)
- Speichersystem (`com.urbanexpansion.save`)
- Eigenes Event-System für lose gekoppelte Module (`com.urbanexpansion.events`)
- Unit-Tests (JUnit 5, über ModDevGradle `unitTest`)

Noch **nicht** umgesetzt (folgt in späteren Phasen): jegliche Spiellogik (Stadtgründung,
Grundstücke, Wirtschaft, Steuern, Bank, Infrastruktur, Bürgerwirtschaft, Rathaus-UI).

## Build

```bash
./gradlew build
```

## Im Client testen

```bash
./gradlew runClient
```

## Tests ausführen

```bash
./gradlew test
```

## Modulübersicht

| Modul            | Verantwortung                                              | Phase   |
|-------------------|-------------------------------------------------------------|---------|
| `city`            | Stadt, Rathaus, Startgebiet                                  | 1       |
| `land`            | Grundstücke (Chunks), Land Value                              | 2 / 3   |
| `economy`         | Coins, Stadtkasse, Einnahmen/Ausgaben                          | 4       |
| `finance`         | Bank, Kredite, Zinsen                                          | 6       |
| `infrastructure`  | Straßen, Wasser, Strom, Effizienz                              | 7 / 8   |
| `citizens`        | Bürgerwirtschaft, Unternehmen                                  | 9 / 10  |
| `ui`              | Rathaus-Verwaltungsoberfläche                                  | 1 / 11  |
| `config`          | Zentrale Konfiguration (`CommonConfig`)                        | 0       |
| `save`            | Persistenz-Zugriffspunkt (`SavedDataAccess`)                   | 0       |
| `events`          | Eigenes Event-System zur Entkopplung der Module                | 0       |
| `network`         | Client-Server-Pakete                                           | –       |

Jedes Modul erhält seine konkreten Klassen erst mit dem zugehörigen Meilenstein, siehe
`package-info.java` je Modul.
