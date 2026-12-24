package com.volunteer.ui;

import com.volunteer.dao.ActivityDao;
import com.volunteer.dao.ServiceRecordDao;
import com.volunteer.dao.VolunteerDao;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import java.awt.Dimension;

public class MainFrame extends JFrame {

    public MainFrame() {
        super("志愿者服务管理系统（Java + SQL Server）");

        VolunteerDao volunteerDao = new VolunteerDao();
        ActivityDao activityDao = new ActivityDao();
        ServiceRecordDao serviceRecordDao = new ServiceRecordDao();

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("志愿者管理", new VolunteerPanel(volunteerDao));
        tabs.addTab("活动管理", new ActivityPanel(activityDao));
        tabs.addTab("服务记录", new ServiceRecordPanel(serviceRecordDao));

        setContentPane(tabs);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1060, 680);
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
    }
}
