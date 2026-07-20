package com.clinic;

import com.clinic.model.Examination;
import com.clinic.model.Patient;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFFooter;
import org.apache.poi.xwpf.usermodel.XWPFHeader;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;

import java.awt.Desktop;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class ReportService {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String TEMPLATE_PATH = "template.docx";

    public static boolean templateExists() {
        return new File(TEMPLATE_PATH).exists();
    }

    public static void exportWord(Patient patient, Examination exam) throws IOException {
        if (!templateExists()) {
            throw new IOException("Templejt nije pronađen. Postavite template.docx u root folder.");
        }
        String docsDir = System.getProperty("user.home") + File.separator + ".ambulanta" + File.separator
                + "documents" + File.separator + patient.getId();
        Files.createDirectories(Path.of(docsDir));
        String fileName = "Izvestaj_" + patient.getLastName() + "_" + patient.getFirstName() + "_"
                + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".docx";
        File out = new File(docsDir, fileName);
        generateDocx(patient, exam, out);
        Desktop.getDesktop().open(out.getParentFile());
    }

    public static void print(Patient patient, Examination exam) throws IOException {
        if (!templateExists()) {
            throw new IOException("Templejt nije pronađen. Postavite template.docx u root folder.");
        }
        Path tmp = Files.createTempFile("stampa_", ".docx");
        generateDocx(patient, exam, tmp.toFile());
        Desktop.getDesktop().open(tmp.toFile());
    }

    private static void generateDocx(Patient patient, Examination exam, File output) throws IOException {
        Map<String, String> values = buildPlaceholders(patient, exam);
        XWPFDocument doc;
        try (InputStream in = new FileInputStream(TEMPLATE_PATH)) {
            doc = new XWPFDocument(in);
        }
        for (XWPFParagraph p : doc.getParagraphs()) {
            replaceInParagraph(p, values);
        }
        for (XWPFTable table : doc.getTables()) {
            for (XWPFTableRow row : table.getRows()) {
                for (XWPFTableCell cell : row.getTableCells()) {
                    for (XWPFParagraph p : cell.getParagraphs()) {
                        replaceInParagraph(p, values);
                    }
                }
            }
        }
        for (XWPFHeader header : doc.getHeaderList()) {
            for (XWPFParagraph p : header.getParagraphs()) {
                replaceInParagraph(p, values);
            }
        }
        for (XWPFFooter footer : doc.getFooterList()) {
            for (XWPFParagraph p : footer.getParagraphs()) {
                replaceInParagraph(p, values);
            }
        }
        try (FileOutputStream fos = new FileOutputStream(output)) {
            doc.write(fos);
        }
        doc.close();
    }

    private static void replaceInParagraph(XWPFParagraph p, Map<String, String> values) {
        List<XWPFRun> runs = p.getRuns();
        if (runs.isEmpty()) return;
        StringBuilder full = new StringBuilder();
        for (XWPFRun run : runs) {
            String t = run.getText(0);
            if (t != null) full.append(t);
        }
        String text = full.toString();
        String replaced = text;
        for (Map.Entry<String, String> e : values.entrySet()) {
            replaced = replaced.replace(e.getKey(), e.getValue() != null ? e.getValue() : "");
        }
        if (!replaced.equals(text)) {
            XWPFRun firstRun = runs.get(0);
            firstRun.setText(replaced, 0);
            for (int i = runs.size() - 1; i >= 1; i--) {
                p.removeRun(i);
            }
        }
    }

    private static Map<String, String> buildPlaceholders(Patient patient, Examination exam) {
        return Map.ofEntries(
                Map.entry("{{ImePrezime}}", value(patient.getLastName()) + " " + value(patient.getFirstName())),
                Map.entry("{{Ime}}", value(patient.getFirstName())),
                Map.entry("{{Prezime}}", value(patient.getLastName())),
                Map.entry("{{DatumRodjenja}}", patient.getBirthDate() != null ? DATE_FMT.format(patient.getBirthDate()) : ""),
                Map.entry("{{Pol}}", value(patient.getGender())),
                Map.entry("{{JMBG}}", value(patient.getJmbg())),
                Map.entry("{{Adresa}}", value(patient.getAddress())),
                Map.entry("{{Grad}}", value(patient.getCity())),
                Map.entry("{{Telefon}}", value(patient.getPhone())),
                Map.entry("{{Email}}", value(patient.getEmail())),
                Map.entry("{{DatumPregleda}}", exam != null && exam.getExaminationDate() != null
                        ? DATE_FMT.format(exam.getExaminationDate()) : ""),
                Map.entry("{{Tip}}", exam != null ? value(exam.getType()) : ""),
                Map.entry("{{Dijagnoza}}", exam != null ? value(exam.getDiagnosis()) : ""),
                Map.entry("{{Nalaz}}", exam != null ? value(exam.getFindings()) : ""),
                Map.entry("{{Terapija}}", exam != null ? value(exam.getTherapy()) : ""),
                Map.entry("{{IzvestajDatum}}", LocalDate.now().format(DATE_FMT))
        );
    }

    private static String value(String s) {
        return s == null ? "" : s;
    }
}
