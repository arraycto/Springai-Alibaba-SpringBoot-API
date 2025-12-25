package com.richqi.chat.repository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import com.richqi.chat.entity.UserChatSession;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户聊天会话数据访问层
 */
@Repository
public class UserChatSessionRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 分页查询用户会话列表
     * @param userId 用户ID
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param isAsc 排序方式
     * @param orderByColumn 排序列
     * @return 会话列表
     */
    public List<UserChatSession> findByUserIdWithPagination(Long userId, int pageNum, int pageSize, String isAsc, String orderByColumn) {
        // 转换排序列名
        String dbOrderColumn = convertOrderByColumn(orderByColumn);
        
        // 计算偏移量
        int offset = (pageNum - 1) * pageSize;
        
        // SQL查询，关联查询最后一条消息
        String sql = "SELECT s.*, m.content as last_message, m.created_time as last_message_time " +
                "FROM user_chat_sessions s " +
                "LEFT JOIN (SELECT session_id, content, created_time, " +
                "           ROW_NUMBER() OVER (PARTITION BY session_id ORDER BY created_time DESC) as rn " +
                "           FROM chat_messages) m " +
                "ON s.session_id = m.session_id AND m.rn = 1 " +
                "WHERE s.user_id = ? " +
                "ORDER BY s." + dbOrderColumn + " " + (isAsc.equalsIgnoreCase("asc") ? "ASC" : "DESC") + " " +
                "LIMIT ? OFFSET ?";
        
        return jdbcTemplate.query(sql, new Object[]{userId, pageSize, offset}, new UserChatSessionRowMapper());
    }

    /**
     * 获取用户会话总数
     * @param userId 用户ID
     * @return 会话总数
     */
    public int countByUserId(Long userId) {
        String sql = "SELECT COUNT(*) FROM user_chat_sessions WHERE user_id = ?";
        return jdbcTemplate.queryForObject(sql, new Object[]{userId}, Integer.class);
    }

    /**
     * 转换排序列名
     * @param orderByColumn 前端传入的排序列名
     * @return 数据库中的列名
     */
    private String convertOrderByColumn(String orderByColumn) {
        switch (orderByColumn) {
            case "createTime":
                return "created_time";
            case "updateTime":
                return "updated_time";
            default:
                return "updated_time"; // 默认按更新时间排序
        }
    }

    /**
     * UserChatSession行映射器
     */
    private static class UserChatSessionRowMapper implements RowMapper<UserChatSession> {
        @Override
        public UserChatSession mapRow(ResultSet rs, int rowNum) throws SQLException {
            UserChatSession session = new UserChatSession();
            session.setId(rs.getLong("id"));
            session.setUserId(rs.getLong("user_id"));
            session.setSessionId(rs.getString("session_id"));
            session.setSessionName(rs.getString("session_name"));
            session.setCreatedAt(rs.getObject("created_time", LocalDateTime.class));
            session.setUpdatedAt(rs.getObject("updated_time", LocalDateTime.class));
            
            // 可能为null的字段
            try {
                session.setLastMessage(rs.getString("last_message"));
                session.setLastMessageTime(rs.getObject("last_message_time", LocalDateTime.class));
            } catch (SQLException e) {
                // 忽略异常，这些字段可能不存在
            }
            
            return session;
        }
    }
}