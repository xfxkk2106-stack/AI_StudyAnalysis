package com.studyanalysis.websocket;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.util.concurrent.GlobalEventExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Handles incoming WebSocket frames and manages task subscriptions.
 * Clients can subscribe to specific task IDs to receive progress updates.
 */
@Component
public class NettyWebSocketHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    private static final Logger log = LoggerFactory.getLogger(NettyWebSocketHandler.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * All active channels for broadcast.
     */
    private final ChannelGroup allChannels = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);

    /**
     * taskId -> Set of subscribed channels.
     */
    private final ConcurrentHashMap<String, Set<Channel>> taskSubscriptions = new ConcurrentHashMap<>();

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        super.channelActive(ctx);
        allChannels.add(ctx.channel());
        log.info("WebSocket client connected: {}", ctx.channel().remoteAddress());
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame frame) throws Exception {
        String text = frame.text();
        log.debug("Received WebSocket message: {}", text);

        Map<String, Object> message;
        try {
            message = objectMapper.readValue(text, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.warn("Failed to parse WebSocket message: {}", text, e);
            return;
        }

        String action = (String) message.get("action");
        if (action == null) {
            log.warn("WebSocket message missing 'action' field: {}", text);
            return;
        }

        switch (action.toUpperCase()) {
            case "SUBSCRIBE":
                handleSubscribe(ctx.channel(), message);
                break;
            case "PING":
                handlePing(ctx.channel());
                break;
            default:
                log.warn("Unknown WebSocket action: {}", action);
                break;
        }
    }

    private void handleSubscribe(Channel channel, Map<String, Object> message) {
        String taskId = (String) message.get("taskId");
        if (taskId == null || taskId.isEmpty()) {
            log.warn("SUBSCRIBE message missing 'taskId': channel={}", channel.remoteAddress());
            return;
        }

        taskSubscriptions.computeIfAbsent(taskId, k -> new CopyOnWriteArraySet<>()).add(channel);
        log.info("Channel {} subscribed to task {}", channel.remoteAddress(), taskId);
    }

    private void handlePing(Channel channel) {
        WsMessage pong = WsMessage.pong();
        try {
            String json = objectMapper.writeValueAsString(pong);
            channel.writeAndFlush(new TextWebSocketFrame(json));
        } catch (Exception e) {
            log.error("Failed to send PONG to channel {}", channel.remoteAddress(), e);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        super.channelInactive(ctx);
        Channel channel = ctx.channel();
        log.info("WebSocket client disconnected: {}", channel.remoteAddress());
        cleanupSubscriptions(channel);
        allChannels.remove(channel);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        log.error("WebSocket handler error for channel {}", ctx.channel().remoteAddress(), cause);
        cleanupSubscriptions(ctx.channel());
        ctx.close();
    }

    /**
     * Remove a channel from all task subscriptions.
     */
    private void cleanupSubscriptions(Channel channel) {
        taskSubscriptions.forEach((taskId, channels) -> {
            if (channels.remove(channel)) {
                log.debug("Removed channel {} from task {} subscription", channel.remoteAddress(), taskId);
            }
        });
        // Remove empty task entries
        taskSubscriptions.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }

    /**
     * Get the set of channels subscribed to a given task.
     */
    Set<Channel> getSubscribedChannels(String taskId) {
        return taskSubscriptions.getOrDefault(taskId, Set.of());
    }

    /**
     * Get all active channels.
     */
    ChannelGroup getAllChannels() {
        return allChannels;
    }
}
