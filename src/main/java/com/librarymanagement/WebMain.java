package com.librarymanagement;

import com.librarymanagement.web.LibraryWebServer;

/** Run this to start the website. The existing Main.java terminal menu is unchanged. */
public class WebMain {
    public static void main(String[] args) throws Exception {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        LibraryWebServer.start(port);
    }
}
