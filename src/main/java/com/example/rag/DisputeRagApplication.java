package com.example.rag;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

@SpringBootApplication
public class DisputeRagApplication {

    public static void main(String[] args) {
        SpringApplication.run(DisputeRagApplication.class, args);
    }

    /**
     * Demo: ingest the policy corpus, then resolve two disputes end-to-end. Each
     * answer should cite the retrieved excerpts and stay within the policy text.
     */
    @Bean
    @Profile("!test")
    CommandLineRunner demo(PolicyIngestionService ingestion, DisputeResolver resolver) {
        return args -> {
            int chunks = ingestion.ingest();
            System.out.println("\n[ingested " + chunks + " policy chunks into the vector store]\n");

            List<String> disputes = List.of(
                    "A cardholder says they never received a $340 laptop stand they ordered online three weeks ago, and the merchant has not responded. Which reason code applies, when does the filing window start, and what must the merchant provide to win the dispute?",
                    "Someone disputes a $1,200 online purchase they say they never made; there was no 3-D Secure authentication. What reason code is this, and by when must the merchant respond?");

            for (String dispute : disputes) {
                System.out.println("=".repeat(78));
                System.out.println("DISPUTE: " + dispute + "\n");
                ResolvedDispute resolved = resolver.resolve(dispute);
                System.out.println(resolved.answer());
                System.out.println("\nretrieved sources: " + resolved.sources() + "\n");
            }
        };
    }
}
