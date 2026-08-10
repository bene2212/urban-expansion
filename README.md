# MineColonies: Urban Expansion

Erweitert [MineColonies](https://www.curseforge.com/minecraft/mc-mods/minecolonies) zu einer
vollständigen Städtebau- und Wirtschaftssimulation (NeoForge, Minecraft 1.21.1). Details zu Vision,
Designprinzipien und Phasenplan siehe [CLAUDE.md](CLAUDE.md).

## Status

**Phase 11 – Stadtverwaltung** (siehe CLAUDE.md).

Umgesetzt:

- Gradle-Projekt mit NeoForge 1.21.1 (ModDevGradle)
- Modulstruktur (`city`, `economy`, `finance`, `land`, `infrastructure`, `citizens`, `ui`,
  `config`, `network`, `save`, `events`)
- Konfigurationssystem (`com.urbanexpansion.config`)
- Speichersystem (`com.urbanexpansion.save`)
- Eigenes Event-System für lose gekoppelte Module (`com.urbanexpansion.events`)
- Unit-Tests (JUnit 5, über ModDevGradle `unitTest`)
- MineColonies als offizielle Abhängigkeit eingebunden (`com.ldtteam:minecolonies`, Maven
  `ldtteam.jfrog.io`; siehe `neoforge.mods.toml` für die Runtime-Modabhängigkeit)
- **Stadtgründung**: Beim Platzieren eines MineColonies-Rathauses (`ColonyCreatedModEvent`)
  entsteht automatisch eine `City` mit Name, Stadtkasse/Startkapital (`config: city.startingCapital`)
  und einem konfigurierbaren Gründungsgebiet (`config: city.startingAreaWidthChunks`/
  `.startingAreaHeightChunks`, Default 9×9 Chunks, zentriert auf den Rathaus-Chunk).
  Persistiert über `CitySavedData`/`CityManager`. Der Gründer bekommt eine Chat-Bestätigung.
- **Grundstückssystem**: Die primäre, spielerseitige Kauf-/Verwaltungseinheit ist der **Plot**
  (`config: city.plotSizeChunks`, Default 3×3 Chunks) — nicht mehr der einzelne Chunk. Das
  9×9-Gründungsgebiet ist in 9 Start-Plots unterteilt, die einer neuen Stadt automatisch und
  kostenlos gehören (`PlotStatus.STARTING_CITY`, nicht verkäuflich); außerhalb müssen Plots
  gekauft werden und dabei orthogonal an einen bereits besessenen Plot angrenzen (Limit
  `config: land.maxPlotsPerCity`, unabhängig von der Größe des Gründungsgebiets). Gekaufte Plots
  können auch wieder verkauft werden (`PlotManager.sell`), Rückerstattung `config:
  land.sellRefundShare` (Default 50 %) des ursprünglichen Kaufpreises. `PlotManager` koordiniert
  dafür intern weiterhin das bestehende, chunk-genaue `LandManager`/`LandPlot`/`LandSavedData`/
  `MineColoniesClaimSync` — der Chunk bleibt reine technische Weltstruktur, Preis-/Limit-/
  Angrenzungsprüfungen laufen ausschliesslich auf Plot-Ebene. Der normale Weg ist die interaktive
  Grundstückskarte im eigenen "Grundstücke"-Reiter des Rathauses (nicht mehr im Dashboard, siehe
  unten): echtes Gelände als blickdichter Minimap-Hintergrund (chunk-genau), darüber ein
  halbtransparentes Plot-Overlay (Rathaus gold, Start-Plots braun, gekaufte Plots blau mit
  Verkaufen-Klick, kaufbare Plots grün mit Kaufen-Klick), Klick kauft/verkauft sofort und
  aktualisiert Karte/Budget direkt (`RequestLandPurchasePayload`/`RequestPlotSalePayload`/
  `ServerLandPurchaseHandler`/`ServerPlotSaleHandler`). `/urbanexpansion land buy|sell|info`
  bleiben als Chat-Befehl-Alternative bestehen (wirken auf den Plot, der den aktuellen
  Spieler-Chunk enthält) — alle Wege nutzen denselben `PlotManager.purchase`/`PlotManager.sell`
  (inklusive Claim-Sync je Chunk und `PlotClaimedEvent`/`PlotSoldEvent`). Der automatische
  MineColonies-Radius wird direkt bei Gründung durch `MineColoniesClaimSync` auf unser eigenes
  Gründungsgebiet zurückgeführt — MineColonies-Gebäude sind dadurch nur noch auf gekauften/
  Start-Grundstücken platzierbar.
- **Land Value**: Jeder Chunk hat einen aus Wasser, Wald, Geländehöhe (`config:
  landValue.idealHeight`/`.heightTolerance`) und Entfernung zum Rathaus (`config:
  landValue.maxDistanceChunks`) berechneten Punktwert (`LandValueCalculator`, je Faktor gewichtet
  über `config: landValue.*Weight`). Der Grundstückspreis ergibt sich daraus
  (`config: landValue.coinsPerLandValuePoint`, Mindestpreis `landValue.minPrice`) und ersetzt den
  festen Preis aus Phase 2.
- **Wirtschaft**: `EconomyManager` ist jetzt der einzige Ort, der die Stadtkasse bewegen darf
  (`deposit`/`withdraw`, mit Guthabenprüfung); `LandManager` bucht Grundstückskäufe darüber statt
  die Kasse direkt zu mutieren. `City` führt neben dem Saldo jetzt auch `totalIncome`/
  `totalExpenses`. Da es vor Steuern (Phase 5) noch keine echte Einnahmequelle gibt, gibt es ein
  OP-Werkzeug `/urbanexpansion city treasury deposit|withdraw <amount>` zum Testen/Korrigieren.
- **Steuern**: `TaxManager` zieht periodisch (`config: tax.collectionIntervalTicks`, Default 1
  Minecraft-Tag) für jede Stadt automatisch drei Steuern ein: Grundsteuer (Land-Value-Summe aller
  Grundstücke × `tax.landValueTaxRate`), Einkommenssteuer (Bürgeranzahl × `tax.incomeTaxPerCitizen`)
  und Gewerbesteuer (Summe der Gebäude-Level ohne Rathaus × `tax.businessTaxPerBuildingLevel`).
  Bürgerkonten/Unternehmen gibt es noch nicht (Phasen 9/10), Bürgeranzahl und Gebäude-Level dienen
  bis dahin als Bemessungsgrundlage. Bucht über `EconomyManager.deposit`, postet zusätzlich
  `TaxesCollectedEvent` mit der Aufschlüsselung nach Steuerart.
- **Bank**: Neues `finance`-Modul. Kredite werden direkt im Budget-Bereich des Rathaus-Dashboards
  aufgenommen/zurückgezahlt (Betragsfeld + zwei Buttons, `RequestTakeLoanPayload`/
  `RequestRepayLoanPayload`), max. `finance.maxLoanAmount`, nur ein aktiver Kredit pro Stadt,
  Überzahlung wird still auf die Restschuld gekappt. `/urbanexpansion city loan take|repay|info`
  bleiben als Chat-Befehl-Alternative bestehen. Zinsen (`finance.interestRate`) laufen automatisch
  periodisch (`finance.interestIntervalTicks`) als Zinseszins auf, bis zurückgezahlt wird — keine
  automatischen Raten, die Stadt entscheidet selbst, wann sie tilgt. Aus- und Rückzahlung laufen
  über `EconomyManager.deposit`/`withdraw` (Phase 4), nicht über einen eigenen Kassenzugriff.
- **Infrastruktur**: Neues `infrastructure`-Modul, ohne sichtbare Kabel/Rohre. `/urbanexpansion
  city infrastructure info` zeigt für den aktuellen Chunk Straße/Wasser/Strom. Straße = echte, vom
  Spieler gebaute Wege im Terrain (`config: infrastructure.roadBlocks`, Default
  `minecraft:dirt_path`). Wasser = echtes Wasser im Chunk (gleiche Erkennung wie Land Value).
  Strom = Chunk ist über ein zusammenhängendes Netz straßenhaltiger, eigener Grundstücke mit dem
  Rathaus verbunden ("Straßen sind das Versorgungsnetz").
- **Effizienz**: `EfficiencyCalculator` berechnet aus Straße/Wasser/Strom (Phase 7) und
  Zufriedenheit eine Effizienz von 0–100 % pro Gebäude-Standort, additiv nach CLAUDE.mds Beispiel
  (100 % → kein Strom → 75 % → keine Straße → 55 %, `config: efficiency.roadPenalty`/
  `.waterPenalty`/`.powerPenalty`/`.maxHappinessPenalty`). Gebäude werden nie deaktiviert, nur die
  Effizienz sinkt. Liest die durchschnittliche MineColonies-Bürger-Happiness — die jetzt durch das
  eigene Zufriedenheitssystem (siehe unten) tatsächlich beeinflusst wird, statt nur roh
  durchgereicht zu werden. `/urbanexpansion city infrastructure info` zeigt die Effizienz mit an.
- **Zufriedenheit**: Neuer `HappinessManager` (`citizens`-Modul) speist periodisch
  (`config: happiness.updateIntervalTicks`) Land Value und Steuerlast als eigenen
  MineColonies-Happiness-Modifier ein (`ICitizenData#getCitizenHappinessHandler()#addModifier`,
  MineColonies' eigene Erweiterungsstelle für genau diesen Zweck — kein paralleles, eigenes
  Zufriedenheitsmodell). Durchschnittlicher Land Value der Stadtgrundstücke relativ zum maximal
  möglichen Score und der Grundsteuersatz relativ zu `config: happiness.referenceMaxTaxRate`
  ergeben über `HappinessCalculator.factor` einen Faktor zwischen 0.5 und 1.5 (`config:
  happiness.landValueInfluence`/`.taxInfluence`/`.modifierWeight`), gewichtet gegenüber
  MineColonies' eigenen Modifiern. Wirkt sich automatisch auf die Effizienzberechnung aus (liest
  ohnehin die volle MineColonies-Happiness) und auf MineColonies' eigenes, happiness-abhängiges
  Bevölkerungswachstum — verwirklicht CLAUDE.mds "Land Value beeinflusst: ... Zufriedenheit,
  Einwanderung" ohne eine eigene Einwanderungsmechanik zu bauen.
- **Bürgerwirtschaft**: Neues `citizens`-Modul. Jeder MineColonies-Bürger bekommt bei Zugang zur
  Kolonie (`CitizenAddedModEvent`) eine eigene Geldbörse (`Citizen`: Guthaben/Vermögen, Einkommen,
  Ausgaben), entfernt beim Ausscheiden. Beschäftigte Bürger (`getJob() != null`) bekommen
  periodisch Lohn (`config: citizens.wagePerEmployedCitizen`, `.wageIntervalTicks`) **aus der
  Stadtkasse** ausgezahlt (`WageManager`, über `EconomyManager.withdraw` → `CitizenEconomyManager
  .deposit`) — das schließt den Wirtschaftskreislauf zwischen Stadt- und Bürgerebene, statt
  Bürgereinkommen aus dem Nichts entstehen zu lassen. Ausgaben der Bürger haben noch keine Quelle
  (Konsum kommt laut CLAUDE.md "später"). Bürgeranzahl und Beschäftigtenzahl zeigt die
  Statistik-Sektion des Rathaus-Dashboards (der frühere `/urbanexpansion city citizens info`-Befehl
  wurde entfernt, da redundant zur UI).
- **Unternehmen**: Ein besetztes MineColonies-Arbeitsgebäude (mindestens ein zugewiesener
  Mitarbeiter) ist ein `Business` mit eigenen Einnahmen und Gewinn. `BusinessCycleManager` lässt es
  periodisch (`config: citizens.businessRevenueIntervalTicks`) Einnahmen proportional zum
  Gebäude-Level generieren (`citizens.revenuePerBuildingLevel`), skaliert mit der Phase-8-Effizienz
  des Standorts — verwirklicht CLAUDE.mds Vision "Straßen → höhere Effizienz → mehr Produktion". Ein
  konfigurierbarer Anteil (`citizens.employeeWageShare`) geht als Bonuslohn **aus den eigenen
  Einnahmen des Unternehmens** an die Mitarbeiter (zusätzlich zum städtisch finanzierten Grundlohn
  aus Phase 9), der Rest bleibt als Gewinn im Unternehmen. Anzahl und Gesamtgewinn zeigt ebenfalls
  die Statistik-Sektion des Rathaus-Dashboards (der frühere `/urbanexpansion city businesses
  info`-Befehl wurde aus demselben Grund entfernt).
- **Stadtverwaltung**: Erstmals echte Client-Server-Vernetzung (neues `network`-Modul) und zwei
  echte, ins MineColonies-Rathausfenster integrierte Seiten (neues `ui`-Modul) statt eines
  separaten Popup-Menüs — **Dashboard** (Kasse/Statistiken/Diagramm/Kredit) und **Grundstücke**
  (Minimap-Karte, siehe oben), als zwei zusätzliche Lesezeichen am rechten Buchrand
  (`CustomTownHallTabInjector`, per `ScreenEvent.Init.Post` auf jeder der 7 bestehenden Tab-Seiten
  eingehängt; `CustomTownHallTabs` kapselt die gemeinsame Position/Textur-Logik). `/urbanexpansion
  city dashboard`/`city plots` bzw. Klicks auf die Lesezeichen sammeln serverseitig einen Snapshot
  (`DashboardCommand`/`PlotsCommand`) aus den jeweils betroffenen Modulen und senden ihn als
  `DashboardPayload`/`PlotsPayload`. `WindowDashboardPage`/`WindowPlotsPage` binden dasselbe
  gemeinsame Buch-/Lesezeichen-Layout ein wie MineColonies' eigene Tabs
  (`minecolonies:gui/townhall/windowtownhall.xml`), registrieren dieselben 7 Navigations-Buttons
  und fügen sich zusätzlich gegenseitig ihr Lesezeichen hinzu, sodass sie sich wie gleichwertige,
  native Rathausseiten anfühlen statt wie ein separates Menü — mit den von CLAUDE.md geforderten
  Bereichen: Budget (Kasse, Einnahmen/Ausgaben, offener Kredit), Statistiken (Bürger/Beschäftigte,
  Unternehmen/Gewinn), ein einfaches Balkendiagramm Einnahmen vs. Ausgaben (BlockUI-`Gradient`-
  Panes) und die Grundstückskarte. Die beiden zusätzlichen Lesezeichen nutzen mangels freier
  MineColonies-Grafik bestehende Texturen wiederverwendet (wie MineColonies selbst es für Settings
  tut) — optisch ggf. noch nachzujustieren.

Noch **nicht** umgesetzt: Insolvenz/Expansion von Unternehmen, Sparen/Konsum der Bürger. Weitere
Land-Value-Faktoren (Parks, Straßen, Industrie, Verschmutzung, Lärm, Kriminalität) kommen erst mit
den jeweiligen Systemen. `/urbanexpansion city infrastructure info` ist bewusst noch ein reiner
Befehl geblieben (keine UI-Umsetzung, siehe UX-Review oben) — geplant als Hover-Tooltip auf der
Grundstückskarte statt einer eigenen Seite.

**Bekannte Einschränkung:** Kolonien, die vor der Installation von Urban Expansion gegründet
wurden, bekommen (noch) keine `City` nachträglich zugeordnet (kein Backfill).

**Bekannte Inkompatibilität (Gründungsgebiet/Plot-Umstellung):** Städte, die vor dieser Umstellung
gegründet wurden, besitzen einzeln gekaufte Chunks, die nicht zwangsläufig auf den neuen
3×3-Plot-Raster-Grenzen liegen. `City.load` lädt solche Städte weiterhin fehlerfrei (Fallback auf
das alte `startAreaRadiusChunks`-Feld bzw. Config-Defaults, siehe `City#load`), aber es erfolgt
**keine automatische Umgruppierung** ihrer Alt-Chunks in ein sauberes Plot-Raster — neue
Plot-Käufe funktionieren für sie trotzdem (der Chunk bleibt die technische Grundlage), nur die
Kartendarstellung/-käufe sind ab dann plot-basiert statt chunk-basiert. Für volle Konsistenz mit
dem neuen System empfiehlt sich eine neu gegründete Stadt.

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
| `land`            | Grundstücke (Plots à 3×3 Chunks; Chunk bleibt technische Basis)| 2 / 3   |
| `economy`         | Coins, Stadtkasse, Einnahmen/Ausgaben                          | 4       |
| `finance`         | Bank, Kredite, Zinsen                                          | 6       |
| `infrastructure`  | Straßen, Wasser, Strom, Effizienz                              | 7 / 8   |
| `citizens`        | Bürgerwirtschaft, Unternehmen                                  | 9 / 10  |
| `ui`              | Rathaus-Verwaltungsoberfläche                                  | 1 / 11  |
| `config`          | Zentrale Konfiguration (`CommonConfig`)                        | 0       |
| `save`            | Persistenz-Zugriffspunkt (`SavedDataAccess`)                   | 0       |
| `events`          | Eigenes Event-System zur Entkopplung der Module                | 0       |
| `network`         | Client-Server-Pakete (`DashboardPayload`)                      | 11      |

Jedes Modul erhält seine konkreten Klassen erst mit dem zugehörigen Meilenstein, siehe
`package-info.java` je Modul.
