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
import org.jsoup.select.Elements;

public class JsoupParser {

    public record Data(
        String date,
        String departure,
        String arrival,
        String duration,
        String from,
        String fromPlatform,
        String to,
        String price,
        String trains,
        String numberChanges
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

    public static void handle(LocalDate date, String html) throws IOException {
        // Let's save an html version of it - just for ensuring that we don't need to re-scrape
        // if data is corrupted / somehow wrongly parsed / unclear
        Path path = DATA_PATH.resolve("raw_page_%s.html".formatted(date));
        try (FileWriter writer = new FileWriter(path.toFile())) {
            writer.write(html);
        }
        handle(date.toString(), Jsoup.parse(html));
    }

    public static void handle(String date, Document document) throws IOException {
        // All the interesting data is stored within the "connection container" div
        Elements containers = document.select("div.connection-container");
        Element holder = containers.getFirst();

        List<Data> data = new ArrayList<>();
        boolean reachedNextDay = false;

        // Loop through all children instead of all elements
        // (we only want the first level; and we must preserve order to discard data from next day)
        for (Element element : holder.children()) {
            if (reachedNextDay) {
                System.out.println("Reached next day! Ignoring " + element.text());
                continue;
            }

            if (element.className().contains("btn-container")) {
                System.out.println("skipping button container " + element.className());
                continue;
            }

            if (element.className().contains("next-day")) {
                reachedNextDay = true;
                continue;
            }

            String dep = text(element, ".times .departure");
            String arr = text(element, ".times .arrival");
            String dur = text(element, ".times .duration");
            String from = text(element, ".from-to .from-station");
            String to = text(element, ".from-to .to-station");
            String price = text(element, ".buttons .price");

            // Drop the date when arrival time contains them - 24hr time zone is fine, don't need to include the date
            String[] arrArray = arr.split(" ");
            // Drop "30 Aug" if there are 3 elements (e.g. 30 Aug 2:22), or just return the first
            arr = arrArray.length == 3 ? arrArray[2] : arrArray[0];

            // Parsing the duration time from the sentence
            Matcher m = PATTERN.matcher(dur);
            if (m.find()) {
                String hours = m.group(1) != null ? m.group(1) : "0";
                String minutes = m.group(2) != null ? m.group(2) : "0";
                dur = hours + ":" + String.format("%02d", Integer.parseInt(minutes));
            }

            // Splitting the "from" string into departure station and platform
            String platform = "";
            String[] split = from.split(", ");
            from = split[0];
            if (split.length > 1) {
                platform = split[1];
            }

            // Get trains - these are in a so called shared-connection-sections-v2 section
            // There's only ONE such element! It'll contain all the data about trains.
            Elements trains = element.select("shared-connection-sections-v2 span");
            List<String> spansList = new ArrayList<>();
            for (Element train : trains) {
                spansList.add(train.text());
            }

            String combined = String.join(",", spansList);
            String numberChanges = String.valueOf(spansList.size() - 1);

            data.add(new Data(date, dep, arr, dur, from, platform, to, price, combined, numberChanges));
        }

        saveToCSV(date, data);
    }

    public static void saveToCSV(String date, List<Data> list) throws IOException {
        File file = DATA_PATH.resolve("scraped_data_%s.csv".formatted(date)).toFile();
        System.out.println("saving data to csv! Writing " + file.getAbsolutePath());
        FileWriter out = new FileWriter(file);

        try (final CSVPrinter printer = new CSVPrinter(out, CSVFormat.DEFAULT)) {
            for (Data data : list) {
                printer.printRecord(data.date, data.departure, data.arrival, data.duration, data.from, data.fromPlatform, data.to, data.price, data.trains, data.numberChanges);
            }
        }

        System.out.println("Done printing data for date: " + date);
    }

    private static String text(Element root, String css) {
        Element el = root.selectFirst(css);
        return el != null ? el.text().trim() : "";
    }
}
