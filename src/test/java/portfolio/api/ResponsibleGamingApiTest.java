package portfolio.api;

import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

public class ResponsibleGamingApiTest extends ApiTestBase {

    @Test
    public void ledgerAddsUpToWalletBalance() {
        List<BigDecimal> amounts = api().when().get("/api/wallets/wlt-1001/transactions")
            .then().statusCode(200)
            .body("items.reference", everyItem(not(blankOrNullString())))
            .body("items.currency", everyItem(equalTo("EUR")))
            .extract().path("items.amount");

        BigDecimal total = amounts.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(balanceOf("wlt-1001"), comparesEqualTo(total));
    }

    @Test
    public void depositAboveLimitLeavesBalanceUntouched() {
        BigDecimal before = balanceOf("wlt-1001");

        api().body(deposit("1000.01"))
            .when().post("/api/wallets/wlt-1001/deposits")
            .then()
            .statusCode(422)
            .body(matchesJsonSchemaInClasspath("schemas/business-error.schema.json"))
            .body("code", equalTo("DEPOSIT_LIMIT_EXCEEDED"));

        assertThat(balanceOf("wlt-1001"), comparesEqualTo(before));
    }

    @Test
    public void depositEqualToLimitIsAccepted() {
        api().body(deposit("1000.00"))
            .when().post("/api/wallets/wlt-1002/deposits")
            .then()
            .statusCode(201);
    }

    @Test
    public void eligiblePlayerCanStartSession() {
        api().body(Map.of("playerId", "usr-demo-001", "gameId", "game-demo-01"))
            .when().post("/api/sessions")
            .then()
            .statusCode(201)
            .body("status", equalTo("ACTIVE"));
    }

    @Test
    public void selfExcludedPlayerCannotStartSession() {
        api().body(Map.of("playerId", "usr-demo-004", "gameId", "game-demo-01"))
            .when().post("/api/sessions")
            .then()
            .statusCode(403)
            .body(matchesJsonSchemaInClasspath("schemas/business-error.schema.json"))
            .body("code", equalTo("ACCOUNT_SELF_EXCLUDED"));
    }

    private Map<String, Object> deposit(String amount) {
        return Map.of("amount", new BigDecimal(amount), "currency", "EUR");
    }

    private BigDecimal balanceOf(String wallet) {
        return api().when().get("/api/wallets/{id}", wallet)
            .then().statusCode(200)
            .extract().path("balance");
    }
}
