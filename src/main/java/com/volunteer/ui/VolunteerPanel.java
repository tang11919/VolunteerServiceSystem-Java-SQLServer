package com.volunteer.ui;

import com.volunteer.dao.VolunteerDao;
import com.volunteer.model.Volunteer;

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
import java.util.ArrayList;
import java.util.List;

class VolunteerPanel extends JPanel {

    private final VolunteerDao volunteerDao;
    private final JTextField keywordField = new JTextField(18);
    private final DefaultTableModel tableModel =
            SwingUtil.readOnlyTableModel("ID", "编号", "姓名", "联系方式", "特长");
    private final JTable table = new JTable(tableModel);
    private List<Volunteer> volunteers = new ArrayList<>();

    VolunteerPanel(VolunteerDao volunteerDao) {
        this.volunteerDao = volunteerDao;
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

        JButton addButton = new JButton("新增志愿者");
        JButton editButton = new JButton("修改");
        JButton deleteButton = new JButton("删除");
        JButton refreshButton = new JButton("刷新");

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actions.add(addButton);
        actions.add(editButton);
        actions.add(deleteButton);
        actions.add(refreshButton);

        JPanel header = new JPanel(new BorderLayout());
        header.add(top, BorderLayout.NORTH);
        header.add(actions, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(26);
        table.setAutoCreateRowSorter(false);
        SwingUtil.hideColumn(table, 0);
        SwingUtil.setColumnWidths(table, 90, 100, 140, 260);
        add(new JScrollPane(table), BorderLayout.CENTER);

        searchButton.addActionListener(e -> loadData());
        resetButton.addActionListener(e -> {
            keywordField.setText("");
            loadData();
        });
        keywordField.addActionListener(e -> loadData());
        refreshButton.addActionListener(e -> loadData());
        addButton.addActionListener(e -> addVolunteer());
        editButton.addActionListener(e -> editVolunteer());
        deleteButton.addActionListener(e -> deleteVolunteer());

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editVolunteer();
                }
            }
        });

        setPreferredSize(new Dimension(980, 560));
    }

    private Volunteer getSelectedVolunteer() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= volunteers.size()) {
            SwingUtil.warn(this, "请先在表格中选择一名志愿者。");
            return null;
        }
        return volunteers.get(row);
    }

    private void addVolunteer() {
        Frame owner = (Frame) javax.swing.SwingUtilities.getWindowAncestor(this);
        VolunteerDialog dialog = new VolunteerDialog(owner, null);
        dialog.setVisible(true);
        if (dialog.isConfirmed()) {
            try {
                volunteerDao.insert(dialog.getVolunteer());
                loadData();
                SwingUtil.info(this, "志愿者信息已录入。");
            } catch (Exception e) {
                SwingUtil.showError(this, e);
            }
        }
    }

    private void editVolunteer() {
        Volunteer selected = getSelectedVolunteer();
        if (selected == null) {
            return;
        }
        Frame owner = (Frame) javax.swing.SwingUtilities.getWindowAncestor(this);
        VolunteerDialog dialog = new VolunteerDialog(owner, selected);
        dialog.setVisible(true);
        if (dialog.isConfirmed()) {
            try {
                volunteerDao.update(dialog.getVolunteer());
                loadData();
                SwingUtil.info(this, "志愿者信息已更新。");
            } catch (Exception e) {
                SwingUtil.showError(this, e);
            }
        }
    }

    private void deleteVolunteer() {
        Volunteer selected = getSelectedVolunteer();
        if (selected == null) {
            return;
        }
        boolean yes = SwingUtil.confirm(this,
                "确定删除志愿者「" + selected.getName() + "（" + selected.getVolunteerNo() + "）」吗？\n"
                        + "该志愿者的报名记录和服务记录也会一并删除。",
                "删除志愿者");
        if (!yes) {
            return;
        }
        try {
            volunteerDao.delete(selected.getVolunteerId());
            loadData();
            SwingUtil.info(this, "删除成功。");
        } catch (Exception e) {
            SwingUtil.showError(this, e);
        }
    }

    private void loadData() {
        try {
            volunteers = volunteerDao.findAll(keywordField.getText());
            tableModel.setRowCount(0);
            for (Volunteer volunteer : volunteers) {
                tableModel.addRow(new Object[]{
                        volunteer.getVolunteerId(),
                        volunteer.getVolunteerNo(),
                        volunteer.getName(),
                        volunteer.getPhone(),
                        volunteer.getSpecialty() == null ? "" : volunteer.getSpecialty()
                });
            }
        } catch (Exception e) {
            SwingUtil.showError(this, e);
        }
    }
}
