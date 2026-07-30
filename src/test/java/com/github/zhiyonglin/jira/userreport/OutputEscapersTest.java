package com.github.zhiyonglin.jira.userreport;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class OutputEscapersTest {
    @Test
    public void escapesHtmlSpecialCharacters() {
        assertEquals(
                "&lt;a title=&quot;x&quot;&gt;Tom &amp; &#39;Jerry&#39;&lt;/a&gt;",
                OutputEscapers.html("<a title=\"x\">Tom & 'Jerry'</a>")
        );
    }

    @Test
    public void quotesCsvAndEscapesEmbeddedQuotes() {
        assertEquals("\"one,\"\"two\"\"\"", OutputEscapers.csv("one,\"two\""));
    }

    @Test
    public void neutralizesSpreadsheetFormulas() {
        assertEquals("\"'=HYPERLINK(\"\"https://example.invalid\"\")\"", OutputEscapers.csv(
                "=HYPERLINK(\"https://example.invalid\")"
        ));
        assertEquals("\"'  +1\"", OutputEscapers.csv("  +1"));
    }
}
