import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

// ==================== STATION CLASS ====================
class Station {
    String name;
    String code;
    
    Station(String name, String code) {
        this.name = name;
        this.code = code;
    }
}

// ==================== TRAIN ROUTE CLASS ====================
class TrainRoute {
    String stationCode;
    LocalTime arrivalTime;
    LocalTime departureTime;
    int distanceFromStart;
    
    TrainRoute(String stationCode, String arrival, String departure, int distance) {
        this.stationCode = stationCode;
        this.arrivalTime = LocalTime.parse(arrival);
        this.departureTime = LocalTime.parse(departure);
        this.distanceFromStart = distance;
    }
}

// ==================== TRAIN CLASS ====================
class Train {
    String trainNo;
    String name;
    List<TrainRoute> route;
    Map<String, Integer> seatAvailability;
    Map<String, Map<String, Integer>> dateWiseAvailability;
    
    // Constants
    private static final int GENERAL_SEATS = 100;
    private static final int SLEEPER_SEATS = 72;
    private static final int AC_SEATS = 48;
    
    Train(String trainNo, String name) {
        this.trainNo = trainNo;
        this.name = name;
        this.route = new ArrayList<>();
        this.seatAvailability = new HashMap<>();
        this.dateWiseAvailability = new HashMap<>();
        initializeSeats();
    }
    
    private void initializeSeats() {
        seatAvailability.put("GENERAL", GENERAL_SEATS);
        seatAvailability.put("SLEEPER", SLEEPER_SEATS);
        seatAvailability.put("AC", AC_SEATS);
    }
    
    void addStation(String code, String arrival, String departure, int distance) {
        route.add(new TrainRoute(code, arrival, departure, distance));
    }
    
    boolean connectsStations(String src, String dest) {
        int srcIdx = -1, destIdx = -1;
        for (int i = 0; i < route.size(); i++) {
            if (route.get(i).stationCode.equals(src)) srcIdx = i;
            if (route.get(i).stationCode.equals(dest)) destIdx = i;
        }
        return srcIdx != -1 && destIdx != -1;
    }
    
    boolean hasStation(String stationCode) {
        return route.stream().anyMatch(tr -> tr.stationCode.equals(stationCode));
    }
    
    int getStationIndex(String stationCode) {
        for (int i = 0; i < route.size(); i++) {
            if (route.get(i).stationCode.equals(stationCode)) return i;
        }
        return -1;
    }
    
    int getDistance(String src, String dest) {
        int srcDist = 0, destDist = 0;
        for (TrainRoute tr : route) {
            if (tr.stationCode.equals(src)) srcDist = tr.distanceFromStart;
            if (tr.stationCode.equals(dest)) destDist = tr.distanceFromStart;
        }
        return Math.abs(destDist - srcDist);
    }
    
    String getDepartureTime(String station) {
        for (TrainRoute tr : route) {
            if (tr.stationCode.equals(station)) {
                return tr.departureTime.format(DateTimeFormatter.ofPattern("HH:mm"));
            }
        }
        return "N/A";
    }
    
    String getArrivalTime(String station) {
        for (TrainRoute tr : route) {
            if (tr.stationCode.equals(station)) {
                return tr.arrivalTime.format(DateTimeFormatter.ofPattern("HH:mm"));
            }
        }
        return "N/A";
    }
    
    LocalTime getArrivalTimeObj(String station) {
        for (TrainRoute tr : route) {
            if (tr.stationCode.equals(station)) return tr.arrivalTime;
        }
        return null;
    }
    
    LocalTime getDepartureTimeObj(String station) {
        for (TrainRoute tr : route) {
            if (tr.stationCode.equals(station)) return tr.departureTime;
        }
        return null;
    }
    
    int getAvailableSeats(String cls, String date) {
        if (!dateWiseAvailability.containsKey(date)) {
            return seatAvailability.get(cls);
        }
        return dateWiseAvailability.get(date).getOrDefault(cls, seatAvailability.get(cls));
    }
    
    boolean bookSeat(String cls, String date) {
        if (!dateWiseAvailability.containsKey(date)) {
            Map<String, Integer> dateSeats = new HashMap<>();
            dateSeats.put("GENERAL", GENERAL_SEATS);
            dateSeats.put("SLEEPER", SLEEPER_SEATS);
            dateSeats.put("AC", AC_SEATS);
            dateWiseAvailability.put(date, dateSeats);
        }
        
        int available = dateWiseAvailability.get(date).get(cls);
        if (available > 0) {
            dateWiseAvailability.get(date).put(cls, available - 1);
            return true;
        }
        return false;
    }
    
    String getCurrentPosition(LocalDateTime journeyDateTime) {
        LocalDateTime now = LocalDateTime.now();
        
        if (now.isBefore(journeyDateTime)) {
            return route.get(0).stationCode;
        }
        
        LocalTime startTime = route.get(0).departureTime;
        LocalDateTime journeyStart = journeyDateTime.with(startTime);
        long minutesElapsed = ChronoUnit.MINUTES.between(journeyStart, now);
        
        for (int i = route.size() - 1; i >= 0; i--) {
            LocalTime stationTime = route.get(i).arrivalTime;
            long minutesToStation = ChronoUnit.MINUTES.between(startTime, stationTime);
            
            if (minutesElapsed >= minutesToStation) {
                return route.get(i).stationCode;
            }
        }
        
        return route.get(0).stationCode;
    }
    
    String getTimeToStation(String targetStation, LocalDateTime journeyDateTime) {
        LocalDateTime now = LocalDateTime.now();
        
        TrainRoute targetRoute = null;
        for (TrainRoute tr : route) {
            if (tr.stationCode.equals(targetStation)) {
                targetRoute = tr;
                break;
            }
        }
        
        if (targetRoute == null) return "Unknown";
        
        LocalTime startTime = route.get(0).departureTime;
        LocalDateTime targetArrival = journeyDateTime.with(targetRoute.arrivalTime);
        
        if (now.isAfter(targetArrival)) {
            return "Already arrived";
        }
        
        long minutesRemaining = ChronoUnit.MINUTES.between(now, targetArrival);
        long hours = minutesRemaining / 60;
        long minutes = minutesRemaining % 60;
        
        return String.format("%d hours %d minutes", hours, minutes);
    }
}

// ==================== ALTERNATE ROUTE CLASS ====================
class AlternateRoute {
    Train firstTrain;
    Train secondTrain;
    String connectingStation;
    int totalDistance;
    int layoverMinutes;
    
    AlternateRoute(Train t1, Train t2, String connecting, int distance, int layover) {
        this.firstTrain = t1;
        this.secondTrain = t2;
        this.connectingStation = connecting;
        this.totalDistance = distance;
        this.layoverMinutes = layover;
    }
}

// ==================== TICKET CLASS ====================
class Ticket {
    String pnr;
    String passengerName;
    String passengerEmail;
    String passengerPhone;
    String from;
    String to;
    String trainNo;
    String trainName;
    String cls;
    double fare;
    int distance;
    String departureTime;
    String arrivalTime;
    String paymentMethod;
    String journeyDate;
    LocalDateTime bookingDateTime;
    boolean cancelled;
    
    Ticket(String passengerName, String email, String phone, String from, String to, 
           String trainNo, String trainName, String cls, double fare, int distance, 
           String depTime, String arrTime, String payment, String date) {
        this.pnr = generatePNR();
        this.passengerName = passengerName;
        this.passengerEmail = email;
        this.passengerPhone = phone;
        this.from = from;
        this.to = to;
        this.trainNo = trainNo;
        this.trainName = trainName;
        this.cls = cls;
        this.fare = fare;
        this.distance = distance;
        this.departureTime = depTime;
        this.arrivalTime = arrTime;
        this.paymentMethod = payment;
        this.journeyDate = date;
        this.bookingDateTime = LocalDateTime.now();
        this.cancelled = false;
    }
    
    String generatePNR() {
        return "PNR" + System.currentTimeMillis() % 1000000000;
    }
    
    void printTicket() {
        System.out.println("\n+=======================================+");
        System.out.println("|         INDIAN RAILWAY E-TICKET            |");
        System.out.println("+=======================================+");
        System.out.println("  PNR Number      : " + pnr);
        System.out.println("  Status          : " + (cancelled ? "CANCELLED" : "CONFIRMED"));
        System.out.println("  Passenger Name  : " + passengerName);
        System.out.println("  Email           : " + passengerEmail);
        System.out.println("  Phone           : " + passengerPhone);
        System.out.println("  Train           : " + trainNo + " - " + trainName);
        System.out.println("  Journey Date    : " + journeyDate);
        System.out.println("  From            : " + from + " (Dep: " + departureTime + ")");
        System.out.println("  To              : " + to + " (Arr: " + arrivalTime + ")");
        System.out.println("  Distance        : " + distance + " km");
        System.out.println("  Class           : " + cls);
        System.out.println("  Fare            : INR" + String.format("%.2f", fare));
        System.out.println("  Payment Mode    : " + paymentMethod);
        System.out.println("  Booked On       : " + bookingDateTime.format(
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")));
        System.out.println("========================================\n");
    }
}

// ==================== MAIN SYSTEM CLASS ====================
public class RailwayReservationSystem {
    // Constants
    private static final int ADVANCE_BOOKING_DAYS = 120;
    private static final int MIN_LAYOVER_MINUTES = 30;
    private static final int MAX_LAYOVER_MINUTES = 720;
    private static final int MAX_ALTERNATE_ROUTES = 5;
    
    private static final double GENERAL_RATE = 1.0;
    private static final double SLEEPER_RATE = 1.5;
    private static final double AC_RATE = 2.5;
    
    // Data
    static List<Station> stations = new ArrayList<>();
    static List<Train> trains = new ArrayList<>();
    static List<Ticket> bookedTickets = new ArrayList<>();
    static Scanner sc = new Scanner(System.in);
    
    public static void main(String[] args) {
        try {
            initializeStations();
            initializeTrains();
            
            while (true) {
                displayMainMenu();
                
                int choice = getIntInput("Enter choice: ", 1, 9);
                
                switch (choice) {
                    case 1:
                        viewStations();
                        break;
                    case 2:
                        searchTrains();
                        break;
                    case 3:
                        bookTicket();
                        break;
                    case 4:
                        trackTrain();
                        break;
                    case 5:
                        viewBookedTickets();
                        break;
                    case 6:
                        cancelTicket();
                        break;
                    case 7:
                        searchByPNR();
                        break;
                    case 8:
                        viewTrainSchedule();
                        break;
                    case 9:
                        System.out.println("\n* Thank you for using Railway Reservation System!");
                        sc.close();
                        return;
                }
            }
        } catch (Exception e) {
            System.err.println("X System Error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (sc != null) sc.close();
        }
    }
    
    static void displayMainMenu() {
        System.out.println("\n+=======================================+");
        System.out.println("|  INDIAN RAILWAY RESERVATION SYSTEM         |");
        System.out.println("+=======================================+");
        System.out.println("  1. View All Stations");
        System.out.println("  2. Search Trains");
        System.out.println("  3. Book Ticket");
        System.out.println("  4. Track My Train");
        System.out.println("  5. View Booked Tickets");
        System.out.println("  6. Cancel Ticket");
        System.out.println("  7. Search Ticket by PNR");
        System.out.println("  8. View Train Schedule");
        System.out.println("  9. Exit");
        System.out.println("=========================================");
    }
    
    // ==================== INITIALIZATION ====================
    static void initializeStations() {
        stations.add(new Station("Mumbai Central", "BCT"));
        stations.add(new Station("Delhi Junction", "DLI"));
        stations.add(new Station("Howrah Junction", "HWH"));
        stations.add(new Station("Chennai Central", "MAS"));
        stations.add(new Station("Bengaluru City", "BNC"));
        stations.add(new Station("Pune Junction", "PUNE"));
        stations.add(new Station("Ahmedabad Junction", "ADI"));
        stations.add(new Station("Hyderabad Deccan", "HYB"));
        stations.add(new Station("Kolkata", "KOAA"));
        stations.add(new Station("Jaipur Junction", "JP"));
        stations.add(new Station("Lucknow", "LKO"));
        stations.add(new Station("Kanpur Central", "CNB"));
        stations.add(new Station("Nagpur Junction", "NGP"));
        stations.add(new Station("Indore Junction", "INDB"));
        stations.add(new Station("Bhopal Junction", "BPL"));
        stations.add(new Station("Visakhapatnam", "VSKP"));
        stations.add(new Station("Patna Junction", "PNBE"));
        stations.add(new Station("Vadodara Junction", "BRC"));
        stations.add(new Station("Agra Cantt", "AGC"));
        stations.add(new Station("Varanasi Junction", "BSB"));
        stations.add(new Station("Surat", "ST"));
        stations.add(new Station("Rajkot Junction", "RJT"));
        stations.add(new Station("Madurai Junction", "MDU"));
        stations.add(new Station("Coimbatore Junction", "CBE"));
        stations.add(new Station("Kochi", "ERS"));
        stations.add(new Station("Thiruvananthapuram", "TVC"));
        stations.add(new Station("Guwahati", "GHY"));
        stations.add(new Station("Bhubaneswar", "BBS"));
        stations.add(new Station("Ranchi", "RNC"));
        stations.add(new Station("Raipur Junction", "RPR"));
        stations.add(new Station("Gwalior Junction", "GWL"));
        stations.add(new Station("Vijayawada Junction", "BZA"));
        stations.add(new Station("Mysuru Junction", "MYS"));
        stations.add(new Station("Jodhpur Junction", "JU"));
        stations.add(new Station("Amritsar Junction", "ASR"));
        stations.add(new Station("Chandigarh", "CDG"));
        stations.add(new Station("Dehradun", "DDN"));
        stations.add(new Station("Jammu Tawi", "JAT"));
        stations.add(new Station("Udaipur City", "UDZ"));
        stations.add(new Station("Aurangabad", "AWB"));
    }
    
    static void initializeTrains() {
        Train t1 = new Train("12951", "Mumbai Rajdhani Express");
        t1.addStation("BCT", "00:00", "16:40", 0);
        t1.addStation("BRC", "20:15", "20:25", 392);
        t1.addStation("ADI", "22:40", "22:50", 492);
        t1.addStation("JP", "07:05", "07:15", 1038);
        t1.addStation("DLI", "11:35", "11:35", 1384);
        trains.add(t1);
        
        Train t2 = new Train("12301", "Howrah Rajdhani Express");
        t2.addStation("HWH", "00:00", "17:00", 0);
        t2.addStation("BBS", "22:35", "22:40", 442);
        t2.addStation("VSKP", "03:45", "03:55", 682);
        t2.addStation("BZA", "08:15", "08:20", 912);
        t2.addStation("NGP", "16:30", "16:40", 1256);
        t2.addStation("BPL", "21:15", "21:20", 1488);
        t2.addStation("DLI", "08:55", "08:55", 1968);
        trains.add(t2);
        
        Train t3 = new Train("12621", "Tamil Nadu Express");
        t3.addStation("MAS", "00:00", "21:50", 0);
        t3.addStation("GNT", "03:15", "03:20", 342);
        t3.addStation("BZA", "04:45", "04:50", 432);
        t3.addStation("HYB", "10:15", "10:25", 782);
        t3.addStation("NGP", "17:45", "17:55", 1168);
        t3.addStation("BPL", "23:20", "23:25", 1412);
        t3.addStation("JBP", "02:45", "02:50", 1652);
        t3.addStation("CNB", "10:15", "10:20", 2178);
        t3.addStation("DLI", "16:55", "16:55", 2392);
        trains.add(t3);
        
        Train t4 = new Train("12431", "Bangalore Rajdhani");
        t4.addStation("BNC", "00:00", "20:00", 0);
        t4.addStation("HYB", "05:40", "05:50", 578);
        t4.addStation("NGP", "12:15", "12:25", 958);
        t4.addStation("BPL", "17:50", "17:55", 1198);
        t4.addStation("GWL", "23:35", "23:40", 1558);
        t4.addStation("AGC", "01:15", "01:20", 1698);
        t4.addStation("DLI", "05:55", "05:55", 2168);
        trains.add(t4);
        
        Train t5 = new Train("12809", "Howrah Mail");
        t5.addStation("BCT", "00:00", "20:05", 0);
        t5.addStation("NGP", "07:00", "07:10", 748);
        t5.addStation("RPR", "10:45", "10:50", 1008);
        t5.addStation("BBS", "21:15", "21:25", 1628);
        t5.addStation("HWH", "08:20", "08:20", 2128);
        trains.add(t5);
        
        Train t6 = new Train("12217", "Sampark Kranti Express");
        t6.addStation("DLI", "00:00", "17:40", 0);
        t6.addStation("AGC", "22:05", "22:10", 204);
        t6.addStation("GWL", "23:50", "23:55", 344);
        t6.addStation("BPL", "05:10", "05:15", 704);
        t6.addStation("NGP", "11:35", "11:45", 998);
        t6.addStation("PUNE", "20:50", "20:50", 1448);
        trains.add(t6);
        
        Train t7 = new Train("12009", "Shatabdi Express");
        t7.addStation("BCT", "00:00", "06:25", 0);
        t7.addStation("BRC", "10:11", "10:13", 392);
        t7.addStation("ADI", "13:20", "13:20", 492);
        trains.add(t7);
        
        Train t8 = new Train("12723", "Telangana Express");
        t8.addStation("HYB", "00:00", "17:35", 0);
        t8.addStation("NGP", "04:10", "04:20", 478);
        t8.addStation("BPL", "09:35", "09:40", 718);
        t8.addStation("JBP", "13:15", "13:20", 958);
        t8.addStation("CNB", "21:40", "21:45", 1498);
        t8.addStation("LKO", "00:20", "00:30", 1708);
        t8.addStation("DLI", "08:45", "08:45", 2238);
        trains.add(t8);
        
        Train t9 = new Train("12859", "Gitanjali Express");
        t9.addStation("BCT", "00:00", "06:20", 0);
        t9.addStation("NGP", "18:05", "18:15", 748);
        t9.addStation("RPR", "21:40", "21:50", 1008);
        t9.addStation("BBS", "08:55", "09:05", 1628);
        t9.addStation("HWH", "19:50", "19:50", 2128);
        trains.add(t9);
        
        Train t10 = new Train("12423", "Delhi-Jaipur Rajdhani");
        t10.addStation("DLI", "00:00", "15:20", 0);
        t10.addStation("JP", "20:45", "20:45", 308);
        trains.add(t10);
        
        Train t11 = new Train("12607", "Lalbagh Express");
        t11.addStation("MAS", "00:00", "06:00", 0);
        t11.addStation("BNC", "12:15", "12:15", 362);
        trains.add(t11);
        
        Train t12 = new Train("12123", "Deccan Queen");
        t12.addStation("BCT", "00:00", "07:10", 0);
        t12.addStation("PUNE", "10:35", "10:35", 192);
        trains.add(t12);
    }
    
    // ==================== INPUT VALIDATION HELPERS ====================
    static int getIntInput(String prompt, int min, int max) {
        while (true) {
            try {
                System.out.print(prompt);
                String input = sc.nextLine().trim();
                int value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("✗ Please enter a number between " + min + " and " + max);
            } catch (NumberFormatException e) {
                System.out.println("✗ Invalid input! Please enter a valid number.");
            }
        }
    }
    
    static String getValidatedString(String prompt, String regex, String errorMsg) {
        while (true) {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            if (!input.isEmpty() && input.matches(regex)) {
                return input;
            }
            System.out.println("✗ " + errorMsg);
        }
    }
    
    static String getValidatedEmail() {
        String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        return getValidatedString("Enter email: ", emailRegex, 
            "Invalid email format! (e.g., user@example.com)");
    }
    
    static String getValidatedPhone() {
        String phoneRegex = "^[6-9]\\d{9}$";
        return getValidatedString("Enter phone (10 digits): ", phoneRegex, 
            "Invalid phone! Must be 10 digits starting with 6-9");
    }
    
    static LocalDate getJourneyDate() {
        LocalDate today = LocalDate.now();
        LocalDate maxDate = today.plusDays(ADVANCE_BOOKING_DAYS);
        
        while (true) {
            System.out.println("\n══════════ SELECT JOURNEY DATE ══════════");
            System.out.println("  Today: " + today.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
            System.out.println("  Booking allowed up to " + ADVANCE_BOOKING_DAYS + " days in advance");
            System.out.print("  Enter date (DD-MM-YYYY): ");
            String dateInput = sc.nextLine().trim();
            
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
                LocalDate journeyDate = LocalDate.parse(dateInput, formatter);
                
                if (journeyDate.isBefore(today)) {
                    System.out.println("✗ Cannot book for past dates!");
                    continue;
                }
                
                if (journeyDate.isAfter(maxDate)) {
                    System.out.println("✗ Cannot book more than " + ADVANCE_BOOKING_DAYS + " days in advance!");
                    continue;
                }
                
                return journeyDate;
                
            } catch (DateTimeParseException e) {
                System.out.println("✗ Invalid format! Use DD-MM-YYYY (e.g., 25-12-2024)");
            }
        }
    }
    
    // ==================== STATION OPERATIONS ====================
    static void viewStations() {
        System.out.println("\n═══════════════ STATION LIST ═══════════════");
        int count = 0;
        for (Station station : stations) {
            System.out.printf("%-3d. %-30s (%s)\n", ++count, station.name, station.code);
        }
        System.out.println("\n💡 TIP: Use station codes for booking (e.g., BCT, DLI)");
    }
    
    static String getStationName(String code) {
        if (code == null || code.isEmpty()) return "Unknown";
        for (Station s : stations) {
            if (s.code.equals(code)) {
                return s.name + " (" + code + ")";
            }
        }
        return code;
    }
    
    static boolean isValidStation(String code) {
        return stations.stream().anyMatch(s -> s.code.equals(code));
    }
    
    // ==================== TRAIN SEARCH ====================
    static void searchTrains() {
        try {
            System.out.print("\nEnter source code: ");
            String src = sc.nextLine().toUpperCase().trim();
            
            if (!isValidStation(src)) {
                System.out.println("✗ Invalid source station code!");
                return;
            }
            
            System.out.print("Enter destination code: ");
            String dest = sc.nextLine().toUpperCase().trim();
            
            if (!isValidStation(dest)) {
                System.out.println("✗ Invalid destination station code!");
                return;
            }
            
            if (src.equals(dest)) {
                System.out.println("✗ Source and destination cannot be same!");
                return;
            }
            
            List<Train> availableTrains = new ArrayList<>();
            for (Train t : trains) {
                if (t.connectsStations(src, dest)) {
                    availableTrains.add(t);
                }
            }
            
            if (availableTrains.isEmpty()) {
                System.out.println("\n✗ No direct trains available.");
                
                List<AlternateRoute> alternateRoutes = findAlternateRoutes(src, dest);
                
                if (alternateRoutes.isEmpty()) {
                    System.out.println("✗ No alternate routes found.");
                } else {
                    displayAlternateRoutes(src, dest, alternateRoutes);
                }
                return;
            }
            
            System.out.println("\n════════════ AVAILABLE TRAINS ════════════");
            for (Train t : availableTrains) {
                int distance = t.getDistance(src, dest);
                System.out.println("\n┌─────────────────────────────────────────┐");
                System.out.println("│ " + t.trainNo + " - " + t.name);
                System.out.println("│ Dep: " + t.getDepartureTime(src) + 
                                 " | Arr: " + t.getArrivalTime(dest));
                System.out.println("│ Distance: " + distance + " km");
                System.out.println("│ Seats - Gen:" + t.seatAvailability.get("GENERAL") +
                                 " Slp:" + t.seatAvailability.get("SLEEPER") +
                                 " AC:" + t.seatAvailability.get("AC"));
                System.out.println("└─────────────────────────────────────────┘");
            }
        } catch (Exception e) {
            System.out.println("✗ Error during search: " + e.getMessage());
        }
    }
    
    // ==================== ALTERNATE ROUTES ====================
    static List<AlternateRoute> findAlternateRoutes(String src, String dest) {
        List<AlternateRoute> alternateRoutes = new ArrayList<>();
        
        try {
            for (Train train1 : trains) {
                if (!train1.hasStation(src)) continue;
                
                for (Train train2 : trains) {
                    if (train1 == train2) continue;
                    if (!train2.hasStation(dest)) continue;
                    
                    for (TrainRoute tr1 : train1.route) {
                        String connectingStation = tr1.stationCode;
                        
                        int srcIdx1 = train1.getStationIndex(src);
                        int connIdx1 = train1.getStationIndex(connectingStation);
                        if (connIdx1 <= srcIdx1) continue;
                        
                        int connIdx2 = train2.getStationIndex(connectingStation);
                        int destIdx2 = train2.getStationIndex(dest);
                        boolean isReverse2 = destIdx2 < connIdx2;
                        
                        LocalTime arr1 = train1.getArrivalTimeObj(connectingStation);
                        LocalTime dep2 = train2.getDepartureTimeObj(connectingStation);
                        
                        if (arr1 == null || dep2 == null) continue;
                        
                        int layover = dep2.toSecondOfDay() - arr1.toSecondOfDay();
                        if (layover < 0) layover += 24 * 60 * 60;
                        layover = layover / 60;
                        
                        if (!isReverse2 && (layover < MIN_LAYOVER_MINUTES || layover > MAX_LAYOVER_MINUTES)) continue;
                        
                        int dist1 = train1.getDistance(src, connectingStation);
                        int dist2 = train2.getDistance(connectingStation, dest);
                        int totalDist = dist1 + dist2;
                        
                        alternateRoutes.add(new AlternateRoute(train1, train2, 
                                                              connectingStation, 
                                                              totalDist, layover));
                    }
                }
            }
            
            alternateRoutes.sort(Comparator.comparingInt(r -> r.totalDistance));
        } catch (Exception e) {
            System.out.println("⚠ Error finding alternate routes: " + e.getMessage());
        }
        
        return alternateRoutes;
    }
    
    static void displayAlternateRoutes(String src, String dest, List<AlternateRoute> routes) {
        System.out.println("\n+=======================================+");
        System.out.println("|     RECOMMENDED ALTERNATE ROUTES           |");
        System.out.println("+=======================================+");
        System.out.println("\n* Found " + routes.size() + " alternate route(s)!\n");
        
        int count = 1;
        for (AlternateRoute route : routes) {
            if (count > MAX_ALTERNATE_ROUTES) break;
            
            System.out.println("+---------------------------------------+");
            System.out.println("| OPTION " + count + ":");
            System.out.println("+---------------------------------------+");
            System.out.println("| FIRST TRAIN:");
            System.out.println("|   " + route.firstTrain.trainNo + " - " + route.firstTrain.name);
            System.out.println("|   From: " + getStationName(src));
            System.out.println("|   To: " + getStationName(route.connectingStation));
            System.out.println("|   Dep: " + route.firstTrain.getDepartureTime(src) + 
                             " | Arr: " + route.firstTrain.getArrivalTime(route.connectingStation));
            System.out.println("|   Distance: " + route.firstTrain.getDistance(src, route.connectingStation) + " km");
            System.out.println("|");
            System.out.println("| CHANGE AT: " + getStationName(route.connectingStation));
            System.out.println("|   Layover: " + (route.layoverMinutes / 60) + "h " + 
                             (route.layoverMinutes % 60) + "m");
            System.out.println("|");
            System.out.println("| SECOND TRAIN:");
            System.out.println("|   " + route.secondTrain.trainNo + " - " + route.secondTrain.name);
            System.out.println("|   From: " + getStationName(route.connectingStation));
            System.out.println("|   To: " + getStationName(dest));
            System.out.println("|   Dep: " + route.secondTrain.getDepartureTime(route.connectingStation) + 
                             " | Arr: " + route.secondTrain.getArrivalTime(dest));
            System.out.println("|   Distance: " + route.secondTrain.getDistance(route.connectingStation, dest) + " km");
            System.out.println("|");
            System.out.println("| TOTAL: " + route.totalDistance + " km");
            System.out.println("+---------------------------------------+\n");
            
            count++;
        }
        
        System.out.println("💡 TIP: Book both tickets separately!");
    }
    
    // ==================== TICKET BOOKING ====================
    static void bookTicket() {
        try {
            System.out.println("\n════════════ PASSENGER DETAILS ════════════");
            System.out.print("Passenger name: ");
            String name = sc.nextLine().trim();
            
            if (name.isEmpty()) {
                System.out.println("✗ Name cannot be empty!");
                return;
            }
            
            String email = getValidatedEmail();
            String phone = getValidatedPhone();
            
            System.out.print("\nSource code: ");
            String src = sc.nextLine().toUpperCase().trim();
            
            if (!isValidStation(src)) {
                System.out.println("✗ Invalid source station!");
                return;
            }
            
            System.out.print("Destination code: ");
            String dest = sc.nextLine().toUpperCase().trim();
            
            if (!isValidStation(dest)) {
                System.out.println("✗ Invalid destination station!");
                return;
            }
            
            if (src.equals(dest)) {
                System.out.println("✗ Source and destination cannot be same!");
                return;
            }
            
            LocalDate journeyDate = getJourneyDate();
            String dateStr = journeyDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
            
            List<Train> availableTrains = new ArrayList<>();
            for (Train t : trains) {
                if (t.connectsStations(src, dest)) {
                    availableTrains.add(t);
                }
            }
            
            if (availableTrains.isEmpty()) {
                System.out.println("\n✗ No direct trains available.");
                
                List<AlternateRoute> alternateRoutes = findAlternateRoutes(src, dest);
                
                if (!alternateRoutes.isEmpty()) {
                    displayAlternateRoutes(src, dest, alternateRoutes);
                    System.out.print("\nBook alternate route? Enter option (1-" + 
                                     Math.min(MAX_ALTERNATE_ROUTES, alternateRoutes.size()) + ") or 0 to cancel: ");
                    int opt = getIntInput("", 0, Math.min(MAX_ALTERNATE_ROUTES, alternateRoutes.size()));

                    if (opt > 0 && opt <= Math.min(MAX_ALTERNATE_ROUTES, alternateRoutes.size())) {
                        AlternateRoute sel = alternateRoutes.get(opt - 1);
                        System.out.println("\nBooking first leg: " + src + " -> " + sel.connectingStation);
                        bookSpecificTrain(name, email, phone, src, sel.connectingStation, sel.firstTrain, dateStr);
                        System.out.println("\nBooking second leg: " + sel.connectingStation + " -> " + dest);
                        bookSpecificTrain(name, email, phone, sel.connectingStation, dest, sel.secondTrain, dateStr);
                        return;
                    }
                }
                return;
            }

            System.out.println("\n════════════ AVAILABLE TRAINS ════════════");
            for (int i = 0; i < availableTrains.size(); i++) {
                Train t = availableTrains.get(i);
                int distance = t.getDistance(src, dest);
                System.out.println((i + 1) + ". " + t.trainNo + " - " + t.name);
                System.out.println("   Dep: " + t.getDepartureTime(src) + 
                                 " | Arr: " + t.getArrivalTime(dest) + 
                                 " | Distance: " + distance + " km");
                System.out.println("   General: " + t.getAvailableSeats("GENERAL", dateStr) +
                                 " | Sleeper: " + t.getAvailableSeats("SLEEPER", dateStr) +
                                 " | AC: " + t.getAvailableSeats("AC", dateStr));
                System.out.println();
            }

            int trainChoice = getIntInput("Select train (1-" + availableTrains.size() + "): ", 
                                         1, availableTrains.size());
            Train selectedTrain = availableTrains.get(trainChoice - 1);
            bookSpecificTrain(name, email, phone, src, dest, selectedTrain, dateStr);
            
        } catch (Exception e) {
            System.out.println("✗ Booking error: " + e.getMessage());
        }
    }

    static void bookSpecificTrain(String name, String email, String phone, String src, 
                                  String dest, Train selectedTrain, String journeyDate) {
        try {
            int distance = selectedTrain.getDistance(src, dest);

            System.out.println("\n============ SELECT CLASS ============");
            System.out.println("1. GENERAL   (INR" + GENERAL_RATE + "/km)  - Total: INR" + (distance * GENERAL_RATE));
            System.out.println("2. SLEEPER   (INR" + SLEEPER_RATE + "/km)  - Total: INR" + (distance * SLEEPER_RATE));
            System.out.println("3. AC        (INR" + AC_RATE + "/km)  - Total: INR" + (distance * AC_RATE));
            
            int classChoice = getIntInput("Enter choice: ", 1, 3);

            String cls;
            double pricePerKm;
            switch (classChoice) {
                case 1:
                    cls = "GENERAL";
                    pricePerKm = GENERAL_RATE;
                    break;
                case 2:
                    cls = "SLEEPER";
                    pricePerKm = SLEEPER_RATE;
                    break;
                case 3:
                    cls = "AC";
                    pricePerKm = AC_RATE;
                    break;
                default:
                    System.out.println("✗ Invalid class!");
                    return;
            }

            int avail = selectedTrain.getAvailableSeats(cls, journeyDate);
            if (avail == 0) {
                System.out.println("✗ No seats available in " + cls + " class for this date!");
                return;
            }

            double totalFare = distance * pricePerKm;

            System.out.println("\n============ FARE SUMMARY ============");
            System.out.println("Distance: " + distance + " km");
            System.out.println("Rate: INR" + pricePerKm + " per km");
            System.out.println("Class: " + cls);
            System.out.println("Available Seats: " + avail);
            System.out.println("Total Fare: INR" + String.format("%.2f", totalFare));
            System.out.println("=====================================");

            System.out.print("\nConfirm booking? (Y/N): ");
            String confirm = sc.nextLine().trim().toUpperCase();
            if (!confirm.equals("Y")) {
                System.out.println("X Booking cancelled!");
                return;
            }

            String paymentMethod = processPayment(totalFare);

            if (paymentMethod == null) {
                System.out.println("✗ Payment failed!");
                return;
            }

            selectedTrain.bookSeat(cls, journeyDate);

            Ticket ticket = new Ticket(name, email, phone, src, dest, selectedTrain.trainNo,
                                       selectedTrain.name, cls, totalFare, distance,
                                       selectedTrain.getDepartureTime(src),
                                       selectedTrain.getArrivalTime(dest),
                                       paymentMethod, journeyDate);
            bookedTickets.add(ticket);

            System.out.println("\n* Ticket booked successfully!");
            ticket.printTicket();
            
        } catch (Exception e) {
            System.out.println("X Error during booking: " + e.getMessage());
        }
    }

    // ==================== PAYMENT PROCESSING ====================
    static String processPayment(double amount) {
        try {
            System.out.println("\n════════════ PAYMENT OPTIONS ════════════");
            System.out.println("1. Credit/Debit Card");
            System.out.println("2. UPI");
            System.out.println("3. Net Banking");
            System.out.println("4. Wallet (Paytm/PhonePe)");
            
            int paymentChoice = getIntInput("Select payment method: ", 1, 4);

            switch (paymentChoice) {
                case 1:
                    return processCardPayment(amount);
                case 2:
                    return processUPIPayment(amount);
                case 3:
                    return processNetBankingPayment(amount);
                case 4:
                    return processWalletPayment(amount);
                default:
                    return null;
            }
        } catch (Exception e) {
            System.out.println("✗ Payment processing error: " + e.getMessage());
            return null;
        }
    }

    static String processCardPayment(double amount) {
        try {
            String cardRegex = "^\\d{4}$";
            System.out.print("\nEnter last 4 digits of card: ");
            String cardNo = sc.nextLine().trim();
            if (!cardNo.matches(cardRegex)) {
                System.out.println("✗ Invalid! Enter 4 digits");
                return null;
            }
            System.out.print("Enter CVV (will not be stored): ");
            sc.nextLine();
            System.out.print("Enter expiry (MM/YY): ");
            sc.nextLine();
            
            System.out.println("Processing payment...");
            Thread.sleep(1000);
            System.out.println("* Payment of INR" + String.format("%.2f", amount) + " successful via Card");
            return "Card ****" + cardNo;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    static String processUPIPayment(double amount) {
        try {
            System.out.print("\nEnter UPI ID: ");
            String upi = sc.nextLine().trim();
            if (upi.isEmpty()) {
                System.out.println("X UPI ID cannot be empty!");
                return null;
            }
            
            System.out.println("Processing UPI payment...");
            Thread.sleep(800);
            System.out.println("* Payment of INR" + String.format("%.2f", amount) + " successful via UPI");
            return "UPI - " + upi;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    static String processNetBankingPayment(double amount) {
        try {
            System.out.print("\nEnter bank name: ");
            String bank = sc.nextLine().trim();
            if (bank.isEmpty()) {
                System.out.println("X Bank name cannot be empty!");
                return null;
            }
            
            System.out.print("Enter user id: ");
            String user = sc.nextLine().trim();
            
            System.out.println("Processing netbanking...");
            Thread.sleep(1000);
            System.out.println("* Payment of INR" + String.format("%.2f", amount) + " successful via NetBanking");
            return "NetBanking - " + bank;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    static String processWalletPayment(double amount) {
        try {
            System.out.print("\nEnter wallet name (Paytm/PhonePe/etc): ");
            String wallet = sc.nextLine().trim();
            if (wallet.isEmpty()) {
                System.out.println("X Wallet name cannot be empty!");
                return null;
            }
            
            String mobile = getValidatedPhone();
            
            System.out.println("Processing wallet payment...");
            Thread.sleep(800);
            System.out.println("* Payment of INR" + String.format("%.2f", amount) + " successful via " + wallet);
            return wallet + " - " + mobile;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    // ==================== TRAIN TRACKING ====================
    static void trackTrain() {
        try {
            if (bookedTickets.isEmpty()) {
                System.out.println("\n✗ No booked tickets to track.");
                return;
            }
            
            List<Ticket> activeTickets = new ArrayList<>();
            for (Ticket t : bookedTickets) {
                if (!t.cancelled) activeTickets.add(t);
            }
            
            if (activeTickets.isEmpty()) {
                System.out.println("\n✗ No active tickets to track.");
                return;
            }
            
            System.out.println("\n============ YOUR ACTIVE TICKETS ============");
            for (int i = 0; i < activeTickets.size(); i++) {
                Ticket t = activeTickets.get(i);
                System.out.println((i+1) + ". PNR: " + t.pnr + " | " + 
                                 getStationName(t.from) + " -> " + getStationName(t.to) + 
                                 " | " + t.journeyDate);
            }
            
            int choice = getIntInput("\nSelect ticket to track (1-" + activeTickets.size() + "): ", 
                                    1, activeTickets.size());
            
            Ticket sel = activeTickets.get(choice-1);
            Train train = null;
            for (Train t : trains) {
                if (t.trainNo.equals(sel.trainNo)) {
                    train = t;
                    break;
                }
            }
            
            if (train == null) {
                System.out.println("✗ Train information not found!");
                return;
            }
            
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
            LocalDate journeyDate = LocalDate.parse(sel.journeyDate, formatter);
            LocalDateTime journeyDateTime = journeyDate.atTime(
                LocalTime.parse(sel.departureTime, DateTimeFormatter.ofPattern("HH:mm")));
            
            String curr = train.getCurrentPosition(journeyDateTime);
            String eta = train.getTimeToStation(sel.to, journeyDateTime);
            
            System.out.println("\n════════════ TRAIN TRACKING ════════════");
            System.out.println("Train: " + train.trainNo + " - " + train.name);
            System.out.println("Journey Date: " + sel.journeyDate);
            System.out.println("Current Position: " + getStationName(curr));
            System.out.println("Your Destination: " + getStationName(sel.to));
            System.out.println("ETA: " + eta);
            System.out.println("═══════════════════════════════════════");
            
        } catch (Exception e) {
            System.out.println("✗ Error tracking train: " + e.getMessage());
        }
    }

    // ==================== VIEW TICKETS ====================
    static void viewBookedTickets() {
        if (bookedTickets.isEmpty()) {
            System.out.println("\n✗ No booked tickets found.");
            return;
        }
        
        System.out.println("\n════════════ ALL BOOKED TICKETS ════════════");
        for (Ticket t : bookedTickets) {
            t.printTicket();
        }
    }

    // ==================== CANCEL TICKET ====================
    static void cancelTicket() {
        try {
            if (bookedTickets.isEmpty()) {
                System.out.println("\n✗ No tickets to cancel.");
                return;
            }
            
            List<Ticket> activeTickets = new ArrayList<>();
            for (Ticket t : bookedTickets) {
                if (!t.cancelled) activeTickets.add(t);
            }
            
            if (activeTickets.isEmpty()) {
                System.out.println("\n✗ No active tickets to cancel.");
                return;
            }
            
            System.out.println("\n============ YOUR ACTIVE TICKETS ============");
            for (int i = 0; i < activeTickets.size(); i++) {
                Ticket t = activeTickets.get(i);
                System.out.println((i+1) + ". PNR: " + t.pnr + " | " + t.passengerName + 
                                 " | " + getStationName(t.from) + " -> " + getStationName(t.to) + 
                                 " | INR" + String.format("%.2f", t.fare));
            }
            
            int choice = getIntInput("\nSelect ticket to cancel (1-" + activeTickets.size() + ") or 0 to go back: ", 
                                    0, activeTickets.size());
            
            if (choice == 0) return;
            
            Ticket sel = activeTickets.get(choice-1);
            
            System.out.println("\n⚠ WARNING: Cancellation charges may apply!");
            System.out.print("Confirm cancellation? (Y/N): ");
            String confirm = sc.nextLine().trim().toUpperCase();
            
            if (!confirm.equals("Y")) {
                System.out.println("✗ Cancellation aborted!");
                return;
            }
            
            sel.cancelled = true;
            double refund = sel.fare * 0.8;
            
            System.out.println("\n* Ticket cancelled successfully!");
            System.out.println("PNR: " + sel.pnr);
            System.out.println("Cancellation Charge (20%): INR" + String.format("%.2f", sel.fare * 0.2));
            System.out.println("Refund Amount: INR" + String.format("%.2f", refund));
            System.out.println("Refund will be processed in 5-7 business days.");
            
        } catch (Exception e) {
            System.out.println("X Error cancelling ticket: " + e.getMessage());
        }
    }
    
    // ==================== SEARCH BY PNR ====================
    static void searchByPNR() {
        try {
            System.out.print("\nEnter PNR Number: ");
            String pnr = sc.nextLine().trim().toUpperCase();
            
            if (pnr.isEmpty()) {
                System.out.println("✗ PNR cannot be empty!");
                return;
            }
            
            Ticket found = null;
            for (Ticket t : bookedTickets) {
                if (t.pnr.equals(pnr)) {
                    found = t;
                    break;
                }
            }
            
            if (found == null) {
                System.out.println("X No ticket found with PNR: " + pnr);
                return;
            }
            
            System.out.println("\n* Ticket found!");
            found.printTicket();
            
        } catch (Exception e) {
            System.out.println("X Error searching PNR: " + e.getMessage());
        }
    }
    
    // ==================== VIEW TRAIN SCHEDULE ====================
    static void viewTrainSchedule() {
        try {
            System.out.print("\nEnter Train Number: ");
            String trainNo = sc.nextLine().trim().toUpperCase();
            
            Train found = null;
            for (Train t : trains) {
                if (t.trainNo.equals(trainNo)) {
                    found = t;
                    break;
                }
            }
            
            if (found == null) {
                System.out.println("✗ Train not found!");
                return;
            }
            
            System.out.println("\n═══════════════════════════════════════════");
            System.out.println("TRAIN: " + found.trainNo + " - " + found.name);
            System.out.println("═══════════════════════════════════════════");
            System.out.printf("%-4s %-25s %-10s %-10s %-10s\n", 
                            "Sr.", "Station", "Arrival", "Departure", "Distance");
            System.out.println("────────────────────────────────────────────");
            
            for (int i = 0; i < found.route.size(); i++) {
                TrainRoute tr = found.route.get(i);
                String arr = tr.arrivalTime.format(DateTimeFormatter.ofPattern("HH:mm"));
                String dep = tr.departureTime.format(DateTimeFormatter.ofPattern("HH:mm"));
                
                if (i == 0) arr = "START";
                if (i == found.route.size() - 1) dep = "END";
                
                System.out.printf("%-4d %-25s %-10s %-10s %-10d km\n", 
                                (i + 1), getStationName(tr.stationCode), 
                                arr, dep, tr.distanceFromStart);
            }
            System.out.println("═══════════════════════════════════════════\n");
            
        } catch (Exception e) {
            System.out.println("✗ Error viewing schedule: " + e.getMessage());
        }
    }
}