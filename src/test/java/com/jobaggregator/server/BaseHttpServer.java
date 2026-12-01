package com.jobaggregator.server;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class BaseHttpServer {

    private static HttpServer server;
    private static final int DEFAULT_PORT = 0;

    protected static synchronized HttpServer getServer() {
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

    protected static int getPort() {
        return server.getAddress().getPort();
    }

    protected String loadJson(String fileName) {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("responses/" + fileName)) {
            if (is == null) {
                throw new IllegalArgumentException("File not found: " + fileName);
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
