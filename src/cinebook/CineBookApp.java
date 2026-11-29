package cinebook;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.List;
import java.util.logging.*;

public class CineBookApp extends JFrame {
    private static final Logger LOG=Logger.getLogger(CineBookApp.class.getName());
    private final Color INK=new Color(43,51,66), MUTED=new Color(119,128,143);
    private final Color BG=new Color(248,249,252), PANEL=Color.WHITE, LAVENDER=new Color(231,228,249);
    private final Color TEAL=new Color(204,232,226), CORAL=new Color(246,220,213), LINE=new Color(232,235,241);
    private final Database db=new Database();
    private final CardLayout cards=new CardLayout();
    private final JPanel stage=new JPanel(cards);
    private User currentUser=new User(1,"Demo Customer","customer@cinebook.local","CUSTOMER");
    private Movie selectedMovie;
    private ShowTime selectedShow;
    private final Set<String> selectedSeats=new LinkedHashSet<>();
    private JLabel statusLabel;
    private JPanel movieGrid;
    private JPanel bookingList;
    private List<Movie> cachedMovies;
    private boolean adminMode=false;
    private boolean customerReady=false;

    public CineBookApp() {
        super("CineBook | Cinema, made simple");
        setupLogging();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1050,700));
        setSize(1180,780);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout());
        add(sidebar(),BorderLayout.WEST);
        add(stage,BorderLayout.CENTER);
        stage.setBackground(BG);
        stage.add(homeScreen(),"HOME");
        stage.add(moviesScreen(),"MOVIES");
        stage.add(bookingsScreen(),"BOOKINGS");
        stage.add(adminScreen(),"ADMIN");
        show("HOME");
        if (db.isConnected()) {
            try { currentUser = db.findUserByEmail(currentUser.email); customerReady = true; }
            catch (SQLException ex) { logDatabaseError("Customer lookup",ex); SwingUtilities.invokeLater(() -> notice("Could not identify the customer account.\n" + ex.getMessage())); }
        } else {
            LOG.warning("MySQL connection unavailable at startup.");
            SwingUtilities.invokeLater(() -> notice(db.getConnectionError()));
        }
    }

    private void setupLogging() {
        try {
            Files.createDirectories(Paths.get("logs"));
            FileHandler handler=new FileHandler("logs/cinebook.log",true);
            handler.setFormatter(new SimpleFormatter());
            LOG.addHandler(handler);
            LOG.setUseParentHandlers(false);
            LOG.info("CineBook started. MySQL connected="+db.isConnected());
        } catch(IOException ex) {
            LOG.log(Level.WARNING,"Could not open logs/cinebook.log ({0})",ex.getClass().getSimpleName());
        }
    }

    private void logDatabaseError(String action,SQLException ex) {
        LOG.log(Level.WARNING,action+" failed; error="+ex.getClass().getSimpleName()+"; SQLState="+ex.getSQLState());
    }

    private JPanel sidebar() {
        JPanel p=new JPanel(); p.setPreferredSize(new Dimension(218,10)); p.setBackground(PANEL);
        p.setBorder(new MatteBorder(0,0,0,1,LINE)); p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
        JLabel brand=new JLabel("  cinebook"); brand.setFont(new Font("SansSerif",Font.BOLD,25)); brand.setForeground(INK);
        brand.setBorder(new EmptyBorder(28,22,8,10)); p.add(brand);
        JLabel sub=new JLabel("  YOUR LITTLE CINEMA"); sub.setFont(new Font("SansSerif",Font.BOLD,9)); sub.setForeground(MUTED);
        sub.setBorder(new EmptyBorder(0,24,35,10)); p.add(sub);
        nav(p,"⌂","Overview","HOME"); nav(p,"▣","Explore films","MOVIES"); nav(p,"▤","My bookings","BOOKINGS");
        p.add(Box.createVerticalGlue());
        JLabel dbTag=new JLabel(db.isConnected()?"  ●  MYSQL CONNECTED":"  ●  MYSQL UNAVAILABLE");
        dbTag.setFont(new Font("SansSerif",Font.BOLD,10)); dbTag.setForeground(db.isConnected()?new Color(49,139,116):new Color(185,137,77));
        dbTag.setBorder(new EmptyBorder(8,22,20,8)); p.add(dbTag);
        nav(p,"⚙","Admin workspace","ADMIN");
        JLabel foot=new JLabel("  CINEBOOK  •  ACADEMIC EDITION"); foot.setFont(new Font("SansSerif",Font.PLAIN,8));
        foot.setForeground(MUTED); foot.setBorder(new EmptyBorder(18,18,22,8)); p.add(foot);
        return p;
    }

    private void nav(JPanel p,String glyph,String label,String target) {
        JButton b=new JButton(glyph+"     "+label); b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setFont(new Font("SansSerif",Font.PLAIN,13)); b.setForeground(INK); b.setBackground(PANEL);
        b.setBorder(new EmptyBorder(13,22,13,8)); b.setFocusPainted(false); b.setMaximumSize(new Dimension(218,46));
        b.addActionListener(e->{ if(target.equals("ADMIN")) adminGate(); else show(target); });
        p.add(b);
    }

    private JPanel page() {
        JPanel p=new JPanel(new BorderLayout(0,22)); p.setBackground(BG);
        p.setBorder(new EmptyBorder(30,34,28,34)); return p;
    }
    private JPanel card() {
        JPanel p=new JPanel(); p.setBackground(PANEL); p.setBorder(new CompoundBorder(new LineBorder(LINE,1,true),new EmptyBorder(20,20,20,20))); return p;
    }
    private JLabel eyebrow(String s) { JLabel l=new JLabel(s.toUpperCase()); l.setFont(new Font("SansSerif",Font.BOLD,10)); l.setForeground(MUTED); return l; }
    private JLabel heading(String s) { JLabel l=new JLabel(s); l.setFont(new Font("SansSerif",Font.BOLD,27)); l.setForeground(INK); return l; }
    private JLabel body(String s) { JLabel l=new JLabel(s); l.setFont(new Font("SansSerif",Font.PLAIN,13)); l.setForeground(MUTED); return l; }
    private JButton primary(String text) {
        JButton b=new JButton(text); b.setBackground(new Color(77,83,130)); b.setForeground(Color.WHITE);
        b.setFont(new Font("SansSerif",Font.BOLD,12)); b.setFocusPainted(false); b.setBorder(new EmptyBorder(12,18,12,18)); return b;
    }
    private void show(String name) {
        if ("BOOKINGS".equals(name)) refreshBookings();
        cards.show(stage,name);
    }

    private JPanel homeScreen() {
        JPanel p=page();
        JPanel top=new JPanel(new BorderLayout()); top.setOpaque(false);
        JPanel left=new JPanel(); left.setOpaque(false); left.setLayout(new BoxLayout(left,BoxLayout.Y_AXIS));
        left.add(eyebrow("SIT BACK. THE STORY STARTS HERE."));
        JLabel h=heading("A good film makes");
        JLabel h2=heading("an ordinary day, memorable.");
        left.add(Box.createVerticalStrut(10)); left.add(h); left.add(h2);
        left.add(Box.createVerticalStrut(12)); left.add(body("Find your next favourite story, pick your seats, and enjoy."));
        left.add(Box.createVerticalStrut(20));
        JButton explore=primary("Explore films  →"); explore.addActionListener(e->show("MOVIES")); left.add(explore);
        JPanel hero=new JPanel(new BorderLayout()); hero.setBackground(LAVENDER); hero.setBorder(new EmptyBorder(24,26,24,26));
        JLabel star=new JLabel("✦"); star.setFont(new Font("Serif",Font.PLAIN,70)); star.setForeground(new Color(123,116,171)); star.setHorizontalAlignment(SwingConstants.CENTER);
        hero.add(star,BorderLayout.CENTER); hero.add(new JLabel("  YOUR NEXT ESCAPE",SwingConstants.CENTER),BorderLayout.SOUTH);
        hero.setPreferredSize(new Dimension(210,170));
        top.add(left,BorderLayout.CENTER); top.add(hero,BorderLayout.EAST); p.add(top,BorderLayout.NORTH);
        JPanel lower=new JPanel(new BorderLayout(0,14)); lower.setOpaque(false);
        JPanel section=new JPanel(new BorderLayout()); section.setOpaque(false);
        section.add(heading("Handpicked for your evening"),BorderLayout.WEST);
        JButton all=new JButton("View all films →"); all.setBorderPainted(false); all.setContentAreaFilled(false); all.setForeground(new Color(91,94,147)); all.addActionListener(e->show("MOVIES"));
        section.add(all,BorderLayout.EAST); lower.add(section,BorderLayout.NORTH);
        JPanel picks=new JPanel(new GridLayout(1,3,14,0)); picks.setOpaque(false);
        List<Movie> featured = loadMovies();
        for (int i=0; i<Math.min(3, featured.size()); i++) picks.add(movieTile(featured.get(i),true));
        if (featured.isEmpty()) picks.add(body("Movies are unavailable until MySQL connects."));
        lower.add(picks,BorderLayout.CENTER); p.add(lower,BorderLayout.CENTER);
        return p;
    }

    private JPanel movieTile(Movie m,boolean clickable) {
        JPanel tile=card(); tile.setLayout(new BorderLayout(0,10));
        JLabel poster=new JLabel(); poster.setHorizontalAlignment(SwingConstants.CENTER); poster.setPreferredSize(new Dimension(180,145));
        poster.setOpaque(true); poster.setBackground(new Color(239,237,248));
        ImageIcon posterImage=posterIcon(m,170,135);
        if(posterImage!=null) poster.setIcon(posterImage); else poster.setText("✦  CINEBOOK");
        tile.add(poster,BorderLayout.CENTER);
        JPanel info=new JPanel(); info.setOpaque(false); info.setLayout(new BoxLayout(info,BoxLayout.Y_AXIS));
        JLabel title=new JLabel(m.title); title.setFont(new Font("SansSerif",Font.BOLD,15)); title.setForeground(INK);
        JLabel meta=body(m.genre+"  •  "+m.duration+"  •  ₹"+(int)m.price);
        info.add(title); info.add(Box.createVerticalStrut(5)); info.add(meta);
        tile.add(info,BorderLayout.SOUTH);
        if(clickable) {
            MouseAdapter opener = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    openMovie(m,"overview card");
                }
            };
            JButton choose=primary("Book now  →");
            choose.setAlignmentX(Component.LEFT_ALIGNMENT);
            choose.addActionListener(e->openMovie(m,"overview button"));
            info.add(Box.createVerticalStrut(10)); info.add(choose);
            makeClickable(tile, opener);
        }
        return tile;
    }

    private void makeClickable(Component component, MouseAdapter opener) {
        if(component instanceof AbstractButton) return;
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        component.addMouseListener(opener);
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) makeClickable(child, opener);
        }
    }

    private void openMovie(Movie movie,String source) {
        selectedMovie=movie;
        LOG.info("Movie selected: id="+movie.id+" source="+source);
        show("MOVIES");
        chooseShow();
    }

    private ImageIcon posterIcon(Movie movie,int width,int height) {
        String pngPath=movie.poster.replaceFirst("(?i)\\.svg$",".png");
        java.net.URL resource=getClass().getResource("/static/"+pngPath);
        ImageIcon original=resource==null
                ? new ImageIcon("static/"+pngPath)
                : new ImageIcon(resource);
        if(original.getIconWidth()<=0) {
            LOG.warning("Poster image unavailable for movie id="+movie.id+" path="+pngPath);
            return null;
        }
        return new ImageIcon(original.getImage().getScaledInstance(width,height,Image.SCALE_SMOOTH));
    }

    private JPanel moviesScreen() {
        JPanel p=page();
        JPanel head=new JPanel(new BorderLayout()); head.setOpaque(false);
        JPanel t=new JPanel(); t.setOpaque(false); t.setLayout(new BoxLayout(t,BoxLayout.Y_AXIS));
        t.add(eyebrow("THE CINEBOOK COLLECTION")); t.add(Box.createVerticalStrut(8)); t.add(heading("Explore films"));
        t.add(Box.createVerticalStrut(5)); t.add(body("A small selection of stories worth stepping out for."));
        head.add(t,BorderLayout.WEST); p.add(head,BorderLayout.NORTH);
        movieGrid=new JPanel(new GridLayout(0,2,16,16)); movieGrid.setOpaque(false);
        refreshMovieGrid(); p.add(new JScrollPane(movieGrid),BorderLayout.CENTER); return p;
    }

    private void refreshMovieGrid() {
        if(movieGrid==null)return; movieGrid.removeAll();
        List<Movie> list=loadMovies();
        for(Movie m:list) {
            JPanel row=card(); row.setLayout(new BorderLayout(16,8));
            JLabel poster=new JLabel(); poster.setOpaque(true); poster.setBackground(LAVENDER); poster.setPreferredSize(new Dimension(128,158)); poster.setHorizontalAlignment(SwingConstants.CENTER);
            ImageIcon ic=posterIcon(m,118,148);
            if(ic!=null) poster.setIcon(ic); else poster.setText("✦");
            row.add(poster,BorderLayout.WEST);
            JPanel details=new JPanel(); details.setOpaque(false); details.setLayout(new BoxLayout(details,BoxLayout.Y_AXIS));
            JLabel name=new JLabel(m.title); name.setFont(new Font("SansSerif",Font.BOLD,17)); name.setForeground(INK);
            details.add(name); details.add(Box.createVerticalStrut(7)); details.add(body(m.genre+"  •  "+m.duration));
            details.add(Box.createVerticalStrut(8)); details.add(body("Certificate: "+m.rating));
            JLabel price=new JLabel("₹"+(int)m.price+" / seat"); price.setForeground(new Color(87,94,139)); price.setFont(new Font("SansSerif",Font.BOLD,14)); details.add(Box.createVerticalStrut(8)); details.add(price);
            JButton choose=primary("Choose show"); choose.addActionListener(e->openMovie(m,"catalogue button"));
            choose.setAlignmentX(Component.LEFT_ALIGNMENT);
            details.add(Box.createVerticalStrut(8)); details.add(choose);
            row.add(details,BorderLayout.CENTER); movieGrid.add(row);
            makeMovieCardClickable(row,m);
        }
        movieGrid.revalidate(); movieGrid.repaint();
    }

    private void makeMovieCardClickable(Component component,Movie movie) {
        if(component instanceof AbstractButton) return;
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        component.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { openMovie(movie,"catalogue card"); }
        });
        if(component instanceof Container)
            for(Component child:((Container)component).getComponents()) makeMovieCardClickable(child,movie);
    }

    private List<Movie> loadMovies() {
        if (cachedMovies != null) return cachedMovies;
        if (!db.isConnected()) { cachedMovies = Collections.emptyList(); return cachedMovies; }
        try { cachedMovies = db.movies(); }
        catch(SQLException ex) { cachedMovies = Collections.emptyList(); logDatabaseError("Movie list",ex); notice("Could not load movies: " + ex.getMessage()); }
        return cachedMovies;
    }

    private void chooseShow() {
        if(selectedMovie==null)return;
        List<ShowTime> choices;
        try { choices=db.shows(selectedMovie.id); }
        catch(SQLException ex) { logDatabaseError("Showtime list",ex); notice("Could not load showtimes: " + ex.getMessage()); return; }
        LOG.info("Loaded "+choices.size()+" showtimes for movie id="+selectedMovie.id);
        if(choices.isEmpty()) { notice("There are no upcoming showtimes for " + selectedMovie.title + "."); return; }
        JComboBox<ShowTime> combo=new JComboBox<>(choices.toArray(new ShowTime[0]));
        JPanel box=new JPanel(new BorderLayout(8,12)); box.add(new JLabel("Select a show for "+selectedMovie.title),BorderLayout.NORTH); box.add(combo,BorderLayout.CENTER);
        if(JOptionPane.showConfirmDialog(this,box,"Choose your show",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION) {
            selectedShow=(ShowTime)combo.getSelectedItem(); selectedSeats.clear(); showSeatPicker();
            LOG.info("Show selected: id="+selectedShow.id+" movieId="+selectedShow.movieId);
        }
    }

    private void showSeatPicker() {
        Set<String> taken;
        try { taken=db.bookedSeats(selectedShow.id); }
        catch(SQLException ex) { logDatabaseError("Booked-seat lookup",ex); notice("Could not check seat availability: " + ex.getMessage()); return; }
        LOG.info("Seat availability loaded for show id="+selectedShow.id+" bookedSeatCount="+taken.size());
        JPanel wrap=new JPanel(new BorderLayout(8,12)); wrap.setBorder(new EmptyBorder(12,12,12,12));
        JLabel screen=new JLabel("SCREEN",SwingConstants.CENTER); screen.setOpaque(true); screen.setBackground(LAVENDER); screen.setBorder(new EmptyBorder(9,8,9,8));
        JPanel seatHeading=new JPanel(new BorderLayout(0,7)); seatHeading.setOpaque(false);
        seatHeading.add(screen,BorderLayout.NORTH);
        seatHeading.add(body("Green = available     Coral = already booked"),BorderLayout.SOUTH);
        JPanel grid=new JPanel(new GridLayout(5,8,7,7)); Map<String,JToggleButton> buttons=new LinkedHashMap<>();
        for(int r=0;r<5;r++) for(int c=0;c<8;c++) {
            String seat=(char)('A'+r)+String.valueOf(c+1);
            JToggleButton b=new JToggleButton(seat); b.setFocusPainted(false);
            if(taken.contains(seat)) { b.setEnabled(false); b.setBackground(CORAL); }
            else b.setBackground(new Color(237,242,240));
            b.addActionListener(e->{if(b.isSelected())selectedSeats.add(seat);else selectedSeats.remove(seat);});
            buttons.put(seat,b); grid.add(b);
        }
        JLabel total=new JLabel("Selected: 0     Total: ₹0"); total.setHorizontalAlignment(SwingConstants.CENTER);
        for(JToggleButton b:buttons.values()) b.addActionListener(e->total.setText("Selected: "+selectedSeats.size()+"     Total: ₹"+(selectedSeats.size()*(int)selectedMovie.price)));
        wrap.add(seatHeading,BorderLayout.NORTH); wrap.add(grid,BorderLayout.CENTER); wrap.add(total,BorderLayout.SOUTH);
        if(JOptionPane.showConfirmDialog(this,wrap,"Select seats · "+selectedMovie.title,JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION) {
            if(selectedSeats.isEmpty()){notice("Please select at least one seat.");return;}
            confirmBooking();
        }
    }

    private void confirmBooking() {
        if (!customerReady) { notice("The customer account could not be verified in MySQL. Booking is unavailable."); return; }
        int count=selectedSeats.size(); double amount=count*selectedMovie.price;
        String seats=String.join(", ",selectedSeats);
        if(db.isConnected()) {
            try {
                LOG.info("Booking requested: showId="+selectedShow.id+" seatCount="+count);
                int id=db.createBooking(currentUser.id,selectedShow,new ArrayList<>(selectedSeats),amount);
                LOG.info("Booking saved: bookingId="+id+" showId="+selectedShow.id+" seatCount="+count);
                notice("Booking confirmed!\nBooking ID: "+id+"\n"+selectedMovie.title+"\nSeats: "+seats+"\nTotal: ₹"+(int)amount);
            } catch(SQLException ex) { logDatabaseError("Booking save",ex); notice("Booking could not be saved.\n"+ex.getMessage()); return; }
        } else { notice(db.getConnectionError()); return; }
        selectedSeats.clear();
    }

    private JPanel bookingsScreen() {
        JPanel p=page();
        JPanel top=new JPanel(new BorderLayout()); top.setOpaque(false);
        JPanel labels=new JPanel(); labels.setOpaque(false); labels.setLayout(new BoxLayout(labels,BoxLayout.Y_AXIS));
        labels.add(eyebrow("YOUR TICKETS")); labels.add(Box.createVerticalStrut(8)); labels.add(heading("My bookings"));
        labels.add(Box.createVerticalStrut(5)); labels.add(body("Your upcoming plans and past cinema visits."));
        JButton refresh=primary("Refresh"); refresh.addActionListener(e->refreshBookings());
        top.add(labels,BorderLayout.WEST); top.add(refresh,BorderLayout.EAST); p.add(top,BorderLayout.NORTH);
        bookingList=new JPanel(); bookingList.setOpaque(false);
        bookingList.setLayout(new BoxLayout(bookingList,BoxLayout.Y_AXIS));
        JScrollPane scroll=new JScrollPane(bookingList);
        scroll.setBorder(null); scroll.getViewport().setBackground(BG); scroll.setOpaque(false);
        p.add(scroll,BorderLayout.CENTER);
        return p;
    }

    private void refreshBookings() {
        if(bookingList==null)return;
        bookingList.removeAll();
        if (!customerReady) { addBookingMessage("The customer account could not be verified in MySQL."); return; }
        List<Booking> rows=new ArrayList<>();
        try { rows=db.bookings(false,currentUser.id); }
        catch(SQLException ex) { logDatabaseError("Booking history",ex); addBookingMessage("Could not load bookings: " + ex.getMessage()); return; }
        LOG.info("Booking history loaded: customerId="+currentUser.id+" bookingCount="+rows.size());
        if(rows.isEmpty()) addBookingMessage("No bookings yet. Your confirmed tickets will appear here.");
        else for(Booking booking:rows) bookingList.add(bookingCard(booking));
        bookingList.revalidate(); bookingList.repaint();
    }

    private void addBookingMessage(String message) {
        JPanel messageCard=card(); messageCard.setLayout(new BorderLayout());
        messageCard.add(body(message),BorderLayout.CENTER);
        messageCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        bookingList.add(messageCard); bookingList.revalidate(); bookingList.repaint();
    }

    private JPanel bookingCard(Booking booking) {
        JPanel panel=card(); panel.setLayout(new BorderLayout(12,14));
        JPanel top=new JPanel(new BorderLayout(12,4)); top.setOpaque(false);
        JPanel identity=new JPanel(); identity.setOpaque(false); identity.setLayout(new BoxLayout(identity,BoxLayout.Y_AXIS));
        JLabel title=new JLabel(booking.movieTitle); title.setFont(new Font("SansSerif",Font.BOLD,18)); title.setForeground(INK);
        JLabel code=body("Booking #"+booking.id+"  ·  "+booking.bookingCode);
        identity.add(title); identity.add(Box.createVerticalStrut(4)); identity.add(code);
        JLabel status=new JLabel(booking.status); status.setOpaque(true);
        status.setBackground("CANCELLED".equals(booking.status)?CORAL:TEAL);
        status.setForeground(INK); status.setBorder(new EmptyBorder(6,10,6,10));
        top.add(identity,BorderLayout.CENTER); top.add(status,BorderLayout.EAST);

        JPanel details=new JPanel(new GridLayout(0,2,18,10)); details.setOpaque(false);
        details.add(bookingDetail("SHOW",""+booking.showDate+"  ·  "+booking.showTime));
        details.add(bookingDetail("SEATS",booking.seatLabels==null?"—":booking.seatLabels));
        details.add(bookingDetail("TICKETS",String.valueOf(booking.seats)));
        details.add(bookingDetail("TOTAL","₹"+String.format(Locale.US,"%.2f",booking.total)));
        panel.add(top,BorderLayout.NORTH); panel.add(details,BorderLayout.CENTER);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE,180));
        return panel;
    }

    private JPanel bookingDetail(String label,String value) {
        JPanel item=new JPanel(); item.setOpaque(false); item.setLayout(new BoxLayout(item,BoxLayout.Y_AXIS));
        JLabel caption=eyebrow(label); JLabel text=body(value); text.setForeground(INK);
        item.add(caption); item.add(Box.createVerticalStrut(4)); item.add(text);
        return item;
    }

    private JPanel adminScreen() {
        JPanel p=page();
        JPanel top=new JPanel(); top.setOpaque(false); top.setLayout(new BoxLayout(top,BoxLayout.Y_AXIS));
        top.add(eyebrow("CINЕBOOK CONTROL ROOM")); top.add(Box.createVerticalStrut(8)); top.add(heading("Admin workspace"));
        top.add(Box.createVerticalStrut(5)); top.add(body("A simple place to look after films and reservations."));
        p.add(top,BorderLayout.NORTH);
        JPanel actions=new JPanel(new GridLayout(0,2,16,16)); actions.setOpaque(false);
        JPanel films=card(); films.setLayout(new BoxLayout(films,BoxLayout.Y_AXIS)); films.add(heading("Film catalogue"));
        films.add(Box.createVerticalStrut(8)); films.add(body("Add, edit or remove titles from the movie catalogue."));
        JButton manageFilms=primary("Manage films"); manageFilms.addActionListener(e->manageMovies()); films.add(Box.createVerticalStrut(18)); films.add(manageFilms);
        JPanel orders=card(); orders.setLayout(new BoxLayout(orders,BoxLayout.Y_AXIS)); orders.add(heading("Reservations"));
        orders.add(Box.createVerticalStrut(8)); orders.add(body("Review every customer's reservation and cancel when required."));
        JButton manageOrders=primary("Manage bookings"); manageOrders.addActionListener(e->manageBookings()); orders.add(Box.createVerticalStrut(18)); orders.add(manageOrders);
        JPanel schedule=card(); schedule.setLayout(new BoxLayout(schedule,BoxLayout.Y_AXIS)); schedule.add(heading("Show schedule"));
        schedule.add(Box.createVerticalStrut(8)); schedule.add(body("Add future dates and showtimes to films."));
        JButton addShow=primary("Add a showtime"); addShow.addActionListener(e->manageShowtimes()); schedule.add(Box.createVerticalStrut(18)); schedule.add(addShow);
        actions.add(films); actions.add(orders); actions.add(schedule); p.add(actions,BorderLayout.CENTER);
        JLabel note=body("Admin changes require MySQL. Booking data is stored in your CineBook database."); p.add(note,BorderLayout.SOUTH);
        return p;
    }

    private void adminGate() {
        JPanel form=new JPanel(new GridLayout(2,2,8,8)); JPasswordField pw=new JPasswordField();
        form.add(new JLabel("Admin email")); JTextField email=new JTextField(); form.add(email);
        form.add(new JLabel("Password")); form.add(pw);
        if(JOptionPane.showConfirmDialog(this,form,"Admin sign in",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION) {
            Properties credentials=new Properties();
            try(FileInputStream in=new FileInputStream("admin.properties")) { credentials.load(in); }
            catch(IOException ex) { notice("Local admin settings were not found. Copy admin.properties.example to admin.properties first."); return; }
            String expectedEmail=credentials.getProperty("admin.email","").trim();
            String expectedPassword=credentials.getProperty("admin.password","");
            if(!expectedEmail.isEmpty() && !expectedPassword.isEmpty()
                    && email.getText().trim().equals(expectedEmail) && new String(pw.getPassword()).equals(expectedPassword)) {
                adminMode=true; show("ADMIN");
            } else notice("Admin sign-in was not accepted. Check admin.properties.");
        }
    }

    private void manageMovies() {
        if(!db.isConnected()){notice("Movie administration requires MySQL.\n" + db.getConnectionError());return;}
        List<Movie> rows=loadMovies();
        String[] options=rows.stream().map(m->m.id+" · "+m.title).toArray(String[]::new);
        Object selected=JOptionPane.showInputDialog(this,"Choose a film to edit, or Cancel to add a new one.",
            "Manage films",JOptionPane.PLAIN_MESSAGE,null,options,options.length>0?options[0]:null);
        Movie old=null;
        if(selected!=null) { int idx=Arrays.asList(options).indexOf(selected); if(idx>=0)old=rows.get(idx); }
        JTextField title=new JTextField(old==null?"":old.title), genre=new JTextField(old==null?"DRAMA":old.genre);
        JTextField duration=new JTextField(old==null?"1h 45m":old.duration), rating=new JTextField(old==null?"UA":old.rating);
        JTextField price=new JTextField(old==null?"200":String.valueOf(old.price)), poster=new JTextField(old==null?"posters/interstellar.svg":old.poster);
        JTextArea desc=new JTextArea(old==null?"A new story to discover.":old.description,3,20);
        JPanel f=new JPanel(new GridLayout(0,2,6,6));
        f.add(new JLabel("Title"));f.add(title);f.add(new JLabel("Genre"));f.add(genre);f.add(new JLabel("Duration"));f.add(duration);
        f.add(new JLabel("Certificate"));f.add(rating);f.add(new JLabel("Price"));f.add(price);f.add(new JLabel("Poster path"));f.add(poster);f.add(new JLabel("Description"));f.add(new JScrollPane(desc));
        if(JOptionPane.showConfirmDialog(this,f,old==null?"Add film":"Edit film",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION) {
            try {
                Movie m=new Movie(old==null?0:old.id,title.getText(),genre.getText(),duration.getText(),rating.getText(),
                    desc.getText(),poster.getText(),Double.parseDouble(price.getText()),true);
                db.saveMovie(m); cachedMovies=null; refreshMovieGrid(); notice("Film saved.");
            } catch(Exception ex){notice("Could not save film: "+ex.getMessage());}
        }
    }

    private void manageShowtimes() {
        if(!db.isConnected()) { notice("Adding showtimes requires MySQL.\n"+db.getConnectionError()); return; }
        List<Movie> movies=loadMovies();
        if(movies.isEmpty()) { notice("Add or activate a movie before scheduling a show."); return; }

        JComboBox<Movie> movieChoice=new JComboBox<>(movies.toArray(new Movie[0]));
        movieChoice.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus) {
                super.getListCellRendererComponent(list,value,index,selected,focus);
                if(value instanceof Movie) setText(((Movie)value).title);
                return this;
            }
        });
        Calendar calendar=Calendar.getInstance(); calendar.add(Calendar.DAY_OF_MONTH,1);
        Date tomorrow=calendar.getTime();
        JSpinner dateChoice=new JSpinner(new SpinnerDateModel(tomorrow,tomorrow,null,Calendar.DAY_OF_MONTH));
        dateChoice.setEditor(new JSpinner.DateEditor(dateChoice,"yyyy-MM-dd"));
        JTextField time=new JTextField("07:00 PM"), screen=new JTextField("Screen 1");
        JPanel form=new JPanel(new GridLayout(0,2,8,8));
        form.add(new JLabel("Movie")); form.add(movieChoice);
        form.add(new JLabel("Show date")); form.add(dateChoice);
        form.add(new JLabel("Show time (e.g. 07:00 PM)")); form.add(time);
        form.add(new JLabel("Screen")); form.add(screen);
        if(JOptionPane.showConfirmDialog(this,form,"Add future showtime",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION) {
            Movie movie=(Movie)movieChoice.getSelectedItem();
            LocalDate date=((Date)dateChoice.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            try {
                db.addShow(movie.id,date,time.getText(),screen.getText());
                LOG.info("Showtime added: movieId="+movie.id+" date="+date+" screen="+screen.getText().trim());
                notice("Showtime added for "+movie.title+" on "+date+".");
            } catch(SQLException ex) { logDatabaseError("Add showtime",ex); notice("Could not add showtime: "+ex.getMessage()); }
        }
    }

    private void manageBookings() {
        if(!db.isConnected()){notice("Manage Bookings requires MySQL. Connect the database to view all customer reservations.");return;}
        try {
            List<Booking> rows=db.bookings(true,0);
            if(rows.isEmpty()){notice("There are no bookings yet.");return;}
            String[] opts=rows.stream().map(b->b.bookingCode+" · "+b.customerName+" · "+b.movieTitle+" · "+b.status).toArray(String[]::new);
            Object choice=JOptionPane.showInputDialog(this,"Select a reservation to cancel it.",
                "Manage bookings",JOptionPane.PLAIN_MESSAGE,null,opts,opts[0]);
            if(choice!=null) {
                int i=Arrays.asList(opts).indexOf(choice); Booking b=rows.get(i);
                if(JOptionPane.showConfirmDialog(this,"Cancel "+b.bookingCode+"?","Confirm cancellation",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION) {
                    db.cancelBooking(b.id); notice("Booking cancelled.");
                }
            }
        } catch(SQLException ex){notice("Could not load bookings: "+ex.getMessage());}
    }

    private void notice(String message) { JOptionPane.showMessageDialog(this,message,"CineBook",JOptionPane.INFORMATION_MESSAGE); }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(()->new CineBookApp().setVisible(true));
    }
}
