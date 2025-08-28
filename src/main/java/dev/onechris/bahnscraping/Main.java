package dev.onechris.bahnscraping;

import org.openqa.selenium.By;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

public class Main {

    public static void main(String[] args) {
        FirefoxOptions options = new FirefoxOptions();
        options.setPageLoadStrategy(PageLoadStrategy.EAGER);

        // Creating our webdriver
        WebDriver driver = new FirefoxDriver(options);
        driver.get("https://shop.oebbtickets.at/en/ticket");

        // Input From / To destinations
        WebElement fromTextBox = driver.findElement(By.cssSelector(""));
        WebElement toTextBox = driver.findElement(By.cssSelector(""));

        fromTextBox.sendKeys("Wien");
        toTextBox.sendKeys("Salzburg");

        // Select time and date

        // press search
        WebElement submitButton = driver.findElement(By.cssSelector("button"));
        submitButton.click();

        // Start scraping data

        // some sort of for loop??? idek, check tomorrow

        driver.quit();
    }

    public void saveToJson() {

    }
}