import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.sound.sampled.*;

// Main entry point and global styling
public class ClockApp {
    public static final Color SYSTEM_BACKGROUND = new Color(0, 0, 0);
    public static final Color SYSTEM_ORANGE = new Color(255, 159, 10);
    public static final Color SECONDARY_BACKGROUND = new Color(28, 28, 30);
    public static final Color PRIMARY_TEXT = new Color(255, 255, 255);
    public static final Color SECONDARY_TEXT = new Color(235, 235, 245, 153); 
    
    public static final Color BTN_START_BG = new Color(8, 42, 18);
    public static final Color BTN_START_FG = new Color(48, 209, 88);
    public static final Color BTN_STOP_BG = new Color(50, 14, 11);
    public static final Color BTN_STOP_FG = new Color(255, 69, 58);
    public static final Color BTN_DEFAULT_BG = new Color(51, 51, 51);
    public static final Color BTN_DEFAULT_FG = new Color(255, 255, 255);

    public static final Font FONT_LARGE = new Font("Helvetica Neue", Font.PLAIN, 72);
    public static final Font FONT_TITLE = new Font("Helvetica Neue", Font.BOLD, 28);
    public static final Font FONT_SUBTITLE = new Font("Helvetica Neue", Font.PLAIN, 16);

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            ClockFrame frame = new ClockFrame();
            frame.setVisible(true);
        });
    }
}

// Main window container
class ClockFrame extends JFrame {
    private AnimatedCardPanel contentPanel;
    private BottomNav bottomNav;
    private String currentTab = "Home"; 
    private List<String> tabOrder = Arrays.asList("World Clock", "Alarms", "Home", "Stopwatch", "Timer");

    public ClockFrame() {
        setTitle("Clock app");
        setSize(1000, 900);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(ClockApp.SYSTEM_BACKGROUND);
        setLayout(new BorderLayout());

        contentPanel = new AnimatedCardPanel();
        contentPanel.add(new WorldClockPanel(this), "World Clock");
        contentPanel.add(new AlarmPanel(this), "Alarms");
        contentPanel.add(new HomePanel(), "Home"); 
        contentPanel.add(new StopwatchPanel(this), "Stopwatch");
        contentPanel.add(new TimerPanel(this), "Timer");

        bottomNav = new BottomNav(this);

        add(contentPanel, BorderLayout.CENTER);
        add(bottomNav, BorderLayout.SOUTH);

        contentPanel.showImmediately("Home");
        bottomNav.setSelected("Home");
    }

    public void switchTo(String tabName) {
        if (currentTab.equals(tabName)) return;
        int currentIndex = tabOrder.indexOf(currentTab);
        int nextIndex = tabOrder.indexOf(tabName);
        boolean slideLeft = nextIndex > currentIndex;
        contentPanel.transitionTo(tabName, slideLeft);
        bottomNav.setSelected(tabName);
        currentTab = tabName;
    }
}

// Panel that animates screen transitions
class AnimatedCardPanel extends JPanel {
    private CardLayout cardLayout;
    private BufferedImage outImg, inImg;
    private float progress = 1.0f;
    private boolean slideLeft = true;
    private boolean isAnimating = false;
    private Timer animTimer;

    public AnimatedCardPanel() {
        cardLayout = new CardLayout();
        setLayout(cardLayout);
        setBackground(ClockApp.SYSTEM_BACKGROUND);
    }

    public void showImmediately(String tabName) {
        cardLayout.show(this, tabName);
    }

    public void transitionTo(String nextTab, boolean slideLeft) {
        if (getWidth() <= 0 || getHeight() <= 0) {
            cardLayout.show(this, nextTab);
            return;
        }
        
        isAnimating = false;
        outImg = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB);
        super.paint(outImg.createGraphics());

        cardLayout.show(this, nextTab);
        doLayout();

        inImg = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB);
        super.paint(inImg.createGraphics());

        this.slideLeft = slideLeft;
        this.progress = 0.0f;
        this.isAnimating = true;

        if (animTimer != null && animTimer.isRunning()) animTimer.stop();

        animTimer = new Timer(16, e -> {
            progress += 0.07f; 
            if (progress >= 1.0f) {
                progress = 1.0f;
                isAnimating = false;
                animTimer.stop();
            }
            repaint();
        });
        animTimer.start();
    }

    @Override
    public void paint(Graphics g) {
        if (isAnimating && outImg != null && inImg != null) {
            int w = getWidth();
            float easeOut = 1.0f - (float)Math.pow(1.0f - progress, 3);
            int offset = (int)(w * easeOut);

            if (slideLeft) {
                g.drawImage(outImg, -offset, 0, null);
                g.drawImage(inImg, w - offset, 0, null);
            } else {
                g.drawImage(outImg, offset, 0, null);
                g.drawImage(inImg, -w + offset, 0, null);
            }
        } else {
            super.paint(g);
        }
    }
}

// Bottom navigation bar
class BottomNav extends JPanel {
    private ClockFrame parentFrame;
    private String[] tabs = {"World Clock", "Alarms", "Home", "Stopwatch", "Timer"};
    private String[] tabLabels = {"World Clock", "Alarms", "⌂ Home", "Stopwatch", "Timer"};
    private NavButton[] buttons;

    public BottomNav(ClockFrame parentFrame) {
        this.parentFrame = parentFrame;
        setLayout(new GridLayout(1, 5));
        setBackground(ClockApp.SYSTEM_BACKGROUND);
        setBorder(new EmptyBorder(10, 0, 30, 0)); 
        
        buttons = new NavButton[tabs.length];
        for (int i = 0; i < tabs.length; i++) {
            String tab = tabs[i];
            String label = tabLabels[i];
            NavButton btn = new NavButton(label);
            buttons[i] = btn;
            btn.addActionListener(e -> {
                SoundUtils.playSoftClick();
                parentFrame.switchTo(tab);
            });
            add(btn);
        }
    }

    public void setSelected(String tabName) {
        for (int i = 0; i < tabs.length; i++) {
            buttons[i].setSelected(tabs[i].equals(tabName));
        }
    }
}

// Simple text button for nav
class NavButton extends JButton {
    public NavButton(String text) {
        super(text);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setFont(new Font("Helvetica Neue", Font.BOLD, 12));
        setForeground(ClockApp.SECONDARY_TEXT);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    public void setSelected(boolean selected) {
        setForeground(selected ? ClockApp.SYSTEM_ORANGE : ClockApp.SECONDARY_TEXT);
        repaint();
    }
}

// Home landing screen
class HomePanel extends JPanel {
    private CardLayout cardLayout;
    private JPanel clockContainer;
    private boolean isAnalog = true;
    private Timer timer;
    private AnalogClock analogClock;
    private DigitalClock digitalClock;
    private boolean isDetached = false;
    private ClockWidget widget;
    private JLabel detachedMsg;

    public HomePanel() {
        setBackground(ClockApp.SYSTEM_BACKGROUND);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(40, 20, 20, 20));

        JPanel headerRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
        headerRow.setBackground(ClockApp.SYSTEM_BACKGROUND);
        
        JButton toggleBtn = new JButton("Switch to Digital View");
        toggleBtn.setContentAreaFilled(false);
        toggleBtn.setFocusPainted(false);
        toggleBtn.setBorderPainted(false);
        toggleBtn.setForeground(ClockApp.SYSTEM_ORANGE);
        toggleBtn.setFont(new Font("Helvetica Neue", Font.PLAIN, 18));
        toggleBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        toggleBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            isAnalog = !isAnalog;
            toggleBtn.setText(isAnalog ? "Switch to Digital View" : "Switch to Analog View");
            cardLayout.show(clockContainer, isAnalog ? "analog" : "digital");
            
            // FIX: Force the detached widget to redraw cleanly when switching views
            if (isDetached && widget != null) {
                widget.repaint();
            }
        });
        headerRow.add(toggleBtn);
        add(headerRow, BorderLayout.NORTH);

        cardLayout = new CardLayout();
        clockContainer = new JPanel(cardLayout);
        clockContainer.setBackground(ClockApp.SYSTEM_BACKGROUND);
        
        analogClock = new AnalogClock();
        digitalClock = new DigitalClock();
        clockContainer.add(analogClock, "analog");
        clockContainer.add(digitalClock, "digital");
        
        detachedMsg = new JLabel("Clock is detached. Double-click widget to return.", SwingConstants.CENTER);
        detachedMsg.setFont(new Font("Helvetica Neue", Font.PLAIN, 18));
        detachedMsg.setForeground(ClockApp.SECONDARY_TEXT);

        MouseAdapter dragToDetach = new MouseAdapter() {
            Point startPos;
            public void mousePressed(MouseEvent e) { startPos = e.getPoint(); }
            public void mouseDragged(MouseEvent e) {
                if (!isDetached && startPos != null && startPos.distance(e.getPoint()) > 20) {
                    detachClock();
                    startPos = null;
                }
            }
        };
        
        analogClock.addMouseListener(dragToDetach);
        analogClock.addMouseMotionListener(dragToDetach);
        digitalClock.addMouseListener(dragToDetach);
        digitalClock.addMouseMotionListener(dragToDetach);
        
        add(clockContainer, BorderLayout.CENTER);
        
        timer = new Timer(16, e -> {
            long now = System.currentTimeMillis();
            analogClock.updateTime(now);
            digitalClock.updateTime(now);
            
            // FIX: Force the transparent widget to do a clean full repaint so text doesn't ghost
            if (isDetached && widget != null) {
                widget.repaint();
            }
        });
        timer.start();
    }
    
    private void detachClock() {
        isDetached = true;
        SoundUtils.playSoftClick();
        remove(clockContainer);
        add(detachedMsg, BorderLayout.CENTER);
        revalidate();
        repaint();
        Point mouseLoc = MouseInfo.getPointerInfo().getLocation();
        widget = new ClockWidget(this, clockContainer, mouseLoc);
        widget.setVisible(true);
    }

    public void returnClock() {
        isDetached = false;
        SoundUtils.playSoftClick();
        if (widget != null) {
            widget.dispose();
            widget = null;
        }
        remove(detachedMsg);
        clockContainer.setBackground(ClockApp.SYSTEM_BACKGROUND);
        add(clockContainer, BorderLayout.CENTER);
        revalidate();
        repaint();
    }
}

// Analog clock painter
class AnalogClock extends JPanel {
    private ZonedDateTime time = ZonedDateTime.now();

    public AnalogClock() { setOpaque(false); }

    public void updateTime(long millis) {
        time = ZonedDateTime.now();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        int size = Math.min(getWidth(), getHeight()) - 40;
        int cx = getWidth() / 2;
        int cy = getHeight() / 2;
        int radius = size / 2;

        g2.setColor(new Color(28, 28, 30));
        g2.fillOval(cx - radius, cy - radius, size, size);
        
        for (int i = 0; i < 60; i++) {
            double angle = Math.PI / 30.0 * i;
            int innerRad = (i % 5 == 0) ? radius - 15 : radius - 8;
            int x1 = cx + (int)(innerRad * Math.sin(angle));
            int y1 = cy - (int)(innerRad * Math.cos(angle));
            int x2 = cx + (int)(radius * Math.sin(angle));
            int y2 = cy - (int)(radius * Math.cos(angle));
            
            g2.setStroke(new BasicStroke((i % 5 == 0) ? 3 : 1));
            g2.setColor(i % 5 == 0 ? Color.WHITE : Color.GRAY);
            g2.drawLine(x1, y1, x2, y2);
        }

        g2.setFont(new Font("Helvetica Neue", Font.BOLD, 36));
        for (int i = 1; i <= 12; i++) {
            String num = String.valueOf(i);
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(num);
            int th = fm.getAscent();
            
            double angle = Math.PI / 6.0 * i;
            int numRad = radius - 55;
            int nx = cx + (int)(numRad * Math.sin(angle)) - tw / 2;
            int ny = cy - (int)(numRad * Math.cos(angle)) + th / 3;
            
            g2.setColor(Color.WHITE);
            g2.drawString(num, nx, ny);
        }
        
        int h = time.getHour() % 12;
        int m = time.getMinute();
        int s = time.getSecond();
        int ns = time.getNano();
        
        double secAngle = Math.PI * 2 * (s + ns / 1_000_000_000.0) / 60.0;
        double minAngle = Math.PI * 2 * (m + s / 60.0) / 60.0;
        double hrAngle  = Math.PI * 2 * (h + m / 60.0) / 12.0;
        
        g2.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Color.WHITE);
        drawHand(g2, cx, cy, hrAngle, radius * 0.5);
        
        g2.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawHand(g2, cx, cy, minAngle, radius * 0.8);
        
        g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ClockApp.SYSTEM_ORANGE);
        drawHand(g2, cx, cy, secAngle, radius * 0.9);
        
        g2.fillOval(cx - 8, cy - 8, 16, 16);
        g2.setColor(ClockApp.SYSTEM_BACKGROUND);
        g2.fillOval(cx - 3, cy - 3, 6, 6);

        g2.dispose();
    }
    
    private void drawHand(Graphics2D g2, int cx, int cy, double angle, double length) {
        int x = cx + (int)(length * Math.sin(angle));
        int y = cy - (int)(length * Math.cos(angle));
        int tailLength = 20;
        int tx = cx - (int)(tailLength * Math.sin(angle));
        int ty = cy + (int)(tailLength * Math.cos(angle));
        g2.drawLine(tx, ty, x, y);
    }
}

// Digital clock UI
class DigitalClock extends JPanel {
    private JLabel timeLabel;
    private JLabel dateLabel;

    public DigitalClock() {
        setOpaque(false);
        setLayout(new GridBagLayout());
        
        JPanel wrapper = new JPanel(new GridLayout(2, 1));
        wrapper.setOpaque(false);
        
        timeLabel = new JLabel("", SwingConstants.CENTER);
        timeLabel.setForeground(Color.WHITE);
        
        dateLabel = new JLabel("", SwingConstants.CENTER);
        dateLabel.setForeground(ClockApp.SYSTEM_ORANGE);
        
        wrapper.add(timeLabel);
        wrapper.add(dateLabel);
        add(wrapper);
    }

    public void updateTime(long millis) {
        ZonedDateTime now = ZonedDateTime.now();
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("h:mm:ss a");
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("EEEE, MMMM d");
        
        int w = getWidth();
        if (w > 0) {
            int timeFontSize = Math.min(120, Math.max(40, w / 6));
            int dateFontSize = Math.min(32, Math.max(16, w / 20));
            timeLabel.setFont(new Font("Helvetica Neue", Font.BOLD, timeFontSize));
            dateLabel.setFont(new Font("Helvetica Neue", Font.PLAIN, dateFontSize));
        }
        
        timeLabel.setText(now.format(timeFmt));
        dateLabel.setText(now.format(dateFmt));
    }
}

// Detached desktop widget
class ClockWidget extends JFrame {
    private Point initialClick;

    public ClockWidget(HomePanel home, JPanel clockContent, Point spawnLocation) {
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0)); 
        setSize(400, 400);
        setLocation(spawnLocation.x - getWidth() / 2, spawnLocation.y - getHeight() / 2);
        setAlwaysOnTop(false); 

        JPanel contentPane = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                
                // FIX: Physically erase the transparent background before drawing 
                // to prevent the analog and digital clocks from overlapping
                g2.setComposite(AlphaComposite.Clear);
                g2.fillRect(0, 0, getWidth(), getHeight());
                
                // Draw the dark rounded widget background
                g2.setComposite(AlphaComposite.SrcOver);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(28, 28, 30, 240)); 
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 45, 45);
                g2.dispose();
            }
        };
        contentPane.setOpaque(false);
        
        clockContent.setBackground(new Color(0, 0, 0, 0));
        contentPane.add(clockContent, BorderLayout.CENTER);
        setContentPane(contentPane);

        Component glassPane = getGlassPane();
        glassPane.setVisible(true);
        
        MouseAdapter dragger = new MouseAdapter() {
            public void mousePressed(MouseEvent e) { initialClick = e.getPoint(); }
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) home.returnClock(); 
            }
            public void mouseDragged(MouseEvent e) {
                int thisX = getLocation().x;
                int thisY = getLocation().y;
                setLocation(thisX + (e.getX() - initialClick.x), thisY + (e.getY() - initialClick.y));
            }
        };
        glassPane.addMouseListener(dragger);
        glassPane.addMouseMotionListener(dragger);
    }
}

// World Clock Tab
class WorldClockPanel extends JPanel {
    private Timer updateTimer;
    private JPanel listPanel;
    private List<ClockEntry> clocks = new ArrayList<>();
    private boolean editMode = false;
    private JButton editBtn;

    static class ClockEntry {
        String city;
        String zoneId;
        ClockEntry(String c, String z) { this.city = c; this.zoneId = z; }
    }

    public WorldClockPanel(ClockFrame parentFrame) {
        setBackground(ClockApp.SYSTEM_BACKGROUND);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(20, 20, 0, 20));

        clocks.add(new ClockEntry("Cupertino", "America/Los_Angeles"));
        clocks.add(new ClockEntry("New York", "America/New_York"));
        clocks.add(new ClockEntry("London", "Europe/London"));
        clocks.add(new ClockEntry("Tokyo", "Asia/Tokyo"));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setBackground(ClockApp.SYSTEM_BACKGROUND);
        
        JPanel leftTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftTop.setBackground(ClockApp.SYSTEM_BACKGROUND);
        
        JButton backBtn = createHeaderButton("‹ Home");
        backBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            parentFrame.switchTo("Home");
        });
        leftTop.add(backBtn);
        leftTop.add(Box.createHorizontalStrut(20)); 
        
        editBtn = createHeaderButton("Edit");
        editBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            editMode = !editMode;
            editBtn.setText(editMode ? "Done" : "Edit");
            renderClocks();
        });
        leftTop.add(editBtn);

        JButton addBtn = createHeaderButton("+");
        addBtn.setFont(new Font("Helvetica Neue", Font.PLAIN, 32));
        addBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            showAddClockDialog();
        });

        topRow.add(leftTop, BorderLayout.WEST);
        topRow.add(addBtn, BorderLayout.EAST);

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setBackground(ClockApp.SYSTEM_BACKGROUND);
        titleRow.setBorder(new EmptyBorder(10, 0, 20, 0));
        JLabel title = new JLabel("World Clock");
        title.setFont(ClockApp.FONT_TITLE);
        title.setForeground(ClockApp.PRIMARY_TEXT);
        titleRow.add(title, BorderLayout.WEST);

        JPanel headerWrapper = new JPanel(new BorderLayout());
        headerWrapper.setBackground(ClockApp.SYSTEM_BACKGROUND);
        headerWrapper.add(topRow, BorderLayout.NORTH);
        headerWrapper.add(titleRow, BorderLayout.SOUTH);
        add(headerWrapper, BorderLayout.NORTH);

        listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(ClockApp.SYSTEM_BACKGROUND);
        
        JScrollPane scrollPane = new JScrollPane(listPanel);
        scrollPane.setBorder(null);
        scrollPane.setBackground(ClockApp.SYSTEM_BACKGROUND);
        add(scrollPane, BorderLayout.CENTER);

        updateTimer = new Timer(1000, e -> renderClocks());
        updateTimer.start();
        renderClocks();
    }

    private JButton createHeaderButton(String text) {
        JButton btn = new JButton(text);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setForeground(ClockApp.SYSTEM_ORANGE);
        btn.setFont(new Font("Helvetica Neue", Font.PLAIN, 18));
        return btn;
    }

    private void renderClocks() {
        listPanel.removeAll();
        for (int i = 0; i < clocks.size(); i++) {
            listPanel.add(createCityRow(clocks.get(i), i));
        }
        listPanel.revalidate();
        listPanel.repaint();
    }

    private JPanel createCityRow(ClockEntry clock, int index) {
        ZoneId zone = ZoneId.of(clock.zoneId);
        ZonedDateTime time = ZonedDateTime.now(zone);
        
        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(ClockApp.SYSTEM_BACKGROUND);
        row.setBorder(new EmptyBorder(15, 0, 15, 0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));

        JPanel leftContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftContainer.setBackground(ClockApp.SYSTEM_BACKGROUND);

        if (editMode) {
            JButton delBtn = new JButton("⊖");
            delBtn.setForeground(ClockApp.BTN_STOP_FG);
            delBtn.setFont(new Font("SansSerif", Font.BOLD, 22));
            delBtn.setContentAreaFilled(false);
            delBtn.setBorderPainted(false);
            delBtn.setFocusPainted(false);
            delBtn.addActionListener(e -> {
                SoundUtils.playSoftClick();
                clocks.remove(index);
                renderClocks();
            });
            leftContainer.add(delBtn);
        }

        JPanel textPanel = new JPanel(new GridLayout(2, 1));
        textPanel.setBackground(ClockApp.SYSTEM_BACKGROUND);
        textPanel.setBorder(new EmptyBorder(0, editMode ? 5 : 0, 0, 0));
        
        JLabel cityLbl = new JLabel(clock.city);
        cityLbl.setFont(new Font("Helvetica Neue", Font.PLAIN, 24));
        cityLbl.setForeground(ClockApp.PRIMARY_TEXT);
        
        JLabel offsetLbl = new JLabel("Today");
        offsetLbl.setFont(ClockApp.FONT_SUBTITLE);
        offsetLbl.setForeground(ClockApp.SECONDARY_TEXT);
        
        textPanel.add(offsetLbl);
        textPanel.add(cityLbl);
        leftContainer.add(textPanel);

        if (!editMode) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("h:mm");
            JLabel timeLbl = new JLabel(time.format(formatter));
            timeLbl.setFont(new Font("Helvetica Neue", Font.PLAIN, 46));
            timeLbl.setForeground(ClockApp.PRIMARY_TEXT);
            
            JLabel ampmLbl = new JLabel(time.format(DateTimeFormatter.ofPattern(" a")));
            ampmLbl.setFont(new Font("Helvetica Neue", Font.PLAIN, 20));
            ampmLbl.setForeground(ClockApp.PRIMARY_TEXT);

            JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            rightPanel.setBackground(ClockApp.SYSTEM_BACKGROUND);
            rightPanel.setBorder(new EmptyBorder(5, 0, 0, 0));
            rightPanel.add(timeLbl);
            rightPanel.add(ampmLbl);
            row.add(rightPanel, BorderLayout.EAST);
        }

        row.add(leftContainer, BorderLayout.WEST);
        JPanel separator = new JPanel();
        separator.setBackground(ClockApp.SECONDARY_BACKGROUND);
        separator.setPreferredSize(new Dimension(0, 1));
        row.add(separator, BorderLayout.SOUTH);

        return row;
    }

    private void showAddClockDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Choose a City", true);
        dialog.setSize(400, 700);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(ClockApp.SYSTEM_BACKGROUND);
        dialog.setLayout(new BorderLayout());

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(ClockApp.SECONDARY_BACKGROUND);
        headerPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JLabel titleLbl = new JLabel("Choose a City", SwingConstants.CENTER);
        titleLbl.setFont(new Font("Helvetica Neue", Font.BOLD, 16));
        titleLbl.setForeground(ClockApp.PRIMARY_TEXT);
        headerPanel.add(titleLbl, BorderLayout.CENTER);

        JButton cancelBtn = new JButton("Cancel");
        cancelBtn.setContentAreaFilled(false);
        cancelBtn.setBorderPainted(false);
        cancelBtn.setForeground(ClockApp.SYSTEM_ORANGE);
        cancelBtn.setFont(new Font("Helvetica Neue", Font.PLAIN, 16));
        cancelBtn.addActionListener(e -> dialog.dispose());
        headerPanel.add(cancelBtn, BorderLayout.EAST);

        JPanel searchPanel = new JPanel(new BorderLayout());
        searchPanel.setBackground(ClockApp.SYSTEM_BACKGROUND);
        searchPanel.setBorder(new EmptyBorder(10, 15, 10, 15));
        
        JTextField searchField = new JTextField();
        searchField.setBackground(ClockApp.SECONDARY_BACKGROUND);
        searchField.setForeground(ClockApp.PRIMARY_TEXT);
        searchField.setCaretColor(ClockApp.SYSTEM_ORANGE);
        searchField.setFont(new Font("Helvetica Neue", Font.PLAIN, 16));
        searchField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ClockApp.SECONDARY_BACKGROUND, 8, true),
            new EmptyBorder(2, 5, 2, 5)
        ));
        
        searchField.setText("Search");
        searchField.setForeground(ClockApp.SECONDARY_TEXT);
        searchField.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                if (searchField.getText().equals("Search")) {
                    searchField.setText("");
                    searchField.setForeground(ClockApp.PRIMARY_TEXT);
                }
            }
            public void focusLost(FocusEvent e) {
                if (searchField.getText().isEmpty()) {
                    searchField.setForeground(ClockApp.SECONDARY_TEXT);
                    searchField.setText("Search");
                }
            }
        });
        
        searchPanel.add(searchField, BorderLayout.CENTER);

        JPanel topContainer = new JPanel(new BorderLayout());
        topContainer.add(headerPanel, BorderLayout.NORTH);
        topContainer.add(searchPanel, BorderLayout.SOUTH);
        dialog.add(topContainer, BorderLayout.NORTH);

        List<ClockEntry> allCities = new ArrayList<>();
        allCities.add(new ClockEntry("Auckland", "Pacific/Auckland"));
        allCities.add(new ClockEntry("Berlin", "Europe/Berlin"));
        allCities.add(new ClockEntry("Chicago", "America/Chicago"));
        allCities.add(new ClockEntry("Cupertino", "America/Los_Angeles"));
        allCities.add(new ClockEntry("Dubai", "Asia/Dubai"));
        allCities.add(new ClockEntry("Hong Kong", "Asia/Hong_Kong"));
        allCities.add(new ClockEntry("London", "Europe/London"));
        allCities.add(new ClockEntry("Los Angeles", "America/Los_Angeles"));
        allCities.add(new ClockEntry("New York", "America/New_York"));
        allCities.add(new ClockEntry("Paris", "Europe/Paris"));
        allCities.add(new ClockEntry("Seoul", "Asia/Seoul"));
        allCities.add(new ClockEntry("Shanghai", "Asia/Shanghai"));
        allCities.add(new ClockEntry("Singapore", "Asia/Singapore"));
        allCities.add(new ClockEntry("Sydney", "Australia/Sydney"));
        allCities.add(new ClockEntry("Tokyo", "Asia/Tokyo"));
        allCities.add(new ClockEntry("Toronto", "America/Toronto"));

        DefaultListModel<ClockEntry> listModel = new DefaultListModel<>();
        for (ClockEntry c : allCities) listModel.addElement(c);

        JList<ClockEntry> cityList = new JList<>(listModel);
        cityList.setBackground(ClockApp.SYSTEM_BACKGROUND);
        cityList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        
        cityList.setCellRenderer(new ListCellRenderer<ClockEntry>() {
            @Override
            public Component getListCellRendererComponent(JList<? extends ClockEntry> list, ClockEntry value, int index, boolean isSelected, boolean cellHasFocus) {
                JPanel row = new JPanel(new BorderLayout());
                row.setBackground(isSelected ? ClockApp.SECONDARY_BACKGROUND : ClockApp.SYSTEM_BACKGROUND);
                JLabel lbl = new JLabel(value.city);
                lbl.setForeground(ClockApp.PRIMARY_TEXT);
                lbl.setFont(new Font("Helvetica Neue", Font.PLAIN, 18));
                lbl.setBorder(new EmptyBorder(15, 20, 15, 20));
                row.add(lbl, BorderLayout.CENTER);
                JPanel separator = new JPanel();
                separator.setBackground(ClockApp.SECONDARY_BACKGROUND);
                separator.setPreferredSize(new Dimension(10, 1));
                row.add(separator, BorderLayout.SOUTH);
                return row;
            }
        });

        cityList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent evt) {
                if (evt.getClickCount() == 1) {
                    ClockEntry selected = cityList.getSelectedValue();
                    if (selected != null) {
                        clocks.add(selected);
                        renderClocks();
                        dialog.dispose();
                    }
                }
            }
        });

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filter(); }
            public void removeUpdate(DocumentEvent e) { filter(); }
            public void changedUpdate(DocumentEvent e) { filter(); }
            
            private void filter() {
                String filterText = searchField.getText().toLowerCase();
                if (filterText.equals("search")) return;
                listModel.clear();
                for (ClockEntry c : allCities) {
                    if (c.city.toLowerCase().contains(filterText) || filterText.isEmpty()) {
                        listModel.addElement(c);
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(cityList);
        scrollPane.setBorder(null);
        dialog.add(scrollPane, BorderLayout.CENTER);

        dialog.setVisible(true);
    }
}

// Alarms management screen
class AlarmPanel extends JPanel {
    private JPanel listPanel;
    private List<AlarmEntry> alarms = new ArrayList<>();
    private boolean editMode = false;
    private JButton editBtn;

    static class AlarmEntry {
        String time; String ampm; String label; boolean active;
        AlarmEntry(String t, String a, String l, boolean act) {
            this.time = t; this.ampm = a; this.label = l; this.active = act;
        }
    }

    public AlarmPanel(ClockFrame parentFrame) {
        setBackground(ClockApp.SYSTEM_BACKGROUND);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(20, 20, 0, 20));

        alarms.add(new AlarmEntry("7:00", "AM", "Wake Up", true));
        alarms.add(new AlarmEntry("8:30", "AM", "Morning Standup", false));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setBackground(ClockApp.SYSTEM_BACKGROUND);
        
        JPanel leftTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftTop.setBackground(ClockApp.SYSTEM_BACKGROUND);
        
        JButton backBtn = createHeaderButton("‹ Home");
        backBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            parentFrame.switchTo("Home");
        });
        leftTop.add(backBtn);
        leftTop.add(Box.createHorizontalStrut(20));
        
        editBtn = createHeaderButton("Edit");
        editBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            editMode = !editMode;
            editBtn.setText(editMode ? "Done" : "Edit");
            renderAlarms();
        });
        leftTop.add(editBtn);

        JButton addBtn = createHeaderButton("+");
        addBtn.setFont(new Font("Helvetica Neue", Font.PLAIN, 32));
        addBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            showAddAlarmDialog();
        });

        topRow.add(leftTop, BorderLayout.WEST);
        topRow.add(addBtn, BorderLayout.EAST);

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setBackground(ClockApp.SYSTEM_BACKGROUND);
        titleRow.setBorder(new EmptyBorder(10, 0, 20, 0));
        JLabel title = new JLabel("Alarms");
        title.setFont(ClockApp.FONT_TITLE);
        title.setForeground(ClockApp.PRIMARY_TEXT);
        titleRow.add(title, BorderLayout.WEST);

        JPanel headerWrapper = new JPanel(new BorderLayout());
        headerWrapper.setBackground(ClockApp.SYSTEM_BACKGROUND);
        headerWrapper.add(topRow, BorderLayout.NORTH);
        headerWrapper.add(titleRow, BorderLayout.SOUTH);
        add(headerWrapper, BorderLayout.NORTH);

        listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(ClockApp.SYSTEM_BACKGROUND);
        
        JScrollPane scrollPane = new JScrollPane(listPanel);
        scrollPane.setBorder(null);
        scrollPane.setBackground(ClockApp.SYSTEM_BACKGROUND);
        add(scrollPane, BorderLayout.CENTER);

        renderAlarms();
    }

    private JButton createHeaderButton(String text) {
        JButton btn = new JButton(text);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setForeground(ClockApp.SYSTEM_ORANGE);
        btn.setFont(new Font("Helvetica Neue", Font.PLAIN, 18));
        return btn;
    }

    private void renderAlarms() {
        listPanel.removeAll();
        for (int i = 0; i < alarms.size(); i++) {
            listPanel.add(createAlarmRow(alarms.get(i), i));
        }
        listPanel.revalidate();
        listPanel.repaint();
    }

    private JPanel createAlarmRow(AlarmEntry alarm, int index) {
        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(ClockApp.SYSTEM_BACKGROUND);
        row.setBorder(new EmptyBorder(15, 0, 15, 0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        JPanel leftContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftContainer.setBackground(ClockApp.SYSTEM_BACKGROUND);

        if (editMode) {
            JButton delBtn = new JButton("⊖");
            delBtn.setForeground(ClockApp.BTN_STOP_FG);
            delBtn.setFont(new Font("SansSerif", Font.BOLD, 22));
            delBtn.setContentAreaFilled(false);
            delBtn.setBorderPainted(false);
            delBtn.setFocusPainted(false);
            delBtn.addActionListener(e -> {
                SoundUtils.playSoftClick();
                alarms.remove(index);
                renderAlarms();
            });
            leftContainer.add(delBtn);
        }

        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setBackground(ClockApp.SYSTEM_BACKGROUND);
        textPanel.setBorder(new EmptyBorder(0, editMode ? 5 : 0, 0, 0));

        JPanel timeWrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        timeWrapper.setBackground(ClockApp.SYSTEM_BACKGROUND);
        
        JLabel timeLbl = new JLabel(alarm.time);
        timeLbl.setFont(new Font("Helvetica Neue", Font.PLAIN, 50));
        timeLbl.setForeground(alarm.active ? ClockApp.PRIMARY_TEXT : ClockApp.SECONDARY_TEXT);
        
        JLabel ampmLbl = new JLabel(" " + alarm.ampm);
        ampmLbl.setFont(new Font("Helvetica Neue", Font.PLAIN, 24));
        ampmLbl.setForeground(alarm.active ? ClockApp.PRIMARY_TEXT : ClockApp.SECONDARY_TEXT);
        
        timeWrapper.add(timeLbl);
        timeWrapper.add(ampmLbl);

        JLabel descLbl = new JLabel("Alarm, " + alarm.label);
        descLbl.setFont(ClockApp.FONT_SUBTITLE);
        descLbl.setForeground(ClockApp.SECONDARY_TEXT);

        textPanel.add(timeWrapper);
        textPanel.add(descLbl);
        leftContainer.add(textPanel);

        row.add(leftContainer, BorderLayout.WEST);

        if (!editMode) {
            JButton toggleBtn = new JButton(alarm.active ? "● ON" : "○ OFF");
            toggleBtn.setContentAreaFilled(false);
            toggleBtn.setBorderPainted(false);
            toggleBtn.setFocusPainted(false);
            toggleBtn.setFont(new Font("Helvetica Neue", Font.BOLD, 14));
            toggleBtn.setForeground(alarm.active ? ClockApp.BTN_START_FG : ClockApp.SECONDARY_TEXT);

            toggleBtn.addActionListener(e -> {
                SoundUtils.playSoftClick();
                alarm.active = !alarm.active;
                renderAlarms();
            });
            row.add(toggleBtn, BorderLayout.EAST);
        }
        
        JPanel separator = new JPanel();
        separator.setBackground(ClockApp.SECONDARY_BACKGROUND);
        separator.setPreferredSize(new Dimension(0, 1));
        row.add(separator, BorderLayout.SOUTH);

        return row;
    }

    private void showAddAlarmDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Set time", true);
        dialog.setSize(380, 360);
        dialog.setLocationRelativeTo(this);
        
        Color surfaceColor = new Color(36, 36, 36); 
        Color primaryColor = new Color(168, 199, 250); 
        Color onPrimaryColor = new Color(6, 46, 111);
        Color fieldBg = new Color(50, 50, 50);
        Color textColor = new Color(227, 227, 227);
        
        dialog.getContentPane().setBackground(surfaceColor);
        dialog.setLayout(new BorderLayout());

        JLabel titleLbl = new JLabel("Set time");
        titleLbl.setFont(new Font("SansSerif", Font.PLAIN, 15));
        titleLbl.setForeground(textColor);
        titleLbl.setBorder(new EmptyBorder(24, 24, 0, 20));
        dialog.add(titleLbl, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new GridBagLayout());
        centerPanel.setBackground(surfaceColor);
        
        Font timeFont = new Font("SansSerif", Font.BOLD, 48); 
        
        String[] hours = new String[12];
        for (int i = 0; i < 12; i++) hours[i] = String.valueOf(i + 1);
        NumberSpinnerWheel hSpinner = new NumberSpinnerWheel(hours, timeFont, fieldBg, textColor, primaryColor);
        
        JLabel colon = new JLabel(":");
        colon.setFont(timeFont);
        colon.setForeground(textColor);
        colon.setBorder(new EmptyBorder(0, 5, 0, 5));
        
        String[] mins = new String[60];
        for (int i = 0; i < 60; i++) mins[i] = String.format("%02d", i);
        NumberSpinnerWheel mSpinner = new NumberSpinnerWheel(mins, timeFont, fieldBg, textColor, primaryColor);

        JPanel ampmPanel = new JPanel(new GridLayout(2, 1));
        ampmPanel.setBackground(fieldBg);
        ampmPanel.setBorder(BorderFactory.createLineBorder(new Color(70, 70, 70), 1));
        
        JToggleButton amBtn = new JToggleButton("AM", true);
        JToggleButton pmBtn = new JToggleButton("PM", false);
        ButtonGroup bg = new ButtonGroup();
        bg.add(amBtn); bg.add(pmBtn);
        
        styleMaterialToggle(amBtn, primaryColor, onPrimaryColor, textColor, fieldBg);
        styleMaterialToggle(pmBtn, primaryColor, onPrimaryColor, textColor, fieldBg);
        
        ampmPanel.add(amBtn);
        ampmPanel.add(pmBtn);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 5, 10, 5);
        gbc.gridx = 0; gbc.gridy = 0; centerPanel.add(hSpinner, gbc);
        gbc.gridx = 1; gbc.gridy = 0; centerPanel.add(colon, gbc);
        gbc.gridx = 2; gbc.gridy = 0; centerPanel.add(mSpinner, gbc);
        gbc.gridx = 3; gbc.gridy = 0; centerPanel.add(ampmPanel, gbc);

        JPanel labelPanel = new JPanel(new BorderLayout());
        labelPanel.setBackground(surfaceColor);
        labelPanel.setBorder(new EmptyBorder(10, 24, 10, 24));
        
        JLabel iconLbl = new JLabel("Label: ");
        iconLbl.setFont(new Font("SansSerif", Font.PLAIN, 16));
        iconLbl.setForeground(textColor);
        
        JTextField labelField = new JTextField("Alarm");
        labelField.setBackground(surfaceColor);
        labelField.setForeground(textColor);
        labelField.setCaretColor(primaryColor);
        labelField.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, primaryColor));
        labelField.setFont(new Font("SansSerif", Font.PLAIN, 16));
        
        labelPanel.add(iconLbl, BorderLayout.WEST);
        labelPanel.add(labelField, BorderLayout.CENTER);
        
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 4; gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(20, 5, 10, 5);
        centerPanel.add(labelPanel, gbc);

        dialog.add(centerPanel, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        actionPanel.setBackground(surfaceColor);
        
        JButton cancelBtn = new JButton("Cancel");
        styleMaterialActionBtn(cancelBtn, primaryColor);
        cancelBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            dialog.dispose();
        });
        
        JButton okBtn = new JButton("OK");
        styleMaterialActionBtn(okBtn, primaryColor);
        okBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            String h = hSpinner.getSelectedValue();
            String m = mSpinner.getSelectedValue();
            String ampmStr = amBtn.isSelected() ? "AM" : "PM";
            alarms.add(new AlarmEntry(h + ":" + m, ampmStr, labelField.getText(), true));
            renderAlarms();
            dialog.dispose();
        });
        
        actionPanel.add(cancelBtn);
        actionPanel.add(okBtn);
        dialog.add(actionPanel, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private void styleMaterialToggle(JToggleButton btn, Color activeBg, Color activeFg, Color inactiveFg, Color inactiveBg) {
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btn.setOpaque(true);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setBorder(new EmptyBorder(12, 16, 12, 16));
        
        btn.addItemListener(e -> {
            SoundUtils.playSoftClick();
            if (btn.isSelected()) {
                btn.setBackground(activeBg);
                btn.setForeground(activeFg);
            } else {
                btn.setBackground(inactiveBg);
                btn.setForeground(inactiveFg);
            }
        });
        
        if (btn.isSelected()) {
            btn.setBackground(activeBg);
            btn.setForeground(activeFg);
        } else {
            btn.setBackground(inactiveBg);
            btn.setForeground(inactiveFg);
        }
    }

    private void styleMaterialActionBtn(JButton btn, Color fg) {
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setForeground(fg);
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
    }
}

// Stopwatch with precision timing
class StopwatchPanel extends JPanel {
    private JLabel timeDisplay;
    private RoundButton startStopBtn;
    private RoundButton lapResetBtn;
    private JPanel lapListPanel;
    
    private Timer timer;
    private long startTime;
    private long elapsedTime = 0;
    private boolean isRunning = false;

    private int lapCount = 0;
    private long lastLapTime = 0;

    public StopwatchPanel(ClockFrame parentFrame) {
        setBackground(ClockApp.SYSTEM_BACKGROUND);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel headerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        headerRow.setBackground(ClockApp.SYSTEM_BACKGROUND);
        JButton backBtn = new JButton("‹ Home");
        backBtn.setContentAreaFilled(false);
        backBtn.setBorderPainted(false);
        backBtn.setFocusPainted(false);
        backBtn.setForeground(ClockApp.SYSTEM_ORANGE);
        backBtn.setFont(new Font("Helvetica Neue", Font.PLAIN, 18));
        backBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            parentFrame.switchTo("Home");
        });
        headerRow.add(backBtn);

        JPanel topContainer = new JPanel(new BorderLayout());
        topContainer.setBackground(ClockApp.SYSTEM_BACKGROUND);
        topContainer.add(headerRow, BorderLayout.NORTH);

        JPanel topHalf = new JPanel(new BorderLayout());
        topHalf.setBackground(ClockApp.SYSTEM_BACKGROUND);

        timeDisplay = new JLabel("00:00.00", SwingConstants.CENTER);
        timeDisplay.setFont(ClockApp.FONT_LARGE);
        timeDisplay.setForeground(ClockApp.PRIMARY_TEXT);
        timeDisplay.setBorder(new EmptyBorder(20, 0, 0, 0));
        topHalf.add(timeDisplay, BorderLayout.NORTH);

        JPanel controls = new JPanel(new BorderLayout());
        controls.setBackground(ClockApp.SYSTEM_BACKGROUND);
        controls.setBorder(new EmptyBorder(60, 20, 40, 20));

        lapResetBtn = new RoundButton("Lap", ClockApp.BTN_DEFAULT_BG, ClockApp.BTN_DEFAULT_FG);
        startStopBtn = new RoundButton("Start", ClockApp.BTN_START_BG, ClockApp.BTN_START_FG);

        lapResetBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            handleLapReset();
        });
        startStopBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            handleStartStop();
        });

        controls.add(lapResetBtn, BorderLayout.WEST);
        controls.add(startStopBtn, BorderLayout.EAST);

        topHalf.add(controls, BorderLayout.CENTER);
        topContainer.add(topHalf, BorderLayout.CENTER);
        add(topContainer, BorderLayout.NORTH);

        lapListPanel = new JPanel();
        lapListPanel.setLayout(new BoxLayout(lapListPanel, BoxLayout.Y_AXIS));
        lapListPanel.setBackground(ClockApp.SYSTEM_BACKGROUND);
        
        JScrollPane scrollPane = new JScrollPane(lapListPanel);
        scrollPane.setBorder(null);
        scrollPane.setBackground(ClockApp.SYSTEM_BACKGROUND);
        scrollPane.getViewport().setBackground(ClockApp.SYSTEM_BACKGROUND);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        
        add(scrollPane, BorderLayout.CENTER);

        timer = new Timer(10, e -> updateDisplay());
    }

    private void handleStartStop() {
        if (isRunning) {
            timer.stop();
            elapsedTime = System.currentTimeMillis() - startTime;
            isRunning = false;
            startStopBtn.setText("Start");
            startStopBtn.setColors(ClockApp.BTN_START_BG, ClockApp.BTN_START_FG);
            lapResetBtn.setText("Reset");
        } else {
            startTime = System.currentTimeMillis() - elapsedTime;
            timer.start();
            isRunning = true;
            startStopBtn.setText("Stop");
            startStopBtn.setColors(ClockApp.BTN_STOP_BG, ClockApp.BTN_STOP_FG);
            lapResetBtn.setText("Lap");
        }
    }

    private void handleLapReset() {
        if (!isRunning && elapsedTime > 0) {
            elapsedTime = 0;
            lapCount = 0;
            lastLapTime = 0;
            lapListPanel.removeAll();
            lapListPanel.revalidate();
            lapListPanel.repaint();
            updateDisplay();
            lapResetBtn.setText("Lap");
        } else if (isRunning) {
            long currentElapsed = System.currentTimeMillis() - startTime;
            long lapDuration = currentElapsed - lastLapTime;
            lastLapTime = currentElapsed;
            lapCount++;
            addLapRow(lapCount, lapDuration);
        }
    }

    private void addLapRow(int lapNum, long duration) {
        JPanel container = new JPanel(new BorderLayout());
        container.setBackground(ClockApp.SYSTEM_BACKGROUND);
        container.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        container.setBorder(new EmptyBorder(10, 5, 10, 5));

        JLabel lblLap = new JLabel("Lap " + lapNum);
        lblLap.setForeground(ClockApp.PRIMARY_TEXT);
        lblLap.setFont(new Font("Helvetica Neue", Font.PLAIN, 18));

        JLabel lblTime = new JLabel(formatTime(duration));
        lblTime.setForeground(ClockApp.PRIMARY_TEXT);
        lblTime.setFont(new Font("Helvetica Neue", Font.PLAIN, 18));
        
        container.add(lblLap, BorderLayout.WEST);
        container.add(lblTime, BorderLayout.EAST);
        
        JPanel separator = new JPanel();
        separator.setBackground(ClockApp.SECONDARY_BACKGROUND);
        separator.setPreferredSize(new Dimension(0, 1));
        container.add(separator, BorderLayout.SOUTH);

        lapListPanel.add(container, 0); 
        lapListPanel.revalidate();
        lapListPanel.repaint();
    }

    private void updateDisplay() {
        long currentElapsed = isRunning ? System.currentTimeMillis() - startTime : elapsedTime;
        timeDisplay.setText(formatTime(currentElapsed));
    }
    
    private String formatTime(long millisElapsed) {
        long millis = (millisElapsed % 1000) / 10;
        long seconds = (millisElapsed / 1000) % 60;
        long minutes = (millisElapsed / 60000) % 60;
        return String.format("%02d:%02d.%02d", minutes, seconds, millis);
    }
}

// Countdown timer screen
class TimerPanel extends JPanel {
    private CardLayout cardLayout;
    private JPanel centerPanel, setupPanel;
    private CircularProgress progressCircle;
    
    private RoundButton startPauseBtn, cancelBtn;
    private NumberSpinnerWheel hWheel, mWheel, sWheel;
    
    private Timer timer;
    private long totalDurationMs, remainingMs, endTime;
    private boolean isRunning = false;
    
    public TimerPanel(ClockFrame parentFrame) {
        setBackground(ClockApp.SYSTEM_BACKGROUND);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel headerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        headerRow.setBackground(ClockApp.SYSTEM_BACKGROUND);
        JButton backBtn = new JButton("‹ Home");
        backBtn.setContentAreaFilled(false);
        backBtn.setBorderPainted(false);
        backBtn.setFocusPainted(false);
        backBtn.setForeground(ClockApp.SYSTEM_ORANGE);
        backBtn.setFont(new Font("Helvetica Neue", Font.PLAIN, 18));
        backBtn.addActionListener(e -> {
            SoundUtils.playSoftClick();
            parentFrame.switchTo("Home");
        });
        headerRow.add(backBtn);
        add(headerRow, BorderLayout.NORTH);

        setupPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 100));
        setupPanel.setBackground(ClockApp.SYSTEM_BACKGROUND);
        
        Font wheelFont = new Font("Helvetica Neue", Font.PLAIN, 46);
        Color wheelBg = ClockApp.SECONDARY_BACKGROUND;
        Color wheelFg = ClockApp.SECONDARY_TEXT;
        Color wheelSel = ClockApp.SYSTEM_ORANGE;
        
        String[] hours = new String[24]; for(int i=0; i<24; i++) hours[i] = String.valueOf(i);
        String[] mins = new String[60]; for(int i=0; i<60; i++) mins[i] = String.valueOf(i);
        
        hWheel = new NumberSpinnerWheel(hours, wheelFont, wheelBg, wheelFg, wheelSel);
        hWheel.setPreferredSize(new Dimension(100, 300));
        mWheel = new NumberSpinnerWheel(mins, wheelFont, wheelBg, wheelFg, wheelSel);
        mWheel.setPreferredSize(new Dimension(100, 300));
        sWheel = new NumberSpinnerWheel(mins, wheelFont, wheelBg, wheelFg, wheelSel);
        sWheel.setPreferredSize(new Dimension(100, 300));
        
        setupPanel.add(createWheelWithLabel(hWheel, "hours"));
        setupPanel.add(createWheelWithLabel(mWheel, "min"));
        setupPanel.add(createWheelWithLabel(sWheel, "sec"));

        progressCircle = new CircularProgress();
        
        cardLayout = new CardLayout();
        centerPanel = new JPanel(cardLayout);
        centerPanel.setBackground(ClockApp.SYSTEM_BACKGROUND);
        centerPanel.add(setupPanel, "setup");
        centerPanel.add(progressCircle, "countdown");
        
        add(centerPanel, BorderLayout.CENTER);
        
        JPanel controls = new JPanel(new BorderLayout());
        controls.setBackground(ClockApp.SYSTEM_BACKGROUND);
        controls.setBorder(new EmptyBorder(40, 40, 40, 40));
        
        cancelBtn = new RoundButton("Cancel", ClockApp.BTN_DEFAULT_BG, ClockApp.SECONDARY_TEXT);
        startPauseBtn = new RoundButton("Start", ClockApp.BTN_START_BG, ClockApp.BTN_START_FG);
        
        cancelBtn.addActionListener(e -> handleCancel());
        startPauseBtn.addActionListener(e -> handleStartPause());
        
        controls.add(cancelBtn, BorderLayout.WEST);
        controls.add(startPauseBtn, BorderLayout.EAST);
        add(controls, BorderLayout.SOUTH);
        
        timer = new Timer(16, e -> updateTick());
    }
    
    private JPanel createWheelWithLabel(NumberSpinnerWheel wheel, String label) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setBackground(ClockApp.SYSTEM_BACKGROUND);
        p.add(wheel, BorderLayout.CENTER);
        JLabel l = new JLabel(label, SwingConstants.LEFT);
        l.setForeground(ClockApp.PRIMARY_TEXT);
        l.setFont(new Font("Helvetica Neue", Font.BOLD, 20));
        p.add(l, BorderLayout.EAST);
        return p;
    }

    private void handleStartPause() {
        SoundUtils.playSoftClick();
        if (!isRunning && remainingMs == 0) {
            long h = Long.parseLong(hWheel.getSelectedValue());
            long m = Long.parseLong(mWheel.getSelectedValue());
            long s = Long.parseLong(sWheel.getSelectedValue());
            totalDurationMs = (h * 3600 + m * 60 + s) * 1000;
            
            if (totalDurationMs == 0) return; 
            
            remainingMs = totalDurationMs;
            endTime = System.currentTimeMillis() + remainingMs;
            isRunning = true;
            timer.start();
            
            cardLayout.show(centerPanel, "countdown");
            updateProgressUI();
            
            startPauseBtn.setText("Pause");
            startPauseBtn.setColors(ClockApp.BTN_DEFAULT_BG, ClockApp.SYSTEM_ORANGE);
            cancelBtn.setColors(ClockApp.BTN_DEFAULT_BG, ClockApp.BTN_DEFAULT_FG);
        } else if (isRunning) {
            isRunning = false;
            timer.stop();
            remainingMs = endTime - System.currentTimeMillis();
            
            startPauseBtn.setText("Resume");
            startPauseBtn.setColors(ClockApp.BTN_START_BG, ClockApp.BTN_START_FG);
        } else {
            isRunning = true;
            endTime = System.currentTimeMillis() + remainingMs;
            timer.start();
            
            startPauseBtn.setText("Pause");
            startPauseBtn.setColors(ClockApp.BTN_DEFAULT_BG, ClockApp.SYSTEM_ORANGE);
        }
    }
    
    private void handleCancel() {
        if (remainingMs == 0) return;
        SoundUtils.playSoftClick();
        isRunning = false;
        timer.stop();
        remainingMs = 0;
        totalDurationMs = 0;
        
        cardLayout.show(centerPanel, "setup");
        startPauseBtn.setText("Start");
        startPauseBtn.setColors(ClockApp.BTN_START_BG, ClockApp.BTN_START_FG);
        cancelBtn.setColors(ClockApp.BTN_DEFAULT_BG, ClockApp.SECONDARY_TEXT);
    }
    
    private void updateTick() {
        remainingMs = endTime - System.currentTimeMillis();
        if (remainingMs <= 0) {
            remainingMs = 0;
            handleCancel();
            SoundUtils.playAlarmRing();
        } else {
            updateProgressUI();
        }
    }
    
    private void updateProgressUI() {
        float p = (float)remainingMs / totalDurationMs;
        long secs = (remainingMs / 1000) % 60;
        long mins = (remainingMs / 60000) % 60;
        long hrs = (remainingMs / 3600000);
        
        String text;
        if (hrs > 0) {
            text = String.format("%d:%02d:%02d", hrs, mins, secs);
        } else {
            text = String.format("%02d:%02d", mins, secs);
        }
        progressCircle.updateProgress(p, text);
    }
}

// Custom ring to show timer progress
class CircularProgress extends JPanel {
    private float progress = 1.0f;
    private String timeText = "00:00.00";

    public CircularProgress() { setOpaque(false); }

    public void updateProgress(float p, String text) {
        this.progress = p;
        this.timeText = text;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        int size = Math.min(getWidth(), getHeight()) - 80;
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2;

        g2.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ClockApp.SECONDARY_BACKGROUND);
        g2.drawArc(x, y, size, size, 0, 360);

        g2.setColor(ClockApp.SYSTEM_ORANGE);
        int angle = (int)(-360 * progress); 
        g2.drawArc(x, y, size, size, 90, angle);

        g2.setColor(ClockApp.PRIMARY_TEXT);
        g2.setFont(ClockApp.FONT_LARGE);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(timeText, x + size/2 - fm.stringWidth(timeText)/2, y + size/2 + fm.getAscent()/3);
        
        g2.dispose();
    }
}

// Scrollable number wheel
class NumberSpinnerWheel extends JPanel {
    private JList<String> list;
    private JScrollPane scrollPane;
    private String[] values;

    public NumberSpinnerWheel(String[] values, Font font, Color bg, Color fg, Color selectionColor) {
        this.values = values;
        setLayout(new BorderLayout());
        setBackground(bg);
        setPreferredSize(new Dimension(80, 100)); 
        setBorder(BorderFactory.createLineBorder(bg.darker(), 2, true));

        DefaultListModel<String> model = new DefaultListModel<>();
        for (String v : values) model.addElement(v);

        list = new JList<>(model);
        list.setFont(font);
        list.setBackground(bg);
        list.setForeground(fg);
        list.setSelectionBackground(bg); 
        list.setSelectionForeground(selectionColor);
        
        DefaultListCellRenderer renderer = (DefaultListCellRenderer) list.getCellRenderer();
        renderer.setHorizontalAlignment(SwingConstants.CENTER);
        list.setCellRenderer(renderer);

        list.setSelectedIndex(0);

        scrollPane = new JScrollPane(list);
        scrollPane.setBorder(null);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setWheelScrollingEnabled(false);
        
        MouseWheelListener wheelListener = e -> {
            int rotation = e.getWheelRotation();
            int currentIndex = list.getSelectedIndex();
            int newIndex = currentIndex + rotation;
            
            if (newIndex < 0) newIndex = 0;
            if (newIndex >= values.length) newIndex = values.length - 1;
            
            if (currentIndex != newIndex) {
                list.setSelectedIndex(newIndex);
                list.ensureIndexIsVisible(Math.min(values.length - 1, newIndex + 1));
                list.ensureIndexIsVisible(Math.max(0, newIndex - 1));
            }
        };
        
        list.addMouseWheelListener(wheelListener);
        scrollPane.addMouseWheelListener(wheelListener);

        add(scrollPane, BorderLayout.CENTER);
    }

    public String getSelectedValue() {
        return list.getSelectedValue() != null ? list.getSelectedValue() : values[0];
    }
}

// Custom styled round button
class RoundButton extends JButton {
    private Color bg;
    private Color fg;
    private final int DIAMETER = 85;

    public RoundButton(String text, Color bg, Color fg) {
        super(text);
        this.bg = bg;
        this.fg = fg;
        setPreferredSize(new Dimension(DIAMETER, DIAMETER));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setFont(new Font("Helvetica Neue", Font.PLAIN, 18));
        setForeground(fg);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    public void setColors(Color bg, Color fg) {
        this.bg = bg;
        this.fg = fg;
        setForeground(fg);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        if (getModel().isArmed()) {
            g2.setColor(bg.darker());
        } else {
            g2.setColor(bg);
        }
        
        g2.fill(new Ellipse2D.Double(0, 0, DIAMETER, DIAMETER));
        
        g2.setColor(ClockApp.SYSTEM_BACKGROUND);
        g2.setStroke(new BasicStroke(3));
        g2.draw(new Ellipse2D.Double(3, 3, DIAMETER - 6, DIAMETER - 6));
        
        super.paintComponent(g);
        g2.dispose();
    }
}

// Audio Engine for playing external .wav files
class SoundUtils {
    
    public static void playSoftClick() {
        playSound("xbox_click.wav");
    }

    public static void playAlarmRing() {
        playSound("xbox_alarm.wav");
    }

    private static void playSound(String fileName) {
        new Thread(() -> {
            try {
                File soundFile = new File(fileName);
                if (soundFile.exists()) {
                    AudioInputStream audioIn = AudioSystem.getAudioInputStream(soundFile);
                    Clip clip = AudioSystem.getClip();
                    clip.open(audioIn);
                    clip.start();
                    
                    Thread.sleep(clip.getMicrosecondLength() / 1000); 
                } else {
                    System.out.println("Could not find audio file: " + fileName + ". Please add it to your folder.");
                }
            } catch (Exception e) {
                System.out.println("Error playing sound: " + e.getMessage());
            }
        }).start();
    }
}
