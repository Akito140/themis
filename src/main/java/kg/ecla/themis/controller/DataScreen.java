package kg.ecla.themis.controller;

import kg.ecla.themis.Session;

/** A section inside the main screen. MainController calls open() every time the section is shown. */
public interface DataScreen {
    void open(Session session);
}
