package dev.universalcraft.core;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A dropped connection during the first start must not cost the player a mod. */
class GameDownloadTest {
    private final AtomicInteger asked = new AtomicInteger();
    private HttpServer server;
    private int failures;
    private int status;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", x -> {
            boolean fail = asked.incrementAndGet() <= failures;
            byte[] body = {1, 2, 3};
            x.sendResponseHeaders(fail ? status : 200, body.length);
            x.getResponseBody().write(body);
            x.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private byte[] get() throws IOException {
        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/client.jar";
        HttpClient http = HttpClient.newHttpClient();
        return Game.retry(url, 1, () -> http.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofByteArray()));
    }

    @Test
    void serverErrorsAreTriedAgain() throws IOException {
        failures = Game.TRIES - 1;
        status = 503;
        assertArrayEquals(new byte[] {1, 2, 3}, get());
        assertEquals(Game.TRIES, asked.get());
    }

    @Test
    void givesUpInTheEnd() {
        failures = 100;
        status = 503;
        assertThrows(IOException.class, this::get);
        assertEquals(Game.TRIES, asked.get());
    }

    @Test
    void aMissingFileIsNotTriedAgain() {
        failures = 100;
        status = 404;
        assertTrue(assertThrows(IOException.class, this::get).getMessage().startsWith("HTTP 404"));
        assertEquals(1, asked.get());
    }

    @Test
    void droppedConnectionsAreTriedAgain() throws IOException {
        AtomicInteger sent = new AtomicInteger();
        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/client.jar";
        HttpClient http = HttpClient.newHttpClient();
        byte[] got = Game.retry(url, 1, () -> {
            if (sent.incrementAndGet() < 3) throw new IOException("Connection reset");
            return http.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofByteArray());
        });
        assertArrayEquals(new byte[] {1, 2, 3}, got);
        assertEquals(3, sent.get());
    }
}
