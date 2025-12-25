package com.richqi.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import com.richqi.chat.entity.UserChatSession;
import com.richqi.chat.repository.UserChatSessionRepository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 聊天会话服务类
 */
@Service
public class ChatSessionService {

    private final UserChatSessionRepository userChatSessionRepository;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public ChatSessionService(UserChatSessionRepository userChatSessionRepository, JdbcTemplate jdbcTemplate) {
        this.userChatSessionRepository = userChatSessionRepository;
        this.jdbcTemplate = jdbcTemplate;
    }
    

    /**
     * 获取会话消息列表
     * @param sessionId 会话ID
     * @return 消息列表
     */
    public List<Map<String, Object>> getMessageList(String sessionId) {
        String sql = "SELECT * FROM chat_messages " +
                "WHERE session_id = ? " +
                "ORDER BY created_time ASC";
        
        return jdbcTemplate.query(sql, new Object[]{sessionId}, (rs, rowNum) -> {
            Map<String, Object> message = new HashMap<>();
            message.put("id", rs.getLong("id"));
            message.put("type", rs.getString("message_type"));
            message.put("createdAt", rs.getObject("created_time", LocalDateTime.class));
            
            // 解析存储的JSON内容
            String contentJson = rs.getString("content");
            try {
                Object content = new ObjectMapper().readValue(contentJson, Object.class);
                message.put("content", content);
            } catch (Exception e) {
                message.put("content", contentJson);
            }
            
            return message;
        });
    }

    /**
     * 分页查询用户会话列表
     * @param userId 用户ID
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param isAsc 排序方式
     * @param orderByColumn 排序列
     * @return 分页结果
     */
    public Map<String, Object> getSessionListWithPagination(Long userId, int pageNum, int pageSize, String isAsc, String orderByColumn) {
        // 查询总数
        int total = userChatSessionRepository.countByUserId(userId);
        
        // 查询分页数据
        List<UserChatSession> sessions = userChatSessionRepository.findByUserIdWithPagination(userId, pageNum, pageSize, isAsc, orderByColumn);
        
        // 构建分页结果
        Map<String, Object> pageData = new HashMap<>();
        pageData.put("rows", sessions);
        pageData.put("total", total);
        
        return pageData;
    }

    /**
     * 根据会话ID查询会话详情
     * @param sessionId 会话ID
     * @return 会话详情
     */
    public Map<String, Object> getSessionById(String sessionId) {
        String sql = "SELECT * FROM user_chat_sessions WHERE session_id = ?";
        
        return jdbcTemplate.queryForMap(sql, sessionId);
    }

    /**
     * 删除指定会话
     * @param sessionId 会话ID
     */
    public void deleteSession(String sessionId) {
        // 先删除会话关联的消息
        jdbcTemplate.update("DELETE FROM chat_messages WHERE session_id = ?", sessionId);
        // 再删除会话本身
        jdbcTemplate.update("DELETE FROM user_chat_sessions WHERE session_id = ?", sessionId);
    }

    /**
     * 创建新会话
     * @param sessionTitle 会话标题
     * @param userId 用户ID
     * @return 创建的会话信息
     */
    /**
     * 更新会话标题
     * @param sessionId 会话ID
     * @param sessionTitle 新会话标题
     * @return 更新后的会话信息
     */
    public Map<String, Object> updateSession(String sessionId, String sessionTitle) {
        LocalDateTime now = LocalDateTime.now();
        
        try {
            jdbcTemplate.update(
                "UPDATE user_chat_sessions SET session_name = ?, updated_time = ? WHERE session_id = ?",
                sessionTitle, now, sessionId
            );
        } catch (Exception e) {
            throw new RuntimeException("更新会话失败: " + e.getMessage());
        }
        
        Map<String, Object> session = new HashMap<>();
        session.put("sessionId", sessionId);
        session.put("sessionTitle", sessionTitle);
        session.put("updatedAt", now);
        
        return session;
    }

    /**
     * 保存消息到数据库
     * @param sessionId 会话ID
     * @param userId 用户ID
     * @param messageType 角色(user/assistant)
     * @param content 消息内容
     */
    // 跟踪会话的最后用户消息
    private final Map<String, String> pendingUserMessages = new ConcurrentHashMap<>();

    public void saveMessage(String sessionId, Integer userId, String messageType, String content) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusMonths(1);
        
        try {
            if ("user".equalsIgnoreCase(messageType)) {
                // 暂存用户消息，等待AI回复，不立即入库
                pendingUserMessages.put(sessionId, content);
                return;
            }

            // 视为AI回复，将用户消息与AI回复合并写入
            ObjectMapper mapper = new ObjectMapper();
            String formattedContent;

                // 组合 [USER, AI]
                Map<String, Object> userObj = new HashMap<>();
                List<Map<String, Object>> contents = new java.util.ArrayList<>();
                Map<String, Object> userText = new HashMap<>();
                userText.put("text", content);
                userText.put("type", "TEXT");
                contents.add(userText);
                userObj.put("contents", contents);
                userObj.put("type", "USER");

                Map<String, Object> aiObj = new HashMap<>();
                aiObj.put("text", content);
                aiObj.put("type", "AI");

                List<Object> conversation = new java.util.ArrayList<>();
                conversation.add(userObj);
                conversation.add(aiObj);

                formattedContent = mapper.writeValueAsString(conversation);

                jdbcTemplate.update(
                        "INSERT INTO chat_messages (session_id, message_type, content, sequence_number, created_time, expires_time) VALUES (?, ?, ?, ?, ?, ?)",
                        sessionId,
                        "AI",
                        formattedContent,
                        0,
                        now,
                        expiresAt
                );

        } catch (Exception e) {
            throw new RuntimeException("保存消息失败: " + e.getMessage());
        }
    }

    /**
     * 保存完整的对话历史（用户消息 + AI回复）
     * @param sessionId 会话ID
     * @param userId 用户ID
     * @param userMessage 用户消息
     * @param aiResponse AI回复
     */
    public void saveMessage(String sessionId, Integer userId, String messageType, String userMessage, String aiResponse) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusMonths(1);
        
        try {
            ObjectMapper mapper = new ObjectMapper();
            
            // 组合 [USER, AI]
            Map<String, Object> userObj = new HashMap<>();
            List<Map<String, Object>> contents = new java.util.ArrayList<>();
            Map<String, Object> userText = new HashMap<>();
            userText.put("text", userMessage);
            userText.put("type", "TEXT");
            contents.add(userText);
            userObj.put("contents", contents);
            userObj.put("type", "USER");

            Map<String, Object> aiObj = new HashMap<>();
            aiObj.put("text", aiResponse);
            aiObj.put("type", "AI");

            List<Object> conversation = new java.util.ArrayList<>();
            conversation.add(userObj);
            conversation.add(aiObj);

            String formattedContent = mapper.writeValueAsString(conversation);

            jdbcTemplate.update(
                    "INSERT INTO chat_messages (session_id, message_type, content, sequence_number, created_time, expires_time) VALUES (?, ?, ?, ?, ?, ?)",
                    sessionId,
                    "AI",
                    formattedContent,
                    0,
                    now,
                    expiresAt
            );
        } catch (Exception e) {
            throw new RuntimeException("保存消息失败: " + e.getMessage());
        }
    }

    public Map<String, Object> createSession(String sessionTitle, Long userId,String sessionId) {
        //String sessionId = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();
        
        try {
            jdbcTemplate.update(
                "INSERT INTO user_chat_sessions (session_id, user_id, session_name, created_time, updated_time) VALUES (?, ?, ?, ?, ?)",
                sessionId, userId, sessionTitle, now, now
            );
        } catch (Exception e) {
            throw new RuntimeException("创建会话失败: " + e.getMessage());
        }
        
        Map<String, Object> session = new HashMap<>();
        session.put("sessionId", sessionId);
        session.put("userId", userId);
        session.put("sessionTitle", sessionTitle);
        session.put("createdAt", now);
        session.put("updatedAt", now);
        
        return session;
    }
}