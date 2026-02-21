import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;
import javax.swing.*;

public class DinoGame extends JPanel implements ActionListener, KeyListener {

    // ── Player ────────────────────────────────────────────────────────────
    int playerX = 120;
    int playerY = 200;
    int velocityY = 0;
    final int gravity = 1;
    boolean onGround = true;
    boolean crouching = false;
    int runFrame = 0;
    int frameTimer = 0;

    boolean invincible = false;
    int invincibleTimer = 0;
    final int INVINCIBLE_DURATION = 90;

    int lives = 3;

    // ── Obstacles ──────────────────────────────────────────────────────────
    ArrayList<Obstacle> obstacles = new ArrayList<>();
    int spawnTimer = 0;
    int spawnInterval = 80;

    // ── Speed / Score ─────────────────────────────────────────────────────
    int obstacleSpeed = 6;
    int score = 0;
    int highScore = 0;
    int speedMilestone = 0;

    // ── Particles ─────────────────────────────────────────────────────────
    ArrayList<Particle> particles = new ArrayList<>();

    // ── Background ────────────────────────────────────────────────────────
    double bgCloudOffset = 0;
    double bgMtnOffset = 0;
    ArrayList<Cloud> clouds = new ArrayList<>();

    // ── Ground scroll ─────────────────────────────────────────────────────
    double groundScrollOffset = 0;

    // ── Day / Night ───────────────────────────────────────────────────────
    float dayNight = 0f;

    // ── Screen shake ─────────────────────────────────────────────────────
    int shakeTimer = 0;
    int shakeAmount = 0;

    // ── State ─────────────────────────────────────────────────────────────
    boolean gameOver = false;
    boolean started = false;
    Timer timer;
    Random rand = new Random();

    // ── Ground Y ─────────────────────────────────────────────────────────
    final int GROUND_Y = 260;
    final int PLAYER_STAND_Y = 210;
    final int PLAYER_CROUCH_Y = 232;

    // ── Cached images ────────────────────────────────────────────────────
    BufferedImage terrainBuffer;
    BufferedImage[] cactusVariants = new BufferedImage[3];
    BufferedImage ufoImage;

    // ════════════════════════════════════════════════════════════════════════
    // Inner classes
    // ════════════════════════════════════════════════════════════════════════
    static class Obstacle {
        int x, y, w, h;
        boolean flying;
        Color color;
        int variant;
        double bobPhase;

        Obstacle(int x, int y, int w, int h, boolean flying, Color color, int variant) {
            this.x = x; this.y = y; this.w = w; this.h = h;
            this.flying = flying; this.color = color; this.variant = variant;
            this.bobPhase = Math.random() * Math.PI * 2;
        }

        Rectangle bounds() { return new Rectangle(x + 4, y + 4, w - 8, h - 8); }
    }

    static class Particle {
        float x, y, vx, vy;
        Color color;
        int life, maxLife;
        float size;
        int type; // 0=circle, 1=spark, 2=ember

        Particle(float x, float y, float vx, float vy, Color color, int life, float size, int type) {
            this.x=x; this.y=y; this.vx=vx; this.vy=vy;
            this.color=color; this.life=this.maxLife=life; this.size=size; this.type=type;
        }

        void update() { x+=vx; y+=vy; vy+=0.18f; vx*=0.96f; life--; }
        boolean dead() { return life<=0; }
        float alpha() { return (float)life/maxLife; }
    }

    static class Cloud {
        float x, y, speed, scale;
        int seed;
        Cloud(float x, float y, float speed, float scale, int seed) {
            this.x=x; this.y=y; this.speed=speed; this.scale=scale; this.seed=seed;
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // Constructor
    // ════════════════════════════════════════════════════════════════════════
    public DinoGame() {
        setPreferredSize(new Dimension(1200, 400));
        setBackground(Color.BLACK);
        timer = new Timer(16, this);
        timer.start();
        setFocusable(true);
        addKeyListener(this);

        for (int i = 0; i < 7; i++) {
            clouds.add(new Cloud(rand.nextInt(1200), 25 + rand.nextInt(90),
                    0.4f + rand.nextFloat() * 0.8f, 0.5f + rand.nextFloat() * 0.9f, rand.nextInt(9999)));
        }

        prebuildCactusSprites();
        prebuildUFO();
    }

    // ─── Pre-render obstacle sprites ─────────────────────────────────────
    void prebuildCactusSprites() {
        int[][] configs = {{28, 58}, {32, 52}, {54, 60}};
        for (int v = 0; v < 3; v++) {
            int w = configs[v][0], h = configs[v][1];
            cactusVariants[v] = new BufferedImage(w + 4, h + 8, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = cactusVariants[v].createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            renderCactusSprite(g, v, 2, 2, w, h);
            g.dispose();
        }
    }

    void renderCactusSprite(Graphics2D g, int variant, int ox, int oy, int w, int h) {
        if (variant == 0) {
            // Single tall cactus
            int cx = ox + w/2 - 6, tw = 12;
            // Shadow base
            g.setColor(new Color(0,0,0,50));
            g.fillOval(ox, oy + h + 2, w, 6);
            // Main trunk gradient
            GradientPaint trunk = new GradientPaint(cx, oy, new Color(40,130,60), cx+tw, oy, new Color(20,90,35));
            g.setPaint(trunk);
            g.fillRoundRect(cx, oy + h/3, tw, h*2/3, 4, 4);
            // Left arm
            g.fillRoundRect(ox+2, oy + h/3 + 10, w/3 + 2, 9, 4, 4);
            g.fillRoundRect(ox+2, oy + h/3 - 4, 9, 18, 4, 4);
            // Right arm
            g.fillRoundRect(ox + w - w/3 - 4, oy + h/3 + 14, w/3 + 2, 9, 4, 4);
            g.fillRoundRect(ox + w - 11, oy + h/3 + 6, 9, 18, 4, 4);
            // Top
            g.fillRoundRect(cx, oy, tw, h/3 + 6, 4, 8);
            // Ribbing highlights
            g.setColor(new Color(80, 180, 100, 120));
            for (int r = 0; r < 4; r++) {
                g.drawLine(cx+3, oy + 6 + r*12, cx+3, oy + 12 + r*12);
            }
            // Spines
            g.setColor(new Color(220, 220, 160, 200));
            g.setStroke(new BasicStroke(1f));
            int[][] spinePositions = {{cx-2, oy+12}, {cx-2, oy+24}, {cx+tw+2, oy+16}, {cx+tw+2, oy+28}};
            for (int[] sp : spinePositions) {
                int dx = sp[0] < cx ? -4 : 4;
                g.drawLine(sp[0], sp[1], sp[0]+dx, sp[1]-3);
                g.drawLine(sp[0], sp[1]+2, sp[0]+dx, sp[1]+5);
            }
        } else if (variant == 1) {
            // Rock
            Color rock1 = new Color(110, 100, 95), rock2 = new Color(75, 68, 62);
            int[] xp = {ox, ox+8, ox+w-6, ox+w, ox+w-2, ox+3};
            int[] yp = {oy+h, oy+4, oy+2, oy+h-2, oy+h, oy+h};
            GradientPaint gp = new GradientPaint(ox, oy, rock1, ox, oy+h, rock2);
            g.setPaint(gp);
            g.fillPolygon(xp, yp, 6);
            // Surface detail cracks
            g.setColor(new Color(50, 44, 40, 140));
            g.setStroke(new BasicStroke(1f));
            g.drawLine(ox+10, oy+10, ox+18, oy+20);
            g.drawLine(ox+w-12, oy+8, ox+w-6, oy+22);
            // Highlight
            g.setColor(new Color(200, 190, 180, 80));
            g.fillOval(ox+5, oy+5, w/3, h/5);
            // Shadow
            g.setColor(new Color(0,0,0,50));
            g.fillOval(ox+2, oy+h+2, w-4, 6);
        } else {
            // Double cactus cluster
            // Shadow
            g.setColor(new Color(0,0,0,50));
            g.fillOval(ox, oy+h+2, w, 6);
            GradientPaint trunk = new GradientPaint(ox, oy, new Color(40,130,60), ox+w, oy, new Color(20,90,35));
            g.setPaint(trunk);
            // Left smaller
            int lx = ox+2, lw = 10, lh = (int)(h*0.72);
            g.fillRoundRect(lx, oy+h-lh, lw, lh, 4, 6);
            g.fillRoundRect(lx-6, oy+h-lh+14, lw, 8, 4, 4);
            g.fillRoundRect(lx-6, oy+h-lh+6, 8, 14, 4, 4);
            // Right taller
            int rx = ox+w/2+2, rw = 12;
            g.fillRoundRect(rx, oy, rw, h, 4, 6);
            g.fillRoundRect(rx+rw-2, oy+16, lw, 8, 4, 4);
            g.fillRoundRect(rx+rw-2, oy+8, 8, 16, 4, 4);
            // Ribbing
            g.setColor(new Color(80, 180, 100, 120));
            for (int r = 0; r < 5; r++) g.drawLine(rx+3, oy+6+r*10, rx+3, oy+11+r*10);
            for (int r = 0; r < 4; r++) g.drawLine(lx+3, oy+h-lh+5+r*9, lx+3, oy+h-lh+10+r*9);
        }
        g.setPaint(null);
        g.setStroke(new BasicStroke(1));
    }

    void prebuildUFO() {
        ufoImage = new BufferedImage(72, 46, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = ufoImage.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = 36, cy = 30, rw = 34, rh = 14;
        // Engine glow
        RadialGradientPaint glow = new RadialGradientPaint(cx, cy+2, rw+8,
                new float[]{0f, 1f}, new Color[]{new Color(120,80,255,60), new Color(120,80,255,0)});
        g.setPaint(glow);
        g.fillOval(cx-rw-8, cy-rh-8, (rw+8)*2, (rh+8)*2);

        // Saucer body
        GradientPaint body = new GradientPaint(cx, cy-rh, new Color(210,210,230), cx, cy+rh, new Color(130,130,160));
        g.setPaint(body);
        g.fillOval(cx-rw, cy-rh, rw*2, rh*2);
        // Metal rim highlight
        g.setColor(new Color(255,255,255,100));
        g.setStroke(new BasicStroke(2f));
        g.drawOval(cx-rw+2, cy-rh+2, rw*2-4, rh-4);

        // Dome
        GradientPaint dome = new GradientPaint(cx-12, cy-rh-14, new Color(180,230,255,220),
                cx+12, cy-rh, new Color(60,120,180,180));
        g.setPaint(dome);
        g.fillOval(cx-16, cy-rh-14, 32, 28);
        // Dome highlight
        g.setColor(new Color(255,255,255,140));
        g.fillOval(cx-10, cy-rh-12, 10, 10);

        // Underbelly panel
        g.setColor(new Color(100,100,130,180));
        g.fillOval(cx-18, cy+2, 36, 8);

        // Rotating lights
        Color[] lightColors = {new Color(255,80,80), new Color(80,255,80), new Color(80,180,255), new Color(255,220,60)};
        int[] lx = {cx-22, cx-8, cx+8, cx+20};
        for (int i = 0; i < 4; i++) {
            g.setColor(lightColors[i]);
            g.fillOval(lx[i], cy+rh-6, 7, 7);
            g.setColor(new Color(lightColors[i].getRed(), lightColors[i].getGreen(), lightColors[i].getBlue(), 80));
            g.fillOval(lx[i]-3, cy+rh-9, 13, 13);
        }

        g.dispose();
    }

    // ════════════════════════════════════════════════════════════════════════
    // Paint
    // ════════════════════════════════════════════════════════════════════════
    @Override
    protected void paintComponent(Graphics g2d) {
        super.paintComponent(g2d);
        Graphics2D g = (Graphics2D) g2d;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int W = getWidth(), H = getHeight();

        int sx = 0, sy = 0;
        if (shakeTimer > 0) {
            sx = rand.nextInt(shakeAmount * 2 + 1) - shakeAmount;
            sy = rand.nextInt(shakeAmount * 2 + 1) - shakeAmount;
        }
        g.translate(sx, sy);

        // ── Sky ──────────────────────────────────────────────────────────
        drawRealisticSky(g, W, H);

        // ── Stars ────────────────────────────────────────────────────────
        if (dayNight > 0.25f) drawStars(g, W);

        // ── Sun / Moon ───────────────────────────────────────────────────
        drawCelestialBody(g, W);

        // ── Clouds ───────────────────────────────────────────────────────
        for (Cloud c : clouds) drawRealisticCloud(g, c);

        // ── Far mountains ────────────────────────────────────────────────
        drawFarMountains(g, W);

        // ── Near mountains ───────────────────────────────────────────────
        drawNearMountains(g, W);

        // ── Ground ───────────────────────────────────────────────────────
        drawRealisticGround(g, W, H);

        // ── Player ───────────────────────────────────────────────────────
        boolean blink = invincible && (invincibleTimer / 5) % 2 == 0;
        if (!blink) drawRealisticPlayer(g);

        // ── Obstacles ────────────────────────────────────────────────────
        for (Obstacle obs : obstacles) drawRealisticObstacle(g, obs);

        // ── Particles ────────────────────────────────────────────────────
        drawParticles(g);

        // ── Atmospheric haze ─────────────────────────────────────────────
        drawAtmosphericHaze(g, W, H);

        // ── HUD ──────────────────────────────────────────────────────────
        drawHUD(g, W);

        if (!started) drawStartScreen(g, W, H);
        else if (gameOver) drawGameOverScreen(g, W, H);

        g.translate(-sx, -sy);
    }

    void drawRealisticSky(Graphics2D g, int W, int H) {
        Color topDay = new Color(30, 120, 220), botDay = new Color(130, 195, 255);
        Color topDusk = new Color(20, 18, 55), botDusk = new Color(190, 100, 60);
        Color topNight = new Color(5, 8, 30), botNight = new Color(15, 25, 60);

        Color skyTop, skyBot;
        if (dayNight < 0.4f) {
            float t = dayNight / 0.4f;
            skyTop = blend(topDay, topDusk, t);
            skyBot = blend(botDay, botDusk, t);
        } else if (dayNight < 0.6f) {
            float t = (dayNight - 0.4f) / 0.2f;
            skyTop = blend(topDusk, topNight, t);
            skyBot = blend(botDusk, botNight, t);
        } else if (dayNight < 0.9f) {
            skyTop = topNight; skyBot = botNight;
        } else {
            float t = (dayNight - 0.9f) / 0.1f;
            skyTop = blend(topNight, topDay, t);
            skyBot = blend(botNight, botDay, t);
        }

        GradientPaint sky = new GradientPaint(0, 0, skyTop, 0, GROUND_Y, skyBot);
        g.setPaint(sky);
        g.fillRect(0, 0, W, GROUND_Y + 2);

        // Horizon glow during dusk/dawn
        if (dayNight > 0.3f && dayNight < 0.65f) {
            float intensity = (float)Math.sin((dayNight - 0.3f) / 0.35f * Math.PI);
            Color horizonGlow = new Color(1f, 0.45f, 0.1f, intensity * 0.5f);
            GradientPaint hglow = new GradientPaint(0, GROUND_Y - 60, new Color(0,0,0,0), 0, GROUND_Y, horizonGlow);
            g.setPaint(hglow);
            g.fillRect(0, GROUND_Y - 60, W, 62);
        }
        g.setPaint(null);
    }

    void drawStars(Graphics2D g, int W) {
        float starAlpha = Math.min(1f, (dayNight - 0.25f) / 0.35f);
        Random sr = new Random(42);
        for (int i = 0; i < 120; i++) {
            int sx2 = sr.nextInt(W), sy2 = sr.nextInt(GROUND_Y - 30);
            float brightness = 0.5f + sr.nextFloat() * 0.5f;
            float twinkle = (float)(0.7 + 0.3 * Math.sin(System.currentTimeMillis() * 0.003 + i));
            float a = starAlpha * brightness * twinkle;
            g.setColor(new Color(1f, 1f, 1f, Math.min(1f, a)));
            int r = sr.nextInt(3);
            if (r == 0) {
                // Cross star
                g.setStroke(new BasicStroke(1f));
                g.drawLine(sx2-2, sy2, sx2+2, sy2);
                g.drawLine(sx2, sy2-2, sx2, sy2+2);
            } else {
                g.fillOval(sx2, sy2, r == 1 ? 1 : 2, r == 1 ? 1 : 2);
            }
        }
        g.setStroke(new BasicStroke(1));
    }

    void drawCelestialBody(Graphics2D g, int W) {
        // Sun during day, moon during night
        double angle = dayNight * Math.PI * 2 - Math.PI / 2;
        int cx = W / 2 + (int)(Math.cos(angle) * W * 0.4);
        int cy = (int)(GROUND_Y / 2 + Math.sin(angle) * GROUND_Y * 0.7);

        if (cy > GROUND_Y - 10) return; // below horizon

        if (dayNight < 0.35f || dayNight > 0.85f) {
            // Sun
            float sunAlpha = dayNight < 0.35f ? 1f : (float)(dayNight - 0.85f) / 0.15f;
            // Corona glow
            RadialGradientPaint corona = new RadialGradientPaint(cx, cy, 36,
                    new float[]{0f, 0.4f, 1f},
                    new Color[]{new Color(255, 250, 200, (int)(200*sunAlpha)),
                            new Color(255, 200, 80, (int)(80*sunAlpha)),
                            new Color(255, 160, 0, 0)});
            g.setPaint(corona);
            g.fillOval(cx-36, cy-36, 72, 72);
            // Sun disk
            g.setColor(new Color(255, 240, 150, (int)(255*sunAlpha)));
            g.fillOval(cx-14, cy-14, 28, 28);
            g.setColor(new Color(255, 255, 220, (int)(200*sunAlpha)));
            g.fillOval(cx-10, cy-10, 14, 10);
        } else {
            // Moon
            float moonAlpha = Math.min(1f, (dayNight - 0.35f) / 0.15f) * Math.min(1f, (0.85f - dayNight) / 0.1f);
            g.setColor(new Color(240, 240, 220, (int)(200*moonAlpha)));
            g.fillOval(cx-12, cy-12, 24, 24);
            // Moon crescent shadow
            g.setColor(new Color(15, 20, 50, (int)(220*moonAlpha)));
            g.fillOval(cx-8, cy-12, 22, 24);
            // Moon craters
            g.setColor(new Color(200, 200, 185, (int)(120*moonAlpha)));
            g.fillOval(cx-6, cy-6, 5, 5);
            g.fillOval(cx+2, cy+1, 3, 3);
        }
        g.setPaint(null);
    }

    void drawRealisticCloud(Graphics2D g, Cloud c) {
        float alpha = dayNight > 0.55f ? 0.45f : 0.85f;
        int x = (int)c.x, y = (int)c.y;
        int s = (int)(c.scale * 32);

        // Cloud shadow
        g.setColor(new Color(0, 0, 60, (int)(30 * alpha)));
        g.fillOval(x+4, y+s/2+4, s*2+4, s+2);

        // Multiple overlapping ovals for volumetric look
        Random cr = new Random(c.seed);
        int puffs = 5 + cr.nextInt(3);
        for (int p = puffs; p >= 0; p--) {
            float t = (float)p / puffs;
            int pw = (int)(s * (0.6f + t * 0.8f));
            int ph = (int)(s * (0.5f + t * 0.4f));
            int px = x + (int)(t * s * 1.4f);
            int py = y + (int)((1f - t) * s * 0.3f);
            Color cloudColor = dayNight > 0.55f
                    ? new Color(100, 100, 140, (int)(alpha * 200))
                    : new Color(245, 248, 255, (int)(alpha * 220));
            g.setColor(cloudColor);
            g.fillOval(px, py, pw, ph);
        }
        // Top highlight
        g.setColor(new Color(255, 255, 255, (int)(alpha * 100)));
        g.fillOval(x + s/3, y - s/6, (int)(s*0.9), s/2);
    }

    void drawFarMountains(Graphics2D g, int W) {
        int off = (int)(bgMtnOffset * 0.15) % (W);
        Color col = dayNight > 0.45f ? new Color(25, 28, 55) : new Color(130, 155, 195, 200);

        for (int rep = -1; rep <= 1; rep++) {
            int[] xs = new int[22], ys = new int[22];
            Random mr = new Random(1234);
            int n = 10;
            for (int i = 0; i < n; i++) {
                xs[i] = (int)((double)i / (n-1) * W) - off + rep * W;
                ys[i] = 80 + (int)(mr.nextDouble() * 100);
            }
            xs[n] = rep*W - off + W; ys[n] = GROUND_Y;
            xs[n+1] = rep*W - off; ys[n+1] = GROUND_Y;
            g.setColor(col);
            g.fillPolygon(xs, ys, n + 2);
            // Snow caps
            if (dayNight < 0.4f) {
                g.setColor(new Color(240, 245, 255, 180));
                mr = new Random(1234);
                for (int i = 0; i < n; i++) {
                    int px = (int)((double)i / (n-1) * W) - off + rep * W;
                    int py = 80 + (int)(mr.nextDouble() * 100);
                    int capH = 10 + (int)(mr.nextDouble() * 12);
                    g.fillOval(px - 12, py - 4, 24, capH);
                }
            }
        }
    }

    void drawNearMountains(Graphics2D g, int W) {
        int off = (int)(bgMtnOffset * 0.3) % W;
        Color col = dayNight > 0.45f ? new Color(18, 22, 40) : new Color(70, 110, 85, 230);

        for (int rep = -1; rep <= 1; rep++) {
            int[] xs = new int[18], ys = new int[18];
            Random mr = new Random(5678);
            int n = 8;
            for (int i = 0; i < n; i++) {
                xs[i] = (int)((double)i / (n-1) * W * 1.1 - W * 0.05) - off + rep * W;
                ys[i] = 150 + (int)(mr.nextDouble() * 60);
            }
            xs[n] = rep*W - off + W + 20; ys[n] = GROUND_Y;
            xs[n+1] = rep*W - off - 20; ys[n+1] = GROUND_Y;
            g.setColor(col);
            g.fillPolygon(xs, ys, n + 2);
        }
    }

    void drawRealisticGround(Graphics2D g, int W, int H) {
        // Base dirt gradient
        GradientPaint dirt = new GradientPaint(0, GROUND_Y, new Color(95, 75, 50), 0, H, new Color(60, 45, 28));
        g.setPaint(dirt);
        g.fillRect(0, GROUND_Y, W, H - GROUND_Y);

        // Grass strip
        GradientPaint grass = new GradientPaint(0, GROUND_Y - 6, new Color(55, 150, 55), 0, GROUND_Y + 18, new Color(40, 110, 40));
        g.setPaint(grass);
        g.fillRect(0, GROUND_Y - 6, W, 24);

        // Grass blades (scrolling)
        int bladeOffset = (int)(groundScrollOffset) % 30;
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int x = -bladeOffset; x < W + 30; x += 14 + (x*7)%5) {
            int h2 = 5 + (x * 13 + 7) % 8;
            Color blade = new Color(40, 160, 50, 200);
            g.setColor(blade);
            g.drawLine(x, GROUND_Y - 3, x - 3, GROUND_Y - 3 - h2);
            g.drawLine(x + 4, GROUND_Y - 3, x + 6, GROUND_Y - 3 - h2 + 2);
        }

        // Ground edge highlight
        g.setColor(new Color(100, 200, 80, 150));
        g.setStroke(new BasicStroke(2f));
        g.drawLine(0, GROUND_Y - 6, W, GROUND_Y - 6);

        // Rolling ground texture (pebbles)
        g.setStroke(new BasicStroke(1f));
        Random gr = new Random(99);
        int pebOff = (int)(groundScrollOffset * 1.5) % 200;
        for (int x = -pebOff; x < W + 200; x += 25 + gr.nextInt(30)) {
            int px = x, py = GROUND_Y + 6 + gr.nextInt(12);
            int pr = 2 + gr.nextInt(4);
            g.setColor(new Color(80, 60, 40, 120));
            g.fillOval(px, py, pr*2, pr);
            g.setColor(new Color(130, 105, 75, 80));
            g.fillOval(px+1, py+1, pr, pr/2);
        }

        // Subtle ground fog
        GradientPaint groundFog = new GradientPaint(0, GROUND_Y + 20, new Color(180, 200, 160, 40), 0, GROUND_Y + 60, new Color(0,0,0,0));
        g.setPaint(groundFog);
        g.fillRect(0, GROUND_Y + 20, W, 40);
        g.setPaint(null);
    }

    void drawRealisticPlayer(Graphics2D g) {
        int px = playerX, py = playerY;
        boolean crouch = crouching;

        // Drop shadow
        float shadowAlpha = onGround ? 0.5f : 0.2f;
        g.setColor(new Color(0, 0, 0, (int)(shadowAlpha * 100)));
        g.fillOval(px + 4, GROUND_Y, 38, 8);

        if (!crouch) {
            g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // ── Legs ─────────────────────────────────────────
            int legPhase = (runFrame % 2 == 0) ? 1 : -1;
            // Thigh (upper leg)
            Color pantColor = new Color(40, 55, 140);
            Color pantShade = new Color(20, 32, 100);
            if (onGround) {
                // Leg 1
                g.setColor(pantShade);
                g.drawLine(px + 21, py + 30, px + 13 + legPhase * 8, py + 42);
                g.setColor(pantColor);
                g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(px + 22, py + 29, px + 14 + legPhase * 8, py + 41);
                // Leg 2
                g.setColor(pantShade);
                g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(px + 28, py + 30, px + 35 - legPhase * 8, py + 42);
                g.setColor(pantColor);
                g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(px + 27, py + 29, px + 34 - legPhase * 8, py + 41);

                // Shoes
                drawShoe(g, px + 10 + legPhase * 8, py + 41, legPhase > 0);
                drawShoe(g, px + 30 - legPhase * 8, py + 41, legPhase < 0);
            } else {
                // Airborne pose
                g.setColor(pantColor);
                g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(px + 22, py + 29, px + 12, py + 44);
                g.drawLine(px + 27, py + 29, px + 37, py + 46);
                drawShoe(g, px + 8, py + 43, false);
                drawShoe(g, px + 33, py + 45, true);
            }

            // ── Body / Jacket ───────────────────────────────
            // Body gradient
            GradientPaint jacket = new GradientPaint(px + 13, py - 4, new Color(70, 120, 235),
                    px + 35, py + 30, new Color(30, 70, 180));
            g.setPaint(jacket);
            g.fillRoundRect(px + 13, py - 5, 24, 36, 8, 8);
            // Jacket highlight
            g.setColor(new Color(150, 180, 255, 100));
            g.fillRoundRect(px + 15, py - 3, 8, 20, 6, 6);
            // Jacket zip detail
            g.setColor(new Color(200, 220, 255, 150));
            g.setStroke(new BasicStroke(1f));
            g.drawLine(px + 24, py - 2, px + 24, py + 28);
            // Button
            g.setColor(new Color(220, 220, 255));
            g.fillOval(px + 22, py + 14, 4, 4);

            // ── Arms ─────────────────────────────────────────
            int armPhase = (runFrame % 2 == 0) ? -1 : 1;
            GradientPaint arm = new GradientPaint(px + 13, py + 4, new Color(255, 185, 110),
                    px + 2, py + 22, new Color(210, 145, 80));
            g.setPaint(arm);
            g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (onGround) {
                g.drawLine(px + 14, py + 8, px + 3 + armPhase * 6, py + 22);
                g.drawLine(px + 36, py + 8, px + 47 - armPhase * 6, py + 22);
                // Fists
                drawFist(g, px + 2 + armPhase * 6, py + 22);
                drawFist(g, px + 46 - armPhase * 6, py + 22);
            } else {
                g.drawLine(px + 14, py + 8, px - 2, py + 16);
                g.drawLine(px + 36, py + 8, px + 50, py + 16);
                drawFist(g, px - 3, py + 16);
                drawFist(g, px + 49, py + 16);
            }

            // ── Neck ─────────────────────────────────────────
            g.setColor(new Color(240, 190, 130));
            g.fillRoundRect(px + 19, py - 8, 12, 10, 4, 4);

            // ── Head ─────────────────────────────────────────
            drawRealisticHead(g, px, py, false);

        } else {
            // ── Crouching ────────────────────────────────────
            g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // Crouching legs
            Color pantColor = new Color(40, 55, 140);
            g.setColor(pantColor);
            g.drawLine(px + 17, py + 14, px + 8, py + 28);
            g.drawLine(px + 30, py + 14, px + 40, py + 28);
            drawShoe(g, px + 4, py + 27, false);
            drawShoe(g, px + 36, py + 27, true);

            // Crouching body
            GradientPaint jacket = new GradientPaint(px + 8, py, new Color(70, 120, 235), px + 40, py + 20, new Color(30, 70, 180));
            g.setPaint(jacket);
            g.fillRoundRect(px + 7, py, 36, 20, 8, 8);
            g.setColor(new Color(150, 180, 255, 100));
            g.fillRoundRect(px + 9, py + 2, 9, 14, 6, 6);

            drawRealisticHead(g, px + 2, py - 4, true);
        }
        g.setPaint(null);
        g.setStroke(new BasicStroke(1f));
    }

    void drawRealisticHead(Graphics2D g, int px, int py, boolean crouch) {
        int hy = crouch ? py - 12 : py - 34;
        int hx = crouch ? px + 10 : px + 10;

        // Neck shadow
        if (!crouch) {
            g.setColor(new Color(0,0,0,40));
            g.fillOval(px+18, py-9, 14, 8);
        }

        // Helmet (hard hat / visor)
        GradientPaint helmet = new GradientPaint(hx + 5, hy - 4, new Color(80, 130, 245),
                hx + 25, hy + 10, new Color(30, 75, 195));
        g.setPaint(helmet);
        g.fillArc(hx, hy, 30, 26, 0, 180);
        // Helmet brim
        g.setColor(new Color(50, 100, 200));
        g.fillRect(hx - 3, hy + 12, 36, 5);
        g.setColor(new Color(100, 160, 255, 150));
        g.fillRect(hx - 1, hy + 12, 28, 2);

        // Face (skin)
        GradientPaint face = new GradientPaint(hx + 5, hy + 8, new Color(255, 210, 150),
                hx + 20, hy + 26, new Color(220, 170, 110));
        g.setPaint(face);
        g.fillOval(hx, hy + 10, 30, 24);

        // Eyes (whites + iris + pupil)
        g.setColor(Color.WHITE);
        g.fillOval(hx + 5, hy + 13, 9, 9);
        g.fillOval(hx + 16, hy + 13, 9, 9);
        // Iris
        g.setColor(new Color(40, 100, 200));
        g.fillOval(hx + 7, hy + 15, 6, 6);
        g.fillOval(hx + 18, hy + 15, 6, 6);
        // Pupil
        g.setColor(Color.BLACK);
        g.fillOval(hx + 9, hy + 16, 3, 4);
        g.fillOval(hx + 20, hy + 16, 3, 4);
        // Eye specular
        g.setColor(Color.WHITE);
        g.fillOval(hx + 9, hy + 15, 2, 2);
        g.fillOval(hx + 20, hy + 15, 2, 2);

        // Eyebrows (determined expression)
        g.setColor(new Color(120, 80, 40));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(hx + 5, hy + 12, hx + 13, hy + 13);
        g.drawLine(hx + 17, hy + 13, hx + 25, hy + 12);

        // Nose
        g.setColor(new Color(200, 150, 100));
        g.fillOval(hx + 12, hy + 20, 5, 4);

        // Mouth (focused/determined smile)
        g.setColor(new Color(180, 80, 60));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(hx + 10, hy + 26, 10, 5, 200, 140);

        // Cheek flush
        g.setColor(new Color(255, 150, 120, 60));
        g.fillOval(hx + 3, hy + 22, 7, 5);
        g.fillOval(hx + 20, hy + 22, 7, 5);

        // Visor glint
        g.setColor(new Color(200, 230, 255, 80));
        g.fillRoundRect(hx + 2, hy + 1, 14, 6, 4, 4);

        g.setStroke(new BasicStroke(1f));
        g.setPaint(null);
    }

    void drawShoe(Graphics2D g, int x, int y, boolean flip) {
        // Shoe body
        GradientPaint shoe = new GradientPaint(x, y, new Color(60, 55, 50), x + 18, y + 10, new Color(30, 28, 25));
        g.setPaint(shoe);
        int[] sx = flip ? new int[]{x, x+6, x+18, x+18, x+6} : new int[]{x+2, x+18, x+18, x+12, x};
        int[] sy = {y, y-2, y, y+10, y+10};
        g.fillPolygon(sx, sy, 5);
        // Sole
        g.setColor(new Color(200, 200, 200));
        g.fillRect(x + 1, y + 8, 17, 3);
        // Highlight
        g.setColor(new Color(255, 255, 255, 60));
        g.fillOval(x + 2, y - 1, 8, 4);
        g.setPaint(null);
    }

    void drawFist(Graphics2D g, int x, int y) {
        GradientPaint fist = new GradientPaint(x, y, new Color(255, 195, 130), x + 12, y + 10, new Color(215, 155, 90));
        g.setPaint(fist);
        g.fillRoundRect(x, y, 12, 10, 5, 5);
        // Knuckle lines
        g.setColor(new Color(180, 130, 80, 150));
        g.setStroke(new BasicStroke(1f));
        g.drawLine(x+3, y+2, x+3, y+8);
        g.drawLine(x+7, y+1, x+7, y+8);
        g.setPaint(null);
    }

    void drawRealisticObstacle(Graphics2D g, Obstacle obs) {
        if (obs.flying) {
            // Bobbing animation
            int bobY = (int)(Math.sin(obs.bobPhase + System.currentTimeMillis() * 0.004) * 5);
            int dy = obs.y + bobY;

            // UFO tractor beam
            GradientPaint beam = new GradientPaint(obs.x + obs.w/2, dy + obs.h,
                    new Color(100, 255, 150, 80), obs.x + obs.w/2, GROUND_Y,
                    new Color(100, 255, 150, 0));
            g.setPaint(beam);
            int[] bx = {obs.x + 5, obs.x + obs.w - 5, obs.x + obs.w + 20, obs.x - 20};
            int[] by = {dy + obs.h, dy + obs.h, GROUND_Y, GROUND_Y};
            g.fillPolygon(bx, by, 4);

            // Draw pre-rendered UFO
            AffineTransform at = g.getTransform();
            g.drawImage(ufoImage, obs.x - 16, dy - 16, null);
            g.setTransform(at);

            // Rotating light highlights
            long t = System.currentTimeMillis();
            float phase = (t % 1200) / 1200f;
            int[] lx = {obs.x + 2, obs.x + obs.w/2 - 4, obs.x + obs.w - 9, obs.x + obs.w - 3};
            Color[] lc = {new Color(255,80,80), new Color(80,255,80), new Color(80,180,255), new Color(255,220,60)};
            for (int i = 0; i < 4; i++) {
                float a = (float)Math.sin((phase + i * 0.25f) * Math.PI * 2);
                int bright = (int)(100 + 155 * ((a + 1) / 2));
                Color lCol = lc[i];
                g.setColor(new Color(lCol.getRed(), lCol.getGreen(), lCol.getBlue(), bright));
                g.fillOval(lx[i], dy + obs.h - 5, 8, 8);
            }

            g.setPaint(null);
        } else {
            // Cactus/Rock from pre-built sprites
            BufferedImage sprite = cactusVariants[obs.variant];
            if (sprite != null) {
                // Scale sprite to match obstacle size
                g.drawImage(sprite, obs.x, obs.y - 4, obs.w + 4, obs.h + 8, null);
            }
        }
    }

    void drawParticles(Graphics2D g) {
        for (Particle p : particles) {
            float alpha = p.alpha();
            int r = p.color.getRed(), gr2 = p.color.getGreen(), b = p.color.getBlue();
            float sz = p.size * alpha;

            if (p.type == 1) {
                // Spark — drawn as a bright line
                g.setColor(new Color(r, gr2, b, (int)(alpha * 255)));
                g.setStroke(new BasicStroke(1.5f));
                g.drawLine((int)p.x, (int)p.y, (int)(p.x - p.vx * 3), (int)(p.y - p.vy * 3));
            } else if (p.type == 2) {
                // Ember — glowing dot with halo
                RadialGradientPaint glow = new RadialGradientPaint(p.x, p.y, sz * 2,
                        new float[]{0f, 1f},
                        new Color[]{new Color(r, gr2, b, (int)(alpha * 200)), new Color(r, gr2, b, 0)});
                g.setPaint(glow);
                g.fillOval((int)(p.x - sz * 2), (int)(p.y - sz * 2), (int)(sz * 4), (int)(sz * 4));
            } else {
                // Standard circle
                g.setColor(new Color(r, gr2, b, (int)(alpha * 255)));
                g.fillOval((int)(p.x - sz/2), (int)(p.y - sz/2), (int)sz, (int)sz);
            }
        }
        g.setPaint(null);
        g.setStroke(new BasicStroke(1f));
    }

    void drawAtmosphericHaze(Graphics2D g, int W, int H) {
        // Subtle vignette
        RadialGradientPaint vignette = new RadialGradientPaint(
                new Point2D.Float(W/2f, H/2f), W * 0.72f,
                new float[]{0.4f, 1f},
                new Color[]{new Color(0,0,0,0), new Color(0,0,0,80)});
        g.setPaint(vignette);
        g.fillRect(0, 0, W, H);
        g.setPaint(null);
    }

    void drawHUD(Graphics2D g, int W) {
        // Glassmorphism HUD panel
        GradientPaint panel = new GradientPaint(10, 8, new Color(0, 0, 20, 160), 220, 82, new Color(0, 10, 40, 140));
        g.setPaint(panel);
        g.fillRoundRect(10, 8, 215, 78, 14, 14);
        g.setColor(new Color(100, 160, 255, 60));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(10, 8, 215, 78, 14, 14);

        g.setColor(new Color(220, 235, 255, 220));
        g.setFont(new Font("Monospaced", Font.BOLD, 15));
        g.drawString("SCORE " + String.format("%06d", score), 24, 32);
        g.setColor(new Color(180, 200, 255, 160));
        g.drawString("BEST  " + String.format("%06d", highScore), 24, 52);
        // Speed bar
        g.setColor(new Color(100, 150, 255, 120));
        g.fillRoundRect(24, 60, (int)((obstacleSpeed - 6) * 10), 10, 5, 5);
        g.setColor(new Color(200, 220, 255, 100));
        g.drawRoundRect(24, 60, 120, 10, 5, 5);
        g.setColor(new Color(180, 210, 255, 180));
        g.setFont(new Font("Monospaced", Font.PLAIN, 10));
        g.drawString("SPD", 150, 70);

        // Lives — detailed hearts
        for (int i = 0; i < lives; i++) {
            drawDetailedHeart(g, W - 38 - i * 34, 14, 26);
        }
        g.setPaint(null);
        g.setStroke(new BasicStroke(1f));
    }

    void drawDetailedHeart(Graphics2D g, int x, int y, int size) {
        // Heart glow
        g.setColor(new Color(255, 60, 60, 60));
        g.fillOval(x - 4, y - 4, size + 8, size + 8);
        // Heart shape
        GradientPaint hg = new GradientPaint(x + size/4, y, new Color(255, 100, 120), x + size/2, y + size, new Color(200, 30, 50));
        g.setPaint(hg);
        g.fillOval(x, y, size / 2 + 1, size / 2 + 1);
        g.fillOval(x + size / 2 - 1, y, size / 2 + 1, size / 2 + 1);
        int[] hx = {x, x + size/4, x + size/2, x + size*3/4, x + size};
        int[] hy = {y + size/4, y + size, y + size*5/4, y + size, y + size/4};
        g.fillPolygon(hx, hy, 5);
        // Heart highlight
        g.setColor(new Color(255, 200, 200, 140));
        g.fillOval(x + 3, y + 2, size/4, size/5);
        g.setPaint(null);
    }

    void drawStartScreen(Graphics2D g, int W, int H) {
        // Blurred background
        g.setColor(new Color(0, 5, 20, 200));
        g.fillRoundRect(W/2 - 230, H/2 - 80, 460, 160, 24, 24);
        g.setColor(new Color(80, 140, 255, 60));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(W/2 - 230, H/2 - 80, 460, 160, 24, 24);

        GradientPaint titleG = new GradientPaint(W/2 - 100, H/2 - 50, new Color(100, 200, 255), W/2 + 100, H/2 - 20, new Color(200, 120, 255));
        g.setPaint(titleG);
        g.setFont(new Font("Monospaced", Font.BOLD, 36));
        drawCentered(g, "DINO DASH", W, H/2 - 28);

        g.setPaint(null);
        g.setColor(new Color(200, 220, 255, 200));
        g.setFont(new Font("Monospaced", Font.PLAIN, 15));
        drawCentered(g, "SPACE to jump  |  DOWN to crouch", W, H/2 + 12);
        g.setColor(new Color(120, 255, 180, 220));
        g.setFont(new Font("Monospaced", Font.BOLD, 16));
        drawCentered(g, "▶  Press SPACE to start!", W, H/2 + 44);
        g.setStroke(new BasicStroke(1f));
    }

    void drawGameOverScreen(Graphics2D g, int W, int H) {
        g.setColor(new Color(20, 0, 0, 210));
        g.fillRoundRect(W/2 - 240, H/2 - 90, 480, 180, 24, 24);
        g.setColor(new Color(255, 80, 80, 80));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(W/2 - 240, H/2 - 90, 480, 180, 24, 24);

        GradientPaint goG = new GradientPaint(W/2 - 80, H/2 - 60, new Color(255, 100, 80), W/2 + 80, H/2 - 20, new Color(255, 50, 120));
        g.setPaint(goG);
        g.setFont(new Font("Monospaced", Font.BOLD, 40));
        drawCentered(g, "GAME OVER", W, H/2 - 28);

        g.setPaint(null);
        g.setColor(new Color(255, 220, 220, 220));
        g.setFont(new Font("Monospaced", Font.PLAIN, 18));
        drawCentered(g, "Score: " + score + "   Best: " + highScore, W, H/2 + 14);
        g.setColor(new Color(120, 255, 160, 220));
        g.setFont(new Font("Monospaced", Font.BOLD, 15));
        drawCentered(g, "Press ENTER to restart", W, H/2 + 46);
        g.setStroke(new BasicStroke(1f));
    }

    void drawCentered(Graphics2D g, String s, int W, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, (W - fm.stringWidth(s)) / 2, y);
    }

    // ════════════════════════════════════════════════════════════════════════
    // Game Logic
    // ════════════════════════════════════════════════════════════════════════
    @Override
    public void actionPerformed(ActionEvent e) {
        if (!started || gameOver) { repaint(); return; }

        bgCloudOffset += obstacleSpeed * 0.3;
        bgMtnOffset += obstacleSpeed;
        groundScrollOffset += obstacleSpeed;

        for (Cloud c : clouds) {
            c.x -= c.speed * (obstacleSpeed / 6f);
            if (c.x + 120 < 0) {
                c.x = getWidth() + rand.nextInt(200);
                c.seed = rand.nextInt(9999);
            }
        }

        dayNight = (float)((score / 600.0) % 1.0);

        playerY += velocityY;
        velocityY += gravity;
        int groundTarget = crouching ? PLAYER_CROUCH_Y : PLAYER_STAND_Y;
        if (playerY >= groundTarget) {
            playerY = groundTarget;
            velocityY = 0;
            if (!onGround) { onGround = true; spawnDustParticles(); }
            onGround = true;
        }

        if (onGround) { frameTimer++; if (frameTimer > 7) { frameTimer = 0; runFrame++; } }

        if (invincible) { invincibleTimer--; if (invincibleTimer <= 0) invincible = false; }
        if (shakeTimer > 0) shakeTimer--;

        spawnTimer++;
        if (spawnTimer >= spawnInterval) {
            spawnTimer = 0;
            spawnInterval = Math.max(38, 55 + rand.nextInt(55) - (obstacleSpeed - 6) * 2);
            spawnObstacle();
        }

        Iterator<Obstacle> it = obstacles.iterator();
        while (it.hasNext()) {
            Obstacle obs = it.next();
            obs.x -= obstacleSpeed;
            if (obs.x + obs.w < 0) { score += 10; it.remove(); }
        }

        if (score / 100 > speedMilestone) {
            speedMilestone = score / 100;
            obstacleSpeed++;
            spawnScoreParticles();
        }

        if (!invincible) {
            int hitboxOffsetY = crouching ? 14 : 0;
            int hitboxH = crouching ? 42 : 78;
            Rectangle player = new Rectangle(playerX + 10, playerY - 32 + hitboxOffsetY, 28, hitboxH - hitboxOffsetY);
            for (Obstacle obs : obstacles) {
                if (player.intersects(obs.bounds())) {
                    lives--;
                    spawnHitParticles(playerX + 25, playerY);
                    shakeTimer = 22; shakeAmount = 7;
                    if (lives <= 0) {
                        gameOver = true;
                        if (score > highScore) highScore = score;
                        timer.stop();
                    } else {
                        invincible = true; invincibleTimer = INVINCIBLE_DURATION;
                        obstacles.remove(obs);
                        break;
                    }
                }
            }
        }

        Iterator<Particle> pit = particles.iterator();
        while (pit.hasNext()) { Particle p = pit.next(); p.update(); if (p.dead()) pit.remove(); }

        repaint();
    }

    void spawnObstacle() {
        int W = getWidth();
        boolean flying = rand.nextInt(3) == 0;
        if (flying) {
            int w = 44 + rand.nextInt(18), h = 24 + rand.nextInt(10);
            int y = 120 + rand.nextInt(80);
            Color[] fc = {new Color(160, 60, 220), new Color(50, 190, 160), new Color(240, 120, 50)};
            obstacles.add(new Obstacle(W + 60, y, w, h, true, fc[rand.nextInt(fc.length)], 0));
        } else {
            int variant = rand.nextInt(3);
            int w, h;
            if (variant == 0)      { w = 28 + rand.nextInt(10); h = 40 + rand.nextInt(22); }
            else if (variant == 1) { w = 32 + rand.nextInt(16); h = 28 + rand.nextInt(18); }
            else                   { w = 50 + rand.nextInt(10); h = 42 + rand.nextInt(18); }
            obstacles.add(new Obstacle(W + 60, GROUND_Y - h, w, h, false, Color.GREEN, variant));
        }
    }

    void spawnHitParticles(int x, int y) {
        Color[] cols = {new Color(255, 60, 30), new Color(255, 160, 30), new Color(255, 240, 100), Color.WHITE};
        for (int i = 0; i < 28; i++) {
            float vx = (rand.nextFloat() - 0.5f) * 10;
            float vy = -rand.nextFloat() * 10 - 3;
            int type = i < 8 ? 1 : (i < 16 ? 2 : 0);
            particles.add(new Particle(x, y, vx, vy, cols[rand.nextInt(cols.length)], 28 + rand.nextInt(22), 5 + rand.nextFloat() * 8, type));
        }
    }

    void spawnDustParticles() {
        for (int i = 0; i < 10; i++) {
            float vx = (rand.nextFloat() - 0.5f) * 5 - 1;
            float vy = -rand.nextFloat() * 3;
            particles.add(new Particle(playerX + 22, GROUND_Y + 2, vx, vy,
                    new Color(160 + rand.nextInt(40), 130 + rand.nextInt(30), 90 + rand.nextInt(20)),
                    12 + rand.nextInt(12), 4 + rand.nextFloat() * 6, 0));
        }
    }

    void spawnScoreParticles() {
        Color[] cols = {Color.YELLOW, Color.CYAN, Color.WHITE, new Color(150, 255, 100)};
        for (int i = 0; i < 18; i++) {
            float vx = (rand.nextFloat() - 0.5f) * 7;
            float vy = -rand.nextFloat() * 8 - 2;
            particles.add(new Particle(110, 45, vx, vy, cols[rand.nextInt(cols.length)], 40 + rand.nextInt(20), 7 + rand.nextFloat() * 7, 2));
        }
    }

    static Color blend(Color a, Color b, float t) {
        t = Math.max(0, Math.min(1, t));
        return new Color(
                (int)(a.getRed()   + (b.getRed()   - a.getRed())   * t),
                (int)(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int)(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
    }

    // ════════════════════════════════════════════════════════════════════════
    // Input
    // ════════════════════════════════════════════════════════════════════════
    @Override public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();
        if (!started) { if (key == KeyEvent.VK_SPACE) started = true; return; }
        if (gameOver)  { if (key == KeyEvent.VK_ENTER) resetGame(); return; }
        if ((key == KeyEvent.VK_SPACE || key == KeyEvent.VK_UP) && onGround) {
            velocityY = -20; onGround = false; spawnDustParticles();
        }
        if (key == KeyEvent.VK_DOWN) {
            crouching = true;
            if (!onGround && velocityY < 0) velocityY = 5;
        }
    }
    @Override public void keyReleased(KeyEvent e) { if (e.getKeyCode() == KeyEvent.VK_DOWN) crouching = false; }
    @Override public void keyTyped(KeyEvent e) {}

    void resetGame() {
        playerY = PLAYER_STAND_Y; velocityY = 0; onGround = true; crouching = false;
        lives = 3; obstacles.clear(); particles.clear();
        score = 0; obstacleSpeed = 6; speedMilestone = 0;
        spawnTimer = 0; spawnInterval = 80;
        invincible = false; invincibleTimer = 0;
        shakeTimer = 0; gameOver = false;
        groundScrollOffset = 0;
        timer.start();
    }

    // ════════════════════════════════════════════════════════════════════════
    // Main
    // ════════════════════════════════════════════════════════════════════════
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("DINO DASH — Realistic Edition");
            DinoGame game = new DinoGame();
            frame.add(game);
            frame.pack();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
