package dev.onechris.bahnscraping;

import dev.onechris.bahnscraping.data.JsoupParser;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import org.openqa.selenium.*;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class Main {
    public static String FROM = "Wien Hbf";
    public static String TO = "Innsbruck";

    public static LocalDate START = LocalDate.of(2025, 9, 1);
    public static LocalDate END = LocalDate.of(2025, 10, 31);

    public static void main(String[] args) throws InterruptedException {
        // Just a dumb check that we're not trying to scrape a date that happens to be in the past / today
        // (let's avoid incomplete / unavailable data)
        if (!LocalDate.now().isBefore(START)) {
            throw new IllegalStateException("Start date must be tomorrow at earliest!");
        }

        // Similarly, let's avoid end being before start
        // start and end can be the same, then we'll only scrape on date
        if (END.isBefore(START)) {
            throw new IllegalStateException("End date must be before start date!");
        }

        // Creating our webdriver
        WebDriver driver = new FirefoxDriver();
        driver.get("https://shop.oebbtickets.at/en/ticket");

        driver.manage().window().fullscreen();

        // The website is not immediately available, we need to wait!
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        WebElement from = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("travelStationFromInput")));
        from.sendKeys(FROM);

        // Wait until the suggestions pop up before sending enter - necessary to ensure correct input
        WebElement suggestions = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("mat-autocomplete-0")));
        wait.until(ExpectedConditions.textToBePresentInElement(suggestions, FROM));
        from.sendKeys(Keys.ENTER);

        // We must wait until the first suggestion is actually us...
        // For some reason, the first suggestion will be the "from". LOL.
        WebElement to = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("travelStationToInput")));
        to.sendKeys(TO);

        // wait until the first suggestion is visible, and until that text is our station
        By firstSuggestionLocator = By.cssSelector("mat-option:first-child span");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(firstSuggestionLocator, TO));

        // now re-find and click it
        driver.findElement(firstSuggestionLocator).click();

        // Date and time will be selected later; so we technically always do one "useless search". oops

        // Press submit!
        WebElement submit = driver.findElement(By.cssSelector(".travel-action-search-button"));
        submit.click();

        // Now: new page!
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        wait.until(ExpectedConditions.urlContains("timetable"));
        wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[data-unique-id='dateComponentInputDay']"))
        );

        // random delay
        Thread.sleep(2000);

        for (LocalDate date = START; !date.isAfter(END); date = date.plusDays(1)) {
            System.out.println("scraping data on date: " + date);
            WebElement dayField = driver.findElement(By.cssSelector("input[data-unique-id='dateComponentInputDay']"));
            dayField.sendKeys(date.getDayOfMonth() + "");

            WebElement monthField = driver.findElement(By.cssSelector("input[data-unique-id='dateComponentInputMonth']"));
            monthField.sendKeys(date.getMonthValue() + "");

            WebElement hourField = driver.findElement(By.cssSelector("input[data-unique-id='timeComponentInputHour']"));
            hourField.sendKeys(Keys.NUMPAD0, Keys.NUMPAD0);

            WebElement minuteField = driver.findElement(By.cssSelector("input[data-unique-id='timeComponentInputMinute']"));
            minuteField.sendKeys(Keys.NUMPAD0, Keys.NUMPAD0);

            Thread.sleep(500);

            minuteField.sendKeys(Keys.ENTER);

            // Now: Wait until data is loaded, start saving
            wait = new WebDriverWait(driver, Duration.ofSeconds(5));
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("timetable-connection-v2.mat-elevation-ts-content-m:nth-child(2)")));

            // delay here to avoid website freaking out
            Thread.sleep(4000);
            clickNextTillNextDay(date, driver);
            Thread.sleep(1500);
            driver.switchTo().activeElement().sendKeys(Keys.HOME);
            // artificial 10s delay before we request a new page
            Thread.sleep(10000);
        }

        // we done here
        driver.quit();
    }

    public static void clickNextTillNextDay(LocalDate date, WebDriver driver) throws InterruptedException {
        while (condition(date, driver)) {
            Thread.sleep(5000);

            new Actions(driver)
                .sendKeys(Keys.END)
                .perform();

            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));
            By locator = By.cssSelector("button[data-unique-id='timetableContainerTravelLaterButton']");
            wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
            wait.until(ExpectedConditions.elementToBeClickable(locator));

            Thread.sleep(1000);

            driver.findElement(locator).click();
            System.out.println("clicking next day!");
            // TODO document <https://gist.github.com/onebeastchris/c6b89fca5136ed674c5d83c3bbdd6650>
        }
        System.out.println("reached end of condition. Stopping!");
    }

    public static boolean condition(LocalDate date, WebDriver driver) {
        try {
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(2));
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("h3.next-day")));

            // Wait to ensure pricing data loads in
            Thread.sleep(2000);

            // hello jsoup
            System.out.println("Found next day! Stopping scrolling, dumping data");
            JsoupParser.handle(date, driver.getPageSource());
            return false;
        } catch (TimeoutException ignored) {
            return true;
        } catch (IOException exception) {
            // indicates error while parsing
            throw new RuntimeException(exception);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }
}