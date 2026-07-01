package com.demo.comicdrama.websocket;

import cn.hutool.json.JSONUtil;
import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ServerEndpoint("/ws/progress/{projectId}")
public class ProgressWebSocket {

    private static final Map<String, Map<String, Session>> projectSessions = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session, @PathParam("projectId") String projectId) {
        projectSessions.computeIfAbsent(projectId, k -> new ConcurrentHashMap<>())
                .put(session.getId(), session);
    }

    @OnClose
    public void onClose(Session session, @PathParam("projectId") String projectId) {
        Map<String, Session> sessions = projectSessions.get(projectId);
        if (sessions != null) {
            sessions.remove(session.getId());
            if (sessions.isEmpty()) {
                projectSessions.remove(projectId);
            }
        }
    }

    @OnError
    public void onError(Session session, @PathParam("projectId") String projectId, Throwable error) {
        Map<String, Session> sessions = projectSessions.get(projectId);
        if (sessions != null) {
            sessions.remove(session.getId());
            if (sessions.isEmpty()) {
                projectSessions.remove(projectId);
            }
        }
    }

    public static void broadcast(String projectId, Object message) {
        String projectIdStr = String.valueOf(projectId);
        Map<String, Session> sessions = projectSessions.get(projectIdStr);
        if (sessions != null) {
            String json = message instanceof String ? (String) message : JSONUtil.toJsonStr(message);
            for (Session session : sessions.values()) {
                if (session.isOpen()) {
                    try {
                        session.getBasicRemote().sendText(json);
                    } catch (IOException e) {
                        // ignore send error
                    }
                }
            }
        }
    }
}
