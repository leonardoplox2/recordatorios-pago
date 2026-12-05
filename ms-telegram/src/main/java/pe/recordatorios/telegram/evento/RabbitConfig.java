package pe.recordatorios.telegram.evento;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "pagos.events";
    public static final String COLA = "telegram.mensajes";
    public static final String COLA_PAGOS = "telegram.pagos";

    @Bean
    TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    Queue cola() {
        return QueueBuilder.durable(COLA).build();
    }

    @Bean
    Binding binding(Queue cola, TopicExchange exchange) {
        return BindingBuilder.bind(cola).to(exchange).with("mensaje.generado");
    }

    @Bean
    Queue colaPagos() {
        return QueueBuilder.durable(COLA_PAGOS).build();
    }

    @Bean
    Binding bindingPagos(Queue colaPagos, TopicExchange exchange) {
        return BindingBuilder.bind(colaPagos).to(exchange).with("pago.revisado");
    }

    @Bean
    MessageConverter jsonConverter() {
        var converter = new JacksonJsonMessageConverter();
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}