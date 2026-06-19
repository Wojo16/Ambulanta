package com.clinic;

import com.clinic.db.DatabaseManager;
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
            for (int i = 0; i < count; i++) {
                Patient patient = generatePatient();
                patientDao.insert(patient);
            }
        } catch (SQLException ex) {
            System.err.println("Seeding data failed: " + ex.getMessage());
        }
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
