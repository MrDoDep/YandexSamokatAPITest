import io.restassured.RestAssured;
import org.junit.jupiter.params.provider.Arguments;
import org.example.util.UserHelper;
import org.junit.jupiter.api.BeforeEach;
import com.codeborne.selenide.logevents.SelenideLogger;
import io.qameta.allure.selenide.AllureSelenide;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import static io.restassured.RestAssured.*;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertFalse;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

public class CourierTest {
    @BeforeEach
    public void setUp() {
        RestAssured.baseURI = "https://qa-scooter.praktikum-services.ru";
        SelenideLogger.addListener("AllureSelenide", new AllureSelenide());
    }

//Создание уникальеного керьера
    @Test
    public void createUniqueCourier() {
        UserHelper userHelper = new UserHelper();
        ArrayList<String> authData = userHelper.registerNewUniqueCourierAndReturnLoginPassword();
        assertFalse(authData.isEmpty(), "Курьер не был зарегистрирован");
        String login = authData.get(0);
        String password = authData.get(1);

        int courierId = given()
                .header("Content-Type", "application/json")
                .and()
                .body(Map.of("login", login, "password", password))
                .when()
                .post("/api/v1/courier/login")
                .then().extract().path("id");

        given()
                .delete("/api/v1/courier/" + courierId)
                .then()
                .statusCode(200)
                .log().all()
                .body("ok", equalTo(true));

    }
//Создание двух одинаковых курьеров
public static String courierData = "{\"login\":\"Малинка\", \"password\":\"pass123\", \"firstName\":\"Брусника\"}";
public static String loginRequest = "{\"login\": \"Малинка\", \"password\": \"pass123\"}";
    @Test
    public void createDuplicateCourier() {

        given()
                .header("Content-Type", "application/json")
                .and()
                .body(courierData)
                .when()
                .post("/api/v1/courier")
                .then()
                .statusCode(201);

        given()
                .header("Content-Type", "application/json")
                .body(courierData)
                .post("/api/v1/courier")
                .then().statusCode(409)
                .body("message", equalTo("Этот логин уже используется. Попробуйте другой."));


        int courierId = given()
                .header("Content-type", "application/json")
                .body(loginRequest)
                .post("/api/v1/courier/login")
                .then()
                .log().all()
                .extract().path("id");

        given()
                .delete("/api/v1/courier/" + courierId)
                .then().statusCode(200)
                .log().all()
                .body("ok", equalTo(true));
    }

    private static Stream<Arguments> provideMissingFields() {
        Map<String, String> fullData = Map.of("login", "Komron",
                "password", "pass123",
                "firstName", "Ivan");
        Map<String, String> noLogin = new HashMap<>(fullData);
        noLogin.remove("login");

        Map<String, String> noPassword = new HashMap<>(fullData);
        noPassword.remove("password");

        return Stream.of(
                Arguments.of("login", noLogin),
                Arguments.of("password", noPassword));


    }
    //Проверка обязательности полей
    @ParameterizedTest(name = "Создание курьера без поля: {0}")
    @MethodSource("provideMissingFields")
    public void createCourierWithoutRequiredField(String missingField, Map<String, String> authData) {
        given()
                .header("Content-Type", "application/json")
                .body(authData)
                .when()
                .post("/api/v1/courier")
                .then()
                .statusCode(400)
                .body("message", equalTo("Недостаточно данных для создания учетной записи"));
    }


}