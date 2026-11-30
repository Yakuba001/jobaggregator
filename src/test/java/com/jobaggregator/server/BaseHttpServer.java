package com.jobaggregator.server;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;

public class BaseHttpServer {

    private static HttpServer server;
    private static final int DEFAULT_PORT = 0;

    public static synchronized HttpServer getServer() {
        try {
            if (server == null) {
                server = HttpServer.create(new InetSocketAddress(DEFAULT_PORT), 0);
                server.start();
                Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(0)));
            }
            return server;
        } catch (IOException e) {
            throw new RuntimeException("Cannot start http server", e);
        }
    }

    public static int getPort() {
        return server.getAddress().getPort();
    }
}
