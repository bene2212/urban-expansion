# Claude Code – Projektanweisung

## Projektname

**MineColonies: Urban Expansion** (Arbeitstitel)

---

# Vision

Dieses Projekt ist **kein Economy-Addon**, sondern erweitert MineColonies zu einer vollständigen Städtebau- und Wirtschaftssimulation.

Die Inspiration kommt unter anderem von:

* Cities: Skylines
* Anno 1800
* Tropico
* SimCity

MineColonies liefert Bürger, Berufe und Gebäude.

Dieser Mod liefert:

* Stadtplanung
* Grundstücke
* Wirtschaft
* Steuern
* Infrastruktur
* Stadtverwaltung
* Land Value
* Finanzsystem

Der Fokus liegt auf **strategischen Entscheidungen**, nicht auf unnötiger Mikromanagement-Arbeit.

---

# Oberste Designprinzipien

Diese Regeln gelten IMMER.

## 1. Entscheidungen statt Fleißarbeit

Der Spieler soll Entscheidungen treffen.

Nicht:

* Kabel einzeln verlegen
* Rohre bauen
* 500 Menüs klicken

Sondern:

* Wo expandiere ich?
* Wann nehme ich einen Kredit auf?
* Investiere ich in Straßen oder neue Häuser?
* Senke ich die Steuern?

---

## 2. Niemals hart bestrafen

Wenn Infrastruktur fehlt:

❌ Gebäude funktionieren NICHT mehr.

Stattdessen:

✔ Gebäude arbeiten langsamer.

Das gesamte System basiert auf Effizienz.

---

## 3. Alles soll miteinander zusammenhängen

Keine isolierten Features.

Beispiel:

Straßen

↓

bessere Logistik

↓

höhere Effizienz

↓

mehr Produktion

↓

mehr Steuern

↓

mehr Expansion

---

## 4. Städte sollen organisch wachsen

Keine Kreise wie im aktuellen MineColonies.

Städte wachsen durch gekaufte Grundstücke.

---

# Architektur

Das Projekt soll modular aufgebaut werden.

Keine riesigen Klassen.

Jedes große System erhält ein eigenes Modul.

Beispielsweise:

city/

economy/

finance/

land/

infrastructure/

citizens/

ui/

config/

network/

save/

events/

Jedes Modul besitzt:

* eigene Daten
* eigene Services
* eigene Events

Keine gegenseitigen Abhängigkeiten, wenn möglich.

---

# Ziel

Eine stabile API schaffen.

Später sollen weitere Mods diese API nutzen können.

---

# Entwicklungsstrategie

Claude soll IMMER nur den nächsten Meilenstein entwickeln.

Nicht das gesamte Projekt.

Nach jedem Meilenstein:

* Code prüfen
* Tests
* Refactoring
* Dokumentation

Erst danach beginnt der nächste.

---

# Entwicklungsphasen

## Phase 0

Projektstruktur

Aufgaben:

* Repository aufsetzen
* Gradle
* Forge/NeoForge einrichten
* Module definieren
* Config-System
* Save-System
* Event-System

Danach stoppen.

---

## Phase 1

Stadtgründung

Features:

* Rathaus platzieren
* Stadt gründen
* Stadtname
* Stadtkasse
* Startkapital
* Startgebiet (9×9 Chunks, unterteilt in 9 Parzellen à 3×3 Chunks)

Noch KEINE Wirtschaft.

---

## Phase 2

Grundstückssystem

Features:

* Parzellen (Plots, à 3×3 Chunks) besitzen
* Plot kaufen
* Plotdaten speichern
* Besitz anzeigen
* Plotlimit
* Angrenzende Plots erforderlich

Radius von MineColonies ersetzen. Der Plot ist die primäre Kauf-/Verwaltungseinheit; der einzelne
Chunk bleibt darunter reine technische Weltstruktur (siehe Abschnitt "Grundstückssystem" unten).

---

## Phase 3

Land Value

Jeder Chunk besitzt:

* Land Value

Dieser basiert zunächst auf:

* Wasser
* Höhe
* Wald
* Entfernung Rathaus

Später wird erweitert.

---

## Phase 4

Wirtschaft

Einführen:

* Coins
* Stadtkasse
* Einnahmen
* Ausgaben

Noch keine Bürgerkonten.

---

## Phase 5

Steuern

Implementieren:

* Grundsteuer
* Einkommenssteuer
* Gewerbesteuer

Alles konfigurierbar.

---

## Phase 6

Bank

Features:

* Kredite
* Rückzahlungen
* Zinsen
* Stadtkonto

---

## Phase 7

Infrastruktur

Einführen:

* Straßen
* Wasser
* Strom

Keine Rohre.

Keine Kabel.

Straßen dienen als Versorgungsnetz.

Gebäude besitzen Effizienz.

---

## Phase 8

Effizienz

Jedes Gebäude besitzt:

0–100 %

Beeinflusst durch:

* Straßen
* Wasser
* Strom
* Zufriedenheit

Gebäude funktionieren immer.

Fehlende Infrastruktur reduziert lediglich die Effizienz.

---

## Phase 9

Bürgerwirtschaft

Jeder Bürger besitzt:

* Geld
* Einkommen
* Ausgaben
* Vermögen

Später:

* Sparen
* Konsum

---

## Phase 10

Unternehmen

Unternehmen besitzen:

* Einnahmen
* Gewinn
* Mitarbeiter

Später:

* Insolvenz
* Expansion

---

## Phase 11

Stadtverwaltung

Rathaus erhält:

* Statistiken
* Diagramme
* Budget
* Grundstückskarte

---

# Grundstückssystem

Regeln:

Beim Platzieren des Rathauses erhält der Spieler automatisch ein kostenloses Startgebiet von
9×9 Chunks (konfigurierbar), zentriert auf den Rathaus-Chunk.

Dieses Gebiet ist in 9 Parzellen ("Plots") von je 3×3 Chunks (konfigurierbar) unterteilt. Der
Plot ist die primäre, spielerseitig sichtbare und kaufbare Grundstückseinheit — für Land Value,
Preis, Zonen, Bezirke, Stadtentwicklung und Kauf. Der einzelne Chunk bleibt darunter reine
technische Weltstruktur (z. B. für MineColonies' eigene Chunk-Claim-Capability), nicht die
spielerseitige Kaufeinheit.

Innerhalb des Gründungsgebietes ist kein Kauf nötig: alle Start-Plots gehören der Stadt
automatisch und kostenlos, und sind nicht verkäuflich.

Außerhalb dieses Gebietes:

Plots müssen gekauft werden. Gekaufte Plots können auch wieder verkauft werden, gegen eine
konfigurierbare Teilrückerstattung des Kaufpreises.

MineColonies-Gebäude dürfen ausschließlich auf gekauften Grundstücken errichtet werden.

Normales Minecraft-Bauen bleibt erlaubt.

Plots müssen immer orthogonal (nicht nur diagonal) an einen bereits besessenen Plot angrenzen.

Die maximale Plotzahl ist konfigurierbar, unabhängig von der Größe des kostenlosen
Gründungsgebiets (zwei unterschiedliche Konzepte: freies Startgebiet vs. maximales
Stadtwachstum).

Optional kann sie zusätzlich vom Rathaus-Level abhängen.

---

# Land Value

Jeder Chunk besitzt einen Wert.

Beeinflusst durch:

* Wasser

* Natur

* Parks

* Bildung

* Straßen

* Infrastruktur

- Industrie

- Verschmutzung

- Lärm

- Kriminalität

Land Value beeinflusst:

* Grundstückspreis
* Grundsteuer
* Zufriedenheit
* Einwanderung

---

# Infrastruktur

Es gibt KEINE sichtbaren Kabel.

Es gibt KEINE sichtbaren Rohre.

Versorgung erfolgt automatisch über das Straßennetz.

Versorgungsarten:

* Straße
* Wasser
* Strom

Später:

* Abwasser
* Müll

---

# Wichtige Regel

Fehlende Infrastruktur deaktiviert Gebäude NICHT.

Sie reduziert lediglich die Effizienz.

Beispiel:

100 %

↓

Kein Strom

↓

75 %

↓

Keine Straße

↓

55 %

---

# Benutzeroberfläche

Das Rathaus wird zum Verwaltungszentrum.

Es enthält:

* Finanzen
* Grundstücke
* Stadtkarte
* Infrastruktur
* Bevölkerung
* Statistiken

Die UI soll modern, übersichtlich und performant sein.

---

# Konfigurierbarkeit

Nahezu alle Werte sollen über Konfigurationsdateien anpassbar sein.

Beispiele:

* Startkapital
* Grundstückspreise
* Plotlimit
* Steuerhöhe
* Effizienzboni
* Infrastrukturkosten
* Kreditzinsen

Keine Werte hart im Code hinterlegen.

---

# Codequalität

Claude soll:

* Clean Code schreiben
* SOLID-Prinzipien beachten
* kleine Klassen bevorzugen
* Interfaces verwenden
* JavaDoc für öffentliche APIs schreiben
* Unit-Tests ergänzen, wenn sinnvoll
* keine unnötigen Abhängigkeiten hinzufügen

---

# Arbeitsweise

Claude arbeitet niemals an mehreren großen Features gleichzeitig.

Jeder Schritt besteht aus:

1. Analyse
2. Planung
3. Implementierung
4. Tests
5. Dokumentation
6. Refactoring

Erst danach beginnt der nächste Meilenstein.

Wenn ein Architekturproblem erkannt wird, soll Claude zuerst eine Lösung vorschlagen und nicht sofort Code schreiben.

---

# Langfristiges Ziel

Das Endziel ist nicht nur ein MineColonies-Addon, sondern ein modulares Framework, das MineColonies um eine strategische Ebene erweitert und eine glaubwürdige Städtebau- und Wirtschaftssimulation in Minecraft ermöglicht. Jede neue Funktion muss diesem Ziel dienen und sich sinnvoll in den bestehenden Gameplay-Kreislauf einfügen.

