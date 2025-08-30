package dev.onechris.bahnscraping;

import dev.onechris.bahnscraping.data.JsoupParser;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.openqa.selenium.*;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class Main {
    public static String FROM = "Wien Hbf";
    public static String TO = "Innsbruck";

    public static LocalDate START = LocalDate.of(2025, 8, 31);
    public static LocalDate END = LocalDate.of(2025, 9, 2);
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

        driver.manage().window().fullscreen();

        // The website is not immediately available, we need to wait!
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));

        WebElement from = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("travelStationFromInput")));
        from.sendKeys(FROM);

        // Actually select the location from the suggestions; otherwise there is no guarantee our input is used
        // hackier than below, but, fine for the "from" field.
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

        // now re-find and click it (important: re-find, don’t reuse the old reference... otherwise StaleElementReferenceException)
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

        //LocalDate date = LocalDate.now().plusDays(1);

        for (LocalDate date = START; !date.isAfter(END); date = date.plusDays(1)) {
            System.out.println("scraping data on date: " + date);
            WebElement dayField = driver.findElement(By.cssSelector("input[data-unique-id='dateComponentInputDay']"));
            dayField.sendKeys(date.getDayOfMonth() + "");

            WebElement monthField = driver.findElement(By.cssSelector("input[data-unique-id='dateComponentInputMonth']"));
            monthField.sendKeys(date.getMonthValue() + "");

            // we'll stick to 2025, ty
//            WebElement yearField = driver.findElement(By.cssSelector("input[data-unique-id='dateComponentInputYear']"));
//            yearField.sendKeys(date.getYear() + "");

            WebElement hourField = driver.findElement(By.cssSelector("input[data-unique-id='timeComponentInputHour']"));
            hourField.sendKeys(24 + "");

            WebElement minuteField = driver.findElement(By.cssSelector("input[data-unique-id='timeComponentInputMinute']"));
            minuteField.sendKeys(0 + "");

            minuteField.sendKeys(Keys.ENTER);

            // Now: Wait until data is loaded, start saving
            wait = new WebDriverWait(driver, Duration.ofSeconds(5));
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("timetable-connection-v2.mat-elevation-ts-content-m:nth-child(2)")));

            // delay here to avoid website freaking out
            Thread.sleep(ThreadLocalRandom.current().nextInt(1, 4) * 1000L);

            clickNextTillNextDay(date, driver);

            Thread.sleep(1000);

            driver.switchTo().activeElement().sendKeys(Keys.HOME);

            // artificial delay before we request a new page
            Thread.sleep(ThreadLocalRandom.current().nextInt(5, 10) * 1000L);
        }

        // we done here
        driver.quit();
    }

    public static void clickNextTillNextDay(LocalDate date, WebDriver driver) throws InterruptedException {
        while (condition(date, driver)) {

            Thread.sleep(ThreadLocalRandom.current().nextInt(5, 10) * 1000L);

            new Actions(driver)
                .sendKeys(Keys.END)
                .perform();

//            // thanks https://www.geeksforgeeks.org/software-testing/selenium-scrolling-a-web-page-using-java/
//            // Stating the Javascript Executor driver
//            JavascriptExecutor js = (JavascriptExecutor)driver;
//
//            // Scroll to bottom of page
//            js.executeScript("window.scrollTo(0, document.body.scrollHeight)");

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
            // hello jsoup
            System.out.println("Found next day! Stopping scrolling, dumping data");
            JsoupParser.handle(date, driver.getPageSource());
            return false;
        } catch (TimeoutException ignored) {
            return true;
        } catch (IOException exception) {
            // indicates error while parsing
            throw new RuntimeException(exception);
        }
    }
}