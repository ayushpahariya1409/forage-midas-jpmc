package com.jpmc.midascore.listener;

import com.jpmc.midascore.foundation.Transaction;
import com.jpmc.midascore.repository.TransactionService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class TransactionListener {

    private final TransactionService transactionService;

    public TransactionListener(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @KafkaListener(topics = "${kafka.topic}", groupId = "midas-core-group")
    public void listen(Transaction transaction) {
        boolean success = transactionService.processTransaction(transaction);

        if (success) {
            System.out.printf("✅ Transaction processed: sender %d -> recipient %d (%.2f)%n",
                    transaction.getSenderId(), transaction.getRecipientId(), transaction.getAmount());
        } else {
            System.out.printf("❌ Transaction failed: sender %d -> recipient %d (%.2f)%n",
                    transaction.getSenderId(), transaction.getRecipientId(), transaction.getAmount());
        }
    }
}
