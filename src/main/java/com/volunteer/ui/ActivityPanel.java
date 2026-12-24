package com.volunteer.ui;

import com.volunteer.dao.ActivityDao;
import com.volunteer.model.Activity;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

class ActivityPanel extends JPanel {

    private final ActivityDao activityDao;
    private final JTextField keywordField = new JTextField(18);
    private final DefaultTableModel tableModel = SwingUtil.readOnlyTableModel(
            "ID", "活动主题", "活动时间", "地点", "所需人数", "已报名", "剩余名额", "状态");
    private final JTable table = new JTable(tableModel);
    private List<Activity> activities = new ArrayList<>();

    ActivityPanel(ActivityDao activityDao) {
        this.activityDao = activityDao;
        initView();
        loadData();
    }

    private void initView() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        top.add(new javax.swing.JLabel("搜索："));
        top.add(keywordField);
        JButton searchButton = new JButton("查询");
        JButton resetButton = new JButton("重置");
        top.add(searchButton);
        top.add(resetButton);

        JButton addButton = new JButton("发布活动");
        JButton editButton = new JButton("修改");
        JButton statButton = new JButton("报名统计/报名");
        JButton deleteButton = new JButton("删除");
        JButton refreshButton = new JButton("刷新");

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actions.add(addButton);
        actions.add(editButton);
        actions.add(statButton);
        actions.add(deleteButton);
        actions.add(refreshButton);

        JPanel header = new JPanel(new BorderLayout());
        header.add(top, BorderLayout.NORTH);
        header.add(actions, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(26);
        SwingUtil.hideColumn(table, 0);
        SwingUtil.setColumnWidths(table, 170, 135, 180, 80, 75, 75, 90);
        add(new JScrollPane(table), BorderLayout.CENTER);

        searchButton.addActionListener(e -> loadData());
        resetButton.addActionListener(e -> {
            keywordField.setText("");
            loadData();
        });
        keywordField.addActionListener(e -> loadData());
        refreshButton.addActionListener(e -> loadData());

        addButton.addActionListener(e -> addActivity());
        editButton.addActionListener(e -> editActivity());
        deleteButton.addActionListener(e -> deleteActivity());
        statButton.addActionListener(e -> openRegistration());

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openRegistration();
                }
            }
        });

        setPreferredSize(new Dimension(1040, 560));
    }

    private Activity getSelectedActivity() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= activities.size()) {
            SwingUtil.warn(this, "请先在表格中选择一个活动。");
            return null;
        }
        return activities.get(row);
    }

    private void addActivity() {
        Frame owner = (Frame) javax.swing.SwingUtilities.getWindowAncestor(this);
        ActivityDialog dialog = new ActivityDialog(owner, null);
        dialog.setVisible(true);
        if (dialog.isConfirmed()) {
            try {
                activityDao.insert(dialog.getActivity());
                loadData();
                SwingUtil.info(this, "活动已发布。");
            } catch (Exception e) {
                SwingUtil.showError(this, e);
            }
        }
    }

    private void editActivity() {
        Activity selected = getSelectedActivity();
        if (selected == null) {
            return;
        }
        Frame owner = (Frame) javax.swing.SwingUtilities.getWindowAncestor(this);
        ActivityDialog dialog = new ActivityDialog(owner, selected);
        dialog.setVisible(true);
        if (dialog.isConfirmed()) {
            try {
                activityDao.update(dialog.getActivity());
                loadData();
                SwingUtil.info(this, "活动信息已更新。");
            } catch (Exception e) {
                SwingUtil.showError(this, e);
            }
        }
    }

    private void deleteActivity() {
        Activity selected = getSelectedActivity();
        if (selected == null) {
            return;
        }
        boolean yes = SwingUtil.confirm(this,
                "确定删除活动「" + selected.getTheme() + "」吗？\n"
                        + "相关报名记录和服务记录也会一并删除。",
                "删除活动");
        if (!yes) {
            return;
        }
        try {
            activityDao.delete(selected.getActivityId());
            loadData();
            SwingUtil.info(this, "删除成功。");
        } catch (Exception e) {
            SwingUtil.showError(this, e);
        }
    }

    private void openRegistration() {
        Activity selected = getSelectedActivity();
        if (selected == null) {
            return;
        }
        Frame owner = (Frame) javax.swing.SwingUtilities.getWindowAncestor(this);
        RegistrationDialog dialog = new RegistrationDialog(owner, selected, this::loadData);
        dialog.setVisible(true);
        loadData();
    }

    private void loadData() {
        try {
            activities = activityDao.findAll(keywordField.getText());
            tableModel.setRowCount(0);
            for (Activity activity : activities) {
                tableModel.addRow(new Object[]{
                        activity.getActivityId(),
                        activity.getTheme(),
                        SwingUtil.formatDateTime(activity.getStartTime()),
                        activity.getLocation(),
                        activity.getRequiredPeople(),
                        activity.getRegisteredCount(),
                        activity.getRemainingSlots(),
                        resolveStatus(activity)
                });
            }
        } catch (Exception e) {
            SwingUtil.showError(this, e);
        }
    }

    private String resolveStatus(Activity activity) {
        if (activity.isFull()) {
            return "名额已满";
        }
        if (activity.getStartTime() != null
                && activity.getStartTime().toLocalDate().isEqual(LocalDate.now())) {
            return "今天开展";
        }
        return "报名中";
    }
}
