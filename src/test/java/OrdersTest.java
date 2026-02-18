import com.codeborne.selenide.logevents.SelenideLogger;
import io.qameta.allure.selenide.AllureSelenide;
import io.restassured.RestAssured;

import static org.hamcrest.Matchers.*;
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


public class OrdersTest {
    @BeforeEach
    public void setUp(){
        RestAssured.baseURI = "https://qa-scooter.praktikum-services.ru";
        SelenideLogger.addListener("AllureSelenide", new AllureSelenide());
    }
    //Поиск заказа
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
    //Поиск заказа у определенного курьера по ID(Создание заказа, получение заказа, принятие заказа, поиск)
    @Test
    public void searchOrderIdCourier(){
        given()
                .header("Content-Type", "application/json")
                .and()
                .body(CourierTest.courierData)
                .when()
                .post("/api/v1/courier/")
                .then().statusCode(201);
        int courierId = given()
                .header("Content-Type", "application/json")
                .body(CourierTest.loginRequest)
                .when()
                .post("/api/v1/courier/login")
                .then()
                .log().all()
                .extract().body().path("id");
        OrderRequest orderRequest = new OrderRequest( "Анатолий",
                "Косолапов",
                "Ленина 9",
                "Кремлевская",
                "89863124113",
                5,
                "2020-06-06",
                "У двери",
                List.of()
                );
        int trackId = given()
                .header("Content-Type", "application/json")
                .body(orderRequest)
                .when()
                .post("/api/v1/orders/")
                .then().statusCode(201)
                .log().all()
                .extract().body().path("track");

        int orderId = given()
                .header("Content-Type", "application/json")
                .queryParam("t", trackId)
                .get("/api/v1/orders/track")
                .then()
                .log().all()
                .extract().body().path("order.id");
        given()
                .header("Content-Type", "application/json")
                .pathParam("id", orderId)
                .queryParam("courierId", courierId)
                .when()
                .put("api/v1/orders/accept/{id}")
                .then()
                .log().all()
                .statusCode(200);
        given()
                .header("Content-Type", "application/json")
                .queryParam("courierId", courierId)
                .when()
                .get("/api/v1/orders/")
                .then().statusCode(200)
                .log().all()
                .body("orders", not(empty()));
        given()
                .delete("/api/v1/courier/" + courierId)
                .then().statusCode(200)
                .log().all()
                .body("ok", equalTo(true));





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
                .body(orderRequest)
                .when()
                .post("/api/v1/orders/")
                .then().statusCode(201)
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
