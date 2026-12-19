package com.agrelius.placementeval.io;

import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.TopicMetric;
import com.agrelius.placementeval.domain.TraitAxis;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.db.CompanyRoleMatch;
import com.agrelius.placementeval.db.LeaderboardEntry;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.scoring.RemediationAction;
import com.agrelius.placementeval.scoring.ReviewEntry;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import com.agrelius.placementeval.interfaces.ReportExporter;

/**
 * Multi-page standardized OpenPDF report exporter writing over BufferedOutputStream / FileOutputStream.
 */
public final class PdfReportExporter implements ReportExporter {

    private static final Color OBSIDIAN_HEADER = new Color(21, 21, 27);
    private static final Color COPPER_ACCENT = new Color(217, 138, 78);
    private static final Color SUBTLE_ROW = new Color(246, 244, 240);
    private static final Color TEXT_DARK = new Color(28, 28, 34);
    private static final Color TEXT_MUTED = new Color(96, 94, 90);
    private static final Color EMERALD = new Color(34, 150, 96);
    private static final Color AMBER = new Color(196, 132, 24);
    private static final Color CRIMSON = new Color(196, 54, 72);

    private static final Font TITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, OBSIDIAN_HEADER);
    private static final Font SUBTITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA, 10, TEXT_MUTED);
    private static final Font SECTION_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, COPPER_ACCENT);
    private static final Font HEADER_CELL_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
    private static final Font BODY_FONT = FontFactory.getFont(FontFactory.HELVETICA, 9, TEXT_DARK);
    private static final Font BOLD_BODY_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, TEXT_DARK);

    private static final DateTimeFormatter TS_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    @Override
    public String formatName() {
        return "PDF";
    }

    @Override
    public String fileExtension() {
        return "pdf";
    }

    @Override
    public void export(ReportExportBundle bundle, File outputFile) throws IOException {
        validateExportRequest(bundle, outputFile);

        try (FileOutputStream fos = new FileOutputStream(outputFile);
             BufferedOutputStream bos = new BufferedOutputStream(fos)) {
            Document document = new Document(PageSize.A4, 36, 36, 40, 36);
            try {
                PdfWriter.getInstance(document, bos);
                document.open();
                writePageOneOverview(document, bundle);
                document.newPage();
                writePageTwoTopicsAndPortfolio(document, bundle);
                document.newPage();
                writePageThreeCompaniesAndLeaderboard(document, bundle);
            } catch (DocumentException ex) {
                throw new IOException("Failed to build PDF readiness report: " + ex.getMessage(), ex);
            } finally {
                if (document.isOpen()) {
                    document.close();
                }
            }
            bos.flush();
        }
    }

    private void writePageOneOverview(Document document, ReportExportBundle bundle) throws DocumentException {
        UserProfile candidate = bundle.candidate();
        PlacementReadinessReport report = bundle.report();

        Paragraph title = new Paragraph("Meridian Placement Eval - Readiness Report", TITLE_FONT);
        title.setSpacingAfter(4f);
        document.add(title);

        Paragraph subtitle = new Paragraph(
                "Generated: " + TS_FMT.format(bundle.exportedAt())
                        + "  |  Attempt ID: " + report.attemptId(),
                SUBTITLE_FONT
        );
        subtitle.setSpacingAfter(14f);
        document.add(subtitle);

        addSectionHeading(document, "1. Candidate Profile");
        PdfPTable profileTable = new PdfPTable(new float[]{1.2f, 2.2f, 1.2f, 2.2f});
        profileTable.setWidthPercentage(100);
        profileTable.setSpacingAfter(12f);
        addKeyValPair(profileTable, "Full Name", candidate.fullName(), "Roll Number", candidate.rollNumber());
        addKeyValPair(profileTable, "Email", candidate.email(), "Batch", candidate.batchCode());
        addKeyValPair(profileTable, "Department", candidate.department(), "CGPA", ReportExporter.formatScore(candidate.cgpa()));
        document.add(profileTable);

        addSectionHeading(document, "2. Composite Placement Readiness Index (PRI) & Pillar Breakdown");
        PdfPTable priTable = new PdfPTable(new float[]{1.6f, 1.4f, 1.6f, 1.4f});
        priTable.setWidthPercentage(100);
        priTable.setSpacingAfter(12f);
        addHeaderRow(priTable, new String[]{"Metric", "Score", "Classification", "Status"});
        addBodyRow(priTable, 0, new String[]{
                "Composite PRI",
                ReportExporter.formatScore(report.compositePri()) + " / 100",
                report.readinessBand().displayName(),
                report.passedBlueprintThreshold() ? "Passed Blueprint" : "Below Threshold"});
        addBodyRow(priTable, 1, new String[]{
                "Weighted Test Score",
                ReportExporter.formatScore(report.testScorePct()) + "%",
                report.reviewEntries().size() + " Questions",
                report.weaknesses().size() + " Weak Topics"});
        addBodyRow(priTable, 2, new String[]{
                "Portfolio Proof Score",
                ReportExporter.formatScore(report.portfolioScorePct()) + "%",
                bundle.portfolioArtifacts().size() + " Projects",
                report.masteredTechStacks().size() + " Tech Stacks"});
        document.add(priTable);

        addSectionHeading(document, "3. Behavioral & Architectural 5-Axis Trait Profile");
        PdfPTable traitTable = new PdfPTable(new float[]{2.5f, 1.5f, 2.0f});
        traitTable.setWidthPercentage(100);
        traitTable.setSpacingAfter(12f);
        addHeaderRow(traitTable, new String[]{"Trait Axis", "Score %", "Signal"});
        int idx = 0;
        for (Map.Entry<TraitAxis, Double> entry : report.traitProfile().entrySet()) {
            String signal = entry.getValue() >= 75.0 ? "Strong" : (entry.getValue() >= 50.0 ? "Developing" : "Focus Needed");
            addBodyRow(traitTable, idx++, new String[]{
                    entry.getKey().displayName(),
                    ReportExporter.formatScore(entry.getValue()) + "%",
                    signal});
        }
        if (idx == 0) {
            addBodyRow(traitTable, 0, new String[]{"No behavioral rubric axes recorded", "-", "-"});
        }
        document.add(traitTable);

        addSectionHeading(document, "4. Weighted Test Question Breakdown (Excerpt)");
        PdfPTable reviewTable = new PdfPTable(new float[]{1.6f, 1.5f, 1.1f, 1.0f, 0.8f});
        reviewTable.setWidthPercentage(100);
        addHeaderRow(reviewTable, new String[]{"Topic", "Format", "Difficulty", "Earned / Max", "Result"});
        List<ReviewEntry> entries = report.reviewEntries();
        int limit = Math.min(12, entries.size());
        for (int i = 0; i < limit; i++) {
            ReviewEntry entry = entries.get(i);
            addBodyRow(
                    reviewTable,
                    i,
                    new String[]{
                            entry.topicDomain().displayName(),
                            entry.questionType().displayName(),
                            entry.difficultyTier().displayName(),
                            ReportExporter.formatScore(entry.earnedWeight()) + " / " + ReportExporter.formatScore(entry.maxWeight()),
                            entry.correct() ? "Optimal" : "Review"
                    }
            );
        }
        if (entries.isEmpty()) {
            addBodyRow(reviewTable, 0, new String[]{"No question responses recorded", "-", "-", "0.00 / 0.00", "-"});
        }
        document.add(reviewTable);
    }

    private void writePageTwoTopicsAndPortfolio(Document document, ReportExportBundle bundle) throws DocumentException {
        PlacementReadinessReport report = bundle.report();

        addSectionHeading(document, "5. Topic Diagnostics: Strengths, Developing, and Weaknesses");
        PdfPTable topicTable = new PdfPTable(new float[]{2.0f, 1.2f, 1.2f, 1.0f, 1.2f});
        topicTable.setWidthPercentage(100);
        topicTable.setSpacingAfter(12f);
        addHeaderRow(topicTable, new String[]{"Topic Domain", "Earned", "Max", "Accuracy %", "Mastery Band"});

        int row = 0;
        row = appendTopicRows(topicTable, report.strengths(), row);
        row = appendTopicRows(topicTable, report.developing(), row);
        row = appendTopicRows(topicTable, report.weaknesses(), row);
        if (row == 0) {
            addBodyRow(topicTable, 0, new String[]{"No topic metrics available", "0.00", "0.00", "0.00%", "-"});
        }
        document.add(topicTable);

        addSectionHeading(document, "6. Prioritized Study Remediation Roadmap");
        PdfPTable roadmapTable = new PdfPTable(new float[]{1.6f, 1.0f, 1.0f, 3.0f});
        roadmapTable.setWidthPercentage(100);
        roadmapTable.setSpacingAfter(12f);
        addHeaderRow(roadmapTable, new String[]{"Topic Domain", "Current %", "Deficit %", "Recommended Focus"});
        int remIdx = 0;
        for (RemediationAction action : report.remediationRoadmap()) {
            addBodyRow(
                    roadmapTable,
                    remIdx++,
                    new String[]{
                            action.topicDomain().displayName(),
                            ReportExporter.formatScore(action.currentAccuracyPct()) + "%",
                            ReportExporter.formatScore(action.deficitPct()) + "%",
                            action.recommendedFocus()
                    }
            );
        }
        if (remIdx == 0) {
            addBodyRow(roadmapTable, 0, new String[]{"All evaluated topics meet Strength threshold (>= 75%).", "-", "-", "Maintain mastery."});
        }
        document.add(roadmapTable);

        addSectionHeading(document, "7. Verified Portfolio Proof-of-Work Artifacts");
        PdfPTable pfTable = new PdfPTable(new float[]{1.8f, 1.3f, 1.6f, 0.8f, 0.9f});
        pfTable.setWidthPercentage(100);
        addHeaderRow(pfTable, new String[]{"Project Title", "Type", "Tech Stack", "Complexity", "Status"});
        int pfIdx = 0;
        for (PortfolioArtifact artifact : bundle.portfolioArtifacts()) {
            addBodyRow(
                    pfTable,
                    pfIdx++,
                    new String[]{
                            artifact.title(),
                            artifact.projectType().displayName(),
                            artifact.techStack(),
                            artifact.complexityScore() + "/10",
                            artifact.verifiedByEvaluator() ? "Verified" : "Pending"
                    }
            );
        }
        if (pfIdx == 0) {
            addBodyRow(pfTable, 0, new String[]{"No portfolio projects submitted", "-", "-", "-", "-"});
        }
        document.add(pfTable);
    }

    private void writePageThreeCompaniesAndLeaderboard(Document document, ReportExportBundle bundle) throws DocumentException {
        addSectionHeading(document, "8. Company Role Cutoffs & Topic Gap Deltas");
        PdfPTable companyTable = new PdfPTable(new float[]{1.4f, 1.6f, 0.9f, 0.9f, 1.8f});
        companyTable.setWidthPercentage(100);
        companyTable.setSpacingAfter(12f);
        addHeaderRow(companyTable, new String[]{"Company", "Role Title", "Min PRI", "Max Deficit", "Eligibility Bucket"});
        int matchIdx = 0;
        for (CompanyRoleMatch match : bundle.companyMatches()) {
            String bucket = match.eligibleNow()
                    ? "Eligible Now"
                    : (match.maxOverallDeficitPct() <= 15.0 ? "Within Reach" : "Target Roadmap");
            addBodyRow(
                    companyTable,
                    matchIdx++,
                    new String[]{
                            match.company().name(),
                            match.role().roleTitle(),
                            ReportExporter.formatScore(match.role().minPri()),
                            ReportExporter.formatScore(match.maxOverallDeficitPct()) + "%",
                            bucket
                    }
            );
        }
        if (matchIdx == 0) {
            addBodyRow(companyTable, 0, new String[]{"No company cutoff profiles evaluated", "-", "-", "-", "-"});
        }
        document.add(companyTable);

        addSectionHeading(document, "9. Batch Cohort Leaderboard");
        PdfPTable lbTable = new PdfPTable(new float[]{0.6f, 1.1f, 1.7f, 1.0f, 1.0f, 1.3f});
        lbTable.setWidthPercentage(100);
        addHeaderRow(lbTable, new String[]{"Rank", "Roll No", "Candidate", "Test %", "PRI", "Readiness Band"});
        int lbIdx = 0;
        for (LeaderboardEntry entry : bundle.leaderboard()) {
            addBodyRow(
                    lbTable,
                    lbIdx++,
                    new String[]{
                            "#" + entry.batchRank(),
                            entry.rollNumber(),
                            entry.fullName(),
                            ReportExporter.formatScore(entry.testScorePct()) + "%",
                            ReportExporter.formatScore(entry.compositePri()),
                            entry.readinessBand().displayName()
                    }
            );
        }
        if (lbIdx == 0) {
            addBodyRow(lbTable, 0, new String[]{"-", "-", "No leaderboard entries available", "-", "-", "-"});
        }
        document.add(lbTable);
    }

    private int appendTopicRows(PdfPTable table, List<TopicMetric> metrics, int startRow) {
        int row = startRow;
        for (TopicMetric metric : metrics) {
            Color statusColor;
            switch (metric.masteryStatus()) {
                case STRENGTH:
                    statusColor = EMERALD;
                    break;
                case DEVELOPING:
                    statusColor = AMBER;
                    break;
                case WEAKNESS:
                default:
                    statusColor = CRIMSON;
                    break;
            }
            Font statusFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, statusColor);
            Color bg = (row % 2 == 1) ? SUBTLE_ROW : Color.WHITE;
            table.addCell(bodyCell(metric.topicDomain().displayName(), BODY_FONT, bg, Element.ALIGN_LEFT));
            table.addCell(bodyCell(ReportExporter.formatScore(metric.earnedPoints()), BODY_FONT, bg, Element.ALIGN_RIGHT));
            table.addCell(bodyCell(ReportExporter.formatScore(metric.maxPoints()), BODY_FONT, bg, Element.ALIGN_RIGHT));
            table.addCell(bodyCell(ReportExporter.formatScore(metric.accuracyPct()) + "%", BOLD_BODY_FONT, bg, Element.ALIGN_RIGHT));
            table.addCell(bodyCell(metric.masteryStatus().displayName(), statusFont, bg, Element.ALIGN_LEFT));
            row++;
        }
        return row;
    }

    private static void addSectionHeading(Document document, String heading) throws DocumentException {
        Paragraph p = new Paragraph(heading, SECTION_FONT);
        p.setSpacingBefore(6f);
        p.setSpacingAfter(6f);
        document.add(p);
    }

    private static void addKeyValPair(PdfPTable table, String k1, String v1, String k2, String v2) {
        table.addCell(bodyCell(k1, BOLD_BODY_FONT, SUBTLE_ROW, Element.ALIGN_LEFT));
        table.addCell(bodyCell(v1, BODY_FONT, Color.WHITE, Element.ALIGN_LEFT));
        table.addCell(bodyCell(k2, BOLD_BODY_FONT, SUBTLE_ROW, Element.ALIGN_LEFT));
        table.addCell(bodyCell(v2, BODY_FONT, Color.WHITE, Element.ALIGN_LEFT));
    }

    private static void addHeaderRow(PdfPTable table, String[] headers) {
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, HEADER_CELL_FONT));
            cell.setBackgroundColor(OBSIDIAN_HEADER);
            cell.setPadding(6f);
            cell.setBorderColor(COPPER_ACCENT);
            table.addCell(cell);
        }
    }

    private static void addBodyRow(PdfPTable table, int rowIdx, String[] values) {
        Color bg = (rowIdx % 2 == 1) ? SUBTLE_ROW : Color.WHITE;
        for (String value : values) {
            table.addCell(bodyCell(value != null ? value : "-", BODY_FONT, bg, Element.ALIGN_LEFT));
        }
    }

    private static PdfPCell bodyCell(String text, Font font, Color bg, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setPadding(5f);
        cell.setHorizontalAlignment(align);
        cell.setBorderColor(new Color(220, 218, 212));
        return cell;
    }
}
