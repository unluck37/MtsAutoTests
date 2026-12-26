
package pages;

import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

public class SearchModal {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private static final String TEXT =
            "normalize-space(translate(., '\u00A0\u202F', '  '))";

    // Локатор поискового поля
    private final By searchInput = By.cssSelector(
            "textarea#mm-web-search-modal-header-input"
    );
    // Конструктор класса
    public SearchModal(WebDriver driver) {
        this.driver = driver;

        this.wait = new WebDriverWait(
                driver, Duration.ofSeconds(20));

        wait.ignoring(StaleElementReferenceException.class);
    }
    // Поиск доступного для редактирования поля
    private WebElement findSearchInput() {

        return wait.until(d -> {

            List<WebElement> elements =
                    d.findElements(searchInput);

            for (WebElement element : elements) {

                if (element.isDisplayed()
                        && element.isEnabled()
                        && element.getDomAttribute("readonly") == null) {

                    return element;
                }
            }

            return null;
        });
    }
    // Ввод поискового запроса
    public void enterQuery(String query) {

        WebElement input = findSearchInput();

        new Actions(driver)
                .click(input)
                .sendKeys(query)
                .perform();
    }
    // Получение введённого текста
    public String getEnteredQuery() {

        return findSearchInput().getDomProperty("value");
    }
    // Проверка отображения результата поиска
    public boolean isServiceDisplayed(String serviceName) {

        By resultLocator = By.xpath(
                "//*[" + TEXT + "='" + serviceName + "']"
        );

        WebDriverWait searchWait =
                new WebDriverWait(driver, Duration.ofSeconds(30));

        searchWait.ignoring(StaleElementReferenceException.class);

        try {

            WebElement result = searchWait.until(d ->
                    d.findElements(resultLocator)
                            .stream()
                            .filter(WebElement::isDisplayed)
                            .findFirst()
                            .orElse(null)
            );

            return result.isDisplayed();

        } catch (TimeoutException e) {

            return false;
        }
    }
}