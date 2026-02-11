package com.example.jira;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import static java.util.Map.entry;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.http.HttpStatus; // You'll likely need this too

@RestController
public class JiraBoardController {


        private final Map<String, String> STATUS_MAP = new LinkedHashMap<>() {
                {
                        put("To Do", "10000");
                        put("In Progress", "3");
                        put("In Review", "10104");
                        put("Selected for Development", "10002");
                        put("Confirmed", "10139");
                }
        };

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








        private final Map<Long, String> BOARDS = Map.ofEntries(
                        entry(343L, "Bill Management System"),
                        entry(416L, "Book Keeping Asset Accounting"),
                        entry(410L, "BSG_Grievance_Redressal"),
                        entry(342L, "Budget"),
                        entry(409L, "Cash Management"),
                        entry(415L, "Debt_Investment_Guarantee_Loan"),
                        entry(305L, "Deposit"),
                        entry(414L, "E-Reconciliation & E-Accounts"),
                        entry(307L, "E_Sanction_and_UC"),
                        entry(413L, "Internal Audit & Inspection"),
                        entry(304L, "LMS_ATS"),
                        entry(412L, "Local Fund Audit"),
                        entry(166L, "Modified HRMS"),
                        entry(341L, "Pension_PF_GI"),
                        entry(411L, "Purchase_Inventory"),
                        entry(306L, "Receipt Management"),
                        entry(376L, "Strong Room"),
                        entry(340L, "Vendor Management"),
                        entry(716L,  "Common")
                          );
        private final Map<Integer, String> CUSTOM_LABELS = new LinkedHashMap<>() {
                {
                        put(4, "1"); 
                        put(13, "2"); 
                        put(14, "3"); 
                        put(1, "4"); 
                        put(18, "5"); 
                        put(9, "6"); 
                        put(17, "7"); 
                        put(7, "8"); 
                        put(16, "9"); 
                        put(3, "10"); 
                        put(8, "11"); 
                        put(10, "12"); 
                        put(12, "13");
                        put(2, "14"); 
                        put(6, "15"); 
                        put(5, "16"); 
                        put(15, "17"); 
                        put(11, "18"); 
                        put(19,"19");
                }
        };
        
private final Map<String, Integer> WAVE_MAP = Map.ofEntries(
        Map.entry("Bill Management System", 1),
        Map.entry("Book Keeping Asset Accounting", 2),
        Map.entry("BSG_Grievance_Redressal", 1),
        Map.entry("Budget", 1),
        Map.entry("Cash Management", 2),
        Map.entry("Debt_Investment_Guarantee_Loan", 1),
        Map.entry("Deposit", 1),
        Map.entry("E-Reconciliation & E-Accounts", 1),
        Map.entry("E_Sanction_and_UC", 1),
        Map.entry("Internal Audit & Inspection", 2),
        Map.entry("LMS_ATS", 2),
        Map.entry("Local Fund Audit", 2),
        Map.entry("Modified HRMS", 1),
        Map.entry("Pension_PF_GI", 1),
        Map.entry("Purchase_Inventory", 2),
        Map.entry("Receipt Management", 1),
        Map.entry("Strong Room", 1),
        Map.entry("Vendor Management", 1)
    );
        

        private final RestTemplate restTemplate = new RestTemplate();
        private final ObjectMapper objectMapper = new ObjectMapper();

        @Value("${BASE_URL}")
        private String BASE_URL;

        @Value("${EMAIL}")
        private String EMAIL;

        @Value("${API_TOKEN}")
        private String API_TOKEN;

        @GetMapping("/jira-board-summary")
        public ResponseEntity<String> getBoardSummary() throws Exception {
                LocalDate overdueThreshold = LocalDate.now();
                Map<Long, String> sortedBoards = BOARDS.entrySet()
                                .stream()
                                .sorted(Comparator.comparing(e -> e.getValue().trim().toLowerCase()))
                                .collect(Collectors.toMap(
                                                Map.Entry::getKey,
                                                Map.Entry::getValue,
                                                (a, b) -> a,
                                                LinkedHashMap::new));
                StringBuilder html = new StringBuilder();
                html.append("<!DOCTYPE html><html><head><title>User Story Statistics</title>")
                                .append("<meta charset='UTF-8'>")
                                .append("<meta name='viewport' content='width=device-width, initial-scale=1.0'>")
                                .append("<link href='https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700&display=swap' rel='stylesheet'>")
                                .append("<script src='https://cdnjs.cloudflare.com/ajax/libs/html2pdf.js/0.10.1/html2pdf.bundle.min.js'></script>")
                                .append("<style>")
                                .append("* { margin: 0; padding: 0; box-sizing: border-box; }")
                                .append("body { font-family: 'Inter', sans-serif; background: linear-gradient(135deg, #f5f7fa 0%, #e4e8ec 50%, #d1d8e0 100%); min-height: 100vh; padding: 30px 20px; color: #1f2937; }")
                                .append(".container { max-width: 1600px; margin: 0 auto; position: relative; }")
                                .append(".header { text-align: center; margin-bottom: 30px; }")
                                .append(".header h1 { font-size: 2.5rem; font-weight: 700; background: linear-gradient(90deg, #2563eb, #7c3aed, #db2777); -webkit-background-clip: text; -webkit-text-fill-color: transparent; background-clip: text; margin-bottom: 8px; letter-spacing: -0.5px; }")
                                .append(".header h2 { font-size: 1.3rem; font-weight: 500; color: #000000; margin-bottom: 10px; }")
                                .append(".header .timestamp { font-size: 0.85rem; color: #000000; }")
                                .append(".download-btn { position: absolute; top: -5px; right: 0; background: linear-gradient(135deg, #2563eb 0%, #7c3aed 100%); color: white; border: none; padding: 12px 24px; border-radius: 12px; font-size: 0.95rem; font-weight: 600; cursor: pointer; display: flex; align-items: center; gap: 8px; transition: all 0.3s ease; box-shadow: 0 4px 15px rgba(37, 99, 235, 0.4); z-index: 1000; }")
                                .append(".download-btn:hover { transform: translateY(-2px); box-shadow: 0 6px 25px rgba(37, 99, 235, 0.5); }")
                                .append(".download-btn svg { width: 18px; height: 18px; }")
                                .append(".legend { display: flex; justify-content: center; gap: 24px; margin-bottom: 20px; flex-wrap: wrap; }")
                                .append(".legend-item { display: flex; align-items: center; gap: 8px; font-size: 0.85rem; color: #4b5563; }")
                                .append(".legend-color { width: 16px; height: 16px; border-radius: 4px; }")
                                .append(".legend-todo { background: linear-gradient(135deg, #f87171, #dc2626); }")
                                .append(".legend-progress { background: linear-gradient(135deg, #fbbf24, #d97706); }")
                                .append(".legend-review { background: linear-gradient(135deg, #60a5fa, #2563eb); }")
                                .append(".legend-confirmed { background: linear-gradient(135deg, #34d399, #059669); }")
                                .append(".table-container { background: rgba(255, 255, 255, 0.9); backdrop-filter: blur(10px); border-radius: 20px; padding: 25px; box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1); border: 1px solid rgba(0, 0, 0, 0.05); overflow-x: auto; }")
                                .append("table { border-collapse: collapse; width: 100%; }")
                                .append("th, td { ")
                                .append("  padding: 10px 8px; ")
                                .append("  text-align: center; ")
                                .append("  font-size: 1rem; ")
                                .append("  border: 1px solid #cbd5e1; ")
                                .append("}")
                                .append("thead th { background: #ffffff; color: #374151; font-weight: 600; text-transform: uppercase; font-size: 1rem; letter-spacing: 0.5px; border-bottom: 2px solid #cbd5e1; border-right: 1px solid #e5e7eb; cursor: pointer; user-select: none; transition: background 0.3s ease; position: relative; }")
                                .append("thead th:hover { background: linear-gradient(180deg, #e2e8f0 0%, #cbd5e1 100%); }")
                                .append("thead th .sort-icon { margin-left: 5px; opacity: 0.5; font-size: 0.75rem; }")
                                .append("thead th.sorted .sort-icon { opacity: 1; }")
                                .append("thead tr:first-child th:first-child { border-top-left-radius: 12px; }")
                                .append("thead tr:first-child th:last-child { border-top-right-radius: 12px; }")
                                .append("tbody tr { transition: all 0.3s ease; }")
                                .append("tbody tr:hover { background: rgba(37, 99, 235, 0.08); transform: scale(1.002); }")
                                .append("tbody td { border-bottom: 1px solid #e5e7eb; color: #4b5563; }")
                                .append("tbody td:first-child { font-weight: 600; text-align: left; padding-left: 16px; padding-right: 12px; color: #1f2937; font-size: 1rem; }")
                                .append(".total-row { background: linear-gradient(90deg, #f1f5f9 0%, #e2e8f0 100%) !important; }")
                                .append(".total-row td { font-weight: 700; color: #1f2937 !important; border-bottom: none; }")
                                .append(".total-row td:first-child { border-bottom-left-radius: 12px; }")
                                .append(".total-row td:last-child { border-bottom-right-radius: 12px; }")
                                .append(".status-bar { display: flex; height: 24px; border-radius: 6px; overflow: hidden; min-width: 120px; background: #e5e7eb; }")
                                .append(".status-bar .segment { height: 100%; transition: width 0.5s ease; display: flex; align-items: center; justify-content: center; font-size: 0.8rem; font-weight: 600; color: white; text-shadow: 0 1px 2px rgba(0,0,0,0.3); }")
                                .append(".segment-todo { background: linear-gradient(135deg, #f87171, #dc2626); }")
                                .append(".segment-progress { background: linear-gradient(135deg, #fbbf24, #d97706); }")
                                .append(".segment-review { background: linear-gradient(135deg, #60a5fa, #2563eb); }")
                                .append(".segment-confirmed { background: linear-gradient(135deg, #34d399, #059669); }")
                                .append(".badge { display: inline-block; padding: 4px 10px; border-radius: 20px; font-size: 1rem; font-weight: 600; }")
                                .append(".badge-success { background: rgba(52, 211, 153, 0.15); color: #059669; }")
                                .append(".badge-warning { background: rgba(251, 191, 36, 0.15); color: #d97706; }")
                                .append(".badge-danger { background: rgba(248, 113, 113, 0.15); color: #dc2626; }")
                                .append(".overdue-cell { color: #dc2626 !important; font-weight: 600; }")
                                .append("@keyframes fadeIn { from { opacity: 0; transform: translateY(10px); } to { opacity: 1; transform: translateY(0); } }")
                                .append("tbody tr { animation: fadeIn 0.4s ease forwards; }")
                                .append("tbody tr:nth-child(1) { animation-delay: 0.05s; } tbody tr:nth-child(2) { animation-delay: 0.1s; } tbody tr:nth-child(3) { animation-delay: 0.15s; } tbody tr:nth-child(4) { animation-delay: 0.2s; } tbody tr:nth-child(5) { animation-delay: 0.25s; } tbody tr:nth-child(6) { animation-delay: 0.3s; } tbody tr:nth-child(7) { animation-delay: 0.35s; } tbody tr:nth-child(8) { animation-delay: 0.4s; } tbody tr:nth-child(9) { animation-delay: 0.45s; } tbody tr:nth-child(10) { animation-delay: 0.5s; } tbody tr:nth-child(11) { animation-delay: 0.55s; } tbody tr:nth-child(12) { animation-delay: 0.6s; } tbody tr:nth-child(13) { animation-delay: 0.65s; } tbody tr:nth-child(14) { animation-delay: 0.7s; } tbody tr:nth-child(15) { animation-delay: 0.75s; } tbody tr:nth-child(16) { animation-delay: 0.8s; } tbody tr:nth-child(17) { animation-delay: 0.85s; } tbody tr:nth-child(18) { animation-delay: 0.9s; } tbody tr:nth-child(19) { animation-delay: 0.95s; }")
                                .append(".pdf-ready tbody tr { animation: none !important; opacity: 1 !important; }")
                                .append(".pdf-mode .header h1 { font-size: 1.5rem !important; margin-bottom: 2px !important; color: #2563eb !important; background: none !important; -webkit-text-fill-color: #2563eb !important; }")
                                .append(".pdf-mode .header h2 { font-size: 0.9rem !important; margin-bottom: 3px !important; display: inline; }")
                                .append(".pdf-mode .header .timestamp { font-size: 0.75rem !important; display: inline; margin-left: 10px; }")
                                .append(".pdf-mode .header { margin-bottom: 15px !important; }")
                                .append(".pdf-mode .table-container { padding: 15px !important; }")
                                .append(".pdf-mode th, .pdf-mode td { padding: 6px 5px !important; font-size: 0.75rem !important; }")
                                .append(".pdf-mode .badge { ")
                                .append("  font-size: 0.7rem !important; ")
                                .append("  padding: 2px 6px !important; ")
                                .append("  line-height: 1.2 !important; ")
                                .append("}")
                                .append(".pdf-mode tbody td:first-child { font-size: 0.75rem !important; }")
                                .append("@media print { body { background: white; padding: 10px; } .download-btn { display: none !important; } .table-container { box-shadow: none; border: 1px solid #ccc; padding: 10px !important; } tbody tr { opacity: 1 !important; animation: none !important; } .header h1 { font-size: 1.5rem !important; color: #2563eb !important; background: none !important; -webkit-text-fill-color: #2563eb !important; } .header h2 { font-size: 0.9rem !important; display: inline; } .header .timestamp { font-size: 0.75rem !important; display: inline; margin-left: 10px; } .header { margin-bottom: 10px !important; } th, td { padding: 6px 5px !important; font-size: 0.75rem !important; } tbody td:first-child { font-size: 0.75rem !important; } }")
                                .append("</style>")
                                .append("</head><body>")
                                .append("<div class='container' id='report-content'>")
                                .append("<button class='download-btn' onclick='downloadPDF()'>")
                                .append("<svg fill='currentColor' viewBox='0 0 20 20'>")
                                .append("<path d='M10 3a1 1 0 01.707.293l3 3a1 1 0 01-1.414 1.414L11 6.414V13a1 1 0 11-2 0V6.414L7.707 7.707a1 1 0 01-1.414-1.414l3-3A1 1 0 0110 3z'></path>")
                                .append("<path d='M3 17a1 1 0 011-1h12a1 1 0 110 2H4a1 1 0 01-1-1z'></path>")
                                .append("</svg>Download PDF</button>")
                                .append("<div class='header'>")
                                .append("<h1>IFMIS-NG</h1>")
                                .append("<h2>User Story Statistics Dashboard</h2>")
                                .append("<p class='timestamp'>Report generated on: ").append(getFormattedNow())
                                .append("</p>")
                                .append("</div>")
                                .append("<div class='table-container'>")
                                .append("<table id='statsTable'>");
                // ---- HEADER ----
                html.append("<thead>")
                                .append("<tr>")
                                .append("<th rowspan='2' onclick='sortTable(0)'>S.No <span class='sort-icon'>⇅</span></th>")
                                .append("<th rowspan='2' onclick='sortTable(1)'>Module Name <span class='sort-icon'>⇅</span></th>")
                                .append("<th rowspan='2' onclick='sortTable(2)'>Wave<span class='sort-icon'>⇅</span></th>")
                                .append("<th rowspan='2' onclick='sortTable(3)'>FRS Count <span class='sort-icon'>⇅</span></th>")
                                .append("<th rowspan='2' onclick='sortTable(4)'>FRS Coverage <span class='sort-icon'>⇅</span></th>")
                                .append("<th rowspan='2' onclick='sortTable(5)'>User Stories <span class='sort-icon'>⇅</span></th>")
                                .append("<th colspan='3' style='border-bottom: 2px solid rgba(251,191,36,0.5);'>With BEL Team</th>")
                                .append("<th colspan='5' style='border-bottom: 2px solid rgba(96,165,250,0.5);'>With DTA Team</th>")
                                .append("</tr>")
                                .append("<tr>")
                                .append("<th onclick='sortTable(6)'>To Do <span class='sort-icon'>⇅</span></th>")
                                .append("<th onclick='sortTable(7)'>In Progress <span class='sort-icon'>⇅</span></th>")
                                .append("<th onclick='sortTable(8)'>% Remaining <span class='sort-icon'>⇅</span></th>")
                                .append("<th onclick='sortTable(9)'>In Review <span class='sort-icon'>⇅</span></th>")
                                .append("<th onclick='sortTable(10)'>Overdue<br>(&gt;4 days) <span class='sort-icon'>⇅</span></th>")
                                .append("<th onclick='sortTable(11)'>% In Review <span class='sort-icon'>⇅</span></th>")
                                .append("<th onclick='sortTable(12)'>Confirmed <span class='sort-icon'>⇅</span></th>")
                                .append("<th onclick='sortTable(13)'>% Confirmed <span class='sort-icon'>⇅</span></th>")
                                .append("</tr>")
                                .append("</thead><tbody>");


                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.setAccept(List.of(MediaType.APPLICATION_JSON));
                headers.setBasicAuth(EMAIL, API_TOKEN);

                // Totals
                int totalFrs = 0;
                double totalCoverageSum = 0;
                int totalStories = 0;
                int totalTodo = 0;
                int totalInProgress = 0;
                int totalInReview = 0;
                int totalOverdue = 0;
                int totalConfirmed = 0;
                int serialNumber = 0;

try {
    for (Map.Entry<Long, String> boardEntry : sortedBoards.entrySet()) {
        serialNumber++;
        
        Long boardId = boardEntry.getKey();
        String boardName = boardEntry.getValue();
        int wave = WAVE_MAP.getOrDefault(boardName, 1);

        // ---- BOARD CONFIG ----
        String configUrl = BASE_URL + "/rest/agile/1.0/board/" + boardId + "/configuration";
        JsonNode configJson = objectMapper.readTree(
                restTemplate.exchange(configUrl, HttpMethod.GET, new HttpEntity<>(headers), String.class).getBody());
        String filterId = configJson.path("filter").path("id").asText();

        // ---- Total User Stories and Status Count ---
        int totalStoryCount = 0;
        int todo = 0, inProgress = 0, inReview = 0, confirmed = 0;
        String nextPageToken = null;
        String jql = "project = INSM AND component = \"" + boardName + "\" AND issuetype = Story";

        do {
            Map<String, Object> body = new HashMap<>();
            body.put("jql", jql);
            body.put("fields", List.of("status"));
            body.put("maxResults", 5000);
            if (nextPageToken != null) body.put("nextPageToken", nextPageToken);

            JsonNode responseNode = objectMapper.readTree(
                    restTemplate.exchange(BASE_URL + "/rest/api/3/search/jql", HttpMethod.POST, new HttpEntity<>(body, headers), String.class).getBody());
            
            JsonNode issues = responseNode.path("issues");
            totalStoryCount += issues.size();
            for (JsonNode issue : issues) {
                String statusName = issue.path("fields").path("status").path("name").asText();
                switch (statusName) {
                    case "To Do" -> todo++;
                    case "In Progress" -> inProgress++;
                    case "In Review" -> inReview++;
                    default -> confirmed++;
                }
            }
            nextPageToken = responseNode.has("nextPageToken") && !responseNode.get("nextPageToken").isNull() ? responseNode.get("nextPageToken").asText() : null;
        } while (nextPageToken != null);

        // ---- IN REVIEW OVERDUE COUNT ----
        String overdueJql = "filter=" + filterId + " AND issuetype=Story AND status=\"In Review\" AND duedate IS NOT EMPTY";
        int overdueCount = 0;
        nextPageToken = null;
        do {
            Map<String, Object> overdueBody = new HashMap<>();
            overdueBody.put("jql", overdueJql);
            overdueBody.put("fields", List.of("duedate"));
            overdueBody.put("maxResults", 5000);
            if (nextPageToken != null) overdueBody.put("nextPageToken", nextPageToken);

            JsonNode overdueResponse = objectMapper.readTree(
                    restTemplate.exchange(BASE_URL + "/rest/api/3/search/jql", HttpMethod.POST, new HttpEntity<>(overdueBody, headers), String.class).getBody());
            
            for (JsonNode issue : overdueResponse.path("issues")) {
                String dueDateStr = issue.path("fields").path("duedate").asText();
                if (!dueDateStr.isEmpty()) {
                    LocalDate dueDate = LocalDate.parse(dueDateStr);
                    if (dueDate.isBefore(LocalDate.now())) overdueCount++;
                }
            }
            nextPageToken = (overdueResponse.has("isLast") && !overdueResponse.path("isLast").asBoolean()) ? overdueResponse.path("nextPageToken").asText() : null;
        } while (nextPageToken != null);

        // ---- FRS COUNT and FRS NOT LINKED COUNT ----
        String frsJql = "project = INSM AND issuetype = FRS AND component = \"" + boardName + "\"";
        int frsCount = 0, frsNotLinkedCount = 0;
        nextPageToken = null;
        do {
            Map<String, Object> body = new HashMap<>();
            body.put("jql", frsJql);
            body.put("maxResults", 5000);
            body.put("fields", List.of("issuelinks"));
            if (nextPageToken != null) body.put("nextPageToken", nextPageToken);

            JsonNode responseNode = objectMapper.readTree(
                    restTemplate.exchange(BASE_URL + "/rest/api/3/search/jql", HttpMethod.POST, new HttpEntity<>(body, headers), String.class).getBody());
            
            JsonNode issues = responseNode.path("issues");
            for (JsonNode issue : issues) {
                frsCount++;
                JsonNode issueLinks = issue.path("fields").path("issuelinks");
                if (issueLinks.isMissingNode() || issueLinks.size() == 0) frsNotLinkedCount++;
            }
            nextPageToken = (responseNode.has("nextPageToken") && responseNode.get("nextPageToken").isTextual()) ? responseNode.path("nextPageToken").asText() : null;
        } while (nextPageToken != null);

         
                        double coveragePct = frsCount == 0 ? 0
                                        : Math.round(((double) (frsCount - frsNotLinkedCount) * 100 / frsCount) * 10)
                                                        / 10.0;
                        double remainingPct = totalStoryCount == 0 ? 0
                                        : Math.round(((double) (todo + inProgress) * 100 / totalStoryCount) * 10)
                                                        / 10.0;
                        double inReviewPct = totalStoryCount == 0 ? 0
                                        : Math.round(((double) inReview * 100 / totalStoryCount) * 10) / 10.0;
                        double confirmedPct = totalStoryCount == 0 ? 0
                                        : Math.round(((double) confirmed * 100 / totalStoryCount) * 10) / 10.0;

                        String confirmedBadge = confirmedPct == 100 ? "badge-success" : "badge-warning";
                        // ---- Add to totals ----
                        totalFrs += frsCount;
                        totalCoverageSum += coveragePct;
                        totalStories += totalStoryCount;
                        totalTodo += todo;
                        totalInProgress += inProgress;
                        totalInReview += inReview;
                        totalOverdue += overdueCount;
                        totalConfirmed += confirmed;

                        // Calculate percentages for status bar

                        double todoPctBar = totalStoryCount == 0 ? 0 : (double) todo * 100 / totalStoryCount;
                        double progressPctBar = totalStoryCount == 0 ? 0 : (double) inProgress * 100 / totalStoryCount;
                        double reviewPctBar = totalStoryCount == 0 ? 0 : (double) inReview * 100 / totalStoryCount;
                        double confirmedPctBar = totalStoryCount == 0 ? 0 : (double) confirmed * 100 / totalStoryCount;
                        String overdueClass = overdueCount > 0 ? "overdue-cell" : "";
                        String coverageBadge = coveragePct >= 90 ? "badge-success"
                                        : (coveragePct >= 70 ? "badge-warning" : "badge-danger");
                                        html.append("<tr>")
                                        .append("<td>")
                                        .append(CUSTOM_LABELS.getOrDefault(serialNumber, String.valueOf(serialNumber)))
                                        .append("</td>")
                                        .append("<td>").append(boardName).append("</td>")
                                         .append("<td>").append(wave).append("</td>")
                                        .append("<td>").append(frsCount).append("</td>")
                                        .append("<td><span class='badge ").append(coverageBadge).append("'>")
                                        .append(coveragePct).append("%</span></td>")
                                        .append("<td>").append(totalStoryCount).append("</td>")
                                        .append("<td>").append(todo).append("</td>")
                                        .append("<td>").append(inProgress).append("</td>")
                                        .append("<td><span class='badge badge-warning'>").append(remainingPct)
                                        .append("%</span></td>")
                                        .append("<td>").append(inReview).append("</td>")
                                        .append("<td class='").append(overdueClass).append("'>").append(overdueCount)
                                        .append("</td>")
                                        .append("<td>").append(inReviewPct).append("%</td>")
                                        .append("<td>").append(confirmed).append("</td>")
                        
                                        .append("<td><span class='badge ").append(confirmedBadge).append("'>")
                                        .append(confirmedPct).append("%</span></td>")
                                        .append("</tr>");
                }

                // ---- TOTAL ROW ----

                double totalTodoPct = totalStories == 0 ? 0 : (double) totalTodo * 100 / totalStories;
                double totalProgressPct = totalStories == 0 ? 0 : (double) totalInProgress * 100 / totalStories;
                double totalReviewPct = totalStories == 0 ? 0 : (double) totalInReview * 100 / totalStories;
                double totalConfirmedPct = totalStories == 0 ? 0 : (double) totalConfirmed * 100 / totalStories;


                html.append("<tr class='total-row'>")
                                .append("<td></td>")
                                .append("<td>Total</td>")
                                  .append("<td>-</td>")
                                .append("<td>").append(totalFrs).append("</td>")
                                .append("<td>-</td>")
                                .append("<td>").append(totalStories).append("</td>")
                                .append("<td>").append(totalTodo).append("</td>")
                                .append("<td>").append(totalInProgress).append("</td>")
                                .append("<td>-</td>")
                                .append("<td>").append(totalInReview).append("</td>")
                                .append("<td>").append(totalOverdue).append("</td>")
                                .append("<td>-</td>")
                                .append("<td>").append(totalConfirmed).append("</td>")
                                .append("<td>-</td>")
                                .append("</tr>");
                html.append("</tbody></table></div></div>");
                html.append("<script>")
                .append("let sortDirection = {};")
                .append("function sortTable(columnIndex) {")
                .append("  const table = document.getElementById('statsTable');")
                .append("  const tbody = table.querySelector('tbody');")
                .append("  const rows = Array.from(tbody.querySelectorAll('tr:not(.total-row)'));")
                .append("  const totalRow = tbody.querySelector('.total-row');")
                .append("  sortDirection[columnIndex] = !sortDirection[columnIndex];")
                .append("  const dir = sortDirection[columnIndex] ? 1 : -1;")
                .append("  rows.sort((a, b) => {")
                .append("    let aVal = a.cells[columnIndex].textContent.trim().replace('%','');")
                .append("    let bVal = b.cells[columnIndex].textContent.trim().replace('%','');")
                .append("    const aNum = parseFloat(aVal);")
                .append("    const bNum = parseFloat(bVal);")
                .append("    if (!isNaN(aNum) && !isNaN(bNum)) return (aNum - bNum) * dir;")
                .append("    return aVal.localeCompare(bVal) * dir;")
                .append("  });")
                .append("  rows.forEach(r => tbody.appendChild(r));")
                .append("  if (totalRow) tbody.appendChild(totalRow);")
                .append("}")
                .append("function downloadPDF() {")
                .append("  const btn = document.querySelector('.download-btn');")
                .append("  btn.disabled = true;")
                .append("  const originalText = btn.innerHTML;")
                .append("  btn.innerHTML = '<svg fill=\"currentColor\" viewBox=\"0 0 20 20\"><path d=\"M10 3a1 1 0 01.707.293l3 3a1 1 0 01-1.414 1.414L11 6.414V13a1 1 0 11-2 0V6.414L7.707 7.707a1 1 0 01-1.414-1.414l3-3A1 1 0 0110 3z\"></path><path d=\"M3 17a1 1 0 011-1h12a1 1 0 110 2H4a1 1 0 01-1-1z\"></path></svg>Generating...';")
                .append("  setTimeout(function() {")
                .append("    const allRows = document.querySelectorAll('tbody tr');")
                .append("    allRows.forEach(function(row) {")
                .append("      row.style.opacity = '1';")
                .append("      row.style.animation = 'none';")
                .append("    });")
                .append("    const container = document.querySelector('.container');")
                .append("    container.classList.add('pdf-mode');")
                .append("    btn.style.display = 'none';")
                .append("    const element = container;")
                .append("    const opt = {")
                .append("      margin: [8, 8, 8, 8],")
                .append("      filename: 'IFMIS-NG_UserStory_Statistics_' + new Date().toISOString().split('T')[0] + '.pdf',")
                .append("      image: { type: 'jpeg', quality: 0.98 },")
                .append("      html2canvas: { scale: 1.8, useCORS: true, logging: false, letterRendering: true, backgroundColor: '#ffffff' },")
                .append("      jsPDF: { unit: 'mm', format: 'a3', orientation: 'landscape' }")
                .append("    };")
                .append("      html2pdf().set(opt).from(element).save().then(function() {")
                .append("      container.classList.remove('pdf-mode');")
                .append("      btn.style.display = 'flex';")
                .append("      btn.disabled = false;")
                .append("      btn.innerHTML = originalText;")
                .append("    }).catch(function(err) {")
                .append("      container.classList.remove('pdf-mode');")
                .append("      container.classList.remove('pdf-mode');")
                .append("      btn.style.display = 'flex';")
                .append("      btn.disabled = false;")
                .append("      btn.innerHTML = originalText;")
                .append("      alert('Error generating PDF. Please try again.');")
                .append("      console.error('PDF Error:', err);")
                .append("    });")
                .append("  }, 1000);")
                .append("}")
                // 👇 ADD THIS PART
                .append("window.addEventListener('load', function () {")
                .append("  sortDirection[0] = false;") // ascending
                .append("  sortTable(0);")             // S.No
                .append("});")
               .append("</script>");
                html.append("</body></html>");
           
        // GENTLE DELAY: Essential to prevent hitting the limit in the first place
        try { Thread.sleep(150); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
    }
 catch (HttpClientErrorException.TooManyRequests e) {
        // WRAP: Convert the String from getRateLimitHtml() into a ResponseEntity
        return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Content-Type", "text/html")
                .body(getRateLimitHtml()); 

    } catch (Exception e) {
        // WRAP: Convert the error message string into a ResponseEntity
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .header("Content-Type", "text/html")
                .body("<html><body><h2>Error generating dashboard: " + e.getMessage() + "</h2></body></html>");
    }
         return ResponseEntity.ok().contentType(MediaType.TEXT_HTML) .body(html.toString());     
}

// Separate helper method for the Error UI
private String getRateLimitHtml() {
    return "<!DOCTYPE html><html><head><style>" +
           "body { font-family: sans-serif; background: #f4f5f7; display: flex; align-items: center; justify-content: center; height: 100vh; margin: 0; }" +
           ".box { background: white; padding: 40px; border-radius: 8px; box-shadow: 0 4px 10px rgba(0,0,0,0.1); text-align: center; max-width: 400px; }" +
           "h1 { color: #de350b; font-size: 22px; } p { color: #5e6c84; } " +
           ".btn { background: #0052cc; color: white; border: none; padding: 10px 20px; border-radius: 3px; cursor: pointer; font-weight: bold; margin-top: 20px; }" +
           "</style></head><body><div class='box'>" +
           "<h1> Jira Rate Limit Reached</h1>" +
           "<p>We've sent too many requests to Jira in a short time. Please wait about 60 seconds and try again.</p>" +
           "<button class='btn' onclick='location.reload()'>Refresh Dashboard</button>" +  "</div></body></html>";
     
      }    
}    
                       
            
        
      

