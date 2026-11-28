package com.studyanalysis.websocket;

import java.util.HashMap;
import java.util.Map;

/**
 * WebSocket message model used for communication between server and clients.
 */
public class WsMessage {

    public enum Type {
        PROGRESS,
        COMPLETE,
        ERROR,
        PONG
    }

    private String type;
    private String taskId;
    private Map<String, Object> data;

    public WsMessage() {
    }

    public WsMessage(String type, String taskId, Map<String, Object> data) {
        this.type = type;
        this.taskId = taskId;
        this.data = data;
    }

    // --- Static factory methods ---

    public static WsMessage progress(String taskId, Map<String, Object> data) {
        return new WsMessage(Type.PROGRESS.name(), taskId, data);
    }

    public static WsMessage complete(String taskId, Map<String, Object> data) {
        return new WsMessage(Type.COMPLETE.name(), taskId, data);
    }

    public static WsMessage error(String taskId, Map<String, Object> data) {
        return new WsMessage(Type.ERROR.name(), taskId, data);
    }

    public static WsMessage pong() {
        return new WsMessage(Type.PONG.name(), null, null);
    }

    // --- Getters and setters ---

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public Map<String, Object> getData() {
        return data;
    }

    public void setData(Map<String, Object> data) {
        this.data = data;
    }

    @Override
    public String toString() {
        return "WsMessage{type='" + type + "', taskId='" + taskId + "', data=" + data + "}";
    }
}
