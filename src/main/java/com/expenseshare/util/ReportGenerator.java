package com.expenseshare.util;

import com.expenseshare.model.Category;
import com.expenseshare.model.Expense;
import com.expenseshare.dao.ExpenseDAO;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.util.List;

public class ReportGenerator {

    public static String generateExpensePDF(List<Expense> expenses, LocalDate startDate, LocalDate endDate,
            ExpenseDAO expenseDAO) throws Exception {
        File file = new File(System.getProperty("user.home"),
                "ExpenseReport_" + System.currentTimeMillis() + ".pdf");

        Document document = new Document(PageSize.A4);
        PdfWriter.getInstance(document, new FileOutputStream(file));
        document.open();

        // Font styles
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, java.awt.Color.DARK_GRAY);
        Font subHeaderFont = FontFactory.getFont(FontFactory.HELVETICA, 12, java.awt.Color.GRAY);
        Font tableHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, java.awt.Color.WHITE);
        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 10, java.awt.Color.BLACK);

        // Header
        Paragraph title = new Paragraph("Expense Splitter - Financial Report", headerFont);
        title.setAlignment(Element.ALIGN_CENTER);
        document.add(title);

        Paragraph range = new Paragraph("Reporting Period: " +
                (startDate != null ? startDate : "Beginning") + " to " +
                (endDate != null ? endDate : "Today"), subHeaderFont);
        range.setAlignment(Element.ALIGN_CENTER);
        range.setSpacingAfter(20);
        document.add(range);

        // Table
        PdfPTable table = new PdfPTable(5); // Date, Title, Category, Amount, Converted
        table.setWidthPercentage(100);
        table.setWidths(new float[] { 15, 30, 20, 15, 20 });

        // Table Headers
        String[] headers = { "Date", "Title", "Category", "Amount", "Base (USD)" };
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, tableHeaderFont));
            cell.setBackgroundColor(new java.awt.Color(99, 102, 241)); // Indigo
            cell.setPadding(8);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(cell);
        }

        double totalBase = 0;
        List<Category> categories = expenseDAO.getCategories();
        for (Expense e : expenses) {
            table.addCell(new PdfPCell(new Phrase(e.getExpenseDate().toString(), cellFont)));
            table.addCell(new PdfPCell(new Phrase(e.getTitle(), cellFont)));

            String cat = "None";
            if (e.getCategoryId() != null) {
                cat = categories.stream()
                        .filter(c -> c.getId() == e.getCategoryId())
                        .map(Category::getName)
                        .findFirst().orElse("Unknown");
            }
            table.addCell(new PdfPCell(new Phrase(cat, cellFont)));
            table.addCell(new PdfPCell(new Phrase(String.format("%.2f %s", e.getAmount(), e.getCurrency()), cellFont)));
            table.addCell(new PdfPCell(new Phrase(String.format("%.2f", e.getConvertedAmount()), cellFont)));
            totalBase += e.getConvertedAmount().doubleValue();
        }

        document.add(table);

        // Totals
        Paragraph footer = new Paragraph("\nTotal Expenses (Base Currency): " + String.format("%.2f USD", totalBase),
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12));
        footer.setAlignment(Element.ALIGN_RIGHT);
        document.add(footer);

        document.close();
        return file.getAbsolutePath();
    }
}
