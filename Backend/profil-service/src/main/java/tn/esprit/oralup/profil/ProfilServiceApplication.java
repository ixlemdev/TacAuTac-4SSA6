package tn.esprit.oralup.profil;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class ProfilServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProfilServiceApplication.class, args);
    }
}
