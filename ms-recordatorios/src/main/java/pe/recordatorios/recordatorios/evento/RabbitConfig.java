package pe.recordatorios.recordatorios.evento;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "pagos.events";
    public static final String COLA_DEUDAS = "recordatorios.deudas";
    public static final String COLA_RESULTADOS = "recordatorios.resultados";

    @Bean
    TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    Queue colaDeudas() {
        return QueueBuilder.durable(COLA_DEUDAS).build();
    }

    @Bean
    Queue colaResultados() {
        return QueueBuilder.durable(COLA_RESULTADOS).build();
    }

    @Bean
    Binding bindingDeudas(Queue colaDeudas, TopicExchange exchange) {
        return BindingBuilder.bind(colaDeudas).to(exchange).with("deuda.*");   // * = creada|actualizada|cerrada
    }

    @Bean
    Binding bindingResultados(Queue colaResultados, TopicExchange exchange) {
        return BindingBuilder.bind(colaResultados).to(exchange).with("notificacion.resultado");
    }

    @Bean
    MessageConverter jsonConverter() {
        var converter = new JacksonJsonMessageConverter();
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}