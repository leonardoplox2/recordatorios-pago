package pe.recordatorios.ia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients   // busca interfaces @FeignClient y crea su implementación HTTP
public class MsIaApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsIaApplication.class, args);
    }
}