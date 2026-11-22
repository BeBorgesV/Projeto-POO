package view;

import java.awt.Component;
import java.io.File;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Escolha do arquivo .txt de uma partida salva (4ª iteração), com o
 * JFileChooser do Swing. Usado pela janela inicial (Continuar) e pela janela
 * do jogo (Salvar partida); devolve só o caminho, quem lê e grava é o Model.
 */
class SeletorDePartida {
	private static final String EXTENSAO = ".txt";

	private SeletorDePartida() {
	}

	/** Caminho da partida a continuar, ou null se o jogador cancelou. */
	static String abrir(Component pai) {
		JFileChooser seletor = novoSeletor();
		if (seletor.showOpenDialog(pai) != JFileChooser.APPROVE_OPTION) {
			return null;
		}
		return seletor.getSelectedFile().getPath();
	}

	/**
	 * Caminho onde salvar (com ".txt" no fim), ou null se o jogador cancelou
	 * ou não quis substituir um arquivo que já existe.
	 */
	static String salvar(Component pai) {
		JFileChooser seletor = novoSeletor();
		seletor.setSelectedFile(new File("partida" + EXTENSAO));
		if (seletor.showSaveDialog(pai) != JFileChooser.APPROVE_OPTION) {
			return null;
		}
		String caminho = seletor.getSelectedFile().getPath();
		if (!caminho.toLowerCase().endsWith(EXTENSAO)) {
			caminho += EXTENSAO;
		}
		// substituir apaga a partida salva antes: pede confirmação
		if (new File(caminho).exists()
				&& !perguntar(pai, "Já existe " + new File(caminho).getName() + ". Substituir?", "Salvar partida")) {
			return null;
		}
		return caminho;
	}

	/** Pergunta de sim ou não com os botões em português; true para "Sim". */
	static boolean perguntar(Component pai, String pergunta, String titulo) {
		Object[] opcoes = { "Sim", "Não" };
		return JOptionPane.showOptionDialog(pai, pergunta, titulo, JOptionPane.YES_NO_OPTION,
				JOptionPane.QUESTION_MESSAGE, null, opcoes, opcoes[0]) == 0;
	}

	private static JFileChooser novoSeletor() {
		JFileChooser seletor = new JFileChooser(new File(System.getProperty("user.dir")));
		seletor.setFileFilter(new FileNameExtensionFilter("Partida salva (*" + EXTENSAO + ")", "txt"));
		return seletor;
	}
}
