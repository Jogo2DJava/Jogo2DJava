package flappybird.ui;

import flappybird.game.Game;
import flappybird.utils.GameConfig;

import javax.swing.JFrame;
import java.awt.Dimension;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Janela principal do jogo.
 *
 * <p><strong>Pilar da POO — Herança:</strong>
 * Herda de {@link JFrame} (Swing), reaproveitando a infraestrutura de janelas do sistema operacional
 * e configurando os elementos específicos da aplicação.</p>
 */
public class GameWindow extends JFrame {

    private final GamePanel gamePanel;
    private boolean fullscreen;
    private Point windowedLocation;
    private Dimension windowedSize;

    public GameWindow() {
        super(GameConfig.TITLE);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(true);

        Game game = new Game();
        this.fullscreen = false;
        this.gamePanel = new GamePanel(game);
        this.gamePanel.getInputHandler().setOnToggleFullscreen(this::toggleFullscreen);
        add(gamePanel);

        pack();
        setLocationRelativeTo(null);

        // Garante foco no painel ao abrir e libera recursos de áudio ao fechar a janela
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                gamePanel.requestFocusInWindow();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                gamePanel.stopGameLoop();
                gamePanel.disposeAudio();
            }
        });

        // Inicia o Game Loop após a criação da interface
        gamePanel.startGameLoop();
    }

    /**
     * Alterna entre o modo janela padrão e o modo tela cheia (Full Screen).
     */
    public void toggleFullscreen() {
        setFullscreen(!fullscreen);
    }

    /**
     * Define explicitamente o modo de exibição entre tela cheia e janela.
     *
     * @param enable {@code true} para ativar tela cheia; {@code false} para modo janela.
     */
    public void setFullscreen(boolean enable) {
        if (this.fullscreen == enable) {
            return;
        }

        this.fullscreen = enable;
        GraphicsDevice gd = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();

        dispose(); // Necessário para alterar decoração (undecorated) no Swing

        if (enable) {
            this.windowedLocation = getLocation();
            this.windowedSize = getSize();
            setUndecorated(true);
            try {
                if (gd.isFullScreenSupported()) {
                    gd.setFullScreenWindow(this);
                } else {
                    setExtendedState(JFrame.MAXIMIZED_BOTH);
                    setVisible(true);
                }
            } catch (Exception e) {
                setExtendedState(JFrame.MAXIMIZED_BOTH);
                setVisible(true);
            }
        } else {
            if (gd.getFullScreenWindow() == this) {
                gd.setFullScreenWindow(null);
            }
            setUndecorated(false);
            setExtendedState(JFrame.NORMAL);
            if (windowedSize != null) {
                setSize(windowedSize);
            } else {
                pack();
            }
            if (windowedLocation != null) {
                setLocation(windowedLocation);
            } else {
                setLocationRelativeTo(null);
            }
            setVisible(true);
        }

        gamePanel.requestFocusInWindow();
    }

    public boolean isFullscreen() {
        return fullscreen;
    }

    public GamePanel getGamePanel() {
        return gamePanel;
    }
}
