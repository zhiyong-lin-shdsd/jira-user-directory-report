package com.github.zhiyonglin.jira.userreport;

import java.util.Collections;
import java.util.List;

final class UserDirectoryReportModel {
    private UserDirectoryReportModel() {
    }

    enum ActivityFilter {
        ALL("all"),
        ACTIVE("active"),
        INACTIVE("inactive");

        private final String value;

        ActivityFilter(String value) {
            this.value = value;
        }

        String getValue() {
            return value;
        }

        boolean matches(boolean active) {
            return this == ALL || (this == ACTIVE && active) || (this == INACTIVE && !active);
        }

        static ActivityFilter from(String value) {
            for (ActivityFilter filter : values()) {
                if (filter.value.equalsIgnoreCase(value)) {
                    return filter;
                }
            }
            return ALL;
        }
    }

    enum LicenseFilter {
        ALL("all"),
        LICENSED("licensed"),
        UNLICENSED("unlicensed");

        private final String value;

        LicenseFilter(String value) {
            this.value = value;
        }

        String getValue() {
            return value;
        }

        boolean matches(boolean licensed) {
            return this == ALL || (this == LICENSED && licensed) || (this == UNLICENSED && !licensed);
        }

        static LicenseFilter from(String value) {
            for (LicenseFilter filter : values()) {
                if (filter.value.equalsIgnoreCase(value)) {
                    return filter;
                }
            }
            return ALL;
        }
    }

    static final class Filter {
        private final String userQuery;
        private final String groupName;
        private final Long directoryId;
        private final ActivityFilter activity;
        private final LicenseFilter license;
        private final int page;
        private final int pageSize;

        Filter(
                String userQuery,
                String groupName,
                Long directoryId,
                ActivityFilter activity,
                LicenseFilter license,
                int page,
                int pageSize
        ) {
            this.userQuery = userQuery;
            this.groupName = groupName;
            this.directoryId = directoryId;
            this.activity = activity;
            this.license = license;
            this.page = page;
            this.pageSize = pageSize;
        }

        String getUserQuery() {
            return userQuery;
        }

        String getGroupName() {
            return groupName;
        }

        Long getDirectoryId() {
            return directoryId;
        }

        ActivityFilter getActivity() {
            return activity;
        }

        LicenseFilter getLicense() {
            return license;
        }

        int getPage() {
            return page;
        }

        int getPageSize() {
            return pageSize;
        }
    }

    static final class DirectoryOption {
        private final long id;
        private final String name;

        DirectoryOption(long id, String name) {
            this.id = id;
            this.name = name;
        }

        long getId() {
            return id;
        }

        String getName() {
            return name;
        }
    }

    static final class UserRow {
        private final String username;
        private final String displayName;
        private final String emailAddress;
        private final long directoryId;
        private final String directoryName;
        private final List<String> groups;
        private final boolean active;
        private final boolean licensed;

        UserRow(
                String username,
                String displayName,
                String emailAddress,
                long directoryId,
                String directoryName,
                List<String> groups,
                boolean active,
                boolean licensed
        ) {
            this.username = username;
            this.displayName = displayName;
            this.emailAddress = emailAddress;
            this.directoryId = directoryId;
            this.directoryName = directoryName;
            this.groups = Collections.unmodifiableList(groups);
            this.active = active;
            this.licensed = licensed;
        }

        String getUsername() {
            return username;
        }

        String getDisplayName() {
            return displayName;
        }

        String getEmailAddress() {
            return emailAddress;
        }

        long getDirectoryId() {
            return directoryId;
        }

        String getDirectoryName() {
            return directoryName;
        }

        List<String> getGroups() {
            return groups;
        }

        boolean isActive() {
            return active;
        }

        boolean isLicensed() {
            return licensed;
        }
    }

    static final class Result {
        private final List<UserRow> rows;
        private final List<String> groupOptions;
        private final List<DirectoryOption> directoryOptions;
        private final int totalUsers;
        private final int totalMatches;
        private final int page;
        private final int pageSize;
        private final int totalPages;

        Result(
                List<UserRow> rows,
                List<String> groupOptions,
                List<DirectoryOption> directoryOptions,
                int totalUsers,
                int totalMatches,
                int page,
                int pageSize,
                int totalPages
        ) {
            this.rows = Collections.unmodifiableList(rows);
            this.groupOptions = Collections.unmodifiableList(groupOptions);
            this.directoryOptions = Collections.unmodifiableList(directoryOptions);
            this.totalUsers = totalUsers;
            this.totalMatches = totalMatches;
            this.page = page;
            this.pageSize = pageSize;
            this.totalPages = totalPages;
        }

        List<UserRow> getRows() {
            return rows;
        }

        List<String> getGroupOptions() {
            return groupOptions;
        }

        List<DirectoryOption> getDirectoryOptions() {
            return directoryOptions;
        }

        int getTotalUsers() {
            return totalUsers;
        }

        int getTotalMatches() {
            return totalMatches;
        }

        int getPage() {
            return page;
        }

        int getTotalPages() {
            return totalPages;
        }

        int getFirstResultNumber() {
            return rows.isEmpty() ? 0 : ((page - 1) * pageSize) + 1;
        }

        int getLastResultNumber() {
            return rows.isEmpty() ? 0 : getFirstResultNumber() + rows.size() - 1;
        }

        boolean hasPreviousPage() {
            return page > 1;
        }

        boolean hasNextPage() {
            return page < totalPages;
        }
    }
}
