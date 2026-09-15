# Audit des Grundstückssystems

Stand: 15. September 2026  
Sprintbezug: **Phase B, Aufgabe 4 – Bestehendes Grundstückssystem auditieren**

## 1. Ergebnis

Das vorhandene System verwendet den Plot korrekt als spielerseitig sichtbare Kauf- und
Verwaltungseinheit. Ein Plot wird durch relative Rasterkoordinaten zur MineColonies-Kolonie
identifiziert und umfasst darunter mehrere technische Chunks. Es wurde keine parallele
MineColonies-Gebäude- oder Claim-Simulation gefunden. MineColonies' Claim-Daten werden über einen
einzigen Adapter synchronisiert.

Der Kaufpfad ist bereits weitgehend serverautoritativ, aber noch nicht vollständig robust im Sinn
von Aufgabe 5: Plot-, Chunk-, Kassen- und Claim-Daten werden nacheinander verändert und besitzen
keinen Kompensationspfad. Der Verkauf darf vor Aufgabe 6 nicht als fertig gelten, weil er noch
keine MineColonies-Gebäude auf dem Zielplot prüft.

## 2. Datenmodell und Koordinaten

| Bestandteil | Bewertung | Feststellung |
|---|---|---|
| `PlotId` | **korrekt** | `CityId` plus relative Plotkoordinaten; keine absoluten Chunkkoordinaten im sichtbaren Modell. |
| `Plot` | **korrekt** | Status, ursprünglicher Kaufpreis, aggregierter Land Value und Kaufzeit sind mod-eigene Plotdaten. |
| `LandPlot` | **technischer Unterbau** | Ordnet einen einzelnen `ChunkKey` einer Stadt zu und bleibt außerhalb der Spieler-UI. |
| Plot→Chunk | **korrekt für das konfigurierte Standardraster** | `originChunkOf` und `chunksOf` erzeugen disjunkte 3×3-Gruppen um den Rathaus-Chunk. |
| Chunk→Plot | **korrekt** | `floorDiv` behandelt auch negative Weltkoordinaten und bildet jeden Chunk stabil zurück. |
| Startgebiet | **teilweise** | 9×9 mit Plotgröße 3 ergibt korrekt neun kostenlose Plots. Beliebige erlaubte Configwerte sind jedoch nicht zwingend teilbar oder symmetrisch. |

Die Konfiguration beschreibt Breite und Höhe nur als Werte, die ein ungerades Vielfaches der
Plotgröße sein „sollten“. Technisch werden auch andere Werte akzeptiert. Bei gerader Plotanzahl
erzeugt `startingAreaPlotIds` durch den symmetrischen inklusiven Bereich einen Plot mehr; bei
nicht teilbaren Größen decken vollständige Plots nicht exakt die deklarierte Chunkfläche. Diese
Config-Invariante muss vor einer allgemeinen Rasterkorrektur migrationssicher entschieden werden:
Validierung, Normalisierung oder explizite Unterstützung asymmetrischer Ränder beeinflussen
bereits gespeicherte Städte und werden daher nicht still im Audit geändert.

## 3. Besitz und Colony-Zuordnung

Autoritativer Plotbesitz liegt in `PlotSavedData`; `LandSavedData` bildet denselben Besitz je Chunk
für technische Weltabfragen ab. `PlotManager` prüft beim Kauf sowohl den Plotdatensatz als auch
jeden physischen Chunk, sodass sich Plots unterschiedlicher Städte nicht räumlich überschneiden.
Die MineColonies-Zuordnung wird anschließend für jeden Chunk über `MineColoniesClaimSync` gesetzt.

Der Audit hat eine defensive API-Lücke geschlossen: `purchase(server, cityId, plotId)` und
`sell(server, cityId, plotId)` akzeptierten zwei voneinander unabhängige Stadtidentitäten. Die
Netzwerkhandler konstruierten sie zwar bereits konsistent, andere API-Nutzer konnten jedoch einen
fremden `PlotId` übergeben. `PlotId.belongsTo` und das neue Ergebnis `CITY_MISMATCH` lehnen solche
Aufrufe nun vor jeder Daten- oder Geldmutation ab.

Offen bleibt die Konsistenz zwischen den drei Zuständen:

1. Plot in `PlotSavedData`,
2. alle zugehörigen Chunks in `LandSavedData`,
3. MineColonies-Claim je Chunk.

Es gibt weder einen Start-/Ladeaudit noch eine Reparaturfunktion, die fehlende oder fremde Chunks
erkennt. Aufgabe 5 sollte eine Vorabprüfung und einen Kompensationspfad definieren, statt bei einem
Teilproblem einen halb gekauften Plot zu hinterlassen.

## 4. Kaufregeln und Preis

Der Kauf wird auf dem Server ausgeführt und prüft unmittelbar vor der Mutation:

* vorhandenen Plot- oder Chunkbesitz,
* orthogonale Angrenzung an mindestens einen eigenen Plot,
* Basislimit plus optionalen Rathaus-Level-Bonus,
* aktuellen, serverseitig aus der Welt berechneten Preis,
* aktuellen Kassenstand und anschließend nochmals das Ergebnis von `EconomyManager.withdraw`.

Das Plotlimit zählt kostenlose Startplots und gekaufte Plots gemeinsam. Liegt ein konfiguriertes
Limit unter der Anzahl der Startplots, bleibt das kostenlose Gebiet erhalten und nur weitere
Expansion wird blockiert. Das entspricht der Priorität des garantierten Gründungsgebiets, sollte
aber in Aufgabe 5 als Configdiagnose sichtbar gemacht werden.

Der Preis ist die Summe der Chunkpreise. Jeder Chunkpreis basiert auf aktuellem Land Value mal
`coinsPerLandValuePoint`, mindestens `minPrice`. Der beim Kauf gezahlte Betrag wird am Plot
gespeichert und dient später als stabile Rückerstattungsbasis. Summen verwenden derzeit einfache
`long`-Addition ohne Sättigung; extreme zulässige Configwerte könnten überlaufen. Das muss in
Aufgabe 5 zusammen mit atomarer Buchung behoben werden.

Die Berechnung des rathauslevelabhängigen Plotlimits konnte bei extremen Configwerten als `int`
überlaufen und dadurch Käufe fälschlich sperren. Sie rechnet nun intern mit `long` und sättigt bei
`Integer.MAX_VALUE`.

## 5. Persistenz

`PlotSavedData` und `LandSavedData` werden global in der Overworld gespeichert; Dimensionen sind
Bestandteil ihrer Schlüssel. Mutationen markieren den jeweiligen Datensatz als dirty. `Plot`
speichert den Enumstatus derzeit als Namen und liest ihn über `valueOf`. Es gibt keine
Schema-Version, keinen Unknown-Status-Fallback und keinen formalen Abgleich beider SavedData-
Dateien. Das sind Migrationsrisiken für Aufgabe 7 beziehungsweise Aufgabe 41.

Eine `City` friert Startgebiets- und Plotgröße bei Gründung ein. Spätere Configänderungen
verschieben dadurch das Raster vorhandener Städte nicht. Legacy-Städte mit altem Radius werden
mit Plotgröße 1 geladen; eine automatische Gruppierung in 3×3-Plots findet bewusst nicht statt.

## 6. Netzwerk und Multiplayer

Kauf- und Verkaufsrequests enthalten ausschließlich relative Plotkoordinaten. Der Server löst
Spieler, MineColonies-Kolonie und `CityId` erneut über den gemeinsamen `CityContextResolver` auf.
Der Client kann daher weder eine fremde Colony-ID noch Preis, Status oder Rückerstattung vorgeben.

NeoForge verarbeitet die Handler auf dem Serverthread; Kaufprüfungen und Mutationen sind damit auf
einem einzelnen Server seriell. Ein zweiter Request sieht den bereits geänderten Zustand. Das
schützt vor einem gewöhnlichen Doppelkauf, ersetzt aber nicht den fehlenden Rollback bei Fehlern
innerhalb einer mehrstufigen Mutation.

Nach jeder UI-Aktion wird ein vollständiger Grundstückssnapshot an den anfragenden Client gesendet.
Das hält dessen Anzeige aktuell, liefert aber keinen expliziten Ergebniscode. Ein fehlgeschlagener
Kauf oder Verkauf erscheint nur als unveränderte Karte. Aufgabe 5/6 beziehungsweise Aufgabe 36
müssen daraus verständliches Feedback machen.

## 7. GUI-Anbindung

`PlotsCommand` ist die gemeinsame serverseitige Snapshotquelle für Command und Rathausbuch. Der
Snapshot enthält besessene, kaufbare und nicht verfügbare Plots, Footerwerte und ein begrenztes
Terrainbild. Kaufbarkeit wird nur als Vorschau berechnet; der Fachservice validiert beim Klick
erneut.

Die Vorschau unterscheidet fremd belegte Plots und durch das Limit gesperrte Plots im Payload noch
nicht nach Gründen. Außerdem berechnet jeder Snapshot Terrain, Features, Land Value und Preise
synchron neu. Das Pixelbudget begrenzt die Netzlast, verhindert aber nicht alle Chunkloads oder
CPU-Kosten. Diese Punkte gehören in die späteren UI-, Netzwerk- und Performanceaufgaben.

## 8. Priorisierte Folgerungen

### Aufgabe 5 – Grundstückskauf robust fertigstellen

1. Vor der Abbuchung vollständige Plot-/Chunk-/Claim-Voraussetzungen validieren.
2. Preisaddition gegen `long`-Überlauf absichern.
3. Kompensation definieren, falls Claim- oder Persistenzschritte nach der Abbuchung scheitern.
4. Config-Invarianten für Startgebiet, Plotgröße und Mindestlimit migrationssicher festlegen.
5. Strukturiertes Kaufresultat bis zur UI transportieren.

### Aufgabe 6 – Grundstücksverkauf

1. MineColonies-Gebäude und relevante Work Orders im Zielplot serverseitig prüfen.
2. Freigabe aller Chunks vor der Rückerstattung sicherstellen oder kompensieren.
3. Explizite Sicherheitsabfrage und konkretes Fehlerfeedback in der UI ergänzen.

Größere Umbauten, Zonenmetadaten oder neue Kartenlayer wurden in diesem Audit bewusst nicht
vorgezogen.
