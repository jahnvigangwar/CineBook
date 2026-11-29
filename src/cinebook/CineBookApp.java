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
    private final Color BG=new Color(248,245,252), PANEL=Color.WHITE, LAVENDER=new Color(231,228,249);
    private final Color TEAL=new Color(204,232,226), CORAL=new Color(246,220,213), LINE=new Color(232,235,241);
    private final Database db=new Database();
    private final CardLayout cards=new CardLayout();
    private final JPanel stage=new JPanel(cards);
    private final Map<String,JButton> navigationButtons=new LinkedHashMap<>();
    private User currentUser=new User(1,"Demo Customer","customer@cinebook.local","CUSTOMER");
    private Movie selectedMovie;
    private ShowTime selectedShow;
    private final Set<String> selectedSeats=new LinkedHashSet<>();
    private JLabel statusLabel;
    private JPanel movieGrid;
    private JScrollPane featuredScroll;
    private JPanel bookingCards;
    private JLabel bookingsMessage;
    private JLabel bookingCountValue, upcomingValue, spentValue;
    private List<Movie> cachedMovies;
    private boolean adminMode=false;
    private boolean customerReady=false;

    public CineBookApp() {
        super("CineBook | Cinema, made simple");
        setupLogging();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1050,760));
        setSize(1180,800);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout());
        add(appHeader(),BorderLayout.NORTH);
        add(sidebar(),BorderLayout.WEST);
        add(stage,BorderLayout.CENTER);
        add(appFooter(),BorderLayout.SOUTH);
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
        p.add(sidebarSection("DISCOVER"));
        nav(p,"⌂","Overview","HOME"); nav(p,"▣","Explore films","MOVIES"); nav(p,"▤","My bookings","BOOKINGS");
        p.add(Box.createVerticalGlue());
        p.add(sidebarSection("TOOLS"));
        nav(p,"⚙","Admin workspace","ADMIN");
        p.add(Box.createVerticalStrut(18));
        return p;
    }

    private JLabel sidebarSection(String text) {
        JLabel label=new JLabel(text);
        label.setFont(new Font("SansSerif",Font.BOLD,10)); label.setForeground(MUTED);
        label.setBorder(new EmptyBorder(22,22,10,8)); label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JPanel appHeader() {
        JPanel bar=new JPanel(new BorderLayout(14,0)); bar.setBackground(Color.WHITE);
        bar.setBorder(new CompoundBorder(new MatteBorder(0,0,1,0,LINE),new EmptyBorder(10,22,10,24)));
        JPanel brand=new JPanel(new FlowLayout(FlowLayout.LEFT,10,0)); brand.setOpaque(false);
        JLabel mark=new JLabel("✦",SwingConstants.CENTER); mark.setFont(new Font("Serif",Font.BOLD,24));
        mark.setForeground(new Color(77,83,130)); mark.setOpaque(true); mark.setBackground(LAVENDER);
        mark.setBorder(new EmptyBorder(5,10,5,10)); brand.add(mark);
        JPanel brandText=new JPanel(); brandText.setOpaque(false); brandText.setLayout(new BoxLayout(brandText,BoxLayout.Y_AXIS));
        JLabel name=new JLabel("CINEBOOK"); name.setFont(new Font("SansSerif",Font.BOLD,17)); name.setForeground(INK);
        JLabel sub=new JLabel("YOUR LITTLE CINEMA"); sub.setFont(new Font("SansSerif",Font.BOLD,9)); sub.setForeground(MUTED);
        brandText.add(name); brandText.add(Box.createVerticalStrut(1)); brandText.add(sub); brand.add(brandText);
        bar.add(brand,BorderLayout.WEST);
        JPanel right=new JPanel(new FlowLayout(FlowLayout.RIGHT,10,3)); right.setOpaque(false);
        JLabel journey=new JLabel("PICK A FILM  ·  CHOOSE YOUR SEATS  ·  ENJOY");
        journey.setFont(new Font("SansSerif",Font.BOLD,9)); journey.setForeground(new Color(91,94,147));
        journey.setBorder(new CompoundBorder(new LineBorder(new Color(225,221,243),1,true),new EmptyBorder(7,10,7,10)));
        journey.setOpaque(true); journey.setBackground(new Color(246,244,252)); right.add(journey);
        statusLabel=new JLabel(db.isConnected()?"●  MYSQL CONNECTED":"●  MYSQL UNAVAILABLE");
        statusLabel.setFont(new Font("SansSerif",Font.BOLD,10));
        statusLabel.setForeground(db.isConnected()?new Color(49,139,116):new Color(172,119,61));
        statusLabel.setBorder(new EmptyBorder(0,4,0,2)); right.add(statusLabel);
        bar.add(right,BorderLayout.EAST); return bar;
    }

    private JPanel appFooter() {
        JPanel bar=new JPanel(new BorderLayout()); bar.setBackground(new Color(250,243,239));
        bar.setBorder(new CompoundBorder(new MatteBorder(1,0,0,0,new Color(240,226,220)),new EmptyBorder(8,22,8,24)));
        JLabel left=new JLabel("✦  STORIES ARE BETTER ON THE BIG SCREEN");
        left.setFont(new Font("SansSerif",Font.BOLD,9)); left.setForeground(new Color(126,94,101)); bar.add(left,BorderLayout.WEST);
        JLabel right=new JLabel("GRADE 12 COMPUTER SCIENCE PROJECT  ·  MADE WITH MOVIE MAGIC");
        right.setFont(new Font("SansSerif",Font.BOLD,9)); right.setForeground(new Color(126,94,101)); bar.add(right,BorderLayout.EAST);
        return bar;
    }

    private void nav(JPanel p,String glyph,String label,String target) {
        JButton b=new JButton(glyph+"     "+label); b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setFont(new Font("SansSerif",Font.PLAIN,13)); b.setForeground(INK); b.setBackground(PANEL);
        b.setOpaque(true); b.setContentAreaFilled(true); b.setBorderPainted(false);
        b.setBorder(new EmptyBorder(13,22,13,8)); b.setFocusPainted(false); b.setMaximumSize(new Dimension(218,46));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); navigationButtons.put(target,b);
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
        b.setFont(new Font("SansSerif",Font.BOLD,12)); b.setFocusPainted(false);
        b.setOpaque(true); b.setContentAreaFilled(true); b.setBorderPainted(false);
        b.setBorder(new EmptyBorder(10,16,10,16)); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); return b;
    }

    private JButton secondary(String text) {
        JButton b=new JButton(text); b.setBackground(Color.WHITE); b.setForeground(INK);
        b.setFont(new Font("SansSerif",Font.BOLD,12)); b.setFocusPainted(false);
        b.setOpaque(true); b.setContentAreaFilled(true);
        b.setBorder(new CompoundBorder(new LineBorder(LINE,1,true),new EmptyBorder(9,14,9,14)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); return b;
    }
    private void show(String name) {
        if ("BOOKINGS".equals(name)) refreshBookings();
        cards.show(stage,name);
        for(Map.Entry<String,JButton> entry:navigationButtons.entrySet()) {
            boolean active=entry.getKey().equals(name); JButton button=entry.getValue();
            button.setBackground(active?LAVENDER:PANEL); button.setForeground(active?new Color(77,83,130):INK);
            button.setFont(new Font("SansSerif",active?Font.BOLD:Font.PLAIN,13));
        }
    }

    private JPanel homeScreen() {
        JPanel p=page();
        JPanel top=new JPanel(new BorderLayout()); top.setOpaque(false);
        JPanel left=new JPanel(); left.setOpaque(false); left.setLayout(new BoxLayout(left,BoxLayout.Y_AXIS));
        left.add(eyebrow("SIT BACK. THE STORY STARTS HERE."));
        JLabel h=new JLabel("Your next great story starts here.");
        h.setFont(new Font("SansSerif",Font.BOLD,24)); h.setForeground(INK);
        left.add(Box.createVerticalStrut(8)); left.add(h);
        left.add(Box.createVerticalStrut(8)); left.add(body("Pick a film, gather your people, and make a night of it."));
        left.add(Box.createVerticalStrut(14));
        JButton explore=primary("Explore films  →"); explore.addActionListener(e->show("MOVIES")); left.add(explore);
        JPanel hero=new JPanel(new BorderLayout(4,4)); hero.setBackground(LAVENDER); hero.setBorder(new EmptyBorder(14,18,12,18));
        JLabel star=new JLabel("✦"); star.setFont(new Font("Serif",Font.PLAIN,47)); star.setForeground(new Color(123,116,171)); star.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel ticket=new JLabel("TONIGHT'S LITTLE ESCAPE",SwingConstants.CENTER); ticket.setFont(new Font("SansSerif",Font.BOLD,9)); ticket.setForeground(new Color(91,94,147));
        hero.add(star,BorderLayout.CENTER); hero.add(ticket,BorderLayout.SOUTH);
        hero.setPreferredSize(new Dimension(175,132));
        top.add(left,BorderLayout.CENTER); top.add(hero,BorderLayout.EAST); p.add(top,BorderLayout.NORTH);
        JPanel lower=new JPanel(new BorderLayout(0,12)); lower.setOpaque(false);
        JPanel section=new JPanel(new BorderLayout()); section.setOpaque(false);
        section.add(heading("Handpicked for your evening"),BorderLayout.WEST);
        JPanel sectionActions=new JPanel(new FlowLayout(FlowLayout.RIGHT,4,0)); sectionActions.setOpaque(false);
        JButton previous=carouselButton("‹");
        JButton next=carouselButton("›");
        JButton all=primary("All films  →"); all.addActionListener(e->show("MOVIES"));
        sectionActions.add(previous); sectionActions.add(next); sectionActions.add(all);
        section.add(sectionActions,BorderLayout.EAST); lower.add(section,BorderLayout.NORTH);
        JPanel picks=new JPanel(); picks.setOpaque(false); picks.setLayout(new BoxLayout(picks,BoxLayout.X_AXIS));
        List<Movie> featured = loadMovies();
        for (Movie movie : featured) {
            JPanel tile=movieTile(movie,true);
            tile.setPreferredSize(new Dimension(192,350));
            tile.setMinimumSize(new Dimension(192,350));
            tile.setMaximumSize(new Dimension(192,350));
            picks.add(tile); picks.add(Box.createHorizontalStrut(14));
        }
        if (featured.isEmpty()) picks.add(body("Movies are unavailable until MySQL connects."));
        featuredScroll=new JScrollPane(picks,ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        featuredScroll.setBorder(BorderFactory.createEmptyBorder());
        featuredScroll.setOpaque(false); featuredScroll.getViewport().setOpaque(false);
        featuredScroll.getHorizontalScrollBar().setUnitIncrement(25);
        previous.addActionListener(e->scrollFeatured(-1)); next.addActionListener(e->scrollFeatured(1));
        lower.add(featuredScroll,BorderLayout.CENTER); p.add(lower,BorderLayout.CENTER);
        return p;
    }

    private JButton carouselButton(String label) {
        JButton b=new JButton(label); b.setFont(new Font("SansSerif",Font.BOLD,21));
        b.setForeground(new Color(77,83,130)); b.setBackground(Color.WHITE);
        b.setOpaque(true); b.setContentAreaFilled(true); b.setBorder(new LineBorder(LINE,1,true)); b.setFocusPainted(false);
        b.setPreferredSize(new Dimension(34,32)); return b;
    }

    private void scrollFeatured(int direction) {
        if(featuredScroll==null)return;
        JScrollBar bar=featuredScroll.getHorizontalScrollBar();
        bar.setValue(bar.getValue()+direction*Math.max(220,featuredScroll.getViewport().getWidth()-80));
    }

    private JPanel movieTile(Movie m,boolean clickable) {
        JPanel tile=card(); tile.setLayout(new BorderLayout(0,6));
        tile.setBorder(new CompoundBorder(new LineBorder(LINE,1,true),new EmptyBorder(6,6,6,6)));
        JLabel poster=new JLabel(); poster.setHorizontalAlignment(SwingConstants.CENTER); poster.setPreferredSize(new Dimension(176,230));
        poster.setOpaque(true); poster.setBackground(new Color(239,237,248));
        ImageIcon posterImage=posterIcon(m,176,230);
        if(posterImage!=null) poster.setIcon(posterImage);
        tile.add(poster,BorderLayout.CENTER);
        JPanel info=new JPanel(); info.setOpaque(false); info.setLayout(new BoxLayout(info,BoxLayout.Y_AXIS));
        JLabel title=new JLabel("<html><body style='width:168px'>"+escapeHtml(m.title)+"</body></html>"); title.setFont(new Font("SansSerif",Font.BOLD,14)); title.setForeground(INK);
        JLabel meta=body(m.genre+"  •  "+m.duration);
        info.add(title); info.add(Box.createVerticalStrut(4)); info.add(meta);
        tile.add(info,BorderLayout.SOUTH);
        if(clickable) {
            MouseAdapter opener = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    openMovie(m,"overview card");
                }
            };
            JButton choose=primary("Book now  →");
            choose.setBorder(new EmptyBorder(6,12,6,12));
            choose.setAlignmentX(Component.LEFT_ALIGNMENT);
            choose.addActionListener(e->openMovie(m,"overview button"));
            info.add(Box.createVerticalStrut(7)); info.add(choose);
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
        if(movie.poster==null||movie.poster.trim().isEmpty()) return placeholderPoster(movie,width,height);
        String pngPath=movie.poster.replaceFirst("(?i)\\.svg$",".png");
        java.net.URL resource=getClass().getResource("/static/"+pngPath);
        ImageIcon original=resource==null
                ? new ImageIcon("static/"+pngPath)
                : new ImageIcon(resource);
        if(original.getIconWidth()<=0) {
            LOG.warning("Poster image unavailable for movie id="+movie.id+" path="+pngPath+"; using title placeholder.");
            return placeholderPoster(movie,width,height);
        }
        java.awt.image.BufferedImage fitted=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_RGB);
        Graphics2D g=fitted.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        double scale=Math.max((double)width/original.getIconWidth(),(double)height/original.getIconHeight());
        int scaledWidth=(int)Math.round(original.getIconWidth()*scale), scaledHeight=(int)Math.round(original.getIconHeight()*scale);
        int x=(width-scaledWidth)/2, y=(height-scaledHeight)/2;
        g.drawImage(original.getImage(),x,y,scaledWidth,scaledHeight,null); g.dispose();
        return new ImageIcon(fitted);
    }

    private ImageIcon placeholderPoster(Movie movie,int width,int height) {
        java.awt.image.BufferedImage image=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        Color base=movie.genre!=null&&movie.genre.equalsIgnoreCase("ANIMATION")?new Color(220,239,232):LAVENDER;
        g.setPaint(new GradientPaint(0,0,base,0,height,new Color(252,229,218))); g.fillRect(0,0,width,height);
        g.setColor(new Color(255,255,255,125)); g.fillOval(width/2-34,28,68,68);
        g.setColor(new Color(107,103,150)); g.setFont(new Font("Serif",Font.PLAIN,37));
        FontMetrics fm=g.getFontMetrics(); String mark="✦"; g.drawString(mark,(width-fm.stringWidth(mark))/2,76);
        g.setColor(INK); g.setFont(new Font("SansSerif",Font.BOLD,Math.max(13,width/13)));
        String[] words=movie.title.split("\\s+"); StringBuilder line=new StringBuilder(); int y=height/2+25;
        FontMetrics titleMetrics=g.getFontMetrics(); int maxWidth=width-28;
        for(String word:words) {
            String candidate=line.length()==0?word:line+" "+word;
            if(titleMetrics.stringWidth(candidate)>maxWidth&&line.length()>0) {
                g.drawString(line.toString(),(width-titleMetrics.stringWidth(line.toString()))/2,y); y+=titleMetrics.getHeight()+2; line=new StringBuilder(word);
            } else line=new StringBuilder(candidate);
        }
        if(line.length()>0&&y<height-14) g.drawString(line.toString(),(width-titleMetrics.stringWidth(line.toString()))/2,y);
        g.dispose(); return new ImageIcon(image);
    }

    private String escapeHtml(String value) {
        return value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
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
            JPanel row=card(); row.setLayout(new BorderLayout(14,6));
            row.setBorder(new CompoundBorder(new LineBorder(LINE,1,true),new EmptyBorder(12,12,12,12)));
            JLabel poster=new JLabel(); poster.setOpaque(true); poster.setBackground(LAVENDER); poster.setPreferredSize(new Dimension(108,136)); poster.setHorizontalAlignment(SwingConstants.CENTER);
            ImageIcon ic=posterIcon(m,100,128);
            if(ic!=null) poster.setIcon(ic); else poster.setText("✦");
            row.add(poster,BorderLayout.WEST);
            JPanel details=new JPanel(); details.setOpaque(false); details.setLayout(new BoxLayout(details,BoxLayout.Y_AXIS));
            JLabel name=new JLabel(m.title); name.setFont(new Font("SansSerif",Font.BOLD,17)); name.setForeground(INK);
            details.add(name); details.add(Box.createVerticalStrut(7)); details.add(body(m.genre+"  •  "+m.duration));
            details.add(Box.createVerticalStrut(8)); details.add(body("Certificate: "+m.rating));
            row.add(details,BorderLayout.CENTER);
            JPanel footer=new JPanel(new BorderLayout()); footer.setOpaque(false);
            JLabel price=new JLabel("₹"+(int)m.price+" / seat"); price.setForeground(new Color(87,94,139)); price.setFont(new Font("SansSerif",Font.BOLD,14));
            JButton choose=primary("Book now  →"); choose.addActionListener(e->openMovie(m,"explore book-now button"));
            footer.add(price,BorderLayout.WEST); footer.add(choose,BorderLayout.EAST);
            row.add(footer,BorderLayout.SOUTH); row.setToolTipText("Click this movie card to book"); movieGrid.add(row);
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
        LocalDate firstDate=LocalDate.now().plusDays(1);
        LocalDate[] selectedDate={firstDate};
        JComboBox<ShowTime> showChoice=new JComboBox<>();
        JLabel showMessage=body("Loading showtimes...");
        JPanel dates=new JPanel(new GridLayout(2,4,7,7)); dates.setOpaque(false);
        ButtonGroup dateGroup=new ButtonGroup();
        List<JToggleButton> dateButtons=new ArrayList<>();
        for(int day=0;day<7;day++) {
            LocalDate date=firstDate.plusDays(day);
            JToggleButton button=new JToggleButton("<html><center>"+date.getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT,Locale.ENGLISH)
                    +"<br><b>"+date.format(java.time.format.DateTimeFormatter.ofPattern("MMM d"))+"</b></center></html>");
            button.setFocusPainted(false); button.setBackground(TEAL); button.setOpaque(true);
            button.setContentAreaFilled(true); button.setBorderPainted(false); button.setFont(new Font("SansSerif",Font.PLAIN,12));
            dateGroup.add(button); dateButtons.add(button); dates.add(button);
            button.addActionListener(e->{
                selectedDate[0]=date;
                for(JToggleButton dayButton:dateButtons) dayButton.setBackground(dayButton==button?LAVENDER:TEAL);
                loadShowChoices(selectedDate[0],showChoice,showMessage);
            });
        }
        dateButtons.get(0).setSelected(true); dateButtons.get(0).setBackground(LAVENDER);
        JPanel showPanel=new JPanel(new BorderLayout(8,6)); showPanel.setOpaque(false);
        showPanel.add(body("Showtime"),BorderLayout.NORTH); showPanel.add(showChoice,BorderLayout.CENTER); showPanel.add(showMessage,BorderLayout.SOUTH);
        JPanel form=new JPanel(new BorderLayout(0,12));
        form.add(new JLabel("Choose a date in the next 7 days for "+selectedMovie.title),BorderLayout.NORTH);
        form.add(dates,BorderLayout.CENTER); form.add(showPanel,BorderLayout.SOUTH);
        loadShowChoices(selectedDate[0],showChoice,showMessage);
        if(JOptionPane.showConfirmDialog(this,form,"Book "+selectedMovie.title,JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION) {
            selectedShow=(ShowTime)showChoice.getSelectedItem();
            if(selectedShow==null) { notice("No show is scheduled for that date. Choose another date or ask Admin to add a showtime."); return; }
            selectedSeats.clear();
            LOG.info("Show selected: id="+selectedShow.id+" movieId="+selectedShow.movieId+" date="+selectedDate[0]);
            showSeatPicker();
        }
    }

    private void loadShowChoices(LocalDate date,JComboBox<ShowTime> showChoice,JLabel message) {
        DefaultComboBoxModel<ShowTime> model=new DefaultComboBoxModel<>();
        try {
            List<ShowTime> shows=db.shows(selectedMovie.id,date);
            for(ShowTime show:shows) model.addElement(show);
            showChoice.setModel(model); showChoice.setEnabled(!shows.isEmpty());
            message.setText(shows.isEmpty()?"No shows on this date. Choose another day or ask Admin to schedule one.":shows.size()+" showtime(s) available");
            LOG.info("Loaded "+shows.size()+" showtimes for movie id="+selectedMovie.id+" date="+date);
        } catch(SQLException ex) {
            logDatabaseError("Showtime list",ex); showChoice.setModel(model); showChoice.setEnabled(false);
            message.setText("Could not load showtimes. See logs/cinebook.log.");
            notice("Could not load showtimes: "+ex.getMessage());
        }
    }

    private void showSeatPicker() {
        Set<String> taken;
        try { taken=db.bookedSeats(selectedShow.id); }
        catch(SQLException ex) { logDatabaseError("Booked-seat lookup",ex); notice("Could not check seat availability: " + ex.getMessage()); return; }
        LOG.info("Seat availability loaded for show id="+selectedShow.id+" bookedSeatCount="+taken.size());
        selectedSeats.clear();
        JDialog dialog=new JDialog(this,"Choose seats · "+selectedMovie.title,true);
        JPanel wrap=new JPanel(new BorderLayout(12,16)); wrap.setBackground(BG); wrap.setBorder(new EmptyBorder(20,24,18,24));
        JPanel top=new JPanel(); top.setOpaque(false); top.setLayout(new BoxLayout(top,BoxLayout.Y_AXIS));
        JLabel screen=new JLabel("SCREEN",SwingConstants.CENTER); screen.setOpaque(true); screen.setBackground(LAVENDER);
        screen.setForeground(INK); screen.setFont(new Font("SansSerif",Font.BOLD,13));
        screen.setBorder(new CompoundBorder(new LineBorder(new Color(202,198,228),1,true),new EmptyBorder(10,10,10,10)));
        screen.setAlignmentX(Component.CENTER_ALIGNMENT); screen.setMaximumSize(new Dimension(480,42));
        top.add(screen); top.add(Box.createVerticalStrut(7));
        JLabel subtitle=body(selectedShow.showDate+"  ·  "+selectedShow.showTime+"  ·  "+selectedShow.screenName);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT); top.add(subtitle);

        JPanel grid=new JPanel(new GridBagLayout()); grid.setOpaque(false);
        GridBagConstraints cell=new GridBagConstraints(); cell.insets=new Insets(5,6,5,6); cell.fill=GridBagConstraints.BOTH;
        Map<String,JToggleButton> buttons=new LinkedHashMap<>();
        JLabel total=new JLabel("Choose seats to see your total"); total.setForeground(INK); total.setFont(new Font("SansSerif",Font.BOLD,13));
        for(int row=0;row<5;row++) {
            cell.gridy=row; cell.gridx=0; cell.weightx=0;
            JLabel rowLabel=new JLabel(String.valueOf((char)('A'+row)),SwingConstants.CENTER);
            rowLabel.setFont(new Font("SansSerif",Font.BOLD,13)); rowLabel.setForeground(MUTED); grid.add(rowLabel,cell);
            for(int col=0;col<8;col++) {
                int gridColumn=col<4?col+1:col+2;
                String seat=(char)('A'+row)+String.valueOf(col+1);
                JToggleButton button=new JToggleButton(String.valueOf(col+1)); button.setFocusPainted(false); button.setOpaque(true);
                button.setPreferredSize(new Dimension(48,38));
                if(taken.contains(seat)) {
                    button.setEnabled(false); button.setBackground(CORAL); button.setToolTipText("Seat "+seat+" is already booked");
                } else {
                    button.setBackground(TEAL); button.setToolTipText("Select seat "+seat);
                    button.addActionListener(e->{
                        if(button.isSelected()) selectedSeats.add(seat); else selectedSeats.remove(seat);
                        button.setBackground(button.isSelected()?LAVENDER:TEAL);
                        String seats=String.join(", ",selectedSeats);
                        total.setText(selectedSeats.isEmpty()?"Choose seats to see your total":
                                "Seats: "+seats+"     ·     Total: ₹"+String.format(Locale.US,"%.2f",selectedSeats.size()*selectedMovie.price));
                    });
                }
                cell.gridx=gridColumn; cell.weightx=1; grid.add(button,cell); buttons.put(seat,button);
            }
        }
        JPanel legend=new JPanel(new FlowLayout(FlowLayout.CENTER,16,4)); legend.setOpaque(false);
        legend.add(seatLegend(TEAL,"Available")); legend.add(seatLegend(LAVENDER,"Your selection")); legend.add(seatLegend(CORAL,"Already booked"));

        JPanel center=new JPanel(new BorderLayout(0,8)); center.setOpaque(false);
        center.add(grid,BorderLayout.CENTER); center.add(legend,BorderLayout.SOUTH);
        JPanel bottom=new JPanel(new BorderLayout(12,10)); bottom.setOpaque(false);
        bottom.add(total,BorderLayout.CENTER);
        JButton cancel=new JButton("Cancel"); cancel.addActionListener(e->{selectedSeats.clear();dialog.dispose();});
        JButton next=primary("Continue to booking  →");
        next.addActionListener(e->{
            if(selectedSeats.isEmpty()) { notice("Please select at least one available seat."); return; }
            dialog.dispose(); confirmBooking();
        });
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); actions.setOpaque(false); actions.add(cancel); actions.add(next);
        bottom.add(actions,BorderLayout.EAST);
        wrap.add(top,BorderLayout.NORTH); wrap.add(center,BorderLayout.CENTER); wrap.add(bottom,BorderLayout.SOUTH);
        dialog.setContentPane(wrap); dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.getRootPane().setDefaultButton(next); dialog.pack(); dialog.setMinimumSize(new Dimension(680,540));
        dialog.setLocationRelativeTo(this); dialog.setVisible(true);
    }

    private JPanel seatLegend(Color color,String label) {
        JPanel item=new JPanel(new FlowLayout(FlowLayout.LEFT,6,0)); item.setOpaque(false);
        JLabel swatch=new JLabel("  "); swatch.setOpaque(true); swatch.setBackground(color);
        swatch.setBorder(new LineBorder(new Color(210,213,221),1)); item.add(swatch); item.add(body(label));
        return item;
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
                refreshBookings();
            } catch(SQLException ex) { logDatabaseError("Booking save",ex); notice("Booking could not be saved.\n"+ex.getMessage()); return; }
        } else { notice(db.getConnectionError()); return; }
        selectedSeats.clear();
    }

    private JPanel bookingsScreen() {
        JPanel p=page();
        JPanel top=new JPanel(new BorderLayout()); top.setOpaque(false);
        JPanel labels=new JPanel(); labels.setOpaque(false); labels.setLayout(new BoxLayout(labels,BoxLayout.Y_AXIS));
        labels.add(eyebrow("YOUR MOVIE NIGHTS")); labels.add(Box.createVerticalStrut(6)); labels.add(heading("My tickets"));
        labels.add(Box.createVerticalStrut(4)); labels.add(body("Every booking, gathered in one happy place."));
        JButton refresh=secondary("↻  Refresh tickets"); refresh.addActionListener(e->refreshBookings());
        top.add(labels,BorderLayout.WEST); top.add(refresh,BorderLayout.EAST); p.add(top,BorderLayout.NORTH);
        JPanel summaries=new JPanel(new GridLayout(1,3,12,0)); summaries.setOpaque(false);
        summaries.add(summaryCard("TICKETS BOOKED",LAVENDER,0));
        summaries.add(summaryCard("UPCOMING SHOWS",TEAL,1));
        summaries.add(summaryCard("TOTAL SPENT",CORAL,2));
        bookingCards=new JPanel(); bookingCards.setOpaque(false); bookingCards.setLayout(new BoxLayout(bookingCards,BoxLayout.Y_AXIS));
        bookingsMessage=body(""); bookingsMessage.setBorder(new EmptyBorder(0,2,8,0)); bookingsMessage.setVisible(false);
        JScrollPane scroll=new JScrollPane(bookingCards,ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.setOpaque(false); scroll.getViewport().setOpaque(false);
        JPanel center=new JPanel(new BorderLayout(0,14)); center.setOpaque(false);
        center.add(summaries,BorderLayout.NORTH);
        JPanel listPanel=new JPanel(new BorderLayout(0,8)); listPanel.setOpaque(false);
        listPanel.add(bookingsMessage,BorderLayout.NORTH); listPanel.add(scroll,BorderLayout.CENTER);
        center.add(listPanel,BorderLayout.CENTER);
        p.add(center,BorderLayout.CENTER);
        return p;
    }

    private JPanel summaryCard(String title,Color color,int type) {
        JPanel card=new JPanel(new BorderLayout(0,5)); card.setBackground(color);
        card.setBorder(new CompoundBorder(new LineBorder(new Color(221,220,232),1,true),new EmptyBorder(12,14,12,14)));
        JLabel caption=new JLabel(title); caption.setFont(new Font("SansSerif",Font.BOLD,9)); caption.setForeground(new Color(91,94,117));
        JLabel value=new JLabel("—"); value.setFont(new Font("SansSerif",Font.BOLD,22)); value.setForeground(INK);
        if(type==0) bookingCountValue=value; else if(type==1) upcomingValue=value; else spentValue=value;
        card.add(caption,BorderLayout.NORTH); card.add(value,BorderLayout.CENTER); return card;
    }

    private void refreshBookings() {
        if(bookingCards==null)return;
        bookingCards.removeAll(); bookingsMessage.setText(""); bookingsMessage.setVisible(false);
        bookingCountValue.setText("—"); upcomingValue.setText("—"); spentValue.setText("—");
        if (!customerReady) { showBookingMessage("The customer account could not be verified in MySQL."); return; }
        List<Booking> rows;
        try { rows=db.bookings(false,currentUser.id); }
        catch(SQLException ex) { logDatabaseError("Booking history",ex); showBookingMessage("Could not load bookings: " + ex.getMessage()); return; }
        LOG.info("Booking history loaded: customerId="+currentUser.id+" bookingCount="+rows.size());
        long ticketCount=rows.stream().filter(b->"CONFIRMED".equalsIgnoreCase(b.status)).mapToLong(b->b.seats).sum();
        long upcoming=rows.stream().filter(b->"CONFIRMED".equalsIgnoreCase(b.status)&&isUpcoming(b.showDate)).count();
        double spent=rows.stream().filter(b->"CONFIRMED".equalsIgnoreCase(b.status)).mapToDouble(b->b.total).sum();
        bookingCountValue.setText(String.valueOf(ticketCount)); upcomingValue.setText(String.valueOf(upcoming));
        spentValue.setText("₹"+String.format(Locale.US,"%.0f",spent));
        if(rows.isEmpty()) bookingCards.add(emptyBookings());
        else for(Booking booking:rows) {
            bookingCards.add(bookingTicket(booking)); bookingCards.add(Box.createVerticalStrut(12));
        }
        bookingCards.revalidate(); bookingCards.repaint();
    }

    private void showBookingMessage(String message) {
        bookingsMessage.setText(message); bookingsMessage.setVisible(true);
        bookingCards.revalidate(); bookingCards.repaint();
    }

    private JPanel emptyBookings() {
        JPanel empty=new JPanel(); empty.setBackground(Color.WHITE); empty.setLayout(new BoxLayout(empty,BoxLayout.Y_AXIS));
        empty.setBorder(new CompoundBorder(new LineBorder(LINE,1,true),new EmptyBorder(26,24,26,24)));
        JLabel icon=new JLabel("✦",SwingConstants.CENTER); icon.setFont(new Font("Serif",Font.PLAIN,38)); icon.setForeground(new Color(123,116,171)); icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel title=new JLabel("Your ticket wallet is waiting",SwingConstants.CENTER); title.setFont(new Font("SansSerif",Font.BOLD,18)); title.setForeground(INK); title.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel caption=body("Book a show and your movie plans will appear here."); caption.setAlignmentX(Component.CENTER_ALIGNMENT);
        JButton explore=primary("Find a film  →"); explore.setAlignmentX(Component.CENTER_ALIGNMENT); explore.addActionListener(e->show("MOVIES"));
        empty.add(icon); empty.add(Box.createVerticalStrut(6)); empty.add(title); empty.add(Box.createVerticalStrut(6)); empty.add(caption); empty.add(Box.createVerticalStrut(16)); empty.add(explore);
        empty.setMaximumSize(new Dimension(Integer.MAX_VALUE,220)); return empty;
    }

    private JPanel bookingTicket(Booking booking) {
        JPanel ticket=new JPanel(new BorderLayout(14,0)); ticket.setBackground(Color.WHITE);
        ticket.setBorder(new CompoundBorder(new LineBorder(LINE,1,true),new EmptyBorder(10,10,10,14)));
        JPanel dateBlock=new JPanel(new BorderLayout(0,2)); dateBlock.setBackground(LAVENDER);
        dateBlock.setBorder(new EmptyBorder(9,11,9,11)); dateBlock.setPreferredSize(new Dimension(74,100));
        String[] dateParts=bookingDateParts(booking.showDate);
        JLabel month=new JLabel(dateParts[0],SwingConstants.CENTER); month.setFont(new Font("SansSerif",Font.BOLD,10)); month.setForeground(new Color(91,94,147));
        JLabel day=new JLabel(dateParts[1],SwingConstants.CENTER); day.setFont(new Font("SansSerif",Font.BOLD,27)); day.setForeground(INK);
        JLabel dow=new JLabel(dateParts[2],SwingConstants.CENTER); dow.setFont(new Font("SansSerif",Font.BOLD,9)); dow.setForeground(MUTED);
        dateBlock.add(month,BorderLayout.NORTH); dateBlock.add(day,BorderLayout.CENTER); dateBlock.add(dow,BorderLayout.SOUTH);
        ticket.add(dateBlock,BorderLayout.WEST);

        JPanel info=new JPanel(new BorderLayout(0,6)); info.setOpaque(false);
        JPanel titleRow=new JPanel(new BorderLayout(8,0)); titleRow.setOpaque(false);
        JLabel title=new JLabel(booking.movieTitle); title.setFont(new Font("SansSerif",Font.BOLD,17)); title.setForeground(INK);
        JLabel status=new JLabel(booking.status==null?"UNKNOWN":booking.status.toUpperCase(),SwingConstants.CENTER);
        styleStatus(status,booking.status);
        titleRow.add(title,BorderLayout.CENTER); titleRow.add(status,BorderLayout.EAST); info.add(titleRow,BorderLayout.NORTH);
        JPanel details=new JPanel(); details.setOpaque(false); details.setLayout(new BoxLayout(details,BoxLayout.Y_AXIS));
        JLabel when=body("◷  "+formatBookingDate(booking.showDate)+"   ·   "+booking.showTime);
        JLabel seats=body("SEATS   "+(booking.seatLabels==null||booking.seatLabels.trim().isEmpty()?"—":booking.seatLabels));
        details.add(when); details.add(Box.createVerticalStrut(5)); details.add(seats); info.add(details,BorderLayout.CENTER);
        JPanel codes=new JPanel(new FlowLayout(FlowLayout.LEFT,0,0)); codes.setOpaque(false);
        JLabel code=new JLabel("BOOKING CODE  "+booking.bookingCode); code.setFont(new Font("SansSerif",Font.BOLD,9)); code.setForeground(new Color(91,94,147));
        JLabel id=new JLabel("    ·    TICKET #"+booking.id); id.setFont(new Font("SansSerif",Font.PLAIN,9)); id.setForeground(MUTED);
        codes.add(code); codes.add(id); info.add(codes,BorderLayout.SOUTH); ticket.add(info,BorderLayout.CENTER);

        JPanel amount=new JPanel(); amount.setOpaque(false); amount.setLayout(new BoxLayout(amount,BoxLayout.Y_AXIS)); amount.setBorder(new EmptyBorder(9,10,4,0));
        JLabel amountCaption=new JLabel("TOTAL",SwingConstants.RIGHT); amountCaption.setFont(new Font("SansSerif",Font.BOLD,9)); amountCaption.setForeground(MUTED); amountCaption.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel total=new JLabel("₹"+String.format(Locale.US,"%.0f",booking.total),SwingConstants.RIGHT); total.setFont(new Font("SansSerif",Font.BOLD,21)); total.setForeground(new Color(77,83,130)); total.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel count=new JLabel(booking.seats+" ticket"+(booking.seats==1?"":"s"),SwingConstants.RIGHT); count.setFont(new Font("SansSerif",Font.PLAIN,10)); count.setForeground(MUTED); count.setAlignmentX(Component.RIGHT_ALIGNMENT);
        amount.add(amountCaption); amount.add(Box.createVerticalStrut(4)); amount.add(total); amount.add(Box.createVerticalStrut(5)); amount.add(count);
        ticket.add(amount,BorderLayout.EAST); ticket.setMaximumSize(new Dimension(Integer.MAX_VALUE,124)); return ticket;
    }

    private void styleStatus(JLabel label,String value) {
        boolean confirmed="CONFIRMED".equalsIgnoreCase(value);
        label.setOpaque(true); label.setBackground(confirmed?new Color(220,240,230):new Color(248,231,225));
        label.setForeground(confirmed?new Color(48,123,94):new Color(166,91,73));
        label.setFont(new Font("SansSerif",Font.BOLD,9));
        label.setBorder(new EmptyBorder(5,8,5,8));
    }

    private boolean isUpcoming(String value) {
        try { return !LocalDate.parse(value).isBefore(LocalDate.now()); }
        catch(Exception ex) { return false; }
    }

    private String[] bookingDateParts(String value) {
        try {
            LocalDate date=LocalDate.parse(value);
            return new String[]{date.format(java.time.format.DateTimeFormatter.ofPattern("MMM",Locale.ENGLISH)).toUpperCase(),
                    String.valueOf(date.getDayOfMonth()),date.getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT,Locale.ENGLISH).toUpperCase()};
        } catch(Exception ex) { return new String[]{"SHOW","—","DATE"}; }
    }

    private String formatBookingDate(String value) {
        try { return LocalDate.parse(value).format(java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM yyyy",Locale.ENGLISH)); }
        catch(Exception ex) { return value==null?"Date unavailable":value; }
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
        try {
            // Metal honors the colors configured on CineBook's buttons on both
            // macOS and Windows; the native macOS theme can ignore JButton backgrounds.
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch(Exception ex) {
            LOG.log(Level.WARNING,"Could not apply the cross-platform Swing theme",ex);
        }
        SwingUtilities.invokeLater(()->new CineBookApp().setVisible(true));
    }
}
