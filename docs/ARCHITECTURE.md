# Architektur und Bestandsaufnahme

Stand: 15. September 2026  
Sprintbezug: **Phase A und Phase B/Aufgabe 4 – Architektur und Grundstücksaudit**

## 1. Zweck und Systemgrenze

Urban Expansion ist ein serverautoritatives NeoForge-Addon für MineColonies. MineColonies bleibt
die Quelle für Kolonie, Mitgliedschaft, Bürger, Berufe, Gebäude, Rathaus-Level und Happiness. Der
Mod ergänzt eigene Stadt-, Grundstücks-, Finanz- und Verwaltungsdaten. Diese Grenze ist im
vorhandenen Code überwiegend eingehalten: `CityId` referenziert eine MineColonies-Kolonie über
Dimension und Colony-ID; Bürger- und Unternehmensdatensätze verwenden MineColonies-IDs bzw.
Gebäudepositionen als Schlüssel, statt Kolonieobjekte zu kopieren.

Eigene Daten sind nur dort vorgesehen, wo MineColonies das gewünschte City-Builder-System nicht
bereitstellt:

* Stadtkasse, kumulierte Einnahmen/Ausgaben und Kredite,
* kaufbare Plots und die darunterliegenden technischen Chunk-Zuordnungen,
* berechneter Land Value,
* Bürgergeld und Unternehmensbilanzen als zusätzliche Wirtschaftsschicht,
* Karten-Snapshots und UI-Zustand.

## 2. Plattform und Abhängigkeiten

| Bestandteil | Stand |
|---|---|
| Sprache | Java 21 |
| Minecraft | 1.21.1 |
| Mod Loader | NeoForge 21.1.244 |
| Build | Gradle Wrapper, ModDevGradle 2.0.143 |
| MineColonies | 1.1.1368-1.21.1, zur Laufzeit erforderlich |
| BlockUI | 1.0.199-1.21.1-snapshot, Compile-Abhängigkeit; Laufzeit transitiv über MineColonies |
| Tests | JUnit Jupiter 5.10.2 mit ModDevGradle-Unit-Test-Integration |

MineColonies wird nicht in das Mod-JAR eingebettet. `compileOnly` stellt dessen API beim
Kompilieren bereit, `localRuntime` versorgt Entwicklungsclient und Tests, und die generierte
`neoforge.mods.toml` deklariert MineColonies als erforderliche Abhängigkeit mit Lade-Reihenfolge
`AFTER`. Client-only Registrierung ist in `UrbanExpansionModClient` von der gemeinsamen
Initialisierung in `UrbanExpansionMod` getrennt.

## 3. Start und Ereignisfluss

`UrbanExpansionMod` ist der Composition Root der gemeinsamen Seite. Er registriert die Common
Config, Netzwerk-Payloads, Befehle und periodische Tick-Manager. Im Common-Setup werden die
MineColonies-Listener für Kolonie- und Bürger-Lebenszyklen an MineColonies' eigenem Event-Bus
angemeldet. Fachliche Urban-Expansion-Ereignisse werden über den NeoForge-Event-Bus publiziert.

Wesentliche Abläufe:

1. `ColonyCreatedModEvent` → `CityManager.found` → Startplots/Chunks anlegen → MineColonies-Claims
   abgleichen → `CityFoundedEvent`.
2. Server-Ticks → Land-Value-Aktualisierung, Steuern, Kreditzinsen, Löhne,
   Unternehmenszyklen und Happiness-Modifier in jeweils eigenen Managern.
3. Rathaus/Command → Client sendet Request-Payload → Server ermittelt die Kolonie des Spielers,
   baut einen Snapshot → Client öffnet bzw. aktualisiert ein BlockUI-Fenster.
4. Kauf/Verkauf/Kredit → Request an Server → Fachservice validiert und mutiert SavedData →
   aktualisierter Snapshot an den anfragenden Client.

Die eigenen Events (`CityFoundedEvent`, `PlotClaimedEvent`, `PlotSoldEvent`, Treasury-, Steuer- und
Kreditereignisse) sind schlanke immutable Benachrichtigungen. Es existiert kein paralleler eigener
Event-Bus; mit „eigenem Event-System“ ist derzeit die Menge mod-eigener NeoForge-Events gemeint.

## 4. Module und Verantwortlichkeiten

| Package | Verantwortung | Zentrale Klassen | Abhängigkeiten/Anmerkungen |
|---|---|---|---|
| `city` | 1:1-Erweiterung einer Kolonie, Gründung/Löschung und gemeinsamer Serverkontext | `City`, `CityId`, `CityManager`, `CityContextResolver`, `ColonyLifecycleListener` | MineColonies Colony API, `land` beim Lebenszyklus |
| `land` | Plot-Domäne, Chunk-Unterbau, Preis/Land Value, Claim-Sync | `PlotManager`, `LandManager`, `LandValueCalculator`, `MineColoniesClaimSync` | nutzt `city`, `economy`, `infrastructure`; stärkster Integrationsknoten |
| `economy` | alleiniger validierter Zugriff auf die Stadtkasse, Steuern | `EconomyManager`, `TaxManager` | MineColonies liefert Bürger- und Gebäude-Bemessungsdaten |
| `finance` | Kredit und periodische Zinsen | `LoanManager` | Geldfluss ausschließlich über `EconomyManager` |
| `infrastructure` | Straße/Wasser/Strom und Effizienz | `SupplyCalculator`, `InfrastructureManager`, `EfficiencyCalculator` | reale Welt-/Claim-Daten; keine Kabel- oder Rohrdatenbank |
| `citizens` | zusätzliche Bürgerkonten, Unternehmen, Löhne, Happiness | `CitizenEconomyManager`, `BusinessManager`, Cycle-Manager | referenziert MineColonies-Bürger/Gebäude; Happiness nutzt dessen Modifier-API |
| `network` | immutable Payload-DTOs und Codecs | `NetworkHandler`, `DashboardPayload`, `PlotsPayload`, Requests | Protokollversion aktuell `1` |
| `ui` | Snapshot-Erzeugung, Server-Handler und clientseitige BlockUI | `PlotsCommand`, `WindowPlotsPage`, `CityMapController`, `CitySceneRenderer` | aktuell vermischt dieses Package Server- und Clientklassen |
| `config` | eine Common-Config mit fachlichen Untergruppen | `CommonConfig` | Stadt, Land, Land Value, Steuer, Kredit, Infrastruktur, Bürger, Happiness |
| `save` | zentraler Zugriff auf Minecraft `SavedData` | `SavedDataAccess` | globale Daten werden im Overworld-Datenspeicher abgelegt |
| `events` | öffentlich konsumierbare NeoForge-Events | `UrbanExpansionEvent` und konkrete Events | lose Kopplung für künftige Integrationen |

Die Packages sind fachlich sinnvoll geschnitten, aber nicht unabhängig: insbesondere `land` hängt
an mehreren Domänen, während `ui.PlotsCommand` Daten aus Stadt, Land, Infrastruktur, Welt und
MineColonies direkt aggregiert. `CityContextResolver` bündelt nun die serverautoritativ geprüfte
Colony-/City-Zuordnung für Buch, Netzwerkaktionen und spätere Oberflächen. Die fachlichen
Snapshots bleiben absichtlich in ihren jeweiligen Aggregatoren; es wurde keine zweite Kopie der
MineColonies-Domänendaten eingeführt.

## 5. MineColonies-Integration (Ist-Zustand)

### Bereits direkt genutzt

* **Colony und Ownership:** `IColonyManager`, Dimension/ID, `getPermissions().getOwner()` und
  Owner-basierte Colony-Auflösung.
* **Lifecycle:** `ColonyCreatedModEvent`, `ColonyDeletedModEvent`, `CitizenAddedModEvent` und
  `CitizenRemovedModEvent`.
* **Citizens/Jobs:** aktuelle Citizen-Liste und `getJob()`; keine eigene Berufsdatenbank.
* **Buildings:** Server Building Manager, reale Positionen und Gebäudelevel; Rathaus wird gesondert
  erkannt.
* **Happiness:** öffentlicher Happiness-Handler mit `StaticHappinessModifier`, statt eines
  konkurrierenden MineColonies-Happinesswerts.
* **Claims:** MineColonies Claim API sowie derzeit auch konkrete Core-Klasse `Colony` für den
  Abgleich der Grenzen.
* **UI:** vorhandenes Town-Hall-Buch, `BuildingTownHall.View`, `AbstractWindowTownHall` und BlockUI.

### Noch nicht integriert

Work Orders/Builder-Fortschritt, Residenzen/Wohnplätze, Citizen-Skills, detaillierte Jobs,
Gebäude-Arbeiter-/Bewohnerdetails sowie MineColonies-Permissions jenseits der Owner-Auflösung sind
in der aktuellen Verwaltungsansicht noch nicht angebunden. Diese Punkte wurden in Aufgabe 2 gegen
die API geprüft; ihre Umsetzung gehört in die späteren Management-Aufgaben, nicht in eine neue
eigene Datenbank.

Die vollständige Klassifikation einschließlich Jobs, Residenzen, Builder, Work Orders und
Berechtigungen steht in [`MINECOLONIES_INTEGRATION_AUDIT.md`](MINECOLONIES_INTEGRATION_AUDIT.md).
Als kleine sichere Korrektur synchronisiert ein öffentliches MineColonies-Namensereignis nun den
persistierten Anzeigenamen; autoritative Abfragen bleiben bei MineColonies.

## 6. Datenmodell und Persistenz

Alle autoritativen Mod-Daten liegen in Minecraft `SavedData` im Overworld-Datenspeicher. Schlüssel
enthalten bei welträumlichen Daten die Dimension, sodass auch Städte außerhalb der Overworld
abbildbar bleiben.

| SavedData-ID | Inhalt | Zugriffsfassade |
|---|---|---|
| `urbanexpansion_cities` | Stadtidentität, Besitzer, Name, Zentrum, Gründungsraster, Kasse/Summen | `CityManager` |
| `urbanexpansion_plots` | Plotstatus, Kaufpreis, Land Value, Kaufzeit | `PlotManager` |
| `urbanexpansion_land` | technische Chunk→Stadt-Zuordnung und Chunk-Landdaten | `LandManager` |
| `urbanexpansion_loans` | aktive Kredite | `LoanManager` |
| `urbanexpansion_citizens` | zusätzliche Bürgerkonten | `CitizenEconomyManager` |
| `urbanexpansion_businesses` | zusätzliche Unternehmensbilanzen | `BusinessManager` |

Die Datensätze werden nach Mutation explizit als dirty markiert. Eine formale Schema-Version gibt
es noch nicht. `City.load` enthält eine gezielte Legacy-Migration vom alten Radiusfeld zum
rechteckigen Startgebiet und setzt für Altdaten Plotgröße 1. Alt-Kolonien ohne Urban-Expansion-
`City` erhalten derzeit keinen Backfill. Das ist das wichtigste bekannte Persistenzloch.

Die Trennung zwischen `PlotSavedData` und `LandSavedData` ist bewusst: Der Plot ist die
spielerseitige Einheit, einzelne Chunks bleiben der technische Unterbau für Welt- und
MineColonies-Claims. Änderungen müssen beide Ebenen konsistent halten; derzeit gibt es keine
Transaktion/Rollback-Strategie für einen Fehler mitten in einer mehrstufigen Mutation.

## 7. Grundstückssystem

Ein `PlotId` besteht aus `CityId` und relativen Plotkoordinaten zum Rathaus. `PlotManager` ist die
fachliche Fassade und kapselt:

* Plot↔Chunk-Umrechnung,
* kostenloses Startgebiet,
* orthogonale Angrenzung und zusammenhängende Reststadt,
* festes plus optional rathauslevelabhängiges Plotlimit,
* Überschneidungsprüfung über die technische Chunk-Belegung,
* Preis als Summe des Land Value aller enthaltenen Chunks,
* Kassenbuchung über `EconomyManager`,
* MineColonies Claim/Unclaim und Events.

Kauf und Verkauf laufen auf dem Serverthread und sind damit innerhalb eines Servers sequenziell.
Der Kauf prüft den Zustand unmittelbar vor der Buchung erneut. Der Verkauf verhindert
Startplot-Verkauf und eine Trennung der Stadt, prüft aber **noch nicht**, ob MineColonies-Gebäude
oder andere schützenswerte Strukturen auf dem Plot liegen. Aufgabe 6 muss diese Lücke vor einem
vollwertigen Verkauf schließen.

Der vollständige Datenmodell-, Persistenz-, Netzwerk- und GUI-Audit steht in
[`PLOT_SYSTEM_AUDIT.md`](PLOT_SYSTEM_AUDIT.md). Dabei wurden insbesondere die fehlende atomare
Mutation, nicht erzwungene Config-Rasterinvarianten und fehlendes Action-Feedback bestätigt. Als
sichere Korrekturen lehnt die öffentliche Fassade nun abweichende City-/Plot-Identitäten vor jeder
Mutation ab und schützt die Plotlimitberechnung gegen Integer-Überlauf.

## 8. Netzwerk und Berechtigungen

NeoForge Custom Payloads bilden zwei Snapshot-Kanäle (Dashboard, Plots) und sechs Requests
(Dashboard, Plots, Kauf, Verkauf, Kreditaufnahme, Rückzahlung). Clientbound Handler werden auf
dedizierten Servern durch Dist-Guards nicht klassengeladen; das verhindert Client-Classloading-
Fehler. Autoritative Fachobjekte werden nicht an den Client übergeben, sondern speziell kodierte
Anzeige-Snapshots.

Positive Eigenschaften:

* Mutation ausschließlich serverseitig,
* Stadt/Plot werden serverseitig aus der Colony des Senders abgeleitet; der Client sendet nur
  relative Plotkoordinaten bzw. Kreditbetrag,
* Fachservices validieren Guthaben, Besitz, Limit und Nachbarschaft erneut,
* Clientcache ist reine Anzeige und wird nach Aktionen ersetzt.

Offene Punkte:

* `getIColonyByOwner` beschränkt die Verwaltung implizit auf Eigentümer. Das ist sicher, bildet
  aber MineColonies-Officer-/Rank-Permissions nicht ab.
* Handler ignorieren fachliche Fehlerergebnisse und schicken nur einen unveränderten Snapshot.
  Explizites Erfolgs-/Fehlerfeedback fehlt.
* Payload-Größen sind besonders beim Terrainbild relevant. Es gibt bereits ein Pixelbudget, aber
  keine inkrementellen/differenziellen Kartenupdates.
* Eine dokumentierte Kompatibilitäts-/Migrationsstrategie für Protokollversionen fehlt.

## 9. Rathaus-GUI und Karten

Die Client-Integration hängt zwei Bookmarks an alle `AbstractWindowTownHall`-Seiten. Dashboard und
Grundstücksseite nutzen MineColonies' Town-Hall-Ansicht und BlockUI, bleiben aber eigene Fenster.
Beim erstmaligen Öffnen des Rathauses wird ein Grundstücks-Snapshot angefordert.

### 2D

Die 2D-Karte verwendet `ZoomDragView`, eine serverseitig erzeugte RGB-Terraintextur, Plot-Overlay,
Chunk-/Plotgrenzen, Auswahl und Detailpanel. Auswahl und Viewport werden bei Snapshot-Aktualisierung
weitergereicht. Die Snapshot-Erzeugung tastet Weltchunks serverseitig ab; sie ist mit 402 Zeilen
bereits ein deutlicher Aggregations- und Performance-Hotspot.

### 3D

Die existierende 3D-Implementierung wird nicht ersetzt. `CityMapController` wechselt denselben
Kartenkontext zwischen 2D/3D und Buch/Vollbild. `CityMapCamera` verwaltet orthografische Kamera,
Bounds, Fit, Pan, Rotation und Cursor-Zoom. `CitySceneRenderer`:

* liest nur bereits geladene Clientchunks,
* sampelt inkrementell 128 Säulen pro Frame und maximal die oberen 32 Blöcke,
* begrenzt Radius (160 Blöcke), Geometrie (120.000 Blöcke) und Renderziel (1024 Pixel),
* cached GPU-Geometrie/Renderziel und rendert Änderungen gedrosselt mit 10 Hz,
* stellt Renderzustand wieder her und gibt Ressourcen beim Schließen frei.

Noch nicht vorhanden sind 3D-Picking, Plot-/Gebäude-Overlays, Entities, Block-Entity-Renderer und
ein vollständiges Profiling großer Kolonien. Die aktuelle Implementierung ist ausdrücklich ein
Fundament und kein zweites Welt-Rendering-System.

## 10. Konfiguration

`CommonConfig` enthält getrennte Gruppen für Debug, Stadt, Land, Land Value, Steuern, Finanzen,
Infrastruktur, Effizienz, Bürgerwirtschaft und Happiness. Gameplay-Werte wie Startkapital,
Gebiets-/Plotgröße, Limit, Rückerstattung, Preisfaktoren, Intervalle, Steuern, Zinsen und
Effizienzabzüge sind konfigurierbar. Bei einer Stadtgründung werden Rastergrößen bewusst in der
`City` eingefroren, damit spätere Configänderungen vorhandene Koordinatensysteme nicht verschieben.

Technische UI-/Rendering-Grenzen sind derzeit teils bewusst Konstanten. Spätere Aufgabe 45 sollte
nur Werte konfigurieren, die Betreiber realistisch abstimmen müssen; reine interne Budgets sollten
nicht ohne Grund Teil der Nutzerkonfiguration werden.

## 11. Tests und Qualität

Das Projekt besitzt Unit-Tests für Domänenobjekte, NBT-Roundtrips, reine Kauf-/Verkaufsregeln,
Berechnungen, Payload-Codecs und Kamera-/2D-Transformation. Die Tests laufen in einer echten
ModDevGradle/FML-Testumgebung. Nicht automatisiert sind derzeit:

* MineColonies Lifecycle und tatsächlicher Claim-Sync,
* Netzwerkberechtigungen und parallele Aktionen,
* Weltneustart mit allen SavedData-Dateien,
* BlockUI-Interaktion und 2D/3D-Rendering,
* große Kolonien und Kartenprofiling,
* dedizierter Server-Start sowie der vollständige Gameplay-Flow.

Es wurden keine `TODO`, `FIXME`, `HACK` oder `XXX` im Quellbaum gefunden. Fehlende Marker bedeuten
nicht, dass die unten dokumentierten Schulden erledigt sind.

## 12. Technische Schulden und Risiken (priorisiert)

1. **P0 – Verkauf mit Gebäuden:** `PlotManager.sell` gibt Chunks frei, ohne MineColonies-Gebäude
   auf dem Zielplot zu sperren. Vor Aufgabe 6 ist Verkauf nicht robust fertig.
2. **P0 – Berechtigungsmodell:** Owner-Auflösung ist sicher, aber nicht deckungsgleich mit den
   MineColonies-Rängen/Aktionsrechten. Der Audit bestätigt `IPermissions` als öffentliche API;
   Aufgabe 3/34 muss daraus eine zentrale, ausdrücklich definierte Urban-Expansion-Policy bilden.
3. **P1 – Keine Bestandsmigration:** Vor Installation bestehende Kolonien erhalten keine `City`;
   Alt-Chunkkäufe werden nicht automatisch in das neue Raster gruppiert.
4. **P1 – Mehrstufige Mutationen:** Kasse, Plotdaten, Chunkdaten und MineColonies-Claims besitzen
   keinen atomaren Commit oder Kompensationspfad.
5. **P1 – Große UI-Klasse:** `WindowPlotsPage` hat über 1.100 Zeilen und vereint Layout,
   dynamische Textur, Map-Layer, Auswahl, Detaildarstellung und Aktionen. Erst nach den
   Architektur-/Datenquellenaufgaben gezielt zerlegen, nicht blind neu schreiben.
6. **P1 – Teure Snapshot-Erzeugung:** `PlotsCommand` liest Terrain, Biom, Höhe, Features und Land
   Value synchron bei jeder Anfrage/Aktion. Pixelbudget schützt die Payload, aber nicht alle
   Chunkloads/CPU-Kosten.
7. **P1 – Verstreute fachliche MineColonies-Reads:** Die gemeinsame Kontextauflösung ist zentral,
   Dashboard, Plots und Tick-Manager lesen ihre jeweils benötigten Citizens/Buildings aber noch
   direkt. Weitere View-Model-Adapter erst bei echter Wiederverwendung in den Management-Aufgaben
   ergänzen, ohne Daten zu spiegeln.
8. **P2 – Client/Server-Klassen im selben Package:** Dist-Guards funktionieren, die physische
   Trennung ist jedoch leicht versehentlich zu verletzen.
9. **P2 – Fehlendes Action-Feedback:** Netzwerkhandler verwerfen Service-Ergebnisse; UI kann den
   Grund eines fehlgeschlagenen Kaufs/Verkaufs nicht anzeigen.
10. **P2 – Keine Schema-Versionen:** Einzelne Legacy-Fallbacks existieren, aber kein einheitliches
    migrationsfreundliches Schema pro SavedData.
11. **P2 – Dokumentationsdrift:** README bezeichnet den Stand als abgeschlossene Phase 11, während
    der neue Sprint mehrere dieser Bereiche bewusst als teilweise implementiert einstuft.

## 13. Empfohlene Reihenfolge ab hier

Phase A sowie der Grundstücksaudit aus Aufgabe 4 sind abgeschlossen. Der nächste Schritt ist
**Aufgabe 5 – Grundstückskauf robust fertigstellen**:

1. alle Plot-, Chunk- und Claim-Voraussetzungen vor der Kassenbuchung prüfen,
2. Preisberechnung gegen numerischen Überlauf absichern,
3. einen Kompensationspfad für Fehler nach der Abbuchung definieren,
4. Startgebiets-/Plotgrößen-Invarianten migrationssicher festlegen,
5. strukturierte Kaufresultate bis zur UI transportieren.

Große Refactorings, Zonen, neue 3D-Funktionen oder Management-Ansichten werden in diesem Schritt
bewusst nicht vorgezogen.
