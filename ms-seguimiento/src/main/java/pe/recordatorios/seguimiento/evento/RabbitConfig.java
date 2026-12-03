package pe.recordatorios.seguimiento.evento;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "pagos.events";
    public static final String COLA_NOTIFICACIONES = "seguimiento.notificaciones";
    public static final String COLA_RESPUESTAS = "seguimiento.respuestas";

    @Bean
    TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    Queue colaNotificaciones() {
        return QueueBuilder.durable(COLA_NOTIFICACIONES).build();
    }

    @Bean
    Queue colaRespuestas() {
        return QueueBuilder.durable(COLA_RESPUESTAS).build();
    }

    @Bean
    Binding bindingNotificaciones(Queue colaNotificaciones, TopicExchange exchange) {
        return BindingBuilder.bind(colaNotificaciones).to(exchange).with("notificacion.resultado");
    }

    @Bean
    Binding bindingRespuestas(Queue colaRespuestas, TopicExchange exchange) {
        return BindingBuilder.bind(colaRespuestas).to(exchange).with("respuesta.recibida");
    }

    @Bean
    MessageConverter jsonConverter() {
        var converter = new JacksonJsonMessageConverter();
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}