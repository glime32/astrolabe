package astrolabe.pack;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Petit serveur HTTP qui ne sert que le pack, à l'adresse /pack-&lt;sha1&gt;.zip. */
public final class ServeurPack {

    private final HttpServer http;
    private final String chemin;

    public ServeurPack(Pack pack, int port) throws IOException {
        chemin = "/pack-" + pack.sha1Hex() + ".zip";
        http = HttpServer.create(new InetSocketAddress(port), 8);
        http.createContext("/", echange -> {
            try (echange) {
                if (!echange.getRequestURI().getPath().equals(chemin)) {
                    echange.sendResponseHeaders(404, -1);
                    return;
                }
                byte[] zip = pack.zip();
                echange.getResponseHeaders().set("Content-Type", "application/zip");
                echange.sendResponseHeaders(200, zip.length);
                try (OutputStream out = echange.getResponseBody()) {
                    out.write(zip);
                }
            }
        });
        taches = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "astrolabe-pack");
            t.setDaemon(true);
            return t;
        });
        http.setExecutor(taches);
        http.start();
    }

    private final ExecutorService taches;

    public String chemin() {
        return chemin;
    }

    public void arreter() {
        http.stop(0);
        taches.shutdownNow();
    }
}
