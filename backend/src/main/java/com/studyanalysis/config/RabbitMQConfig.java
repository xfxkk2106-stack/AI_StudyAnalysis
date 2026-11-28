package com.studyanalysis.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    public static final String EXCHANGE_NAME = "analysis.exchange";
    public static final String QUEUE_NAME = "analysis.task.queue";
    public static final String ROUTING_KEY = "analysis.task.submit";
    public static final String DLX_EXCHANGE = "analysis.dlx.exchange";
    public static final String DLQ_NAME = "analysis.task.dlq";
    public static final String DLQ_ROUTING_KEY = "analysis.task.dead";

    @Bean
    public TopicExchange analysisExchange() {
        return ExchangeBuilder.topicExchange(EXCHANGE_NAME).durable(true).build();
    }

    @Bean
    public TopicExchange dlxExchange() {
        return ExchangeBuilder.topicExchange(DLX_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue analysisQueue() {
        return QueueBuilder.durable(QUEUE_NAME)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(DLQ_NAME).build();
    }

    @Bean
    public Binding analysisBinding(Queue analysisQueue, TopicExchange analysisExchange) {
        return BindingBuilder.bind(analysisQueue).to(analysisExchange).with(ROUTING_KEY);
    }

    @Bean
    public Binding dlqBinding(Queue deadLetterQueue, TopicExchange dlxExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(dlxExchange).with(DLQ_ROUTING_KEY);
    }
}
