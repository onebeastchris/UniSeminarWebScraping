package dev.onechris.bahnscraping;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class Main {

    public static String FROM = "Wien Hbf";
    public static String TO = "Innsbruck";

    public static LocalDate START = LocalDate.of(2025, 8, 30);
    public static LocalDate END = LocalDate.of(2025, 9, 10);
    public static List<LocalDate> ADDITIONAL_DAYS = List.of();

    public static void main(String[] args) throws InterruptedException {

        // Just a dumb check that we're not trying to scrape a date that happens to be in the past / today
        // (let's avoid incomplete / unavailable data)
        if (!LocalDate.now().isBefore(START)) {
            throw new IllegalStateException("Start date must be tomorrow at earliest!");
        }

        for (LocalDate date : ADDITIONAL_DAYS) {
            if (!LocalDate.now().isBefore(date)) {
                throw new IllegalStateException("Date %s must be tomorrow at earliest!".formatted(date));
            }
        }

        // Similarly, let's avoid end being before start
        // start and end can be the same, then we'll only scrape on date
        if (END.isBefore(START)) {
            throw new IllegalStateException("End date must be before start date!");
        }

        // Creating our webdriver
        WebDriver driver = new FirefoxDriver();
        driver.get("https://shop.oebbtickets.at/en/ticket");

        // The website is not immediately available, we need to wait!
        WebDriverWait driverWait = new WebDriverWait(driver, Duration.ofSeconds(20));

        WebElement from = driverWait.until(ExpectedConditions.visibilityOfElementLocated(By.id("travelStationFromInput")));
        from.sendKeys(FROM);

        // Actually select the location from the suggestions; otherwise there is no guarantee our input is used
        // hackier than below, but, fine for the "from" field.
        WebElement suggestions = driverWait.until(ExpectedConditions.visibilityOfElementLocated(By.id("mat-autocomplete-0")));
        driverWait.until(ExpectedConditions.textToBePresentInElement(suggestions, FROM));
        from.sendKeys(Keys.ENTER);

        // We must wait until the first suggestion is actually us...
        // For some reason, the first suggestion will be the "from". LOL.
        WebElement to = driverWait.until(ExpectedConditions.visibilityOfElementLocated(By.id("travelStationToInput")));
        to.sendKeys(TO);

        // wait until the first suggestion is visible, and until that text is our station
        By firstSuggestionLocator = By.cssSelector("mat-option:first-child span");
        driverWait.until(ExpectedConditions.textToBePresentInElementLocated(firstSuggestionLocator, TO));

        // now re-find and click it (important: re-find, don’t reuse the old reference... otherwise StaleElementReferenceException)
        driver.findElement(firstSuggestionLocator).click();

        // Date and time will be selected later; so we technically always do one "useless search". oops

        // Press submit!
        WebElement submit = driver.findElement(By.cssSelector(".travel-action-search-button"));
        submit.click();

        // Now: new page!
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        wait.until(ExpectedConditions.urlContains("timetable"));

        for (LocalDate date = START; !date.isAfter(END); date = date.plusDays(1)) {
            System.out.println(date);
            WebElement dayField = driverWait.until(
                    ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[data-unique-id='dateComponentInputDay']"))
            );
            dayField.sendKeys(date.getDayOfMonth() + "");

            WebElement monthField = driver.findElement(By.cssSelector("input[data-unique-id='dateComponentInputMonth']"));
            monthField.sendKeys(date.getMonthValue() + "");

            // we'll stick to 2025, ty
//            WebElement yearField = driverWait.until(
//                    ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[data-unique-id='dateComponentInputYear']"))
//            );
//            yearField.sendKeys(date.getYear() + "");

            WebElement hourField = driver.findElement(By.cssSelector("input[data-unique-id='timeComponentInputHour']"));
            hourField.sendKeys(Keys.NUMPAD0, Keys.NUMPAD0);

            WebElement minuteField = driver.findElement(By.cssSelector("input[data-unique-id='timeComponentInputMinute']"));
            minuteField.sendKeys(Keys.NUMPAD0, Keys.NUMPAD0);

            minuteField.sendKeys(Keys.ENTER);

            // Now: Wait until data is loaded, start saving


            throw new RuntimeException("");
        }

        var a = "a";
        a.wait(200000);

        driver.quit();

        if (true) return;


        //startInShop(driver);

        // Select time and date

        // press search

        // Start scraping data

        // some sort of for loop??? idek, check tomorrow

        driver.quit();
    }

    /**
     *
     *
     * @param driver
     */
    public static void scrapeDate(WebDriver driver) {

    }
}