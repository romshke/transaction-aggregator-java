package aggregator;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Objects;

@RestController
public class TransactionController {

    @GetMapping("/aggregate")
    public ResponseEntity<List<Transaction>> getAggregate(@RequestParam String account) {
        RestTemplate restTemplate = new RestTemplate();
        String firstUrl = "http://localhost:8888/transactions?account={account}";
        String secondUrl = "http://localhost:8889/transactions?account={account}";

        List<Transaction> transactions = restTemplate.exchange(
                firstUrl,
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<Transaction>>() {},
                account
        ).getBody();

        assert transactions != null;

        transactions.addAll(Objects.requireNonNull(restTemplate.exchange(
                secondUrl,
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<Transaction>>() {},
                account
        ).getBody()));

        transactions.sort(new TransactionTimestampComparator().reversed());

        return ResponseEntity.ok(transactions);
    }
}
