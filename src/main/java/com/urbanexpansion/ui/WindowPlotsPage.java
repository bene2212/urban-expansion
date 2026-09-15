package com.urbanexpansion.ui;

import com.ldtteam.blockui.Pane;
import com.ldtteam.blockui.PaneBuilders;
import com.ldtteam.blockui.controls.ButtonImage;
import com.ldtteam.blockui.controls.Gradient;
import com.ldtteam.blockui.controls.Image;
import com.ldtteam.blockui.controls.Text;
import com.ldtteam.blockui.views.View;
import com.ldtteam.blockui.views.ZoomDragView;
import com.minecolonies.core.client.gui.AbstractBuildingWindow;
import com.minecolonies.core.client.gui.townhall.WindowCitizenPage;
import com.minecolonies.core.client.gui.townhall.WindowInfoPage;
import com.minecolonies.core.client.gui.townhall.WindowMainPage;
import com.minecolonies.core.client.gui.townhall.WindowSettings;
import com.minecolonies.core.colony.buildings.workerbuildings.BuildingTownHall;
import com.mojang.blaze3d.platform.NativeImage;
import com.urbanexpansion.UrbanExpansionMod;
import com.urbanexpansion.network.LandValueBreakdown;
import com.urbanexpansion.network.PlotFeatures;
import com.urbanexpansion.network.PlotInfo;
import com.urbanexpansion.network.PlotLocationInfo;
import com.urbanexpansion.network.PlotsPayload;
import com.urbanexpansion.network.PurchasablePlotInfo;
import com.urbanexpansion.network.RequestDashboardPayload;
import com.urbanexpansion.network.RequestLandPurchasePayload;
import com.urbanexpansion.network.RequestPlotSalePayload;
import com.urbanexpansion.network.TerrainImageData;
import com.urbanexpansion.network.UnavailablePlotInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Die Rathaus-"Seite" für die Grundstücksverwaltung — vollständig eigenständiges Fenster-Layout
 * (siehe {@code assets/urbanexpansion/gui/plots.xml}), das NICHT mehr das gemeinsame MineColonies-
 * Buch-Layout ({@code minecolonies:gui/townhall/windowtownhall.xml}) einbindet: eigene Fenstergröße
 * (808×487, exakt halbe Auflösung der vom Nutzer bereitgestellten Buch-Vorlage), die komplette
 * Buch-Vorlage selbst als Fenster-Hintergrund ({@code book_full.png}, direkte Nutzer-Vorgabe —
 * Rahmen/Icons/Feld-Labels/Legende sind bereits Teil dieses Bildes, hier werden nur noch
 * unsichtbare Klickflächen und dynamische Werte darübergelegt) statt eigener nachgezeichneter
 * Panel-Grafiken.
 *
 * <p>Die interaktive Karte liegt bewusst HINTER dem Buch statt davor (Nutzer-Vorgabe: "links die
 * karte hinter das buch setzen, weil ich extra was ausgelassen habe in der textur") — die neue
 * Buchvorlage hat auf der linken Seite ein echt transparentes Loch (Alpha=0), durch das
 * {@code mapArea} hindurchscheint. Das Buchbild ist dafür in plots.xml in 4 Rahmen-Streifen um das
 * Loch herum aufgeteilt ({@code bookFrameTop/Bottom/Left/Right}, per {@code imageoffset}/
 * {@code imagesize} aus derselben Textur zugeschnitten) statt EINER Bildfläche über das ganze
 * Fenster — GEFUNDENER BUG (Nutzer-Meldung: "die buttons gehen nicht und man kann die karte nicht
 * bewegen"): BlockUIs Maus-Treffertest ({@code View#mouseEventProcessor}) ist rein rechteckbasiert,
 * NICHT alphabewusst, und bricht bei der ERSTEN Geschwister-Pane ab, deren Rechteck den Cursor
 * enthält — auch wenn diese Pane (wie eine reine Bildfläche) den Klick/Drag gar nicht verarbeitet.
 * Eine einzelne fensterfüllende {@code <image>} über {@code mapArea} hätte dadurch JEDEN Klick/Drag
 * auf die Karte und ihre Kind-Buttons (Kartenkacheln) verschluckt, obwohl die Textur an der
 * Lochstelle transparent ist. Die 4 Streifen ergeben zusammen wieder das komplette Bild, lassen
 * aber über {@code mapArea} keine Klickfläche mehr übrig.</p>
 *
 * <p>Navigationsleiste ({@link #renderNavRail}): 6 eigenständige rote Kacheln links außerhalb der
 * Buchseiten (Buch/Person/Gruppe/Diagramm/Zahnrad/Fragezeichen) — 5 davon mit echtem Ziel, die
 * 6. (Fragezeichen) hat aktuell kein Gegenstück. Permissions/Stats/Alliance haben dort bewusst
 * keinen eigenen Reiter — bleiben aber über die Actions-Seite erreichbar, deren eigene,
 * vollständige 7-Tab-Buch-Navigation unverändert bleibt (MineColonies' eigener, hier nicht
 * kontrollierbarer Code).
 *
 * <p>Erbt trotzdem von {@link AbstractBuildingWindow} (nicht direkt von {@code BOWindow}), weil das
 * bereits alles Nötige für ein Gebäudefenster mitbringt (Klick-Handling, {@code onOpened} etc.);
 * {@link #shouldRenderDefaultSidebar()} bleibt {@code false}, damit keine generische MineColonies-
 * Modul-Tableiste zusätzlich gerendert wird.</p>
 *
 * <p>Auswahl-Interaktion wie zuvor: Klick auf eine Kartenkachel wählt sie nur aus (rein
 * client-seitig, kein Server-Roundtrip nötig — alle Detaildaten stecken bereits im {@code payload}),
 * das Fenster wird mit demselben Payload und geändertem {@link #selected} neu geöffnet. Erst der
 * "Kaufen"/"Verkaufen"-Button im Detail-Panel sendet {@link RequestLandPurchasePayload}/
 * {@link RequestPlotSalePayload}; die Serverantwort öffnet das Fenster über
 * {@link ClientPlotsResponseHandler} ohne Auswahl neu.</p>
 *
 * <p>Kartenansicht: {@code mapArea} ist seit der Nutzer-Vorgabe ("interaktive Weltkarte wie eine
 * große FTB-Minimap") ein {@link ZoomDragView} statt einer einfachen {@link View} — eine fertige
 * BlockUI-Komponente genau für diesen Zweck ("Zoomable and scrollable 'online map'-like view"), die
 * Maus-Drag-Pan und auf den Cursor zentriertes Mausrad-Zoom bereits mitbringt (siehe XML-Attribute
 * {@code zoomfactor}/{@code minscale}/{@code maxscale} in plots.xml). Diese Klasse schreibt dafür
 * KEINE eigene Pan-/Zoom-Logik, sondern hängt die Terrain-/Grid-/Plot-Rendering-Methoden unten nur
 * als deren Kinder ein — deren Positionen sind Content-Koordinaten in einem viel größeren,
     * verschieb-/zoombaren Raum (siehe {@link #computeTownHallPosition}), nicht mehr 1:1 in eine feste
 * Buchseiten-Box gerechnet.</p>
 *
 * <p>Geländedarstellung: Der Server liefert die abgetastete, Vanilla-artig reliefschattierte
 * Terrainfarbe als EIN kompaktes RGB-Byte-Array ({@link TerrainImageData}) statt einzelner
 * Netzwerk-Records je Abtastpunkt — {@link #renderTerrain} baut daraus EINMALIG eine
 * {@link NativeImage}/{@link DynamicTexture} und zeigt sie als ein einzelnes {@link Image}-Kind
 * (statt tausender einzelner {@code Gradient}-Panes, die BlockUI ohne Batch-Renderer je einzeln
 * zeichnen müsste). {@link TerrainImageData} trägt die Abtastdichte selbst mit
 * ({@code samplesPerChunk}) — die client-seitige Darstellungsgröße je Chunk
 * ({@link #CHUNK_PIXEL_SIZE}) ist davon vollständig entkoppelt (die Textur wird einfach passend
 * skaliert); anders als früher muss hier also KEIN mit dem Server geteilter Auflösungswert mehr
 * hart hinterlegt werden. Das tatsächliche Heran-/Herauszoomen übernimmt {@link ZoomDragView}.</p>
 */
public class WindowPlotsPage extends AbstractBuildingWindow<BuildingTownHall.View> {

    /** Darstellungsgröße eines Chunks in Content-Pixeln (siehe {@link #computeTownHallPosition}) — rein
     * client-seitige Rendering-Konstante, KEINE Kopplung mehr an die serverseitige Abtastdichte
     * (siehe Klassendoku); die Terrain-Textur wird einfach darauf skaliert. Bewusst fest statt
     * dynamisch auf eine Box zugeschnitten, das eigentliche Heran-/Herauszoomen übernimmt
     * {@link ZoomDragView} selbst. */
    private static final int CHUNK_PIXEL_SIZE = 8;

    /** Stabile Textur-IDs, unter denen die Terrain-/Vorschau-Textur bei JEDEM Fensteraufbau neu
     * befüllt (nicht neu angelegt) wird — {@code WindowPlotsPage} wird bei jedem Kachel-Klick neu
     * konstruiert (siehe Klassendoku, "Auswahl-Interaktion"); eine neue Textur pro Aufbau würde bei
     * jedem Klick GPU-Speicher leaken, da hier nie geschlossen wird. Da immer nur EIN
     * Grundstücksfenster gleichzeitig offen sein kann, genügt je EINE gemeinsame ID. */
    private static final ResourceLocation TERRAIN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "dynamic/plots_map_terrain");
    private static final ResourceLocation PREVIEW_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "dynamic/plots_map_preview");

    /** Farbe/Deckkraft der dünnen Chunk-Gitterlinien über dem Gelände, wie bei Minimap-Mods
     * (FTB Chunks/JourneyMap) üblich. */
    private static final int[] GRID_LINE_COLOR = {30, 30, 30, 70};

    /** Deutlich kräftigere Rahmenlinie exakt an den 3×3-Plot-Grenzen (Vorgabe: "äußere
     * Grundstücksgrenze deutlich stärker hervorgehoben" — im Gegensatz zu den dezenten
     * {@link #GRID_LINE_COLOR}-Chunklinien), siehe {@link #renderPlotBorders}. */
    private static final int[] PLOT_BOUNDARY_COLOR = {25, 25, 25, 160};
    private static final int PLOT_BOUNDARY_THICKNESS = 2;

    /** Sichtbarer Rand zwischen benachbarten Plot-Overlay-Kacheln, damit das Plot-Raster trotz
     * Transparenz erkennbar bleibt. */
    private static final int PLOT_OVERLAY_GAP = 1;

    /* Overlay-Farben orientieren sich an der Legende, die jetzt fest Teil der neuen Buchvorlage ist
     * (vier farbige Quadrate + Beschriftung "Available"/"Occupied"/"Locked"/"Your Colony", per PIL
     * aus book_full.png ausgelesen statt geschätzt) — WindowPlotsPage rendert die Legende selbst
     * nicht mehr (siehe Klassendoku), muss aber dieselben Farben für die tatsächlichen Karten-Overlays
     * verwenden, sonst stimmen Legende und Karte nicht überein. COLOR_OWNED ("Your Colony") ist ein
     * dunkleres Grün als COLOR_PURCHASABLE ("Available"), um trotz fehlendem eigenen Pfeil-Icon in
     * der Vorlage klar unterscheidbar zu bleiben (siehe {@link #ICON_CHECK} als zusätzliche
     * Kennzeichnung). Je Kategorie zusätzlich ein voll deckender BORDER_*-Rand, siehe
     * {@link #renderPlots}. */
    private static final int[] COLOR_OWNED = {40, 90, 30, 175};
    private static final int[] COLOR_PURCHASABLE = {126, 182, 76, 165};
    private static final int[] COLOR_SELECTED = {245, 200, 30, 205};
    private static final int[] COLOR_UNAVAILABLE = {170, 55, 55, 170};
    private static final int[] COLOR_OUTSIDE = {115, 122, 138, 150};

    private static final int[] BORDER_OWNED = {40, 90, 30, 255};
    private static final int[] BORDER_PURCHASABLE = {126, 182, 76, 255};
    private static final int[] BORDER_SELECTED = {255, 215, 60, 255};
    private static final int[] BORDER_UNAVAILABLE = {170, 55, 55, 255};
    private static final int BORDER_THICKNESS = 1;
    private static final int BORDER_THICKNESS_SELECTED = 2;

    /* Textfarbe für den Kaufen-/Verkaufen-Button (grün) — die Balken-Grafik selbst ist bereits Teil
     * des Buch-Hintergrundbilds (book_full.png), plots.xml legt dort nur eine transparente
     * Klickfläche (source=transparent.png) drüber; hell/cremefarben, damit der Text auf dem
     * dunkelgrünen Balken lesbar bleibt. Kein eigener Abbrechen-Button mehr (die neue Vorlage hat
     * nur einen Button) — erneutes Anklicken des ausgewählten Plots wählt ihn stattdessen ab, siehe
     * {@link #selectPlot}. */
    private static final int TEXT_COLOR_CONFIRM = 0xF4FFF0;

    /** Neutrale Fläche hinter der Terrain-Vorschau, in der Farbe der neuen Buchvorlage (blasses
     * Pergament statt des dunklen Beispielbilds der alten Vorlage) — die Vorschaubox der neuen
     * Vorlage enthält KEIN eigenes Beispielbild mehr, ist also einfach leeres Papier; Buchstaben-
     * verhältnis der Box (≈1:1) und des 7×5-Kartenausschnitts (1.4:1) passen nicht exakt zusammen,
     * die Lücken oben/unten sollen daher wie Papier aussehen statt wie ein dunkler Fremdkörper. */
    private static final int[] PREVIEW_MATTE_COLOR = {236, 213, 178, 255};

    /** Deckfarben für {@code plotsTitleMask}/{@code plotsSubtitleMask} (siehe plots.xml-Klassendoku
     * zum GEFUNDENEN BUG "Stadtname erschien doppelt") — per PIL aus book_full.png ausgelesen:
     * dunkelrot für den Banner-Untergrund des Stadtnamens, blasses Pergament für den Papier-
     * Untergrund der "Town Hall N"-Zeile darunter. */
    private static final int[] TITLE_BANNER_COLOR = {133, 34, 37, 255};
    private static final int[] SUBTITLE_PAPER_COLOR = {235, 212, 177, 255};

    /** Ausschnittgröße der Grundstücksvorschau in Chunks. Der gewählte 3×3-Plot bleibt darin
     * vollständig sichtbar, die zusätzlichen Nachbar-Chunks liefern Lage-Kontext statt einen
     * winzigen 24×24-Pixel-Ausschnitt künstlich auf die ganze rechte Seite aufzublasen. Das
     * Seitenverhältnis 7:5 passt zudem sauber in den breiten Rahmen der Buchvorlage. */
    private static final int PREVIEW_CONTEXT_CHUNKS_X = 7;
    private static final int PREVIEW_CONTEXT_CHUNKS_Z = 5;

    private static final ResourceLocation ICON_LOCK = texture("icon_lock.png");
    private static final ResourceLocation ICON_CHECK = texture("icon_check.png");
    private static final ResourceLocation TRANSPARENT = texture("transparent.png");

    /** Halbtransparente weiße Überzugs-Textur, NUR im "enabledFocused"-Sprite-Slot einer
     * Kartenkachel gesetzt (siehe {@link #addPlotTileButton}) — {@link ButtonImage} wählt diesen
     * Slot automatisch beim Hovern (eingebauter Mechanismus, {@code ResolvedWidgetSprites#getAndPrepare}),
     * daher keine eigene Maus-/Zeichenlogik nötig (Vorgabe 5: "Grundstück hervorheben" beim Hovern). */
    private static final ResourceLocation HOVER_HIGHLIGHT = texture("hover_highlight.png");

    /** Kachel muss mindestens so groß sein (Pixel), damit ein Schloss-/Haken-Icon noch erkennbar
     * statt nur als Farbklecks wirkt (relevant bei sehr kleiner {@code config: city.plotSizeChunks}). */
    private static final int MIN_TILE_SIZE_FOR_ICON = 14;

    /** Schwellenwerte (in Blöcken) für den "Gelände"-Text der Grundstücksakte, siehe
     * {@link #terrainLabel} und {@link PlotLocationInfo#heightRangeBlocks()} — reine
     * Darstellungslogik (wie {@link #FEATURE_FRACTION_THRESHOLD}-Äquivalente serverseitig), daher
     * hier statt in der Config: kein Balance-Wert, nur eine Textkategorie. */
    private static final int TERRAIN_FLAT_MAX_BLOCKS = 3;
    private static final int TERRAIN_SLIGHTLY_HILLY_MAX_BLOCKS = 7;
    private static final int TERRAIN_HILLY_MAX_BLOCKS = 14;

    /** Klickfläche je Kachel, RELATIV zur {@code navRail}-View (siehe plots.xml, dort
     * {@code pos="0 140"}) — die Kachel-Icons selbst sind bereits im Buch-Hintergrundbild
     * ({@code book_full.png}) eingezeichnet, hier liegt nur eine unsichtbare Klickfläche darüber
     * (kein eigenes Icon-Rendering mehr nötig, siehe {@link #renderNavRail}). Maße per PIL an der
     * neuen Vorlage vermessen (scratchpad/nav_rail.png: 6 gleichmäßig verteilte Kacheln, ~110×70
     * Bildpixel je Kachel, halbiert ~55×35). */
    private static final int NAV_TAB_X = 0;
    private static final int NAV_TAB_WIDTH = 55;
    private static final int NAV_TAB_HEIGHT = 35;

    /** Y-Mittelpunkte der 5 tatsächlich anklickbaren (von insgesamt 6 im Buchbild sichtbaren)
     * Kacheln, relativ zu {@code navRail}s eigener Position — per Pixel-Vermessung ermittelt. Reihenfolge
     * im Bild: Buch, Person, Gruppe, Diagramm, Zahnrad, Fragezeichen. Das Fragezeichen (6. Kachel)
     * hat aktuell kein Gegenstück und bleibt ungenutzt, daher nur 5 Einträge. */
    private static final int[] NAV_TAB_CENTER_Y = {20, 60, 100, 140, 180};

    private final BuildingTownHall.View townHall;
    private final PlotsPayload payload;
    @Nullable
    private final PlotCoord selected;
    @Nullable
    private final MapViewport viewport;
    private final CityMapState mapState;
    private CityMapController mapController;
    private boolean saleConfirmationArmed;

    /** Relative Plot-Rasterkoordinaten (dx/dz zum Rathaus-Plot) — rein client-seitige Auswahl,
     * bewusst KEIN {@code com.urbanexpansion.land.PlotId} (der trägt eine {@code CityId}, ein
     * server-seitiges Konzept, das dieses Fenster nicht kennen muss). */
    private record PlotCoord(int dx, int dz) {
    }

    /** Flüchtiger Client-Zustand der Weltkarte. Er gehört bewusst nicht ins Netzwerk-Payload:
     * Besitz, Preise und Terrain bleiben Serverdaten; nur die aktuelle Sicht des Spielers wird
     * beim Auswahlwechsel erhalten. */
    private record MapViewport(double centerX, double centerY, double scale) {
    }

    public WindowPlotsPage(BuildingTownHall.View townHall, PlotsPayload payload) {
        this(townHall, payload, null, null);
    }

    public WindowPlotsPage(BuildingTownHall.View townHall, PlotsPayload payload, @Nullable PlotCoord selected) {
        this(townHall, payload, selected, null);
    }

    private WindowPlotsPage(BuildingTownHall.View townHall, PlotsPayload payload, @Nullable PlotCoord selected,
                            @Nullable MapViewport viewport) {
        this(townHall, payload, selected, viewport, new CityMapState());
    }

    private WindowPlotsPage(BuildingTownHall.View townHall, PlotsPayload payload, @Nullable PlotCoord selected,
                            @Nullable MapViewport viewport, CityMapState mapState) {
        super(townHall, ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "gui/plots.xml"));
        this.townHall = townHall;
        this.payload = payload;
        this.selected = selected;
        this.viewport = viewport;
        this.mapState = mapState;

        BookFrameImage book = new BookFrameImage();
        book.setPosition(0, 0);
        book.setSize(808, 487);
        book.setImage(texture("townhall_book.png"), false);
        addChild(book, 1);
        fillTemplateMask("detailHeaderMask", SUBTITLE_PAPER_COLOR);
        fillTemplateMask("requirementsCheckMask", SUBTITLE_PAPER_COLOR);
        fillTemplateMask("descriptionMask", SUBTITLE_PAPER_COLOR);
        fillTemplateMask("priceMask", SUBTITLE_PAPER_COLOR);
        fillTemplateMask("buttonLabelMask", new int[]{18, 79, 29, 255});

        // GEFUNDENER BUG (siehe plots.xml-Klassendoku zu plotsTitleMask/plotsSubtitleMask):
        // Banner und Papier darunter tragen "City of New Wave"/"Town Hall 5" als fest eingebrannten
        // Beispieltext, nicht nur als leeren Rahmen — ohne die deckenden Masken hier würde der
        // eigene, viel kleinere Text daneben statt darüber erscheinen (sichtbar als Doppelung).
        fillTemplateMask("plotsTitleMask", TITLE_BANNER_COLOR);
        findPaneOfTypeByID("plotsTitle", Text.class).setText(Component.literal(payload.cityName()).withStyle(ChatFormatting.BOLD));
        fillTemplateMask("plotsSubtitleMask", SUBTITLE_PAPER_COLOR);
        findPaneOfTypeByID("plotsSubtitle", Text.class)
                .setText(regular("urbanexpansion.ui.plots.subtitle", payload.footer().townHallLevel()));

        ZoomDragView mapArea = findPaneOfTypeByID("mapArea", ZoomDragView.class);
        PlotMapTransform.Point townHallPosition = computeTownHallPosition();
        // addChildPlain statt addChild in allen render*-Methoden unten (siehe addChildToView) —
        // ZoomDragView#postAddChild ruft sonst bei JEDEM einzelnen Kind computeContentSize() auf
        // (rekalkuliert dabei über ALLE bisherigen Kinder), das wäre bei tausenden Terrain-/
        // Plot-Kacheln O(n²) beim Fensteraufbau. Einmaliger Aufruf hier am Ende reicht.
        //
        // Reihenfolge = Zeichenreihenfolge (spätere Kinder liegen über früheren): Terrain zuerst
        // (jetzt EINE deckende Textur, siehe renderTerrain) — alle Overlays MÜSSEN danach kommen,
        // sonst würde die Terrain-Textur sie komplett verdecken (Vorgabe 5: Overlays "teilweise
        // transparent, sodass man... noch erkennen kann, was sich auf dem Grundstück befindet").
        renderTerrain(mapArea);
        renderChunkGrid(mapArea, townHallPosition);
        renderOutsideCells(mapArea, townHallPosition);
        renderPlotBorders(mapArea, townHallPosition);
        renderPlots(mapArea, townHallPosition);
        renderSelectionHighlight(mapArea, townHallPosition);
        mapArea.computeContentSize();
        restoreOrCenterMap(mapArea, townHallPosition);

        renderDetailPanel();
        renderNavRail(findPaneOfTypeByID("navRail", View.class));
        initializeCityCamera();
        mapController = new CityMapController(this, mapArea, mapState);
        if (viewport != null) restoreViewport(mapArea);
    }

    private void initializeCityCamera() {
        if (mapState.initialized) return;
        var hall = townHall.getPosition();
        int size = payload.mapData().plotSizeChunks();
        int minDx = payload.ownedPlots().stream().mapToInt(PlotInfo::dx).min().orElse(0);
        int maxDx = payload.ownedPlots().stream().mapToInt(PlotInfo::dx).max().orElse(0);
        int minDz = payload.ownedPlots().stream().mapToInt(PlotInfo::dz).min().orElse(0);
        int maxDz = payload.ownedPlots().stream().mapToInt(PlotInfo::dz).max().orElse(0);
        int baseX = (hall.getX() >> 4) * 16 - size / 2 * 16;
        int baseZ = (hall.getZ() >> 4) * 16 - size / 2 * 16;
        // Plot bounds are authoritative; vertical allowance accommodates buildings above terrain.
        mapState.camera.bounds = new CityMapCamera.Bounds(baseX + minDx * size * 16, hall.getY() - 16,
                baseZ + minDz * size * 16, baseX + (maxDx + 1) * size * 16, hall.getY() + 48,
                baseZ + (maxDz + 1) * size * 16);
        mapState.camera.fitCityToView();
        mapState.initialized = true;
    }

    void mapFullscreenRendering(boolean fullscreen) {
        windowRenderType = fullscreen ? WindowRenderType.FULLSCREEN : WindowRenderType.OVERSIZED_VANILLA;
    }

    @Override public boolean onKeyTyped(char character, int key) {
        if (mapController != null && mapController.key(key)) return true;
        return super.onKeyTyped(character, key);
    }

    @Override public void onUpdate() {
        super.onUpdate();
        if (mapController != null) mapController.update();
    }

    @Override public void onClosed() {
        if (mapController != null) mapController.close();
        super.onClosed();
    }

    @Override
    protected boolean shouldRenderDefaultSidebar() {
        return false;
    }

    private static ResourceLocation texture(String fileName) {
        return ResourceLocation.fromNamespaceAndPath(UrbanExpansionMod.MODID, "textures/gui/" + fileName);
    }

    private void fillTemplateMask(String id, int[] color) {
        View area = findPaneOfTypeByID(id, View.class);
        addSolidRect(area, 0, 0, area.getWidth(), area.getHeight(), color);
    }

    /** Übersetzter Text in Minecrafts Standardschrift — Nutzer-Feedback: bei der Vanilla-Pixelschrift
     * bleiben statt der zwischenzeitlich testweise eingeführten eigenen Schriftart (Poppins). */
    private static MutableComponent regular(String key, Object... args) {
        return Component.translatable(key, args);
    }

    /** Übersetzter Text in Minecrafts Standard-Fettschrift für Überschriften/Buttons (Vanilla
     * {@link ChatFormatting#BOLD}, keine eigene Schriftart mehr, siehe {@link #regular}). */
    private static MutableComponent bold(String key, Object... args) {
        return Component.translatable(key, args).withStyle(ChatFormatting.BOLD);
    }

    // ---------------------------------------------------------------------------------------
    // Navigationsleiste (ersetzt die alten Buch-Lesezeichen/-Reiter).
    // ---------------------------------------------------------------------------------------

    /**
     * Legt auf 5 der 6 im Buch-Hintergrundbild bereits eingezeichneten Navigationskacheln
     * ({@link #NAV_TAB_CENTER_Y}) unsichtbare Klickflächen — die Icon-Grafiken selbst (Buch/Person/
     * Gruppe/Diagramm/Zahnrad/Fragezeichen) sind bereits Teil des Bilds, kein eigenes Icon-Rendering
     * mehr nötig. Zuordnung zu den bestehenden 5 Zielen der alten Vorlage: Buch→Übersicht (war
     * "Kirche"), Person→Information (war "Gebäude"), Gruppe→Kolonisten (war "Leute"), Diagramm→
     * Stadtverwaltung, Zahnrad→Einstellungen. Die MineColonies-Seiten Permissions/Stats/Alliance
     * haben hier bewusst KEINEN eigenen Reiter — sie bleiben über die Actions-Seite erreichbar, die
     * ihre eigene, vollständige 7-Tab-Buch-Navigation unverändert behält. Das Fragezeichen (6.
     * Kachel) bleibt mangels Gegenstück ungenutzt.
     */
    private void renderNavRail(View navRail) {
        addNavTab(navRail, NAV_TAB_CENTER_Y[0], () -> new WindowMainPage(townHall).open(),
                regular("urbanexpansion.ui.plots.nav.actions"));
        addNavTab(navRail, NAV_TAB_CENTER_Y[1], () -> new WindowInfoPage(townHall).open(),
                regular("urbanexpansion.ui.plots.nav.info"));
        addNavTab(navRail, NAV_TAB_CENTER_Y[2], () -> new WindowCitizenPage(townHall).open(),
                regular("urbanexpansion.ui.plots.nav.citizens"));
        addNavTab(navRail, NAV_TAB_CENTER_Y[3], () -> PacketDistributor.sendToServer(RequestDashboardPayload.INSTANCE),
                regular("urbanexpansion.ui.dashboard.button"));
        addNavTab(navRail, NAV_TAB_CENTER_Y[4], () -> new WindowSettings(townHall).open(),
                regular("urbanexpansion.ui.plots.nav.settings"));
    }

    private void addNavTab(View navRail, int centerY, Runnable onClick, MutableComponent tooltip) {
        addInvisibleButton(navRail, NAV_TAB_X, centerY - NAV_TAB_HEIGHT / 2, NAV_TAB_WIDTH, NAV_TAB_HEIGHT, onClick, tooltip);
    }

    // ---------------------------------------------------------------------------------------
    // Linke Seite: Kartenansicht.
    // ---------------------------------------------------------------------------------------

    /**
     * Pixel-Ursprung (Content-Koordinaten des Rathaus-Chunks, {@code dx=dz=0}) innerhalb des jetzt
     * viel größeren, frei verschiebbaren Kartenkoordinatenraums von {@code mapArea}
     * ({@link ZoomDragView}). {@link ZoomDragView#computeContentSize()} misst die Content-Ausdehnung
     * nur als Maximum ab {@code (0,0)} (Kind-Panes dürfen also NICHT negativ positioniert werden,
     * sonst würde dieser Teil des Inhalts nicht in die Scroll-Grenzen einberechnet). Der Ursprung
     * wird deshalb auf die tatsächliche minimale Terrain-Ausdehnung gelegt (statt wie früher bei der
     * festen Box einfach deren Mitte zu nehmen) — der am weitesten westlich/nördlich abgetastete
     * Chunk landet so exakt bei Pixel {@code (0,0)}. Direkt aus {@link TerrainImageData#originChunkDx()}
     * gelesen, kein Scannen einer Tile-Liste mehr nötig.
     */
    private PlotMapTransform.Point computeTownHallPosition() {
        TerrainImageData terrain = payload.mapData().terrainImage();
        if (terrain.chunkSpanX() <= 0) {
            return new PlotMapTransform.Point(0, 0);
        }
        return PlotMapTransform.townHallPosition(terrain, CHUNK_PIXEL_SIZE);
    }

    /**
     * Zentriert die Ansicht beim Öffnen auf den Rathaus-Chunk (Vorgabe 8: "Stadt als Mittelpunkt")
     * — {@link ZoomDragView} startet sonst bei Scroll {@code (0,0)}, was in diesem Koordinatenschema
     * die nordwestliche Ecke des geladenen Kartenausschnitts wäre, nicht das Rathaus. Formel folgt
     * direkt aus {@link ZoomDragView#calcInverseAbsoluteX}: Bildschirmposition eines Content-Punkts
     * ist {@code punkt * scale - scrollX}; für Zentrierung soll das genau die halbe Viewport-Breite
     * ergeben.
     */
    private void restoreOrCenterMap(ZoomDragView mapArea, PlotMapTransform.Point townHallPosition) {
        // Cover the entire torn opening even when the loaded terrain is smaller than the view.
        // One uniform scale preserves square chunks; scroll limits keep its edges inside the view.
        TerrainImageData terrain = payload.mapData().terrainImage();
        double minimumScale = PlotMapTransform.coverScale(mapArea.getWidth(), mapArea.getHeight(),
                terrain.chunkSpanX() * CHUNK_PIXEL_SIZE, terrain.chunkSpanZ() * CHUNK_PIXEL_SIZE);
        mapArea.setMinScale(Math.max(1.0, minimumScale));
        mapArea.setMaxScale(Math.max(mapArea.getMaxScale(), mapArea.getMinScale()));
        mapArea.setScaleRaw(mapArea.getMinScale());
        if (viewport != null) {
            restoreViewport(mapArea);
            return;
        }
        mapArea.setScrollX(townHallPosition.x() * mapArea.getScale() - mapArea.getWidth() / 2.0);
        mapArea.setScrollY(townHallPosition.y() * mapArea.getScale() - mapArea.getHeight() / 2.0);
    }

    private void restoreViewport(ZoomDragView area) {
        area.setScaleRaw(viewport.scale());
        area.setScrollX(viewport.centerX() * area.getScale() - area.getWidth() / 2.0);
        area.setScrollY(viewport.centerY() * area.getScale() - area.getHeight() / 2.0);
    }

    /**
     * Alle Plot-Rasterkoordinaten, die im Payload als besessen, kaufbar oder gesperrt gemeldet
     * wurden (Vereinigungsmenge, dedupliziert) — gemeinsame Grundlage für {@link #renderOutsideCells}
     * und {@link #plotGridPixelBounds}, damit beide exakt denselben Plot-Bereich zugrunde legen.
     */
    private Set<PlotCoord> allPlotCoords() {
        Set<PlotCoord> covered = new HashSet<>();
        for (PlotInfo plot : payload.ownedPlots()) {
            covered.add(new PlotCoord(plot.dx(), plot.dz()));
        }
        for (PurchasablePlotInfo candidate : payload.purchasablePlots()) {
            covered.add(new PlotCoord(candidate.plotDx(), candidate.plotDz()));
        }
        for (UnavailablePlotInfo unavailable : payload.mapData().unavailablePlots()) {
            covered.add(new PlotCoord(unavailable.plotDx(), unavailable.plotDz()));
        }
        return covered;
    }

    /**
     * Pixel-Grenzen {@code [left, right, top, bottom]} des Bereichs, in dem tatsächlich Plot-Daten
     * existieren (Stadt + angrenzende kauf-/gesperrte Kandidaten-Plots aus {@link #allPlotCoords}),
     * oder {@code null} ohne jegliche Plot-Daten.
     *
     * <p>GEFUNDENER BUG (Nutzer-Vorgabe: "the overlay does not extend into unrelated parts of the
     * map"): {@link #renderChunkGrid} und {@link #renderPlotBorders} nutzten bisher {@link #mapBounds},
     * also den VOLLEN geladenen Terrain-Ausschnitt inklusive des reinen Hintergrund-Rands
     * ({@code config: land.mapViewRadiusChunks}, standardmäßig 12 Chunks über die Stadt hinaus) — das
     * dichte, kräftige Plot-Rahmenraster zog sich dadurch weit über Bereiche, in denen gar keine
     * Plots existieren. Diese Methode nutzt dieselbe {@link #plotGridOrigin}/{@link #plotStep}-
     * Transformation wie die Overlays selbst, aber begrenzt auf die tatsächliche Boundingbox der
     * gemeldeten Plot-Koordinaten — Chunk-/Plot-Raster enden dadurch exakt dort, wo auch die
     * Overlays enden, statt am viel größeren Terrain-Rand.</p>
     */
    @Nullable
    private int[] plotGridPixelBounds(PlotMapTransform.Point townHallPosition) {
        Set<PlotCoord> covered = allPlotCoords();
        if (covered.isEmpty()) {
            return null;
        }

        int minDx = Integer.MAX_VALUE;
        int maxDx = Integer.MIN_VALUE;
        int minDz = Integer.MAX_VALUE;
        int maxDz = Integer.MIN_VALUE;
        for (PlotCoord coord : covered) {
            minDx = Math.min(minDx, coord.dx());
            maxDx = Math.max(maxDx, coord.dx());
            minDz = Math.min(minDz, coord.dz());
            maxDz = Math.max(maxDz, coord.dz());
        }

        PlotMapTransform.Point plotOrigin = plotGridOrigin(townHallPosition);
        int plotStep = plotStep();
        int left = plotOrigin.x() + minDx * plotStep;
        int right = plotOrigin.x() + (maxDx + 1) * plotStep;
        int top = plotOrigin.y() + minDz * plotStep;
        int bottom = plotOrigin.y() + (maxDz + 1) * plotStep;
        return new int[]{left, right, top, bottom};
    }

    /**
     * Blickdichter, Vanilla-artig reliefschattierter Geländehintergrund als EINE Textur (Nutzer-
     * Vorgabe: "detaillierte Minecraft-Top-Down-Karte statt zufälliger Pixeltextur") — baut aus
     * {@link TerrainImageData#rgb()} einmalig eine {@link NativeImage}, registriert sie unter
     * {@link #TERRAIN_TEXTURE} und zeigt sie als EIN {@link Image}-Kind, das genau den (durch
     * {@link #CHUNK_PIXEL_SIZE} skalierten) Chunk-Bereich abdeckt — GPU übernimmt das Strecken beim
     * Zoomen, kein eigenes Kachel-Grid nötig. Die Textur startet immer bei Content-Koordinate
     * {@code (0,0)}; die Rathaus-Position innerhalb dieses Bereichs wird ausschließlich für
     * Raster, Overlays und die Startzentrierung verwendet. Dadurch verwenden Gelände und Plots
     * dieselbe Welttransformation, ohne den Terrain-Hintergrund doppelt zu verschieben.
     */
    private void renderTerrain(View mapArea) {
        TerrainImageData terrain = payload.mapData().terrainImage();
        if (terrain.chunkSpanX() <= 0) {
            return;
        }

        NativeImage image = buildNativeImage(terrain.rgb(), terrain.pixelWidth(), terrain.pixelHeight());
        Minecraft.getInstance().getTextureManager().register(TERRAIN_TEXTURE, new DynamicTexture(image));

        Image terrainImage = new Image();
        terrainImage.setPosition(0, 0);
        terrainImage.setSize(terrain.chunkSpanX() * CHUNK_PIXEL_SIZE, terrain.chunkSpanZ() * CHUNK_PIXEL_SIZE);
        terrainImage.setImage(TERRAIN_TEXTURE, false);
        addChildToView(mapArea, terrainImage);
    }

    /**
     * Baut eine {@link NativeImage} aus einem reihenweisen RGB-Byte-Array ({@link TerrainImageData#rgb()}
     * bzw. dessen Ausschnitt für {@link #renderPreview}). {@code packNativeImageColor} kapselt die
     * bekannte Eigenheit von {@code NativeImage#setPixelRGBA}: der Int-Parameter ist trotz des
     * Methodennamens ABGR (Alpha höchstes Byte, Rot niedrigstes) statt ARGB, wegen der internen
     * Little-Endian-Speicherung als {@code Format.RGBA}-Bytes.
     */
    private static NativeImage buildNativeImage(byte[] rgb, int width, int height) {
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, Math.max(1, width), Math.max(1, height), false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = (y * width + x) * 3;
                int red = rgb[i] & 0xFF;
                int green = rgb[i + 1] & 0xFF;
                int blue = rgb[i + 2] & 0xFF;
                image.setPixelRGBA(x, y, packNativeImageColor(red, green, blue, 255));
            }
        }
        return image;
    }

    private static int packNativeImageColor(int red, int green, int blue, int alpha) {
        return (alpha << 24) | (blue << 16) | (green << 8) | red;
    }

    /**
     * Dünne Chunk-Gitterlinien über dem Gelände, wie bei Minimap-Mods (FTB Chunks/JourneyMap)
     * üblich — rein optisch, hilft die Karte als "Karte" statt als abstraktes Farbbild zu lesen.
     * Bewusst auf die tatsächliche Ausdehnung des Plot-Bereichs begrenzt ({@link #plotGridPixelBounds},
     * NICHT den ganzen geladenen Kartenausschnitt inkl. Hintergrund-Rand) — sonst zieht sich das
     * Gitter sichtbar leer über Bereiche, in denen gar keine Plots liegen.
     */
    private void renderChunkGrid(View mapArea, PlotMapTransform.Point townHallPosition) {
        int[] bounds = plotGridPixelBounds(townHallPosition);
        if (bounds == null) {
            return;
        }
        int left = bounds[0];
        int right = bounds[1];
        int top = bounds[2];
        int bottom = bounds[3];

        for (int x = left; x <= right; x += CHUNK_PIXEL_SIZE) {
            addSolidRect(mapArea, x, top, 1, bottom - top, GRID_LINE_COLOR);
        }
        for (int y = top; y <= bottom; y += CHUNK_PIXEL_SIZE) {
            addSolidRect(mapArea, left, y, right - left, 1, GRID_LINE_COLOR);
        }
    }

    /**
     * Deutlich kräftigere Rahmenlinie exakt an den 3×3-Plot-Grenzen, zusätzlich zu den dezenten
     * Chunk-Gitterlinien ({@link #renderChunkGrid}) — Vorgabe: "äußere Grundstücksgrenze deutlich
     * stärker hervorgehoben". Das Plot-Raster hängt am Rathaus-Chunk ({@code origin}), nicht am
     * Kartenrand — {@link #alignToStep} findet daher die erste Linie relativ zum Plot-Ursprung,
     * nicht einfach ab {@code left}/{@code top}.
     */
    private void renderPlotBorders(View mapArea, PlotMapTransform.Point townHallPosition) {
        int[] bounds = plotGridPixelBounds(townHallPosition);
        if (bounds == null) {
            return;
        }
        int left = bounds[0];
        int right = bounds[1];
        int top = bounds[2];
        int bottom = bounds[3];

        PlotMapTransform.Point plotOrigin = plotGridOrigin(townHallPosition);
        int plotStep = plotStep();

        // Anker ist plotOrigin (Plot-Raster), NICHT origin (Chunk-0-Kante) — sonst derselbe
        // Halb-Chunk-Versatz-Bug wie zuvor bei cellPosition (siehe dortige Klassendoku).
        for (int x = alignToStep(plotOrigin.x(), plotStep, left); x <= right; x += plotStep) {
            addSolidRect(mapArea, x, top, PLOT_BOUNDARY_THICKNESS, bottom - top, PLOT_BOUNDARY_COLOR);
        }
        for (int y = alignToStep(plotOrigin.y(), plotStep, top); y <= bottom; y += plotStep) {
            addSolidRect(mapArea, left, y, right - left, PLOT_BOUNDARY_THICKNESS, PLOT_BOUNDARY_COLOR);
        }
    }

    /** Kleinste Koordinate {@code >= from}, die ein ganzzahliges Vielfaches von {@code step}
     * Schritten von {@code anchor} entfernt liegt — für ein Raster, das an einem beliebigen Punkt
     * verankert ist statt bei 0 (das Plot-Raster hängt am Rathaus-Chunk, nicht am Kartenrand). */
    private static int alignToStep(int anchor, int step, int from) {
        int k = (int) Math.ceil((from - anchor) / (double) step);
        return anchor + k * step;
    }

    /**
     * Halbtransparentes Plot-Overlay über dem Gelände: eigene Plots dunkelgrün ("Im Besitz"),
     * kaufbare Plots hellgrün ("Verfügbar") mit Klick-Handler, nicht verfügbare Plots rot ohne
     * Klick. Ein Klick wählt den Plot nur aus (siehe Klassendoku) statt sofort zu kaufen/verkaufen.
     */
    private void renderPlots(ZoomDragView mapArea, PlotMapTransform.Point townHallPosition) {
        int plotStep = plotStep();
        int overlaySize = overlaySizePx(plotStep);

        for (PlotInfo plot : payload.ownedPlots()) {
            PlotCoord coord = new PlotCoord(plot.dx(), plot.dz());
            int[] pos = cellPosition(townHallPosition, coord, plotStep, overlaySize, overlaySize);
            addSolidRect(mapArea, pos[0], pos[1], overlaySize, overlaySize, COLOR_OWNED);
            addRectBorder(mapArea, pos[0], pos[1], overlaySize, overlaySize, BORDER_THICKNESS, BORDER_OWNED);
            addIconOverlay(mapArea, pos[0], pos[1], overlaySize, overlaySize, ICON_CHECK);
            addPlotTileButton(mapArea, pos[0], pos[1], overlaySize, overlaySize,
                    () -> selectPlot(mapArea, coord),
                    regular("urbanexpansion.ui.plots.map.select"));
        }

        for (PurchasablePlotInfo candidate : payload.purchasablePlots()) {
            PlotCoord coord = new PlotCoord(candidate.plotDx(), candidate.plotDz());
            int[] pos = cellPosition(townHallPosition, coord, plotStep, overlaySize, overlaySize);
            addSolidRect(mapArea, pos[0], pos[1], overlaySize, overlaySize, COLOR_PURCHASABLE);
            addRectBorder(mapArea, pos[0], pos[1], overlaySize, overlaySize, BORDER_THICKNESS, BORDER_PURCHASABLE);
            addPlotTileButton(mapArea, pos[0], pos[1], overlaySize, overlaySize,
                    () -> selectPlot(mapArea, coord),
                    regular("urbanexpansion.ui.plots.map.select"));
        }

        for (UnavailablePlotInfo unavailable : payload.mapData().unavailablePlots()) {
            PlotCoord coord = new PlotCoord(unavailable.plotDx(), unavailable.plotDz());
            int[] pos = cellPosition(townHallPosition, coord, plotStep, overlaySize, overlaySize);
            addSolidRect(mapArea, pos[0], pos[1], overlaySize, overlaySize, COLOR_UNAVAILABLE);
            addRectBorder(mapArea, pos[0], pos[1], overlaySize, overlaySize, BORDER_THICKNESS, BORDER_UNAVAILABLE);
            addIconOverlay(mapArea, pos[0], pos[1], overlaySize, overlaySize, ICON_LOCK);
        }
    }

    /** Öffnet die Detailansicht für einen anderen Plot, ohne Pan oder Zoom zurückzusetzen. Erneutes
     * Anklicken des BEREITS ausgewählten Plots wählt ihn stattdessen ab — die neue Buchvorlage hat
     * keinen eigenen Abbrechen-Button mehr (nur noch ein Kaufen-/Verkaufen-Balken), das übernimmt
     * diese Klick-Logik. */
    private void selectPlot(ZoomDragView mapArea, PlotCoord coord) {
        MapViewport currentViewport = new MapViewport(
                (mapArea.getScrollX() + mapArea.getWidth() / 2.0) / mapArea.getScale(),
                (mapArea.getScrollY() + mapArea.getHeight() / 2.0) / mapArea.getScale(), mapArea.getScale());
        PlotCoord next = coord.equals(selected) ? null : coord;
        new WindowPlotsPage(townHall, payload, next, currentViewport, mapState).open();
    }

    /**
     * Rasterzellen, die weder besessen noch kaufbar noch als "nicht verfügbar" gemeldet wurden,
     * innerhalb der Bounding Box dieser drei Mengen — gerendert als grauer "Außerhalb"-Hintergrund
     * VOR den übrigen Kategorien.
     */
    private void renderOutsideCells(View mapArea, PlotMapTransform.Point townHallPosition) {
        Set<PlotCoord> covered = allPlotCoords();
        if (covered.isEmpty()) {
            return;
        }

        int minDx = Integer.MAX_VALUE;
        int maxDx = Integer.MIN_VALUE;
        int minDz = Integer.MAX_VALUE;
        int maxDz = Integer.MIN_VALUE;
        for (PlotCoord coord : covered) {
            minDx = Math.min(minDx, coord.dx());
            maxDx = Math.max(maxDx, coord.dx());
            minDz = Math.min(minDz, coord.dz());
            maxDz = Math.max(maxDz, coord.dz());
        }

        int plotStep = plotStep();
        int overlaySize = overlaySizePx(plotStep);
        for (int dx = minDx; dx <= maxDx; dx++) {
            for (int dz = minDz; dz <= maxDz; dz++) {
                PlotCoord coord = new PlotCoord(dx, dz);
                if (!covered.contains(coord)) {
                    int[] pos = cellPosition(townHallPosition, coord, plotStep, overlaySize, overlaySize);
                    addSolidRect(mapArea, pos[0], pos[1], overlaySize, overlaySize, COLOR_OUTSIDE);
                    addIconOverlay(mapArea, pos[0], pos[1], overlaySize, overlaySize, ICON_LOCK);
                }
            }
        }
    }

    /** Goldene Markierung über dem aktuell ausgewählten Plot, zuletzt gezeichnet (oberste Ebene),
     * mit deutlich dickerem Rahmen als die übrigen Kategorien (Vorgabe: "deutlich sichtbarer
     * 48×48-Block-Rahmen"). */
    private void renderSelectionHighlight(View mapArea, PlotMapTransform.Point townHallPosition) {
        if (selected == null) {
            return;
        }
        int plotStep = plotStep();
        int overlaySize = overlaySizePx(plotStep);
        int[] pos = cellPosition(townHallPosition, selected, plotStep, overlaySize, overlaySize);
        addSolidRect(mapArea, pos[0], pos[1], overlaySize, overlaySize, COLOR_SELECTED);
        addRectBorder(mapArea, pos[0], pos[1], overlaySize, overlaySize, BORDER_THICKNESS_SELECTED, BORDER_SELECTED);
    }

    private int plotStep() {
        return PlotMapTransform.plotStep(payload.mapData().plotSizeChunks(), CHUNK_PIXEL_SIZE);
    }

    private int overlaySizePx(int plotStep) {
        return Math.max(1, plotStep - PLOT_OVERLAY_GAP);
    }

    /**
     * Pixel-Position der linken/oberen Kante von Plot {@code (0,0)} — GEFUNDENER BUG (Nutzer-Vorgabe:
     * "Ursache beheben, nicht nur optisch verschieben"): Plot {@code plotDx=0} beginnt laut
     * {@code PlotManager#originChunkOf} nicht bei Chunk 0 (dem Rathaus-Chunk, {@link #computeTownHallPosition}),
     * sondern bei Chunk {@code -half} ({@code originX = townHallChunk.x + plotDx*plotSizeChunks - half},
     * {@code half = plotSizeChunks/2}) — bei {@code plotSizeChunks=3} also einen Chunk weiter
     * westlich/nördlich. Die vorherige Fassung von {@link #cellPosition} ignorierte das und zog
     * Plots stattdessen einfach um die halbe Overlay-BREITE vom Karten-Ursprung ab
     * ({@code origin - overlayWidth/2}) — das trifft NUR zufällig ungefähr, versetzt Plots aber
     * tatsächlich um einen halben Chunk gegenüber dem echten Chunk-Raster (sichtbar als "Plot läuft
     * mitten durch einen Chunk"). Diese Methode berechnet den Versatz stattdessen direkt aus den
     * echten Chunk-Koordinaten, exakt wie {@code PlotManager} selbst — Karte, Chunk-Raster und
     * Plot-Overlay liegen dadurch garantiert im selben Koordinatensystem.
     */
    private PlotMapTransform.Point plotGridOrigin(PlotMapTransform.Point townHallPosition) {
        return PlotMapTransform.plotGridOrigin(townHallPosition, payload.mapData().plotSizeChunks(), CHUNK_PIXEL_SIZE);
    }

    private int[] cellPosition(PlotMapTransform.Point townHallPosition, PlotCoord coord, int plotStep, int overlayW, int overlayH) {
        PlotMapTransform.Point plotPosition = PlotMapTransform.plotPosition(townHallPosition, coord.dx(), coord.dz(),
                payload.mapData().plotSizeChunks(), CHUNK_PIXEL_SIZE);
        // (plotStep - overlayW)/2 statt overlayW/2: schrumpft die Kachel symmetrisch um den kleinen
        // Sichtbarkeits-Rand ({@link #PLOT_OVERLAY_GAP}) auf die tatsächliche, chunk-genaue Kante,
        // statt (wie der Bug) die ganze Kachel um einen halben Chunk zu verschieben.
        int cellX = plotPosition.x() + (plotStep - overlayW) / 2;
        int cellY = plotPosition.y() + (plotStep - overlayH) / 2;
        return new int[]{cellX, cellY};
    }

    // ---------------------------------------------------------------------------------------
    // Rechte Seite: Grundstückdetails-Panel.
    // ---------------------------------------------------------------------------------------

    /**
     * Automatisch erzeugte Lagebezeichnung aus der Himmelsrichtung des Plots relativ zum
     * Rathaus-Plot {@code (0,0)} (Nutzer-Vorgabe: "Falls das bestehende System keine Namen für
     * Grundstücke besitzt, soll keine neue komplexe Namenslogik erfunden werden" — das hier ist
     * bewusst nur eine reine Vorzeichen-Auswertung von {@code dx}/{@code dz}, keine echte
     * Namensverwaltung). Minecraft-Konvention: Norden = {@code -Z}, Osten = {@code +X}.
     */
    private MutableComponent locationName(PlotCoord coord) {
        if (coord.dx() == 0 && coord.dz() == 0) {
            return regular("urbanexpansion.ui.plots.detail.location.center");
        }
        String northSouth = coord.dz() < 0 ? "north" : coord.dz() > 0 ? "south" : "";
        String eastWest = coord.dx() > 0 ? "east" : coord.dx() < 0 ? "west" : "";
        return regular("urbanexpansion.ui.plots.detail.location." + northSouth + eastWest);
    }

    /**
     * Text-Einstufung der tatsächlich abgetasteten Geländehöhen-Differenz ({@link PlotLocationInfo#heightRangeBlocks()},
     * echte Weltdaten — siehe {@code PlotsCommand#heightRangeOf}) in eine grobe "Gelände"-Kategorie.
     */
    private MutableComponent terrainLabel(int heightRangeBlocks) {
        String key;
        if (heightRangeBlocks <= TERRAIN_FLAT_MAX_BLOCKS) {
            key = "flat";
        } else if (heightRangeBlocks <= TERRAIN_SLIGHTLY_HILLY_MAX_BLOCKS) {
            key = "slightlyHilly";
        } else if (heightRangeBlocks <= TERRAIN_HILLY_MAX_BLOCKS) {
            key = "hilly";
        } else {
            key = "mountainous";
        }
        return regular("urbanexpansion.ui.plots.detail.terrain." + key);
    }

    /**
     * Befüllt die rechte Seite anhand von {@link #selected}: ohne Auswahl nur der Platzhaltertext,
     * mit Auswahl Vorschau + die 4 Detail-Werte (Größe/Gelände/Lage/Entfernung, siehe Klassendoku
     * zur neuen Buchvorlage) plus Besonderheiten und Kaufen-/Verkaufen-Bedienung (kaufbarer bzw.
     * eigener verkäuflicher Plot) oder ein Hinweistext anstelle von Preis/Button (eigener,
     * nicht-verkäuflicher Start-Plot). Anders als bei der alten Vorlage bleiben die 4 Detail-Werte
     * und die Besonderheiten-Liste dabei IMMER sichtbar — nur der Preis-/Kaufbereich wird ersetzt,
     * da die neue Vorlage dafür getrennte Bereiche vorsieht statt eines gemeinsamen Blocks.
     */
    private void renderDetailPanel() {
        Text header = findPaneOfTypeByID("detailsHeader", Text.class);
        Text placeholder = findPaneOfTypeByID("detailPlaceholder", Text.class);
        View preview = findPaneOfTypeByID("detailPreview", View.class);
        Text sizeValue = findPaneOfTypeByID("detailSizeValue", Text.class);
        Text terrainValue = findPaneOfTypeByID("detailTerrainValue", Text.class);
        Text locationValue = findPaneOfTypeByID("detailLocationValue", Text.class);
        Text distanceValue = findPaneOfTypeByID("detailDistanceValue", Text.class);
        Text zoningValue = findPaneOfTypeByID("detailZoningValue", Text.class);
        Text requirementsValue = findPaneOfTypeByID("detailRequirementsValue", Text.class);
        Text priceText = findPaneOfTypeByID("detailPrice", Text.class);
        Text startingHint = findPaneOfTypeByID("detailStartingHint", Text.class);
        ButtonImage confirmButton = findPaneOfTypeByID("detailConfirmButton", ButtonImage.class);
        confirmButton.setTextColor(TEXT_COLOR_CONFIRM);
        List<Text> featureLines = List.of(
                findPaneOfTypeByID("detailFeature1", Text.class),
                findPaneOfTypeByID("detailFeature2", Text.class),
                findPaneOfTypeByID("detailFeature3", Text.class)
        );
        List<Text> detailValues = List.of(sizeValue, terrainValue, locationValue, distanceValue,
                zoningValue, requirementsValue);

        Optional<PurchasablePlotInfo> purchasable = selected == null ? Optional.empty() : payload.purchasablePlots().stream()
                .filter(p -> p.plotDx() == selected.dx() && p.plotDz() == selected.dz()).findFirst();
        Optional<PlotInfo> owned = selected == null ? Optional.empty() : payload.ownedPlots().stream()
                .filter(p -> p.dx() == selected.dx() && p.dz() == selected.dz()).findFirst();

        boolean hasSelection = purchasable.isPresent() || owned.isPresent();
        placeholder.setVisible(!hasSelection);
        preview.setVisible(hasSelection);
        for (Text value : detailValues) {
            value.setVisible(hasSelection);
        }
        for (Text line : featureLines) {
            line.setVisible(hasSelection);
        }

        if (!hasSelection) {
            // Nutzer-Vorgabe 8: "Kein ausgewähltes Grundstück" — Kopfzeile zeigt einen Platzhaltertitel
            // statt einer erfundenen Grundstücks-ID, der Rest bleibt beim bestehenden Hinweistext
            // (placeholder, oben bereits sichtbar geschaltet).
            header.setText(bold("urbanexpansion.ui.plots.detail.headerPlaceholder"));
            priceText.setVisible(false);
            startingHint.setVisible(false);
            confirmButton.setVisible(false);
            return;
        }

        PlotFeatures features = purchasable.map(PurchasablePlotInfo::features).orElseGet(() -> owned.get().features());

        // Nutzer-Vorgabe 1: Grundstücks-ID/Koordinate — das bestehende System kennt keine echten
        // Grundstücksnamen/-nummern, daher die Chunk-/Plot-Koordinate als ID statt einer erfundenen
        // Nummerierung ("Plot #27" in der Vorlage ist nur ein Beispielwert).
        header.setText(bold("urbanexpansion.ui.plots.detail.headerSelected", selected.dx(), selected.dz()));

        renderPreview(preview, selected);
        // Nur die Werte — "Size:"/"Terrain:"/"Location:"/"Distance:" sind feste Beschriftungen der
        // Buchvorlage, siehe plots.xml.
        int blocks = payload.mapData().plotSizeChunks() * 16;
        sizeValue.setText(Component.literal(blocks + " × " + blocks));
        PaneBuilders.singleLineTooltip(regular("urbanexpansion.ui.plots.detail.sizeValue",
                payload.mapData().plotSizeChunks(), payload.mapData().plotSizeChunks(),
                blocks, blocks), sizeValue);
        terrainValue.setText(terrainLabel(features.location().heightRangeBlocks()));
        PaneBuilders.singleLineTooltip(regular("urbanexpansion.ui.plots.detail.biomeAndTerrain",
                biomeName(features.biomeId()), terrainLabel(features.location().heightRangeBlocks())), terrainValue);
        String direction = selected.dz() < 0 ? "north" : selected.dz() > 0 ? "south" : "";
        direction += selected.dx() > 0 ? "east" : selected.dx() < 0 ? "west" : "";
        locationValue.setText(regular("urbanexpansion.ui.plots.detail.compass." + (direction.isEmpty() ? "center" : direction)));
        PaneBuilders.singleLineTooltip(locationName(selected), locationValue);
        zoningValue.setText(Component.literal("—"));
        PaneBuilders.singleLineTooltip(regular("urbanexpansion.ui.plots.detail.noZoningData"), zoningValue);
        distanceValue.setText(regular("urbanexpansion.ui.plots.detail.distanceValue", features.location().distanceToCenterBlocks()));
        String requirementKey = purchasable.isPresent()
                ? (payload.footer().treasuryBalance() >= purchasable.get().price() ? "ready" : "funds")
                : "owned";
        requirementsValue.setText(regular("urbanexpansion.ui.plots.detail.requirementsShort." + requirementKey));
        PaneBuilders.singleLineTooltip(regular("urbanexpansion.ui.plots.detail.requirements." + requirementKey), requirementsValue);
        renderFeatureLines(featureLines, features);
        attachPriceBreakdownTooltip(priceText, features.breakdown(), payload.footer().treasuryBalance());

        if (purchasable.isPresent()) {
            long price = purchasable.get().price();
            priceText.setVisible(true);
            priceText.setText(regular("urbanexpansion.ui.plots.detail.priceValue", price));
            startingHint.setVisible(false);
            confirmButton.setVisible(true);
            confirmButton.setText(bold("urbanexpansion.ui.plots.detail.buyButton"));
            confirmButton.setHandler(ignored -> PacketDistributor.sendToServer(
                    new RequestLandPurchasePayload(selected.dx(), selected.dz())));
        } else {
            PlotInfo ownedPlot = owned.get();
            if (ownedPlot.sellable()) {
                priceText.setVisible(true);
                priceText.setText(regular("urbanexpansion.ui.plots.detail.priceValue", ownedPlot.sellPrice()));
                startingHint.setVisible(false);
                confirmButton.setVisible(true);
                confirmButton.setText(bold(saleConfirmationArmed
                        ? "urbanexpansion.ui.plots.detail.confirmSaleButton"
                        : "urbanexpansion.ui.plots.detail.sellButton"));
                confirmButton.setHandler(ignored -> {
                    if (!saleConfirmationArmed) {
                        saleConfirmationArmed = true;
                        renderDetailPanel();
                        return;
                    }
                    saleConfirmationArmed = false;
                    PacketDistributor.sendToServer(new RequestPlotSalePayload(selected.dx(), selected.dz()));
                });
            } else {
                priceText.setVisible(false);
                startingHint.setVisible(true);
                confirmButton.setVisible(false);
            }
        }
    }

    /**
     * Kleine Lagekarte des ausgewählten Plots im Detail-Panel: derselbe reliefschattierte
     * Geländeausschnitt wie die große Karte ({@link #renderTerrain}), aber mit einem echten
     * 7×5-Chunk-Umfeld und goldener Umrandung des darin liegenden 3×3-Plots. Das liefert räumlichen
     * Kontext und vermeidet den groben, stark hochskalierten 24×24-Pixel-Ausschnitt der alten
     * Vorschau. Die Darstellung wird proportional in den breiten Buchrahmen eingepasst und nie
     * verzerrt.
     */
    private void renderPreview(View preview, PlotCoord coord) {
        TerrainImageData terrain = payload.mapData().terrainImage();
        int plotSizeChunks = payload.mapData().plotSizeChunks();
        int half = plotSizeChunks / 2;
        // Gleiche Chunk-Zuordnung wie PlotManager#originChunkOf, hier rein client-seitig auf
        // Terrain-Bildkoordinaten statt Weltkoordinaten angewandt (siehe #plotGridOrigin).
        int plotChunkX = coord.dx() * plotSizeChunks - half;
        int plotChunkZ = coord.dz() * plotSizeChunks - half;
        int samples = terrain.samplesPerChunk();
        int contextStartChunkX = plotChunkX - (PREVIEW_CONTEXT_CHUNKS_X - plotSizeChunks) / 2;
        int contextStartChunkZ = plotChunkZ - (PREVIEW_CONTEXT_CHUNKS_Z - plotSizeChunks) / 2;
        int srcX = (contextStartChunkX - terrain.originChunkDx()) * samples;
        int srcZ = (contextStartChunkZ - terrain.originChunkDz()) * samples;
        int cropWidth = PREVIEW_CONTEXT_CHUNKS_X * samples;
        int cropHeight = PREVIEW_CONTEXT_CHUNKS_Z * samples;

        byte[] cropped = new byte[cropWidth * cropHeight * 3];
        for (int z = 0; z < cropHeight; z++) {
            int sourceZ = srcZ + z;
            if (sourceZ < 0 || sourceZ >= terrain.pixelHeight()) {
                continue;
            }
            for (int x = 0; x < cropWidth; x++) {
                int sourceX = srcX + x;
                if (sourceX < 0 || sourceX >= terrain.pixelWidth()) {
                    continue;
                }
                int srcIndex = (sourceZ * terrain.pixelWidth() + sourceX) * 3;
                int dstIndex = (z * cropWidth + x) * 3;
                cropped[dstIndex] = terrain.rgb()[srcIndex];
                cropped[dstIndex + 1] = terrain.rgb()[srcIndex + 1];
                cropped[dstIndex + 2] = terrain.rgb()[srcIndex + 2];
            }
        }

        NativeImage image = buildNativeImage(cropped, cropWidth, cropHeight);
        Minecraft.getInstance().getTextureManager().register(PREVIEW_TEXTURE, new DynamicTexture(image));

        // Die Buchvorlage enthält nur ein dekoratives Beispielbild. Die Fläche wird vor dem echten
        // Luftbild neutralisiert, damit außerhalb des quadratischen 48×48-Ausschnitts keine
        // fremde Landschaft sichtbar bleibt. Danach wird ausschließlich mit proportionaler
        // Skalierung gezeichnet; das Vorschaugelände wird nie in den breiten Rahmen gezerrt.
        addSolidRect(preview, 0, 0, preview.getWidth(), preview.getHeight(), PREVIEW_MATTE_COLOR);
        float sourceAspect = cropWidth / (float) cropHeight;
        int renderWidth = preview.getWidth();
        int renderHeight = Math.round(renderWidth / sourceAspect);
        if (renderHeight > preview.getHeight()) {
            renderHeight = preview.getHeight();
            renderWidth = Math.round(renderHeight * sourceAspect);
        }
        int offsetX = (preview.getWidth() - renderWidth) / 2;
        int offsetY = (preview.getHeight() - renderHeight) / 2;
        Image previewImage = new Image();
        previewImage.setPosition(offsetX, offsetY);
        previewImage.setSize(renderWidth, renderHeight);
        previewImage.setImage(PREVIEW_TEXTURE, false);
        addChildToView(preview, previewImage);

        float scale = renderWidth / (float) cropWidth;
        int selectedX = offsetX + Math.round((plotChunkX - contextStartChunkX) * samples * scale);
        int selectedY = offsetY + Math.round((plotChunkZ - contextStartChunkZ) * samples * scale);
        int selectedWidth = Math.round(plotSizeChunks * samples * scale);
        int selectedHeight = Math.round(plotSizeChunks * samples * scale);
        addRectBorder(preview, selectedX, selectedY, selectedWidth, selectedHeight,
                BORDER_THICKNESS_SELECTED, BORDER_SELECTED);
    }

    /**
     * Bis zu drei Stichpunkte für die im Payload gesetzten Merkmale (siehe {@link PlotFeatures});
     * ungenutzte Zeilen bleiben leer statt sichtbar zu sein. Die Entfernung zum Stadtzentrum ist
     * NICHT mehr dabei — sie hat in der neuen Buchvorlage eine eigene "Distance:"-Zeile bekommen
     * (siehe {@link #renderDetailPanel}), eine Wiederholung hier wäre redundant.
     */
    private void renderFeatureLines(List<Text> featureLines, PlotFeatures features) {
        List<Component> active = new ArrayList<>();
        if (features.roadAccess()) {
            active.add(regular("urbanexpansion.ui.plots.detail.feature.roadAccess"));
        }
        if (features.waterNearby()) {
            active.add(regular("urbanexpansion.ui.plots.detail.feature.waterNearby"));
        }
        if (features.forested()) {
            active.add(regular("urbanexpansion.ui.plots.detail.feature.forested"));
        }
        if (active.isEmpty()) {
            active.add(regular("urbanexpansion.ui.plots.detail.feature.none"));
        }

        for (int i = 0; i < featureLines.size(); i++) {
            featureLines.get(i).setText(i < active.size()
                    ? Component.literal("• ").append(active.get(i))
                    : Component.empty());
        }
    }

    /** Vanilla-üblicher Übersetzungsschlüssel für Biome ({@code biome.<namespace>.<path>}). */
    private static Component biomeName(String biomeId) {
        ResourceLocation location = ResourceLocation.parse(biomeId);
        return regular(Util.makeDescriptionId("biome", location));
    }

    /**
     * Mehrzeiliger Tooltip über {@code priceText}: schlüsselt den angezeigten Preis nach
     * Land-Value-Faktor auf (Nutzer-Vorgabe: "Entscheidungen statt Fleißarbeit" — eine Kaufentscheidung
     * braucht sichtbare Gründe, nicht nur eine nackte Zahl). Zeigt bewusst nur die rohen Punkte, keine
     * eigene Münzbetrags-Umrechnung je Faktor — die serverseitig bereits über ALLE Chunks des Plots
     * aufsummierten Punkte ({@link PlotFeatures#breakdown()}, siehe dortige Klassendoku) passen exakt
     * zum angezeigten Gesamtpreis, eine client-seitige Nachrechnung mit einem lokal gelesenen
     * {@code COMMON}-Config-Wert könnte dagegen im Mehrspielerbetrieb vom echten Server-Wert abweichen.
     * Trägt zusätzlich die Stadtkasse (Nutzer-Vorgabe: Guthaben neben dem Preis sichtbar machen) —
     * die neue Buchvorlage hat dafür keine eigene Zeile mehr vorgesehen (siehe plots.xml), der
     * Tooltip ist der nächstbeste Platz ohne das enge Preisfeld zu sprengen. Muss NACH
     * {@code priceText}s {@code addChild} gebaut werden (hier immer erfüllt: {@code priceText} ist
     * ein in plots.xml deklariertes, damit bereits beim Fensteraufbau ans Fenster gehängtes Element).
     */
    private void attachPriceBreakdownTooltip(Text priceText, LandValueBreakdown breakdown, long treasuryBalance) {
        PaneBuilders.tooltipBuilder()
                .append(bold("urbanexpansion.ui.plots.detail.priceBreakdown.header", breakdown.total()))
                .appendNL(regular("urbanexpansion.ui.plots.detail.priceBreakdown.water", breakdown.waterPoints()))
                .appendNL(regular("urbanexpansion.ui.plots.detail.priceBreakdown.forest", breakdown.forestPoints()))
                .appendNL(regular("urbanexpansion.ui.plots.detail.priceBreakdown.height", breakdown.heightPoints()))
                .appendNL(regular("urbanexpansion.ui.plots.detail.priceBreakdown.distance", breakdown.distancePoints()))
                .appendNL(regular("urbanexpansion.ui.plots.detail.priceBreakdown.road", breakdown.roadPoints()))
                .appendNL(regular("urbanexpansion.ui.dashboard.budget.treasury", treasuryBalance))
                .hoverPane(priceText)
                .build();
    }

    /**
     * Klick-Bereich über einer bereits gezeichneten Farbfläche (siehe {@link #addSolidRect}) —
     * {@link ButtonImage} mit einer echten transparenten Textur ({@link #TRANSPARENT}) für alle
     * vier Sprite-Zustände, statt gar keine Textur zu setzen (dann zeichnet {@code ButtonImage}
     * IMMER den grauen Standard-Button-Rahmen, siehe {@code setVanillaButton}) oder eines rohen
     * {@link Pane} mit nur überschriebenem {@link Pane#handleClick} (dessen Klick-Weiterleitung
     * durch das UI-Framework sich ohne laufenden Client nicht sicher verifizieren ließ — bewusst
     * der nachweislich funktionierende {@link ButtonImage}-Mechanismus, wie ihn auch die
     * Navigationsleiste nutzt). Für Navigations-/Detail-Buttons ohne Hover-Hervorhebung — für
     * Kartenkacheln siehe {@link #addPlotTileButton}.
     */
    private void addInvisibleButton(View parent, int x, int y, int width, int height, Runnable onClick, MutableComponent tooltip) {
        ButtonImage button = new ButtonImage();
        button.setPosition(x, y);
        button.setSize(width, height);
        button.setTextures(new WidgetSprites(TRANSPARENT, TRANSPARENT, TRANSPARENT, TRANSPARENT));
        button.setHandler(ignored -> onClick.run());
        addChildToView(parent, button);
        // Tooltip muss NACH addChild gebaut werden, siehe CustomTownHallTabs.
        PaneBuilders.singleLineTooltip(tooltip, button);
    }

    /**
     * Wie {@link #addInvisibleButton}, aber mit hellem Überzug beim Hovern (Vorgabe 5: "wenn der
     * Spieler mit der Maus über ein Grundstück fährt → hervorheben") — {@link #HOVER_HIGHLIGHT} sitzt
     * NUR im "enabledFocused"-Sprite-Slot, {@link ButtonImage} wählt ihn automatisch beim Hovern
     * (eingebauter Mechanismus, kein eigener Draw-/Mausverfolgungscode nötig).
     */
    private void addPlotTileButton(View parent, int x, int y, int width, int height, Runnable onClick, MutableComponent tooltip) {
        ButtonImage button = new ButtonImage();
        button.setPosition(x, y);
        button.setSize(width, height);
        button.setTextures(new WidgetSprites(TRANSPARENT, TRANSPARENT, HOVER_HIGHLIGHT, TRANSPARENT));
        button.setHandler(ignored -> onClick.run());
        addChildToView(parent, button);
        PaneBuilders.singleLineTooltip(tooltip, button);
    }

    /** Kleines, zentriertes Icon über einer Kartenkachel (Häkchen/Schloss, siehe Nutzer-Mockup) —
     * rein dekorativ, kein Klick-Handling. Wird bei zu kleinen Kacheln übersprungen, siehe
     * {@link #MIN_TILE_SIZE_FOR_ICON}. Quadratisch (an der kleineren Kachelseite orientiert), auch
     * wenn die Kachel selbst durch das Rechteck-Layout nicht quadratisch ist — ein gestrecktes
     * Häkchen/Schloss-Icon sähe verzerrt aus. */
    private void addIconOverlay(View parent, int tileX, int tileY, int tileWidth, int tileHeight, ResourceLocation icon) {
        int minSide = Math.min(tileWidth, tileHeight);
        if (minSide < MIN_TILE_SIZE_FOR_ICON) {
            return;
        }
        int iconSize = Math.max(8, (int) (minSide * 0.5));
        int offsetX = (tileWidth - iconSize) / 2;
        int offsetY = (tileHeight - iconSize) / 2;
        Image iconImage = new Image();
        iconImage.setPosition(tileX + offsetX, tileY + offsetY);
        iconImage.setSize(iconSize, iconSize);
        iconImage.setImage(icon, false);
        addChildToView(parent, iconImage);
    }

    private void addSolidRect(View parent, int x, int y, int width, int height, int[] rgba) {
        addSolidRect(parent, x, y, width, height, rgba[0], rgba[1], rgba[2], rgba[3]);
    }

    private void addSolidRect(View parent, int x, int y, int width, int height, int red, int green, int blue, int alpha) {
        Gradient rect = new Gradient();
        rect.setPosition(x, y);
        rect.setSize(width, height);
        rect.setGradientStart(red, green, blue, alpha);
        rect.setGradientEnd(red, green, blue, alpha);
        addChildToView(parent, rect);
    }

    /** Vier schmale {@link #addSolidRect}-Streifen als Rahmen um eine Kachel (Vorgabe 6: "grüner
     * Rand"/"gut sichtbarer Rand"/"deutlich sichtbarer Rahmen") — bewusst keine eigene Border-Pane-
     * Klasse, nutzt dieselbe bereits vorhandene {@link Gradient}-Zeichenroutine wie die Füllfläche. */
    private void addRectBorder(View parent, int x, int y, int width, int height, int thickness, int[] color) {
        addSolidRect(parent, x, y, width, thickness, color);
        addSolidRect(parent, x, y + height - thickness, width, thickness, color);
        addSolidRect(parent, x, y, thickness, height, color);
        addSolidRect(parent, x + width - thickness, y, thickness, height, color);
    }

    /**
     * {@link ZoomDragView#addChild} (via {@code postAddChild}) rechnet bei JEDEM einzelnen Kind die
     * Content-Größe über ALLE bisherigen Kinder neu aus — bei tausenden Terrain-/Plot-Kacheln wäre
     * das O(n²) beim Fensteraufbau. {@link ZoomDragView#addChildPlain} überspringt das; der
     * Konstruktor ruft {@link ZoomDragView#computeContentSize()} stattdessen einmalig am Ende auf.
     * Für alle anderen (nicht scroll-/zoombaren) {@link View}s bleibt es beim normalen
     * {@code addChild} — betrifft nur Aufrufe mit {@code mapArea} als {@code parent}.
     */
    private static void addChildToView(View parent, Pane child) {
        if (parent instanceof ZoomDragView zoomDragView) {
            zoomDragView.addChildPlain(child);
        } else {
            parent.addChild(child);
        }
    }
}
