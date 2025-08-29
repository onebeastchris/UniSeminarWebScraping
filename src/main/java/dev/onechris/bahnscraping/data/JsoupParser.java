package dev.onechris.bahnscraping.data;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class JsoupParser {
    public static void main(String... args) throws IOException {
        handle(Paths.get("Wien Hbf (U) › Innsbruck.htm").toFile());
    }

    public static void handle(String html) throws IOException {
        handle(Jsoup.parse(html));
    }

    public static void handle(File file) throws IOException {
        handle(Jsoup.parse(file));
    }

    public static void handle(Document doc) throws IOException {
        // All the interesting data is stored within the "connection container" div
        var container = doc.select("div.connection-container");
        Element holder = container.getFirst();

        // Each element is inside a custom class
        Elements connections = holder.select("timetable-connection-v2");

        // The first one WILL be empty - it is a button, afterall
        for (Element connection : connections) {
            String dep = text(connection, ".times .departure");
            String arr = text(connection, ".times .arrival");
            String dur = text(connection, ".times .duration");
            String from = text(connection, ".from-to .from-station"); // TODO split
            String to = text(connection, ".from-to .to-station");
            String price = text(connection, ".buttons .price");

            // Get trains - these are in a so called shared-connection-sections-v2 section
            // There's only ONE such element!
            Element sharedElement = connection.select("shared-connection-sections-v2").getFirst();

            // TODO why is this that complicated...

            // TODO document fun case of handling today data, which would never occur
            System.out.printf("%s -> %s (%s) %s -> %s, price %s €, train %s! \n", dep, arr, dur, from, to, price, "unk");

            // TODO save data to .csv here
        }
    }

    private static String text(Element root, String css) {
        Element el = root.selectFirst(css);
        return el != null ? el.text().trim() : "NIL";
    }
}
