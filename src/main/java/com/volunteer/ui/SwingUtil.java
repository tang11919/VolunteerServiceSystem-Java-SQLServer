package com.volunteer.ui;

import com.volunteer.dao.BusinessException;
import com.volunteer.db.DBUtil;

import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import java.awt.Component;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

final class SwingUtil {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private SwingUtil() {
    }

    static DefaultTableModel readOnlyTableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    static void hideColumn(JTable table, int columnIndex) {
        TableColumnModel columnModel = table.getColumnModel();
        if (columnIndex < columnModel.getColumnCount()) {
            TableColumn column = columnModel.getColumn(columnIndex);
            column.setMinWidth(0);
            column.setMaxWidth(0);
            column.setPreferredWidth(0);
            column.setWidth(0);
        }
    }

    static void setColumnWidths(JTable table, int... widths) {
        TableColumnModel model = table.getColumnModel();
        for (int i = 0; i < widths.length && i < model.getColumnCount(); i++) {
            model.getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    static String formatDateTime(LocalDateTime time) {
        return time == null ? "" : time.format(FORMATTER);
    }

    static void showError(Component parent, Exception error) {
        String message;
        if (error instanceof BusinessException) {
            message = error.getMessage();
        } else {
            message = DBUtil.rootMessage(error);
        }
        JOptionPane.showMessageDialog(parent, message, "操作失败", JOptionPane.ERROR_MESSAGE);
    }

    static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "提示", JOptionPane.INFORMATION_MESSAGE);
    }

    static void warn(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "提示", JOptionPane.WARNING_MESSAGE);
    }

    static boolean confirm(Component parent, String message, String title) {
        return JOptionPane.showConfirmDialog(
                parent, message, title, JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE
        ) == JOptionPane.YES_OPTION;
    }
}
