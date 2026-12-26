
package pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

public class HomePage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private static final String URL =
            "https://moskva.mts.ru/personal";
    private static final String TEXT =
            "normalize-space(translate(., '\u00A0\u202F', '  '))";
    // Локатор заголовка блока
    private final By blockTitle = By.xpath(
            "//h2[" + TEXT + "='Самое нужное' or " +
                    ".//*[" + TEXT + "='Самое нужное']]"
    );
    // Локатор кнопки поиска
    private final By searchButton = By.xpath(
            "//input[@placeholder='Поиск'] | " +
                    "//button[@aria-label='Поиск'] | " +
                    "//*[@title='Поиск'] | " +
                    "//*[normalize-space(text())='Поиск']"
    );
    // Конструктор класса
    public HomePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(
                driver, Duration.ofSeconds(20));

        wait.ignoring(StaleElementReferenceException.class);
    }
    // Открытие главной страницы
    public void open() {
        driver.get(URL);
    }
    // Поиск видимого элемента
    private WebElement findVisible(SearchContext root, By locator) {
        return root.findElements(locator)
                .stream()
                .filter(WebElement::isDisplayed)
                .findFirst()
                .orElse(null);
    }
    // Прокрутка до элемента
    private void scrollTo(WebElement element) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center'});",
                element
        );
    }
    // Получение заголовка блока
    private WebElement findHeading() {
        return wait.until(d -> findVisible(d, blockTitle));
    }

    // Получение текста заголовка
    public String getBlockTitle() {
        WebElement title = findHeading();
        scrollTo(title);

        return title.getText()
                .replace('\u00A0', ' ')
                .replace('\u202F', ' ')
                .trim();
    }
    // Поиск блока «Самое нужное»
    private WebElement findBlock() {
        return findHeading().findElement(By.xpath(
                "./ancestor::*[contains(" + TEXT +
                        ", 'Личный кабинет') and contains(" +
                        TEXT + ", 'Перейти на eSIM')][1]"
        ));
    }
    // Поиск услуги внутри блока
    private WebElement findService(WebElement block, String name) {

        By locator = By.xpath(
                ".//*[contains(" + TEXT + ", '" + name + "') " +
                        "and not(.//*[contains(" + TEXT +
                        ", '" + name + "')])]"
        );

        return wait.until(d -> findVisible(block, locator));
    }
    // Поиск контейнера отдельной карточки
    private WebElement findCard(WebElement block,
                                String name,
                                List<String> services) {

        WebElement card = findService(block, name);

        while (true) {
            WebElement parent = card.findElement(By.xpath(".."));

            if (parent.equals(block)) {
                break;
            }

            String parentText = parent.getDomProperty("textContent")
                    .replace('\u00A0', ' ')
                    .replace('\u202F', ' ')
                    .replaceAll("\\s+", " ");

            boolean containsAnotherService = services.stream()
                    .filter(service -> !service.equals(name))
                    .anyMatch(parentText::contains);

            if (containsAnotherService) {
                break;
            }

            card = parent;
        }

        return card;
    }
    // Проверка загрузки иконки
    private boolean hasVisibleIcon(WebElement card) {

        List<WebElement> icons = card.findElements(
                By.xpath(".//img | .//*[local-name()='svg']")
        );

        return icons.stream().anyMatch(icon -> {

            if (!icon.isDisplayed()) {
                return false;
            }

            return Boolean.TRUE.equals(
                    ((JavascriptExecutor) driver).executeScript(
                            "const e = arguments[0];" +
                                    "const r = e.getBoundingClientRect();" +
                                    "return r.width > 0 && r.height > 0 && " +
                                    "(e.tagName !== 'IMG' || " +
                                    "(e.complete && e.naturalWidth > 0));",
                            icon
                    )
            );
        });
    }
    // Проверка отображения иконки услуги
    public boolean isServiceIconDisplayed(String name,
                                          List<String> services) {

        WebElement block = findBlock();
        WebElement card = findCard(block, name, services);

        scrollTo(card);

        if (!card.isDisplayed()) {
            return false;
        }

        try {
            return wait.until(d -> hasVisibleIcon(card));
        } catch (TimeoutException e) {
            return false;
        }
    }
    // Переход на страницу eSIM
    public EsimPage openEsimPage() {

        WebElement block = findBlock();
        WebElement card = findService(block, "Перейти на eSIM");

        scrollTo(card);

        String oldUrl = driver.getCurrentUrl();

        card.click();

        // Ожидаем переход или открытие новой вкладки
        wait.until(d ->
                !oldUrl.equals(d.getCurrentUrl()) ||
                        d.getWindowHandles().size() > 1
        );

        // Переключаемся на новую вкладку
        if (driver.getWindowHandles().size() > 1) {

            String currentWindow = driver.getWindowHandle();

            for (String window : driver.getWindowHandles()) {
                if (!window.equals(currentWindow)) {
                    driver.switchTo().window(window);
                    break;
                }
            }
        }

        return new EsimPage(driver);
    }
    // Открытие поискового окна
    public SearchModal openSearch() {

        WebElement button = wait.until(
                d -> findVisible(d, searchButton)
        );

        button.click();

        return new SearchModal(driver);
    }
}