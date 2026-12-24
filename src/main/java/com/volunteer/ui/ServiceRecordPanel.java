package com.volunteer.ui;

import com.volunteer.dao.ActivityDao;
import com.volunteer.dao.ServiceRecordDao;
import com.volunteer.dao.VolunteerDao;
import com.volunteer.model.Activity;
import com.volunteer.model.ServiceRecord;
import com.volunteer.model.Volunteer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.List;

class ServiceRecordPanel extends JPanel {

    private final ServiceRecordDao serviceRecordDao;
    private final VolunteerDao volunteerDao = new VolunteerDao();
    private final ActivityDao activityDao = new ActivityDao();

    private final DefaultTableModel tableModel = SwingUtil.readOnlyTableModel(
            "ID", "志愿者编号", "姓名", "活动主题", "时长(小时)", "表现评价", "记录时间");
    private final JTable table = new JTable(tableModel);
    private List<ServiceRecord> records = new ArrayList<>();

    ServiceRecordPanel(ServiceRecordDao serviceRecordDao) {
        this.serviceRecordDao = serviceRecordDao;
        initView();
        loadData();
    }

    private void initView() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabelHint hint = new JLabelHint("记录志愿者参与活动的服务时长与表现评价；时长不得少于 0.5 小时。");

        JButton addButton = new JButton("新增记录");
        JButton editButton = new JButton("修改");
        JButton deleteButton = new JButton("删除");
        JButton refreshButton = new JButton("刷新");

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actions.add(addButton);
        actions.add(editButton);
        actions.add(deleteButton);
        actions.add(refreshButton);

        JPanel header = new JPanel(new BorderLayout());
        header.add(hint, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(28);
        SwingUtil.hideColumn(table, 0);
        SwingUtil.setColumnWidths(table, 90, 100, 180, 90, 330, 145);
        add(new JScrollPane(table), BorderLayout.CENTER);

        addButton.addActionListener(e -> addRecord());
        editButton.addActionListener(e -> editRecord());
        deleteButton.addActionListener(e -> deleteRecord());
        refreshButton.addActionListener(e -> loadData());

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editRecord();
                }
            }
        });

        setPreferredSize(new Dimension(1040, 560));
    }

    private ServiceRecord getSelectedRecord() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= records.size()) {
            SwingUtil.warn(this, "请先在表格中选择一条服务记录。");
            return null;
        }
        return records.get(row);
    }

    private void addRecord() {
        List<Volunteer> volunteers;
        List<Activity> activities;
        try {
            volunteers = volunteerDao.findAll(null);
            activities = activityDao.findAll(null);
        } catch (Exception e) {
            SwingUtil.showError(this, e);
            return;
        }

        if (volunteers.isEmpty()) {
            SwingUtil.warn(this, "请先在“志愿者管理”中录入志愿者。");
            return;
        }
        if (activities.isEmpty()) {
            SwingUtil.warn(this, "请先在“活动管理”中发布活动。");
            return;
        }

        Frame owner = (Frame) javax.swing.SwingUtilities.getWindowAncestor(this);
        ServiceRecordDialog dialog = new ServiceRecordDialog(owner, volunteers, activities, null);
        dialog.setVisible(true);
        if (dialog.isConfirmed()) {
            try {
                serviceRecordDao.insert(dialog.getRecord());
                loadData();
                SwingUtil.info(this, "服务记录已保存。");
            } catch (Exception e) {
                SwingUtil.showError(this, e);
            }
        }
    }

    private void editRecord() {
        ServiceRecord selected = getSelectedRecord();
        if (selected == null) {
            return;
        }

        List<Volunteer> volunteers;
        List<Activity> activities;
        try {
            volunteers = volunteerDao.findAll(null);
            activities = activityDao.findAll(null);
        } catch (Exception e) {
            SwingUtil.showError(this, e);
            return;
        }

        Frame owner = (Frame) javax.swing.SwingUtilities.getWindowAncestor(this);
        ServiceRecordDialog dialog = new ServiceRecordDialog(
                owner, volunteers, activities, selected);
        dialog.setVisible(true);
        if (dialog.isConfirmed()) {
            try {
                serviceRecordDao.update(dialog.getRecord());
                loadData();
                SwingUtil.info(this, "服务记录已更新。");
            } catch (Exception e) {
                SwingUtil.showError(this, e);
            }
        }
    }

    private void deleteRecord() {
        ServiceRecord selected = getSelectedRecord();
        if (selected == null) {
            return;
        }
        boolean yes = SwingUtil.confirm(this,
                "确定删除志愿者「" + selected.getVolunteerName() + "」在活动「"
                        + selected.getActivityTheme() + "」中的服务记录吗？",
                "删除服务记录");
        if (!yes) {
            return;
        }
        try {
            serviceRecordDao.delete(selected.getRecordId());
            loadData();
            SwingUtil.info(this, "删除成功。");
        } catch (Exception e) {
            SwingUtil.showError(this, e);
        }
    }

    private void loadData() {
        try {
            records = serviceRecordDao.findAll();
            tableModel.setRowCount(0);
            for (ServiceRecord record : records) {
                tableModel.addRow(new Object[]{
                        record.getRecordId(),
                        record.getVolunteerNo(),
                        record.getVolunteerName(),
                        record.getActivityTheme(),
                        record.getServiceHours().toPlainString(),
                        record.getPerformanceEvaluation(),
                        SwingUtil.formatDateTime(record.getRecordedAt())
                });
            }
        } catch (Exception e) {
            SwingUtil.showError(this, e);
        }
    }

    /** 轻量提示标签，集中设置文字颜色。 */
    private static class JLabelHint extends javax.swing.JLabel {
        JLabelHint(String text) {
            super(text);
            setForeground(new java.awt.Color(100, 100, 100));
            setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 8));
        }
    }
}
