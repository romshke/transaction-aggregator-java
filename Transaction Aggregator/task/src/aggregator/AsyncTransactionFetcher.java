package aggregator;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Component
@EnableAsync
public class AsyncTransactionFetcher {
    List<Transaction> fetchWithRetries(RestTemplate restTemplate, String url) {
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

    @Async
    CompletableFuture<List<Transaction>> fetchFirstTransactions(RestTemplate restTemplate, String url) {
        System.out.println(Thread.currentThread());
        return CompletableFuture.completedFuture(fetchWithRetries(restTemplate, url));
    }

    @Async
    CompletableFuture<List<Transaction>> fetchSecondTransactions(RestTemplate restTemplate, String url) {
        System.out.println(Thread.currentThread());
        return CompletableFuture.completedFuture(fetchWithRetries(restTemplate, url));
    }
}
