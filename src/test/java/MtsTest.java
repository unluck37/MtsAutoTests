
import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MtsTest {

    private WebDriver driver;
    private WebDriverWait wait;

    private final String URL =
            "https://moskva.mts.ru/personal";

    // Нормализация обычных и неразрывных пробелов в XPath
    private final String TEXT =
            "normalize-space(translate(., '\u00A0\u202F', '  '))";

    // Названия всех карточек блока
    private final List<String> services = List.of(
            "Личный кабинет",
            "Пополнить баланс",
            "Оплатить или перевести",
            "Настроить роуминг",
            "Перейти на eSIM",
            "Скачать приложение Мой МТС"
    );

    // Выполняется перед каждым тестом
    @BeforeEach
    public void setUp() {
        driver = new ChromeDriver();
        driver.manage().window().maximize();

        // Явное ожидание элементов до 20 секунд
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        wait.ignoring(StaleElementReferenceException.class);

        driver.get(URL);
    }

    // Поиск первого видимого элемента
    private WebElement findVisible(SearchContext root, By locator) {
        return root.findElements(locator)
                .stream()
                .filter(WebElement::isDisplayed)
                .findFirst()
                .orElse(null);
    }

    // Поиск заголовка блока
    private WebElement findHeading() {
        By locator = By.xpath(
                "//h2[" + TEXT + "='Самое нужное' or " +
                        ".//*[" + TEXT + "='Самое нужное']]"
        );

        return wait.until(d -> findVisible(d, locator));
    }

    // Поиск контейнера блока «Самое нужное»
    private WebElement findBlock() {
        return findHeading().findElement(By.xpath(
                "./ancestor::*[contains(" + TEXT +
                        ", 'Личный кабинет') and contains(" +
                        TEXT + ", 'Перейти на eSIM')][1]"
        ));
    }

    // Прокрутка страницы до элемента
    private void scrollTo(WebElement element) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center'});",
                element
        );
    }

    // Поиск названия услуги внутри блока
    private WebElement findService(WebElement block, String name) {
        By locator = By.xpath(
                ".//*[contains(" + TEXT + ", '" + name + "') " +
                        "and not(.//*[contains(" + TEXT +
                        ", '" + name + "')])]"
        );

        return wait.until(d -> findVisible(block, locator));
    }

    // Поиск контейнера отдельной карточки
    private WebElement findCard(WebElement block, String name) {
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

            // Не выходим за пределы одной карточки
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

    // Проверка наличия видимой и загруженной иконки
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

    // ТЕСТ №1. Проверка заголовка блока
    @Test
    @DisplayName("Проверка заголовка «Самое нужное»")
    public void checkBlockTitle() {

        WebElement title = findHeading();
        scrollTo(title);

        assertTrue(title.isDisplayed(),
                "Заголовок не отображается");

        assertEquals(
                "Самое нужное",
                title.getText()
                        .replace('\u00A0', ' ')
                        .replace('\u202F', ' ')
                        .trim(),
                "Название заголовка не совпадает"
        );
    }

    // ТЕСТ №2. Проверка иконок всех услуг
    @Test
    @DisplayName("Проверка отображения иконок услуг")
    public void checkServiceIcons() {

        WebElement block = findBlock();

        for (String service : services) {

            WebElement card = findCard(block, service);

            scrollTo(card);

            assertTrue(card.isDisplayed(),
                    "Карточка не отображается: " + service);

            try {
                wait.until(d -> hasVisibleIcon(card));
            } catch (TimeoutException e) {
                fail("Иконка услуги не отображается: " + service);
            }
        }
    }

    // ТЕСТ №3. Проверка перехода на страницу eSIM
    @Test
    @DisplayName("Проверка перехода на страницу eSIM")
    public void checkEsimPage() {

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

        // Переключаемся, если открылась новая вкладка
        if (driver.getWindowHandles().size() > 1) {
            for (String window : driver.getWindowHandles()) {
                if (!window.equals(driver.getWindowHandle())) {
                    driver.switchTo().window(window);
                    break;
                }
            }
        }

        wait.until(d -> d.getCurrentUrl().contains("sim-to-esim-page"));

        URI currentUrl = URI.create(driver.getCurrentUrl());

        assertEquals("moskva.mts.ru", currentUrl.getHost());

        assertEquals(
                "/personal/sim-to-esim-page",
                currentUrl.getPath(),
                "Открылась неправильная страница"
        );
    }

    // ТЕСТ №4. Проверка поиска услуги



    @Test
    @DisplayName("Поиск услуги «Безлимит на такси за границей»")
    public void checkSearchService() {

        // Находим кнопку поиска
        By searchButtonLocator = By.xpath(
                "//input[@placeholder='Поиск'] | " +
                        "//button[@aria-label='Поиск'] | " +
                        "//*[@title='Поиск'] | " +
                        "//*[normalize-space(text())='Поиск']"
        );

        WebElement searchButton = wait.until(
                d -> findVisible(d, searchButtonLocator)
        );

        searchButton.click();

        // Ожидаем доступное для редактирования поле
        WebElement searchInput = wait.until(d -> {

            List<WebElement> elements = d.findElements(
                    By.cssSelector(
                            "textarea#mm-web-search-modal-header-input"
                    )
            );

            for (WebElement element : elements) {
                if (element.isDisplayed()
                        && element.isEnabled()
                        && element.getDomAttribute("readonly") == null) {
                    return element;
                }
            }

            return null;
        });

        // Устанавливаем фокус и вводим текст через Actions
        new org.openqa.selenium.interactions.Actions(driver)
                .click(searchInput)
                .sendKeys("Безлимиты")
                .perform();

        // Проверяем, что текст действительно введён
        assertEquals("Безлимиты",
                searchInput.getDomProperty("value"));

        System.out.println("Поисковый запрос введён");

        // Ожидаем результат поиска
        WebDriverWait searchWait =
                new WebDriverWait(driver, Duration.ofSeconds(30));

        WebElement result = searchWait.until(
                d -> findVisible(d, By.xpath(
                        "//*[" + TEXT +
                                "='Безлимит на такси за границей']"
                ))
        );

        assertTrue(result.isDisplayed(),
                "Услуга не найдена");

        System.out.println("Услуга успешно найдена");
    }
    // Выполняется после каждого теста
    @AfterEach
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }
}