package com.cleancore.app.shizuku;

/** Runs with the rights of a computer that is connected by cable. It does only these few things. */
interface IHelper {
    boolean clearCache(String app) = 1;

    /** The folders of apps that Android hides from other apps: "way\nfiles\nsize\nchanged" for each. */
    List<String> hiddenFolders(String root) = 2;

    /** Empty when it is gone, or not all of it can be seen. */
    String look(String folder) = 3;

    /** Null when it worked, or why not. */
    String move(String from, String to) = 4;

    void destroy() = 16777114;
}
