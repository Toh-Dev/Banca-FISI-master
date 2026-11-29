package com.bancamovil.utils;

import com.bancamovil.models.Account;
import com.bancamovil.models.Transaction;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.io.font.constants.StandardFonts;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PDFExporter {

    private static final DeviceRgb PRIMARY_COLOR = new DeviceRgb(99, 102, 241);
    private static final DeviceRgb SUCCESS_COLOR = new DeviceRgb(34, 197, 94);
    private static final DeviceRgb ERROR_COLOR = new DeviceRgb(239, 68, 68);
    private static final DeviceRgb DARK_COLOR = new DeviceRgb(30, 41, 59);
    private static final DeviceRgb GRAY_COLOR = new DeviceRgb(100, 116, 139);
    private static final DeviceRgb WHITE_COLOR = new DeviceRgb(255, 255, 255);
    private static final DeviceRgb LIGHT_GRAY = new DeviceRgb(248, 250, 252);

    public static boolean exportarHistorial(List<Transaction> transacciones, Account cuenta, String rutaArchivo) {
        try {
            PdfWriter writer = new PdfWriter(rutaArchivo);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf, PageSize.A4);
            document.setMargins(40, 40, 40, 40);

            PdfFont fontBold = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont fontRegular = PdfFontFactory.createFont(StandardFonts.HELVETICA);

            agregarEncabezado(document, fontBold, fontRegular);
            agregarInfoCuenta(document, cuenta, fontBold, fontRegular);
            agregarTablaMovimientos(document, transacciones, cuenta, fontBold, fontRegular);
            agregarPiePagina(document, transacciones.size(), fontRegular);

            document.close();
            System.out.println("✅ PDF exportado exitosamente: " + rutaArchivo);
            return true;

        } catch (Exception e) {
            System.err.println("❌ Error al exportar PDF: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private static void agregarEncabezado(Document document, PdfFont fontBold, PdfFont fontRegular) {
        document.add(new Paragraph("BANCA DIGITAL")
                .setFont(fontBold)
                .setFontSize(24)
                .setFontColor(PRIMARY_COLOR)
                .setTextAlignment(TextAlignment.CENTER));

        document.add(new Paragraph("Historial de Transacciones")
                .setFont(fontRegular)
                .setFontSize(14)
                .setFontColor(GRAY_COLOR)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(20));
    }

    private static void agregarInfoCuenta(Document document, Account cuenta, PdfFont fontBold, PdfFont fontRegular) {
        Table infoTable = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1}))
                .useAllAvailableWidth()
                .setMarginBottom(20);

        infoTable.addCell(createInfoCell("Número de Cuenta", cuenta.getNumeroCuenta(), fontBold, fontRegular));
        infoTable.addCell(createInfoCell("Tipo de Cuenta", cuenta.getTipoCuenta().toString(), fontBold, fontRegular));
        infoTable.addCell(createInfoCell("Saldo Actual", cuenta.getSaldoFormateado(), fontBold, fontRegular));

        document.add(infoTable);
    }

    private static void agregarTablaMovimientos(Document document, List<Transaction> transacciones, Account cuenta,
                                                PdfFont fontBold, PdfFont fontRegular) {
        document.add(new Paragraph("Detalle de Movimientos")
                .setFont(fontBold)
                .setFontSize(12)
                .setFontColor(DARK_COLOR)
                .setMarginBottom(10));

        Table table = new Table(UnitValue.createPercentArray(new float[]{2, 2, 3, 2, 1.5f}))
                .useAllAvailableWidth();

        agregarEncabezadosTabla(table, fontBold);

        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        boolean alternar = false;

        for (Transaction t : transacciones) {
            DeviceRgb rowColor = alternar ? LIGHT_GRAY : WHITE_COLOR;
            alternar = !alternar;
            agregarFilaTransaccion(table, t, cuenta, dateFormatter, rowColor, fontBold, fontRegular);
        }

        document.add(table);
    }

    private static void agregarEncabezadosTabla(Table table, PdfFont fontBold) {
        String[] headers = {"Fecha", "Tipo", "Descripción", "Monto", "Estado"};
        for (String header : headers) {
            Cell headerCell = new Cell()
                    .add(new Paragraph(header).setFont(fontBold).setFontSize(10).setFontColor(WHITE_COLOR))
                    .setBackgroundColor(DARK_COLOR)
                    .setPadding(8)
                    .setBorder(Border.NO_BORDER)
                    .setTextAlignment(TextAlignment.CENTER);
            table.addHeaderCell(headerCell);
        }
    }

    private static void agregarFilaTransaccion(Table table, Transaction t, Account cuenta, DateTimeFormatter dateFormatter,
                                               DeviceRgb rowColor, PdfFont fontBold, PdfFont fontRegular) {
        table.addCell(createDataCell(formatearFecha(t, dateFormatter), fontRegular, rowColor));
        table.addCell(createDataCell(formatearTipo(t.getTipoTransaccion().toString()), fontRegular, rowColor));
        table.addCell(createDataCell(formatearDescripcion(t), fontRegular, rowColor));
        table.addCell(crearCeldaMonto(t, cuenta, rowColor, fontBold));
        table.addCell(createDataCell(formatearEstado(t), fontRegular, rowColor));
    }

    private static String formatearFecha(Transaction t, DateTimeFormatter dateFormatter) {
        return t.getFechaTransaccion() != null ? t.getFechaTransaccion().format(dateFormatter) : "-";
    }

    private static String formatearDescripcion(Transaction t) {
        String descripcion = t.getDescripcion() != null ? t.getDescripcion() : "-";
        if (descripcion.length() > 30) {
            descripcion = descripcion.substring(0, 27) + "...";
        }
        return descripcion;
    }

    private static String formatearEstado(Transaction t) {
        return t.getEstado() != null ? t.getEstado().toString() : "EXITOSA";
    }

    private static boolean esIngreso(Transaction t, Account cuenta) {
        return t.getCuentaDestinoId() != null &&
                t.getCuentaDestinoId().equals(cuenta.getId()) &&
                (t.getCuentaOrigenId() == null || !t.getCuentaOrigenId().equals(cuenta.getId()));
    }

    private static Cell crearCeldaMonto(Transaction t, Account cuenta, DeviceRgb rowColor, PdfFont fontBold) {
        boolean ingreso = esIngreso(t, cuenta);
        String monto = (ingreso ? "+ " : "- ") + cuenta.getMoneda() + " " +
                String.format("%.2f", t.getMonto());
        DeviceRgb montoColor = ingreso ? SUCCESS_COLOR : ERROR_COLOR;

        return new Cell()
                .add(new Paragraph(monto).setFont(fontBold).setFontSize(9).setFontColor(montoColor))
                .setBackgroundColor(rowColor)
                .setPadding(6)
                .setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT);
    }

    private static void agregarPiePagina(Document document, int totalTransacciones, PdfFont fontRegular) {
        document.add(new Paragraph("\n"));
        String fechaGeneracion = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));

        document.add(new Paragraph("Total de transacciones: " + totalTransacciones +
                "  |  Generado: " + fechaGeneracion)
                .setFont(fontRegular)
                .setFontSize(10)
                .setFontColor(GRAY_COLOR)
                .setTextAlignment(TextAlignment.CENTER));

        document.add(new Paragraph("Este documento es un comprobante oficial de Banca Digital.")
                .setFont(fontRegular)
                .setFontSize(8)
                .setFontColor(GRAY_COLOR)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(10));
    }

    private static Cell createInfoCell(String label, String value, PdfFont fontBold, PdfFont fontRegular) {
        Cell cell = new Cell()
                .add(new Paragraph(label).setFont(fontRegular).setFontSize(9).setFontColor(GRAY_COLOR))
                .add(new Paragraph(value).setFont(fontBold).setFontSize(11).setFontColor(DARK_COLOR))
                .setBackgroundColor(LIGHT_GRAY)
                .setPadding(10)
                .setBorder(new SolidBorder(new DeviceRgb(226, 232, 240), 1))
                .setTextAlignment(TextAlignment.CENTER);
        return cell;
    }

    private static Cell createDataCell(String content, PdfFont font, DeviceRgb bgColor) {
        return new Cell()
                .add(new Paragraph(content).setFont(font).setFontSize(9).setFontColor(DARK_COLOR))
                .setBackgroundColor(bgColor)
                .setPadding(6)
                .setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.CENTER);
    }

    private static String formatearTipo(String tipo) {
        return switch (tipo) {
            case "TRANSFERENCIA" -> "Transferencia";
            case "DEPOSITO" -> "Depósito";
            case "RETIRO" -> "Retiro";
            case "PAGO_SERVICIO" -> "Pago Servicio";
            case "RECARGA" -> "Recarga";
            default -> tipo;
        };
    }
}