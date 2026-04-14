import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * TypeStorm — Typing Speed Game
 * A neon-terminal styled falling-words game for Java Swing.
 * Words fall from the top; type them before they hit the ground.
 *
 * Compile:  javac TypeStorm.java
 * Run:      java TypeStorm
 */
public class TypeStorm {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(GameFrame::new);
    }
}

// ═══════════════════════════════════════════════════════════════
//  WORD BANK
// ═══════════════════════════════════════════════════════════════
class WordBank {
    // TIER 1 — short skills, tools, traits (4-6 chars)
    static final String[] TIER1 = {
            // Languages & core
            "java","python","sql","aws","git","linux","bash","html","css","json",
            // Traits recruiters love
            "agile","lean","clean","sharp","smart","quick","hire","drive","focus","build",
            // DevOps short
            "ci","cd","iac","vpc","eks","ecr","sqs","rds","sns","ssm"
    };
    // TIER 2 — medium skills, frameworks, practices (6-10 chars)
    static final String[] TIER2 = {
            // Languages & frameworks
            "python","django","fastapi","pandas","numpy","pyspark","java","spring","maven","gradle",
            // Databases
            "mongodb","dynamodb","postgres","mysql","redis","nosql","graphql","jdbc","hibernate",
            // DevOps & cloud
            "docker","jenkins","ansible","terraform","kubectl","grafana","kibana","datadog",
            // Practices & soft skills
            "scrum","kanban","devops","testing","logging","deploy","refactor","review","mentor","deliver"
    };
    // TIER 3 — impressive long keywords (11+ chars)
    static final String[] TIER3 = {
            // Architecture & design
            "microservices","eventdriven","cloudnative","serverless","infrastructure",
            // Hiring buzzwords
            "problemsolver","teamplayer","selfmotivated","fastlearner","resultsfocused",
            // Tech deep cuts
            "elasticsearch","loadbalancing","autoscaling","continuousdelivery","observability",
            "containerization","versioncontrol","testdriven","pairprogramming","codereviewer"
    };

    static final Random RNG = new Random();

    static String getRandom(int level) {
        double r = RNG.nextDouble();
        if (level >= 8) {
            if (r < 0.20) return pick(TIER3);
            if (r < 0.60) return pick(TIER2);
            return pick(TIER1);
        }
        if (level >= 4) {
            if (r < 0.35) return pick(TIER2);
            return pick(TIER1);
        }
        return pick(TIER1);
    }

    static int getTier(String word) {
        for (String w : TIER3) if (w.equals(word)) return 3;
        for (String w : TIER2) if (w.equals(word)) return 2;
        return 1;
    }

    private static String pick(String[] arr) {
        return arr[RNG.nextInt(arr.length)];
    }
}

// ═══════════════════════════════════════════════════════════════
//  PARTICLE
// ═══════════════════════════════════════════════════════════════
class Particle {
    float x, y, vx, vy, life, size;
    Color color;

    Particle(float x, float y, Color color) {
        this.x = x; this.y = y;
        this.color = color;
        Random rng = new Random();
        this.vx = (float)(rng.nextGaussian() * 3.5);
        this.vy = (float)(rng.nextGaussian() * 3.5) - 2f;
        this.life = 1f;
        this.size = 2f + rng.nextFloat() * 4f;
    }

    void update() {
        x += vx; y += vy;
        vy += 0.15f;
        life -= 0.035f;
    }

    void draw(Graphics2D g) {
        if (life <= 0) return;
        float alpha = Math.max(0, life);
        Color c = new Color(color.getRed(), color.getGreen(), color.getBlue(), (int)(alpha * 220));
        g.setColor(c);
        g.fillRect((int)x, (int)y, (int)size, (int)size);
    }

    boolean isDead() { return life <= 0; }
}

// ═══════════════════════════════════════════════════════════════
//  WORD TOKEN
// ═══════════════════════════════════════════════════════════════
class WordToken {
    String word;
    int tier;
    float x, y;
    double speed;
    boolean matched = false;
    boolean dying   = false;
    float   dyingAlpha = 1f;

    // Tier colours
    static final Color[] TIER_COLOR = {
            new Color(126, 184, 212),   // tier 1 — steel blue
            new Color(0,   245, 255),   // tier 2 — cyan
            new Color(255, 45,  120),   // tier 3 — hot pink
    };
    static final Color MATCHED_COLOR = new Color(255, 215, 0); // gold

    WordToken(String word, float x, double speed) {
        this.word  = word;
        this.x     = x;
        this.y     = -30;
        this.speed = speed;
        this.tier  = WordBank.getTier(word);
    }

    void update(double dt) {
        if (dying) {
            dyingAlpha -= 0.08f;
        } else {
            y += (float)(speed * dt);
        }
    }

    void draw(Graphics2D g, Font font, FontMetrics fm) {
        if (dyingAlpha <= 0) return;

        Color base = matched ? MATCHED_COLOR : TIER_COLOR[tier - 1];

        // Background box
        int pw = fm.stringWidth(word) + 20;
        int ph = fm.getHeight() + 8;
        int px = (int)x - 10;
        int py = (int)y - fm.getAscent() - 4;

        // Glow effect — subtle only
        if (!dying) {
            int glowAlpha = (int)(15 * dyingAlpha);
            g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), glowAlpha));
            g.fillRoundRect(px - 2, py - 2, pw + 4, ph + 4, 6, 6);
        }

        // Box background
        int bgAlpha = (int)(18 * dyingAlpha);
        g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), bgAlpha));
        g.fillRoundRect(px, py, pw, ph, 4, 4);

        // Border
        int borderAlpha = (int)(matched ? 200 : 90) * (int)(dyingAlpha);
        borderAlpha = Math.min(255, Math.max(0, borderAlpha));
        g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), borderAlpha));
        g.setStroke(new BasicStroke(1f));
        g.drawRoundRect(px, py, pw, ph, 4, 4);

        // Text
        int textAlpha = (int)(220 * dyingAlpha);
        textAlpha = Math.min(255, Math.max(0, textAlpha));
        g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), textAlpha));
        g.setFont(font);
        g.drawString(word, (int)x, (int)y);
    }

    float getBottom(FontMetrics fm) {
        return y + fm.getDescent();
    }
}

// ═══════════════════════════════════════════════════════════════
//  GAME PANEL (main rendering + logic)
// ═══════════════════════════════════════════════════════════════
class GamePanel extends JPanel implements ActionListener {

    // ── Layout constants ──────────────────────────────────────
    static final int ARENA_TOP    = 160;   // y where arena starts
    static final int INPUT_HEIGHT = 60;
    static final int HUD_HEIGHT   = 100;

    // ── Game constants ────────────────────────────────────────
    static final int    LIVES_MAX      = 3;
    static final double WORD_GAP_START = 1600; // ms
    static final double WORD_GAP_MIN   = 550;
    static final double WORD_GAP_DEC   = 80;
    static final double BASE_SPEED     = 55;   // px/s
    static final double SPEED_INC      = 5;
    static final int    LEVEL_SCORE    = 180;

    // ── Colours ───────────────────────────────────────────────
    static final Color BG         = new Color(5,  7,  15);
    static final Color SURFACE    = new Color(11, 15, 30);
    static final Color BORDER     = new Color(26, 35, 64);
    static final Color CYAN       = new Color(0,  245,255);
    static final Color PINK       = new Color(255, 45,120);
    static final Color GOLD       = new Color(255,215,  0);
    static final Color GREEN      = new Color(57, 255, 20);
    static final Color DIM        = new Color(58,  74,107);
    static final Color TEXT       = new Color(200,216,240);

    // ── Fonts ─────────────────────────────────────────────────
    Font fontMono, fontHud, fontHudLg, fontHudSm, fontWord;

    // ── State ─────────────────────────────────────────────────
    enum State { START, PLAYING, GAMEOVER }
    State state = State.START;

    List<WordToken> words      = new CopyOnWriteArrayList<>();
    List<Particle>  particles  = new CopyOnWriteArrayList<>();

    int    lives, score, level, combo, wordCount;
    double totalTyped, totalCorrect, peakWpm;
    double spawnTimer, spawnGap;
    double wpmTimer; // accumulates time for wpm calculation
    int    wordsInWindow;
    long   lastTick;
    int    dangerY; // computed from panel height

    // ── Input field ───────────────────────────────────────────
    JTextField inputField;

    // ── Timer ─────────────────────────────────────────────────
    javax.swing.Timer ticker;

    // ── Grid scroll ───────────────────────────────────────────
    float gridOffset = 0;

    // ── Combo flash ───────────────────────────────────────────
    String comboText  = "";
    float  comboAlpha = 0;
    Color  comboColor = CYAN;

    // ── Shake ─────────────────────────────────────────────────
    int   shakeFrames = 0;
    float shakeX = 0, shakeY = 0;

    // ── Restart button bounds (for click detection) ───────────
    Rectangle restartBtnBounds = new Rectangle();
    Rectangle startBtnBounds   = new Rectangle();

    // ─────────────────────────────────────────────────────────
    GamePanel() {
        setBackground(BG);
        setPreferredSize(new Dimension(820, 900));
        setLayout(null);

        loadFonts();
        buildInputField();

        ticker = new javax.swing.Timer(16, this);
        ticker.start();

        // Mouse click — restart button on game over screen, start button on start screen
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (state == State.GAMEOVER && restartBtnBounds.contains(e.getPoint())) {
                    startGame();
                }
                if (state == State.START && startBtnBounds.contains(e.getPoint())) {
                    startGame();
                }
            }
        });
        setCursor(Cursor.getDefaultCursor());
    }

    void loadFonts() {
        // Fall back gracefully if system doesn't have these
        fontMono  = new Font("Courier New", Font.PLAIN, 15);
        fontHud   = new Font("Dialog",      Font.BOLD,  20);
        fontHudLg = new Font("Dialog",      Font.BOLD,  28);
        fontHudSm = new Font("Dialog",      Font.PLAIN, 10);
        fontWord  = new Font("Courier New", Font.BOLD,  16);
    }

    void buildInputField() {
        inputField = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SURFACE);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),6,6);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        inputField.setOpaque(false);
        inputField.setForeground(CYAN);
        inputField.setCaretColor(CYAN);
        inputField.setFont(new Font("Courier New", Font.PLAIN, 20));
        inputField.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)
        ));
        inputField.setEnabled(false);
        add(inputField);

        inputField.addKeyListener(new KeyAdapter() {
            @Override public void keyReleased(KeyEvent e) {
                if (state == State.PLAYING) onInput();
            }
        });
    }

    @Override public void doLayout() {
        super.doLayout();
        int W = getWidth();
        int H = getHeight();
        dangerY = H - INPUT_HEIGHT - 30 - 20;
        // Input field at bottom
        inputField.setBounds(20, H - INPUT_HEIGHT - 10, W - 40, INPUT_HEIGHT - 10);
    }

    // ── Game lifecycle ────────────────────────────────────────
    void startGame() {
        words.clear(); particles.clear();
        lives = LIVES_MAX; score = 0; level = 1; combo = 0;
        totalTyped = 0; totalCorrect = 0; peakWpm = 0; wordCount = 0;
        spawnTimer = 0; spawnGap = WORD_GAP_START;
        wpmTimer = 0; wordsInWindow = 0;
        comboAlpha = 0; shakeFrames = 0;
        inputField.setEnabled(true);
        inputField.setText("");
        // Use invokeLater to ensure focus is grabbed after UI settles
        SwingUtilities.invokeLater(() -> {
            inputField.requestFocusInWindow();
        });
        state = State.PLAYING;
        lastTick = System.nanoTime();
    }

    void gameOver() {
        state = State.GAMEOVER;
        inputField.setEnabled(false);
        words.forEach(w -> w.dying = true);
        // Scatter particles
        int cx = getWidth() / 2, cy = dangerY / 2;
        for (int i = 0; i < 60; i++)
            particles.add(new Particle(cx + (float)(Math.random()-0.5)*300, cy, PINK));
    }

    // ── Main tick ─────────────────────────────────────────────
    @Override public void actionPerformed(ActionEvent e) {
        long now = System.nanoTime();
        double dt = (now - lastTick) / 1_000_000_000.0;
        lastTick = now;
        dt = Math.min(dt, 0.05); // cap

        // Grid scroll
        gridOffset = (gridOffset + 1f) % 40f;

        if (state == State.PLAYING) {
            tick(dt);
        }

        // Particles always update
        particles.removeIf(p -> { p.update(); return p.isDead(); });

        // Dying words
        words.removeIf(w -> w.dying && w.dyingAlpha <= 0);
        final double dtFinal = dt;
        words.forEach(w -> { if (w.dying) w.update(dtFinal); });

        // Combo fade
        if (comboAlpha > 0) comboAlpha -= 0.025f;

        // Shake
        if (shakeFrames > 0) {
            shakeX = (float)(Math.random() - 0.5) * 8;
            shakeY = (float)(Math.random() - 0.5) * 6;
            shakeFrames--;
        } else { shakeX = 0; shakeY = 0; }

        repaint();
    }

    void tick(double dt) {
        // Spawn
        spawnTimer += dt * 1000;
        if (spawnTimer >= spawnGap) {
            spawnTimer = 0;
            spawnWord();
        }

        // Update words
        List<WordToken> fallen = new ArrayList<>();
        FontMetrics fm = getFontMetrics(fontWord);
        for (WordToken w : words) {
            if (!w.dying) {
                w.update(dt);
                if (w.getBottom(fm) >= dangerY) fallen.add(w);
            }
        }
        for (WordToken w : fallen) wordFallen(w);

        // WPM rolling window (10s)
        wpmTimer += dt;
        if (wpmTimer > 10.0) {
            wpmTimer -= 10.0;
            wordsInWindow = 0;
        }

        // Level up
        int newLevel = score / LEVEL_SCORE + 1;
        if (newLevel != level) {
            level = newLevel;
            spawnGap = Math.max(WORD_GAP_MIN, WORD_GAP_START - (level - 1) * WORD_GAP_DEC);
        }
    }

    void spawnWord() {
        int W = getWidth();
        String word  = WordBank.getRandom(level);
        double speed = BASE_SPEED + (level - 1) * SPEED_INC;
        FontMetrics fm = getFontMetrics(fontWord);
        int wordW = fm.stringWidth(word) + 24;
        float x = 20 + (float)(Math.random() * Math.max(10, W - wordW - 20));
        words.add(new WordToken(word, x, speed));
    }

    void wordFallen(WordToken token) {
        combo = 0;
        lives--;
        // Particles at danger line
        float bx = token.x + getFontMetrics(fontWord).stringWidth(token.word) / 2f;
        for (int i = 0; i < 28; i++)
            particles.add(new Particle(bx, dangerY, PINK));
        token.dying = true;
        shakeFrames = 12;
        if (lives <= 0) gameOver();
    }

    void onInput() {
        String typed = inputField.getText().trim().toLowerCase();
        if (typed.isEmpty()) return;

        for (WordToken token : words) {
            if (!token.dying && !token.matched && token.word.equals(typed)) {
                wordMatched(token);
                inputField.setText("");
                return;
            }
        }
    }

    void wordMatched(WordToken token) {
        totalCorrect++;
        totalTyped++;
        wordCount++;
        combo++;
        wordsInWindow++;

        // Score
        double comboMult = Math.min(5.0, 1.0 + (combo - 1) * 0.5);
        int points = (int)(token.tier * 10 * comboMult);
        score += points;

        // Peak WPM estimate
        double wpm = (wordsInWindow / Math.max(wpmTimer, 0.1)) * 60.0;
        if (wpm > peakWpm) peakWpm = wpm;

        // Particles
        FontMetrics fm = getFontMetrics(fontWord);
        float bx = token.x + fm.stringWidth(token.word) / 2f;
        float by = token.y - fm.getAscent() / 2f;
        Color[] cols = {new Color(126,184,212), CYAN, PINK};
        for (int i = 0; i < 20 + token.tier * 8; i++)
            particles.add(new Particle(bx, by, cols[token.tier - 1]));

        // Combo message
        if (combo >= 3) {
            String[] msgs = {"NICE!", "GREAT!", "AMAZING!", "UNSTOPPABLE!", "GODLIKE!"};
            int idx = Math.min(msgs.length - 1, (combo - 3) / 3);
            comboText  = msgs[idx];
            comboAlpha = 1f;
            comboColor = cols[token.tier - 1];
        }

        token.matched = true;
        token.dying   = true;
    }

    // ── Rendering ─────────────────────────────────────────────
    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D)g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,    RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int W = getWidth(), H = getHeight();

        // Apply shake
        g2.translate(shakeX, shakeY);

        // Background
        g2.setColor(BG);
        g2.fillRect(0, 0, W, H);

        drawGrid(g2, W, H);
        drawHUD(g2, W);
        drawArena(g2, W, H);
        drawInputArea(g2, W, H);

        if (state == State.START)    drawStartOverlay(g2, W, H);
        if (state == State.GAMEOVER) drawGameOverOverlay(g2, W, H);

        g2.dispose();
    }

    void drawGrid(Graphics2D g2, int W, int H) {
        g2.setColor(new Color(0, 245, 255, 8));
        g2.setStroke(new BasicStroke(1f));
        int step = 40;
        for (int x = 0; x < W + step; x += step)
            g2.drawLine(x, 0, x, H);
        for (int y = -(int)gridOffset; y < H + step; y += step)
            g2.drawLine(0, y, W, y);
    }

    void drawHUD(Graphics2D g2, int W) {
        int cols = 4, pad = 14;
        int cellW = (W - pad * (cols + 1)) / cols;
        int cellH = 80;
        int top   = 14;

        String[] labels  = {"SPEED", "ACCURACY", "SCORE", "LIVES"};
        String[] values  = {
                String.valueOf((int)(wordsInWindow / Math.max(wpmTimer, 0.1) * 60)),
                totalTyped > 0 ? (int)(totalCorrect / totalTyped * 100) + "%" : "100%",
                String.valueOf(score),
                "♥".repeat(Math.max(0,lives)) + "♡".repeat(Math.max(0, LIVES_MAX - lives))
        };
        String[] units   = {"WPM", "%", "PTS", "REMAINING"};
        Color[]  accents = {CYAN, GREEN, GOLD, PINK};

        for (int i = 0; i < cols; i++) {
            int cx = pad + i * (cellW + pad);

            // Surface
            g2.setColor(SURFACE);
            g2.fillRoundRect(cx, top, cellW, cellH, 6, 6);

            // Border
            g2.setColor(BORDER);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(cx, top, cellW, cellH, 6, 6);

            // Top accent bar
            g2.setColor(accents[i]);
            g2.fillRect(cx + 1, top + 1, cellW - 2, 3);

            // Label
            g2.setFont(fontHudSm);
            g2.setColor(DIM);
            g2.drawString(labels[i], cx + 10, top + 20);

            // Value — plain solid colour, no heavy glow so it stays readable
            g2.setFont(fontHudLg);
            g2.setColor(accents[i]);
            g2.drawString(values[i], cx + 10, top + 52);

            // Unit
            g2.setFont(fontHudSm);
            g2.setColor(DIM);
            g2.drawString(units[i], cx + 10, top + 70);
        }

        // Level badge
        g2.setFont(fontHudSm);
        g2.setColor(GOLD);
        String lvlTxt = "LVL " + String.format("%02d", level);
        int lw = g2.getFontMetrics().stringWidth(lvlTxt);
        g2.drawString(lvlTxt, W - lw - 16, top + 12);
    }

    void drawArena(Graphics2D g2, int W, int H) {
        int arenaH = dangerY - ARENA_TOP;

        // Arena box
        g2.setColor(SURFACE);
        g2.fillRect(0, ARENA_TOP, W, arenaH);

        // Top cyan glow
        GradientPaint topGlow = new GradientPaint(0, ARENA_TOP, new Color(0,245,255,18),
                0, ARENA_TOP + 80, new Color(0,245,255,0));
        g2.setPaint(topGlow);
        g2.fillRect(0, ARENA_TOP, W, 80);
        g2.setPaint(null);

        // Danger line
        g2.setColor(new Color(255, 45, 120, 60));
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                1f, new float[]{6,6}, 0));
        g2.drawLine(0, dangerY, W, dangerY);
        g2.setStroke(new BasicStroke(1f));

        // Danger label
        g2.setFont(fontHudSm);
        g2.setColor(new Color(255, 45, 120, 80));
        g2.drawString("DANGER ZONE", W - 120, dangerY - 5);

        // Particles
        for (Particle p : particles) p.draw(g2);

        // Words
        FontMetrics fm = g2.getFontMetrics(fontWord);
        for (WordToken w : words) {
            // Clip to arena
            Shape clip = g2.getClip();
            g2.setClip(0, ARENA_TOP, W, arenaH + 10);
            w.draw(g2, fontWord, fm);
            g2.setClip(clip);
        }

        // Combo flash
        if (comboAlpha > 0) {
            float a = comboAlpha;
            g2.setFont(new Font("Dialog", Font.BOLD, 44));
            FontMetrics cfm = g2.getFontMetrics();
            int cw = cfm.stringWidth(comboText);
            int cx = (W - cw) / 2;
            int cy = ARENA_TOP + arenaH / 2;
            Color cc = new Color(comboColor.getRed(), comboColor.getGreen(),
                    comboColor.getBlue(), (int)(a * 220));
            g2.setColor(cc);
            g2.drawString(comboText, cx, cy);
        }

        // Arena border
        g2.setColor(BORDER);
        g2.drawLine(0, ARENA_TOP, W, ARENA_TOP);
        g2.drawLine(0, dangerY, W, dangerY);
    }

    void drawInputArea(Graphics2D g2, int W, int H) {
        // Subtle bottom bar background
        g2.setColor(SURFACE);
        g2.fillRect(0, H - INPUT_HEIGHT - 20, W, INPUT_HEIGHT + 20);
        g2.setColor(BORDER);
        g2.drawLine(0, H - INPUT_HEIGHT - 20, W, H - INPUT_HEIGHT - 20);
    }

    void drawStartOverlay(Graphics2D g2, int W, int H) {
        // Semi-transparent fill over arena
        g2.setColor(new Color(5, 7, 15, 210));
        g2.fillRect(0, ARENA_TOP, W, dangerY - ARENA_TOP);

        int cy = (ARENA_TOP + dangerY) / 2;

        // Title
        g2.setFont(new Font("Dialog", Font.BOLD, 44));
        FontMetrics fm = g2.getFontMetrics();
        String title = "TYPESTORM";
        int tw = fm.stringWidth(title);
        drawGlow(g2, title, (W - tw) / 2, cy - 80, CYAN, g2.getFont());

        // Subtitle lines
        g2.setFont(fontHudSm);
        fm = g2.getFontMetrics();
        String sub1 = "WORDS FALL FROM ABOVE — TYPE THEM BEFORE THEY HIT THE GROUND";
        String sub2 = "PRESS  [ START ]  OR  HIT  ENTER  TO BEGIN";
        g2.setColor(DIM);
        g2.drawString(sub1, (W - fm.stringWidth(sub1)) / 2, cy - 26);
        g2.setColor(CYAN);
        g2.drawString(sub2, (W - fm.stringWidth(sub2)) / 2, cy - 6);

        // ── START button drawn on canvas ──────────────────────
        int btnW = 220, btnH = 46;
        int btnX = (W - btnW) / 2;
        int btnY = cy + 16;
        startBtnBounds.setBounds(btnX, btnY, btnW, btnH);

        Point mouse = getMousePosition();
        boolean hovered = mouse != null && startBtnBounds.contains(mouse);
        setCursor(hovered ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());

        if (hovered) {
            g2.setColor(CYAN);
            g2.fillRoundRect(btnX, btnY, btnW, btnH, 6, 6);
        } else {
            g2.setColor(BG);
            g2.fillRoundRect(btnX, btnY, btnW, btnH, 6, 6);
            g2.setColor(CYAN);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(btnX, btnY, btnW, btnH, 6, 6);
        }
        g2.setFont(new Font("Dialog", Font.BOLD, 15));
        FontMetrics bfm = g2.getFontMetrics();
        String btnTxt = "▶   START GAME";
        g2.setColor(hovered ? BG : CYAN);
        g2.drawString(btnTxt,
                btnX + (btnW - bfm.stringWidth(btnTxt)) / 2,
                btnY + (btnH + bfm.getAscent() - bfm.getDescent()) / 2);
    }

    void drawGameOverOverlay(Graphics2D g2, int W, int H) {
        g2.setColor(new Color(5, 7, 15, 215));
        g2.fillRect(0, ARENA_TOP, W, dangerY - ARENA_TOP);

        int cy = (ARENA_TOP + dangerY) / 2;

        // GAME OVER
        g2.setFont(new Font("Dialog", Font.BOLD, 40));
        FontMetrics fm = g2.getFontMetrics();
        String go = "GAME  OVER";
        drawGlow(g2, go, (W - fm.stringWidth(go)) / 2, cy - 100, PINK, g2.getFont());

        // Score
        g2.setFont(new Font("Dialog", Font.BOLD, 72));
        fm = g2.getFontMetrics();
        String sc = String.valueOf(score);
        drawGlow(g2, sc, (W - fm.stringWidth(sc)) / 2, cy - 20, GOLD, g2.getFont());

        // Stats
        int acc = totalTyped > 0 ? (int)(totalCorrect / totalTyped * 100) : 100;
        String[] statLabels = {"PEAK WPM", "ACCURACY", "WORDS TYPED"};
        String[] statVals   = {
                String.valueOf((int)peakWpm),
                acc + "%",
                String.valueOf(wordCount)
        };
        Color[] statColors  = {CYAN, GREEN, PINK};

        int statW = 160, statPad = 20;
        int totalW = statW * 3 + statPad * 2;
        int sx = (W - totalW) / 2;
        int sy = cy + 40;

        for (int i = 0; i < 3; i++) {
            int bx = sx + i * (statW + statPad);
            g2.setColor(SURFACE);
            g2.fillRoundRect(bx, sy, statW, 72, 6, 6);
            g2.setColor(BORDER);
            g2.drawRoundRect(bx, sy, statW, 72, 6, 6);

            g2.setFont(fontHudSm);
            g2.setColor(DIM);
            String lb = statLabels[i];
            g2.drawString(lb, bx + (statW - g2.getFontMetrics().stringWidth(lb)) / 2, sy + 18);

            g2.setFont(new Font("Dialog", Font.BOLD, 26));
            g2.setColor(statColors[i]);
            String vl = statVals[i];
            g2.drawString(vl, bx + (statW - g2.getFontMetrics().stringWidth(vl)) / 2, sy + 52);
        }

        // Restart hint + button
        g2.setFont(fontHudSm);
        g2.setColor(DIM);
        String hint = "— OR PRESS ENTER —";
        g2.drawString(hint, (W - g2.getFontMetrics().stringWidth(hint)) / 2, sy + 110);

        // Draw RESTART button
        int btnW = 200, btnH = 42;
        int btnX = (W - btnW) / 2;
        int btnY = sy + 120;
        restartBtnBounds.setBounds(btnX, btnY, btnW, btnH);

        // Check hover
        Point mouse = getMousePosition();
        boolean hovered = mouse != null && restartBtnBounds.contains(mouse);
        setCursor(hovered ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());

        if (hovered) {
            g2.setColor(CYAN);
            g2.fillRoundRect(btnX, btnY, btnW, btnH, 6, 6);
            g2.setColor(BG);
        } else {
            g2.setColor(BG);
            g2.fillRoundRect(btnX, btnY, btnW, btnH, 6, 6);
            g2.setColor(CYAN);
        }
        g2.setStroke(new BasicStroke(1.5f));
        g2.setColor(hovered ? BG : CYAN);
        // border
        if (!hovered) {
            g2.setColor(CYAN);
            g2.drawRoundRect(btnX, btnY, btnW, btnH, 6, 6);
            g2.setColor(CYAN);
        }
        g2.setFont(new Font("Dialog", Font.BOLD, 14));
        FontMetrics bfm = g2.getFontMetrics();
        String btnTxt = "▶  RESTART";
        g2.drawString(btnTxt,
                btnX + (btnW - bfm.stringWidth(btnTxt)) / 2,
                btnY + (btnH + bfm.getAscent() - bfm.getDescent()) / 2);
    }

    // ── Glow helper — subtle single-pass glow for readability ────
    void drawGlow(Graphics2D g2, String text, int x, int y, Color color, Font font) {
        g2.setFont(font);
        // Single soft shadow layer only — avoids blinding bloom
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 40));
        g2.drawString(text, x + 1, y + 1);
        g2.drawString(text, x - 1, y - 1);
        // Solid text on top
        g2.setColor(color);
        g2.drawString(text, x, y);
    }
}

// ═══════════════════════════════════════════════════════════════
//  GAME FRAME
// ═══════════════════════════════════════════════════════════════
class GameFrame extends JFrame {

    GamePanel gamePanel;

    GameFrame() {
        setTitle("TypeStorm");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        // ── Title bar ──────────────────────────────────────────
        JPanel titleBar = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D)g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(new Color(5, 7, 15));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(26, 35, 64));
                g2.drawLine(0, getHeight()-1, getWidth(), getHeight()-1);
            }
        };
        titleBar.setOpaque(false);
        titleBar.setPreferredSize(new Dimension(820, 52));
        titleBar.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));

        JLabel titleLabel = new JLabel("TYPESTORM") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g;
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                Font f = new Font("Dialog", Font.BOLD, 22);
                g2.setFont(f);
                // Gradient text simulation
                GradientPaint gp = new GradientPaint(0, 0, new Color(0, 245, 255),
                        getWidth(), 0, new Color(255, 45, 120));
                g2.setPaint(gp);
                g2.drawString("TYPESTORM", 0, 22);
            }
        };
        titleLabel.setPreferredSize(new Dimension(200, 36));

        JLabel tagLabel = new JLabel("v2.4.1");
        tagLabel.setFont(new Font("Courier New", Font.PLAIN, 11));
        tagLabel.setForeground(new Color(0, 245, 255, 100));
        tagLabel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0, 245, 255, 50), 1, true),
                BorderFactory.createEmptyBorder(2, 8, 2, 8)
        ));

        JPanel leftBar  = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        leftBar.setOpaque(false);
        leftBar.add(titleLabel);
        leftBar.add(tagLabel);

        titleBar.add(leftBar, BorderLayout.WEST);

        // ── Game panel ─────────────────────────────────────────
        gamePanel = new GamePanel();

        // Enter key anywhere starts game
        KeyboardFocusManager.getCurrentKeyboardFocusManager()
                .addKeyEventDispatcher(e -> {
                    if (e.getID() == KeyEvent.KEY_PRESSED && e.getKeyCode() == KeyEvent.VK_ENTER
                            && gamePanel.state != GamePanel.State.PLAYING) {
                        gamePanel.startGame();
                        return true;
                    }
                    return false;
                });

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(new Color(5, 7, 15));
        root.add(titleBar,  BorderLayout.NORTH);
        root.add(gamePanel, BorderLayout.CENTER);

        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }
}