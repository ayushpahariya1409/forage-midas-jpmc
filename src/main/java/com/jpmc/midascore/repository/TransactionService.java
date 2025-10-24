package com.jpmc.midascore.repository;

import com.jpmc.midascore.entity.UserRecord;
import com.jpmc.midascore.entity.TransactionRecord;
import com.jpmc.midascore.foundation.Transaction;
import com.jpmc.midascore.foundation.Incentive;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.Optional;

@Service
public class TransactionService {

    private final UserRepository userRepo;
    private final TransactionRecordRepository txRepo;
    private final RestTemplate restTemplate;

    private static final String INCENTIVE_API_URL = "http://localhost:8080/incentive";

    public TransactionService(UserRepository userRepo, TransactionRecordRepository txRepo, RestTemplate restTemplate) {
        this.userRepo = userRepo;
        this.txRepo = txRepo;
        this.restTemplate = restTemplate;
    }

    @Transactional
    public boolean processTransaction(Transaction tx) {
        Optional<UserRecord> senderOpt = userRepo.findById(tx.getSenderId());
        Optional<UserRecord> recipientOpt = userRepo.findById(tx.getRecipientId());

        if (senderOpt.isEmpty() || recipientOpt.isEmpty()) {
            return false;
        }

        UserRecord sender = senderOpt.get();
        UserRecord recipient = recipientOpt.get();
        double amount = tx.getAmount();

        if (amount <= 0 || sender.getBalance() < amount) {
            return false;
        }

        Incentive incentive = restTemplate.postForObject(INCENTIVE_API_URL, tx, Incentive.class);
        double incentiveAmount = (incentive != null) ? incentive.getAmount() : 0.0;

        sender.setBalance((float) (sender.getBalance() - amount));
        recipient.setBalance((float) (recipient.getBalance() + amount + incentiveAmount));

        userRepo.save(sender);
        userRepo.save(recipient);

        TransactionRecord record = new TransactionRecord(sender, recipient, amount, incentiveAmount, Instant.now());
        txRepo.save(record);

        return true;
    }

    public UserRecord getUserByName(String name) {
        return userRepo.findByName(name)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public void printWilburFinalBalance() {
        UserRecord wilbur = getUserByName("wilbur");
        int finalBalance = (int) Math.floor(wilbur.getBalance());
        System.out.println(finalBalance);
    }
}
