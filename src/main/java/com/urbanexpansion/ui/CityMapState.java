package com.urbanexpansion.ui;

/** Client-only presentation state, independent of ownership and purchase data. */
final class CityMapState {
    enum MapMode { TWO_D, THREE_D }
    enum DisplayMode { BOOK, FULLSCREEN }
    MapMode mode = MapMode.TWO_D;
    DisplayMode display = DisplayMode.BOOK;
    final CityMapCamera camera = new CityMapCamera();
    boolean initialized;
}
