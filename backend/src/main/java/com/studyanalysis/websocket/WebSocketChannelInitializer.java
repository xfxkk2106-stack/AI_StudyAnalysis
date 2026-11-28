package com.studyanalysis.websocket;

import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.stream.ChunkedWriteHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Initializes the Netty channel pipeline for WebSocket connections.
 * Configures HTTP codec, WebSocket protocol handler, and application handler.
 */
@Component
public class WebSocketChannelInitializer extends ChannelInitializer<SocketChannel> {

    private static final String WEBSOCKET_PATH = "/ws";
    private static final int MAX_FRAME_LENGTH = 65536;

    @Autowired
    private NettyWebSocketHandler nettyWebSocketHandler;

    @Override
    protected void initChannel(SocketChannel ch) throws Exception {
        ChannelPipeline pipeline = ch.pipeline();

        // HTTP codec for handling HTTP upgrade handshake
        pipeline.addLast(new HttpServerCodec());

        // Aggregates HttpMessage and HttpContents into FullHttpRequest/FullHttpResponse
        pipeline.addLast(new HttpObjectAggregator(MAX_FRAME_LENGTH));

        // Support writing large data chunks
        pipeline.addLast(new ChunkedWriteHandler());

        // Handles WebSocket handshake and control frames (close, ping, pong)
        pipeline.addLast(new WebSocketServerProtocolHandler(WEBSOCKET_PATH));

        // Application-level handler for business logic
        pipeline.addLast(nettyWebSocketHandler);
    }
}
