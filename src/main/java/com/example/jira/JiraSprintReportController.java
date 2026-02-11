package com.example.jira;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
public class JiraSprintReportController {

    @Value("${BASE_URL}")
    private String BASE_URL;

    @Value("${EMAIL}")
    private String EMAIL;

    @Value("${API_TOKEN}")
    private String API_TOKEN;

    private static final int SPRINT_ID = 301; // 👈 Sprint-1 ID

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final List<String> MODULES = List.of(
            "Bill Management System",
            "Book Keeping Asset Accounting",
            "BSG_Grievance_Redressal",
            "Budget",
            "Cash Management",
            "Debt_Investment_Guarantee_Loan",
            "Deposit",
            "E-Reconciliation & E-Accounts",
            "E_Sanction_and_UC",
            "Internal Audit & Inspection",
            "LMS_ATS",
            "Local Fund Audit",
            "Modified HRMS",
            "Pension_PF_GI",
            "Purchase_Inventory",
            "Receipt Management",
            "Strong Room",
            "Vendor Management"
    );

    private static final List<String> SUBTASK_STATUSES = List.of(
            "IN DEVELOPMENT",
            "IN DBA REVIEW",
            "IN UI/UX",
            "IN TESTING",
            "IN QA",
            // "IN UAT",
            "DONE"
    );

    // =====================================================
    // DATE FORMATTERS
    // =====================================================
    private String formatIndianDate(String isoDateTime) {
        LocalDate date = OffsetDateTime.parse(isoDateTime).toLocalDate();
        int day = date.getDayOfMonth();

        String suffix;
        if (day >= 11 && day <= 13) suffix = "th";
        else switch (day % 10) {
            case 1 -> suffix = "st";
            case 2 -> suffix = "nd";
            case 3 -> suffix = "rd";
            default -> suffix = "th";
        }

        return day + suffix + " " +
                date.format(DateTimeFormatter.ofPattern("MMM yyyy"));
    }


      private String getFormattedNow() {

                ZonedDateTime istNow = ZonedDateTime.now(ZoneId.of("Asia/Kolkata"));

                int day = istNow.getDayOfMonth();

                String suffix;
                if (day >= 11 && day <= 13) {
                        suffix = "th";
                } else {
                        switch (day % 10) {
                        case 1 -> suffix = "st";
                        case 2 -> suffix = "nd";
                        case 3 -> suffix = "rd";
                        default -> suffix = "th";
                        }
                }

                DateTimeFormatter formatter =
                        DateTimeFormatter.ofPattern("dd MMM yyyy hh:mm:ss a");

                String formatted =
                        istNow.format(formatter).substring(3).toLowerCase();

                return day + suffix + " " + formatted + " IST";
}


    // =====================================================
    @GetMapping("/jira-sprint-board")
    public ResponseEntity<String> generateSprintHtmlReport() throws Exception {

        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(EMAIL, API_TOKEN);
        headers.setContentType(MediaType.APPLICATION_JSON);

        // -------------------------------------------------
        // FETCH SPRINT METADATA
        // -------------------------------------------------
        JsonNode sprintJson = objectMapper.readTree(
                restTemplate.exchange(
                        BASE_URL + "/rest/agile/1.0/sprint/" + SPRINT_ID,
                        HttpMethod.GET,
                        new HttpEntity<>(headers),
                        String.class
                ).getBody()
        );

        String sprintName = sprintJson.path("name").asText();
        String sprintStart = formatIndianDate(sprintJson.path("startDate").asText());
        String sprintEnd = formatIndianDate(sprintJson.path("endDate").asText());

        // -------------------------------------------------
        StringBuilder html = new StringBuilder();

        html.append("<html><head><title>")
            .append(sprintName)
            .append(" Status Report</title>")
            .append("<style>")
            .append("body{font-family:Arial;} table{border-collapse:collapse;width:98%;margin:auto;}")
            .append("th,td{border:1px solid #444;padding:6px;text-align:center;} th{background:#f2f2f2;}")
            .append("</style></head><body>");

        html.append("<h1 style='text-align:center;'>IFMIS-NG</h1>");
        html.append("<h2 style='text-align:center'>")
            .append(sprintName)
            .append(" Status Report</h2>");

        // 👇 Sprint duration line
        html.append("<p style='text-align:center;font-weight:bold;'>")
            .append("Sprint Duration: ")
            .append(sprintStart)
            .append("  to  ")
            .append(sprintEnd)
            .append("</p>");

            html.append("<p style='text-align:center'>Report generated on: ").append(getFormattedNow())
            .append("</p>");

        // html.append("<p style='text-align:center'>Generated on: ")
        //     .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm:ss")))
            

        // -------------------------------------------------
        // TABLE HEADER
        // -------------------------------------------------
        html.append("<table><tr>")
            .append("<th>Module Name</th>")
            .append("<th>FRS <br> Coverage (%)</th>")
            .append("<th>FRS Count</th>")
            .append("<th>User Story <br> Count</th>")
            .append("<th>").append(sprintName).append("<br>User Story Count</th>")
            .append("<th>Total <br> Subtasks</th>");
            html.append("<th>IN <br> DEVELOPMENT</th>");
            html.append("<th>IN <br> DBA REVIEW</th>");
            html.append("<th>IN UI/UX</th>");
            html.append("<th>IN <br> TESTING</th>");
            html.append("<th>IN QA</th>");
            // html.append("<th>IN UAT</th>");
            html.append("<th>DONE</th>");   


        html.append("<th>Completed<br>User Stories</th>")
            .append("</tr>");

        int totalFrs = 0, totalStories = 0, totalSprintStories = 0,
            totalCompletedStories = 0, totalSubtasks = 0;

        Map<String, Integer> grandStatus = new LinkedHashMap<>();
        SUBTASK_STATUSES.forEach(s -> grandStatus.put(s, 0));

        // -------------------------------------------------
        // MODULE LOOP
        // -------------------------------------------------
        for (String module : MODULES) {

            int frsCount = getCount(
                    "project = INSM AND issuetype = FRS AND component = \"" + module + "\"",
                    headers
            );

     String frsNotLinkedJql = "project = INSM AND issuetype = FRS AND component = \"" + module
                                        + "\" AND issueLinkType IS EMPTY";
                        int frsNotLinked= objectMapper.readTree(
                                        restTemplate.exchange(BASE_URL + "/rest/api/3/search/jql",
                                                        HttpMethod.POST,
                                                        new HttpEntity<>(Map.of("jql", frsNotLinkedJql, "maxResults",
                                                                        5000), headers),
                                                        String.class).getBody())
                                        .path("issues").size();

            double coveragePct = frsCount == 0 ? 0 :
                    Math.round(((double) (frsCount - frsNotLinked) * 100 / frsCount) * 10) / 10.0;

            int totalStoryCount = getCount(
                    "project = INSM AND issuetype = Story AND component = \"" + module + "\"",
                    headers
            );

            String sprintJql =
                    "project = INSM AND sprint = \"" + sprintName + "\" AND issuetype = Story AND component = \"" + module + "\"";
// String sprintJql =
//     "project = INSM AND sprint = \"POC Sprint\" AND issuetype = Story AND component = \"" + module + "\"";

            JsonNode issues = objectMapper.readTree(
                    restTemplate.exchange(
                            BASE_URL + "/rest/api/3/search/jql",
                            HttpMethod.POST,
                            new HttpEntity<>(Map.of(
                                    "jql", sprintJql,
                                    "fields", List.of("status", "subtasks"),
                                    "maxResults", 5000
                            ), headers),
                            String.class
                    ).getBody()
            ).path("issues");

            int sprintStories = issues.size();
            int completedStories = 0;
            int subtaskCount = 0;

            Map<String, Integer> statusCount = new LinkedHashMap<>();
            SUBTASK_STATUSES.forEach(s -> statusCount.put(s, 0));

            for (JsonNode issue : issues) {

                // ✅ Story completed ONLY if status = Done
                if (issue.path("fields").path("status").path("name")
                        .asText().equalsIgnoreCase("Done")) {
                    completedStories++;
                }

                for (JsonNode subtask : issue.path("fields").path("subtasks")) {
                    subtaskCount++;
                    String st = subtask.path("fields").path("status").path("name")
                            .asText().toUpperCase().trim();
                    statusCount.computeIfPresent(st, (k, v) -> v + 1);
                }
            }

            totalFrs += frsCount;
            totalStories += totalStoryCount;
            totalSprintStories += sprintStories;
            totalCompletedStories += completedStories;
            totalSubtasks += subtaskCount;

            statusCount.forEach((k, v) ->
                    grandStatus.put(k, grandStatus.get(k) + v));

            html.append("<tr>")
                .append("<td>").append(module).append("</td>")
                .append("<td>").append(coveragePct).append("%</td>")
                .append("<td>").append(frsCount).append("</td>")
                .append("<td>").append(totalStoryCount).append("</td>")
                .append("<td>").append(sprintStories).append("</td>")
                .append("<td>").append(subtaskCount).append("</td>");

            for (String s : SUBTASK_STATUSES) {
                html.append("<td>").append(statusCount.get(s)).append("</td>");
            }

            html.append("<td>").append(completedStories).append("</td>")
                .append("</tr>");
        }

        // -------------------------------------------------
        // TOTAL ROW
        // -------------------------------------------------
        html.append("<tr style='font-weight:bold;background:#e0e0e0'>")
            .append("<td>Total</td>")
            .append("<td>-</td>")
            .append("<td>").append(totalFrs).append("</td>")
            .append("<td>").append(totalStories).append("</td>")
            .append("<td>").append(totalSprintStories).append("</td>")
            .append("<td>").append(totalSubtasks).append("</td>");

        for (String s : SUBTASK_STATUSES) {
            html.append("<td>").append(grandStatus.get(s)).append("</td>");
        }

        html.append("<td>").append(totalCompletedStories).append("</td>")
            .append("</tr></table></body></html>");

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(html.toString());
    }

    // =====================================================
    private int getCount(String jql, HttpHeaders headers) throws Exception {
        JsonNode root = objectMapper.readTree(
                restTemplate.exchange(
                        BASE_URL + "/rest/api/3/search/jql",
                        HttpMethod.POST,
                        new HttpEntity<>(Map.of("jql", jql, "maxResults", 5000), headers),
                        String.class
                ).getBody()
        );
        return root.path("issues").size();
    }
}