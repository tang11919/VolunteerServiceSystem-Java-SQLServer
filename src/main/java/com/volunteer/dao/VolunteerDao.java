package com.volunteer.dao;

import com.volunteer.db.DBUtil;
import com.volunteer.model.Volunteer;
import com.volunteer.util.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class VolunteerDao {

    public List<Volunteer> findAll(String keyword) {
        StringBuilder sql = new StringBuilder(
                "SELECT VolunteerID, VolunteerNo, Name, Phone, Specialty "
                        + "FROM dbo.Volunteers WHERE 1=1");
        String search = keyword == null ? "" : keyword.trim();
        if (!search.isEmpty()) {
            sql.append(" AND (VolunteerNo LIKE ? OR Name LIKE ? OR Phone LIKE ? OR Specialty LIKE ?)");
        }
        sql.append(" ORDER BY VolunteerNo");

        List<Volunteer> result = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (!search.isEmpty()) {
                String like = "%" + search + "%";
                for (int i = 1; i <= 4; i++) {
                    ps.setString(i, like);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new BusinessException("查询志愿者失败：" + DBUtil.rootMessage(e), e);
        }
        return result;
    }

    public Volunteer findById(int volunteerId) {
        String sql = "SELECT VolunteerID, VolunteerNo, Name, Phone, Specialty "
                + "FROM dbo.Volunteers WHERE VolunteerID = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, volunteerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new BusinessException("查询志愿者失败：" + DBUtil.rootMessage(e), e);
        }
    }

    public void insert(Volunteer volunteer) {
        validate(volunteer);
        String sql = "INSERT INTO dbo.Volunteers(VolunteerNo, Name, Phone, Specialty) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, volunteer);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    volunteer.setVolunteerId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw translateWriteError(e, "新增志愿者");
        }
    }

    public void update(Volunteer volunteer) {
        if (volunteer.getVolunteerId() <= 0) {
            throw new BusinessException("请先选择要修改的志愿者。");
        }
        validate(volunteer);
        String sql = "UPDATE dbo.Volunteers SET VolunteerNo = ?, Name = ?, Phone = ?, "
                + "Specialty = ?, UpdatedAt = SYSDATETIME() WHERE VolunteerID = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, volunteer);
            ps.setInt(5, volunteer.getVolunteerId());
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new BusinessException("该志愿者可能已被删除，修改未生效。");
            }
        } catch (SQLException e) {
            throw translateWriteError(e, "修改志愿者");
        }
    }

    public void delete(int volunteerId) {
        String sql = "DELETE FROM dbo.Volunteers WHERE VolunteerID = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, volunteerId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new BusinessException("该志愿者不存在或已被删除。");
            }
        } catch (SQLException e) {
            throw new BusinessException("删除志愿者失败：" + DBUtil.rootMessage(e), e);
        }
    }

    private void validate(Volunteer volunteer) {
        if (volunteer == null) {
            throw new BusinessException("志愿者信息不能为空。");
        }
        volunteer.setVolunteerNo(ValidationUtil.required(volunteer.getVolunteerNo(), "志愿者编号"));
        volunteer.setName(ValidationUtil.required(volunteer.getName(), "姓名"));
        ValidationUtil.validatePhone(volunteer.getPhone());
        volunteer.setPhone(volunteer.getPhone().trim());
        if (volunteer.getSpecialty() == null || volunteer.getSpecialty().trim().isEmpty()) {
            volunteer.setSpecialty(null);
        } else {
            volunteer.setSpecialty(volunteer.getSpecialty().trim());
        }
    }

    private void bind(PreparedStatement ps, Volunteer volunteer) throws SQLException {
        ps.setString(1, volunteer.getVolunteerNo());
        ps.setString(2, volunteer.getName());
        ps.setString(3, volunteer.getPhone());
        if (volunteer.getSpecialty() == null) {
            ps.setNull(4, java.sql.Types.NVARCHAR);
        } else {
            ps.setString(4, volunteer.getSpecialty());
        }
    }

    private Volunteer mapRow(ResultSet rs) throws SQLException {
        Volunteer volunteer = new Volunteer();
        volunteer.setVolunteerId(rs.getInt("VolunteerID"));
        volunteer.setVolunteerNo(rs.getString("VolunteerNo"));
        volunteer.setName(rs.getString("Name"));
        volunteer.setPhone(rs.getString("Phone"));
        volunteer.setSpecialty(rs.getString("Specialty"));
        return volunteer;
    }

    private BusinessException translateWriteError(SQLException e, String action) {
        String message = DBUtil.rootMessage(e);
        if (e.getErrorCode() == 2627 || e.getErrorCode() == 2601
                || message.contains("UQ_Volunteers_VolunteerNo")
                || message.contains("重复键")) {
            return new BusinessException("志愿者编号已存在，请更换编号。", e);
        }
        return new BusinessException(action + "失败：" + message, e);
    }
}
