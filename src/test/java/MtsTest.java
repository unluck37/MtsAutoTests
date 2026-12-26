
import org.junit.jupiter.api.*;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;

import pages.HomePage;
import pages.SearchModal;
import pages.EsimPage;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MtsTest {

    private WebDriver driver;
    private HomePage homePage;
    // Список проверяемых услуг
    private final List<String> services = List.of(
            "Личный кабинет",
            "Пополнить баланс",
            "Оплатить или перевести",
            "Настроить роуминг",
            "Перейти на eSIM",
            "Скачать приложение Мой МТС"
    );
    // Подготовка перед каждым тестом
    @BeforeEach
    public void setUp() {

        driver = new ChromeDriver();

        driver.manage().window().maximize();

        homePage = new HomePage(driver);

        homePage.open();
    }
    // ТЕСТ №1
    @Test
    @DisplayName("Проверка заголовка «Самое нужное»")
    public void checkBlockTitle() {

        assertEquals(
                "Самое нужное",
                homePage.getBlockTitle(),
                "Название заголовка не совпадает"
        );
    }
    // ТЕСТ №2
    @Test
    @DisplayName("Проверка отображения иконок услуг")
    public void checkServiceIcons() {

        for (String service : services) {

            assertTrue(
                    homePage.isServiceIconDisplayed(
                            service, services),
                    "Иконка услуги не отображается: " + service
            );
        }
    }
    // ТЕСТ №3
    @Test
    @DisplayName("Проверка перехода на страницу eSIM")
    public void checkEsimPage() {

        EsimPage esimPage = homePage.openEsimPage();

        URI currentUrl = URI.create(esimPage.getCurrentUrl());

        assertEquals(
                "moskva.mts.ru",
                currentUrl.getHost(),
                "Открылся неправильный сайт"
        );

        assertEquals(
                "/personal/sim-to-esim-page",
                currentUrl.getPath(),
                "Открылась неправильная страница"
        );
    }
    // ТЕСТ №4
    @Test
    @DisplayName("Поиск услуги «Безлимит на такси за границей»")
    public void checkSearchService() {

        SearchModal searchModal = homePage.openSearch();

        searchModal.enterQuery("Безлимиты");

        assertEquals(
                "Безлимиты",
                searchModal.getEnteredQuery(),
                "Поисковый запрос введён неправильно"
        );

        assertTrue(
                searchModal.isServiceDisplayed(
                        "Безлимит на такси за границей"),
                "Услуга не найдена"
        );
    }
    // Закрытие браузера после каждого теста
    @AfterEach
    public void tearDown() {

        if (driver != null) {
            driver.quit();
        }
    }
}