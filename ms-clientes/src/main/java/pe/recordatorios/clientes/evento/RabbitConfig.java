package pe.recordatorios.clientes.evento;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "pagos.events";
    public static final String COLA_RESPUESTAS = "clientes.respuestas";
    public static final String COLA_COMPROBANTES = "clientes.comprobantes";

    // Spring crea el exchange, la cola y el binding en RabbitMQ al arrancar (si no existen)
    @Bean
    TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    Queue colaRespuestas() {
        return QueueBuilder.durable(COLA_RESPUESTAS).build();   // durable = sobrevive si RabbitMQ se reinicia
    }

    @Bean
    Binding bindingRespuestas(Queue colaRespuestas, TopicExchange exchange) {
        return BindingBuilder.bind(colaRespuestas).to(exchange).with("respuesta.recibida");
    }

    @Bean
    Queue colaComprobantes() {
        return QueueBuilder.durable(COLA_COMPROBANTES).build();
    }

    @Bean
    Binding bindingComprobantes(Queue colaComprobantes, TopicExchange exchange) {
        return BindingBuilder.bind(colaComprobantes).to(exchange).with("comprobante.recibido");
    }

    // Mensajes en JSON (legible en el panel de RabbitMQ y entendible por cualquier lenguaje)
    @Bean
    MessageConverter jsonConverter() {
        var converter = new JacksonJsonMessageConverter();
        // Convierte el JSON al tipo del parámetro del listener, sin depender del nombre
        // de la clase Java del servicio que lo envió (cada microservicio tiene sus propias clases)
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}