package com.volunteer.ui;

import com.volunteer.dao.BusinessException;
import com.volunteer.model.Activity;
import com.volunteer.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDateTime;

/** 活动发布/修改表单。 */
class ActivityDialog extends JDialog {

    private final JTextField themeField = new JTextField(24);
    private final JTextField timeField = new JTextField(24);
    private final JTextField locationField = new JTextField(24);
    private final JTextField requiredField = new JTextField(24);

    private final Activity result;
    private boolean confirmed;

    ActivityDialog(Frame owner, Activity existing) {
        super(owner, existing == null ? "发布志愿活动" : "修改活动信息", true);
        this.result = existing == null ? new Activity() : cloneActivity(existing);

        if (existing != null) {
            themeField.setText(existing.getTheme());
            timeField.setText(existing.getStartTime().format(ValidationUtil.DATE_TIME_FORMATTER));
            locationField.setText(existing.getLocation());
            requiredField.setText(String.valueOf(existing.getRequiredPeople()));
        } else {
            LocalDateTime defaultTime = LocalDateTime.now().plusDays(7)
                    .withHour(9).withMinute(0).withSecond(0).withNano(0);
            timeField.setText(defaultTime.format(ValidationUtil.DATE_TIME_FORMATTER));
            requiredField.setText("10");
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 6, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 6, 8, 6);
        gbc.anchor = GridBagConstraints.WEST;

        addRow(form, gbc, 0, "活动主题：", themeField);
        addRow(form, gbc, 1, "活动时间：", timeField);
        addRow(form, gbc, 2, "活动地点：", locationField);
        addRow(form, gbc, 3, "所需人数：", requiredField);

        JLabel hint = new JLabel("时间格式：yyyy-MM-dd HH:mm；活动日期不能早于今天。");
        hint.setBorder(BorderFactory.createEmptyBorder(0, 6, 8, 6));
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
        setMinimumSize(new Dimension(480, 300));
        setLocationRelativeTo(owner);
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, JTextField field) {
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

    private void save() {
        try {
            result.setTheme(ValidationUtil.required(themeField.getText(), "活动主题"));
            result.setStartTime(ValidationUtil.parseActivityTime(timeField.getText()));
            result.setLocation(ValidationUtil.required(locationField.getText(), "活动地点"));
            result.setRequiredPeople(ValidationUtil.positiveInt(requiredField.getText(), "所需人数"));

            confirmed = true;
            dispose();
        } catch (BusinessException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "输入有误", JOptionPane.WARNING_MESSAGE);
        }
    }

    private Activity cloneActivity(Activity source) {
        Activity target = new Activity();
        target.setActivityId(source.getActivityId());
        target.setTheme(source.getTheme());
        target.setStartTime(source.getStartTime());
        target.setLocation(source.getLocation());
        target.setRequiredPeople(source.getRequiredPeople());
        target.setRegisteredCount(source.getRegisteredCount());
        return target;
    }

    boolean isConfirmed() {
        return confirmed;
    }

    Activity getActivity() {
        return result;
    }
}
