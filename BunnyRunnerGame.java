import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;
import javax.imageio.ImageIO;
import javax.sound.sampled.*;
import javax.swing.*;

// Class utama untuk game dengan asset gambar dan audio
public class BunnyRunnerGame extends JPanel implements ActionListener, KeyListener {
    // Konstanta untuk ukuran game
    private static final int WIDTH = 800;
    private static final int HEIGHT = 300;
    private static final int GROUND_Y = 220;
    
    // Konstanta physics
    private static final double GRAVITY = 0.8;
    private static final double JUMP_STRENGTH = -15;
    private static final int GAME_SPEED = 8;
    
    // State game
    private boolean gameStarted = false;
    private boolean gameOver = false;
    private int score = 0;
    private int highScore = 0;
    private int lastMilestone = 0; // Untuk tracking milestone 100 poin
    
    // Kelinci properties
    private int bunnyX = 80;
    private double bunnyY = GROUND_Y;
    private double velocityY = 0;
    private boolean isJumping = false;
    
    // Obstacles
    private ArrayList<Obstacle> obstacles = new ArrayList<>();
    private Random random = new Random();
    private int obstacleTimer = 0;
    
    // Timer untuk game loop
    private Timer timer;
    
    // Asset gambar
    private BufferedImage bunnyImage;
    private BufferedImage grassSmallImage;
    private BufferedImage grassMediumImage;
    private BufferedImage grassLargeImage;
    private BufferedImage cloudImage;
    
    // Audio clips
    private Clip jumpSound;
    private Clip gameOverSound;
    private Clip milestoneSound;
    
    public BunnyRunnerGame() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setFocusable(true);
        addKeyListener(this);
        
        // Load semua asset gambar dan audio
        loadAssets();
        loadAudio();
        
        // Timer berjalan 60 FPS
        timer = new Timer(1000 / 60, this);
    }
    
    // Method untuk memuat asset gambar dari folder
    private void loadAssets() {
        try {
            
            bunnyImage = ImageIO.read(new File("kelinci.png"));
            
            grassSmallImage = ImageIO.read(new File("rumput1.png"));
            
            grassMediumImage = ImageIO.read(new File("rumput 2.png"));
            
            grassLargeImage = ImageIO.read(new File("rumput3.png"));
            
            cloudImage = ImageIO.read(new File("awan.png"));
            
            System.out.println("Semua asset berhasil dimuat!");
            
            
        } catch (IOException e) {
            System.err.println("✗ Error loading image assets: " + e.getMessage());
            System.err.println("\nPastikan struktur folder seperti ini:");
            System.err.println("BunnyRunnerGame.java");
            System.err.println("assets/");
            System.err.println("  - bunny.png");
            System.err.println("  - grass_small.png");
            System.err.println("  - grass_medium.png");
            System.err.println("  - grass_large.png");
            System.err.println("  - cloud.png");
        }
    }
    
    // Method untuk memuat audio dari folder
    private void loadAudio() {
        try {
            // Load sound effect untuk jump
            // File: assets/jump.wav
            jumpSound = loadSound("jump.wav");
            
            // Load sound effect untuk game over
            // File: assets/gameover.wav
            gameOverSound = loadSound("die.wav");
            
            // Load sound effect untuk milestone (setiap 100 poin)
            // File: assets/milestone.wav
            milestoneSound = loadSound("point.wav");
            
            System.out.println("✓ Semua audio berhasil dimuat!");
            
        } catch (Exception e) {
            System.err.println("✗ Error loading audio: " + e.getMessage());
            System.err.println("\nPastikan file audio ada di folder assets/:");
            System.err.println("  - jump.wav");
            System.err.println("  - gameover.wav");
            System.err.println("  - milestone.wav");
            System.err.println("\nFormat audio harus WAV!");
        }
    }
    
    // Method helper untuk load sound file
    private Clip loadSound(String filepath) throws Exception {
        File soundFile = new File(filepath);
        AudioInputStream audioStream = AudioSystem.getAudioInputStream(soundFile);
        Clip clip = AudioSystem.getClip();
        clip.open(audioStream);
        return clip;
    }
    
    // Method untuk play sound effect
    private void playSound(Clip clip) {
        if (clip != null) {
            clip.setFramePosition(0); // Reset ke awal
            clip.start();
        }
    }
    
    // Method untuk menggambar game
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        
        // Background gradasi ungu-pink
        Graphics2D g2d = (Graphics2D) g;
        GradientPaint gradient = new GradientPaint(
            0, 0, new Color(200, 150, 255),
            0, HEIGHT, new Color(255, 180, 220)
        );
        g2d.setPaint(gradient);
        g2d.fillRect(0, 0, WIDTH, HEIGHT);
        
        // Ground
        g.setColor(new Color(180, 120, 200));
        g.fillRect(0, GROUND_Y + 40, WIDTH, HEIGHT - GROUND_Y - 40);
        
        // Gambar score (HI untuk high score)
        g.setColor(Color.DARK_GRAY);
        g.setFont(new Font("Courier", Font.BOLD, 20));
        g.drawString("HI " + String.format("%05d", highScore), 550, 30);
        g.drawString(String.format("%05d", score), 680, 30);
        
        // Gambar kelinci menggunakan asset
        if (bunnyImage != null) {
            g.drawImage(bunnyImage, bunnyX, (int)bunnyY - 32, 100, 100, null);

        } else {
            // Error message jika gambar tidak ada
            g.setColor(Color.RED);
            g.fillRect(bunnyX, (int)bunnyY - 45, 40, 50);
            g.setColor(Color.WHITE);
            g.drawString("No Image", bunnyX - 10, (int)bunnyY - 20);
        }
        
        // Gambar obstacles
        for (Obstacle obs : obstacles) {
            if (obs.type.equals("grass")) {
                drawGrass(g, obs.x, obs.y, obs.size);
            } else {
                drawCloud(g, obs.x, obs.y);
            }
        }
        
        // Game over screen
        if (gameOver) {
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            
            g.setColor(Color.WHITE);
            g.setFont(new Font("Courier", Font.BOLD, 40));
            g.drawString("GAME OVER", WIDTH/2 - 120, HEIGHT/2 - 20);
            g.setFont(new Font("Courier", Font.PLAIN, 20));
            g.drawString("Press SPACE to restart", WIDTH/2 - 130, HEIGHT/2 + 20);
        }
        
        // Start screen
        if (!gameStarted) {
            g.setColor(new Color(0, 0, 0, 100));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            
            g.setColor(Color.WHITE);
            g.setFont(new Font("Courier", Font.BOLD, 35));
            g.drawString("BUNNY RUNNER", WIDTH/2 - 130, HEIGHT/2 - 20);
            g.setFont(new Font("Courier", Font.PLAIN, 18));
            g.drawString("Press SPACE to start", WIDTH/2 - 110, HEIGHT/2 + 20);
        }
    }
    
    // Method untuk menggambar rumput/tanaman menggunakan asset
    private void drawGrass(Graphics g, int x, int y, int size) {
        BufferedImage grassImage = null;
        int width = 0, height = 0;
        
        // Pilih gambar berdasarkan size
        if (size == 1) {
            grassImage = grassSmallImage;
            width = 60;
            height = 60;
        } else if (size == 2) {
            grassImage = grassMediumImage;
            width = 100;
            height = 60;
        } else {
            grassImage = grassLargeImage;
            width = 50;
            height = 60;
        }
        
        // Gambar asset jika ada
        if (grassImage != null) {
            g.drawImage(grassImage, x, y, width, height, null);
        } else {
            // Error placeholder
            g.setColor(Color.GREEN);
            g.fillRect(x, y, width, height);
            g.setColor(Color.WHITE);
            g.drawString("?", x + width/2 - 5, y + height/2);
        }
    }
    
    // Method untuk menggambar awan menggunakan asset
    private void drawCloud(Graphics g, int x, int y) {
        if (cloudImage != null) {
            g.drawImage(cloudImage, x, y, 90, 90, null);
        } else {
            // Error placeholder
            g.setColor(Color.WHITE);
            g.fillOval(x, y, 50, 25);
            g.setColor(Color.GRAY);
            g.drawString("?", x + 20, y + 15);
        }
    }
    
    // Game loop - dipanggil setiap frame
    @Override
    public void actionPerformed(ActionEvent e) {
        if (gameStarted && !gameOver) {
            velocityY += GRAVITY;
            bunnyY += velocityY;
            
            if (bunnyY >= GROUND_Y) {
                bunnyY = GROUND_Y;
                velocityY = 0;
                isJumping = false;
            }
            
            obstacleTimer++;
            if (obstacleTimer > 80) {
                if (random.nextInt(100) < 5) {
                    String type = random.nextBoolean() ? "grass" : "cloud";
                    int size = random.nextInt(3) + 1;
                    int yPos = type.equals("grass") ? GROUND_Y : 80;
                    obstacles.add(new Obstacle(WIDTH, yPos, type, size));
                    obstacleTimer = 0;
                }
            }
            
            for (int i = obstacles.size() - 1; i >= 0; i--) {
                Obstacle obs = obstacles.get(i);
                obs.x -= GAME_SPEED;
                
                if (obs.x < -60) {
                    obstacles.remove(i);
                }
            }
            
            // Collision detection
            Rectangle bunnyRect = new Rectangle(bunnyX + 3, (int)bunnyY - 45, 34, 50);
            
            for (Obstacle obs : obstacles) {
                Rectangle obsRect;
                if (obs.type.equals("grass")) {
                    int height = obs.size == 1 ? 35 : (obs.size == 2 ? 50 : 65);
                    int width = obs.size == 1 ? 30 : (obs.size == 2 ? 35 : 40);
                    obsRect = new Rectangle(obs.x, obs.y, width, height);
                } else {
                    obsRect = new Rectangle(obs.x + 5, obs.y, 40, 23);
                }
                
                if (bunnyRect.intersects(obsRect)) {
                    gameOver = true;
                    playSound(gameOverSound); // Play sound saat game over
                    if (score > highScore) {
                        highScore = score;
                    }
                    break;
                }
            }
            
            // Update score (setiap 100ms atau sekitar 6 frame di 60fps)
            if (obstacleTimer % 6 == 0) {
                score++;
                
                // Cek milestone setiap 100 poin
                int currentMilestone = score / 100;
                if (currentMilestone > lastMilestone && score % 100 == 0) {
                    playSound(milestoneSound); // Play sound saat mencapai 100, 200, 300, dst
                    lastMilestone = currentMilestone;
                }
            }
        }
        
        repaint();
    }
    
    // Method untuk lompat
    private void jump() {
        if (!isJumping && bunnyY == GROUND_Y) {
            velocityY = JUMP_STRENGTH;
            isJumping = true;
            playSound(jumpSound); // Play sound saat lompat
        }
    }
    
    // Method untuk restart game
    private void restart() {
        gameStarted = true;
        gameOver = false;
        score = 0;
        lastMilestone = 0;
        bunnyY = GROUND_Y;
        velocityY = 0;
        isJumping = false;
        obstacles.clear();
        obstacleTimer = 0;
    }
    
    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_SPACE) {
            if (!gameStarted || gameOver) {
                restart();
            } else {
                jump();
            }
        }
    }
    
    @Override
    public void keyReleased(KeyEvent e) {}
    
    @Override
    public void keyTyped(KeyEvent e) {}
    
    class Obstacle {
        int x, y;
        String type;
        int size;
        
        Obstacle(int x, int y, String type, int size) {
            this.x = x;
            this.y = y;
            this.type = type;
            this.size = size;
        }
    }
    
    public static void main(String[] args) {
        JFrame frame = new JFrame("Bunny Runner");
        BunnyRunnerGame game = new BunnyRunnerGame();
        
        frame.add(game);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setResizable(false);
        frame.setVisible(true);
        
        game.timer.start();
    }
}