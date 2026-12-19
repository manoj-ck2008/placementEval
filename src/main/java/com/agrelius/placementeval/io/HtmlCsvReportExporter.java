package com.agrelius.placementeval.io;

import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.TopicMetric;
import com.agrelius.placementeval.domain.TraitAxis;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.db.CompanyRoleMatch;
import com.agrelius.placementeval.db.LeaderboardEntry;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.scoring.RemediationAction;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import com.agrelius.placementeval.interfaces.ReportExporter;

/**
 * Exports multi-section Obsidian Copper HTML and RFC-4180 CSV reports over BufferedOutputStream / FileOutputStream.
 */
public final class HtmlCsvReportExporter implements ReportExporter {

    public enum OutputFormat {
        HTML("HTML", "html"),
        CSV("CSV", "csv");

        private final String formatName;
        private final String extension;

        OutputFormat(String formatName, String extension) {
            this.formatName = formatName;
            this.extension = extension;
        }
    }

    private final OutputFormat outputFormat;

    public HtmlCsvReportExporter() {
        this(OutputFormat.HTML);
    }

    public HtmlCsvReportExporter(OutputFormat outputFormat) {
        this.outputFormat = Objects.requireNonNull(outputFormat, "outputFormat must not be null");
    }

    @Override
    public String formatName() {
        return outputFormat.formatName;
    }

    @Override
    public String fileExtension() {
        return outputFormat.extension;
    }

    @Override
    public void export(ReportExportBundle bundle, File outputFile) throws IOException {
        if (outputFormat == OutputFormat.HTML) {
            exportHtml(bundle, outputFile);
        } else {
            exportCsv(bundle, outputFile);
        }
    }

    public void exportHtml(ReportExportBundle bundle, File outputFile) throws IOException {
        validateExportRequest(bundle, outputFile);
        String html = buildHtml(bundle);
        writeUtf8Buffered(html, outputFile);
    }

    public void exportCsv(ReportExportBundle bundle, File outputFile) throws IOException {
        validateExportRequest(bundle, outputFile);
        String csv = buildCsv(bundle);
        writeUtf8Buffered(csv, outputFile);
    }

    private static void writeUtf8Buffered(String content, File outputFile) throws IOException {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        try (FileOutputStream fos = new FileOutputStream(outputFile);
             BufferedOutputStream bos = new BufferedOutputStream(fos)) {
            bos.write(bytes);
            bos.flush();
        }
    }

    private static String buildHtml(ReportExportBundle bundle) {
        UserProfile c = bundle.candidate();
        PlacementReadinessReport r = bundle.report();
        StringBuilder sb = new StringBuilder(4096);

        sb.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\">")
                .append("<title>Meridian Placement Eval - ")
                .append(ReportExporter.escapeHtml(c.fullName()))
                .append("</title><style>")
                .append("body{background:#070709;color:#F4EFE6;font-family:Manrope,Segoe UI,sans-serif;margin:0;padding:32px;}")
                .append(".card{background:#15151B;border:1px solid rgba(217,138,78,0.3);border-radius:14px;padding:20px;margin-bottom:20px;}")
                .append("h1,h2{color:#F4EFE6;margin-top:0;}h2{color:#D98A4E;font-size:18px;}")
                .append(".muted{color:#A8A095;}.mono{font-family:'JetBrains Mono',monospace;}")
                .append("table{width:100%;border-collapse:collapse;margin-top:10px;}th,td{padding:8px 10px;border-bottom:1px solid #262530;text-align:left;}")
                .append("th{color:#F0B07B;font-size:12px;text-transform:uppercase;}")
                .append(".strength{color:#3DD68C;}.developing{color:#F2B84B;}.weakness{color:#FF5D73;}")
                .append("</style></head><body>");

        sb.append("<div class=\"card\"><h1>Meridian Placement Eval - Readiness Report</h1>")
                .append("<p class=\"muted\">Candidate: <strong>").append(ReportExporter.escapeHtml(c.fullName()))
                .append("</strong> | Roll: <span class=\"mono\">").append(ReportExporter.escapeHtml(c.rollNumber()))
                .append("</span> | Batch: ").append(ReportExporter.escapeHtml(c.batchCode()))
                .append(" | CGPA: <span class=\"mono\">").append(ReportExporter.formatScore(c.cgpa())).append("</span></p>")
                .append("<p>Placement Readiness Index (PRI): <strong class=\"mono\">")
                .append(ReportExporter.formatScore(r.compositePri()))
                .append("</strong> (").append(ReportExporter.escapeHtml(r.readinessBand().displayName())).append(")"
                        + " | Test: <span class=\"mono\">").append(ReportExporter.formatScore(r.testScorePct()))
                .append("%</span> | Portfolio: <span class=\"mono\">").append(ReportExporter.formatScore(r.portfolioScorePct()))
                .append("%</span></p></div>");

        sb.append("<div class=\"card\"><h2>Topic Diagnostics</h2><table><tr><th>Topic</th><th>Earned</th><th>Max</th><th>Accuracy</th><th>Status</th></tr>");
        appendHtmlTopics(sb, r.strengths(), "strength");
        appendHtmlTopics(sb, r.developing(), "developing");
        appendHtmlTopics(sb, r.weaknesses(), "weakness");
        sb.append("</table></div>");

        sb.append("<div class=\"card\"><h2>5-Axis Trait Profile</h2><table><tr><th>Axis</th><th>Score</th></tr>");
        for (Map.Entry<TraitAxis, Double> entry : r.traitProfile().entrySet()) {
            sb.append("<tr><td>").append(ReportExporter.escapeHtml(entry.getKey().displayName()))
                    .append("</td><td class=\"mono\">").append(ReportExporter.formatScore(entry.getValue())).append("%</td></tr>");
        }
        sb.append("</table></div>");

        sb.append("<div class=\"card\"><h2>Portfolio Proofs</h2><table><tr><th>Title</th><th>Type</th><th>Tech Stack</th><th>Complexity</th><th>Verified</th></tr>");
        for (PortfolioArtifact pf : bundle.portfolioArtifacts()) {
            sb.append("<tr><td>").append(ReportExporter.escapeHtml(pf.title()))
                    .append("</td><td>").append(ReportExporter.escapeHtml(pf.projectType().displayName()))
                    .append("</td><td>").append(ReportExporter.escapeHtml(pf.techStack()))
                    .append("</td><td class=\"mono\">").append(pf.complexityScore()).append("/10</td><td>")
                    .append(pf.verifiedByEvaluator() ? "Verified" : "Pending").append("</td></tr>");
        }
        sb.append("</table></div>");

        sb.append("<div class=\"card\"><h2>Matched Companies &amp; Gap Deltas</h2><table><tr><th>Company</th><th>Role</th><th>Min PRI</th><th>Max Deficit</th><th>Status</th></tr>");
        for (CompanyRoleMatch match : bundle.companyMatches()) {
            String bucket = match.eligibleNow() ? "Eligible Now"
                    : (match.maxOverallDeficitPct() <= 15.0 ? "Within Reach" : "Target Roadmap");
            sb.append("<tr><td>").append(ReportExporter.escapeHtml(match.company().name()))
                    .append("</td><td>").append(ReportExporter.escapeHtml(match.role().roleTitle()))
                    .append("</td><td class=\"mono\">").append(ReportExporter.formatScore(match.role().minPri()))
                    .append("</td><td class=\"mono\">").append(ReportExporter.formatScore(match.maxOverallDeficitPct()))
                    .append("%</td><td>").append(bucket).append("</td></tr>");
        }
        sb.append("</table></div>");

        sb.append("<div class=\"card\"><h2>Remediation Roadmap</h2><table><tr><th>Topic</th><th>Current %</th><th>Deficit %</th><th>Focus</th></tr>");
        for (RemediationAction action : r.remediationRoadmap()) {
            sb.append("<tr><td>").append(ReportExporter.escapeHtml(action.topicDomain().displayName()))
                    .append("</td><td class=\"mono\">").append(ReportExporter.formatScore(action.currentAccuracyPct()))
                    .append("%</td><td class=\"mono\">").append(ReportExporter.formatScore(action.deficitPct()))
                    .append("%</td><td>").append(ReportExporter.escapeHtml(action.recommendedFocus())).append("</td></tr>");
        }
        sb.append("</table></div>");

        sb.append("<div class=\"card\"><h2>Batch Leaderboard</h2><table><tr><th>Rank</th><th>Roll</th><th>Name</th><th>PRI</th><th>Band</th></tr>");
        for (LeaderboardEntry lb : bundle.leaderboard()) {
            sb.append("<tr><td class=\"mono\">#").append(lb.batchRank())
                    .append("</td><td class=\"mono\">").append(ReportExporter.escapeHtml(lb.rollNumber()))
                    .append("</td><td>").append(ReportExporter.escapeHtml(lb.fullName()))
                    .append("</td><td class=\"mono\">").append(ReportExporter.formatScore(lb.compositePri()))
                    .append("</td><td>").append(ReportExporter.escapeHtml(lb.readinessBand().displayName())).append("</td></tr>");
        }
        sb.append("</table></div></body></html>");
        return sb.toString();
    }

    private static void appendHtmlTopics(StringBuilder sb, Iterable<TopicMetric> metrics, String cssClass) {
        for (TopicMetric metric : metrics) {
            sb.append("<tr><td>").append(ReportExporter.escapeHtml(metric.topicDomain().displayName()))
                    .append("</td><td class=\"mono\">").append(ReportExporter.formatScore(metric.earnedPoints()))
                    .append("</td><td class=\"mono\">").append(ReportExporter.formatScore(metric.maxPoints()))
                    .append("</td><td class=\"mono\">").append(ReportExporter.formatScore(metric.accuracyPct()))
                    .append("%</td><td class=\"").append(cssClass).append("\">")
                    .append(ReportExporter.escapeHtml(metric.masteryStatus().displayName()))
                    .append("</td></tr>");
        }
    }

    private static String buildCsv(ReportExportBundle bundle) {
        UserProfile c = bundle.candidate();
        PlacementReadinessReport r = bundle.report();
        StringBuilder sb = new StringBuilder(2048);

        sb.append("SECTION,COL_1,COL_2,COL_3,COL_4,COL_5\n");
        sb.append("CANDIDATE_SUMMARY,")
                .append(ReportExporter.escapeCsvField(c.rollNumber())).append(',')
                .append(ReportExporter.escapeCsvField(c.fullName())).append(',')
                .append(ReportExporter.escapeCsvField(ReportExporter.formatScore(r.testScorePct()))).append(',')
                .append(ReportExporter.escapeCsvField(ReportExporter.formatScore(r.portfolioScorePct()))).append(',')
                .append(ReportExporter.escapeCsvField(ReportExporter.formatScore(r.compositePri()) + " (" + r.readinessBand().code() + ")"))
                .append('\n');

        for (TopicMetric metric : r.topicMetrics().values()) {
            sb.append("TOPIC_METRICS,")
                    .append(ReportExporter.escapeCsvField(metric.topicDomain().code())).append(',')
                    .append(ReportExporter.escapeCsvField(ReportExporter.formatScore(metric.earnedPoints()))).append(',')
                    .append(ReportExporter.escapeCsvField(ReportExporter.formatScore(metric.maxPoints()))).append(',')
                    .append(ReportExporter.escapeCsvField(ReportExporter.formatScore(metric.accuracyPct()))).append(',')
                    .append(ReportExporter.escapeCsvField(metric.masteryStatus().code()))
                    .append('\n');
        }

        for (PortfolioArtifact pf : bundle.portfolioArtifacts()) {
            sb.append("PORTFOLIO_ARTIFACTS,")
                    .append(ReportExporter.escapeCsvField(pf.title())).append(',')
                    .append(ReportExporter.escapeCsvField(pf.projectType().code())).append(',')
                    .append(ReportExporter.escapeCsvField(pf.techStack())).append(',')
                    .append(ReportExporter.escapeCsvField(String.valueOf(pf.complexityScore()))).append(',')
                    .append(ReportExporter.escapeCsvField(String.valueOf(pf.verifiedByEvaluator())))
                    .append('\n');
        }

        for (CompanyRoleMatch match : bundle.companyMatches()) {
            sb.append("COMPANY_MATCHES,")
                    .append(ReportExporter.escapeCsvField(match.company().name())).append(',')
                    .append(ReportExporter.escapeCsvField(match.role().roleTitle())).append(',')
                    .append(ReportExporter.escapeCsvField(ReportExporter.formatScore(match.role().minPri()))).append(',')
                    .append(ReportExporter.escapeCsvField(ReportExporter.formatScore(match.maxOverallDeficitPct()))).append(',')
                    .append(ReportExporter.escapeCsvField(match.eligibleNow() ? "ELIGIBLE_NOW" : "GAP"))
                    .append('\n');
        }

        for (RemediationAction action : r.remediationRoadmap()) {
            sb.append("REMEDIATION_ROADMAP,")
                    .append(ReportExporter.escapeCsvField(action.topicDomain().code())).append(',')
                    .append(ReportExporter.escapeCsvField(ReportExporter.formatScore(action.currentAccuracyPct()))).append(',')
                    .append(ReportExporter.escapeCsvField(ReportExporter.formatScore(action.targetAccuracyPct()))).append(',')
                    .append(ReportExporter.escapeCsvField(ReportExporter.formatScore(action.deficitPct()))).append(',')
                    .append(ReportExporter.escapeCsvField(action.recommendedFocus()))
                    .append('\n');
        }

        return sb.toString();
    }
}
