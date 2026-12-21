package dev.aika.smsn.api;

@SuppressWarnings("unused")
public enum LoaderType {
    NEOFORGE, FORGE, FABRIC, QUILT;

    public static LoaderType getCurrentLoader() {
        //? if fabric {
        return FABRIC;
        //?} elif forge {
        /*return FORGE;
        *///?} else {
        /*return NEOFORGE;
        *///?}
    }
}
