package com.github.zhiyonglin.jira.userreport;

import com.atlassian.jira.component.ComponentAccessor;
import com.atlassian.jira.permission.GlobalPermissionKey;
import com.atlassian.jira.security.JiraAuthenticationContext;
import com.atlassian.jira.user.ApplicationUser;
import com.atlassian.jira.util.I18nHelper;
import com.atlassian.webresource.api.assembler.PageBuilderService;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.StringJoiner;

import static com.github.zhiyonglin.jira.userreport.OutputEscapers.csv;
import static com.github.zhiyonglin.jira.userreport.OutputEscapers.html;
import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.ActivityFilter;
import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.DirectoryOption;
import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.Filter;
import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.LicenseFilter;
import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.Result;
import static com.github.zhiyonglin.jira.userreport.UserDirectoryReportModel.UserRow;

public final class UserDirectoryReportServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final String RESOURCE_KEY =
            "com.github.zhiyonglin.jira.user-directory-report:report-resources";
    private static final String ACTIVE_SECTION = "admin_users_menu/users_groups_section";
    private static final String ACTIVE_TAB = "jira-user-directory-report-link";
    private static final int DEFAULT_PAGE_SIZE = 50;
    private static final Set<Integer> PAGE_SIZES =
            new HashSet<>(Arrays.asList(25, 50, 100, 250));

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setCharacterEncoding("UTF-8");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Cache-Control", "no-store");

        JiraAuthenticationContext authenticationContext = ComponentAccessor.getJiraAuthenticationContext();
        I18nHelper i18n = authenticationContext.getI18nHelper();
        ApplicationUser loggedInUser = authenticationContext.getLoggedInUser();

        if (loggedInUser == null) {
            renderError(response, HttpServletResponse.SC_UNAUTHORIZED, i18n.getText("jur.error.login"));
            return;
        }
        if (!ComponentAccessor.getGlobalPermissionManager()
                .hasPermission(GlobalPermissionKey.ADMINISTER, loggedInUser)) {
            renderError(response, HttpServletResponse.SC_FORBIDDEN, i18n.getText("jur.error.forbidden"));
            return;
        }

        Filter filter = parseFilter(request);
        boolean csvExport = "csv".equalsIgnoreCase(request.getParameter("format"));
        Result result = new UserDirectoryReportService().search(filter, csvExport, i18n);

        if (csvExport) {
            renderCsv(response, result.getRows(), i18n);
            return;
        }

        ComponentAccessor.getComponent(PageBuilderService.class)
                .assembler()
                .resources()
                .requireWebResource(RESOURCE_KEY);
        response.setContentType("text/html;charset=UTF-8");
        String baseUrl = request.getContextPath() + "/plugins/servlet/user-directory-report";
        renderPage(response.getWriter(), baseUrl, filter, result, i18n);
    }

    private void renderPage(
            PrintWriter out,
            String baseUrl,
            Filter filter,
            Result result,
            I18nHelper i18n
    ) {
        out.println("<!doctype html>");
        out.println("<html><head>");
        out.println("<meta charset=\"UTF-8\"/>");
        out.println("<title>" + html(i18n.getText("jur.page.title")) + "</title>");
        out.println("<meta name=\"decorator\" content=\"atl.admin\"/>");
        out.println("<meta name=\"admin.active.section\" content=\"" + ACTIVE_SECTION + "\"/>");
        out.println("<meta name=\"admin.active.tab\" content=\"" + ACTIVE_TAB + "\"/>");
        out.println("</head><body>");
        out.println("<div class=\"jur-page\">");
        out.println("<header class=\"jur-header\">");
        out.println("<h1>" + html(i18n.getText("jur.page.title")) + "</h1>");
        out.println("<p>" + html(i18n.getText("jur.page.description")) + "</p>");
        out.println("</header>");

        renderFilters(out, baseUrl, filter, result, i18n);
        renderSummary(out, result, i18n);
        renderTable(out, result.getRows(), i18n);
        renderPagination(out, baseUrl, filter, result, i18n);

        out.println("<div class=\"aui-message aui-message-info jur-note\">");
        out.println("<p class=\"title\"><strong>" + html(i18n.getText("jur.note.title")) + "</strong></p>");
        out.println("<p>" + html(i18n.getText("jur.note.body")) + "</p>");
        out.println("</div>");
        out.println("</div></body></html>");
    }

    private void renderFilters(
            PrintWriter out,
            String baseUrl,
            Filter filter,
            Result result,
            I18nHelper i18n
    ) {
        out.println("<form class=\"aui jur-filter\" method=\"get\" action=\"" + html(baseUrl) + "\">");
        out.println("<div class=\"jur-filter-grid\">");

        out.println("<div class=\"field-group\">");
        out.println("<label for=\"jur-user-query\">" + html(i18n.getText("jur.filter.user")) + "</label>");
        out.println("<input class=\"text\" id=\"jur-user-query\" name=\"user\" type=\"search\" value=\""
                + html(filter.getUserQuery()) + "\" placeholder=\""
                + html(i18n.getText("jur.filter.user.placeholder")) + "\"/>");
        out.println("</div>");

        out.println("<div class=\"field-group\">");
        out.println("<label for=\"jur-group\">" + html(i18n.getText("jur.filter.group")) + "</label>");
        out.println("<select class=\"select\" id=\"jur-group\" name=\"group\">");
        option(out, "", i18n.getText("jur.filter.all.groups"), filter.getGroupName().isEmpty());
        for (String group : result.getGroupOptions()) {
            option(out, group, group, group.equals(filter.getGroupName()));
        }
        out.println("</select></div>");

        out.println("<div class=\"field-group\">");
        out.println("<label for=\"jur-directory\">" + html(i18n.getText("jur.filter.directory")) + "</label>");
        out.println("<select class=\"select\" id=\"jur-directory\" name=\"directory\">");
        option(out, "", i18n.getText("jur.filter.all.directories"), filter.getDirectoryId() == null);
        for (DirectoryOption directory : result.getDirectoryOptions()) {
            option(
                    out,
                    String.valueOf(directory.getId()),
                    directory.getName() + " (" + directory.getId() + ")",
                    filter.getDirectoryId() != null && filter.getDirectoryId() == directory.getId()
            );
        }
        out.println("</select></div>");

        out.println("<div class=\"field-group\">");
        out.println("<label for=\"jur-active\">" + html(i18n.getText("jur.filter.active")) + "</label>");
        out.println("<select class=\"select\" id=\"jur-active\" name=\"active\">");
        option(out, ActivityFilter.ALL.getValue(), i18n.getText("jur.filter.all"), filter.getActivity() == ActivityFilter.ALL);
        option(out, ActivityFilter.ACTIVE.getValue(), i18n.getText("jur.status.active"), filter.getActivity() == ActivityFilter.ACTIVE);
        option(out, ActivityFilter.INACTIVE.getValue(), i18n.getText("jur.status.inactive"), filter.getActivity() == ActivityFilter.INACTIVE);
        out.println("</select></div>");

        out.println("<div class=\"field-group\">");
        out.println("<label for=\"jur-license\">" + html(i18n.getText("jur.filter.license")) + "</label>");
        out.println("<select class=\"select\" id=\"jur-license\" name=\"license\">");
        option(out, LicenseFilter.ALL.getValue(), i18n.getText("jur.filter.all"), filter.getLicense() == LicenseFilter.ALL);
        option(out, LicenseFilter.LICENSED.getValue(), i18n.getText("jur.license.yes"), filter.getLicense() == LicenseFilter.LICENSED);
        option(out, LicenseFilter.UNLICENSED.getValue(), i18n.getText("jur.license.no"), filter.getLicense() == LicenseFilter.UNLICENSED);
        out.println("</select></div>");

        out.println("<div class=\"field-group jur-page-size\">");
        out.println("<label for=\"jur-page-size\">" + html(i18n.getText("jur.filter.page.size")) + "</label>");
        out.println("<select class=\"select\" id=\"jur-page-size\" name=\"pageSize\">");
        for (Integer size : Arrays.asList(25, 50, 100, 250)) {
            option(out, String.valueOf(size), String.valueOf(size), filter.getPageSize() == size);
        }
        out.println("</select></div>");
        out.println("</div>");

        out.println("<div class=\"buttons-container jur-actions\">");
        out.println("<button class=\"aui-button aui-button-primary\" type=\"submit\">"
                + html(i18n.getText("jur.filter.apply")) + "</button>");
        out.println("<a class=\"aui-button\" href=\"" + html(baseUrl) + "\">"
                + html(i18n.getText("jur.filter.reset")) + "</a>");
        out.println("<a class=\"aui-button jur-export\" href=\""
                + html(buildUrl(baseUrl, filter, 1, "csv")) + "\">"
                + html(i18n.getText("jur.export.csv")) + "</a>");
        out.println("</div>");
        out.println("</form>");
    }

    private void renderSummary(PrintWriter out, Result result, I18nHelper i18n) {
        out.println("<div class=\"jur-summary\">"
                + html(i18n.getText(
                "jur.summary",
                String.valueOf(result.getFirstResultNumber()),
                String.valueOf(result.getLastResultNumber()),
                String.valueOf(result.getTotalMatches()),
                String.valueOf(result.getTotalUsers())
        ))
                + "</div>");
    }

    private void renderTable(PrintWriter out, List<UserRow> rows, I18nHelper i18n) {
        if (rows.isEmpty()) {
            out.println("<div class=\"aui-message aui-message-info jur-empty\">"
                    + html(i18n.getText("jur.no.results")) + "</div>");
            return;
        }

        out.println("<div class=\"jur-table-wrap\">");
        out.println("<table class=\"aui jur-table\"><thead><tr>");
        out.println("<th>" + html(i18n.getText("jur.column.user")) + "</th>");
        out.println("<th>" + html(i18n.getText("jur.column.email")) + "</th>");
        out.println("<th>" + html(i18n.getText("jur.column.directory")) + "</th>");
        out.println("<th>" + html(i18n.getText("jur.column.groups")) + "</th>");
        out.println("<th>" + html(i18n.getText("jur.column.active")) + "</th>");
        out.println("<th>" + html(i18n.getText("jur.column.license")) + "</th>");
        out.println("</tr></thead><tbody>");

        for (UserRow row : rows) {
            out.println("<tr>");
            out.println("<td><strong>" + html(row.getUsername()) + "</strong><span class=\"jur-secondary\">"
                    + html(row.getDisplayName()) + "</span></td>");
            out.println("<td>" + html(row.getEmailAddress()) + "</td>");
            out.println("<td><span>" + html(row.getDirectoryName()) + "</span><span class=\"jur-secondary\">"
                    + html(i18n.getText("jur.directory.id", String.valueOf(row.getDirectoryId())))
                    + "</span></td>");
            out.println("<td class=\"jur-groups\">" + renderGroups(row.getGroups(), i18n) + "</td>");
            out.println("<td>" + statusLozenge(row.isActive(), i18n) + "</td>");
            out.println("<td>" + licenseLozenge(row.isLicensed(), i18n) + "</td>");
            out.println("</tr>");
        }

        out.println("</tbody></table></div>");
    }

    private void renderPagination(
            PrintWriter out,
            String baseUrl,
            Filter filter,
            Result result,
            I18nHelper i18n
    ) {
        if (result.getTotalPages() <= 1) {
            return;
        }

        out.println("<nav class=\"jur-pagination\" aria-label=\""
                + html(i18n.getText("jur.pagination.label")) + "\">");
        if (result.hasPreviousPage()) {
            out.println("<a class=\"aui-button\" href=\""
                    + html(buildUrl(baseUrl, filter, result.getPage() - 1, null)) + "\">"
                    + html(i18n.getText("jur.pagination.previous")) + "</a>");
        } else {
            out.println("<button class=\"aui-button\" disabled>"
                    + html(i18n.getText("jur.pagination.previous")) + "</button>");
        }

        out.println("<span>" + html(i18n.getText(
                "jur.pagination.page",
                String.valueOf(result.getPage()),
                String.valueOf(result.getTotalPages())
        )) + "</span>");

        if (result.hasNextPage()) {
            out.println("<a class=\"aui-button\" href=\""
                    + html(buildUrl(baseUrl, filter, result.getPage() + 1, null)) + "\">"
                    + html(i18n.getText("jur.pagination.next")) + "</a>");
        } else {
            out.println("<button class=\"aui-button\" disabled>"
                    + html(i18n.getText("jur.pagination.next")) + "</button>");
        }
        out.println("</nav>");
    }

    private void renderCsv(
            HttpServletResponse response,
            List<UserRow> rows,
            I18nHelper i18n
    ) throws IOException {
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader(
                "Content-Disposition",
                "attachment; filename=\"jira-user-directory-report-" + date + ".csv\""
        );

        PrintWriter out = response.getWriter();
        out.write('\uFEFF');
        writeCsvRow(out, Arrays.asList(
                i18n.getText("jur.csv.username"),
                i18n.getText("jur.csv.display.name"),
                i18n.getText("jur.column.email"),
                i18n.getText("jur.column.directory"),
                i18n.getText("jur.csv.directory.id"),
                i18n.getText("jur.column.groups"),
                i18n.getText("jur.column.active"),
                i18n.getText("jur.column.license")
        ));

        for (UserRow row : rows) {
            writeCsvRow(out, Arrays.asList(
                    row.getUsername(),
                    row.getDisplayName(),
                    row.getEmailAddress(),
                    row.getDirectoryName(),
                    String.valueOf(row.getDirectoryId()),
                    join(row.getGroups()),
                    i18n.getText(row.isActive() ? "jur.csv.yes" : "jur.csv.no"),
                    i18n.getText(row.isLicensed() ? "jur.csv.yes" : "jur.csv.no")
            ));
        }
    }

    private void renderError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();
        out.println("<!doctype html><html><head><meta charset=\"UTF-8\"><title>Error</title></head>");
        out.println("<body><h1>" + status + "</h1><p>" + html(message) + "</p></body></html>");
    }

    private static Filter parseFilter(HttpServletRequest request) {
        String userQuery = trimmed(request.getParameter("user"));
        String groupName = trimmed(request.getParameter("group"));
        Long directoryId = positiveLong(request.getParameter("directory"));
        ActivityFilter activity = ActivityFilter.from(trimmed(request.getParameter("active")));
        LicenseFilter license = LicenseFilter.from(trimmed(request.getParameter("license")));
        int page = positiveInt(request.getParameter("page"), 1);
        int requestedPageSize = positiveInt(request.getParameter("pageSize"), DEFAULT_PAGE_SIZE);
        int pageSize = PAGE_SIZES.contains(requestedPageSize) ? requestedPageSize : DEFAULT_PAGE_SIZE;

        return new Filter(userQuery, groupName, directoryId, activity, license, page, pageSize);
    }

    private static String renderGroups(List<String> groups, I18nHelper i18n) {
        if (groups.isEmpty()) {
            return "<span class=\"jur-muted\">" + html(i18n.getText("jur.groups.none")) + "</span>";
        }

        StringBuilder rendered = new StringBuilder();
        for (String group : groups) {
            rendered.append("<span class=\"jur-group\">").append(html(group)).append("</span>");
        }
        return rendered.toString();
    }

    private static String statusLozenge(boolean active, I18nHelper i18n) {
        String css = active ? "aui-lozenge-success" : "aui-lozenge-subtle";
        String label = i18n.getText(active ? "jur.status.active" : "jur.status.inactive");
        return "<span class=\"aui-lozenge " + css + "\">" + html(label) + "</span>";
    }

    private static String licenseLozenge(boolean licensed, I18nHelper i18n) {
        String css = licensed ? "aui-lozenge-success" : "aui-lozenge-subtle";
        String label = i18n.getText(licensed ? "jur.license.yes" : "jur.license.no");
        return "<span class=\"aui-lozenge " + css + "\">" + html(label) + "</span>";
    }

    private static void option(
            PrintWriter out,
            String value,
            String label,
            boolean selected
    ) {
        out.println("<option value=\"" + html(value) + "\""
                + (selected ? " selected" : "") + ">" + html(label) + "</option>");
    }

    private static String buildUrl(String baseUrl, Filter filter, int page, String format) {
        StringBuilder url = new StringBuilder(baseUrl);
        appendParameter(url, "user", filter.getUserQuery());
        appendParameter(url, "group", filter.getGroupName());
        if (filter.getDirectoryId() != null) {
            appendParameter(url, "directory", String.valueOf(filter.getDirectoryId()));
        }
        appendParameter(url, "active", filter.getActivity().getValue());
        appendParameter(url, "license", filter.getLicense().getValue());
        appendParameter(url, "pageSize", String.valueOf(filter.getPageSize()));
        if (page > 1) {
            appendParameter(url, "page", String.valueOf(page));
        }
        if (format != null) {
            appendParameter(url, "format", format);
        }
        return url.toString();
    }

    private static void appendParameter(StringBuilder url, String name, String value) {
        if (value == null || value.isEmpty()) {
            return;
        }
        url.append(url.indexOf("?") < 0 ? '?' : '&')
                .append(urlEncode(name))
                .append('=')
                .append(urlEncode(value));
    }

    private static void writeCsvRow(PrintWriter out, List<String> values) {
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) {
                out.print(',');
            }
            out.print(csv(values.get(index)));
        }
        out.print("\r\n");
    }

    private static String join(List<String> values) {
        StringJoiner joiner = new StringJoiner("; ");
        for (String value : values) {
            joiner.add(value);
        }
        return joiner.toString();
    }

    private static String trimmed(String value) {
        return value == null ? "" : value.trim();
    }

    private static Long positiveLong(String value) {
        String trimmed = trimmed(value);
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            long parsed = Long.parseLong(trimmed);
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static int positiveInt(String value, int defaultValue) {
        String trimmed = trimmed(value);
        if (trimmed.isEmpty()) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(trimmed);
            return parsed > 0 ? parsed : defaultValue;
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    private static String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (java.io.UnsupportedEncodingException impossible) {
            throw new IllegalStateException("UTF-8 is not supported", impossible);
        }
    }
}
