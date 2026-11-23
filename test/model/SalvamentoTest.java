package model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Salvamento e recuperação de uma partida (4ª iteração).
 *
 * O arquivo guarda a semente do sorteio, as cores e a lista de jogadas; ao
 * carregar, o Jogo refaz as jogadas. Os testes comparam uma "foto" de tudo o
 * que a fachada informa antes de salvar e depois de carregar.
 */
public class SalvamentoTest {
	private static final int DEFAULT_TIMEOUT = 10000;
	private static final String[] CINCO_HERDEIROS = { "Verde", "Preto", "Vermelho", "Amarelo", "Azul" };

	/** Pasta temporária do JUnit 4, apagada no fim de cada teste. */
	@Rule
	public TemporaryFolder pasta = new TemporaryFolder();

	// ---------------- testes ----------------

	/** Salvo no início de uma vez: carregar em outra instância (outra semente) reproduz tudo. */
	@Test(timeout = DEFAULT_TIMEOUT)
	public void carregarReproduzAPartidaNoInicioDaVez() throws IOException {
		Jogo jogo = Jogo.reiniciarParaTeste(new Random(7));
		jogo.iniciarPartida("VERMELHO", "AZUL");
		jogarAoAcaso(jogo, new Random(70), 40);
		irAteOInicioDaVez(jogo, new Random(71));
		List<String> antes = foto(jogo);
		File arquivo = pasta.newFile("partida.txt");

		jogo.salvar(arquivo.getPath());
		Jogo outro = Jogo.reiniciarParaTeste(new Random(999));
		outro.carregar(arquivo.getPath());

		assertEquals(antes, foto(outro));
		assertFalse(outro.turnoEmAndamento());
		assertTrue(outro.podeSalvar());
	}

	/** Salvar só é possível antes de o jogador da vez começar; volta a ser possível na vez seguinte. */
	@Test(timeout = DEFAULT_TIMEOUT)
	public void salvarSoAntesDeOJogadorComecar() throws IOException {
		Jogo jogo = Jogo.reiniciarParaTeste(new Random(4));
		jogo.iniciarPartida("VERMELHO", "AZUL");
		assertTrue(jogo.podeSalvar());
		jogo.escolherConselheiroSecreto(0);
		assertFalse(jogo.podeSalvar());
		jogo.ativarColuna("VERMELHA");
		assertFalse(jogo.podeSalvar());
		irAteOInicioDaVez(jogo, new Random(40));
		assertTrue(jogo.podeSalvar());
	}

	/** Depois que o jogador começou a jogar, salvar é recusado e nada é gravado. */
	@Test(timeout = DEFAULT_TIMEOUT, expected = JogadaInvalidaException.class)
	public void salvarDepoisDeComecarEhRecusado() throws IOException {
		Jogo jogo = Jogo.reiniciarParaTeste(new Random(4));
		jogo.iniciarPartida("VERMELHO", "AZUL");
		jogo.escolherConselheiroSecreto(0);
		jogo.salvar(new File(pasta.getRoot(), "partida.txt").getPath());
	}

	/** Carregar na mesma instância (a dos observadores da View) volta ao ponto salvo. */
	@Test(timeout = DEFAULT_TIMEOUT)
	public void carregarNaMesmaInstanciaVoltaAoPontoSalvo() throws IOException {
		Jogo jogo = Jogo.reiniciarParaTeste(new Random(3));
		jogo.iniciarPartida("VERDE", "PRETO", "AMARELO");
		List<String> antes = foto(jogo);
		File arquivo = pasta.newFile("partida.txt");
		jogo.salvar(arquivo.getPath());

		jogo.escolherConselheiroSecreto(1);
		jogo.ativarColuna("VERDE");
		assertNotEquals(antes, foto(jogo));
		jogo.carregar(arquivo.getPath());

		assertEquals(antes, foto(jogo));
	}

	/** Durante a carga os observadores não recebem cada jogada: só 1 aviso no fim. */
	@Test(timeout = DEFAULT_TIMEOUT)
	public void carregarAvisaOsObservadoresUmaVezSo() throws IOException {
		Jogo jogo = Jogo.reiniciarParaTeste(new Random(5));
		jogo.iniciarPartida("VERMELHO", "AZUL");
		jogarAoAcaso(jogo, new Random(50), 40);
		irAteOInicioDaVez(jogo, new Random(51));
		File arquivo = pasta.newFile("partida.txt");
		jogo.salvar(arquivo.getPath());
		final int[] avisos = { 0 };
		jogo.add(new ObservadorIF() {
			@Override
			public void notify(ObservadoIF o) {
				avisos[0]++;
			}
		});

		jogo.carregar(arquivo.getPath());

		assertEquals(1, avisos[0]);
	}

	/**
	 * Um "robô" faz centenas de jogadas válidas ao acaso com os 5 herdeiros,
	 * salva e carrega: a partida recuperada é idêntica. Também confere que
	 * vários tipos de jogada foram gravados (cobre a leitura de cada um).
	 */
	@Test(timeout = 60000)
	public void partidasAleatoriasSaoRecuperadasIguais() throws IOException {
		Set<String> tiposGravados = new HashSet<>();
		for (int semente = 1; semente <= 6; semente++) {
			Jogo jogo = Jogo.reiniciarParaTeste(new Random(semente));
			jogo.iniciarPartida(CINCO_HERDEIROS);
			jogarAoAcaso(jogo, new Random(semente * 31L), 1500);
			irAteOInicioDaVez(jogo, new Random(semente * 17L));
			if (!jogo.podeSalvar()) {
				continue; // partida acabou: não há mais vez para salvar
			}
			List<String> antes = foto(jogo);
			File arquivo = pasta.newFile("partida" + semente + ".txt");

			jogo.salvar(arquivo.getPath());
			Jogo outro = Jogo.reiniciarParaTeste(new Random(-semente));
			outro.carregar(arquivo.getPath());

			assertEquals("semente " + semente, antes, foto(outro));
			for (String linha : Files.readAllLines(arquivo.toPath(), StandardCharsets.US_ASCII)) {
				for (char c : linha.toCharArray()) {
					assertTrue("caractere fora do ASCII: " + linha, c < 128);
				}
				tiposGravados.add(linha.split(";")[0]);
			}
		}
		// só usarBonus não aparece: exige peça de bônus de ação, rara nessas partidas
		for (String tipo : Arrays.asList("escolherConselheiroSecreto", "escolherPeao", "ativarColuna", "mover",
				"pegarTributo", "moverKhan", "atacarCidade", "construirYurt", "comprarMelhoria",
				"pegarMelhoriaGratis", "entregarTesouros", "trocarCavaloPorEspada", "pegarTesouroComMoeda",
				"encerrarTurno")) {
			assertTrue("nenhuma jogada " + tipo + " em " + tiposGravados, tiposGravados.contains(tipo));
		}
	}

	/** Arquivo que não é de partida salva: IOException, sem mexer em nada. */
	@Test(timeout = DEFAULT_TIMEOUT, expected = IOException.class)
	public void arquivoQueNaoEhPartidaLancaIOException() throws IOException {
		File arquivo = pasta.newFile("lixo.txt");
		Files.write(arquivo.toPath(), Arrays.asList("qualquer coisa"), StandardCharsets.UTF_8);
		Jogo.reiniciarParaTeste(new Random(1)).carregar(arquivo.getPath());
	}

	/** Jogada impossível no arquivo: IOException que diz a linha. */
	@Test(timeout = DEFAULT_TIMEOUT)
	public void jogadaInvalidaNoArquivoInformaALinha() throws IOException {
		Jogo jogo = Jogo.reiniciarParaTeste(new Random(2));
		jogo.iniciarPartida("VERMELHO", "AZUL");
		File arquivo = pasta.newFile("partida.txt");
		jogo.salvar(arquivo.getPath());
		List<String> linhas = new ArrayList<>(Files.readAllLines(arquivo.toPath(), StandardCharsets.UTF_8));
		linhas.add("mover;Lugar que nao existe");
		Files.write(arquivo.toPath(), linhas, StandardCharsets.UTF_8);

		try {
			Jogo.reiniciarParaTeste(new Random(2)).carregar(arquivo.getPath());
			throw new AssertionError("deveria lançar IOException");
		} catch (IOException e) {
			assertTrue(e.getMessage(), e.getMessage().contains("linha " + linhas.size()));
		}
	}

	/** Arquivo que não existe: IOException. */
	@Test(timeout = DEFAULT_TIMEOUT, expected = IOException.class)
	public void arquivoInexistenteLancaIOException() throws IOException {
		Jogo.reiniciarParaTeste(new Random(1)).carregar(new File(pasta.getRoot(), "nao-existe.txt").getPath());
	}

	// ---------------- auxiliares ----------------

	/** Tudo o que a fachada informa sobre a partida, numa lista de textos. */
	private static List<String> foto(Jogo j) {
		List<String> f = new ArrayList<>();
		f.add("vez " + j.corDaVez() + " turno " + j.turnoEmAndamento() + " coluna " + j.colunaAtivada());
		f.add("restam " + j.movimentosRestantes() + " " + j.acoesDeTributoRestantes() + " khan " + j.khanPendente());
		f.add("virtuais " + j.moedasVirtuais() + " " + j.espadasVirtuais() + " " + j.yurtsVirtuais() + " "
				+ j.tesourosVirtuais());
		f.add("gratis " + j.melhoriasGratisPendentes() + " area " + j.melhoriasDisponiveis() + " pilha "
				+ j.melhoriasNaPilha());
		f.add("abertos " + j.conselheirosAbertos() + " neutra " + j.fichaNeutra() + " khan em " + j.localDoKhan());
		f.add("destinos " + j.destinosDoPeao() + " " + j.provinciasParaTributo() + " " + j.cidadesAtacaveis());
		f.add("fim " + j.fimDePartidaDisparado() + " " + j.rodadaFinal() + " " + j.partidaEncerrada() + " "
				+ j.vencedores());
		for (String cor : j.cores()) {
			StringBuilder s = new StringBuilder(cor);
			for (int p = 0; p < j.quantidadeDePeoes(cor); p++) {
				s.append(" peao ").append(j.posicaoDoPeao(cor, p));
			}
			s.append(" ativo ").append(j.peaoAtivo(cor));
			for (String t : Arrays.asList("MOEDA", "ESPADA", "YURT")) {
				s.append(' ').append(t).append(j.tributosDe(cor, t));
			}
			for (String t : j.tiposDeTesouro()) {
				s.append(' ').append(t).append(j.tesourosDoTipo(cor, t));
			}
			s.append(" yurts ").append(j.yurtsDisponiveisDe(cor)).append(" votos ").append(j.votosDe(cor));
			s.append(" usadas ").append(j.colunasUsadasDe(cor));
			for (String c : j.colunas()) {
				s.append(' ').append(c).append(j.melhoriasDe(cor, c));
			}
			s.append(" secretos ").append(j.conselheirosSecretosDe(cor)).append(" bonus ")
					.append(j.bonusGuardadosDe(cor)).append(j.bonusObtidosDe(cor));
			if (j.partidaEncerrada()) {
				s.append(" final ").append(j.votosFinaisDe(cor));
			}
			f.add(s.toString());
		}
		for (String p : j.paradas()) {
			f.add(p + " yurts " + j.yurtsEm(p));
		}
		for (String c : j.conselheiros()) {
			f.add(c + " bonus " + j.bonusDoConselheiro(c));
		}
		for (String p : j.provincias()) {
			f.add(p + " " + j.pecasNaProvincia(p) + " " + j.tributoDaProvincia(p));
		}
		for (String c : j.cidades()) {
			f.add(c + " " + j.cidadeRevelada(c) + " " + j.tesourosDaCidade(c) + " " + j.conquistadorDe(c));
		}
		return f;
	}

	/** Faz até {@code passos} tentativas de jogada válida escolhidas ao acaso (as inválidas são ignoradas). */
	private static void jogarAoAcaso(Jogo j, Random r, int passos) {
		List<String> colunas = new ArrayList<>(j.colunas());
		for (int i = 0; i < passos && !j.partidaEncerrada(); i++) {
			try {
				if (!j.turnoEmAndamento()) {
					String cor = j.corDaVez();
					if (j.precisaEscolherSecreto(cor)) {
						j.escolherConselheiroSecreto(r.nextInt(2));
					}
					if (j.quantidadeDePeoes(cor) > 1 && r.nextBoolean()) {
						j.escolherPeao(1 - j.peaoAtivo(cor));
					}
					Collections.shuffle(colunas, r);
					j.ativarColuna(colunas.get(0));
					continue;
				}
				switch (r.nextInt(13)) {
				case 0:
				case 1:
				case 2:
					j.mover(umDe(j.destinosDoPeao(), r));
					break;
				case 3:
					j.pegarTributo(umDe(j.provinciasParaTributo(), r));
					break;
				case 4:
					j.moverKhan(umDe(j.destinosDoKhan(), r));
					break;
				case 5:
					String cidade = umDe(j.cidadesAtacaveis(), r);
					j.atacarCidade(cidade, umDe(j.tesourosDaCidade(cidade), r));
					break;
				case 6:
					j.construirYurt(umDe(j.paradasParaYurt(), r));
					break;
				case 7:
					j.comprarMelhoria(r.nextInt(6) - 1, r.nextBoolean() ? "" : umDe(colunas.subList(0, 3), r));
					break;
				case 8:
					j.pegarMelhoriaGratis(r.nextInt(6) - 1);
					break;
				case 9:
					j.entregarTesouros(umDe(j.conselheirosParaEntrega(), r));
					break;
				case 10:
					j.usarBonus(umDe(j.bonusGuardadosDe(j.corDaVez()), r));
					break;
				case 11:
					if (r.nextBoolean()) {
						j.trocarCavaloPorEspada();
					} else {
						String revelada = umDe(j.cidadesDisponiveis(), r);
						j.pegarTesouroComMoeda(revelada, umDe(j.tesourosDaCidade(revelada), r));
					}
					break;
				default:
					if (j.khanPendente()) {
						j.moverKhan(umDe(j.destinosDoKhan(), r));
					}
					j.encerrarTurno();
					break;
				}
			} catch (JogadaInvalidaException e) {
				// jogada recusada pelas regras: o robô tenta outra
			}
		}
	}

	/** Continua jogando ao acaso até o jogador da vez ainda não ter começado (onde se pode salvar). */
	private static void irAteOInicioDaVez(Jogo j, Random r) {
		for (int i = 0; i < 20000 && !j.podeSalvar() && !j.partidaEncerrada(); i++) {
			jogarAoAcaso(j, r, 1);
		}
	}

	private static String umDe(List<String> opcoes, Random r) {
		if (opcoes.isEmpty()) {
			throw new JogadaInvalidaException("sem opções");
		}
		return opcoes.get(r.nextInt(opcoes.size()));
	}
}
