package com.library;

import com.library.api.WebServer;
import com.library.db.Database;

public class Main {
    public static void main(String[] args) throws Exception {
        Database.initialize();
        WebServer.start(8080);
    }
}
