package com.volunteer.dao;

import com.volunteer.db.DBUtil;
import com.volunteer.model.Activity;
import com.volunteer.util.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ActivityDao {

    public List<Activity> findAll(String keyword) {
        StringBuilder sql = new StringBuilder(
                "SELECT ActivityID, Theme, StartTime, Location, RequiredPeople, RegisteredCount "
                        + "FROM dbo.Activities WHERE 1=1");
        String search = keyword == null ? "" : keyword.trim();
        if (!search.isEmpty()) {
            sql.append(" AND (Theme LIKE ? OR Location LIKE ?)");
        }
        sql.append(" ORDER BY StartTime DESC, ActivityID DESC");

        List<Activity> result = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (!search.isEmpty()) {
                String like = "%" + search + "%";
                ps.setString(1, like);
                ps.setString(2, like);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new BusinessException("查询活动失败：" + DBUtil.rootMessage(e), e);
        }
        return result;
    }

    public Activity findById(int activityId) {
        String sql = "SELECT ActivityID, Theme, StartTime, Location, RequiredPeople, RegisteredCount "
                + "FROM dbo.Activities WHERE ActivityID = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new BusinessException("查询活动失败：" + DBUtil.rootMessage(e), e);
        }
    }

    public void insert(Activity activity) {
        validate(activity, false);
        String sql = "INSERT INTO dbo.Activities(Theme, StartTime, Location, RequiredPeople) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindWriteFields(ps, activity);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    activity.setActivityId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw translateError(e, "发布活动");
        }
    }

    public void update(Activity activity) {
        if (activity.getActivityId() <= 0) {
            throw new BusinessException("请先选择要修改的活动。");
        }
        validate(activity, true);

        String lockSql = "SELECT RegisteredCount FROM dbo.Activities WITH (UPDLOCK, ROWLOCK) "
                + "WHERE ActivityID = ?";
        String updateSql = "UPDATE dbo.Activities SET Theme = ?, StartTime = ?, Location = ?, "
                + "RequiredPeople = ?, UpdatedAt = SYSDATETIME() WHERE ActivityID = ?";

        Connection conn = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            int registeredCount;
            try (PreparedStatement lockPs = conn.prepareStatement(lockSql)) {
                lockPs.setInt(1, activity.getActivityId());
                try (ResultSet rs = lockPs.executeQuery()) {
                    if (!rs.next()) {
                        throw new BusinessException("活动不存在或已被删除。");
                    }
                    registeredCount = rs.getInt("RegisteredCount");
                }
            }

            if (activity.getRequiredPeople() < registeredCount) {
                throw new BusinessException("所需人数不能小于当前已报名人数（" + registeredCount + " 人）。");
            }

            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setString(1, activity.getTheme());
                ps.setTimestamp(2, Timestamp.valueOf(activity.getStartTime()));
                ps.setString(3, activity.getLocation());
                ps.setInt(4, activity.getRequiredPeople());
                ps.setInt(5, activity.getActivityId());
                int rows = ps.executeUpdate();
                if (rows == 0) {
                    throw new BusinessException("活动不存在或已被删除。");
                }
            }

            conn.commit();
        } catch (SQLException e) {
            DBUtil.rollbackQuietly(conn);
            throw translateError(e, "修改活动");
        } catch (BusinessException e) {
            DBUtil.rollbackQuietly(conn);
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                    // 关闭连接异常可忽略。
                }
            }
        }
    }

    public void delete(int activityId) {
        String sql = "DELETE FROM dbo.Activities WHERE ActivityID = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new BusinessException("活动不存在或已被删除。");
            }
        } catch (SQLException e) {
            throw new BusinessException("删除活动失败：" + DBUtil.rootMessage(e), e);
        }
    }

    private void validate(Activity activity, boolean updating) {
        if (activity == null) {
            throw new BusinessException("活动信息不能为空。");
        }
        activity.setTheme(ValidationUtil.required(activity.getTheme(), "活动主题"));
        activity.setLocation(ValidationUtil.required(activity.getLocation(), "活动地点"));
        if (activity.getStartTime() == null) {
            throw new BusinessException("活动时间不能为空。");
        }
        if (activity.getStartTime().toLocalDate().isBefore(LocalDate.now())) {
            throw new BusinessException("活动时间不能早于当前日期。");
        }
        if (activity.getRequiredPeople() <= 0) {
            throw new BusinessException("所需人数必须是大于 0 的整数。");
        }
    }

    private void bindWriteFields(PreparedStatement ps, Activity activity) throws SQLException {
        ps.setString(1, activity.getTheme());
        ps.setTimestamp(2, Timestamp.valueOf(activity.getStartTime()));
        ps.setString(3, activity.getLocation());
        ps.setInt(4, activity.getRequiredPeople());
    }

    private Activity mapRow(ResultSet rs) throws SQLException {
        Activity activity = new Activity();
        activity.setActivityId(rs.getInt("ActivityID"));
        activity.setTheme(rs.getString("Theme"));
        Timestamp time = rs.getTimestamp("StartTime");
        if (time != null) {
            activity.setStartTime(time.toLocalDateTime());
        }
        activity.setLocation(rs.getString("Location"));
        activity.setRequiredPeople(rs.getInt("RequiredPeople"));
        activity.setRegisteredCount(rs.getInt("RegisteredCount"));
        return activity;
    }

    private BusinessException translateError(SQLException e, String action) {
        String message = DBUtil.rootMessage(e);
        if (message.contains("活动时间不能早于当前日期")) {
            return new BusinessException("活动时间不能早于当前日期。", e);
        }
        if (message.contains("不能小于已报名人数") || message.contains("CK_Activities")) {
            return new BusinessException("所需人数不能小于当前已报名人数。", e);
        }
        return new BusinessException(action + "失败：" + message, e);
    }
}
