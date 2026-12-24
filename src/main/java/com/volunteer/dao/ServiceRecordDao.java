package com.volunteer.dao;

import com.volunteer.db.DBUtil;
import com.volunteer.model.ServiceRecord;
import com.volunteer.util.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ServiceRecordDao {

    public List<ServiceRecord> findAll() {
        String sql = "SELECT s.RecordID, s.ActivityID, s.VolunteerID, s.ServiceHours, "
                + "s.PerformanceEvaluation, s.RecordedAt, "
                + "v.VolunteerNo, v.Name AS VolunteerName, a.Theme AS ActivityTheme "
                + "FROM dbo.ServiceRecords s "
                + "INNER JOIN dbo.Volunteers v ON v.VolunteerID = s.VolunteerID "
                + "INNER JOIN dbo.Activities a ON a.ActivityID = s.ActivityID "
                + "ORDER BY s.RecordedAt DESC, s.RecordID DESC";

        List<ServiceRecord> result = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new BusinessException("查询服务记录失败：" + DBUtil.rootMessage(e), e);
        }
        return result;
    }

    public void insert(ServiceRecord record) {
        validate(record);
        String sql = "INSERT INTO dbo.ServiceRecords"
                + "(ActivityID, VolunteerID, ServiceHours, PerformanceEvaluation) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, record);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    record.setRecordId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw translateError(e, "新增服务记录");
        }
    }

    public void update(ServiceRecord record) {
        if (record.getRecordId() <= 0) {
            throw new BusinessException("请先选择要修改的服务记录。");
        }
        validate(record);
        String sql = "UPDATE dbo.ServiceRecords SET ActivityID = ?, VolunteerID = ?, "
                + "ServiceHours = ?, PerformanceEvaluation = ? WHERE RecordID = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, record);
            ps.setInt(5, record.getRecordId());
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new BusinessException("服务记录不存在或已被删除。");
            }
        } catch (SQLException e) {
            throw translateError(e, "修改服务记录");
        }
    }

    public void delete(int recordId) {
        String sql = "DELETE FROM dbo.ServiceRecords WHERE RecordID = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recordId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new BusinessException("服务记录不存在或已被删除。");
            }
        } catch (SQLException e) {
            throw new BusinessException("删除服务记录失败：" + DBUtil.rootMessage(e), e);
        }
    }

    private void validate(ServiceRecord record) {
        if (record == null) {
            throw new BusinessException("服务记录不能为空。");
        }
        if (record.getVolunteerId() <= 0) {
            throw new BusinessException("请选择志愿者。");
        }
        if (record.getActivityId() <= 0) {
            throw new BusinessException("请选择活动。");
        }
        if (record.getServiceHours() == null) {
            throw new BusinessException("服务时长不能为空。");
        }
        if (record.getServiceHours().compareTo(new java.math.BigDecimal("0.5")) < 0) {
            throw new BusinessException("服务时长至少为 0.5 小时。");
        }
        String evaluation = ValidationUtil.required(
                record.getPerformanceEvaluation(), "表现评价");
        if (evaluation.length() > 500) {
            throw new BusinessException("表现评价不能超过 500 个字符。");
        }
        record.setPerformanceEvaluation(evaluation);
    }

    private void bind(PreparedStatement ps, ServiceRecord record) throws SQLException {
        ps.setInt(1, record.getActivityId());
        ps.setInt(2, record.getVolunteerId());
        ps.setBigDecimal(3, record.getServiceHours());
        ps.setString(4, record.getPerformanceEvaluation());
    }

    private ServiceRecord mapRow(ResultSet rs) throws SQLException {
        ServiceRecord record = new ServiceRecord();
        record.setRecordId(rs.getInt("RecordID"));
        record.setActivityId(rs.getInt("ActivityID"));
        record.setVolunteerId(rs.getInt("VolunteerID"));
        record.setVolunteerNo(rs.getString("VolunteerNo"));
        record.setVolunteerName(rs.getString("VolunteerName"));
        record.setActivityTheme(rs.getString("ActivityTheme"));
        record.setServiceHours(rs.getBigDecimal("ServiceHours"));
        record.setPerformanceEvaluation(rs.getString("PerformanceEvaluation"));
        Timestamp time = rs.getTimestamp("RecordedAt");
        if (time != null) {
            record.setRecordedAt(time.toLocalDateTime());
        }
        return record;
    }

    private BusinessException translateError(SQLException e, String action) {
        String message = DBUtil.rootMessage(e);
        if (message.contains("CK_ServiceRecords_Hours") || message.contains("服务时长")) {
            return new BusinessException("服务时长至少为 0.5 小时。", e);
        }
        if (message.contains("FK_ServiceRecord_")) {
            return new BusinessException("所选志愿者或活动不存在。", e);
        }
        if (e.getSQLState() != null && e.getSQLState().startsWith("23")) {
            return new BusinessException("数据校验未通过，请检查志愿者、活动和服务时长。", e);
        }
        return new BusinessException(action + "失败：" + message, e);
    }
}
