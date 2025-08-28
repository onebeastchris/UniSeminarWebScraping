package dev.onechris.bahnscraping.data;

import lombok.Builder;
import lombok.experimental.Accessors;

import java.util.Date;
import java.util.Set;

@Accessors(fluent = true)
@Builder
@lombok.Data
public class Data {
    // The time when this data was scraped, just storing as this would be interesting
    private Date scrapeDate;
    // The time of departure
    private Date departure;
    // The time of arrival
    private Date arrival;
    // The traintypes used; if multiple, not a direct connection
    // could scrape how long / how many stations we will take on a train, but, that wont change much
    // given that we are comparing the same routes/trains across different days
    // safe to say we're not doing vienna to salzburg via paris or berlin
    Set<String> trains;
    // price in €
    private double price;
    // other data???

    private record Train(String type, int number) {

        @Override
        public String toString() {
            return type + " " + number;
        }
    }
}