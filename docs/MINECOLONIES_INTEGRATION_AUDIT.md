# MineColonies-Integrationsaudit

Stand: 15. September 2026  
Sprintbezug: **Phase A, Aufgabe 2 – MineColonies Integration Audit**

## 1. Ergebnis und Systemgrenze

MineColonies bleibt die autoritative Quelle für Kolonieidentität, Mitgliedschaft, Bürger, Berufe,
Wohn- und Arbeitsgebäude, Gebäudelevel, Work Orders, Builder-Zuordnung und Berechtigungsränge.
Urban Expansion ergänzt ausschließlich City-Builder-Daten, die MineColonies nicht führt: Kasse,
Kredite, Grundstückskäufe, Land Value, Infrastrukturwerte sowie zusätzliche Bürger- und
Unternehmensbilanzen.

Der Audit hat keine zweite Bürger-, Gebäude- oder Work-Order-Datenbank gefunden. Die Klassen
`citizens.Citizen` und `citizens.Business` sind zusätzliche Wirtschaftskonten. Ihre Schlüssel sind
MineColonies-Citizen-IDs beziehungsweise reale Gebäudepositionen; sie ersetzen die zugehörigen
MineColonies-Objekte nicht.

## 2. Klassifikation

| Bereich | Bewertung | Aktuelle Nutzung | Folgerung |
|---|---|---|---|
| Colony und Lifecycle | **korrekt integriert** | `IColony`, Dimension und Colony-ID; Create/Delete-Events | Weiterhin öffentliche API und MineColonies-Event-Bus verwenden. |
| Colony-Name | **korrigiert** | Name wird als UI-/Persistenz-Snapshot in `City` gehalten | `ColonyNameChangedModEvent` aktualisiert den Snapshot jetzt; MineColonies bleibt Source of Truth. |
| Colony-Owner | **teilweise / umzustellen** | Gründungs-Owner wird in `City` gespeichert; Zugriffe suchen nur Eigentümerkolonien | Das Feld ist kein Berechtigungsnachweis. Aufgabe 3/34 braucht eine zentrale Colony-Kontext- und Rechteauflösung. |
| Citizens | **korrekt integriert** | Counts, IDs, Namen, Job und Happiness kommen aus `ICitizenData`/Citizen Manager | Walletdaten bleiben mod-eigen; spätere Übersichten lesen weitere Werte live aus MineColonies. |
| Jobs | **korrekt, aber minimal** | Beschäftigung wird über `ICitizenData#getJob()` bestimmt | Jobtyp, Arbeitsplatz und Status erst in Aufgabe 21 über die vorhandene API ergänzen. |
| Buildings | **korrekt integriert** | Server Building Manager, Position, Level und zugewiesene Bürger | Keine eigene Gebäudeliste einführen. Anzeigezustände über `IBuilding`/Views ergänzen. |
| Residences | **noch nicht integriert** | Keine eigenen Wohnplatzdaten vorhanden | Freie/gesamte Wohnplätze aus MineColonies-Gebäudemodulen beziehen; nicht persistieren. |
| Work Orders | **noch nicht integriert** | Keine Urban-Expansion-Work-Order-Daten | In Aufgabe 25 `IColony#getWorkManager()` und `IWorkOrder` als Livequelle verwenden. |
| Builder/Fortschritt | **noch nicht integriert** | Keine parallele Builder- oder Fortschrittslogik | Claim, Stufe und Builderposition aus Work Order/Builder-Gebäude beziehen. Fortschritt nicht schätzen oder speichern. |
| Happiness | **korrekt integriert** | eigener Einfluss wird als öffentlicher `StaticHappinessModifier` eingespeist | Kein zweiter Gesamthappinesswert; Modifier-ID stabil halten. |
| Claims | **notwendige Adapterstelle** | öffentliche Claim-Daten, aber `addNewChunk` verlangt konkrete Core-`Colony` | Abhängigkeit bleibt ausschließlich in `MineColoniesClaimSync`; bei API-Änderung dort anpassen. |
| Permissions | **sicher, aber unvollständig** | Serveraktionen verwenden `getIColonyByOwner`; damit nur Owner | Keine Clientdaten werden vertraut. Später zentrale Prüfung gegen `IPermissions`; semantisch passende Action erst festlegen. |
| Town-Hall UI | **korrekt integriert** | bestehende Town-Hall-View und BlockUI werden erweitert | Keine alternative Rathausdatenbank oder eigenes Rathaus einführen. |

## 3. Detailprüfung

### 3.1 Colony und persistente Stadtidentität

`CityId` aus Dimension plus Colony-ID ist der richtige stabile Fremdschlüssel. `City` darf Kasse,
Gründungsraster und Gründungszeit persistieren. Name und Gründungs-Owner sind dagegen nur
denormalisierte Metadaten und dürfen nie eine aktuelle MineColonies-Prüfung ersetzen. Der Name
wird nach diesem Audit über das öffentliche Namensänderungsereignis synchron gehalten.

Ein Besitzerwechsel ist nicht als kleine Änderung behandelt worden: Ein Rank-Change-Event allein
liefert noch kein belastbares Urban-Expansion-Aktionsmodell, und bestehende Serverhandler wählen
die Kolonie über `getIColonyByOwner`. Dies voreilig auf `isColonyMember` umzustellen würde Freunden
zu viele Finanz- und Grundstücksrechte geben.

### 3.2 Citizens, Jobs und Residences

Steuern, Löhne, Unternehmen und Dashboard lesen Citizen- und Jobzustand live. Die eigene Wallet
ist eine additive Simulationsebene. Beim Hinzufügen/Entfernen werden MineColonies-Lifecycle-
Events genutzt. Namen in Wallets sind Anzeige-Snapshots und derzeit nur beim Erstellen gesetzt;
spätere Citizen-Ansichten sollten den aktuellen Namen direkt aus MineColonies anzeigen.

Wohngebäude und Kapazitäten werden aktuell weder angezeigt noch kopiert. Für die spätere
Dashboard-/Citizen-Integration sind `ICitizenData#getHomeBuilding()`, die registrierten
Gebäudemodule und deren öffentliche APIs zu prüfen. Eine pauschale Ableitung aus Gebäudeleveln
wäre keine belastbare Source of Truth.

### 3.3 Buildings, Work Orders und Builder

Gebäudepositionen, Level und zugewiesene Bürger stammen aus dem Server Building Manager. Die
mod-eigene `Business`-Entität stellt eine Bilanz pro geeigneter Gebäudeposition dar, keine Kopie
des Gebäudes. Bei entfernten Gebäuden fehlt noch ein expliziter Cleanup über
`BuildingRemovedModEvent`; dies ist vor den Gebäudeübersichten als technische Schuld zu klären.

MineColonies stellt Work Orders über `IColony#getWorkManager()` bereit. `IWorkOrder` enthält unter
anderem ID, Typ, Standort, Ziel-/Ist-Level, Claim/Builderposition und Stage. Diese Informationen
sind ausreichend für Aufgabe 25 und dürfen nicht in einem zweiten persistenten Modell gespiegelt
werden. Für Clientansichten sind daraus kleine serverseitige Snapshots zu bilden.

### 3.4 Berechtigungen und Serverautorität

Kauf, Verkauf, Kredit und UI-Requests werden serverseitig verarbeitet; der Client bestimmt keine
Colony-ID. Die heutige Owner-only-Auflösung ist restriktiv und daher sicher, aber sie verhindert
legitime Verwaltung durch passende MineColonies-Ränge. `IPermissions` bietet Rang- und
Action-Prüfungen. Keine vorhandene Action bezeichnet jedoch eindeutig „Stadtfinanzen verwalten“
oder „Grundstück kaufen“. Deshalb gilt bis zu einer zentralen Policy:

1. Owner-only bleibt der sichere Standard für mutierende Aktionen.
2. Read-only-Zugriff und Mutationen werden getrennt modelliert.
3. Eine zentrale Policy darf MineColonies-Ränge/Actions nutzen, muss aber pro Urban-Expansion-
   Aktion eine ausdrücklich dokumentierte Semantik definieren.
4. Jeder Netzwerkhandler löst den Colony-Kontext erneut serverseitig auf.

Diese Policy gehört in die gemeinsame Daten-/Action-Schicht (Aufgabe 3) und später in Aufgabe 34;
sie wird nicht verteilt in einzelnen Handlern improvisiert.

## 4. Durchgeführte sichere Verbesserung

Der vorhandene `City.name`-Snapshot konnte nach einer Umbenennung der MineColonies-Kolonie
veralten. `ColonyLifecycleListener` abonniert nun `ColonyNameChangedModEvent` und delegiert an
`CityManager.updateName`. Der Manager schreibt nur bei einer tatsächlichen Änderung und markiert
die SavedData dann als dirty. UI und Persistenz erhalten damit den aktuellen Namen, ohne
MineColonies als autoritative Quelle zu ersetzen.

## 5. Bewusst nicht vorgezogen

* keine Citizen-, Building-, Residence- oder Work-Order-DTO-Schicht vor Aufgabe 3,
* keine Lockerung der Owner-only-Rechte ohne zentrale Policy,
* keine neue Gebäude-/Citizen-Persistenz,
* keine Work-Order- oder Builder-Oberfläche vor den vorgesehenen Aufgaben,
* kein Umbau des Claim-Adapters, solange MineColonies' öffentliche Manager-Signatur die konkrete
  `Colony`-Instanz für neue Claim-Daten verlangt.

## 6. Gemeinsame Kontextschicht (Aufgabe 3)

`CityContextResolver` und seine MineColonies-Implementierung bündeln nun die serverseitige
Owner-Colony-Auflösung, die Zuordnung zum persistenten `City`-Datensatz und die defensive
Behandlung fehlender Datensätze. `CityContext` prüft beim Erzeugen, dass Dimension und Colony-ID
beider Seiten übereinstimmen. Dashboard, Grundstücksbuch und deren mutierende Netzwerkaktionen
verwenden diesen Kontext und vertrauen weiterhin keiner vom Client gelieferten Colony-ID.

Die Snapshot-Builder bleiben die gemeinsame read-only Datenquelle für Command, Rathausbuch und
spätere Oberflächen. Sie erhalten entweder den bereits geprüften Kontext oder lösen eine
serverseitig bekannte `IColony` über denselben Resolver auf. Citizens, Buildings und Work Orders
werden nicht im Kontext gespeichert. Spezifische, wiederverwendbare View-Model-Adapter werden
erst mit den dazugehörigen Management-Aufgaben ergänzt.

## 7. Nächster Schritt

Mit Aufgabe 3 ist Phase A abgeschlossen. Als Nächstes folgt Aufgabe 4, der Audit des bestehenden
Grundstückssystems. Dabei werden Datenmodell, Besitz, Koordinaten, Preise, Persistenz,
Claim-Synchronisierung, Netzwerk und GUI-Anbindung gemeinsam geprüft, bevor Aufgabe 5 den Kaufpfad
robust fertigstellt.
