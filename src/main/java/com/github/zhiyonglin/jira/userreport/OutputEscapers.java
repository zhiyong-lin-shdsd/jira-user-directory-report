package com.github.zhiyonglin.jira.userreport;

final class OutputEscapers {
    private OutputEscapers() {
    }

    static String html(String value) {
        if (value == null) {
            return "";
        }

        StringBuilder escaped = new StringBuilder(value.length() + 16);
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '&':
                    escaped.append("&amp;");
                    break;
                case '<':
                    escaped.append("&lt;");
                    break;
                case '>':
                    escaped.append("&gt;");
                    break;
                case '"':
                    escaped.append("&quot;");
                    break;
                case '\'':
                    escaped.append("&#39;");
                    break;
                default:
                    escaped.append(character);
            }
        }
        return escaped.toString();
    }

    static String csv(String value) {
        String safeValue = spreadsheetSafe(value == null ? "" : value);
        return "\"" + safeValue.replace("\"", "\"\"") + "\"";
    }

    private static String spreadsheetSafe(String value) {
        int firstContent = 0;
        while (firstContent < value.length() && Character.isWhitespace(value.charAt(firstContent))) {
            firstContent++;
        }
        if (firstContent >= value.length()) {
            return value;
        }

        char first = value.charAt(firstContent);
        if (first == '=' || first == '+' || first == '-' || first == '@') {
            return "'" + value;
        }
        return value;
    }
}
