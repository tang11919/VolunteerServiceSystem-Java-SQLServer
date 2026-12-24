package com.volunteer.ui;

import com.volunteer.dao.BusinessException;
import com.volunteer.model.Activity;
import com.volunteer.model.ServiceRecord;
import com.volunteer.model.Volunteer;
import com.volunteer.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

/** 服务时长与表现评价表单。 */
class ServiceRecordDialog extends JDialog {

    private final JComboBox<Volunteer> volunteerCombo = new JComboBox<>();
    private final JComboBox<Activity> activityCombo = new JComboBox<>();
    private final JTextField hoursField = new JTextField(22);
    private final JTextArea evaluationArea = new JTextArea(4, 22);

    private final ServiceRecord result;
    private boolean confirmed;

    ServiceRecordDialog(Frame owner,
                        List<Volunteer> volunteers,
                        List<Activity> activities,
                        ServiceRecord existing) {
        super(owner, existing == null ? "新增服务记录" : "修改服务记录", true);
        this.result = existing == null ? new ServiceRecord() : cloneRecord(existing);

        for (Volunteer volunteer : volunteers) {
            volunteerCombo.addItem(volunteer);
        }
        for (Activity activity : activities) {
            activityCombo.addItem(activity);
        }

        if (existing != null) {
            selectVolunteer(existing.getVolunteerId());
            selectActivity(existing.getActivityId());
            hoursField.setText(existing.getServiceHours().toPlainString());
            evaluationArea.setText(existing.getPerformanceEvaluation());
        } else {
            hoursField.setText("1.0");
        }

        evaluationArea.setLineWrap(true);
        evaluationArea.setWrapStyleWord(true);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 6, 8, 6);
        gbc.anchor = GridBagConstraints.WEST;

        addRow(form, gbc, 0, "志愿者：", volunteerCombo);
        addRow(form, gbc, 1, "活动：", activityCombo);
        addRow(form, gbc, 2, "服务时长(小时)：", hoursField);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("表现评价："), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        form.add(new javax.swing.JScrollPane(evaluationArea), gbc);

        JLabel hint = new JLabel("服务时长不得少于 0.5 小时；评价最多 500 字。");
        hint.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
        hint.setForeground(new java.awt.Color(110, 110, 110));

        JButton okButton = new JButton("保存");
        JButton cancelButton = new JButton("取消");
        okButton.setPreferredSize(new Dimension(88, 30));
        cancelButton.setPreferredSize(new Dimension(88, 30));
        okButton.addActionListener(e -> save());
        cancelButton.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        buttons.add(okButton);
        buttons.add(cancelButton);

        JPanel center = new JPanel(new BorderLayout());
        center.add(form, BorderLayout.CENTER);
        center.add(hint, BorderLayout.SOUTH);

        add(center, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(okButton);

        pack();
        setMinimumSize(new Dimension(500, 360));
        setLocationRelativeTo(owner);
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, gbc);
    }

    private void selectVolunteer(int volunteerId) {
        for (int i = 0; i < volunteerCombo.getItemCount(); i++) {
            if (volunteerCombo.getItemAt(i).getVolunteerId() == volunteerId) {
                volunteerCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selectActivity(int activityId) {
        for (int i = 0; i < activityCombo.getItemCount(); i++) {
            if (activityCombo.getItemAt(i).getActivityId() == activityId) {
                activityCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void save() {
        try {
            Volunteer volunteer = (Volunteer) volunteerCombo.getSelectedItem();
            Activity activity = (Activity) activityCombo.getSelectedItem();
            if (volunteer == null) {
                throw new BusinessException("请选择志愿者。");
            }
            if (activity == null) {
                throw new BusinessException("请选择活动。");
            }

            result.setVolunteerId(volunteer.getVolunteerId());
            result.setActivityId(activity.getActivityId());
            result.setServiceHours(ValidationUtil.parseServiceHours(hoursField.getText()));
            result.setPerformanceEvaluation(
                    ValidationUtil.required(evaluationArea.getText(), "表现评价"));

            confirmed = true;
            dispose();
        } catch (BusinessException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "输入有误", JOptionPane.WARNING_MESSAGE);
        }
    }

    private ServiceRecord cloneRecord(ServiceRecord source) {
        ServiceRecord target = new ServiceRecord();
        target.setRecordId(source.getRecordId());
        target.setActivityId(source.getActivityId());
        target.setVolunteerId(source.getVolunteerId());
        target.setServiceHours(source.getServiceHours());
        target.setPerformanceEvaluation(source.getPerformanceEvaluation());
        return target;
    }

    boolean isConfirmed() {
        return confirmed;
    }

    ServiceRecord getRecord() {
        return result;
    }
}
