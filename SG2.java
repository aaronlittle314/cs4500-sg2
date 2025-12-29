// Coded in Java
// 
// Neal Mason, Aaron Little and Miles Newman 
// CS4500
// 03/12/2025
// 
// SG2 - Program will read a .csv file input by the user, and parse data from that file to two other files.
// Additionally, will write to a third file a binary yes/no if a cell contained valid data or a 0 / invalid data
//
// To Run - in the command prompt: navigate to the src folder.
//          type java SG2 - press enter

import java.io.*;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Pattern;

public class SG2 
{
    // Scanner to read user input
    private static final Scanner scanner = new Scanner(System.in);

    // Stores the user-provided CSV filename
    private static String filename;

    // Source path (current directory)
    private static final String SOURCE_PATH = Paths.get(".").toAbsolutePath().normalize().toString();

    // Output file names
    private static final String NAMES_FILE = "Species.txt";
    private static final String PRESENT_ABSENT_FILE = "PresentAbsent.txt";
    private static final String DATES_FILE = "DatedData.txt";

    // Data structures to store input and output data
    private static final List<String> dates = new ArrayList<>(); 
    private static final List<List<String>> data = new ArrayList<>(); 
    private static List<String> headers = new ArrayList<>(); 
    private static final List<List<String>> PA = new ArrayList<>(); // Presence/Absence matrix

    // Date parser with flexible month/day format
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("M/d/yyyy");

    // Flag to track if any error occurred
    private static boolean hasError = false;

    public static void main(String[] args) 
    {
        // Display intro message
        printIntroduction();

        // Keep asking for filename until a valid CSV is provided
        while (!getValidFilename()) {
            System.out.println("Please ensure that the file exists and ends with .csv");
        }

        // Process the CSV file
        readCSVFile(filename);

        if (!hasError) {
            try {
                // Output summary before writing files
                System.out.println("\nNumber of Species: " + (headers.size() - 1));
                System.out.println("Abundance Counts : " + dates.size());
                System.out.println("\nPress ENTER to continue.");
                scanner.nextLine();

                // Write all outputs and reports
                writeNamesFile();
                writeDatedDataFile();
                writePresentAbsentFile();
                printMaxAbundances();
                printPresenceVectorGroups();
            } catch (IOException e) {
                System.out.println("Error writing output files: " + e.getMessage());
            }
        }

        // End of program
        System.out.println("\nProgram complete. Press ENTER to exit.");
        scanner.nextLine();
    }

    // Prints introductory message to user
    private static void printIntroduction() 
    {
        System.out.println("Welcome to SG2!\nThis program reads a CSV file containing species abundance data.\nIt creates three output files:\n - Species.txt: contains species names\n - DatedData.txt: contains all the dates from the file\n - PresentAbsent.txt: shows binary presence (1) or absence (0) for each species\nIt also prints reports on max abundances per date and matching presence/absence vectors.\n");
    }

    // Validates the filename entered by the user
    private static boolean getValidFilename() {
        System.out.print("Enter the name of the CSV file: ");
        filename = scanner.nextLine().trim();
        File file = new File(SOURCE_PATH, filename);
        if(!filename.toLowerCase().endsWith(".csv"))    {   System.out.println("Error: File is not a CSV file.");   }
        else if(!file.exists()) {   System.out.println("Error: File not found.");   }
        return filename.toLowerCase().endsWith(".csv") && file.exists() && file.isFile();
    }

    // Reads and parses the CSV file
    private static void readCSVFile(String filename) {
        try (BufferedReader br = new BufferedReader(new FileReader(new File(SOURCE_PATH, filename)))) {
            String line;
            boolean isFirstLine = true;

            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", -1);

                if (isFirstLine) {
                    // Validate first line starts with a blank before headers
                    if (!parts[0].isEmpty()) {
                        System.out.println("First line must start with a blank cell before species names.");
                        hasError = true;
                        return;
                    }
                    headers = Arrays.asList(parts);
                    isFirstLine = false;
                    continue;
                }

                // Validate and store date
                String dateStr = parts[0].trim();
                if (!isValidDate(dateStr)) {
                    System.out.println("Invalid date format in line: " + line);
                    System.out.println("Press ENTER to exit.");
                    scanner.nextLine();
                    hasError = true;
                    return;
                }
                dates.add(dateStr);

                // Parse and validate abundance values
                List<String> rowData = new ArrayList<>();
                List<String> paRow = new ArrayList<>();
                for (int i = 1; i < parts.length; i++) {
                    String value = parts[i].trim();
                    try {
                        double num = Double.parseDouble(value);
                        if (num < 0) throw new NumberFormatException();
                        rowData.add(value);
                        paRow.add(num > 0 ? "1" : "0");
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid number in line: " + line);
                        System.out.println("Offending value: " + value);
                        System.out.println("Press ENTER to exit.");
                        scanner.nextLine();
                        hasError = true;
                        return;
                    }
                }

                // Ensure correct number of abundance entries
                if (rowData.size() != headers.size() - 1) {
                    System.out.println("Incorrect number of abundance values in line: " + line);
                    System.out.println("Press ENTER to exit.");
                    scanner.nextLine();
                    hasError = true;
                    return;
                }

                data.add(rowData);
                paRow.add(0, dateStr); // Insert date at the start of PA row
                PA.add(paRow);
            }
        } catch (IOException e) {
            System.out.println("Error reading the file: " + e.getMessage());
        }
    }

    // Validates that a string is a proper date in M/D/YYYY format
    private static boolean isValidDate(String date) {
        try {
            LocalDate.parse(date, DATE_FORMATTER);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    // Writes species names to Species.txt
    private static void writeNamesFile() throws IOException {
        BufferedWriter writer = new BufferedWriter(new FileWriter(new File(SOURCE_PATH, NAMES_FILE)));
        for (int i = 1; i < headers.size(); i++) {
            writer.write(headers.get(i));
            writer.newLine();
        }
        writer.close();
    }

    // Writes all valid dates to DatedData.txt
    private static void writeDatedDataFile() throws IOException {
        BufferedWriter writer = new BufferedWriter(new FileWriter(new File(SOURCE_PATH, DATES_FILE)));
        for (String date : dates) {
            writer.write(date);
            writer.newLine();
        }
        writer.close();
    }

    // Writes binary presence/absence matrix to PresentAbsent.txt
    private static void writePresentAbsentFile() throws IOException {
        BufferedWriter writer = new BufferedWriter(new FileWriter(new File(SOURCE_PATH, PRESENT_ABSENT_FILE)));
        writer.write(String.join(",", headers)); // Write header row
        writer.newLine();
        for (List<String> row : PA) {
            writer.write(String.join(",", row));
            writer.newLine();
        }
        writer.close();
    }

    // Prints max abundance and corresponding species for each date
    private static void printMaxAbundances() {
        System.out.println("\nMax Abundances Per Date:");
        for (int i = 0; i < data.size(); i++) {
            double max = -1;
            List<String> species = new ArrayList<>();
            for (int j = 0; j < data.get(i).size(); j++) {
                double val = Double.parseDouble(data.get(i).get(j));
                if (val > max) {
                    max = val;
                    species.clear();
                    species.add(headers.get(j + 1));
                } else if (val == max) {
                    species.add(headers.get(j + 1));
                }
            }
            System.out.println(dates.get(i) + " -> Max: " + max + " | Species: " + String.join(", ", species));
        }
    }

    // Groups and prints dates sharing the same presence/absence vector
    private static void printPresenceVectorGroups() {
        System.out.println("\nDates Sharing the Same Presence/Absence Vector:");
        Map<String, List<String>> groups = new HashMap<>();
        for (List<String> row : PA) {
            String key = String.join(",", row.subList(1, row.size()));
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(row.get(0));
        }
        for (Map.Entry<String, List<String>> entry : groups.entrySet()) {
            if (entry.getValue().size() > 1) {
                System.out.println(entry.getKey() + " occurs " + entry.getValue().size() + " times: " + String.join(", ", entry.getValue()));
            }
        }
    }
}



