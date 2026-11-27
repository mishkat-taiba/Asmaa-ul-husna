package com.hameduddin.asmaulhusna;

/** Widget showing 5 names at a time. */
public class Widget5Provider extends NamesWidgetProvider {
    @Override int size() { return 5; }
    @Override int layoutId() { return R.layout.widget_5; }
}
