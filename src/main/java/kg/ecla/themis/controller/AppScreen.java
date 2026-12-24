package kg.ecla.themis.controller;

import kg.ecla.themis.App;

/** A full-window screen: create account, login or main. App calls open() right after loading it. */
public interface AppScreen {
    void open(App app);
}
