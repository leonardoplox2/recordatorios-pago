package pe.recordatorios.telegram;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling      // escucha al bot (getUpdates) en bucle
@EnableFeignClients    // llama a ms-clientes
public class MsTelegramApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsTelegramApplication.class, args);
	}

}
