import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) throws Exception {
        System.out.println("DEBUG: args.length = " + args.length);
        if (args.length < 1) {
            System.out.println("Usage: java Main <url> [port]");
            return;
        }
        String url = args[0];
        int port = -1;
        if (args.length > 1) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.out.println("Port non valida, uso quella di default dell'URL");
            }
        }
        System.out.println("DEBUG: url = " + url);
        if (port > 0) {
            System.out.println("DEBUG: port = " + port);
        }
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_2)
                .build();
        processUrl(client, url, port);
    }

    private static void processUrl(HttpClient client, String url, int port) throws Exception {
        URI uri = URI.create(url);
        if (port > 0) {
            uri = new URI(uri.getScheme(), uri.getUserInfo(), uri.getHost(), port, uri.getPath(), uri.getQuery(), uri.getFragment());
        }
        HttpRequest request = HttpRequest.newBuilder().uri(uri).GET().build();
        // Mostra header richiesta
        printRequestHeaders(request);
        // Riga di separazione tra header richiesta e risposta
        System.out.println();
        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        // Mostra header risposta
        printResponseHeaders(response);
        System.out.println(); // Linea vuota tra header e payload
        String contentType = response.headers().firstValue("content-type").orElse("");
        String separator = "****************************************";
        if (contentType.contains("text")) {
            String body = new String(response.body());
            System.out.println(body);
            System.out.println(separator);
            System.out.println(separator);
            System.out.println();

            if (contentType.contains("html")) {
                scanAndProcessLinks(client, uri.toString(), body);
            }
        } else {
            System.out.println("payload");
            System.out.println(separator);
            System.out.println(separator);
            System.out.println();
        }
    }

    private static void scanAndProcessLinks(HttpClient client, String baseUrl, String html) throws Exception {
        Document doc = Jsoup.parse(html, baseUrl);
        Elements links = doc.select("img[src], script[src], link[href][rel=stylesheet]");
        for (Element el : links) {
            String absUrl = el.hasAttr("src") ? el.absUrl("src") : el.absUrl("href");
            if (!absUrl.isEmpty()) {
                processUrl(client, absUrl, -1); // Passa -1 per usare la porta di default
            }
        }
    }

    private static void printRequestHeaders(HttpRequest request) {
        // Determina la versione HTTP richiesta dal client
        String version = "1.1"; // default
        // Se il client è stato creato con HTTP_2, mostra HTTP/2
        // (Non c'è modo diretto di sapere la versione usata nella richiesta, ma sappiamo cosa abbiamo chiesto)
        version = "2";
        System.out.println(request.method() + " " + request.uri().getPath() + " HTTP/" + version);
        request.headers().map().forEach((k, v) -> v.forEach(val -> System.out.println(k + ": " + val)));
    }

    private static void printResponseHeaders(HttpResponse<?> response) {
        String version;
        switch (response.version()) {
            case HTTP_1_1:
                version = "1.1";
                break;
            case HTTP_2:
                version = "2";
                break;
            default:
                version = response.version().toString();
        }
        System.out.println("HTTP/" + version + " " + response.statusCode());
        response.headers().map().forEach((k, v) -> v.forEach(val -> System.out.println(k + ": " + val)));
    }
}