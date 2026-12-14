package com.teleopti.wfm.developer.tools;

import com.intellij.notification.Notification;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.text.StringUtil;
import org.jetbrains.annotations.Nullable;

/** Balloon notifications, so problems are visible to the user instead of hidden in idea.log. */
public final class Notifier {

    /** Registered in plugin.xml. */
    public static final String GROUP_ID = "Teleopti Wfm Developer Tools";

    private Notifier() {
    }

    public static Notification create(String title, String content, NotificationType type) {
        return NotificationGroupManager.getInstance()
                .getNotificationGroup(GROUP_ID)
                .createNotification(title, StringUtil.escapeXmlEntities(content == null ? "" : content), type);
    }

    public static void error(@Nullable Project project, String title, String content) {
        create(title, content, NotificationType.ERROR).notify(project);
    }

    public static void warning(@Nullable Project project, String title, String content) {
        create(title, content, NotificationType.WARNING).notify(project);
    }

    public static void info(@Nullable Project project, String title, String content) {
        create(title, content, NotificationType.INFORMATION).notify(project);
    }
}
