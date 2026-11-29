package cinebook;

import java.sql.*;
import java.util.*;

/**
 * JDBC repository. Configure connection values in db.properties (or environment variables).
 */
public class Database {
    private Connection connection;
    private String connectionError;

    public Database() {
        try {
            Properties p = new Properties();
            java.io.File f = new java.io.File("db.properties");
            if (f.exists()) try (java.io.FileInputStream in = new java.io.FileInputStream(f)) { p.load(in); }
            String url = System.getenv().getOrDefault("CINEBOOK_DB_URL",
                    p.getProperty("db.url", "jdbc:mysql://127.0.0.1:3306/cinebook?useSSL=false&serverTimezone=Asia/Kolkata"));
            String user = System.getenv().getOrDefault("CINEBOOK_DB_USER", p.getProperty("db.user", "cinebook_user"));
            String pass = System.getenv().getOrDefault("CINEBOOK_DB_PASSWORD", p.getProperty("db.password", ""));
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(url, user, pass);
        } catch (Exception ex) {
            // Do not include connection URLs or credentials in diagnostics.
            connectionError = "Could not connect to MySQL. Check that the server is running, "
                    + "the CineBook database exists, and db.properties has valid settings. ("
                    + ex.getClass().getSimpleName() + ")";
        }
    }

    public boolean isConnected() { return connection != null; }
    public String getConnectionError() { return connectionError; }

    public User findUserByEmail(String email) throws SQLException {
        requireConnection();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT user_id,full_name,email,role FROM users WHERE email=?")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Customer account was not found. Check the users table.");
                return new User(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4));
            }
        }
    }

    public List<Movie> movies() throws SQLException {
        List<Movie> list = new ArrayList<>();
        requireConnection();
        String sql = "SELECT movie_id,title,genre,duration,rating,description,poster,price,is_active FROM movies WHERE is_active=1 ORDER BY title";
        try (Statement st=connection.createStatement(); ResultSet rs=st.executeQuery(sql)) {
            while(rs.next()) list.add(new Movie(rs.getInt(1),rs.getString(2),rs.getString(3),
                rs.getString(4),rs.getString(5),rs.getString(6),rs.getString(7),
                rs.getDouble(8),rs.getBoolean(9)));
        }
        return list;
    }

    public List<ShowTime> shows(int movieId) throws SQLException {
        List<ShowTime> list = new ArrayList<>();
        requireConnection();
        String sql="SELECT show_id,movie_id,show_date,show_time,screen_name FROM shows WHERE movie_id=? AND show_date>=CURDATE() ORDER BY show_date,show_time";
        try(PreparedStatement ps=connection.prepareStatement(sql)) {
            ps.setInt(1,movieId);
            try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) list.add(new ShowTime(rs.getInt(1),rs.getInt(2),rs.getString(3),rs.getString(4),rs.getString(5)));
            }
        }
        return list;
    }

    public List<ShowTime> shows(int movieId, java.time.LocalDate date) throws SQLException {
        List<ShowTime> list=new ArrayList<>();
        requireConnection();
        String sql="SELECT show_id,movie_id,show_date,show_time,screen_name FROM shows WHERE movie_id=? AND show_date=? ORDER BY show_time";
        try(PreparedStatement ps=connection.prepareStatement(sql)) {
            ps.setInt(1,movieId); ps.setDate(2,java.sql.Date.valueOf(date));
            try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) list.add(new ShowTime(rs.getInt(1),rs.getInt(2),rs.getString(3),rs.getString(4),rs.getString(5)));
            }
        }
        return list;
    }

    public void addShow(int movieId, java.time.LocalDate date, String time, String screen) throws SQLException {
        requireConnection();
        if (date == null || !date.isAfter(java.time.LocalDate.now()))
            throw new SQLException("Choose a date after today.");
        if (time == null || time.trim().isEmpty() || screen == null || screen.trim().isEmpty())
            throw new SQLException("Enter a show time and screen.");
        if (!time.trim().matches("(?i)(0?[1-9]|1[0-2]):[0-5][0-9] ?(AM|PM)"))
            throw new SQLException("Enter the show time like 07:00 PM.");
        String checkSql="SELECT COUNT(*) FROM shows WHERE show_date=? AND show_time=? AND screen_name=?";
        try(PreparedStatement check=connection.prepareStatement(checkSql)) {
            check.setDate(1,java.sql.Date.valueOf(date));
            check.setString(2,time.trim()); check.setString(3,screen.trim());
            try(ResultSet rs=check.executeQuery()) {
                if(rs.next() && rs.getInt(1)>0) throw new SQLException("That show is already scheduled.");
            }
        }
        try(PreparedStatement ps=connection.prepareStatement(
                "INSERT INTO shows(movie_id,show_date,show_time,screen_name) VALUES(?,?,?,?)")) {
            ps.setInt(1,movieId); ps.setDate(2,java.sql.Date.valueOf(date));
            ps.setString(3,time.trim()); ps.setString(4,screen.trim()); ps.executeUpdate();
        }
    }

    public Set<String> bookedSeats(int showId) throws SQLException {
        Set<String> set=new HashSet<>();
        requireConnection();
        String sql="SELECT bd.seat_label FROM booking_details bd JOIN bookings b ON b.booking_id=bd.booking_id WHERE b.show_id=? AND b.status='CONFIRMED'";
        try(PreparedStatement ps=connection.prepareStatement(sql)) {
            ps.setInt(1,showId);
            try(ResultSet rs=ps.executeQuery()) { while(rs.next()) set.add(rs.getString(1)); }
        }
        return set;
    }

    public int createBooking(int userId, ShowTime show, List<String> seats, double total) throws SQLException {
        if(!isConnected()) throw new SQLException("Database is not connected.");
        if(seats == null || seats.isEmpty()) throw new SQLException("Select at least one seat.");
        connection.setAutoCommit(false);
        try {
            // Serializes booking attempts for this show, including attempts for
            // the same seat made at nearly the same time.
            try (PreparedStatement lock = connection.prepareStatement(
                    "SELECT show_id,movie_id FROM shows WHERE show_id=? FOR UPDATE")) {
                lock.setInt(1, show.id);
                try (ResultSet rs = lock.executeQuery()) {
                    if (!rs.next()) throw new SQLException("The selected show no longer exists.");
                    if (rs.getInt(2) != show.movieId)
                        throw new SQLException("The selected show does not belong to this movie.");
                }
            }
            if (show.movieId <= 0) throw new SQLException("The selected show is invalid.");
            try (PreparedStatement check = connection.prepareStatement(
                    "SELECT COUNT(*) FROM bookings b JOIN booking_details d ON d.booking_id=b.booking_id "
                    + "WHERE b.show_id=? AND b.status='CONFIRMED' AND d.seat_label=?")) {
                for (String seat : seats) {
                    check.setInt(1, show.id); check.setString(2, seat);
                    try (ResultSet rs = check.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0)
                            throw new SQLException("Seat " + seat + " has just been booked. Please choose another seat.");
                    }
                }
            }
            String code="CB"+System.currentTimeMillis();
            int bookingId;
            try(PreparedStatement ps=connection.prepareStatement(
                "INSERT INTO bookings(user_id,show_id,booking_code,total_amount,status) VALUES(?,?,?,?,'CONFIRMED')",
                Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1,userId); ps.setInt(2,show.id); ps.setString(3,code); ps.setDouble(4,total);
                ps.executeUpdate();
                try(ResultSet keys=ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("MySQL did not return a booking ID.");
                    bookingId=keys.getInt(1);
                }
            }
            try(PreparedStatement ps=connection.prepareStatement(
                "INSERT INTO booking_details(booking_id,seat_label,price) VALUES(?,?,?)")) {
                for(String seat:seats) { ps.setInt(1,bookingId); ps.setString(2,seat); ps.setDouble(3,total/seats.size()); ps.addBatch(); }
                ps.executeBatch();
            }
            connection.commit(); return bookingId;
        } catch(SQLException ex) {
            try { connection.rollback(); } catch(SQLException rollbackError) { ex.addSuppressed(rollbackError); }
            throw ex;
        } finally {
            try { connection.setAutoCommit(true); } catch(SQLException ignored) { }
        }
    }

    public List<Booking> bookings(boolean admin, int userId) throws SQLException {
        List<Booking> list=new ArrayList<>();
        requireConnection();
        String sql="SELECT b.booking_id,b.user_id,b.show_id,b.booking_code,u.full_name,m.title,s.show_date,s.show_time,"+
            "bd.seat_labels,bd.seat_count,b.total_amount,b.status "+
            "FROM bookings b JOIN users u ON u.user_id=b.user_id JOIN shows s ON s.show_id=b.show_id "+
            "JOIN movies m ON m.movie_id=s.movie_id LEFT JOIN ("+
            "SELECT booking_id,GROUP_CONCAT(seat_label ORDER BY seat_label SEPARATOR ', ') seat_labels,"+
            "COUNT(*) seat_count FROM booking_details GROUP BY booking_id) bd ON bd.booking_id=b.booking_id "+
            (admin?"":"WHERE b.user_id=? ")+"ORDER BY b.created_at DESC";
        try(PreparedStatement ps=connection.prepareStatement(sql)) {
            if(!admin) ps.setInt(1,userId);
            try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) list.add(new Booking(rs.getInt(1),rs.getInt(2),rs.getInt(3),rs.getString(4),
                    rs.getString(5),rs.getString(6),rs.getString(7),rs.getString(8),rs.getString(9),
                    rs.getInt(10),rs.getDouble(11),rs.getString(12)));
            }
        }
        return list;
    }

    public void cancelBooking(int bookingId) throws SQLException {
        requireConnection();
        try(PreparedStatement ps=connection.prepareStatement("UPDATE bookings SET status='CANCELLED' WHERE booking_id=?")) {
            ps.setInt(1,bookingId); ps.executeUpdate();
        }
    }

    public void saveMovie(Movie m) throws SQLException {
        requireConnection();
        String sql=m.id==0
            ?"INSERT INTO movies(title,genre,duration,rating,description,poster,price,is_active) VALUES(?,?,?,?,?,?,?,?)"
            :"UPDATE movies SET title=?,genre=?,duration=?,rating=?,description=?,poster=?,price=?,is_active=? WHERE movie_id=?";
        try(PreparedStatement ps=connection.prepareStatement(sql)) {
            ps.setString(1,m.title); ps.setString(2,m.genre); ps.setString(3,m.duration); ps.setString(4,m.rating);
            ps.setString(5,m.description); ps.setString(6,m.poster); ps.setDouble(7,m.price); ps.setBoolean(8,m.active);
            if(m.id!=0) ps.setInt(9,m.id);
            ps.executeUpdate();
        }
    }

    public void close() { try { if(connection!=null) connection.close(); } catch(SQLException ignored) {} }

    private void requireConnection() throws SQLException {
        if (!isConnected()) throw new SQLException(connectionError == null
                ? "MySQL is not connected." : connectionError);
    }
}
