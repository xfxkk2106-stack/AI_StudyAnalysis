package com.studyanalysis.mq;

import com.rabbitmq.client.Channel;
import com.studyanalysis.config.RabbitMQConfig;
import com.studyanalysis.service.AnalysisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class AnalysisTaskConsumer {

    private final AnalysisService analysisService;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void handleTask(AnalysisTaskMessage message, Channel channel,
                           @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        String taskId = message.getTaskId();
        log.info("收到分析任务消息, taskId: {}", taskId);

        try {
            analysisService.analyzeSync(taskId);
            channel.basicAck(deliveryTag, false);
            log.info("分析任务处理完成并确认, taskId: {}", taskId);
        } catch (Exception e) {
            log.error("分析任务处理失败, taskId: {}", taskId, e);
            try {
                channel.basicNack(deliveryTag, false, false);
            } catch (IOException ioException) {
                log.error("Nack失败, taskId: {}", taskId, ioException);
            }
        }
    }
}
