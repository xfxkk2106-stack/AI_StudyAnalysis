package com.studyanalysis.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.util.Set;

/**
 * Netty-based WebSocket server that runs alongside the Spring Boot application.
 * Listens on a separate port and provides methods to push messages to subscribed clients.
 */
@Component
public class NettyWebSocketServer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(NettyWebSocketServer.class);

    @Value("${websocket.port:8081}")
    private int port;

    @Autowired
    private WebSocketChannelInitializer channelInitializer;

    @Autowired
    private NettyWebSocketHandler webSocketHandler;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;

    @Override
    public void run(String... args) throws Exception {
        start();
    }

    /**
     * Start the Netty WebSocket server.
     */
    public void start() throws InterruptedException {
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup();

        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .option(ChannelOption.SO_BACKLOG, 128)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childOption(ChannelOption.TCP_NODELAY, true)
                    .childHandler(channelInitializer);

            ChannelFuture future = bootstrap.bind(port).sync();
            serverChannel = future.channel();
            log.info("Netty WebSocket server started on port {}", port);
        } catch (InterruptedException e) {
            log.error("Failed to start Netty WebSocket server", e);
            shutdown();
            throw e;
        }
    }

    /**
     * Send a message to all clients subscribed to a specific task.
     *
     * @param taskId  the task identifier
     * @param message the WebSocket message to send
     */
    public void sendToTask(String taskId, WsMessage message) {
        Set<Channel> channels = webSocketHandler.getSubscribedChannels(taskId);
        if (channels.isEmpty()) {
            log.debug("No subscribers for task {}", taskId);
            return;
        }

        String json;
        try {
            json = objectMapper.writeValueAsString(message);
        } catch (Exception e) {
            log.error("Failed to serialize WsMessage for task {}", taskId, e);
            return;
        }

        TextWebSocketFrame frame = new TextWebSocketFrame(json);
        for (Channel channel : channels) {
            if (channel.isActive()) {
                channel.writeAndFlush(frame.retain());
            }
        }
        log.debug("Sent message to {} subscribers for task {}", channels.size(), taskId);
    }

    /**
     * Broadcast a message to all connected clients.
     *
     * @param message the WebSocket message to broadcast
     */
    public void broadcast(WsMessage message) {
        String json;
        try {
            json = objectMapper.writeValueAsString(message);
        } catch (Exception e) {
            log.error("Failed to serialize WsMessage for broadcast", e);
            return;
        }

        webSocketHandler.getAllChannels().writeAndFlush(new TextWebSocketFrame(json));
        log.debug("Broadcast message to all connected clients");
    }

    /**
     * Gracefully shut down the Netty server and release resources.
     */
    @PreDestroy
    public void shutdown() {
        log.info("Shutting down Netty WebSocket server...");
        try {
            if (serverChannel != null) {
                serverChannel.close().sync();
            }
        } catch (InterruptedException e) {
            log.error("Error closing server channel", e);
            Thread.currentThread().interrupt();
        } finally {
            if (bossGroup != null) {
                bossGroup.shutdownGracefully();
            }
            if (workerGroup != null) {
                workerGroup.shutdownGracefully();
            }
            log.info("Netty WebSocket server shut down complete");
        }
    }
}
