package com.clinic;

import com.clinic.dao.CityDao;
import com.clinic.dao.PatientDao;
import com.clinic.dao.PatientSearchCriteria;
import com.clinic.db.DatabaseManager;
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
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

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

    private final ObservableList<Patient> patients = FXCollections.observableArrayList();
    private final ObservableList<String> cities = FXCollections.observableArrayList();

    private TableView<Patient> patientTable;
    private Label statusLabel;

    private TextField searchId;
    private TextField searchFirstName;
    private TextField searchLastName;
    private TextField searchBirthYear;
    private TextField searchCity;
    private TextField searchPhone;
    private ComboBox<Object> limitBox;

    private TextField firstNameField;
    private TextField lastNameField;
    private DatePicker birthDatePicker;
    private ComboBox<String> genderBox;
    private TextField jmbgField;
    private TextField parentNameField;
    private TextField addressField;
    private ComboBox<String> cityBox;
    private TextField phoneField;
    private TextField emailField;

    private Patient selectedPatient;

    @Override
    public void start(Stage stage) {
        DatabaseManager databaseManager = new DatabaseManager();
        patientDao = new PatientDao(databaseManager);
        cityDao = new CityDao(databaseManager);

        new DataSeeder(databaseManager).seedIfEmpty(200);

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

        reloadCities();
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
        Button examinationsButton = new Button("Prikaži preglede");
        Button dictionariesButton = new Button("Šifarnici/Rečnici");

        searchButton.setOnAction(event -> searchPatients());
        resetButton.setOnAction(event -> resetSearch());
        examinationsButton.setOnAction(event -> showInformation("Pregledi", "Ovaj ekran je spreman za povezivanje sa modulom pregleda."));
        dictionariesButton.setOnAction(event -> showCityDictionary());

        ToolBar toolBar = new ToolBar(searchButton, resetButton, new Separator(Orientation.VERTICAL), examinationsButton, dictionariesButton);
        VBox wrapper = new VBox(6, grid, toolBar);
        wrapper.getStyleClass().add("top-section");
        return wrapper;
    }

    private SplitPane buildMainContent() {
        VBox tableArea = new VBox(6, buildPatientTable(), buildStatusBar());
        VBox.setVgrow(patientTable, Priority.ALWAYS);

        VBox form = buildPatientForm();

        SplitPane splitPane = new SplitPane(tableArea, form);
        splitPane.setDividerPositions(0.68);
        SplitPane.setResizableWithParent(form, false);
        return splitPane;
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

        TableColumn<Patient, String> phone = new TableColumn<>("Telefon");
        phone.setCellValueFactory(data -> new SimpleStringProperty(value(data.getValue().getPhone())));

        patientTable.getColumns().addAll(id, firstName, lastName, birthDate, visitDate, visitTime, city, phone);
        patientTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> populateForm(newValue));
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

    private VBox buildPatientForm() {
        Button examinationsButton = new Button("Pregledi");
        Button newButton = new Button("Novi pacijent");
        Button saveButton = new Button("Sačuvaj");
        Button deleteButton = new Button("Obriši");

        examinationsButton.setOnAction(event -> showInformation("Pregledi", "Pregledi još nisu registrovani u ovom modulu kartoteke."));
        newButton.setOnAction(event -> clearForm());
        saveButton.setOnAction(event -> savePatient());
        deleteButton.setOnAction(event -> deleteSelectedPatient());

        HBox actions = new HBox(6, examinationsButton, newButton, saveButton, deleteButton);
        actions.getStyleClass().add("form-actions");

        firstNameField = new TextField();
        lastNameField = new TextField();
        birthDatePicker = new DatePicker();
        genderBox = new ComboBox<>(FXCollections.observableArrayList("Muški", "Ženski"));
        jmbgField = new TextField();

        parentNameField = new TextField();
        addressField = new TextField();
        cityBox = new ComboBox<>(cities);
        cityBox.setEditable(true);
        phoneField = new TextField();
        emailField = new TextField();

        VBox form = new VBox(10,
                actions,
                section("Osnovni podaci", formGrid(
                        "Ime", firstNameField,
                        "Prezime", lastNameField,
                        "Datum rođenja", birthDatePicker,
                        "Pol", genderBox,
                        "JMBG", jmbgField
                )),
                section("Kontakt i lični podaci", formGrid(
                        "Ime roditelja", parentNameField,
                        "Adresa", addressField,
                        "Grad", cityBox,
                        "Telefon", phoneField,
                        "Email", emailField
                )));
        form.getStyleClass().add("patient-form");
        form.setMinWidth(390);
        form.setPrefWidth(430);
        return form;
    }

    private VBox section(String title, GridPane grid) {
        Label label = new Label(title);
        label.getStyleClass().add("section-title");
        VBox box = new VBox(6, label, grid);
        box.getStyleClass().add("form-section");
        return box;
    }

    private GridPane formGrid(Object... labelAndControlPairs) {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(7);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(125);
        ColumnConstraints controls = new ColumnConstraints();
        controls.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labels, controls);

        for (int i = 0; i < labelAndControlPairs.length; i += 2) {
            Label label = new Label(labelAndControlPairs[i].toString());
            javafx.scene.Node control = (javafx.scene.Node) labelAndControlPairs[i + 1];
            if (control instanceof TextField textField) {
                textField.setMaxWidth(Double.MAX_VALUE);
            }
            if (control instanceof ComboBox<?> comboBox) {
                comboBox.setMaxWidth(Double.MAX_VALUE);
            }
            if (control instanceof DatePicker datePicker) {
                datePicker.setMaxWidth(Double.MAX_VALUE);
            }
            grid.add(label, 0, i / 2);
            grid.add(control, 1, i / 2);
        }
        return grid;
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

    private void populateForm(Patient patient) {
        selectedPatient = patient;
        if (patient == null) {
            return;
        }
        firstNameField.setText(value(patient.getFirstName()));
        lastNameField.setText(value(patient.getLastName()));
        birthDatePicker.setValue(patient.getBirthDate());
        genderBox.setValue(patient.getGender());
        jmbgField.setText(value(patient.getJmbg()));
        parentNameField.setText(value(patient.getParentName()));
        addressField.setText(value(patient.getAddress()));
        cityBox.setValue(patient.getCity());
        phoneField.setText(value(patient.getPhone()));
        emailField.setText(value(patient.getEmail()));
    }

    private void clearForm() {
        selectedPatient = null;
        patientTable.getSelectionModel().clearSelection();
        firstNameField.clear();
        lastNameField.clear();
        birthDatePicker.setValue(null);
        genderBox.setValue(null);
        jmbgField.clear();
        parentNameField.clear();
        addressField.clear();
        cityBox.setValue(null);
        cityBox.getEditor().clear();
        phoneField.clear();
        emailField.clear();
        firstNameField.requestFocus();
    }

    private void savePatient() {
        if (!validatePatientForm()) {
            return;
        }
        try {
            Patient patient = selectedPatient == null ? new Patient() : selectedPatient;
            applyForm(patient);
            if (selectedPatient == null) {
                patientDao.insert(patient);
            } else {
                patientDao.update(patient);
            }
            addTypedCityIfNeeded(patient.getCity());
            reloadCities();
            searchPatients();
            selectPatient(patient.getId());
        } catch (SQLException ex) {
            showError("Čuvanje nije uspelo", ex);
        }
    }

    private boolean validatePatientForm() {
        if (isBlank(firstNameField.getText())) {
            showInformation("Nedostaje podatak", "Ime je obavezno.");
            return false;
        }
        if (isBlank(lastNameField.getText())) {
            showInformation("Nedostaje podatak", "Prezime je obavezno.");
            return false;
        }
        if (firstNameField.getText().trim().length() > MAX_NAME_LENGTH) {
            showInformation("Neispravan unos", "Ime može imati najviše " + MAX_NAME_LENGTH + " znakova.");
            return false;
        }
        if (lastNameField.getText().trim().length() > MAX_NAME_LENGTH) {
            showInformation("Neispravan unos", "Prezime može imati najviše " + MAX_NAME_LENGTH + " znakova.");
            return false;
        }
        if (birthDatePicker.getValue() != null && birthDatePicker.getValue().isAfter(LocalDate.now())) {
            showInformation("Neispravan datum", "Datum rođenja ne može biti u budućnosti.");
            return false;
        }
        if (!isBlank(jmbgField.getText()) && !jmbgField.getText().trim().matches("\\d{" + MAX_JMBG_LENGTH + "}")) {
            showInformation("Neispravan JMBG", "JMBG mora imati tačno " + MAX_JMBG_LENGTH + " cifara.");
            return false;
        }
        if (tooLong(parentNameField, MAX_PARENT_NAME_LENGTH, "Ime roditelja")) {
            return false;
        }
        if (tooLong(addressField, MAX_ADDRESS_LENGTH, "Adresa")) {
            return false;
        }
        if (!isBlank(cityBox.getEditor().getText()) && cityBox.getEditor().getText().trim().length() > MAX_CITY_LENGTH) {
            showInformation("Neispravan unos", "Grad može imati najviše " + MAX_CITY_LENGTH + " znakova.");
            return false;
        }
        if (tooLong(phoneField, MAX_PHONE_LENGTH, "Telefon")) {
            return false;
        }
        if (!isBlank(emailField.getText())) {
            String email = emailField.getText().trim();
            if (email.length() > MAX_EMAIL_LENGTH) {
                showInformation("Neispravan unos", "Email može imati najviše " + MAX_EMAIL_LENGTH + " znakova.");
                return false;
            }
            if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
                showInformation("Neispravan email", "Unesite ispravnu email adresu.");
                return false;
            }
        }
        return true;
    }

    private boolean tooLong(TextField field, int maxLength, String label) {
        if (!isBlank(field.getText()) && field.getText().trim().length() > maxLength) {
            showInformation("Neispravan unos", label + " može imati najviše " + maxLength + " znakova.");
            return true;
        }
        return false;
    }

    private void applyForm(Patient patient) {
        patient.setFirstName(firstNameField.getText().trim());
        patient.setLastName(lastNameField.getText().trim());
        patient.setBirthDate(birthDatePicker.getValue());
        patient.setGender(genderBox.getValue());
        patient.setJmbg(trim(jmbgField.getText()));
        patient.setParentName(trim(parentNameField.getText()));
        patient.setAddress(trim(addressField.getText()));
        patient.setCity(trim(cityBox.getEditor().getText()));
        patient.setPhone(trim(phoneField.getText()));
        patient.setEmail(trim(emailField.getText()));
    }

    private void deleteSelectedPatient() {
        if (selectedPatient == null || selectedPatient.getId() == null) {
            showInformation("Brisanje pacijenta", "Izaberite pacijenta pre brisanja.");
            return;
        }
        ButtonType delete = new ButtonType("Obriši", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Otkaži", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Obrisati izabranog pacijenta?", delete, cancel);
        alert.setHeaderText(selectedPatient.getLastName() + " " + selectedPatient.getFirstName());
        alert.showAndWait().filter(delete::equals).ifPresent(button -> {
            try {
                patientDao.delete(selectedPatient.getId());
                clearForm();
                searchPatients();
            } catch (SQLException ex) {
                showError("Brisanje nije uspelo", ex);
            }
        });
    }

    private void addTypedCityIfNeeded(String city) throws SQLException {
        if (!isBlank(city) && !cities.contains(city)) {
            cityDao.add(city);
        }
    }

    private void selectPatient(Integer id) {
        if (id == null) {
            return;
        }
        patients.stream()
                .filter(patient -> id.equals(patient.getId()))
                .findFirst()
                .ifPresent(patient -> patientTable.getSelectionModel().select(patient));
    }

    private void reloadCities() {
        try {
            cities.setAll(cityDao.findAll());
        } catch (SQLException ex) {
            showError("Učitavanje gradova nije uspelo", ex);
        }
    }

    private void showCityDictionary() {
        Stage dialog = new Stage();
        dialog.setTitle("Šifarnici/Rečnici - gradovi");
        dialog.initModality(Modality.APPLICATION_MODAL);

        ListView<String> cityList = new ListView<>(cities);
        TextField cityName = new TextField();
        cityName.setPromptText("Naziv grada");

        Button add = new Button("Dodaj");
        Button rename = new Button("Preimenuj");
        Button delete = new Button("Obriši");

        cityList.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> cityName.setText(value(newValue)));

        add.setOnAction(event -> {
            if (!isBlank(cityName.getText())) {
                runCityAction(() -> cityDao.add(cityName.getText()));
            }
        });
        rename.setOnAction(event -> {
            String selected = cityList.getSelectionModel().getSelectedItem();
            if (!isBlank(selected) && !isBlank(cityName.getText())) {
                runCityAction(() -> cityDao.rename(selected, cityName.getText()));
            }
        });
        delete.setOnAction(event -> {
            String selected = cityList.getSelectionModel().getSelectedItem();
            if (!isBlank(selected)) {
                runCityAction(() -> cityDao.delete(selected));
            }
        });

        HBox buttons = new HBox(6, add, rename, delete);
        VBox content = new VBox(8, cityList, cityName, buttons);
        content.setPadding(new Insets(10));

        dialog.setScene(new Scene(content, 360, 440));
        dialog.showAndWait();
        reloadCities();
    }

    private void runCityAction(SqlRunnable action) {
        try {
            action.run();
            reloadCities();
        } catch (SQLException ex) {
            showError("Izmena šifarnika nije uspela", ex);
        }
    }

    private void showInformation(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private void showError(String title, Exception ex) {
        Alert alert = new Alert(Alert.AlertType.ERROR, userFriendlyError(ex), ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(title);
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

    @FunctionalInterface
    private interface SqlRunnable {
        void run() throws SQLException;
    }
}
