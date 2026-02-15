import com.codeborne.selenide.logevents.SelenideLogger;
import io.qameta.allure.selenide.AllureSelenide;
import io.restassured.RestAssured;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import org.example.util.UserHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.is;


public class OrdersTest {
    @BeforeEach
    public void setUp(){
        RestAssured.baseURI = "https://qa-scooter.praktikum-services.ru";
        SelenideLogger.addListener("AllureSelenide", new AllureSelenide());
    }
    //Поиск заказа у курьера
    @Test
    public void getCountOrdersCourier(){
      UserHelper userHelper = new UserHelper();
      ArrayList<String> authData = userHelper.registerNewUniqueCourierAndReturnLoginPassword();
      String login = authData.get(0);
      String password = authData.get(1);

      int courierId = given()
              .header("Content-Type", "application/json")
              .and()
              .body(Map.of("login", login, "password", password))
              .post("/api/v1/courier/login")
              .then().extract().body().path("id");
      System.out.println(courierId);
      given()
              .header("Content-Type", "application/json")
              .queryParam("courierId", courierId)
              .get("/api/v1/orders/")
              .then().statusCode(200)
              .log().all()
              .body("orders", notNullValue(), "pageInfo.total", is(0));

    }
    //Создание заказа с разными вариантами цветов(BLACK/GRAY/без цвета)
    @ParameterizedTest(name = "Создание заказа с цветами: {0}")
    @MethodSource("colorParameters")
    public void createOrderWithDifferentColors(List<String> color){
        OrderRequest orderRequest = new OrderRequest(
                "Анатолий",
                "Косолапов",
                "Ленина 9",
                "Кремлевская",
                "89863124113",
                5,
                "2020-06-06",
                "У двери",
                color
        );
        given()
                .header("Content-Type", "application/json")
                .and()
                .body(orderRequest)
                .when()
                .post("/api/v1/orders")
                .then().statusCode(201)
                .log().all()
                .body("track", notNullValue());

        }


    private static Stream<Arguments> colorParameters() {
        return Stream.of(
                arguments(List.of("BLACK")),
                arguments(List.of("GRAY")),
                arguments(List.of("BLACK", "GRAY")),
                arguments(List.of())
        );
    }

}
