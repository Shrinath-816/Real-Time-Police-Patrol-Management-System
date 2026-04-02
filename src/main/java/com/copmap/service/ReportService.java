package com.copmap.service;

import com.copmap.model.Alert;
import com.copmap.model.LocationLog;
import com.copmap.model.Patrol;
import com.copmap.model.PatrolAssignment;
import com.copmap.repository.AlertRepository;
import com.copmap.repository.LocationLogRepository;
import com.copmap.repository.PatrolAssignmentRepository;
import com.copmap.repository.PatrolRepository;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final PatrolRepository patrolRepository;
    private final PatrolAssignmentRepository assignmentRepository;
    private final LocationLogRepository locationLogRepository;
    private final AlertRepository alertRepository;

    public byte[] generatePatrolReport(Long patrolId) {
        Patrol patrol = patrolRepository.findById(patrolId)
                .orElseThrow(() -> new IllegalArgumentException("Patrol not found"));

        List<PatrolAssignment> assignments = assignmentRepository.findByPatrolId(patrolId);
        List<LocationLog> locations = locationLogRepository.findByPatrolIdOrderByTimestampDesc(patrolId);
        List<Alert> alerts = alertRepository.findByPatrolIdOrderByCreatedAtDesc(patrolId);

        Document document = new Document();
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            // Title
            Paragraph title = new Paragraph("Patrol Report: " + patrol.getTitle());
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);

            // Patrol Info
            document.add(new Paragraph("Area: " + patrol.getArea()));
            document.add(new Paragraph("Status: " + patrol.getStatus()));
            document.add(new Paragraph("Start Time: " + (patrol.getStartTime() != null ? patrol.getStartTime() : "N/A")));
            document.add(new Paragraph("End Time: " + (patrol.getEndTime() != null ? patrol.getEndTime() : "N/A")));
            document.add(new Paragraph(" "));

            // Officers
            document.add(new Paragraph("Assigned Officers:"));
            for (PatrolAssignment assignment : assignments) {
                document.add(new Paragraph("- " + assignment.getOfficer().getName() + " (" + assignment.getOfficer().getEmail() + ")"));
            }
            document.add(new Paragraph(" "));

            // Tracking Stats
            document.add(new Paragraph("Total Location Pings: " + locations.size()));
            document.add(new Paragraph("Total Alerts Generated: " + alerts.size()));
            document.add(new Paragraph(" "));

            // Alerts
            if (!alerts.isEmpty()) {
                document.add(new Paragraph("Alerts Summary:"));
                for (Alert alert : alerts) {
                    document.add(new Paragraph("- [" + alert.getCreatedAt() + "] " + alert.getType() + ": " + alert.getMessage()));
                }
            }

            document.close();

        } catch (DocumentException e) {
            throw new RuntimeException("Error generating PDF report", e);
        }

        return out.toByteArray();
    }
}
