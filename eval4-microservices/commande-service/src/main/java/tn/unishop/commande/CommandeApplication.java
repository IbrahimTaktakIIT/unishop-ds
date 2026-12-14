package tn.unishop.commande;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CommandeApplication {
    public static void main(String[] args) {
        SpringApplication.run(CommandeApplication.class, args);
    }
}
