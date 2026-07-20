package com.clinic;

import com.clinic.dao.CityDao;
import com.clinic.dao.DocumentDao;
import com.clinic.dao.ExaminationDao;
import com.clinic.dao.PatientDao;
import com.clinic.dao.PatientSearchCriteria;
import com.clinic.db.DatabaseManager;
import com.clinic.model.Examination;
import com.clinic.model.Patient;
import javafx.application.Application;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

public class ClinicApp extends Application {
    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_NAME_LENGTH = 80;
    private static final int MAX_JMBG_LENGTH = 13;
    private static final int MAX_PARENT_NAME_LENGTH = 120;
    private static final int MAX_ADDRESS_LENGTH = 160;
    private static final int MAX_CITY_LENGTH = 80;
    private static final int MAX_PHONE_LENGTH = 40;
    private static final int MAX_EMAIL_LENGTH = 120;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private PatientDao patientDao;
    private CityDao cityDao;
    private ExaminationDao examinationDao;
    private DocumentDao documentDao;

    private final ObservableList<Patient> patients = FXCollections.observableArrayList();
    private TableView<Patient> patientTable;
    private Label statusLabel;

    private TextField searchId;
    private TextField searchFirstName;
    private TextField searchLastName;
    private TextField searchBirthYear;
    private TextField searchCity;
    private TextField searchPhone;
    private ComboBox<Object> limitBox;



    @Override
    public void start(Stage stage) {
        DatabaseManager databaseManager = new DatabaseManager();
        patientDao = new PatientDao(databaseManager);
        cityDao = new CityDao(databaseManager);
        examinationDao = new ExaminationDao(databaseManager);
        documentDao = new DocumentDao(databaseManager);

        BorderPane root = new BorderPane();
        root.setTop(buildSearchSection());
        root.setCenter(buildMainContent());
        root.setPadding(new Insets(8));

        Scene scene = new Scene(root, 1280, 760);
        scene.getStylesheets().add(getClass().getResource("/styles/clinic.css").toExternalForm());

        stage.setTitle("Ambulanta - kartoteka pacijenata");
        stage.setScene(scene);
        stage.setMinWidth(1100);
        stage.setMinHeight(680);
        stage.show();

        searchPatients();
    }

    private VBox buildSearchSection() {
        searchId = new TextField();
        searchFirstName = new TextField();
        searchLastName = new TextField();
        searchBirthYear = new TextField();
        searchCity = new TextField();
        searchPhone = new TextField();
        limitBox = new ComboBox<>(FXCollections.observableArrayList(20, 50, 100, "Svi"));
        limitBox.setValue(DEFAULT_LIMIT);

        GridPane grid = new GridPane();
        grid.getStyleClass().add("search-grid");
        grid.setHgap(8);
        grid.setVgap(6);
        grid.addRow(0,
                new Label("ID"), searchId,
                new Label("Ime"), searchFirstName,
                new Label("Prezime"), searchLastName);
        grid.addRow(1,
                new Label("Godina rođenja"), searchBirthYear,
                new Label("Grad"), searchCity,
                new Label("Telefon"), searchPhone,
                new Label("Limit"), limitBox);

        Button searchButton = new Button("Pretraži");
        Button resetButton = new Button("Poništi");
        Button newPatientButton = new Button("Novi pacijent");
        Button editPatientButton = new Button("Izmeni");
        Button deletePatientButton = new Button("Obriši");
        Button examinationsButton = new Button("Prikaži preglede");

        searchButton.setOnAction(event -> searchPatients());
        resetButton.setOnAction(event -> resetSearch());
        newPatientButton.setOnAction(event -> showPatientFormDialog(null));
        editPatientButton.setOnAction(event -> {
            Patient p = patientTable.getSelectionModel().getSelectedItem();
            if (p != null) showPatientFormDialog(p);
        });
        deletePatientButton.setOnAction(event -> deleteSelectedPatient());
        examinationsButton.setOnAction(event -> showExaminationsDialog());

        ToolBar toolBar = new ToolBar(searchButton, resetButton, new Separator(Orientation.VERTICAL),
                newPatientButton, editPatientButton, deletePatientButton,
                new Separator(Orientation.VERTICAL), examinationsButton);
        VBox wrapper = new VBox(6, grid, toolBar);
        wrapper.getStyleClass().add("top-section");
        return wrapper;
    }

    private VBox buildMainContent() {
        VBox tableArea = new VBox(6, buildPatientTable(), buildStatusBar());
        VBox.setVgrow(patientTable, Priority.ALWAYS);
        return tableArea;
    }

    private TableView<Patient> buildPatientTable() {
        patientTable = new TableView<>(patients);
        patientTable.getStyleClass().add("patient-table");
        patientTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Patient, Number> id = new TableColumn<>("ID");
        id.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getId()));
        id.setMaxWidth(70);

        TableColumn<Patient, String> firstName = new TableColumn<>("Ime");
        firstName.setCellValueFactory(data -> new SimpleStringProperty(value(data.getValue().getFirstName())));

        TableColumn<Patient, String> lastName = new TableColumn<>("Prezime");
        lastName.setCellValueFactory(data -> new SimpleStringProperty(value(data.getValue().getLastName())));

        TableColumn<Patient, String> birthDate = new TableColumn<>("Datum rođenja");
        birthDate.setCellValueFactory(data -> new SimpleStringProperty(formatDate(data.getValue().getBirthDate())));

        TableColumn<Patient, String> visitDate = new TableColumn<>("Datum unosa");
        visitDate.setCellValueFactory(data -> new SimpleStringProperty(formatDate(data.getValue().getVisitDate())));

        TableColumn<Patient, String> visitTime = new TableColumn<>("Vreme unosa");
        visitTime.setCellValueFactory(data -> new SimpleStringProperty(formatTime(data.getValue().getVisitTime())));

        TableColumn<Patient, String> city = new TableColumn<>("Grad");
        city.setCellValueFactory(data -> new SimpleStringProperty(value(data.getValue().getCity())));

        TableColumn<Patient, String> jmbg = new TableColumn<>("JMBG");
        jmbg.setCellValueFactory(data -> new SimpleStringProperty(value(data.getValue().getJmbg())));
        jmbg.setPrefWidth(110);

        TableColumn<Patient, String> phone = new TableColumn<>("Telefon");
        phone.setCellValueFactory(data -> new SimpleStringProperty(value(data.getValue().getPhone())));

        patientTable.getColumns().addAll(id, firstName, lastName, birthDate, jmbg, visitDate, visitTime, city, phone);
        patientTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && patientTable.getSelectionModel().getSelectedItem() != null) {
                showExaminationsDialog();
            }
        });
        return patientTable;
    }

    private HBox buildStatusBar() {
        statusLabel = new Label("Broj pronađenih pacijenata: 0");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bar = new HBox(8, statusLabel, spacer);
        bar.getStyleClass().add("status-bar");
        return bar;
    }




    private void searchPatients() {
        if (!validateSearchCriteria()) {
            return;
        }
        try {
            PatientSearchCriteria criteria = readSearchCriteria();
            List<Patient> result = patientDao.search(criteria);
            int total = patientDao.count(criteria);
            patients.setAll(result);
            statusLabel.setText("Broj pronađenih pacijenata: " + result.size() + (total > result.size() ? " od " + total : ""));
        } catch (SQLException ex) {
            showError("Pretraga nije uspela", ex);
        }
    }

    private boolean validateSearchCriteria() {
        if (!isBlank(searchId.getText()) && !searchId.getText().trim().matches("\\d+")) {
            showInformation("Neispravna pretraga", "ID pacijenta mora biti broj.");
            return false;
        }
        if (!isBlank(searchBirthYear.getText()) && !searchBirthYear.getText().trim().matches("\\d{4}")) {
            showInformation("Neispravna pretraga", "Godina rođenja mora imati 4 cifre.");
            return false;
        }
        return true;
    }

    private PatientSearchCriteria readSearchCriteria() {
        PatientSearchCriteria criteria = new PatientSearchCriteria();
        criteria.setId(searchId.getText());
        criteria.setFirstName(searchFirstName.getText());
        criteria.setLastName(searchLastName.getText());
        criteria.setBirthYear(searchBirthYear.getText());
        criteria.setCity(searchCity.getText());
        criteria.setPhone(searchPhone.getText());
        Object limitVal = limitBox.getValue();
        if (limitVal instanceof Integer) {
            criteria.setLimit((Integer) limitVal);
        } else {
            criteria.setLimit(0);
        }
        return criteria;
    }

    private void resetSearch() {
        searchId.clear();
        searchFirstName.clear();
        searchLastName.clear();
        searchBirthYear.clear();
        searchCity.clear();
        searchPhone.clear();
        limitBox.setValue(DEFAULT_LIMIT);
        searchPatients();
    }

    private void deleteSelectedPatient() {
        Patient patient = patientTable.getSelectionModel().getSelectedItem();
        if (patient == null || patient.getId() == null) {
            showInformation("Brisanje pacijenta", "Izaberite pacijenta pre brisanja.");
            return;
        }
        ButtonType delete = new ButtonType("Obriši", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Otkaži", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Obrisati izabranog pacijenta?", delete, cancel);
        alert.setHeaderText(patient.getLastName() + " " + patient.getFirstName());
        alert.showAndWait().filter(delete::equals).ifPresent(button -> {
            try {
                patientDao.delete(patient.getId());
                patientTable.getSelectionModel().clearSelection();
                searchPatients();
            } catch (SQLException ex) {
                showError("Brisanje nije uspelo", ex);
            }
        });
    }

    private void showPatientFormDialog(Patient existing) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle(existing == null ? "Novi pacijent" : "Izmena pacijenta");

        TextField firstNameField = new TextField(existing != null ? existing.getFirstName() : "");
        TextField lastNameField = new TextField(existing != null ? existing.getLastName() : "");
        DatePicker birthDatePicker = new DatePicker(existing != null ? existing.getBirthDate() : null);
        ComboBox<String> genderBox = new ComboBox<>(FXCollections.observableArrayList("Muški", "Ženski"));
        genderBox.setValue(existing != null ? existing.getGender() : null);
        TextField jmbgField = new TextField(existing != null ? value(existing.getJmbg()) : "");
        jmbgField.setTextFormatter(new javafx.scene.control.TextFormatter<>(change ->
                change.getControlNewText().length() <= 13 ? change : null));
        TextField addressField = new TextField(existing != null ? value(existing.getAddress()) : "");
        TextField cityField = new TextField(existing != null ? value(existing.getCity()) : "");
        TextField phoneField = new TextField(existing != null ? value(existing.getPhone()) : "");
        TextField emailField = new TextField(existing != null ? value(existing.getEmail()) : "");

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(7);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(125);
        ColumnConstraints controls = new ColumnConstraints();
        controls.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labels, controls);

        grid.addRow(0, new Label("Ime:"), firstNameField);
        grid.addRow(1, new Label("Prezime:"), lastNameField);
        grid.addRow(2, new Label("Datum rođenja:"), birthDatePicker);
        grid.addRow(3, new Label("Pol:"), genderBox);
        grid.addRow(4, new Label("JMBG:"), jmbgField);
        grid.addRow(5, new Label("Adresa:"), addressField);
        grid.addRow(6, new Label("Grad:"), cityField);
        grid.addRow(7, new Label("Telefon:"), phoneField);
        grid.addRow(8, new Label("Email:"), emailField);

        Button saveButton = new Button("Sačuvaj");
        Button cancelButton = new Button("Otkaži");

        saveButton.setOnAction(e -> {
            try {
                Patient p = existing != null ? existing : new Patient();
                p.setFirstName(trim(firstNameField.getText()));
                p.setLastName(trim(lastNameField.getText()));
                p.setBirthDate(birthDatePicker.getValue());
                p.setGender(genderBox.getValue());
                p.setJmbg(trim(jmbgField.getText()));
                p.setAddress(trim(addressField.getText()));
                String city = cityField.getText().trim();
                p.setCity(city.isBlank() ? null : city);
                p.setPhone(trim(phoneField.getText()));
                p.setEmail(trim(emailField.getText()));
                if (!isBlank(city)) {
                    cityDao.add(city);
                }
                if (existing == null) {
                    patientDao.insert(p);
                } else {
                    patientDao.update(p);
                }
                searchPatients();
                dialog.close();
            } catch (SQLException ex) {
                showError("Čuvanje nije uspelo", ex);
            }
        });
        cancelButton.setOnAction(e -> dialog.close());

        HBox actions = new HBox(6, saveButton, cancelButton);
        VBox root = new VBox(10, grid, actions);
        root.setPadding(new Insets(10));

        dialog.setScene(new Scene(root, 420, 440));
        dialog.showAndWait();
    }

    private void showExaminationsDialog() {
        Patient patient = patientTable.getSelectionModel().getSelectedItem();
        if (patient == null) {
            showInformation("Pregledi", "Izaberite pacijenta pre pregleda istorije.");
            return;
        }
        Stage dialog = new Stage();
        dialog.setTitle("Profil pacijenta - " + patient.getLastName() + " " + patient.getFirstName());
        dialog.initModality(Modality.APPLICATION_MODAL);

        TabPane tabPane = new TabPane();

        Tab examsTab = new Tab("Pregledi");
        examsTab.setClosable(false);
        examsTab.setContent(buildExaminationsTab(patient, dialog));

        Tab docsTab = new Tab("Dokumenti");
        docsTab.setClosable(false);
        docsTab.setContent(buildDocumentsTab(patient, dialog));

        tabPane.getTabs().addAll(examsTab, docsTab);

        VBox root = new VBox(8, tabPane);
        root.setPadding(new Insets(10));

        dialog.setScene(new Scene(root, 760, 520));
        dialog.showAndWait();
    }

    private VBox buildExaminationsTab(Patient patient, Stage owner) {
        TableView<Examination> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(360);

        TableColumn<Examination, String> dateCol = new TableColumn<>("Datum");
        dateCol.setCellValueFactory(d -> new SimpleStringProperty(formatDate(d.getValue().getExaminationDate())));
        dateCol.setPrefWidth(90);

        TableColumn<Examination, String> typeCol = new TableColumn<>("Tip");
        typeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getType()));
        typeCol.setPrefWidth(100);

        TableColumn<Examination, String> diagnosisCol = new TableColumn<>("DG");
        diagnosisCol.setCellValueFactory(d -> new SimpleStringProperty(value(d.getValue().getDiagnosis())));

        TableColumn<Examination, String> therapyCol = new TableColumn<>("TH");
        therapyCol.setCellValueFactory(d -> new SimpleStringProperty(value(d.getValue().getTherapy())));

        table.getColumns().addAll(dateCol, typeCol, diagnosisCol, therapyCol);

        Button addButton = new Button("Novi izveštaj");
        Button editButton = new Button("Izmeni");
        Button deleteButton = new Button("Obriši");

        HBox buttons = new HBox(6, addButton, editButton, deleteButton);

        Runnable loadExams = () -> {
            try {
                ObservableList<Examination> exams = FXCollections.observableArrayList(
                        examinationDao.findByPatientId(patient.getId()));
                table.setItems(exams);
            } catch (SQLException ex) {
                showError("Učitavanje pregleda nije uspelo", ex);
            }
        };

        loadExams.run();

        addButton.setOnAction(e -> {
            showExaminationFormDialog(owner, patient, null, loadExams);
            loadExams.run();
        });
        editButton.setOnAction(e -> {
            Examination selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                showExaminationFormDialog(owner, patient, selected, loadExams);
                loadExams.run();
            }
        });
        deleteButton.setOnAction(e -> {
            Examination selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                try {
                    examinationDao.delete(selected.getId());
                    loadExams.run();
                } catch (SQLException ex) {
                    showError("Brisanje pregleda nije uspelo", ex);
                }
            }
        });

        return new VBox(8, table, buttons);
    }

    private VBox buildDocumentsTab(Patient patient, Stage owner) {
        ListView<com.clinic.model.Document> listView = new ListView<>();
        listView.setPrefHeight(360);

        Runnable loadDocs = () -> {
            try {
                ObservableList<com.clinic.model.Document> docs = FXCollections.observableArrayList(
                        documentDao.findByPatientId(patient.getId()));
                listView.setItems(docs);
                listView.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
                    @Override
                    protected void updateItem(com.clinic.model.Document item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText(null);
                        } else {
                            setText(item.getFileName() + " (" + formatFileSize(item.getFileSize()) + ")");
                        }
                    }
                });
            } catch (SQLException ex) {
                showError("Učitavanje dokumenata nije uspelo", ex);
            }
        };

        loadDocs.run();

        Button openButton = new Button("Otvori");
        Button attachButton = new Button("Priloži");
        Button deleteDocButton = new Button("Obriši");

        openButton.setOnAction(e -> {
            com.clinic.model.Document doc = listView.getSelectionModel().getSelectedItem();
            if (doc != null) {
                try {
                    java.awt.Desktop.getDesktop().open(new File(doc.getFilePath()));
                } catch (IOException ex) {
                    showError("Greška", "Ne može se otvoriti dokument: " + ex.getMessage(), null);
                }
            }
        });

        attachButton.setOnAction(e -> {
            attachDocument(patient);
            loadDocs.run();
        });

        deleteDocButton.setOnAction(e -> {
            com.clinic.model.Document doc = listView.getSelectionModel().getSelectedItem();
            if (doc != null) {
                try {
                    Files.deleteIfExists(Path.of(doc.getFilePath()));
                    documentDao.delete(doc.getId());
                    loadDocs.run();
                } catch (SQLException | IOException ex) {
                    showError("Brisanje dokumenta nije uspelo", ex);
                }
            }
        });

        HBox buttons = new HBox(6, openButton, attachButton, deleteDocButton);
        return new VBox(8, listView, buttons);
    }

    private void showExaminationFormDialog(Stage owner, Patient patient, Examination existing, Runnable onSaved) {
        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle(existing == null ? "Novi izveštaj" : "Izmena izveštaja");

        Label patientLabel = new Label(patient.getLastName() + " " + patient.getFirstName());
        patientLabel.getStyleClass().add("patient-name-label");

        DatePicker datePicker = new DatePicker(existing != null ? existing.getExaminationDate() : LocalDate.now());
        ComboBox<String> typeBox = new ComboBox<>(FXCollections.observableArrayList("na terenu", "u ordinaciji"));
        typeBox.setValue(existing != null ? existing.getType() : "u ordinaciji");
        TextField diagnosisField = new TextField(value(existing != null ? existing.getDiagnosis() : null));
        TextArea findingsArea = new TextArea(value(existing != null ? existing.getFindings() : null));
        findingsArea.setPrefRowCount(4);
        TextField therapyField = new TextField(value(existing != null ? existing.getTherapy() : null));

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));
        grid.addRow(0, new Label("Pacijent:"), patientLabel);
        grid.addRow(1, new Label("Datum pregleda:"), datePicker);
        grid.addRow(2, new Label("Tip:"), typeBox);
        grid.addRow(3, new Label("Dijagnoza (DG):"), diagnosisField);
        grid.addRow(4, new Label("Nalaz:"), findingsArea);
        grid.addRow(5, new Label("Terapija (TH):"), therapyField);

        Button saveButton = new Button("Sačuvaj");
        Button attachButton = new Button("Priloži");
        Button cancelButton = new Button("Otkaži");

        saveButton.setOnAction(e -> {
            if (datePicker.getValue() == null) {
                showInformation("Greška", "Datum pregleda je obavezan.");
                return;
            }
            if (typeBox.getValue() == null) {
                showInformation("Greška", "Tip pregleda je obavezan.");
                return;
            }
            try {
                Examination exam = collectExamination(patient, existing, datePicker, typeBox, diagnosisField, findingsArea, therapyField);
                if (existing == null) {
                    examinationDao.insert(exam);
                } else {
                    examinationDao.update(exam);
                }
                dialog.close();
                if (onSaved != null) onSaved.run();
            } catch (SQLException ex) {
                showError("Greška pri čuvanju pregleda", ex);
            }
        });

        attachButton.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Priloži dokument");
            fileChooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Svi dokumenti", "*.pdf", "*.doc", "*.docx", "*.png", "*.jpg", "*.jpeg"),
                    new FileChooser.ExtensionFilter("PDF dokumenti", "*.pdf"),
                    new FileChooser.ExtensionFilter("Word dokumenti", "*.doc", "*.docx"),
                    new FileChooser.ExtensionFilter("Slike", "*.png", "*.jpg", "*.jpeg")
            );
            File file = fileChooser.showOpenDialog(dialog);
            if (file != null) {
                try {
                    saveAttachedFile(patient, file);
                } catch (IOException ex) {
                    showError("Greška pri prilaganju dokumenta", ex);
                }
            }
        });

        cancelButton.setOnAction(e -> dialog.close());

        Button printButton = new Button("Štampaj");
        Button exportButton = new Button("Export Word");

        printButton.setOnAction(e -> {
            if (!ReportService.templateExists()) {
                showInformation("Štampanje", "Funkcija štampanja će biti dostupna nakon što postavite template.docx u root folder.");
                return;
            }
            try {
                Examination exam = collectExamination(patient, existing, datePicker, typeBox, diagnosisField, findingsArea, therapyField);
                if (existing == null) examinationDao.insert(exam);
                else examinationDao.update(exam);
                ReportService.print(patient, exam);
                dialog.close();
                if (onSaved != null) onSaved.run();
            } catch (Exception ex) {
                showError("Greška pri štampanju", ex);
            }
        });
        exportButton.setOnAction(e -> {
            if (!ReportService.templateExists()) {
                showInformation("Export Word", "Funkcija exporta u Word će biti dostupna nakon što postavite template.docx u root folder.");
                return;
            }
            try {
                Examination exam = collectExamination(patient, existing, datePicker, typeBox, diagnosisField, findingsArea, therapyField);
                if (existing == null) examinationDao.insert(exam);
                else examinationDao.update(exam);
                ReportService.exportWord(patient, exam);
                dialog.close();
                if (onSaved != null) onSaved.run();
            } catch (Exception ex) {
                showError("Greška pri exportu u Word", ex);
            }
        });

        HBox actions = new HBox(6, saveButton, attachButton, cancelButton);
        HBox docActions = new HBox(6, printButton, exportButton);

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(110);
        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labelCol, fieldCol);

        VBox root = new VBox(10, grid, actions, docActions);
        root.setPadding(new Insets(10));

        dialog.setScene(new Scene(root, 440, 450));
        dialog.showAndWait();
    }

    private void attachDocument(Patient patient) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Priloži dokument");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Svi dokumenti", "*.pdf", "*.doc", "*.docx", "*.png", "*.jpg", "*.jpeg"),
                new FileChooser.ExtensionFilter("PDF dokumenti", "*.pdf"),
                new FileChooser.ExtensionFilter("Word dokumenti", "*.doc", "*.docx"),
                new FileChooser.ExtensionFilter("Slike", "*.png", "*.jpg", "*.jpeg")
        );
        File file = fileChooser.showOpenDialog(null);
        if (file != null) {
            try {
                saveAttachedFile(patient, file);
                showInformation("Prilog dodat", "Dokument " + file.getName() + " je uspešno priložen.");
            } catch (IOException ex) {
                showError("Greška pri prilaganju dokumenta", ex);
            }
        }
    }

    private void saveAttachedFile(Patient patient, File file) throws IOException {
        String docsDir = System.getProperty("user.home") + File.separator + ".ambulanta" + File.separator + "documents" + File.separator + patient.getId();
        Files.createDirectories(Path.of(docsDir));
        String ext = "";
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        if (dot > 0) ext = name.substring(dot);
        String uniqueName = UUID.randomUUID().toString() + ext;
        Path target = Path.of(docsDir, uniqueName);
        Files.copy(file.toPath(), target, StandardCopyOption.REPLACE_EXISTING);

        com.clinic.model.Document doc = new com.clinic.model.Document();
        doc.setPatientId(patient.getId());
        doc.setFileName(file.getName());
        doc.setFilePath(target.toString());
        doc.setFileSize(file.length());
        String mime = switch (ext.toLowerCase()) {
            case ".pdf" -> "application/pdf";
            case ".doc" -> "application/msword";
            case ".docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case ".png" -> "image/png";
            case ".jpg", ".jpeg" -> "image/jpeg";
            default -> null;
        };
        doc.setMimeType(mime);
        try {
            documentDao.insert(doc);
        } catch (SQLException ex) {
            throw new IOException("Greška pri čuvanju dokumenta u bazi", ex);
        }
    }

    private Examination collectExamination(Patient patient, Examination existing,
                                            DatePicker datePicker, ComboBox<String> typeBox,
                                            TextField diagnosisField, TextArea findingsArea,
                                            TextField therapyField) {
        Examination exam = existing != null ? existing : new Examination();
        if (existing == null) exam.setPatientId(patient.getId());
        exam.setExaminer("MT Feniks");
        exam.setExaminationDate(datePicker.getValue());
        exam.setType(typeBox.getValue());
        exam.setDiagnosis(diagnosisField.getText().isBlank() ? null : diagnosisField.getText().trim());
        exam.setFindings(findingsArea.getText().isBlank() ? null : findingsArea.getText().trim());
        exam.setTherapy(therapyField.getText().isBlank() ? null : therapyField.getText().trim());
        return exam;
    }

    private String formatFileSize(Long size) {
        if (size == null) return "";
        if (size < 1024) return size + " B";
        if (size < 1024 * 1024) return String.format("%.1f KB", size / 1024.0);
        return String.format("%.1f MB", size / (1024.0 * 1024.0));
    }

    private void showError(String title, Exception ex) {
        Alert alert = new Alert(Alert.AlertType.ERROR, userFriendlyError(ex), ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.showAndWait();
    }

    private void showError(String title, String message, Exception ignored) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.showAndWait();
    }

    private void showInformation(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private String userFriendlyError(Exception ex) {
        String message = ex.getMessage() == null ? "" : ex.getMessage();
        if (message.contains("UNIQUE constraint failed: patients.jmbg")) {
            return "Pacijent sa ovim JMBG već postoji.";
        }
        if (message.contains("FOREIGN KEY constraint failed")) {
            return "Izabrana vrednost nije pronađena u šifarniku.";
        }
        return message.isBlank() ? "Došlo je do neočekivane greške." : message;
    }

    private String formatDate(LocalDate date) {
        return date == null ? "" : DATE_FORMAT.format(date);
    }

    private String formatTime(LocalTime time) {
        return time == null ? "" : TIME_FORMAT.format(time);
    }

    private String value(String value) {
        return value == null ? "" : value;
    }

    private String trim(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static void main(String[] args) {
        launch(args);
    }


}
