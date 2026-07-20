package com.clinic;

import com.clinic.db.DatabaseManager;
import com.clinic.model.Examination;
import com.clinic.model.Patient;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;

public class DataSeeder {
    private static final List<String> FIRST_NAMES_M = List.of(
            "Marko", "Nikola", "Stefan", "Milan", "Aleksandar",
            "Petar", "Dejan", "Ivan", "Vladimir", "Miroslav",
            "Goran", "Zoran", "Bojan", "Dragan", "Siniša",
            "Saša", "Miloš", "Nenad", "Jovan", "Filip",
            "Predrag", "Dušan", "Darko", "Nemanja", "Luka");

    private static final List<String> FIRST_NAMES_F = List.of(
            "Marija", "Jelena", "Milica", "Ana", "Ivana",
            "Tamara", "Katarina", "Snežana", "Biljana", "Dragana",
            "Tijana", "Milana", "Nevena", "Sandra", "Jovana",
            "Maja", "Nataša", "Aleksandra", "Danijela", "Slavica",
            "Mirjana", "Ljiljana", "Vesna", "Bojana", "Dijana");

    private static final List<String> LAST_NAMES = List.of(
            "Jovanović", "Petrović", "Nikolić", "Marković", "Đorđević",
            "Stojanović", "Ilić", "Pavlović", "Milošević", "Kostić",
            "Popović", "Vasić", "Ristić", "Todorović", "Stevanović",
            "Lukić", "Obradović", "Mitić", "Savić", "Simić",
            "Dimitrijević", "Pavić", "Kojić", "Miljković", "Živković");

    private static final List<String> CITIES = List.of(
            "Beograd", "Novi Sad", "Niš", "Kragujevac", "Subotica",
            "Zrenjanin", "Pančevo", "Čačak", "Kraljevo", "Novi Pazar",
            "Šabac", "Smederevo", "Leskovac", "Vranje", "Požarevac",
            "Užice", "Valjevo", "Sombor", "Kikinda", "Vršac");

    private static final List<String> ADDRESSES = List.of(
            "Kneza Miloša %d", "Cara Dušana %d", "Kralja Petra %d",
            "Bulevar Oslobođenja %d", "Maksima Gorkog %d",
            "Save Kovačevića %d", "Vojvode Stepe %d", "Branka Radičevića %d",
            "Njegoševa %d", "Karađorđeva %d", "Strahinjića Bana %d",
            "Knez Mihailova %d", "Zeleni venac %d", "Dositejeva %d",
            "Banijska %d", "Jove Ilića %d", "Vojvode Putnika %d",
            "Hajduk Stankova %d", "Svetog Save %d", "Mlade Bosne %d");

    private static final List<String> PHONE_PREFIXES = List.of(
            "060", "061", "062", "063", "064", "065", "066", "069");

    private static final List<String> DIAGNOSES = List.of(
            "Hipertenzija", "Dijabetes tip 2", "Angina pectoris", "Bronhitis", "Grip",
            "Upala grla", "Lumbalni sindrom", "Cervikalni sindrom", "Gastritis", "Čir na želucu",
            "Urinarna infekcija", "Anemija", "Alergijski rinitis", "Astma", "Dermatitis",
            "Koronarna bolest", "Artritis", "Osteoporoza", "Migrena", "Anksioznost",
            "Depresija", "Insomnija", "Hipotireoza", "Gojaznost", "Dehidratacija");

    private static final List<String> FINDINGS = List.of(
            "Pacijent svestan, komunikativan, afebrilan.",
            "RR povišen, šumovi na srcu ne čuju se.",
            "Auskultatorno: vezikularno disanje, bez propratnih fenomena.",
            "Broj leukocita povišen, CRP pozitivan.",
            "EKG: sinusni ritam, bez ishemijskih promena.",
            "Gasne analize: uredan nalaz.",
            "Laboratorija: povišen nivo glukoze u krvi.",
            "RTG pluća: uredan nalaz.",
            "UZ abdomena: bez patoloških promena.",
            "Pregledom nije utvrđeno odstupanje od normale.",
            "Temperatura 38.5°C, ždrelo crvenilo, tonzile uvećane.",
            "Pacijent se žali na bol u donjem delu leđa, Lasegue negativan.",
            "Edem donjih ekstremiteta, koža bleda, puls slab.",
            "Povišen ukupni holesterol i LDL frakcija.",
            "Pacijent navodi vrtoglavicu i nestabilnost pri hodu.");

    private static final List<String> THERAPIES = List.of(
            "RESTIS 20mg 1x1", "EUTIROX 50mcg 1x1", "NORMOREN 5mg 1x1",
            "AMOXICILIN 500mg 3x1/7 dana", "BRUFEN 600mg 2x1/5 dana",
            "PANADOL 500mg 2x1", "DICLOFENAC 75mg 1x1/5 dana",
            "RANITAL 150mg 1x1", "DIAZEPAM 2mg 1x1/10 dana",
            "B12 vitamini 1x1", "PARACETAMOL 500mg 3x1",
            "Magnezijum 400mg 1x1", "C vitamin 1000mg 1x1",
            "PROBIOTIK 1x2/10 dana", "EBASTEL 10mg 1x1",
            "SALBUTAMOL aerosol 2udaha 4x1", "METFORMIN 500mg 2x1",
            "LOSARTAN 25mg 1x1", "ATENOLOL 50mg 1x1", "HEPARIN 0.3ml sc");

    private static final Random RANDOM = new Random();

    private final DatabaseManager databaseManager;

    public DataSeeder(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public void seedIfEmpty(int count) {
        try {
            var patientDao = new com.clinic.dao.PatientDao(databaseManager);
            if (patientDao.count(new com.clinic.dao.PatientSearchCriteria()) > 0) {
                return;
            }
            var cityDao = new com.clinic.dao.CityDao(databaseManager);
            for (String city : CITIES) {
                cityDao.add(city);
            }
            var examinationDao = new com.clinic.dao.ExaminationDao(databaseManager);
            for (int i = 0; i < count; i++) {
                Patient patient = generatePatient();
                patientDao.insert(patient);
                int numExams = 2 + RANDOM.nextInt(6);
                for (int j = 0; j < numExams; j++) {
                    Examination exam = generateExamination(patient.getId());
                    examinationDao.insert(exam);
                }
            }
        } catch (SQLException ex) {
            System.err.println("Seeding data failed: " + ex.getMessage());
        }
    }

    private Examination generateExamination(int patientId) {
        Examination exam = new Examination();
        exam.setPatientId(patientId);
        exam.setExaminer("MT Feniks");
        exam.setExaminationDate(LocalDate.of(2020 + RANDOM.nextInt(6), 1 + RANDOM.nextInt(12), 1 + RANDOM.nextInt(28)));
        exam.setType(pick(List.of("na terenu", "u ordinaciji")));
        exam.setDiagnosis(pick(DIAGNOSES));
        exam.setFindings(pick(FINDINGS));
        if (RANDOM.nextBoolean()) {
            exam.setTherapy(pick(THERAPIES));
        }
        return exam;
    }

    private Patient generatePatient() {
        boolean male = RANDOM.nextBoolean();
        Patient patient = new Patient();
        patient.setFirstName(male ? pick(FIRST_NAMES_M) : pick(FIRST_NAMES_F));
        patient.setLastName(pick(LAST_NAMES));
        patient.setGender(male ? "Muški" : "Ženski");

        int year = 1940 + RANDOM.nextInt(65);
        int month = 1 + RANDOM.nextInt(12);
        int day = 1 + RANDOM.nextInt(28);
        patient.setBirthDate(LocalDate.of(year, month, day));

        String jmbg = String.format("%013d", 1000000000000L + (long) (RANDOM.nextDouble() * 8999999999999L));
        patient.setJmbg(jmbg);

        patient.setParentName(pick(LAST_NAMES));
        patient.setAddress(String.format(pick(ADDRESSES), 1 + RANDOM.nextInt(150)));
        patient.setCity(pick(CITIES));
        patient.setPhone(pick(PHONE_PREFIXES) + String.format("%06d", RANDOM.nextInt(1000000)));
        patient.setMobile(pick(PHONE_PREFIXES) + String.format("%06d", RANDOM.nextInt(1000000)));
        patient.setEmail((patient.getFirstName() + "." + patient.getLastName() + "@example.com").toLowerCase());
        return patient;
    }

    private static <T> T pick(List<T> items) {
        return items.get(RANDOM.nextInt(items.size()));
    }
}
