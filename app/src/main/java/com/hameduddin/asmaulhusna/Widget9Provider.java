package com.hameduddin.asmaulhusna;

/** Widget showing 9 names at a time. */
public class Widget9Provider extends NamesWidgetProvider {
    @Override int size() { return 9; }
    @Override int layoutId() { return R.layout.widget_9; }
}
