package pe.recordatorios.recordatorios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling      // activa la tarea que revisa los avisos cada 60 s
@EnableFeignClients    // para llamar a ms-clientes y ms-ia
public class MsRecordatoriosApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsRecordatoriosApplication.class, args);
	}

}
