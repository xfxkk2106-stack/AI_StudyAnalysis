package com.studyanalysis.mq;

import com.studyanalysis.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class AnalysisTaskProducer {

    private final RabbitTemplate rabbitTemplate;

    public void sendTask(String taskId) {
        AnalysisTaskMessage message = new AnalysisTaskMessage(taskId, LocalDateTime.now());
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE_NAME,
                    RabbitMQConfig.ROUTING_KEY,
                    message,
                    msg -> {
                        msg.getMessageProperties().setContentType("application/json");
                        msg.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                        return msg;
                    }
            );
            log.info("分析任务消息已发送到MQ, taskId: {}", taskId);
        } catch (Exception e) {
            log.error("发送分析任务消息失败, taskId: {}", taskId, e);
            throw e;
        }
    }
}
