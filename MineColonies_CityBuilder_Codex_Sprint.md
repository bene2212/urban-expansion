# MineColonies City-Builder Expansion — Codex Development Sprint

> **Ziel dieses Dokuments:** Dieses Dokument dient als Arbeitsplan für einen längeren Codex-Entwicklungssprint. Die Aufgaben sollen **in Reihenfolge** bearbeitet werden. Codex soll nicht nur Vorschläge machen, sondern den bestehenden Code untersuchen, Änderungen implementieren, kompilieren/testen und auftretende Fehler beheben.

---

## 0. Projektvision

Dieses Projekt ist **keine Neuimplementierung von MineColonies**.

MineColonies bleibt die Grundlage für:
- Kolonien
- Kolonisten
- Berufe und Arbeiter
- Gebäude
- Gebäudelevel
- Wohnplätze
- Work Orders / Bauaufträge
- Builder und Baufortschritt
- vorhandene Bedürfnisse und Mechaniken
- bestehende Colony-/Citizen-/Building-Daten

Die Erweiterung soll MineColonies in Richtung eines umfangreicheren **Städtebau- und Management-Simulators innerhalb von Minecraft** entwickeln.

Neue Systeme sollen auf MineColonies aufbauen, beispielsweise:
- Stadtplanung
- Grundstücke
- Karten- und Verwaltungsansichten
- 2D-/3D-Stadtansicht
- Zonen und Nutzungskonzepte
- Stadtstatistiken
- zusätzliche Managementinformationen
- Progression der Verwaltung
- Digitalisierung
- späterer Tablet-Zugriff
- Wirtschaft, Infrastruktur und weitere City-Builder-Systeme

**MineColonies ist die Source of Truth für alles, was MineColonies bereits verwaltet.**

---

# 1. Globale Regeln für ALLE Aufgaben

Diese Regeln gelten für jede einzelne Aufgabe in diesem Dokument.

## 1.1 Erst analysieren, dann implementieren

Vor jeder Änderung:

1. Relevante bestehende Klassen, Packages und Systeme suchen.
2. Prüfen, ob bereits eine teilweise Implementierung existiert.
3. Prüfen, welche MineColonies-APIs, Klassen oder Daten dafür verfügbar sind.
4. Bestehende Architektur weiterverwenden.
5. Erst danach Änderungen implementieren.

Keine zweite Implementierung erstellen, nur weil die bestehende Architektur nicht sofort offensichtlich ist.

## 1.2 MineColonies nicht duplizieren

Bevor ein neues System eingeführt wird, ausdrücklich prüfen:

> Gibt es diese Funktion oder die zugrunde liegenden Daten bereits in MineColonies?

Falls ja:
- MineColonies-Daten verwenden.
- Bestehende API integrieren.
- Nur die zusätzliche Funktionalität dieses Mods ergänzen.

Insbesondere **keine parallelen Systeme** für:
- Citizens
- Buildings
- Jobs
- Residences
- Work Orders
- Colony Membership
- Builder Progress
- vorhandene MineColonies-Ressourcen

erstellen.

## 1.3 Bestehenden Projektcode respektieren

- Keine funktionierenden Systeme unnötig neu schreiben.
- Bestehende Naming Conventions verwenden.
- Bestehende Packages sinnvoll erweitern.
- Wiederverwendbare Komponenten bevorzugen.
- Keine riesigen God Classes erzeugen.
- UI, Datenmodell und Netzwerklogik sauber trennen.
- Keine Hardcodes, wenn Daten bereits dynamisch verfügbar sind.

## 1.4 Client/Server sauber behandeln

Minecraft ist Client/Server-basiert.

Für jede Funktion prüfen:
- Welche Daten gehören auf den Server?
- Welche Daten darf der Client nur anzeigen?
- Welche Aktion muss serverseitig validiert werden?
- Welche Daten müssen synchronisiert werden?

Der Client darf keine autoritative Spiellogik kontrollieren.

Insbesondere Grundstückskäufe, Besitzänderungen, Berechtigungen und spätere Wirtschaftsdaten müssen serverseitig validiert werden.

## 1.5 Persistenz

Neue persistente Daten müssen:
- gespeichert werden,
- nach Weltneustart weiterhin existieren,
- sauber geladen werden,
- möglichst migrationsfreundlich strukturiert sein.

Keine Daten ausschließlich in Screens oder Client-Caches speichern, wenn sie Gameplay-Relevanz besitzen.

## 1.6 Nach jeder Aufgabe

Nach jeder Implementierung:

1. Projekt kompilieren.
2. Compilerfehler beheben.
3. Relevante Tests ausführen, falls vorhanden.
4. Offensichtliche Null-/Edge-Cases prüfen.
5. Imports und ungenutzten Code aufräumen.
6. Kurz dokumentieren, welche Dateien geändert wurden.
7. Offene Probleme nennen.

Nicht mit einer kaputten Build-Version zur nächsten Aufgabe wechseln.

---

# PHASE A — BESTANDSAUFNAHME UND ARCHITEKTUR

## Aufgabe 1 — Vollständige Projektanalyse

Analysiere das gesamte bestehende Mod-Projekt.

Identifiziere:
- Mod Loader und Minecraft-Version
- verwendete MineColonies-Version
- vorhandene MineColonies-Integrationen
- Town-Hall-bezogene Klassen
- GUI-/Screen-System
- Netzwerk-/Packet-System
- persistente Daten
- Grundstückssystem
- Kartenimplementierung
- vorhandene 2D-/3D-Ansätze
- Rendering-Code
- Permissions
- vorhandene TODOs
- technische Schulden

Erstelle oder aktualisiere anschließend:

`docs/ARCHITECTURE.md`

Dokumentiere dort die tatsächliche Architektur des Projekts.

**Noch keine große Neuimplementierung durchführen.**

---

## Aufgabe 2 — MineColonies Integration Audit

Untersuche gezielt, welche Funktionen aktuell selbst implementiert wurden, obwohl MineColonies möglicherweise bereits passende Daten oder APIs anbietet.

Besonders prüfen:
- Colony
- Citizen
- Building
- Building Level
- Work Orders
- Jobs
- Residences
- Builder
- Colony Permissions
- Colony Ownership

Erstelle eine Liste:

- bereits korrekt integriert
- sollte auf MineColonies umgestellt werden
- wirklich mod-eigene Funktionalität

Kleine sichere Verbesserungen dürfen direkt durchgeführt werden.

---

## Aufgabe 3 — Gemeinsame City-Daten-Schicht

Prüfe, ob UI-Klassen MineColonies-Daten direkt an vielen verschiedenen Stellen abfragen.

Falls nötig, führe eine **schlanke Adapter-/Service-Schicht** ein, über die unsere zusätzlichen City-Builder-UIs auf MineColonies-Daten zugreifen können.

Wichtig:
- MineColonies bleibt Source of Truth.
- Keine Kopie der Colony-Datenbank erstellen.
- Adapter sollen Daten lediglich sinnvoll für unsere Systeme bereitstellen.

Ziel:
Ein späteres Tablet, Town-Hall-Buch und Computer-GUI können dieselben Datenquellen verwenden.

---

# PHASE B — GRUNDSTÜCKSSYSTEM

## Aufgabe 4 — Bestehendes Grundstückssystem auditieren

Analysiere die aktuelle Grundstücks-/Chunk-Implementierung vollständig.

Prüfe:
- Datenmodell
- Besitz
- Colony-Zuordnung
- Chunk-Koordinaten
- Kaufstatus
- Preis
- Persistenz
- Netzwerk-Sync
- GUI-Anbindung

Bestehende Implementierung verbessern statt parallel neu bauen.

---

## Aufgabe 5 — Grundstückskauf robust fertigstellen

Stelle sicher, dass Grundstücke zuverlässig gekauft werden können.

Serverseitig validieren:
- Spieler gehört zur entsprechenden Colony bzw. besitzt ausreichende Rechte.
- Chunk ist gültig.
- Grundstück ist noch verfügbar.
- Kauf ist nach den aktuellen Regeln erlaubt.
- Preis kann bezahlt werden, sofern bereits ein Wirtschaftssystem existiert.
- Race Conditions/Doppelkauf werden verhindert.

Nach erfolgreichem Kauf:
- speichern
- synchronisieren
- UI aktualisieren

---

## Aufgabe 6 — Grundstücksverkauf

Implementiere, sofern noch nicht vorhanden, einen sauberen Verkauf/Rückgabe-Mechanismus.

Berücksichtige:
- Berechtigungen
- Gebäude auf dem Grundstück
- MineColonies-Strukturen
- mögliche Abhängigkeiten
- Sicherheitsabfrage im UI

Keine MineColonies-Gebäude zerstören, ohne dass dies explizit Teil der Spielregel ist.

---

## Aufgabe 7 — Grundstücks-Metadaten

Erweitere Grundstücke um sinnvolle mod-eigene Metadaten, ohne MineColonies-Daten zu duplizieren.

Mögliche Daten:
- Anzeigename
- Nutzungstyp
- Kaufdatum/Game-Time
- optionaler Status
- Notizen/Tags, falls sinnvoll

Struktur migrationsfreundlich halten.

---

## Aufgabe 8 — Grundstückskategorien / Zonen-Grundlage

Implementiere eine Grundlage für Stadtzonen.

Beispielkategorien:
- Unassigned
- Residential
- Commercial
- Industrial
- Civic
- Infrastructure
- Special

Noch keine riesige Simulation daran hängen.

Ziel ist zunächst:
- Datenmodell
- Persistenz
- Änderung über UI
- Rendering auf Karte

---

# PHASE C — TOWN-HALL-BUCH UND 2D-KARTE

## Aufgabe 9 — Town-Hall-GUI Architektur prüfen

Analysiere das bestehende Buch-GUI.

Ziel:
- Screens nicht unnötig neu bauen.
- gemeinsame Komponenten identifizieren.
- Rendering und Gameplay-Logik trennen.
- responsive Skalierung innerhalb sinnvoller Minecraft-GUI-Grenzen.

Behalte den bestehenden visuellen Buchstil.

---

## Aufgabe 10 — Grundstücksseite vollständig verbinden

Die Grundstücksseite soll funktional komplett werden.

Linke Buchseite:
- programmatisch gerenderte Stadt-/Chunkkarte

Rechte Buchseite:
- Details zum ausgewählten Grundstück

Darstellen, sofern verfügbar:
- Koordinaten
- Status
- Besitzer/Colony
- Nutzung/Zoning
- Preis
- enthaltene relevante MineColonies-Gebäude
- mögliche Aktionen

Keine Informationen erfinden, wenn MineColonies sie nicht bereitstellt.

---

## Aufgabe 11 — Karten-Selektion

Implementiere robuste Mausinteraktion.

Benötigt:
- Hover über Chunk/Grundstück
- visuelles Highlight
- Klick zur Auswahl
- ausgewählter Chunk bleibt markiert
- rechte Detailseite aktualisiert sich
- Tooltips bei sinnvollen Informationen

---

## Aufgabe 12 — Karten-Navigation

Verbessere Navigation:

- Drag/Pan
- Zoom
- sinnvolle Zoomgrenzen
- Reset/Center
- Zentrierung auf Colony/Town Hall
- optional Zentrierung auf ausgewähltes Objekt

Navigation soll sich direkt und stabil anfühlen.

---

## Aufgabe 13 — Karten-Layer-System

Implementiere ein erweiterbares Layer-System.

Mögliche Layer:
- Grundstücke
- Zonen
- MineColonies-Gebäude
- Straßen, sofern Daten vorhanden
- Bürger nur falls performant sinnvoll
- Baustellen/Work Orders

Layer müssen einzeln aktivierbar sein.

Architektur so gestalten, dass später weitere Layer ergänzt werden können.

---

## Aufgabe 14 — Gebäude auf 2D-Karte

Zeige MineColonies-Gebäude auf der Karte anhand tatsächlicher MineColonies-Daten.

Wenn möglich:
- Gebäudetyp
- Position
- Level
- Bau-/Upgrade-Status

Klick auf Gebäude soll später Detailansicht ermöglichen.

---

# PHASE D — 3D-STADTANSICHT

## Aufgabe 15 — Bestehende 3D-Implementierung analysieren

Falls bereits 3D-Code existiert:
- vollständig untersuchen
- weiterverwenden
- Probleme identifizieren

Nicht einfach ein zweites Rendering-System daneben setzen.

---

## Aufgabe 16 — 2D / 3D / Vollbild-Steuerung

Die bereits geplanten drei Buttons der Karte vollständig funktional machen:

- `2D`
- `3D`
- `Fullscreen`

Zustände sauber verwalten.

Wechsel darf Auswahl und relevante Kartenposition nicht unnötig verlieren.

---

## Aufgabe 17 — Dynamische 3D-Kamera

Implementiere eine Kamera, deren Entfernung automatisch zur Stadtgröße passt.

Die Kamera soll:
- Colony Bounds bestimmen
- sinnvollen Mittelpunkt berechnen
- Entfernung/FOV so wählen, dass die Stadt sichtbar ist
- bei kleinen Kolonien näher sein
- bei großen Städten weiter herauszoomen

Keine festen Werte verwenden, die nur bei einer Stadtgröße funktionieren.

---

## Aufgabe 18 — 3D-Kamerasteuerung

Implementiere:
- Rotation
- Zoom
- Pan/Fokus, sofern sinnvoll
- Reset
- Focus Selected

Steuerung soll möglichst intuitiv sein.

---

## Aufgabe 19 — 3D-Selektion

Ermögliche Auswahl von Grundstücken bzw. relevanten Objekten in der 3D-Ansicht.

Auswahl soll dieselbe Detailinformation verwenden wie 2D.

Keine zweite getrennte Detail-Datenlogik bauen.

---

## Aufgabe 20 — 3D-Performance

Profile die 3D-Ansicht.

Prüfe:
- unnötige Chunk-/Block-Abfragen pro Frame
- wiederholte MineColonies-Abfragen
- Caching
- Render Distance
- große Kolonien

Optimierungen nur dort durchführen, wo sie sinnvoll sind.

Keine vorzeitige komplizierte Architektur ohne messbaren Nutzen.

---

# PHASE E — MINECOLONIES MANAGEMENT-INTEGRATION

## Aufgabe 21 — Citizen-Übersicht

Erstelle/verbessere eine Verwaltungsansicht für Bürger.

**Keine eigene Citizen-Datenbank.**

Daten direkt aus MineColonies beziehen.

Sinnvolle Informationen:
- Name
- Beruf
- Arbeitsplatz
- Wohnort
- Level/Skills, sofern API verfügbar
- aktueller Zustand/Status, sofern verfügbar

Filter und Suche ergänzen, wenn passend.

---

## Aufgabe 22 — Citizen-Detailansicht

Beim Auswählen eines Bürgers zusätzliche MineColonies-Daten anzeigen.

Nur Informationen verwenden, die tatsächlich verfügbar sind.

Wenn Aktionen bereits von MineColonies angeboten werden, nicht unnötig duplizieren.

Unser UI dient primär als zusätzliche Stadtverwaltungsansicht.

---

## Aufgabe 23 — Gebäudeübersicht

Erstelle eine zentrale Übersicht der MineColonies-Gebäude.

Anzeigen:
- Typ
- Level
- Position
- Arbeiter
- Bewohner, wenn relevant
- Upgrade-/Bauzustand
- Work Order, wenn vorhanden

Filter nach Gebäudetyp und Status.

---

## Aufgabe 24 — Gebäude-Detailansicht

Klick auf Gebäude in Liste oder Karte soll dieselbe Detailansicht öffnen bzw. dieselben Daten anzeigen.

Verknüpfe:
- 2D-Karte
- 3D-Karte
- Gebäudeübersicht

Keine drei separaten Datenimplementierungen.

---

## Aufgabe 25 — Work Orders / Baustellen

Integriere MineColonies Work Orders in die Verwaltungsansicht.

Darstellen:
- aktive Bauprojekte
- Upgrade
- Builder
- Status/Fortschritt, soweit verfügbar
- Standort

Optional auf der Karte hervorheben.

---

# PHASE F — CITY DASHBOARD

## Aufgabe 26 — Stadtübersicht

Baue eine zentrale Town-Hall-Übersicht.

Sie soll MineColonies-Daten zusammenfassen, nicht ersetzen.

Mögliche Kennzahlen:
- Einwohner
- freie Wohnplätze
- beschäftigte Bürger
- Gebäude
- laufende Bauprojekte
- erworbene Grundstücke
- Stadtfläche
- Zonenverteilung

Nur belastbare Daten anzeigen.

---

## Aufgabe 27 — Warnungs-/Hinweissystem

Erstelle eine gemeinsame Darstellung für relevante Verwaltungsprobleme.

Beispiele, sofern aus Daten zuverlässig ableitbar:
- keine freien Wohnplätze
- unbesetzte Arbeitsplätze
- laufende/stockende Bauprojekte
- Grundstücksproblem
- fehlende Berechtigung
- System-/Sync-Fehler

Unterscheide Gameplay-Hinweise und technische Fehler.

---

## Aufgabe 28 — Benachrichtigungsarchitektur

Implementiere eine schlanke Grundlage für mod-eigene Stadtbenachrichtigungen.

Sie darf MineColonies-Notifications ergänzen, aber nicht unnötig kopieren.

Beispiele für **eigene** Ereignisse:
- Grundstück gekauft
- Zone geändert
- neue Verwaltungsfunktion freigeschaltet
- Digitalisierung verfügbar

---

# PHASE G — PROGRESSION UND DIGITALISIERUNG

## Aufgabe 29 — Verwaltungs-Progression

Entwirf und implementiere eine zentrale Progressionslogik für Funktionen unseres Mods.

Grundidee:
Town-Hall-Level bzw. Colony-Fortschritt schaltet zusätzliche Verwaltungsfunktionen frei.

Wichtig:
- MineColonies-Level als vorhandene Information verwenden.
- Keine zweite Gebäude-Level-Logik bauen.
- Unlocks datengetrieben gestalten, soweit sinnvoll.

---

## Aufgabe 30 — Digitalisierung vorbereiten

Implementiere die technische Grundlage für den geplanten Übergang:

**frühes Spiel → Verwaltungsbuch**

**späteres Spiel → Computer**

Beispiel:
Ab einem definierten Town-Hall-Level erscheint eine Meldung wie:

> Die Digitalisierung der Stadtverwaltung schreitet voran.

Die genaue Schwelle soll zentral konfigurierbar sein.

---

## Aufgabe 31 — Gemeinsames View-Model für Buch und Computer

Die spätere Computeroberfläche darf nicht alle Systeme neu implementieren.

Extrahiere bzw. strukturiere gemeinsame Daten-/Action-Schnittstellen so, dass:
- Buch
- Computer
- später Tablet

dieselben Backend-Systeme verwenden.

UI-Layouts dürfen unterschiedlich sein.

---

## Aufgabe 32 — Computer-GUI Grundgerüst

Erstelle das technische Grundgerüst für die spätere moderne Town-Hall-Computeroberfläche.

Noch keine komplette visuelle Neugestaltung erzwingen, wenn Assets fehlen.

Vorbereiten:
- Navigation
- Dashboard
- Map
- Citizens
- Buildings
- Plots
- Notifications

Das bestehende Buch muss weiterhin funktionieren.

---

# PHASE H — TABLET-VORBEREITUNG

## Aufgabe 33 — Remote-Access Architektur

Plane und implementiere die technische Grundlage dafür, dass ein später craftbares Tablet auf die Verwaltungsoberfläche zugreifen kann.

Wichtig:
- keine zweite Datenquelle
- Berechtigungen serverseitig prüfen
- Colony-Kontext eindeutig bestimmen
- Multiplayer berücksichtigen

---

## Aufgabe 34 — Tablet-Berechtigungen

Definiere eine wiederverwendbare Berechtigungsprüfung.

Beispiele:
- darf Verwaltung öffnen
- darf Grundstück kaufen
- darf Grundstück verkaufen
- darf Zone ändern
- darf nur lesen

Wenn MineColonies passende Permissions besitzt, diese bevorzugen oder sinnvoll erweitern.

---

# PHASE I — UX UND POLISHING

## Aufgabe 35 — Gemeinsame UI-Komponenten

Identifiziere wiederkehrende Elemente:

- Buttons
- Tabs
- Tooltips
- Scroll Lists
- Search Fields
- Confirm Dialogs
- Error Messages
- Loading States
- Empty States

Gemeinsame Komponenten nur dort extrahieren, wo tatsächliche Wiederverwendung besteht.

---

## Aufgabe 36 — Tooltips und Feedback

Alle nicht offensichtlichen Interaktionen mit sinnvollen Tooltips versehen.

Feedback für:
- erfolgreiche Aktion
- ungültige Aktion
- fehlende Rechte
- Kauf
- Verkauf
- Zonenänderung

Minecraft-Stil beibehalten.

---

## Aufgabe 37 — Empty/Error States

Screens dürfen bei fehlenden Daten nicht kaputt oder leer wirken.

Beispiele:
- keine Grundstücke
- keine Work Orders
- keine Auswahl
- Colony nicht verfügbar
- Daten noch nicht synchronisiert
- fehlende Permission

Saubere Zustände anzeigen.

---

## Aufgabe 38 — Sound Feedback

Prüfe, welche bestehenden Minecraft-Sounds sinnvoll wiederverwendet werden können.

Subtiles Feedback für:
- Button
- Kauf
- Fehler
- Bestätigung

Keine unnötig lauten oder ständig wiederholten Sounds.

---

# PHASE J — MULTIPLAYER, ROBUSTHEIT UND PERFORMANCE

## Aufgabe 39 — Multiplayer Audit

Teste/analysiere alle neuen Funktionen mit mehreren Spielern.

Besonders:
- zwei Spieler öffnen dasselbe Menü
- gleichzeitiger Grundstückskauf
- Permission-Änderungen
- Colony-Wechsel
- Disconnect
- Datenaktualisierung

Server bleibt autoritativ.

---

## Aufgabe 40 — Netzwerk Audit

Alle eigenen Packets prüfen.

Ziele:
- minimale notwendige Daten
- Validierung
- keine beliebigen Client-Manipulationen
- keine unnötigen Full-State-Syncs
- saubere Fehlerbehandlung

---

## Aufgabe 41 — Persistenz Audit

Welt speichern und neu laden.

Prüfen:
- Grundstücke
- Zonen
- Metadaten
- Progression
- Notifications, falls persistent
- Konfiguration

Bestehende Welten dürfen möglichst nicht beschädigt werden.

---

## Aufgabe 42 — Große Colony testen

Code auf Szenarien mit vielen:
- Citizens
- Buildings
- Plots
- Work Orders

prüfen.

Besonders UI und Kartenrendering profilieren.

Keine teuren vollständigen Scans pro Render-Frame.

---

# PHASE K — CODE QUALITY

## Aufgabe 43 — Null Safety und Defensive Integration

MineColonies-Daten können während:
- Weltwechsel
- Login
- Chunk Loading
- Screen Opening
- Server Sync

temporär fehlen.

Alle Integrationspunkte entsprechend absichern.

Keine Exceptions lediglich verschlucken.

---

## Aufgabe 44 — Logging

Logging vereinheitlichen.

Logs sollen bei Problemen helfen, aber Konsole nicht zuspammen.

Debug-Informationen nur dort, wo sinnvoll.

---

## Aufgabe 45 — Konfiguration

Identifiziere Werte, die nicht hardcoded sein sollten.

Beispiele:
- Digitalisierungs-Level
- Karten-Zoomgrenzen
- Feature-Unlocks
- Grundstücksregeln
- Performance-Limits

Konfiguration nicht unnötig überfrachten.

---

## Aufgabe 46 — Refactoring

Erst jetzt größere Refactorings durchführen.

Ziele:
- Duplikate entfernen
- Verantwortlichkeiten klarer machen
- große Klassen aufteilen, wenn nötig
- gemeinsame APIs konsolidieren

**Kein Refactoring nur um des Refactorings willen.**

---

# PHASE L — ABSCHLUSSPRÜFUNG

## Aufgabe 47 — Gesamter Build

Führe einen vollständigen Build durch.

Alle:
- Compile Errors
- offensichtlichen Warnings
- kaputten Imports
- Ressourcenfehler

beheben.

---

## Aufgabe 48 — Gameplay Flow prüfen

Prüfe folgenden Ablauf als zusammenhängendes System:

1. Colony/Town Hall vorhanden.
2. Verwaltungs-GUI öffnen.
3. Stadtübersicht ansehen.
4. Karte öffnen.
5. Grundstück auswählen.
6. Details ansehen.
7. Grundstück kaufen.
8. Zone zuweisen.
9. MineColonies-Gebäude auf Karte ansehen.
10. Gebäude auswählen.
11. Bürgerdaten öffnen.
12. Work Orders ansehen.
13. 2D → 3D wechseln.
14. Fullscreen öffnen.
15. Welt speichern.
16. Welt neu laden.
17. Daten erneut prüfen.

Fehler direkt beheben.

---

## Aufgabe 49 — Regression Check

Prüfe, dass durch die Erweiterung bestehende MineColonies-Funktionen nicht beschädigt wurden.

Insbesondere:
- Town Hall
- Buildings
- Citizens
- Builder
- Work Orders
- Permissions
- Colony Loading

Unser Mod muss sich **additiv** verhalten.

---

## Aufgabe 50 — Entwicklungsdokumentation aktualisieren

Aktualisiere:

`docs/ARCHITECTURE.md`

und erstelle/aktualisiere:

`docs/ROADMAP.md`

Roadmap strukturieren nach:
- Implemented
- Partially Implemented
- Planned
- Technical Debt
- Bugs / Known Issues

Keine bereits fertigen Features als TODO aufführen.

---

# BONUS-PHASE — NUR WENN DER SPRINT SCHNELLER ALS ERWARTET LÄUFT

Diese Punkte erst beginnen, wenn die Kernaufgaben stabil funktionieren.

## Bonus 1 — Stadtwirtschaft konzeptionell vorbereiten

Analysiere, welche wirtschaftlichen Mechaniken MineColonies bereits besitzt bzw. welche kompatiblen Systeme vorhanden sind.

Entwirf anschließend eine Erweiterung für:
- Stadthaushalt
- Einnahmen
- Ausgaben
- Grundstückskosten
- spätere Steuern

Noch keine redundante komplette Economy bauen.

---

## Bonus 2 — Infrastruktur-Layer

Architektur für spätere Infrastruktur vorbereiten:

- Straßen
- Versorgung
- öffentliche Einrichtungen
- Verkehrs-/Erreichbarkeitsdaten

Zunächst Design und Integrationspunkte festlegen.

---

## Bonus 3 — City Events

Erweiterbares Ereignissystem konzipieren.

Spätere Beispiele:
- Stadtfeste
- besondere Besucher
- Krisen
- wirtschaftliche Ereignisse
- Infrastrukturprobleme

Nicht mit MineColonies-Raids oder bestehenden Events kollidieren.

---

## Bonus 4 — Stadtentwicklung / Milestones

Konzept für City-Builder-Meilensteine entwickeln.

Beispiele:
- Einwohnerzahl
- Stadtfläche
- Town-Hall-Level
- Anzahl bestimmter Gebäude

Milestones können später neue Verwaltungsfunktionen freischalten.

---

## Bonus 5 — zukünftige Systeme dokumentieren

In `docs/ROADMAP.md` Integrationsideen dokumentieren für:

- Stadtwirtschaft
- Steuern
- Unternehmen/Gewerbe
- Infrastruktur
- Verkehr
- öffentliche Dienste
- Sicherheit/Polizei
- Gefängnis
- Tourismus
- Stadtgesetze
- Zufriedenheit
- Versorgung
- erweiterte Statistiken

Noch keine riesigen Systeme blind implementieren.

---

# Abschlussauftrag an Codex

Wenn alle Aufgaben abgeschlossen oder soweit wie innerhalb des Sprints möglich bearbeitet wurden:

1. Führe einen vollständigen Build aus.
2. Behebe alle durch die Änderungen entstandenen Buildfehler.
3. Prüfe die MineColonies-Integration auf versehentliche Duplikation.
4. Suche nach TODO/FIXME-Markierungen, die während des Sprints entstanden sind.
5. Prüfe Client/Server-Sicherheit.
6. Prüfe Persistenz.
7. Prüfe Kartenperformance.
8. Aktualisiere `docs/ARCHITECTURE.md`.
9. Aktualisiere `docs/ROADMAP.md`.
10. Erstelle `docs/SPRINT_REPORT.md`.

`SPRINT_REPORT.md` soll enthalten:

- implementierte Features
- geänderte Kernsysteme
- neue Klassen/Systeme
- MineColonies-APIs, die verwendet werden
- bekannte Probleme
- noch nicht abgeschlossene Aufgaben
- Performance-Risiken
- Multiplayer-Risiken
- empfohlene nächsten fünf Entwicklungsschritte

---

# Definition of Done

Eine Aufgabe gilt **nicht** als erledigt, nur weil Code geschrieben wurde.

Sie gilt als erledigt, wenn:

- vorhandener Code vorher analysiert wurde,
- MineColonies nicht unnötig dupliziert wurde,
- die Funktion implementiert ist,
- Client/Server-Verantwortung korrekt ist,
- persistente Daten korrekt gespeichert werden,
- das Projekt kompiliert,
- relevante Edge Cases berücksichtigt wurden,
- bestehende Funktionen nicht offensichtlich beschädigt wurden.

---

# Wichtigste Leitlinie

> **Build on MineColonies, don't rebuild MineColonies.**

MineColonies stellt die Simulation von Kolonie, Bürgern und Gebäuden bereit.

Dieses Projekt setzt darauf die nächste Ebene:

**Stadtplanung + Verwaltung + Grundstücke + Karten + Management + Progression + moderne City-Builder-Systeme.**
