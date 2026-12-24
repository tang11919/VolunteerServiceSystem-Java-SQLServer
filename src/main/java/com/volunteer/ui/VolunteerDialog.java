package com.volunteer.ui;

import com.volunteer.dao.BusinessException;
import com.volunteer.model.Volunteer;
import com.volunteer.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** 志愿者新增/修改表单。 */
class VolunteerDialog extends JDialog {

    private final JTextField noField = new JTextField(22);
    private final JTextField nameField = new JTextField(22);
    private final JTextField phoneField = new JTextField(22);
    private final JTextField specialtyField = new JTextField(22);

    private final Volunteer result;
    private boolean confirmed;

    VolunteerDialog(Frame owner, Volunteer existing) {
        super(owner, existing == null ? "新增志愿者" : "修改志愿者信息", true);
        this.result = existing == null ? new Volunteer() : cloneVolunteer(existing);

        if (existing != null) {
            noField.setText(existing.getVolunteerNo());
            nameField.setText(existing.getName());
            phoneField.setText(existing.getPhone());
            specialtyField.setText(existing.getSpecialty());
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 6, 8, 6);
        gbc.anchor = GridBagConstraints.WEST;

        addRow(form, gbc, 0, "志愿者编号：", noField);
        addRow(form, gbc, 1, "姓名：", nameField);
        addRow(form, gbc, 2, "联系方式：", phoneField);
        addRow(form, gbc, 3, "特长：", specialtyField);

        JButton okButton = new JButton("保存");
        JButton cancelButton = new JButton("取消");
        okButton.setPreferredSize(new Dimension(88, 30));
        cancelButton.setPreferredSize(new Dimension(88, 30));

        okButton.addActionListener(e -> save());
        cancelButton.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        buttons.add(okButton);
        buttons.add(cancelButton);

        add(form, java.awt.BorderLayout.CENTER);
        add(buttons, java.awt.BorderLayout.SOUTH);
        getRootPane().setDefaultButton(okButton);

        pack();
        setMinimumSize(new Dimension(430, 280));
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
            result.setVolunteerNo(ValidationUtil.required(noField.getText(), "志愿者编号"));
            result.setName(ValidationUtil.required(nameField.getText(), "姓名"));
            ValidationUtil.validatePhone(phoneField.getText());
            result.setPhone(phoneField.getText().trim());
            String specialty = specialtyField.getText() == null ? "" : specialtyField.getText().trim();
            result.setSpecialty(specialty.isEmpty() ? null : specialty);

            confirmed = true;
            dispose();
        } catch (BusinessException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "输入有误", JOptionPane.WARNING_MESSAGE);
        }
    }

    private Volunteer cloneVolunteer(Volunteer source) {
        Volunteer target = new Volunteer();
        target.setVolunteerId(source.getVolunteerId());
        target.setVolunteerNo(source.getVolunteerNo());
        target.setName(source.getName());
        target.setPhone(source.getPhone());
        target.setSpecialty(source.getSpecialty());
        return target;
    }

    boolean isConfirmed() {
        return confirmed;
    }

    Volunteer getVolunteer() {
        return result;
    }
}
