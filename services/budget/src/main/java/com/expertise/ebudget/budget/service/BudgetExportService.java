package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.activity.ActivityResponse;
import com.expertise.ebudget.budget.entity.budget.BudgetResponse;
import com.expertise.ebudget.budget.entity.subActivity.SubActivityResponse;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class BudgetExportService {

    private static final Logger log = LoggerFactory.getLogger(BudgetExportService.class);

    private final BudgetService budgetService;

    /**
     * Export a budget to a printable HTML page (browser print → PDF).
     * Returns UTF-8 HTML bytes with @media print styles.
     */
    public byte[] exportBudgetToHtml(Long budgetId) {
        log.info("Generating HTML export for budget {}", budgetId);
        BudgetResponse budget = budgetService.getBudgetById(budgetId);

        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang='fr'><head><meta charset='UTF-8'>")
          .append("<title>Budget ").append(budget.year()).append("</title>")
          .append("<style>")
          .append("body{font-family:Arial,sans-serif;font-size:12px;color:#222;margin:20px}")
          .append("h1{font-size:18px;text-align:center;margin-bottom:4px}")
          .append("h2{font-size:14px;margin-top:24px;border-bottom:2px solid #1a3c6e;padding-bottom:4px;color:#1a3c6e}")
          .append(".meta{text-align:center;color:#555;margin-bottom:16px}")
          .append("table{width:100%;border-collapse:collapse;margin-top:8px}")
          .append("th{background:#1a3c6e;color:#fff;padding:6px 8px;text-align:left;font-size:11px}")
          .append("td{padding:5px 8px;border-bottom:1px solid #ddd}")
          .append("tr:nth-child(even){background:#f5f7fa}")
          .append(".activity-row td{background:#e8edf5;font-weight:bold}")
          .append(".total-row td{background:#1a3c6e;color:#fff;font-weight:bold}")
          .append(".right{text-align:right}")
          .append(".badge{display:inline-block;padding:2px 8px;border-radius:10px;font-size:10px;font-weight:bold}")
          .append(".badge-draft{background:#fef3c7;color:#92400e}")
          .append(".badge-approved{background:#d1fae5;color:#065f46}")
          .append(".badge-submitted{background:#dbeafe;color:#1e40af}")
          .append(".badge-rejected{background:#fee2e2;color:#991b1b}")
          .append("@media print{@page{margin:15mm}}")
          .append("</style></head><body>");

        // Header
        sb.append("<h1>BUDGET ").append(budget.year()).append("</h1>");
        String statusClass = switch (budget.status()) {
            case APPROVED -> "badge-approved";
            case SUBMITTED -> "badge-submitted";
            case REJECTED -> "badge-rejected";
            default -> "badge-draft";
        };
        sb.append("<div class='meta'>")
          .append("Statut : <span class='badge ").append(statusClass).append("'>")
          .append(budget.status()).append("</span>")
          .append(" &nbsp;|&nbsp; Centre : ").append(budget.centerId())
          .append(budget.description() != null ? " &nbsp;|&nbsp; " + budget.description() : "")
          .append("</div>");

        // Totals summary
        BigDecimal totalBudget = calculateTotalBudget(budget);
        BigDecimal totalPaid   = calculateTotalPaid(budget);
        BigDecimal ecart       = totalBudget.subtract(totalPaid);

        sb.append("<h2>Synthèse financière</h2>")
          .append("<table><tr>")
          .append("<th>Budget Prévisionnel</th><th>Réalisé</th><th>Écart</th>")
          .append("</tr><tr>")
          .append("<td class='right'>").append(formatCurrency(totalBudget)).append("</td>")
          .append("<td class='right'>").append(formatCurrency(totalPaid)).append("</td>")
          .append("<td class='right'>").append(formatCurrency(ecart)).append("</td>")
          .append("</tr></table>");

        // Activities detail
        sb.append("<h2>Détail des activités</h2>")
          .append("<table>")
          .append("<tr><th>Activité / Sous-activité</th><th>Nomenclature</th><th>Financement</th>")
          .append("<th class='right'>Qté</th><th class='right'>Fréq.</th><th class='right'>Coût unit.</th>")
          .append("<th class='right'>Prévisionnel</th><th class='right'>Réalisé</th></tr>");

        if (budget.activities() != null) {
            for (ActivityResponse activity : budget.activities()) {
                BigDecimal actBudget = calculateActivityBudget(activity);
                BigDecimal actPaid   = calculateActivityPaid(activity);
                sb.append("<tr class='activity-row'>")
                  .append("<td colspan='6'>").append(escapeHtml(activity.name())).append("</td>")
                  .append("<td class='right'>").append(formatCurrency(actBudget)).append("</td>")
                  .append("<td class='right'>").append(formatCurrency(actPaid)).append("</td>")
                  .append("</tr>");

                if (activity.subActivities() != null) {
                    for (var sub : activity.subActivities()) {
                        int qty  = sub.quantity()  != null ? sub.quantity()  : 0;
                        int freq = sub.frequency() != null ? sub.frequency() : 0;
                        BigDecimal unit  = sub.unitCost() != null ? sub.unitCost() : BigDecimal.ZERO;
                        BigDecimal qPaid = sub.actualUnitCost() != null
                                ? sub.actualUnitCost()
                                    .multiply(BigDecimal.valueOf(
                                        (sub.quantityPaid() != null ? sub.quantityPaid() : 0)
                                        * (sub.paidFrequency() != null ? sub.paidFrequency() : 0)))
                                : BigDecimal.ZERO;
                        String nomName = sub.nomenclature() != null && sub.nomenclature().name() != null
                                ? sub.nomenclature().name() : "";
                        String finName = sub.financing() != null && sub.financing().name() != null
                                ? sub.financing().name() : "";
                        BigDecimal prev = unit.multiply(BigDecimal.valueOf((long) qty * freq));

                        sb.append("<tr>")
                          .append("<td>&nbsp;&nbsp;").append(escapeHtml(sub.name() != null ? sub.name() : "")).append("</td>")
                          .append("<td>").append(escapeHtml(nomName)).append("</td>")
                          .append("<td>").append(escapeHtml(finName)).append("</td>")
                          .append("<td class='right'>").append(qty).append("</td>")
                          .append("<td class='right'>").append(freq).append("</td>")
                          .append("<td class='right'>").append(formatCurrency(unit)).append("</td>")
                          .append("<td class='right'>").append(formatCurrency(prev)).append("</td>")
                          .append("<td class='right'>").append(formatCurrency(qPaid)).append("</td>")
                          .append("</tr>");
                    }
                }
            }
        }

        sb.append("<tr class='total-row'><td colspan='6'>TOTAL GÉNÉRAL</td>")
          .append("<td class='right'>").append(formatCurrency(totalBudget)).append("</td>")
          .append("<td class='right'>").append(formatCurrency(totalPaid)).append("</td>")
          .append("</tr></table>");

        sb.append("</body></html>");
        log.info("HTML export generated for budget {}", budgetId);
        return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Export a budget to Excel format
     */
    public byte[] exportBudgetToExcel(Long budgetId) throws IOException {
        log.info("Exporting budget {} to Excel", budgetId);

        BudgetResponse budget = budgetService.getBudgetById(budgetId);

        try (Workbook workbook = new XSSFWorkbook()) {
            // Create main budget sheet
            createBudgetSummarySheet(workbook, budget);

            // Create detailed activities sheet
            createActivitiesDetailSheet(workbook, budget);

            // Create financial summary sheet
            createFinancialSummarySheet(workbook, budget);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);

            log.info("Budget {} exported successfully", budgetId);
            return outputStream.toByteArray();
        }
    }

    /**
     * Create the budget summary sheet
     */
    private void createBudgetSummarySheet(Workbook workbook, BudgetResponse budget) {
        Sheet sheet = workbook.createSheet("Resume Budget");

        // Create styles
        CellStyle headerStyle = createHeaderStyle(workbook);
        CellStyle titleStyle = createTitleStyle(workbook);
        CellStyle currencyStyle = createCurrencyStyle(workbook);

        int rowNum = 0;

        // Title
        Row titleRow = sheet.createRow(rowNum++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("BUDGET " + budget.year());
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 5));

        rowNum++; // Empty row

        // Budget info
        createInfoRow(sheet, rowNum++, "Annee:", String.valueOf(budget.year()));
        createInfoRow(sheet, rowNum++, "Statut:", budget.status() != null ? budget.status().name() : "N/A");
        createInfoRow(sheet, rowNum++, "Description:", budget.description() != null ? budget.description() : "");
        createInfoRow(sheet, rowNum++, "Centre ID:", String.valueOf(budget.centerId()));

        rowNum++; // Empty row

        // Calculate totals
        BigDecimal totalBudget = calculateTotalBudget(budget);
        BigDecimal totalPaid = calculateTotalPaid(budget);

        createInfoRow(sheet, rowNum++, "Budget Total Previsionnel:", formatCurrency(totalBudget));
        createInfoRow(sheet, rowNum++, "Total Realise:", formatCurrency(totalPaid));
        createInfoRow(sheet, rowNum++, "Ecart:", formatCurrency(totalBudget.subtract(totalPaid)));

        rowNum += 2;

        // Activities summary table
        Row headerRow = sheet.createRow(rowNum++);
        String[] headers = {"Activite", "Nombre Sous-Activites", "Budget Previsionnel", "Realise", "Ecart"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        if (budget.activities() != null) {
            for (ActivityResponse activity : budget.activities()) {
                Row row = sheet.createRow(rowNum++);

                row.createCell(0).setCellValue(activity.name());
                row.createCell(1).setCellValue(activity.subActivities() != null ? activity.subActivities().size() : 0);

                BigDecimal activityBudget = calculateActivityBudget(activity);
                BigDecimal activityPaid = calculateActivityPaid(activity);

                Cell budgetCell = row.createCell(2);
                budgetCell.setCellValue(activityBudget.doubleValue());
                budgetCell.setCellStyle(currencyStyle);

                Cell paidCell = row.createCell(3);
                paidCell.setCellValue(activityPaid.doubleValue());
                paidCell.setCellStyle(currencyStyle);

                Cell ecartCell = row.createCell(4);
                ecartCell.setCellValue(activityBudget.subtract(activityPaid).doubleValue());
                ecartCell.setCellStyle(currencyStyle);
            }
        }

        // Auto-size columns
        for (int i = 0; i < 6; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    /**
     * Create detailed activities sheet
     */
    private void createActivitiesDetailSheet(Workbook workbook, BudgetResponse budget) {
        Sheet sheet = workbook.createSheet("Details Activites");

        CellStyle headerStyle = createHeaderStyle(workbook);
        CellStyle currencyStyle = createCurrencyStyle(workbook);
        CellStyle activityStyle = createActivityStyle(workbook);

        int rowNum = 0;

        // Headers
        Row headerRow = sheet.createRow(rowNum++);
        String[] headers = {
                "Activite", "Sous-Activite", "Nomenclature", "Categorie",
                "Financement", "Quantite", "Frequence", "Cout Unitaire",
                "Total Previsionnel", "Qte Payee", "Freq Payee", "Cout Reel",
                "Total Realise", "Ecart"
        };

        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        if (budget.activities() != null) {
            for (ActivityResponse activity : budget.activities()) {
                if (activity.subActivities() != null && !activity.subActivities().isEmpty()) {
                    for (SubActivityResponse subActivity : activity.subActivities()) {
                        Row row = sheet.createRow(rowNum++);

                        row.createCell(0).setCellValue(activity.name());
                        row.createCell(1).setCellValue(subActivity.name() != null ? subActivity.name() : "");

                        // Nomenclature
                        String nomenclatureName = "";
                        String categoryName = "";
                        if (subActivity.nomenclature() != null) {
                            nomenclatureName = subActivity.nomenclature().name() != null ? subActivity.nomenclature().name() : "";
                            if (subActivity.nomenclature().category() != null) {
                                categoryName = subActivity.nomenclature().category().name() != null ?
                                        subActivity.nomenclature().category().name() : "";
                            }
                        }
                        row.createCell(2).setCellValue(nomenclatureName);
                        row.createCell(3).setCellValue(categoryName);

                        // Financing
                        String financingName = "";
                        if (subActivity.financing() != null) {
                            financingName = subActivity.financing().name() != null ? subActivity.financing().name() : "";
                        }
                        row.createCell(4).setCellValue(financingName);

                        // Quantities and costs
                        int quantity = subActivity.quantity() != null ? subActivity.quantity() : 0;
                        int frequency = subActivity.frequency() != null ? subActivity.frequency() : 0;
                        BigDecimal unitCost = subActivity.unitCost() != null ? subActivity.unitCost() : BigDecimal.ZERO;

                        row.createCell(5).setCellValue(quantity);
                        row.createCell(6).setCellValue(frequency);

                        Cell unitCostCell = row.createCell(7);
                        unitCostCell.setCellValue(unitCost.doubleValue());
                        unitCostCell.setCellStyle(currencyStyle);

                        // Total previsionnel
                        BigDecimal totalPrev = unitCost.multiply(BigDecimal.valueOf(quantity * frequency));
                        Cell totalPrevCell = row.createCell(8);
                        totalPrevCell.setCellValue(totalPrev.doubleValue());
                        totalPrevCell.setCellStyle(currencyStyle);

                        // Paid values
                        int quantityPaid = subActivity.quantityPaid() != null ? subActivity.quantityPaid() : 0;
                        int paidFrequency = subActivity.paidFrequency() != null ? subActivity.paidFrequency() : 0;
                        BigDecimal actualUnitCost = subActivity.actualUnitCost() != null ? subActivity.actualUnitCost() : BigDecimal.ZERO;

                        row.createCell(9).setCellValue(quantityPaid);
                        row.createCell(10).setCellValue(paidFrequency);

                        Cell actualCostCell = row.createCell(11);
                        actualCostCell.setCellValue(actualUnitCost.doubleValue());
                        actualCostCell.setCellStyle(currencyStyle);

                        // Total realise
                        BigDecimal totalRealise = actualUnitCost.multiply(BigDecimal.valueOf(quantityPaid * paidFrequency));
                        Cell totalRealiseCell = row.createCell(12);
                        totalRealiseCell.setCellValue(totalRealise.doubleValue());
                        totalRealiseCell.setCellStyle(currencyStyle);

                        // Ecart
                        Cell ecartCell = row.createCell(13);
                        ecartCell.setCellValue(totalPrev.subtract(totalRealise).doubleValue());
                        ecartCell.setCellStyle(currencyStyle);
                    }
                } else {
                    // Activity without sub-activities
                    Row row = sheet.createRow(rowNum++);
                    Cell activityCell = row.createCell(0);
                    activityCell.setCellValue(activity.name());
                    activityCell.setCellStyle(activityStyle);
                    row.createCell(1).setCellValue("(Aucune sous-activite)");
                }
            }
        }

        // Auto-size columns
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    /**
     * Create financial summary sheet by nomenclature category and financing
     */
    private void createFinancialSummarySheet(Workbook workbook, BudgetResponse budget) {
        Sheet sheet = workbook.createSheet("Synthese Financiere");

        CellStyle headerStyle = createHeaderStyle(workbook);
        CellStyle currencyStyle = createCurrencyStyle(workbook);
        CellStyle titleStyle = createTitleStyle(workbook);

        int rowNum = 0;

        // Title
        Row titleRow = sheet.createRow(rowNum++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("SYNTHESE FINANCIERE PAR FINANCEMENT");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 3));

        rowNum++; // Empty row

        // Headers
        Row headerRow = sheet.createRow(rowNum++);
        String[] headers = {"Source de Financement", "Budget Previsionnel", "Realise", "Ecart"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        // Group by financing
        java.util.Map<String, BigDecimal[]> financingTotals = new java.util.HashMap<>();

        if (budget.activities() != null) {
            for (ActivityResponse activity : budget.activities()) {
                if (activity.subActivities() != null) {
                    for (SubActivityResponse subActivity : activity.subActivities()) {
                        String financingName = "Non specifie";
                        if (subActivity.financing() != null && subActivity.financing().name() != null) {
                            financingName = subActivity.financing().name();
                        }

                        BigDecimal[] totals = financingTotals.computeIfAbsent(financingName,
                                k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});

                        int quantity = subActivity.quantity() != null ? subActivity.quantity() : 0;
                        int frequency = subActivity.frequency() != null ? subActivity.frequency() : 0;
                        BigDecimal unitCost = subActivity.unitCost() != null ? subActivity.unitCost() : BigDecimal.ZERO;
                        BigDecimal totalPrev = unitCost.multiply(BigDecimal.valueOf(quantity * frequency));

                        int quantityPaid = subActivity.quantityPaid() != null ? subActivity.quantityPaid() : 0;
                        int paidFrequency = subActivity.paidFrequency() != null ? subActivity.paidFrequency() : 0;
                        BigDecimal actualUnitCost = subActivity.actualUnitCost() != null ? subActivity.actualUnitCost() : BigDecimal.ZERO;
                        BigDecimal totalRealise = actualUnitCost.multiply(BigDecimal.valueOf(quantityPaid * paidFrequency));

                        totals[0] = totals[0].add(totalPrev);
                        totals[1] = totals[1].add(totalRealise);
                    }
                }
            }
        }

        BigDecimal grandTotalPrev = BigDecimal.ZERO;
        BigDecimal grandTotalRealise = BigDecimal.ZERO;

        for (java.util.Map.Entry<String, BigDecimal[]> entry : financingTotals.entrySet()) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(entry.getKey());

            Cell prevCell = row.createCell(1);
            prevCell.setCellValue(entry.getValue()[0].doubleValue());
            prevCell.setCellStyle(currencyStyle);

            Cell realiseCell = row.createCell(2);
            realiseCell.setCellValue(entry.getValue()[1].doubleValue());
            realiseCell.setCellStyle(currencyStyle);

            Cell ecartCell = row.createCell(3);
            ecartCell.setCellValue(entry.getValue()[0].subtract(entry.getValue()[1]).doubleValue());
            ecartCell.setCellStyle(currencyStyle);

            grandTotalPrev = grandTotalPrev.add(entry.getValue()[0]);
            grandTotalRealise = grandTotalRealise.add(entry.getValue()[1]);
        }

        // Grand total row
        rowNum++;
        Row totalRow = sheet.createRow(rowNum);
        Cell totalLabelCell = totalRow.createCell(0);
        totalLabelCell.setCellValue("TOTAL GENERAL");
        totalLabelCell.setCellStyle(headerStyle);

        Cell totalPrevCell = totalRow.createCell(1);
        totalPrevCell.setCellValue(grandTotalPrev.doubleValue());
        totalPrevCell.setCellStyle(currencyStyle);

        Cell totalRealiseCell = totalRow.createCell(2);
        totalRealiseCell.setCellValue(grandTotalRealise.doubleValue());
        totalRealiseCell.setCellStyle(currencyStyle);

        Cell totalEcartCell = totalRow.createCell(3);
        totalEcartCell.setCellValue(grandTotalPrev.subtract(grandTotalRealise).doubleValue());
        totalEcartCell.setCellStyle(currencyStyle);

        // Auto-size columns
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    // Helper methods for styles
    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle createTitleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 16);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle createCurrencyStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        DataFormat format = workbook.createDataFormat();
        style.setDataFormat(format.getFormat("#,##0.00"));
        style.setAlignment(HorizontalAlignment.RIGHT);
        return style;
    }

    private CellStyle createActivityStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private void createInfoRow(Sheet sheet, int rowNum, String label, String value) {
        Row row = sheet.createRow(rowNum);
        Cell labelCell = row.createCell(0);
        labelCell.setCellValue(label);
        Font boldFont = sheet.getWorkbook().createFont();
        boldFont.setBold(true);
        CellStyle boldStyle = sheet.getWorkbook().createCellStyle();
        boldStyle.setFont(boldFont);
        labelCell.setCellStyle(boldStyle);

        row.createCell(1).setCellValue(value);
    }

    private String formatCurrency(BigDecimal amount) {
        return String.format("%,.2f", amount);
    }

    private BigDecimal calculateTotalBudget(BudgetResponse budget) {
        BigDecimal total = BigDecimal.ZERO;
        if (budget.activities() != null) {
            for (ActivityResponse activity : budget.activities()) {
                total = total.add(calculateActivityBudget(activity));
            }
        }
        return total;
    }

    private BigDecimal calculateTotalPaid(BudgetResponse budget) {
        BigDecimal total = BigDecimal.ZERO;
        if (budget.activities() != null) {
            for (ActivityResponse activity : budget.activities()) {
                total = total.add(calculateActivityPaid(activity));
            }
        }
        return total;
    }

    private BigDecimal calculateActivityBudget(ActivityResponse activity) {
        BigDecimal total = BigDecimal.ZERO;
        if (activity.subActivities() != null) {
            for (SubActivityResponse subActivity : activity.subActivities()) {
                int quantity = subActivity.quantity() != null ? subActivity.quantity() : 0;
                int frequency = subActivity.frequency() != null ? subActivity.frequency() : 0;
                BigDecimal unitCost = subActivity.unitCost() != null ? subActivity.unitCost() : BigDecimal.ZERO;
                total = total.add(unitCost.multiply(BigDecimal.valueOf(quantity * frequency)));
            }
        }
        return total;
    }

    private BigDecimal calculateActivityPaid(ActivityResponse activity) {
        BigDecimal total = BigDecimal.ZERO;
        if (activity.subActivities() != null) {
            for (SubActivityResponse subActivity : activity.subActivities()) {
                int quantityPaid = subActivity.quantityPaid() != null ? subActivity.quantityPaid() : 0;
                int paidFrequency = subActivity.paidFrequency() != null ? subActivity.paidFrequency() : 0;
                BigDecimal actualUnitCost = subActivity.actualUnitCost() != null ? subActivity.actualUnitCost() : BigDecimal.ZERO;
                total = total.add(actualUnitCost.multiply(BigDecimal.valueOf(quantityPaid * paidFrequency)));
            }
        }
        return total;
    }
}
