package com.github.zhiyonglin.jira.userreport;

import com.atlassian.crowd.embedded.api.Directory;
import com.atlassian.jira.application.ApplicationRoleManager;
import com.atlassian.jira.component.ComponentAccessor;
import com.atlassian.jira.security.groups.GroupManager;
import com.atlassian.jira.user.ApplicationUser;
import com.atlassian.jira.user.util.UserManager;
import com.atlassian.jira.util.I18nHelper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.DirectoryOption;
import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.Filter;
import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.LicenseFilter;
import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.Result;
import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.UserRow;

final class UserDirectoryReportService {
    private static final int USER_BATCH_SIZE = 1000;
    private static final Comparator<String> TEXT_ORDER = new Comparator<String>() {
        @Override
        public int compare(String left, String right) {
            int insensitive = String.CASE_INSENSITIVE_ORDER.compare(left, right);
            return insensitive != 0 ? insensitive : left.compareTo(right);
        }
    };

    private final UserManager userManager;
    private final GroupManager groupManager;
    private final ApplicationRoleManager applicationRoleManager;

    UserDirectoryReportService() {
        this(
                ComponentAccessor.getUserManager(),
                ComponentAccessor.getGroupManager(),
                ComponentAccessor.getComponent(ApplicationRoleManager.class)
        );
    }

    UserDirectoryReportService(
            UserManager userManager,
            GroupManager groupManager,
            ApplicationRoleManager applicationRoleManager
    ) {
        this.userManager = userManager;
        this.groupManager = groupManager;
        this.applicationRoleManager = applicationRoleManager;
    }

    Result search(Filter filter, boolean exportAll, I18nHelper i18n) {
        Collection<ApplicationUser> allUsers = loadAllUsers();
        Map<Long, String> directoryNames = resolveDirectoryNames(allUsers, i18n);
        List<UserCandidate> matches = new ArrayList<>();
        String userNeedle = filter.getUserQuery().toLowerCase(Locale.ROOT);

        for (ApplicationUser user : allUsers) {
            if (!matchesUserQuery(user, userNeedle)
                    || !filter.getActivity().matches(user.isActive())
                    || !matchesDirectory(user, filter.getDirectoryId())
                    || !matchesGroup(user, filter.getGroupName())) {
                continue;
            }

            Boolean licensed = null;
            if (filter.getLicense() != LicenseFilter.ALL) {
                licensed = hasJiraLicense(user);
                if (!filter.getLicense().matches(licensed)) {
                    continue;
                }
            }

            matches.add(new UserCandidate(user, directoryNames.get(user.getDirectoryId()), licensed));
        }

        matches.sort(new Comparator<UserCandidate>() {
            @Override
            public int compare(UserCandidate left, UserCandidate right) {
                int username = TEXT_ORDER.compare(left.user.getUsername(), right.user.getUsername());
                if (username != 0) {
                    return username;
                }
                int displayName = TEXT_ORDER.compare(left.user.getDisplayName(), right.user.getDisplayName());
                if (displayName != 0) {
                    return displayName;
                }
                return left.user.getKey().compareTo(right.user.getKey());
            }
        });

        int totalMatches = matches.size();
        int totalPages = Math.max(1, (totalMatches + filter.getPageSize() - 1) / filter.getPageSize());
        int page = exportAll ? 1 : Math.min(filter.getPage(), totalPages);
        int fromIndex = exportAll ? 0 : Math.min((page - 1) * filter.getPageSize(), totalMatches);
        int toIndex = exportAll ? totalMatches : Math.min(fromIndex + filter.getPageSize(), totalMatches);

        List<UserRow> rows = new ArrayList<>(toIndex - fromIndex);
        for (UserCandidate candidate : matches.subList(fromIndex, toIndex)) {
            rows.add(toRow(candidate));
        }

        List<String> groupOptions = exportAll ? Collections.<String>emptyList() : sortedGroupOptions();
        List<DirectoryOption> directoryOptions =
                exportAll ? Collections.<DirectoryOption>emptyList() : sortedDirectoryOptions(directoryNames);

        return new Result(
                rows,
                groupOptions,
                directoryOptions,
                allUsers.size(),
                totalMatches,
                page,
                filter.getPageSize(),
                totalPages
        );
    }

    private Collection<ApplicationUser> loadAllUsers() {
        int totalUsers = userManager.getTotalUserCount();
        List<ApplicationUser> users = new ArrayList<>(totalUsers);
        long offset = 0;

        while (offset < totalUsers) {
            Collection<ApplicationUser> batch =
                    userManager.listApplicationUsers(offset, USER_BATCH_SIZE);
            if (batch.isEmpty()) {
                break;
            }
            users.addAll(batch);
            offset += batch.size();
        }
        return users;
    }

    private UserRow toRow(UserCandidate candidate) {
        List<String> groups = new ArrayList<>(groupManager.getGroupNamesForUser(candidate.user));
        groups.sort(TEXT_ORDER);
        boolean licensed = candidate.licensed == null
                ? hasJiraLicense(candidate.user)
                : candidate.licensed;

        return new UserRow(
                candidate.user.getUsername(),
                candidate.user.getDisplayName(),
                candidate.user.getEmailAddress(),
                candidate.user.getDirectoryId(),
                candidate.directoryName,
                groups,
                candidate.user.isActive(),
                licensed
        );
    }

    private Map<Long, String> resolveDirectoryNames(
            Collection<ApplicationUser> users,
            I18nHelper i18n
    ) {
        Map<Long, String> directoryNames = new HashMap<>();
        for (ApplicationUser user : users) {
            long directoryId = user.getDirectoryId();
            if (directoryNames.containsKey(directoryId)) {
                continue;
            }

            Directory directory = userManager.getDirectory(directoryId);
            String name = directory == null
                    ? i18n.getText("jur.directory.unknown", String.valueOf(directoryId))
                    : directory.getName();
            directoryNames.put(directoryId, name);
        }
        return directoryNames;
    }

    private List<String> sortedGroupOptions() {
        List<String> groups = new ArrayList<>(groupManager.getAllGroupNames());
        groups.sort(TEXT_ORDER);
        return groups;
    }

    private List<DirectoryOption> sortedDirectoryOptions(Map<Long, String> directoryNames) {
        List<DirectoryOption> options = new ArrayList<>();
        for (Map.Entry<Long, String> entry : directoryNames.entrySet()) {
            options.add(new DirectoryOption(entry.getKey(), entry.getValue()));
        }
        options.sort(new Comparator<DirectoryOption>() {
            @Override
            public int compare(DirectoryOption left, DirectoryOption right) {
                int name = TEXT_ORDER.compare(left.getName(), right.getName());
                return name != 0 ? name : Long.compare(left.getId(), right.getId());
            }
        });
        return options;
    }

    private boolean matchesUserQuery(ApplicationUser user, String needle) {
        return needle.isEmpty()
                || contains(user.getUsername(), needle)
                || contains(user.getDisplayName(), needle)
                || contains(user.getEmailAddress(), needle);
    }

    private boolean matchesDirectory(ApplicationUser user, Long directoryId) {
        return directoryId == null || user.getDirectoryId() == directoryId;
    }

    private boolean matchesGroup(ApplicationUser user, String groupName) {
        return groupName.isEmpty() || groupManager.isUserInGroup(user, groupName);
    }

    private boolean hasJiraLicense(ApplicationUser user) {
        return user.isActive() && applicationRoleManager.hasAnyRole(user);
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static final class UserCandidate {
        private final ApplicationUser user;
        private final String directoryName;
        private final Boolean licensed;

        private UserCandidate(ApplicationUser user, String directoryName, Boolean licensed) {
            this.user = user;
            this.directoryName = directoryName;
            this.licensed = licensed;
        }
    }
}
