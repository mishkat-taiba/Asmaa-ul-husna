package com.hameduddin.asmaulhusna;

/** Widget showing 3 names at a time. */
public class Widget3Provider extends NamesWidgetProvider {
    @Override int size() { return 3; }
    @Override int layoutId() { return R.layout.widget_3; }
}
