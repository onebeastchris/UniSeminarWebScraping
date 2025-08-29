package dev.onechris.bahnscraping.data;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class JsoupParser {

    public static CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
            .setHeader(Entry.class)
            .setSkipHeaderRecord(true)
            .get();

    public enum Entry {
        DATE, // Date of connection
        DEP, // departure time
        ARR, // arrival time
        DUR, // trip duration
        FROM, // set-off
        FROM_STATION, // set-off station
        TO, // city headed towards
        PRICE, // price
        TRAINS // Trains used
    }

    public record Data(
        String date,
        String departure,
        String arrival,
        String duration,
        String from,
        String fromPlatform,
        String to,
        String price,
        String trains
    ) {}

    public static void main(String... args) throws IOException {
        handle(Paths.get("Wien Hbf (U) › Innsbruck.htm").toFile());
    }

    public static void handle(LocalDate date, String html) throws IOException {
        handle(date.toString(), Jsoup.parse(html));
    }

    public static void handle(File file) throws IOException {
        handle("", Jsoup.parse(file));
    }

    public static void handle(String date, Document doc) throws IOException {
        // All the interesting data is stored within the "connection container" div
        var container = doc.select("div.connection-container");
        Element holder = container.getFirst();

        // Each element is inside a custom class
        Elements connections = holder.select("timetable-connection-v2");

        List<Data> data = new ArrayList<>();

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

            // TODO from x2, trains
            data.add(new Data(date, dep, arr, dur, from, from, to, price, "TRAIN"));
        }

        saveToCSV(date, data);
    }

    public static void saveToCSV(String date, List<Data> list) throws IOException {
        File file = Paths.get(".").resolve("scraped_data_%s.csv".formatted(date)).toFile();
        FileWriter out = new FileWriter(file);

        try (final CSVPrinter printer = new CSVPrinter(out, FORMAT)) {
            for (Data data : list) {
                printer.printRecord(data);
            }
        }

        System.out.println("Done");
    }

    private static String text(Element root, String css) {
        Element el = root.selectFirst(css);
        return el != null ? el.text().trim() : "NIL";
    }
}
