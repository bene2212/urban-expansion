# Audit des Grundstückssystems

Stand: 15. September 2026  
Sprintbezug: **Phase B, Aufgabe 4 – Bestehendes Grundstückssystem auditieren**

## 1. Ergebnis

Das vorhandene Grundstückssystem verwendet den Plot korrekt als spielerseitig sichtbare Kauf- und
Verwaltungseinheit. Ein `PlotId` adressiert ein relatives Rasterfeld einer `CityId`; die darunter
liegenden `LandPlot`-Datensätze ordnen einzelne Weltchunks technisch einer Stadt zu. Es existiert
kein zweiter konkurrierender Kaufpfad: Command und Rathauskarte delegieren beide an
`PlotManager.purchase` beziehungsweise `PlotManager.sell`.

Der Audit bestätigte die Grundarchitektur und identifizierte mehrere Robustheitslücken. Aufgaben 5
und 6 haben Kauf- und Verkaufsmutationen sowie den Gebäudeschutz inzwischen abgesichert. Offen
bleiben insbesondere Gründungsgebietsüberschneidungen und ungültige Rasterkonfigurationen.

## 2. Datenmodell und Koordinaten

| Ebene | Identität | Persistente Daten | Rolle |
|---|---|---|---|
| Stadt | `CityId(Dimension, Colony-ID)` | Zentrum und bei Gründung eingefrorene Rastergrößen | Referenzrahmen des Plotrasters |
| Plot | `PlotId(CityId, dx, dz)` | Status, Kaufpreis, Land Value, Kaufzeit | primäre Gameplay-/Kaufeinheit |
| Chunk | `ChunkKey(Dimension, ChunkPos)` | Besitzer-`CityId`, Claimzeit | technischer Besitz und MineColonies-Claim |

`originChunkOf`, `chunksOf` und `plotContaining` verwenden dasselbe am Rathaus-Chunk zentrierte
Raster und `Math.floorDiv` für negative Koordinaten. Die vorhandenen Tests decken positive und
negative Nachbarschaft, Startflächen und Legacy-Plotgröße 1 ab. Die Rastergrößen werden je Stadt
persistiert, sodass spätere Configänderungen vorhandene Städte nicht verschieben.

### Offene Rasterkonfiguration

Breite und Höhe des Startgebiets „sollten“ laut Config ein ungerades Vielfaches der Plotgröße sein,
werden aber nicht gemeinsam validiert. Bei geraden oder nicht teilbaren Werten berechnen
`City.startAreaChunks` und `PlotManager.startingAreaPlotIds` unterschiedliche effektive Flächen.
Eine Normalisierung darf nicht stillschweigend bestehende Städte verändern. Vor Aufgabe 5 ist zu
entscheiden, ob neue Konfigurationen beim Laden abgelehnt oder bei Stadtgründung auf ein
dokumentiertes gültiges Raster normalisiert werden; die eingefrorenen Werte müssen anschließend
die tatsächlich gewährte Fläche beschreiben.

## 3. Besitz und Kaufregeln

`PlotManager.purchase` prüft unmittelbar auf dem Serverthread:

1. vorhandenen `City`-Datensatz,
2. Plotbesitz und technische Chunkbelegung – auch durch andere Städte,
3. orthogonale Nachbarschaft,
4. effektives Plotlimit einschließlich Rathaus-Level-Bonus,
5. aktuellen, aus allen Plotchunks berechneten Preis und Kassenstand,
6. die Abbuchung über `EconomyManager`.

Damit werden Doppelkauf und typische parallele Requests auf dem normalen Minecraft-Serverthread
sequenziell validiert. Der Client sendet lediglich relative Plotkoordinaten; der Handler erzeugt
die `CityId` erneut aus dem serverseitigen `CityContext`.

### Behobene API-Invariante

Die öffentliche Kauf- und Verkaufs-API akzeptierte bisher separat eine `CityId` und eine `PlotId`,
ohne ihre enthaltenen Stadtidentitäten zu vergleichen. Interne Aufrufer waren korrekt, externe
API-Nutzer konnten jedoch Kasse, relative Koordinaten und Besitz verschiedener Städte vermischen.
Beide Mutationen lehnen eine solche Kombination nun vor jedem Server-/SavedData-Zugriff mit einem
`IllegalArgumentException` ab. Dies ist ein Programmierfehler, kein regulärer Gameplay-Fehler.

## 4. Plotlimit und Startgebiet

Das Limit zählt kostenlose und gekaufte Plots gemeinsam. Das Startgebiet wird unabhängig davon
gewährt, wie in der Projektspezifikation gefordert. Ist `maxPlotsPerCity` kleiner als die Zahl der
Startplots, bleibt die Stadt gültig, kann aber erst nach einem ausreichend hohen Rathausbonus
weiter wachsen. Dies sollte in Aufgabe 5 als verständlicher Konfigurationshinweis beziehungsweise
Diagnose sichtbar werden; Startplots dürfen nicht zur Einhaltung eines nachträglich kleineren
Limits entfernt werden.

## 5. Persistenz und Konsistenz

Plot- und Chunkebene liegen migrationsfreundlich getrennt in `urbanexpansion_plots` und
`urbanexpansion_land`. Jede Einzelmutation markiert ihren Datensatz dirty. Seit Aufgabe 5 führt der
Kauf alle Welt-, Preis-, Land-Value-, Besitz-, Limit- und Claim-Konfliktprüfungen vor der Abbuchung
aus. Die Commitphase beansprucht danach die Chunks; bei einem Fehler werden bereits gesetzte Claims
rückwärts freigegeben und der volle Preis wird erstattet. Der Plotdatensatz und das Ereignis werden
erst nach einem vollständig erfolgreichen Commit erzeugt.

Seit Aufgabe 6 validiert der Verkauf vor der ersten Freigabe zusätzlich die technische
Chunkzuordnung und die MineColonies-Claims. Schlägt eine Freigabe dennoch fehl, werden bereits
freigegebene Chunks erneut beansprucht; Plotdatensatz und Rückerstattung bleiben unangetastet.

## 6. MineColonies-Claims und Gründungsgebiet

`MineColoniesClaimSync` kapselt die konkrete Claim-API an einer Stelle. Kauf und Verkauf gleichen
jeden technischen Chunk mit MineColonies ab. Beim Gründen werden zunächst alle Startplots und
Chunks eingetragen; anschließend werden von MineColonies automatisch beanspruchte Chunks außerhalb
der eigenen Startfläche freigegeben.

Offen ist die Überschneidung zweier konfigurierter Gründungsgebiete: `LandManager.grantFree`
überschreibt einen vorhandenen Chunkbesitzer ohne Konfliktergebnis. MineColonies' normaler
Rathausabstand reduziert das Risiko, garantiert bei abweichender Startflächengröße aber nicht die
Urban-Expansion-Invariante. Dieses Architekturproblem wird nicht mit einem partiellen Startgebiet
kaschiert. Aufgabe 5 benötigt eine Vorabprüfung und eine definierte Ablehnung oder Kompensation der
Stadtgründung.

## 7. Verkauf

Nur `OWNED`-Plots sind verkäuflich; kostenlose `STARTING_CITY`-Plots bleiben dauerhaft geschützt.
Ein Flood Fill vom Rathausplot verhindert, dass ein Verkauf die verbleibende Stadt trennt. Die
Rückerstattung basiert auf dem gespeicherten ursprünglichen Kaufpreis und dem konfigurierten Anteil.

Der Verkauf prüft nun MineColonies-Gebäude über deren echte Schematic-Corners und laufende Work
Orders über deren Bounding Box. Da Plots vertikale Weltspalten sind, genügt eine horizontale
X/Z-Überlappung. Ein Treffer liefert ein strukturiertes `SaleResult`, bevor Chunk-, Plot- oder
Finanzdaten verändert werden. Der Rathaus-Snapshot verwendet dieselbe Prüfung und bietet für einen
geschützten Plot gar keine Verkaufsaktion an.

## 8. Netzwerk und GUI

Dashboard/Grundstücksbuch und Mutationshandler verwenden den gemeinsamen serverseitigen
`CityContextResolver`. Kauf- und Verkaufspayloads enthalten nur `plotDx/plotDz`. Nach einer Aktion
wird ein vollständiger Plot-Snapshot neu erzeugt; der Clientcache bleibt reine Anzeige.

Offene Punkte:

* Kauf- und Verkaufhandler übersetzen ihre strukturierten Resultate in unmittelbares
  Spielerfeedback.
* Der Snapshot berechnet Terrain, Features und Preise synchron neu und kann Chunks laden.
* Es gibt noch keinen differenziellen Sync und keine Request-Drosselung.
* Die Karte verwendet dieselbe Gebäude-/Work-Order-Prüfung wie die serverseitige Mutation.

Explizites Aktionsfeedback gehört in Aufgabe 5/6 und später Aufgabe 36. Performance- und
Netzwerkoptimierungen gehören in Aufgabe 40/42, sofern vorher kein akutes Messproblem entsteht.

## 9. Priorisierte Folgeschritte

1. **Vor weiterer Stadtgründungsarbeit:** Überschneidung des Startgebiets vor jeder Chunkmutation
   erkennen und das Verhalten bei ungültiger Rasterkonfiguration festlegen.
2. **Aufgabe 7:** Metadaten versionierbar am Plot ergänzen; MineColonies-Daten nicht kopieren.
3. **Aufgabe 8:** Zone als eigenes persistentes Plotattribut und servervalidierte Aktion ergänzen.
