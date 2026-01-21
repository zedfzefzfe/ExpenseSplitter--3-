package com.expenseshare.service;

import com.expenseshare.model.Expense;
import com.expenseshare.model.ExpenseGroup;
import com.expenseshare.model.SettlementTransaction;
// import com.itextpdf.kernel.pdf.PdfDocument;
// import com.itextpdf.kernel.pdf.PdfWriter;
// import com.itextpdf.layout.Document;
// import com.itextpdf.layout.element.Paragraph;
// import com.itextpdf.layout.element.Table;

import java.io.File;
import java.util.List;

/**
 * Service to generate PDF reports (Currently disabled due to dependency
 * conflicts).
 */
public class ReportService {

    public void generateGroupReport(ExpenseGroup group, List<Expense> expenses, List<SettlementTransaction> settlements,
            File dest) throws Exception {
        /*
         * PdfWriter writer = new PdfWriter(dest);
         * PdfDocument pdf = new PdfDocument(writer);
         * Document document = new Document(pdf);
         * 
         * // Header
         * document.add(new Paragraph("Expense Report: " +
         * group.getName()).setFontSize(20).setBold());
         * document.add(new Paragraph("Description: " + (group.getDescription() != null
         * ? group.getDescription() : "")));
         * document.add(new Paragraph("Base Currency: " + group.getBaseCurrency()));
         * document.add(new Paragraph("\n"));
         * 
         * // Expenses Table
         * document.add(new Paragraph("Expense History").setFontSize(16).setBold());
         * float[] columnWidths = {2, 4, 2, 1, 2, 2}; // Date, Title, Amount, Curr,
         * Conv, Payer
         * Table table = new Table(columnWidths);
         * 
         * table.addHeaderCell("Date");
         * table.addHeaderCell("Title");
         * table.addHeaderCell("Amount");
         * table.addHeaderCell("Curr");
         * table.addHeaderCell("Converted");
         * table.addHeaderCell("Paid By");
         * 
         * for (Expense e : expenses) {
         * table.addCell(e.getExpenseDate().toString());
         * table.addCell(e.getTitle());
         * table.addCell(e.getAmount().toPlainString());
         * table.addCell(e.getCurrency());
         * table.addCell(e.getConvertedAmount().toPlainString());
         * table.addCell(String.valueOf(e.getPaidBy()));
         * }
         * document.add(table);
         * 
         * document.add(new Paragraph("\n"));
         * 
         * // Settlements
         * document.add(new
         * Paragraph("Suggested Settlements").setFontSize(16).setBold());
         * if (settlements.isEmpty()) {
         * document.add(new Paragraph("No pending settlements."));
         * } else {
         * for (SettlementTransaction s : settlements) {
         * document.add(new Paragraph(String.format("User %d pays User %d: %s %s",
         * s.getFromUserId(), s.getToUserId(), s.getAmount(), s.getCurrency())));
         * }
         * }
         * 
         * document.close();
         */
        System.out.println("PDF Reporting is temporarily disabled.");
    }
}
