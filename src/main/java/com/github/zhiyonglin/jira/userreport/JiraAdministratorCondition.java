package com.github.zhiyonglin.jira.userreport;

import com.atlassian.jira.component.ComponentAccessor;
import com.atlassian.jira.permission.GlobalPermissionKey;
import com.atlassian.jira.plugin.webfragment.conditions.AbstractJiraCondition;
import com.atlassian.jira.plugin.webfragment.model.JiraHelper;
import com.atlassian.jira.user.ApplicationUser;

public final class JiraAdministratorCondition extends AbstractJiraCondition {
    @Override
    public boolean shouldDisplay(ApplicationUser user, JiraHelper jiraHelper) {
        return user != null
                && ComponentAccessor.getGlobalPermissionManager()
                .hasPermission(GlobalPermissionKey.ADMINISTER, user);
    }
}
