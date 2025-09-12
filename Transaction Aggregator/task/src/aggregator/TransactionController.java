package aggregator;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@RestController
public class TransactionController {
    private List<Transaction> fetchWithRetries(RestTemplate restTemplate, String url) {
        for (int attempt = 1; attempt <= 5; attempt++) {
            try {
                ResponseEntity<List<Transaction>> response = restTemplate.exchange(
                        url,
                        HttpMethod.GET,
                        null,
                        new ParameterizedTypeReference<>() {}
                );

                if (response.getStatusCode() == HttpStatus.OK) {
                    return response.getBody();
                }

            } catch (HttpServerErrorException e) {
                int statusCode = e.getStatusCode().value();
                if (statusCode != 503 && statusCode != 529) {
                    throw e; // другие ошибки — пробрасываем
                }
                // иначе — просто повторяем
            } catch (Exception e) {
                // можно логировать или игнорировать, если это не HttpServerErrorException
            }
        }

        return new ArrayList<>(); // если все попытки неудачны
    }

    private List<Transaction> fetchAllTransactions(RestTemplate restTemplate, String account) {
        List<Transaction> transactions = new ArrayList<>();

        String[] urls = {
                "http://localhost:8888/transactions?account=" + account,
                "http://localhost:8889/transactions?account=" + account
        };

        for (String url : urls) {
            transactions.addAll(fetchWithRetries(restTemplate, url));
        }

        return transactions;
    }

    @GetMapping("/aggregate")
    public ResponseEntity<List<Transaction>> getAggregate(@RequestParam String account) {
        RestTemplate restTemplate = new RestTemplate();
        List<Transaction> transactions = fetchAllTransactions(restTemplate, account);

        transactions.sort(new TransactionTimestampComparator().reversed());

        return ResponseEntity.ok(transactions);
    }
}
