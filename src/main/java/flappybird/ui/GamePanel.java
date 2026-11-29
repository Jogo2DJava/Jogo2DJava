package flappybird.ui;

import flappybird.audio.MusicPlayer;
import flappybird.game.Game;
import flappybird.game.GameLoop;
import flappybird.game.GameState;
import flappybird.utils.GameConfig;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Painel principal do jogo onde ocorrem o desenho e a renderização gráfica via Java2D.
 *
 * <p><strong>Pilar da POO — Herança e Polimorfismo:</strong>
 * Herda de {@link JPanel} e sobrescreve {@code paintComponent(Graphics)}. Delega a renderização
 * de cada tela polimorficamente através da interface {@link Screen}.</p>
 */
public class GamePanel extends JPanel {

    private final Game game;
    private final GameLoop gameLoop;
    private final Screen menuScreen;
    private final Screen hudScreen;
    private final Screen gameOverScreen;
    private final InputHandler inputHandler;
    private final MusicPlayer musicPlayer;

    public GamePanel(Game game) {
        this(game, new MusicPlayer());
    }

    public GamePanel(Game game, MusicPlayer musicPlayer) {
        if (game == null) {
            throw new IllegalArgumentException("O jogo não pode ser nulo.");
        }
        if (musicPlayer == null) {
            throw new IllegalArgumentException("O reprodutor de música não pode ser nulo.");
        }
        this.game = game;
        this.musicPlayer = musicPlayer;
        this.menuScreen = new MenuScreen();
        this.hudScreen = new HudScreen();
        this.gameOverScreen = new GameOverScreen();

        setPreferredSize(new Dimension(GameConfig.WINDOW_WIDTH, GameConfig.WINDOW_HEIGHT));
        setDoubleBuffered(true);
        setFocusable(true);

        // Registra listeners de teclado e mouse
        this.inputHandler = new InputHandler(game, musicPlayer::toggleMute, this::toGameCoordinates);
        addKeyListener(inputHandler);
        addMouseListener(inputHandler);

        // Inicializa o Game Loop repassando o repaint deste painel
        this.gameLoop = new GameLoop(game, this::repaint);
    }

    /**
     * Inicia o ciclo de execução e atualização do jogo e a música de fundo.
     */
    public void startGameLoop() {
        gameLoop.start();
        musicPlayer.playLoop();
        requestFocusInWindow();
    }

    /**
     * Interrompe o ciclo do jogo e a música de fundo.
     */
    public void stopGameLoop() {
        gameLoop.stop();
        musicPlayer.stop();
    }

    /**
     * Libera os recursos de áudio alocados.
     */
    public void disposeAudio() {
        musicPlayer.close();
    }

    public MusicPlayer getMusicPlayer() {
        return musicPlayer;
    }

    public Game getGame() {
        return game;
    }

    public GameLoop getGameLoop() {
        return gameLoop;
    }

    public InputHandler getInputHandler() {
        return inputHandler;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2d = (Graphics2D) g;

        // Ativa suavização de bordas (Anti-Aliasing) para visual refinado
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        int panelWidth = getWidth();
        int panelHeight = getHeight();

        // Fundo preto para barras laterais/topo (letterbox / pillarbox)
        g2d.setColor(Color.BLACK);
        g2d.fillRect(0, 0, panelWidth, panelHeight);

        // Calcula a escala uniforme proporcional mantendo o aspect ratio do jogo (400x600)
        double scaleX = (double) panelWidth / GameConfig.WINDOW_WIDTH;
        double scaleY = (double) panelHeight / GameConfig.WINDOW_HEIGHT;
        double scale = Math.min(scaleX, scaleY);

        int viewWidth = (int) Math.round(GameConfig.WINDOW_WIDTH * scale);
        int viewHeight = (int) Math.round(GameConfig.WINDOW_HEIGHT * scale);
        int offsetX = (panelWidth - viewWidth) / 2;
        int offsetY = (panelHeight - viewHeight) / 2;

        // Salva transformação antes de aplicar escala e centralização
        java.awt.geom.AffineTransform oldTransform = g2d.getTransform();
        java.awt.Shape oldClip = g2d.getClip();

        // Define área de recorte e posicionamento
        g2d.translate(offsetX, offsetY);
        g2d.scale(scale, scale);
        g2d.clipRect(0, 0, GameConfig.WINDOW_WIDTH, GameConfig.WINDOW_HEIGHT);

        // 1. Céu com gradiente e nuvens de fundo
        drawBackground(g2d);

        // 2. Obstáculos (canos)
        game.getPipeManager().draw(g2d);

        // 3. Chão móvel com textura de rolagem contínua
        game.getGround().draw(g2d);

        // 4. Pássaro controlado pelo jogador
        game.getBird().draw(g2d);

        // 5. Interface da tela atual (Polimorfismo via Screen)
        if (game.getState() == GameState.MENU) {
            menuScreen.draw(g2d, game);
        } else if (game.getState() == GameState.PLAYING) {
            hudScreen.draw(g2d, game);
        } else if (game.getState() == GameState.GAME_OVER) {
            gameOverScreen.draw(g2d, game);
        }

        // Restaura transformação gráfica original
        g2d.setTransform(oldTransform);
        g2d.setClip(oldClip);
    }

    /**
     * Converte um ponto da tela do painel (pixel real) para as coordenadas lógicas do jogo (400x600).
     * Retorna {@code null} se o clique ocorrer nas barras pretas fora do campo de jogo.
     */
    public java.awt.Point toGameCoordinates(java.awt.Point screenPoint) {
        if (screenPoint == null) {
            return null;
        }
        int panelWidth = getWidth();
        int panelHeight = getHeight();
        double scale = Math.min((double) panelWidth / GameConfig.WINDOW_WIDTH,
                                (double) panelHeight / GameConfig.WINDOW_HEIGHT);
        if (scale <= 0) {
            return screenPoint;
        }
        int viewWidth = (int) Math.round(GameConfig.WINDOW_WIDTH * scale);
        int viewHeight = (int) Math.round(GameConfig.WINDOW_HEIGHT * scale);
        int offsetX = (panelWidth - viewWidth) / 2;
        int offsetY = (panelHeight - viewHeight) / 2;

        int gameX = (int) Math.round((screenPoint.x - offsetX) / scale);
        int gameY = (int) Math.round((screenPoint.y - offsetY) / scale);

        return new java.awt.Point(gameX, gameY);
    }

    /**
     * Desenha o gradiente de céu e nuvens decorativas ao fundo.
     */
    private void drawBackground(Graphics2D g) {
        GradientPaint skyGradient = new GradientPaint(
                0, 0, new Color(112, 197, 206),
                0, GameConfig.WINDOW_HEIGHT, new Color(200, 235, 245)
        );
        g.setPaint(skyGradient);
        g.fillRect(0, 0, GameConfig.WINDOW_WIDTH, GameConfig.WINDOW_HEIGHT);

        // Desenha nuvens suaves decorativas
        g.setColor(new Color(255, 255, 255, 120));
        g.fillOval(40, 100, 70, 35);
        g.fillOval(70, 90, 80, 45);
        g.fillOval(110, 100, 60, 35);

        g.fillOval(240, 160, 60, 30);
        g.fillOval(270, 150, 75, 40);
        g.fillOval(310, 160, 50, 30);
    }
}
