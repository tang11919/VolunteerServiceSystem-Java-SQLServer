package com.volunteer.dao;

import com.volunteer.db.DBUtil;
import com.volunteer.model.Registration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class RegistrationDao {

    /** 查询某活动的报名名单。 */
    public List<Registration> findByActivity(int activityId) {
        String sql = "SELECT r.RegistrationID, r.ActivityID, r.VolunteerID, r.RegisteredAt, "
                + "v.VolunteerNo, v.Name AS VolunteerName, v.Phone, v.Specialty "
                + "FROM dbo.ActivityRegistrations r "
                + "INNER JOIN dbo.Volunteers v ON v.VolunteerID = r.VolunteerID "
                + "WHERE r.ActivityID = ? "
                + "ORDER BY r.RegisteredAt, r.RegistrationID";

        List<Registration> result = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new BusinessException("查询报名名单失败：" + DBUtil.rootMessage(e), e);
        }
        return result;
    }

    public int countByActivity(int activityId) {
        String sql = "SELECT COUNT(*) FROM dbo.ActivityRegistrations WHERE ActivityID = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new BusinessException("查询报名人数失败：" + DBUtil.rootMessage(e), e);
        }
    }

    /**
     * 报名。使用活动行锁串行化名额检查，数据库插入触发器会再次校验，防止并发超额。
     */
    public void register(int activityId, int volunteerId) {
        if (activityId <= 0 || volunteerId <= 0) {
            throw new BusinessException("请选择活动和志愿者。");
        }

        String lockSql = "SELECT RequiredPeople, RegisteredCount "
                + "FROM dbo.Activities WITH (UPDLOCK, ROWLOCK) WHERE ActivityID = ?";
        String existsSql = "SELECT 1 FROM dbo.ActivityRegistrations "
                + "WHERE ActivityID = ? AND VolunteerID = ?";
        String insertSql = "INSERT INTO dbo.ActivityRegistrations(ActivityID, VolunteerID) VALUES (?, ?)";

        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            int requiredPeople;
            int registeredCount;
            try (PreparedStatement lockPs = conn.prepareStatement(lockSql)) {
                lockPs.setInt(1, activityId);
                try (ResultSet rs = lockPs.executeQuery()) {
                    if (!rs.next()) {
                        throw new BusinessException("活动不存在或已被删除。");
                    }
                    requiredPeople = rs.getInt("RequiredPeople");
                    registeredCount = rs.getInt("RegisteredCount");
                }
            }

            try (PreparedStatement existsPs = conn.prepareStatement(existsSql)) {
                existsPs.setInt(1, activityId);
                existsPs.setInt(2, volunteerId);
                try (ResultSet rs = existsPs.executeQuery()) {
                    if (rs.next()) {
                        throw new BusinessException("该志愿者已报名此活动，请勿重复报名。");
                    }
                }
            }

            if (registeredCount >= requiredPeople) {
                DBUtil.rollbackQuietly(conn);
                throw new BusinessException("名额已满");
            }

            try (PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
                insertPs.setInt(1, activityId);
                insertPs.setInt(2, volunteerId);
                insertPs.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            DBUtil.rollbackQuietly(conn);
            String message = DBUtil.rootMessage(e);
            if (message.contains("名额已满") || e.getErrorCode() == 50010) {
                throw new BusinessException("名额已满", e);
            }
            if (e.getErrorCode() == 2627 || e.getErrorCode() == 2601
                    || message.contains("UQ_Registration_Activity_Volunteer")) {
                throw new BusinessException("该志愿者已报名此活动，请勿重复报名。", e);
            }
            if (message.contains("FK_Registration_")) {
                throw new BusinessException("活动或志愿者不存在，报名失败。", e);
            }
            throw new BusinessException("报名失败：" + message, e);
        } catch (BusinessException e) {
            DBUtil.rollbackQuietly(conn);
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                    // 关闭异常可忽略。
                }
            }
        }
    }

    /** 取消报名；删除触发器会自动核减活动的已报名人数。 */
    public void cancel(int registrationId) {
        String sql = "DELETE FROM dbo.ActivityRegistrations WHERE RegistrationID = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, registrationId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new BusinessException("报名记录不存在或已被取消。");
            }
        } catch (SQLException e) {
            throw new BusinessException("取消报名失败：" + DBUtil.rootMessage(e), e);
        }
    }

    private Registration mapRow(ResultSet rs) throws SQLException {
        Registration registration = new Registration();
        registration.setRegistrationId(rs.getInt("RegistrationID"));
        registration.setActivityId(rs.getInt("ActivityID"));
        registration.setVolunteerId(rs.getInt("VolunteerID"));
        registration.setVolunteerNo(rs.getString("VolunteerNo"));
        registration.setVolunteerName(rs.getString("VolunteerName"));
        registration.setPhone(rs.getString("Phone"));
        registration.setSpecialty(rs.getString("Specialty"));
        Timestamp time = rs.getTimestamp("RegisteredAt");
        if (time != null) {
            registration.setRegisteredAt(time.toLocalDateTime());
        }
        return registration;
    }
}
