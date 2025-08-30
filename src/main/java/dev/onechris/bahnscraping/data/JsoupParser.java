package dev.onechris.bahnscraping.data;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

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

    // regex to capture hours and minutes
    private static final Pattern PATTERN = Pattern.compile("Travel time\\s*(?:(\\d+) h)?\\s*(?:(\\d+) min)?");

    private static final Path DATA_PATH = Paths.get(".", "data");

    static {
        try {
            Files.createDirectories(DATA_PATH);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void main(String... args) throws IOException {
        //handle(Paths.get("Wien Hbf (U) › Innsbruck.htm").toFile());
        handle(Paths.get(".", "data", "raw_page_2025-08-31.html").toFile());
    }

    public static void handle(LocalDate date, String html) throws IOException {
        // Let's save an html version of it - just for ensuring that we don't need to re-scrape
        // if data is corrupted / somehow wrongly parsed / unclear
        Path path = DATA_PATH.resolve("raw_page_%s.html".formatted(date));
        try (FileWriter writer = new FileWriter(path.toFile())) {
            writer.write(html);
        }

        handle(date.toString(), Jsoup.parse(html));
    }

    public static void handle(File file) throws IOException {
        handle("", Jsoup.parse(file));
    }

    public static void handle(String date, Document doc) throws IOException {
        System.out.println("Dumping data for date " + date);

        // All the interesting data is stored within the "connection container" div
        var container = doc.select("div.connection-container");
        Element holder = container.getFirst();

        List<Data> data = new ArrayList<>();
        List<String> rawData = new ArrayList<>();
        boolean reachedNextDay = false;

        // Loop through all children instead of all elements
        // (we only want the first level; and we must preserve order to discard data from next day)
        for (Element connection : holder.children()) {
            rawData.add(connection.text());

            if (reachedNextDay) {
                System.out.println("Reached next day! Ignoring " + connection.text());
                continue;
            }

            if (connection.className().contains("btn-container")) {
                System.out.println("skipping button container " + connection.className());
                continue;
            }

            if (connection.className().contains("next-day")) {
                reachedNextDay = true;
                continue;
            }

            String dep = text(connection, ".times .departure");
            String arr = text(connection, ".times .arrival");

            // If train is late: there'll be two times, split by " "
            // We don't care about trains being late, just the price!
            System.out.println("RAW dep/arr: " + dep + " " + arr);
            dep = dep.split(" ")[0];

            // drop ALL data from trains on the next day

            // Drop the date - 24hr time zone is fine, don't need to include the date
            String[] arrArray = arr.split(" ");
            if (arrArray.length == 3) {
                arr = arrArray[2]; // Drop "30 Aug"
            } else {
                arr = arrArray[0]; // For late trains, there'll be two times; drop the late
            }

            String dur = text(connection, ".times .duration");
            System.out.println("RAW: dur" + dur);
            Matcher m = PATTERN.matcher(dur);

            if (m.find()) {
                String hours = m.group(1) != null ? m.group(1) : "0";
                String minutes = m.group(2) != null ? m.group(2) : "0";

                dur = hours + ":" + String.format("%02d", Integer.parseInt(minutes));
            } else {
                throw new IllegalStateException("Not sure how to handle times " + dur + " " + connection.className());
            }

            String from = text(connection, ".from-to .from-station");
            System.out.println("RAW: from " + from);
            String platform;

            String[] split = from.split(", ");
            from = split[0];
            if (split.length > 1) {
                platform = split[1];
            } else {
                platform = "";
            }

            String to = text(connection, ".from-to .to-station");
            String price = text(connection, ".buttons .price");

            // Get trains - these are in a so called shared-connection-sections-v2 section
            // There's only ONE such element!
            Element sharedElement = connection.select("shared-connection-sections-v2").getFirst();

            // TODO why is this that complicated...

            // TODO document fun case of handling today data, which would never occur
            System.out.printf("%s -> %s (%s) %s -> %s, price %s €, train %s! \n", dep, arr, dur, from, to, price, "unk");

            data.add(new Data(date, dep, arr, dur, from, platform, to, price, "TRAIN"));
        }

        System.out.println("SAVIN!!!");
        saveToCSV(date, data);
        saveRawToAvoidParsingErrors(date, rawData);
    }

    public static void saveToCSV(String date, List<Data> list) throws IOException {
        File file = DATA_PATH.resolve("scraped_data_%s.csv".formatted(date)).toFile();
        System.out.println("saving data to csv! Writing " + file.getAbsolutePath());
        FileWriter out = new FileWriter(file);

        try (final CSVPrinter printer = new CSVPrinter(out, FORMAT)) {
            for (Data data : list) {
                printer.printRecord(data.date, data.departure, data.arrival, data.duration, data.from, data.fromPlatform, data.to, data.price, data.trains);
            }
        }

        System.out.println("Done printing data for date: " + date);
    }

    public static void saveRawToAvoidParsingErrors(String data, List<String> rawData) throws IOException {
        Path path = DATA_PATH.resolve("raw_scraped_data_%s.csv".formatted(data));
        System.out.println("saving data to raw file! Writing " + path.toAbsolutePath());
        Files.write(path, rawData);
    }

    private static String text(Element root, String css) {
        Element el = root.selectFirst(css);
        return el != null ? el.text().trim() : "";
    }
}
