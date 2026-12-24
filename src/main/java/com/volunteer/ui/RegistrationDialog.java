package com.volunteer.ui;

import com.volunteer.dao.ActivityDao;
import com.volunteer.dao.BusinessException;
import com.volunteer.dao.RegistrationDao;
import com.volunteer.dao.VolunteerDao;
import com.volunteer.model.Activity;
import com.volunteer.model.Registration;
import com.volunteer.model.Volunteer;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 单个活动的报名统计、报名和取消报名窗口。 */
class RegistrationDialog extends JDialog {

    private final ActivityDao activityDao = new ActivityDao();
    private final RegistrationDao registrationDao = new RegistrationDao();
    private final VolunteerDao volunteerDao = new VolunteerDao();

    private final Activity activity;
    private final Runnable dataChangedCallback;

    private final JLabel statsLabel = new JLabel(" ");
    private final DefaultTableModel tableModel = SwingUtil.readOnlyTableModel(
            "报名ID", "志愿者ID", "编号", "姓名", "联系方式", "特长", "报名时间");
    private final JTable table = new JTable(tableModel);

    private Activity latestActivity;
    private List<Registration> registrations;

    RegistrationDialog(Frame owner, Activity activity, Runnable dataChangedCallback) {
        super(owner, "报名统计 - " + activity.getTheme(), true);
        this.activity = activity;
        this.dataChangedCallback = dataChangedCallback;

        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        statsLabel.setBorder(BorderFactory.createEmptyBorder(2, 2, 8, 2));
        add(statsLabel, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(26);
        SwingUtil.hideColumn(table, 0);
        SwingUtil.hideColumn(table, 1);
        SwingUtil.setColumnWidths(table, 80, 90, 110, 170, 150);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton registerButton = new JButton("为志愿者报名");
        JButton cancelButton = new JButton("取消报名");
        JButton closeButton = new JButton("关闭");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        buttons.add(registerButton);
        buttons.add(cancelButton);
        buttons.add(closeButton);
        add(buttons, BorderLayout.SOUTH);

        registerButton.addActionListener(e -> registerVolunteer());
        cancelButton.addActionListener(e -> cancelRegistration());
        closeButton.addActionListener(e -> dispose());

        setSize(820, 460);
        setLocationRelativeTo(owner);

        reload();
    }

    private void reload() {
        try {
            latestActivity = activityDao.findById(activity.getActivityId());
            if (latestActivity == null) {
                dispose();
                return;
            }

            registrations = registrationDao.findByActivity(activity.getActivityId());
            tableModel.setRowCount(0);
            for (Registration registration : registrations) {
                tableModel.addRow(new Object[]{
                        registration.getRegistrationId(),
                        registration.getVolunteerId(),
                        registration.getVolunteerNo(),
                        registration.getVolunteerName(),
                        registration.getPhone(),
                        registration.getSpecialty() == null ? "" : registration.getSpecialty(),
                        SwingUtil.formatDateTime(registration.getRegisteredAt())
                });
            }

            int registered = latestActivity.getRegisteredCount();
            int required = latestActivity.getRequiredPeople();
            int remaining = latestActivity.getRemainingSlots();
            StringBuilder text = new StringBuilder();
            text.append("活动时间：")
                    .append(SwingUtil.formatDateTime(latestActivity.getStartTime()))
                    .append("　地点：").append(latestActivity.getLocation())
                    .append("　报名进度：").append(registered).append(" / ").append(required)
                    .append("　剩余名额：").append(remaining);
            if (latestActivity.isFull()) {
                text.append("　【名额已满】");
                statsLabel.setForeground(new java.awt.Color(190, 0, 0));
            } else {
                statsLabel.setForeground(new java.awt.Color(0, 100, 0));
            }
            statsLabel.setText(text.toString());
        } catch (Exception e) {
            SwingUtil.showError(this, e);
        }
    }

    private Registration getSelectedRegistration() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= registrations.size()) {
            SwingUtil.warn(this, "请先选择一条报名记录。");
            return null;
        }
        return registrations.get(row);
    }

    private void registerVolunteer() {
        try {
            // 即使界面显示已满，也保留点击路径，确保使用者能看到固定提示“名额已满”。
            Activity current = activityDao.findById(activity.getActivityId());
            if (current == null) {
                SwingUtil.showError(this, new BusinessException("活动不存在或已被删除。"));
                return;
            }
            if (current.isFull()) {
                JOptionPane.showMessageDialog(this, "名额已满", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }

            List<Volunteer> allVolunteers = volunteerDao.findAll(null);
            Set<Integer> registeredVolunteerIds = new HashSet<>();
            for (Registration registration : registrations) {
                registeredVolunteerIds.add(registration.getVolunteerId());
            }

            JComboBox<Volunteer> combo = new JComboBox<>();
            for (Volunteer volunteer : allVolunteers) {
                if (!registeredVolunteerIds.contains(volunteer.getVolunteerId())) {
                    combo.addItem(volunteer);
                }
            }
            combo.setRenderer(new VolunteerComboRenderer());
            combo.setPreferredSize(new Dimension(300, 30));

            if (combo.getItemCount() == 0) {
                SwingUtil.info(this, "没有可报名的志愿者：志愿者均已报名，或尚未录入志愿者信息。");
                return;
            }

            int option = JOptionPane.showConfirmDialog(
                    this, combo, "选择志愿者报名", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (option != JOptionPane.OK_OPTION) {
                return;
            }

            Volunteer selected = (Volunteer) combo.getSelectedItem();
            if (selected == null) {
                return;
            }

            registrationDao.register(activity.getActivityId(), selected.getVolunteerId());
            reload();
            if (dataChangedCallback != null) {
                dataChangedCallback.run();
            }
            SwingUtil.info(this, "报名成功。");
        } catch (BusinessException e) {
            SwingUtil.showError(this, e);
            reload();
            if (dataChangedCallback != null) {
                dataChangedCallback.run();
            }
        } catch (Exception e) {
            SwingUtil.showError(this, e);
        }
    }

    private void cancelRegistration() {
        Registration selected = getSelectedRegistration();
        if (selected == null) {
            return;
        }
        boolean yes = SwingUtil.confirm(this,
                "确定取消志愿者「" + selected.getVolunteerName() + "」对本活动的报名吗？",
                "取消报名");
        if (!yes) {
            return;
        }
        try {
            registrationDao.cancel(selected.getRegistrationId());
            reload();
            if (dataChangedCallback != null) {
                dataChangedCallback.run();
            }
            SwingUtil.info(this, "已取消报名。");
        } catch (Exception e) {
            SwingUtil.showError(this, e);
        }
    }

    private static class VolunteerComboRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            Component component = super.getListCellRendererComponent(
                    list, value, index, isSelected, cellHasFocus);
            if (value instanceof Volunteer) {
                Volunteer volunteer = (Volunteer) value;
                setText(volunteer.getVolunteerNo() + " - " + volunteer.getName()
                        + "（" + volunteer.getPhone() + "）");
            }
            return component;
        }
    }
}
