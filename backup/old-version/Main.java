package cinebook;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;

public class Main {

    static JFrame frame;
    static JPanel mainPanel;
    static CardLayout cardLayout;

    static String selectedMovie;
    static int ticketPrice = 200;
    
    static Movie selectedMovieObject;
    static Show selectedShow;
    static User currentUser = new User(1, "Test User", "test@gmail.com", "test123");
    
    static MovieManager movieManager = new MovieManager();
    static BookingManager bookingManager = new BookingManager();
    static int nextBookingId = 1;

    public static void main(String[] args) {

        frame = new JFrame("CineBook - Movie Ticket Booking");
        frame.setSize(900, 600);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        mainPanel.add(createHomeScreen(), "Home");
        mainPanel.add(createMoviesScreen(), "Movies");
        mainPanel.add(createShowScreen(), "Shows");
        mainPanel.add(createSeatScreen(), "Seats");
        mainPanel.add(createBookingHistoryScreen(), "History");

        frame.add(mainPanel);
        frame.setVisible(true);
    }

    static JPanel createHomeScreen() {
        JPanel panel = new JPanel(new GridLayout(2, 1));

        JLabel title = new JLabel("Welcome to CineBook", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 36));

        JButton button = new JButton("Explore Movies");
        button.addActionListener(e -> showScreen("Movies"));
        
        JButton historyButton = new JButton("My Bookings");
        historyButton.addActionListener(e -> {
            showScreen("History");
        });

        panel.add(title);
        panel.add(button);
        panel.add(createHomeButton(), BorderLayout.SOUTH);
        return panel;
        
        
    }

    static JPanel createMoviesScreen() {

        JPanel panel = new JPanel(new BorderLayout());

        JLabel heading = new JLabel("Now Showing", SwingConstants.CENTER);
        heading.setFont(new Font("Arial", Font.BOLD, 30));

        JPanel movieList = new JPanel(new GridLayout(3, 1, 10, 10));

        for (Movie movie : movieManager.getAllMovies()) {

            JButton button = new JButton(movie.title);

            button.addActionListener(e -> {
                selectedMovieObject = movie;
                selectedMovie = movie.title;
                showScreen("Shows");
            });

            movieList.add(button);
        }

        panel.add(heading, BorderLayout.NORTH);
        panel.add(movieList, BorderLayout.CENTER);
        panel.add(createHomeButton(), BorderLayout.SOUTH);

        return panel;
    }

    static JPanel createShowScreen() {
        JPanel panel = new JPanel(new GridLayout(4, 1, 10, 10));

        JLabel heading = new JLabel("Select Show - " + "Choose a time",
                SwingConstants.CENTER);
        heading.setFont(new Font("Arial", Font.BOLD, 25));

        String[] timings = {"10:00 AM", "2:00 PM", "6:00 PM"};

        panel.add(heading);

        for (String time : timings) {
            JButton button = new JButton(time);

            button.addActionListener(e -> {
                selectedShow = new Show(
                    1, selectedMovieObject, "Today", time
                );
                showScreen("Seats");
            });

            panel.add(button);
        }
        panel.add(createHomeButton(), BorderLayout.SOUTH);
        return panel;
    }

    static JPanel createSeatScreen() {

        JPanel panel = new JPanel(new BorderLayout());

        JLabel heading = new JLabel("Select Your Seats",
                SwingConstants.CENTER);
        heading.setFont(new Font("Arial", Font.BOLD, 25));


        
        JPanel seats = new JPanel(new GridLayout(4, 5, 8, 8));

        for (int i = 1; i <= 20; i++) {
            JButton seat = new JButton("S" + i);
            seat.setBackground(Color.WHITE);

            seat.addActionListener(e -> {
                if (seat.getBackground().equals(Color.GREEN)) {
                    seat.setBackground(Color.WHITE);
                } else {
                    seat.setBackground(Color.GREEN);
                }
            });

            seats.add(seat);
        }

        JButton confirmButton = new JButton("Confirm Booking");

        confirmButton.addActionListener(e -> {
            ArrayList<String> selectedSeatNames = new ArrayList<>();

            for (Component component : seats.getComponents()) {
                JButton seat = (JButton) component;

                if (seat.getBackground().equals(Color.GREEN)) {
                    selectedSeatNames.add(seat.getText());
                }
            }

            if (selectedSeatNames.isEmpty()) {
                JOptionPane.showMessageDialog(frame,
                        "Please select at least one seat.");
                return;
            }

            Booking booking = new Booking(
                nextBookingId++,
                currentUser,
                selectedShow,
                selectedSeatNames
            );

            booking.displayBooking();

            JOptionPane.showMessageDialog(frame,
                "BOOKING CONFIRMED!\n\n" +
                "Movie: " + selectedShow.movie.title +
                "\nShow: " + selectedShow.time +
                "\nSeats: " + booking.selectedSeats +
                "\nTotal: ₹" + booking.totalAmount
            );
            
            bookingManager.addBooking(booking);
        });


        panel.add(heading, BorderLayout.NORTH);
        panel.add(seats, BorderLayout.CENTER);
        JPanel bottomPanel = new JPanel();
        bottomPanel.add(createHomeButton());
        bottomPanel.add(confirmButton);

        panel.add(bottomPanel, BorderLayout.SOUTH);

        return panel;
    }

    static void showScreen(String screenName) {
        cardLayout.show(mainPanel, screenName);
    }
    
    
    static JPanel createBookingHistoryScreen() {

        JPanel panel = new JPanel(new BorderLayout());

        JLabel heading = new JLabel(
            "My Bookings", SwingConstants.CENTER
        );
        heading.setFont(new Font("Arial", Font.BOLD, 28));

        JTextArea history = new JTextArea();
        history.setEditable(false);
        history.setFont(new Font("Monospaced", Font.PLAIN, 15));

        JButton refreshButton = new JButton("Refresh Bookings");

        refreshButton.addActionListener(e -> {
            history.setText("");

            ArrayList<Booking> userBookings =
                bookingManager.getBookingsByUser(currentUser.userId);

            if (userBookings.isEmpty()) {
                history.setText("No bookings found.");
            } else {
                for (Booking booking : userBookings) {
                    history.append(
                        "Booking ID: " + booking.bookingId + "\n" +
                        "Movie: " + booking.show.movie.title + "\n" +
                        "Show: " + booking.show.time + "\n" +
                        "Seats: " + booking.selectedSeats + "\n" +
                        "Amount: Rs. " + booking.totalAmount +
                        "\n----------------------------\n"
                    );
                }
            }
        });

        panel.add(heading, BorderLayout.NORTH);
        panel.add(new JScrollPane(history), BorderLayout.CENTER);
        JPanel bottomPanel = new JPanel();
        bottomPanel.add(createHomeButton());
        bottomPanel.add(refreshButton);

        panel.add(bottomPanel, BorderLayout.SOUTH);
        return panel;
    }
    
    static JButton createHomeButton() {
        JButton homeButton = new JButton("← Home");

        homeButton.addActionListener(e -> showScreen("Home"));

        return homeButton;
    }

}
