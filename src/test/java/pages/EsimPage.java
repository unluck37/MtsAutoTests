
package pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class EsimPage {

    private final WebDriver driver;
    private final WebDriverWait wait;
    // Конструктор класса
    public EsimPage(WebDriver driver) {

        this.driver = driver;

        this.wait = new WebDriverWait(
                driver, Duration.ofSeconds(20));
    }
    // Получение адреса открытой страницы
    public String getCurrentUrl() {

        wait.until(d -> d.getCurrentUrl()
                .contains("sim-to-esim-page"));

        return driver.getCurrentUrl();
    }
}