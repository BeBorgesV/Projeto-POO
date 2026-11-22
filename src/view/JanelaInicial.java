package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * 1ª janela (2ª iteração, Figura 1): começar uma partida nova ou continuar
 * uma salva em arquivo (4ª iteração). O arquivo é escolhido com
 * {@link SeletorDePartida}; se não der para carregar, o motivo aparece num
 * rótulo embaixo, sem caixa de diálogo.
 */
public class JanelaInicial extends JFrame {
	private static final long serialVersionUID = 1L;

	public static final String NOVO_JOGO = "NOVO_JOGO";
	public static final String CONTINUAR = "CONTINUAR";

	/** Lado máximo da imagem; em tela baixa ela encolhe para a janela caber. */
	private static final int LADO = 700;
	/** Altura da tela que fica para a barra de título, os botões e a mensagem. */
	private static final int RESTO_DA_JANELA = 140;

	private final JButton novo = new JButton("Novo jogo");
	private final JButton continuar = new JButton("Continuar");
	private final JLabel mensagem = new JLabel(" ", SwingConstants.CENTER);

	/** Fundo com a imagem do tabuleiro, desenhada com drawImage(). */
	private static class Fundo extends JPanel {
		private static final long serialVersionUID = 1L;
		private final Image imagem = new Imagens().get("tabuleiro.jpg");

		Fundo(int lado) {
			setPreferredSize(new Dimension(lado, lado));
		}

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			g.drawImage(imagem, 0, 0, getWidth(), getHeight(), null);
		}
	}

	public JanelaInicial() {
		super("Herdeiros de Khan - Início");
		novo.setActionCommand(NOVO_JOGO);
		continuar.setActionCommand(CONTINUAR);
		JPanel botoes = new JPanel(new FlowLayout());
		botoes.add(novo);
		botoes.add(continuar);
		mensagem.setForeground(new Color(170, 0, 0));
		JPanel embaixo = new JPanel(new BorderLayout());
		embaixo.add(botoes, BorderLayout.CENTER);
		embaixo.add(mensagem, BorderLayout.SOUTH);
		int alturaDaTela = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().height;
		int lado = Math.min(LADO, alturaDaTela - RESTO_DA_JANELA);
		mensagem.setPreferredSize(new Dimension(lado, 36)); // texto longo quebra a linha em vez de alargar
		add(new Fundo(lado), BorderLayout.CENTER);
		add(embaixo, BorderLayout.SOUTH);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setResizable(false);
		pack();
		setLocationRelativeTo(null);
	}

	public void adicionarTratadorDosBotoes(ActionListener tratador) {
		novo.addActionListener(tratador);
		continuar.addActionListener(tratador);
	}

	/** Pergunta qual partida salva continuar; null se o jogador cancelou. */
	public String escolherPartidaSalva() {
		return SeletorDePartida.abrir(this);
	}

	public void mostrarMensagem(String texto) {
		mensagem.setText("<html>" + texto + "</html>");
	}
}
