package com.github.zhiyonglin.jira.userreport;

import com.atlassian.crowd.embedded.api.Directory;
import com.atlassian.jira.application.ApplicationRoleManager;
import com.atlassian.jira.security.groups.GroupManager;
import com.atlassian.jira.user.ApplicationUser;
import com.atlassian.jira.user.util.UserManager;
import com.atlassian.jira.util.I18nHelper;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.LinkedHashSet;

import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.ActivityFilter;
import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.Filter;
import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.LicenseFilter;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class UserDirectoryReportServiceTest {
    private UserManager userManager;
    private GroupManager groupManager;
    private ApplicationRoleManager applicationRoleManager;
    private I18nHelper i18n;
    private ApplicationUser alice;
    private ApplicationUser bob;
    private ApplicationUser charlie;
    private UserDirectoryReportService service;

    @Before
    public void setUp() {
        userManager = mock(UserManager.class);
        groupManager = mock(GroupManager.class);
        applicationRoleManager = mock(ApplicationRoleManager.class);
        i18n = mock(I18nHelper.class);

        alice = user("alice", "Alice", "alice@example.com", 1L, true);
        bob = user("bob", "Bob", "bob@example.com", 1L, false);
        charlie = user("charlie", "Charlie", "charlie@example.com", 2L, true);

        when(userManager.getTotalUserCount()).thenReturn(3);
        when(userManager.listApplicationUsers(0L, 1000)).thenReturn(new LinkedHashSet<>(Arrays.asList(
                charlie,
                bob,
                alice
        )));
        Directory internalDirectory = directory("Internal Directory");
        Directory ldapDirectory = directory("LDAP");
        when(userManager.getDirectory(1L)).thenReturn(internalDirectory);
        when(userManager.getDirectory(2L)).thenReturn(ldapDirectory);
        when(groupManager.getAllGroupNames()).thenReturn(Arrays.asList(
                "jira-users",
                "developers"
        ));
        when(groupManager.getGroupNamesForUser(alice)).thenReturn(Arrays.asList(
                "jira-users",
                "developers"
        ));
        when(groupManager.getGroupNamesForUser(bob)).thenReturn(Arrays.asList("jira-users"));
        when(groupManager.getGroupNamesForUser(charlie)).thenReturn(Arrays.asList("contractors"));
        when(groupManager.isUserInGroup(alice, "developers")).thenReturn(true);
        when(groupManager.isUserInGroup(bob, "developers")).thenReturn(false);
        when(groupManager.isUserInGroup(charlie, "developers")).thenReturn(false);
        when(applicationRoleManager.hasAnyRole(alice)).thenReturn(true);
        when(applicationRoleManager.hasAnyRole(bob)).thenReturn(true);
        when(applicationRoleManager.hasAnyRole(charlie)).thenReturn(false);

        service = new UserDirectoryReportService(userManager, groupManager, applicationRoleManager);
    }

    @Test
    public void filtersByUserGroupDirectoryStatusAndLicense() {
        Filter filter = new Filter(
                "ali",
                "developers",
                1L,
                ActivityFilter.ACTIVE,
                LicenseFilter.LICENSED,
                1,
                50
        );

        UserDirectoryReportModel.Result result = service.search(filter, false, i18n);

        assertEquals(1, result.getTotalMatches());
        assertEquals("alice", result.getRows().get(0).getUsername());
        assertEquals("Internal Directory", result.getRows().get(0).getDirectoryName());
        assertEquals(Arrays.asList("developers", "jira-users"), result.getRows().get(0).getGroups());
        assertTrue(result.getRows().get(0).isLicensed());
        verify(userManager).listApplicationUsers(0L, 1000);
    }

    @Test
    public void inactiveUsersDoNotConsumeAJiraLicense() {
        Filter filter = new Filter(
                "",
                "",
                null,
                ActivityFilter.ALL,
                LicenseFilter.UNLICENSED,
                1,
                50
        );

        UserDirectoryReportModel.Result result = service.search(filter, false, i18n);

        assertEquals(2, result.getTotalMatches());
        assertEquals("bob", result.getRows().get(0).getUsername());
        assertFalse(result.getRows().get(0).isLicensed());
        assertEquals("charlie", result.getRows().get(1).getUsername());
        assertFalse(result.getRows().get(1).isLicensed());
    }

    @Test
    public void sortsBeforeApplyingPagination() {
        Filter filter = new Filter(
                "",
                "",
                null,
                ActivityFilter.ALL,
                LicenseFilter.ALL,
                2,
                1
        );

        UserDirectoryReportModel.Result result = service.search(filter, false, i18n);

        assertEquals(3, result.getTotalMatches());
        assertEquals(3, result.getTotalPages());
        assertEquals(2, result.getFirstResultNumber());
        assertEquals(2, result.getLastResultNumber());
        assertEquals("bob", result.getRows().get(0).getUsername());
    }

    private static ApplicationUser user(
            String username,
            String displayName,
            String email,
            long directoryId,
            boolean active
    ) {
        ApplicationUser user = mock(ApplicationUser.class);
        when(user.getKey()).thenReturn(username + "-key");
        when(user.getUsername()).thenReturn(username);
        when(user.getDisplayName()).thenReturn(displayName);
        when(user.getEmailAddress()).thenReturn(email);
        when(user.getDirectoryId()).thenReturn(directoryId);
        when(user.isActive()).thenReturn(active);
        return user;
    }

    private static Directory directory(String name) {
        Directory directory = mock(Directory.class);
        when(directory.getName()).thenReturn(name);
        return directory;
    }
}
