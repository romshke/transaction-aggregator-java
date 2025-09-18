package aggregator;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

@RestController
public class TransactionController {
    private final AsyncTransactionFetcher asyncTransactionFetcher;

    public TransactionController(AsyncTransactionFetcher asyncTransactionFetch) {
        this.asyncTransactionFetcher = asyncTransactionFetch;
    }

    List<Transaction> fetchAllTransactions(RestTemplate restTemplate, String account) {
        List<Transaction> transactions = new ArrayList<>();

        String[] urls = {
                "http://localhost:8888/transactions?account=" + account,
                "http://localhost:8889/transactions?account=" + account
        };

        CompletableFuture<List<Transaction>> firstTransactionsFuture =
                asyncTransactionFetcher.fetchFirstTransactions(restTemplate, urls[0]);
        CompletableFuture<List<Transaction>> secondTransactionsFuture =
                asyncTransactionFetcher.fetchSecondTransactions(restTemplate, urls[1]);

        try {
            List<Transaction> firstTransactions = firstTransactionsFuture.get();
            transactions.addAll(firstTransactions);

            List<Transaction> secondTransactions = secondTransactionsFuture.get();
            transactions.addAll(secondTransactions);
        } catch (InterruptedException | ExecutionException ignored) {}

        return transactions;
    }

    @Cacheable(cacheNames = "transactions", key = "#account")
    @GetMapping("/aggregate")
    public ResponseEntity<List<Transaction>> getAggregate(@RequestParam String account) {
        RestTemplate restTemplate = new RestTemplate();
        List<Transaction> transactions = fetchAllTransactions(restTemplate, account);

        transactions.sort(new TransactionTimestampComparator().reversed());

        return ResponseEntity.ok(transactions);
    }
}
