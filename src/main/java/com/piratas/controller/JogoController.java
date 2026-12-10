package com.piratas.controller;

import com.piratas.model.Carta;
import com.piratas.model.Personagem;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/jogo")
@CrossOrigin(origins = "*")
@SuppressWarnings({"unchecked", "rawtypes"})
public class JogoController {

    private final Map<String, Personagem> herois = new LinkedHashMap<>();
    private final List inimigos = new ArrayList<>();
    private final List ordemTurnos = new ArrayList<>();
    private int indiceTurnoAtual = 0;
    private int numeroRodada = 1;
    private String faseJogo = "EXPLORACAO"; // EXPLORACAO, COMBATE, VITORIA, DERROTA

    private final List<String> logs = new ArrayList<>();
    private final List armadilhasAtivas = new ArrayList<>();
    private final List cartasNaMesa = new ArrayList<>();
    private final Set<String> improvisosUsadosBatalha = new HashSet<>();
    private Map<String, Object> solicitacaoImprovisoAtiva = null;
    private Map<String, Object> eventoExploracaoAtivo = new LinkedHashMap<>();
    private Map<String, Object> ultimoEventoVisual = new LinkedHashMap<>();
    private long contadorEventos = 0;

    private final Map<String, List<Carta>> estoqueTaverna = new LinkedHashMap<>();
    private String cenarioAtual = "porto";
    private String cenarioTitulo = "Porto Pirata — Docas da Alvorada";
    private final Random random = new Random();

    public JogoController() {
        inicializarJogo();
    }

    private void inicializarJogo() {
        herois.clear();
        inimigos.clear();
        ordemTurnos.clear();
        logs.clear();
        armadilhasAtivas.clear();
        cartasNaMesa.clear();
        improvisosUsadosBatalha.clear();
        solicitacaoImprovisoAtiva = null;
        ultimoEventoVisual.clear();
        indiceTurnoAtual = 0;
        numeroRodada = 1;
        faseJogo = "EXPLORACAO";

        Personagem lua = new Personagem("lua", "Lua", "Olhos de Águia", "Atiradora & Arqueóloga", "/imagens/lua.jpg", 20, 3, 1, 5);
        montarBaralhoInicialLua(lua);

        Personagem kyan = new Personagem("kyan", "Kyan", "O Lobo Branco", "Carpinteiro & Machado Rúnico", "/imagens/kyan.jpg", 24, 3, 2, 3);
        montarBaralhoInicialKyan(kyan);

        Personagem zafira = new Personagem("zafira", "Zafira", "Dançarina dos Ventos", "Navegadora & Leques Laminados", "/imagens/zafira.jpg", 22, 3, 1, 4);
        montarBaralhoInicialZafira(zafira);

        herois.put("lua", lua);
        herois.put("kyan", kyan);
        herois.put("zafira", zafira);

        for (String hId : herois.keySet()) {
            renovarEstoqueTaverna(hId);
        }

        definirEventoExploracaoInterno("bau_trancado", "Baú Corsário Acorrentado", "Um baú reforçado com correntes de ferro repousa no convés.", "🔒", 6, 15);
        adicionarInimigoInterno("Capitão Morgano — Corsário", 45, 5, 1, 4, "corsario");
        recalcularOrdemTurnos();
        registrarLog("🧭 Tripulação desembarcou em " + cenarioTitulo + ". Fase de Exploração ativa!");
    }

    // ==================== BARALHOS INICIAIS (8 CARTAS) ====================

    private void montarBaralhoInicialLua(Personagem p) {
        p.getBaralho().clear();
        for (int i = 0; i < 3; i++) {
            p.getBaralho().add(new Carta("lua_b1", "Tiro Rápido", "ATAQUE", "COMUM", 1, "", true, 1, 4, "TIRO", "Disparo ágil: causa 4 + ATK de dano.", ""));
            p.getBaralho().add(new Carta("lua_b2", "Passo de Escavação", "DEFESA", "COMUM", 1, "", true, 1, 4, "ESCUDO", "Esquiva tática: concede +4 de Escudo.", ""));
        }
        p.getBaralho().add(new Carta("lua_b3", "Disparo de Precisão", "ATAQUE", "COMUM", 1, "", true, 2, 7, "CRITICO_SEM_ESCUDO", "Causa 7 + ATK de dano (+4 crítico se o alvo estiver sem Escudo).", ""));
        p.getBaralho().add(new Carta("lua_b4", "Armadilha de Ruína", "ARMADILHA", "COMUM", 1, "", true, 1, 6, "ARMADILHA_VULN", "Carta oculta: causa 6 de dano e aplica Vulnerável ao atacante.", ""));
    }

    private void montarBaralhoInicialKyan(Personagem p) {
        p.getBaralho().clear();
        for (int i = 0; i < 3; i++) {
            p.getBaralho().add(new Carta("kyan_b1", "Talho de Machado", "ATAQUE", "COMUM", 1, "", true, 1, 4, "CORTE", "Golpe firme: causa 4 + ATK de dano.", ""));
            p.getBaralho().add(new Carta("kyan_b2", "Escora de Carvalho", "DEFESA", "COMUM", 1, "", true, 1, 5, "ESCUDO", "Bloqueio reforçado: concede +5 de Escudo.", ""));
        }
        p.getBaralho().add(new Carta("kyan_b3", "Aparar com o Cabo", "DEFESA", "COMUM", 1, "", true, 1, 3, "CONTRA_ATAQUE", "Concede +3 de Escudo e devolve 4 de dano ao sofrer ataques nesta rodada.", ""));
        p.getBaralho().add(new Carta("kyan_b4", "Golpe do Machado Rúnico", "ATAQUE", "COMUM", 1, "", true, 2, 7, "BONUS_ESCUDO", "Causa 7 + ATK de dano (+4 se Kyan tiver Escudo ativo).", ""));
    }

    private void montarBaralhoInicialZafira(Personagem p) {
        p.getBaralho().clear();
        for (int i = 0; i < 2; i++) {
            p.getBaralho().add(new Carta("zaf_b1", "Lâmina de Vento", "ATAQUE", "COMUM", 1, "PERFURAR", true, 1, 4, "PERFURAR", "Corte aéreo que ignora Escudo e causa 4 + ATK de dano.", ""));
            p.getBaralho().add(new Carta("zaf_b3", "Brisa Revigorante", "SUPORTE", "COMUM", 1, "", true, 1, 5, "CURA_ALIADO", "Restaura 5 PV do pirata selecionado com ervas marítimas.", ""));
        }
        for (int i = 0; i < 3; i++) {
            p.getBaralho().add(new Carta("zaf_b2", "Barreira de Vendaval", "DEFESA", "COMUM", 1, "", true, 1, 4, "ESCUDO", "Corrente protetora: concede +4 de Escudo.", ""));
        }
        p.getBaralho().add(new Carta("zaf_b4", "Leitura de Corrente", "CONTROLE", "COMUM", 1, "", true, 1, 0, "VULNERAVEL", "Expõe a brecha do alvo: aplica Vulnerável (+50% no próximo ataque).", ""));
    }

    // ==================== ACERVO DE PROGRESSÃO & TAVERNA ====================

    private List<Carta> getPoolClasse(String personagemId) {
        List<Carta> pool = new ArrayList<>();
        switch (personagemId) {
            case "lua" -> {
                pool.add(new Carta("lua_t1_1", "Instinto de Exploradora", "SUPORTE", "COMUM", 1, "EFEMERA", false, 0, 1, "EP_E_COMPRA", "Efêmera. Concede +1 EP neste turno e compra 1 carta.", ""));
                pool.add(new Carta("lua_t1_2", "Ungüento de Tumba", "SUPORTE", "COMUM", 1, "USO_UNICO", false, 1, 5, "CURA_PROPRIA", "Uso Único. Lua restaura 5 PV em si mesma.", ""));
                pool.add(new Carta("lua_t1_3", "Tiro de Advertência", "ATAQUE", "COMUM", 1, "", false, 1, 4, "ENFRAQUECER", "Causa 4 + ATK de dano e reduz o ATK do inimigo em -2.", ""));
                pool.add(new Carta("lua_t1_4", "Recarga Rápida", "SUPORTE", "COMUM", 1, "", false, 1, 4, "COMPRA_2_ESCUDO", "Compra 2 cartas e ganha +4 de Escudo.", ""));
                pool.add(new Carta("lua_t1_5", "Bala Perfurante", "ATAQUE", "INCOMUM", 1, "PERFURAR", false, 2, 6, "PERFURAR_COMPRA", "Causa 6 + ATK ignorando Escudo. Compra 1 carta.", ""));
                pool.add(new Carta("lua_t1_6", "Vaso de Óleo Antigo", "ATAQUE", "INCOMUM", 1, "USO_UNICO", false, 2, 5, "AOE_QUEIMADURA", "Uso Único. Causa 5 + ATK a todos os inimigos e +2 Queimadura.", ""));

                pool.add(new Carta("lua_t2_1", "Pólvora de Relíquia", "ATAQUE", "RARA", 2, "CRESCIMENTO", false, 2, 7, "CRESCIMENTO_DANO", "Causa 7 + ATK. Crescimento: +4 dano cada vez que for ancorada.", ""));
                pool.add(new Carta("lua_t2_2", "Lente de Decifração", "SUPORTE", "RARA", 2, "", false, 1, 4, "ANCORA_EXTRA", "Concede +4 de Escudo e permite ancorar até 2 cartas neste turno.", ""));
                pool.add(new Carta("lua_t2_3", "Mecanismo de Dardos", "ARMADILHA", "INCOMUM", 2, "", false, 1, 7, "ARMADILHA_VULN", "Carta oculta: causa 7 de dano e aplica Vulnerável ao atacante.", ""));
                pool.add(new Carta("lua_t2_4", "Tiro Ricochete", "ATAQUE", "INCOMUM", 2, "", false, 2, 5, "AOE_LEVE", "Causa 5 + ATK de dano em todos os inimigos em campo.", ""));
                pool.add(new Carta("lua_t2_5", "Diário de Campo", "SUPORTE", "COMUM", 2, "", false, 1, 2, "COMPRA_2", "Compra 2 cartas e ganha +2 de Bônus de Improviso.", ""));

                pool.add(new Carta("lua_t3_1", "Disparo do Canhão Ancestral", "ATAQUE", "RARA", 3, "", false, 3, 15, "TIRO_PESADO", "Impacto devastador: causa 15 + ATK de dano ao alvo.", ""));
                pool.add(new Carta("lua_t3_2", "Munição Rúnica Escavada", "SUPORTE", "RARA", 3, "", false, 1, 3, "BUFF_PERFURAR", "Seus ataques neste turno ignoram Escudo e ganham +3 ATK.", ""));
                pool.add(new Carta("lua_t3_3", "Manto do Faraó Marinho", "DEFESA", "RARA", 3, "USO_UNICO", false, 2, 14, "ESCUDO", "Uso Único. Concede +14 de Escudo protetor.", ""));
            }
            case "kyan" -> {
                pool.add(new Carta("kyan_t1_1", "Barricada de Convés", "DEFESA", "COMUM", 1, "", false, 1, 6, "PROVOCAR", "Concede +6 de Escudo e atrai os ataques inimigos para Kyan.", ""));
                pool.add(new Carta("kyan_t1_2", "Fúria da Bigorna", "ATAQUE", "COMUM", 1, "EFEMERA", false, 0, 3, "COMBO_CARTAS", "Efêmera. Causa 3 de dano por cada carta já jogada neste turno.", ""));
                pool.add(new Carta("kyan_t1_3", "Golpe de Cunha", "ATAQUE", "COMUM", 1, "", false, 1, 5, "QUEBRA_ESCUDO", "Causa 5 + ATK de dano (+4 extra se o inimigo tiver Escudo).", ""));
                pool.add(new Carta("kyan_t1_4", "Rebite de Ferro", "DEFESA", "COMUM", 1, "", false, 1, 4, "ESCUDO_DEF", "Concede +4 de Escudo e +2 DEF neste combate.", ""));
                pool.add(new Carta("kyan_t1_5", "Giro do Lenhador", "ATAQUE", "INCOMUM", 1, "", false, 2, 5, "AOE_ESCUDO", "Causa 5 + ATK a todos os inimigos e gera +3 Escudo por alvo.", ""));
                pool.add(new Carta("kyan_t1_6", "Tala Improvisada", "SUPORTE", "INCOMUM", 1, "USO_UNICO", false, 1, 6, "CURA_E_COMPRA", "Uso Único. Kyan restaura 6 PV em si mesmo e compra 1 carta.", ""));

                pool.add(new Carta("kyan_t2_1", "Runa Desperta", "ATAQUE", "RARA", 2, "CRESCIMENTO", false, 2, 11, "CRESCIMENTO_CUSTO", "Causa 11 + ATK. Crescimento: custa -1 EP a cada turno ancorada.", ""));
                pool.add(new Carta("kyan_t2_2", "Bastião de Madeira-Ferro", "DEFESA", "INCOMUM", 2, "", false, 2, 10, "ESCUDO", "Ergue muralha naval: concede +10 de Escudo.", ""));
                pool.add(new Carta("kyan_t2_3", "Impacto Sísmico", "ATAQUE", "INCOMUM", 2, "", false, 2, 7, "ATORDOAR", "Causa 7 + ATK de dano e Atordoa o inimigo na próxima rodada.", ""));
                pool.add(new Carta("kyan_t2_4", "Martelo e Formão", "SUPORTE", "COMUM", 2, "", false, 1, 3, "BUFF_ATK", "Concede +3 ATK temporário e compra 1 carta.", ""));
                pool.add(new Carta("kyan_t2_5", "Juramento do Casco", "SUPORTE", "INCOMUM", 2, "", false, 1, 4, "ESCUDO_E_EP", "Concede +4 de Escudo e +1 EP imediato.", ""));

                pool.add(new Carta("kyan_t3_1", "Fúria do Machado Ancestral", "ATAQUE", "RARA", 3, "", false, 3, 6, "DANO_ESCUDO_ATUAL", "Causa dano igual ao Escudo atual de Kyan + 6 + ATK.", ""));
                pool.add(new Carta("kyan_t3_2", "Fortaleza Flutuante", "DEFESA", "RARA", 3, "USO_UNICO", false, 2, 8, "ESCUDO_GRUPO", "Uso Único. Concede +8 de Escudo para todos os piratas vivos.", ""));
                pool.add(new Carta("kyan_t3_3", "Cicatriz Rúnica", "ATAQUE", "RARA", 3, "", false, 1, 8, "ROUBO_VIDA", "Causa 8 + ATK de dano e restaura 4 PV em Kyan.", ""));
            }
            case "zafira" -> {
                pool.add(new Carta("zaf_t1_1", "Vento de Popa", "SUPORTE", "COMUM", 1, "EFEMERA", false, 0, 1, "DESCONTO_PROXIMA", "Efêmera. A próxima carta jogada neste turno custa -1 EP.", ""));
                pool.add(new Carta("zaf_t1_2", "Corte Cruzado de Leque", "ATAQUE", "COMUM", 1, "PERFURAR", false, 1, 5, "PERFURAR", "Golpe duplo de leques: causa 5 + ATK ignorando Escudo.", ""));
                pool.add(new Carta("zaf_t1_3", "Correntezas Favoráveis", "SUPORTE", "COMUM", 1, "", false, 1, 3, "ESCUDO_COMPRA", "Concede +3 de Escudo e compra 1 carta.", ""));
                pool.add(new Carta("zaf_t1_4", "Neblina Salgada", "CONTROLE", "COMUM", 1, "", false, 1, 2, "ENFRAQUECER", "Reduz o ATK do inimigo alvo em -2.", ""));
                pool.add(new Carta("zaf_t1_5", "Rajada Dispersora", "CONTROLE", "INCOMUM", 1, "", false, 1, 3, "DISPERSAR_COMPRA", "Remove o Escudo do inimigo alvo e compra 1 carta.", ""));
                pool.add(new Carta("zaf_t1_6", "Sextante & Ervas", "SUPORTE", "INCOMUM", 1, "USO_UNICO", false, 1, 4, "CURA_E_EP", "Uso Único. Restaura 4 PV de um aliado e dá +1 EP.", ""));

                pool.add(new Carta("zaf_t2_1", "Bálsamo dos Sete Mares", "SUPORTE", "RARA", 2, "CRESCIMENTO", false, 1, 4, "CRESCIMENTO_CURA", "Cura 4 PV e dá +3 Escudo. Crescimento: +2 ao ancorar.", ""));
                pool.add(new Carta("zaf_t2_2", "Dança dos Dois Leques", "ATAQUE", "RARA", 2, "PERFURAR", false, 2, 6, "AOE_ATORDOAR_VULN", "Causa 6 + ATK aéreo em área; atordoa inimigos Vulneráveis.", ""));
                pool.add(new Carta("zaf_t2_3", "Vórtice de Aço", "ATAQUE", "INCOMUM", 2, "PERFURAR", false, 2, 6, "RESGATAR_DESCARTE", "Causa 6 + ATK ignorando Escudo e puxa 1 carta do descarte.", ""));
                pool.add(new Carta("zaf_t2_4", "Carta Náutica Precisa", "SUPORTE", "INCOMUM", 2, "", false, 1, 3, "BUFF_GRUPO_ATK", "Concede +2 ATK temporário para toda a tripulação.", ""));
                pool.add(new Carta("zaf_t2_5", "Brisa Protetora", "SUPORTE", "COMUM", 2, "", false, 2, 4, "CURA_GRUPO", "Restaura 4 PV de todos os piratas vivos.", ""));

                pool.add(new Carta("zaf_t3_1", "Olho do Furacão", "DEFESA", "RARA", 3, "", false, 2, 8, "CONTRA_ATAQUE", "Concede +8 de Escudo e devolve 5 de dano a cada ataque recebido.", ""));
                pool.add(new Carta("zaf_t3_2", "Tufão Cortante", "ATAQUE", "RARA", 3, "PERFURAR", false, 3, 11, "AOE_PERFURAR", "Causa 11 + ATK aéreo em todos os inimigos ignorando Escudo.", ""));
                pool.add(new Carta("zaf_t3_3", "Rota das Estrelas", "SUPORTE", "RARA", 3, "USO_UNICO", false, 1, 2, "COMPRA_GRUPO", "Uso Único. Todos os piratas compram 2 cartas e ganham +1 EP.", ""));
            }
        }
        return pool;
    }

    private List<Carta> getPoolNeutroTaverna() {
        List<Carta> neutras = new ArrayList<>();
        neutras.add(new Carta("neu_1", "Bandagem de Linho", "SUPORTE", "COMUM", 1, "USO_UNICO", false, 0, 4, "CURA_PROPRIA", "Uso Único. Restaura 4 PV imediatamente.", ""));
        neutras.add(new Carta("neu_2", "Bomba de Fumaça", "DEFESA", "COMUM", 1, "USO_UNICO", false, 1, 7, "ESCUDO_COMPRA", "Uso Único. Concede +7 de Escudo e compra 1 carta.", ""));
        neutras.add(new Carta("neu_3", "Gancho de Abordagem", "ATAQUE", "INCOMUM", 1, "", false, 1, 5, "QUEBRA_ESCUDO", "Causa 5 + ATK e remove até 6 de Escudo do inimigo.", ""));
        neutras.add(new Carta("neu_4", "Bússola de Ouro", "SUPORTE", "RARA", 2, "EFEMERA", false, 1, 2, "COMPRA_2", "Efêmera. Compra 2 cartas e concede +2 de Bônus Improviso.", ""));
        return neutras;
    }

    private void renovarEstoqueTaverna(String personagemId) {
        Personagem p = herois.get(personagemId);
        if (p == null) return;
        int tierMax = p.getNivel() >= 5 ? 3 : (p.getNivel() >= 3 ? 2 : 1);

        List<Carta> classe = getPoolClasse(personagemId).stream()
            .filter(c -> c.getTier() <= tierMax)
            .collect(Collectors.toList());
        Collections.shuffle(classe, random);

        List<Carta> neutras = getPoolNeutroTaverna().stream()
            .filter(c -> c.getTier() <= tierMax)
            .collect(Collectors.toList());
        Collections.shuffle(neutras, random);

        List<Carta> estoque = new ArrayList<>();
        for (int i = 0; i < Math.min(3, classe.size()); i++) estoque.add(classe.get(i).clonarNovaInstancia());
        for (int i = 0; i < Math.min(2, neutras.size()); i++) estoque.add(neutras.get(i).clonarNovaInstancia());
        estoqueTaverna.put(personagemId, estoque);
    }

    private int getPrecoCarta(Carta c) {
        return switch (c.getRaridade()) {
            case "RARA" -> 45;
            case "INCOMUM" -> 28;
            default -> 16;
        };
    }

    // ==================== GESTÃO DE PILHAS DE COMPRA / MÃO / DESCARTE ====================

    private void prepararPilhasCombateHeroi(Personagem p) {
        p.getPilhaCompra().clear();
        p.getMao().clear();
        p.getPilhaDescarte().clear();
        p.getPilhaExilio().clear();

        for (Carta c : p.getBaralho()) {
            Carta copia = c.clonarNovaInstancia();
            copia.resetarEstadoCombate();
            p.getPilhaCompra().add(copia);
        }
        Collections.shuffle(p.getPilhaCompra(), random);
        p.setEp(p.getEpMax());
        p.setEscudo(0);
        p.setAtkTemp(0);
        p.setDefTemp(0);
        p.setAncorasPermitidasTurno(1);
        p.setCartasJogadasTurno(0);
        p.setDescontoProximoEp(0);
        p.setProvocarAtivo(false);
        p.setContraAtaqueDano(0);
        p.setIgnorarEscudoTurno(false);

        comprarCartas(p, 4);
    }

    private void comprarCartas(Personagem p, int quantidade) {
        for (int i = 0; i < quantidade; i++) {
            if (p.getMao().size() >= 8) break;
            if (p.getPilhaCompra().isEmpty()) {
                if (p.getPilhaDescarte().isEmpty()) break;
                p.getPilhaCompra().addAll(p.getPilhaDescarte());
                p.getPilhaDescarte().clear();
                Collections.shuffle(p.getPilhaCompra(), random);
            }
            p.getMao().add(p.getPilhaCompra().remove(0));
        }
    }

    private void iniciarTurnoHeroi(Personagem p) {
        p.setEp(p.getEpMax());
        p.setAncorasPermitidasTurno(1);
        p.setCartasJogadasTurno(0);
        p.setDescontoProximoEp(0);
        p.setProvocarAtivo(false);
        p.setContraAtaqueDano(0);
        p.setIgnorarEscudoTurno(false);
        comprarCartas(p, 4);
    }

    // ==================== DRAFT ÀS CEGAS PÓS-COMBATE ====================

    private void gerarOpcoesDraftHeroi(Personagem p) {
        p.getDraftOpcoes().clear();
        p.setDraftConcluido(false);
        if (p.isMortoNarrativo()) {
            p.setDraftConcluido(true);
            return;
        }

        Map<String, Long> contagem = p.getBaralho().stream()
            .collect(Collectors.groupingBy(Carta::getId, Collectors.counting()));

        List<Carta> elegiveis = getPoolClasse(p.getId()).stream()
            .filter(c -> !c.isBasica() && contagem.getOrDefault(c.getId(), 0L) < 2)
            .collect(Collectors.toList());

        if (elegiveis.isEmpty()) {
            elegiveis = new ArrayList<>(getPoolClasse(p.getId()));
        }

        Set<String> idsUsados = new HashSet<>();
        for (int i = 0; i < 3 && !elegiveis.isEmpty(); i++) {
            int roleta = random.nextInt(100);
            String raridadeAlvo;
            if (p.getNivel() >= 5) {
                raridadeAlvo = roleta < 25 ? "COMUM" : (roleta < 70 ? "INCOMUM" : "RARA");
            } else if (p.getNivel() >= 3) {
                raridadeAlvo = roleta < 45 ? "COMUM" : (roleta < 85 ? "INCOMUM" : "RARA");
            } else {
                raridadeAlvo = roleta < 65 ? "COMUM" : (roleta < 95 ? "INCOMUM" : "RARA");
            }

            List<Carta> filtradas = elegiveis.stream()
                .filter(c -> !idsUsados.contains(c.getId()) && c.getRaridade().equals(raridadeAlvo))
                .collect(Collectors.toList());
            if (filtradas.isEmpty()) {
                filtradas = elegiveis.stream().filter(c -> !idsUsados.contains(c.getId())).collect(Collectors.toList());
            }
            if (filtradas.isEmpty()) break;

            Carta sorteada = filtradas.get(random.nextInt(filtradas.size())).clonarNovaInstancia();
            idsUsados.add(sorteada.getId());
            p.getDraftOpcoes().add(sorteada);
        }
    }

    private boolean temInimigoVivo() {
        for (Object obj : inimigos) {
            Map<String, Object> i = (Map<String, Object>) obj;
            if ((int) i.get("pv") > 0) return true;
        }
        return false;
    }

    private void verificarFimDeCombate() {
        if (!"COMBATE".equals(faseJogo)) return;

        boolean algumHeroiVivo = herois.values().stream().anyMatch(h -> !h.isMortoNarrativo() && h.getPv() > 0);
        boolean algumInimigoVivo = temInimigoVivo();

        if (!algumHeroiVivo) {
            this.faseJogo = "DERROTA";
            cartasNaMesa.clear();
            registrarLog("🌑 DERROTA NARRATIVA: A tripulação caiu em combate! O Mestre conduzirá o desfecho da cena.");
        } else if (!algumInimigoVivo && !inimigos.isEmpty()) {
            this.faseJogo = "VITORIA";
            cartasNaMesa.clear();
            for (Personagem p : herois.values()) {
                if (!p.isMortoNarrativo()) {
                    p.setOuro(p.getOuro() + 10);
                    gerarOpcoesDraftHeroi(p);
                }
            }
            registrarLog("🏆 VITÓRIA! Todos os oponentes foram derrotados (+10g e Escolha de Cartas Misteriosas)!");
        }
    }

    // ==================== AUXILIARES DE CENA E INIMIGOS ====================

    private void definirEventoExploracaoInterno(String tipo, String titulo, String descricao, String icone, int resistencia, int recompensaOuro) {
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("ativo", true);
        ev.put("resolvido", false);
        ev.put("tipo", tipo);
        ev.put("titulo", titulo);
        ev.put("descricao", descricao);
        ev.put("icone", icone);
        ev.put("resistencia", resistencia);
        ev.put("resistenciaMax", resistencia);
        ev.put("recompensaOuro", recompensaOuro);
        this.eventoExploracaoAtivo = ev;
    }

    private void registrarEventoVisual(String tipo, String efeitoEspecial, String autorId, String autorNome,
                                       String alvoId, String alvoNome, String cartaNome,
                                       String valorDestaque, String mensagem) {
        contadorEventos++;
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("id", contadorEventos);
        ev.put("tipo", tipo);
        ev.put("efeitoEspecial", efeitoEspecial != null ? efeitoEspecial : "");
        ev.put("autorId", autorId != null ? autorId : "");
        ev.put("autor", autorNome != null ? autorNome : "");
        ev.put("alvoId", alvoId != null ? alvoId : "");
        ev.put("alvo", alvoNome != null ? alvoNome : "");
        ev.put("cartaNome", cartaNome != null ? cartaNome : "");
        ev.put("valorDestaque", valorDestaque != null ? valorDestaque : "");
        ev.put("mensagem", mensagem != null ? mensagem : "");
        this.ultimoEventoVisual = ev;
    }

    private void adicionarCartaMesa(String autor, String alvo, String cartaNome, String tipo, String efeito) {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("autor", autor);
        c.put("alvo", alvo);
        c.put("nome", cartaNome);
        c.put("tipo", tipo);
        c.put("efeito", efeito);
        cartasNaMesa.add(c);
        if (cartasNaMesa.size() > 5) cartasNaMesa.remove(0);
    }

    private List<Carta> gerarBaralhoInimigo(String arquetipo, int atk) {
        List<Carta> deck = new ArrayList<>();
        switch (arquetipo) {
            case "atirador" -> {
                deck.add(new Carta("ia1", "Tiro de Mosquete", "ATAQUE", "COMUM", 1, "", false, 1, atk + 1, "TIRO", "Disparo rápido de longa distância.", ""));
                deck.add(new Carta("ia2", "Saraivada de Canhão", "ATAQUE", "INCOMUM", 1, "", false, 2, atk + 4, "CANHAO", "Bala explosiva que devasta o convés.", ""));
                deck.add(new Carta("ia3", "Cobertura de Barris", "DEFESA", "COMUM", 1, "", false, 1, 4, "ESCUDO", "Protege-se atrás da barricada (+4 Escudo).", ""));
                deck.add(new Carta("ia4", "Mira Telescópica", "SUPORTE", "COMUM", 1, "", false, 1, 2, "BUFF", "Ganha +3 ATK para o próximo disparo.", ""));
            }
            case "fera" -> {
                deck.add(new Carta("if1", "Mordida Abissal", "ATAQUE", "COMUM", 1, "", false, 1, atk + 2, "MORDIDA", "Investida selvagem com presas.", ""));
                deck.add(new Carta("if2", "Esmagamento de Tentáculo", "ATAQUE", "INCOMUM", 1, "", false, 2, atk + 4, "ESMAGAR", "Golpe colossal que treme o navio.", ""));
                deck.add(new Carta("if3", "Carapaça Marinheira", "DEFESA", "COMUM", 1, "", false, 1, 5, "ESCUDO", "Endurece escamas (+5 Escudo).", ""));
                deck.add(new Carta("if4", "Regeneração das Profundezas", "SUPORTE", "COMUM", 1, "", false, 1, 5, "CURA", "Recupera 6 PV e ruge (+1 ATK).", ""));
            }
            case "arcano" -> {
                deck.add(new Carta("im1", "Lança de Água Negra", "ATAQUE", "COMUM", 1, "", false, 1, atk + 1, "MAGIA", "Projétil amaldiçoado das marés.", ""));
                deck.add(new Carta("im2", "Maelstrom Sombrio", "ATAQUE", "INCOMUM", 1, "", false, 2, atk + 4, "TEMPESTADE", "Vórtice arcano de alta pressão.", ""));
                deck.add(new Carta("im3", "Barreira de Névoa", "DEFESA", "COMUM", 1, "", false, 1, 4, "ESCUDO", "Vórtice protetor (+4 Escudo).", ""));
                deck.add(new Carta("im4", "Drenar Vitalidade", "SUPORTE", "COMUM", 1, "", false, 1, 3, "DRENO", "Absorve energia: cura 5 PV e +2 ATK.", ""));
            }
            default -> {
                deck.add(new Carta("ic1", "Sabre Corsário", "ATAQUE", "COMUM", 1, "", false, 1, atk, "CORTE", "Ataque direto com lâmina pesada.", ""));
                deck.add(new Carta("ic2", "Golpe Traiçoeiro", "ATAQUE", "INCOMUM", 1, "", false, 2, atk + 3, "CRITICO", "Estocada brutal nas brechas da guarda.", ""));
                deck.add(new Carta("ic3", "Guarda de Ferro", "DEFESA", "COMUM", 1, "", false, 1, 4, "ESCUDO", "Ergue defesa corsária (+4 Escudo).", ""));
                deck.add(new Carta("ic4", "Grito de Abordagem", "SUPORTE", "COMUM", 1, "", false, 1, 2, "FURIA", "Recupera 4 PV e ganha +2 ATK.", ""));
            }
        }
        return deck;
    }

    private void adicionarInimigoInterno(String nome, int pvMax, int atk, int def, int vlc, String arquetipo) {
        String id = "ini_" + (inimigos.size() + 1) + "_" + (random.nextInt(900) + 100);
        Map<String, Object> ini = new LinkedHashMap<>();
        ini.put("id", id);
        ini.put("nome", nome);
        ini.put("pv", pvMax);
        ini.put("pvMax", pvMax);
        ini.put("atk", atk);
        ini.put("def", def);
        ini.put("vlc", vlc);
        ini.put("escudo", 0);
        ini.put("vulneravel", false);
        ini.put("atordoado", false);
        ini.put("queimadura", 0);
        ini.put("arquetipo", arquetipo);
        ini.put("intencaoTexto", "⚔️ " + atk);
        ini.put("baralho", gerarBaralhoInimigo(arquetipo, atk));
        inimigos.add(ini);
    }

    private void recalcularOrdemTurnos() {
        String idAtual = null;
        if (!ordemTurnos.isEmpty() && indiceTurnoAtual < ordemTurnos.size()) {
            Map<String, Object> atual = (Map<String, Object>) ordemTurnos.get(indiceTurnoAtual);
            idAtual = atual.get("id").toString();
        }

        List novaFila = new ArrayList<>();
        for (Personagem p : herois.values()) {
            if (!p.isMortoNarrativo() && p.getPv() > 0) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", p.getId());
                item.put("nome", p.getNome());
                item.put("tipo", "HEROI");
                item.put("vlc", Math.max(1, p.getVlc()));
                item.put("imagemUrl", p.getImagemUrl());
                novaFila.add(item);
            }
        }
        for (Object obj : inimigos) {
            Map<String, Object> ini = (Map<String, Object>) obj;
            if ((int) ini.get("pv") > 0) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", ini.get("id"));
                item.put("nome", ini.get("nome"));
                item.put("tipo", "INIMIGO");
                item.put("vlc", Math.max(1, (int) ini.get("vlc")));
                item.put("imagemUrl", "");
                novaFila.add(item);
            }
        }

        novaFila.sort((a, b) -> Integer.compare(
            (int) ((Map<String, Object>) b).get("vlc"),
            (int) ((Map<String, Object>) a).get("vlc")
        ));
        ordemTurnos.clear();
        ordemTurnos.addAll(novaFila);

        if (ordemTurnos.isEmpty()) {
            indiceTurnoAtual = 0;
        } else if (idAtual != null) {
            int idxEncontrado = 0;
            for (int i = 0; i < ordemTurnos.size(); i++) {
                Map<String, Object> itemTurno = (Map<String, Object>) ordemTurnos.get(i);
                if (itemTurno.get("id").equals(idAtual)) {
                    idxEncontrado = i;
                    break;
                }
            }
            indiceTurnoAtual = idxEncontrado;
        } else {
            indiceTurnoAtual = 0;
        }
    }

    private Map<String, Object> getTurnoAtualObj() {
        if (ordemTurnos.isEmpty()) recalcularOrdemTurnos();
        if (ordemTurnos.isEmpty()) return Map.of("id", "", "nome", "Ninguém", "tipo", "HEROI");
        if (indiceTurnoAtual >= ordemTurnos.size()) indiceTurnoAtual = 0;
        return (Map<String, Object>) ordemTurnos.get(indiceTurnoAtual);
    }

    private String getNomeTurnoAtual() {
        return getTurnoAtualObj().get("nome").toString();
    }

    // ==================== ENDPOINT PRINCIPAL DE ESTADO ====================

    @GetMapping("/estado")
    public Map<String, Object> getEstado() {
        recalcularOrdemTurnos();
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("faseJogo", faseJogo);
        res.put("cenario", cenarioAtual);
        res.put("cenarioTitulo", cenarioTitulo);
        res.put("numeroRodada", numeroRodada);
        res.put("ordemTurnos", ordemTurnos);
        res.put("turnoAtual", getTurnoAtualObj());
        res.put("herois", new ArrayList<>(herois.values()));
        res.put("inimigos", inimigos);
        res.put("estoqueTaverna", estoqueTaverna);
        res.put("armadilhasAtivas", armadilhasAtivas);
        res.put("cartasNaMesa", cartasNaMesa);
        res.put("improvisosUsadosBatalha", new ArrayList<>(improvisosUsadosBatalha));
        res.put("solicitacaoImprovisoAtiva", solicitacaoImprovisoAtiva);
        res.put("eventoExploracaoAtivo", eventoExploracaoAtivo);
        res.put("ultimoEventoVisual", ultimoEventoVisual);
        res.put("logs", logs);
        return res;
    }

    // ==================== EXPLORAÇÃO ====================

    @PostMapping("/explorar/usar-carta")
    public Map<String, Object> usarCartaExploracao(@RequestBody Map<String, Object> payload) {
        String personagemId = payload.get("personagemId").toString();
        String cartaUid = payload.getOrDefault("cartaUid", payload.getOrDefault("cartaId", "")).toString();

        Personagem p = herois.get(personagemId);
        if (p == null || p.isMortoNarrativo()) return Map.of("erro", "Pirata indisponível.");

        Carta carta = p.getBaralho().stream()
            .filter(c -> c.getUid().equals(cartaUid) || c.getId().equals(cartaUid))
            .findFirst().orElse(null);
        if (carta == null) return Map.of("erro", "Carta não encontrada.");

        if (eventoExploracaoAtivo == null || !(boolean) eventoExploracaoAtivo.getOrDefault("ativo", false)
                || (boolean) eventoExploracaoAtivo.getOrDefault("resolvido", false)) {
            return Map.of("erro", "Nenhum obstáculo ativo na cena atual!");
        }

        int progresso = Math.max(2, carta.getValorBase());
        int resAtual = (int) eventoExploracaoAtivo.get("resistencia");
        int novaRes = Math.max(0, resAtual - progresso);
        eventoExploracaoAtivo.put("resistencia", novaRes);

        String tituloObj = eventoExploracaoAtivo.get("titulo").toString();
        String msg;
        if (novaRes == 0) {
            eventoExploracaoAtivo.put("resolvido", true);
            int ouroGanho = (int) eventoExploracaoAtivo.getOrDefault("recompensaOuro", 15);
            p.setOuro(p.getOuro() + ouroGanho);
            p.setBonusImproviso(p.getBonusImproviso() + 2);
            msg = "🔓 " + p.getNome() + " usou [" + carta.getNome() + "] e superou [" + tituloObj + "]! (+" + ouroGanho + "g e +2 Bônus Improviso!)";
        } else {
            msg = "🗝️ " + p.getNome() + " aplicou [" + carta.getNome() + "] em [" + tituloObj + "] (" + novaRes + "/" + eventoExploracaoAtivo.get("resistenciaMax") + " restante).";
        }

        registrarEventoVisual("SUPORTE", carta.getEfeitoEspecial(), p.getId(), p.getNome(), "obj_exploracao", tituloObj, carta.getNome(),
                              novaRes == 0 ? "ABERTO! +" + eventoExploracaoAtivo.get("recompensaOuro") + "g" : "-" + progresso + " Trava", msg);
        registrarLog(msg);
        return Map.of("ok", true, "mensagem", msg);
    }

    @PostMapping("/mestre/evento-exploracao")
    public Map<String, Object> mestreCriarEventoExploracao(@RequestBody Map<String, Object> payload) {
        String titulo = payload.getOrDefault("titulo", "Baú Corsário Acorrentado").toString();
        String descricao = payload.getOrDefault("descricao", "Um mecanismo antigo bloqueia a passagem.").toString();
        String icone = payload.getOrDefault("icone", "🔒").toString();
        int resistencia = Integer.parseInt(payload.getOrDefault("resistencia", 6).toString());
        int ouro = Integer.parseInt(payload.getOrDefault("ouro", 15).toString());

        definirEventoExploracaoInterno("custom", titulo, descricao, icone, resistencia, ouro);
        registrarLog("🧭 Novo desafio de exploração na cena: " + titulo + " (Resistência " + resistencia + ")");
        return Map.of("ok", true);
    }

    // ==================== COMBATE & DECK BUILDER ====================

    @PostMapping("/iniciar-combate")
    public Map<String, Object> iniciarCombate(@RequestBody(required = false) Map<String, Object> payload) {
        if (inimigos.isEmpty() || !temInimigoVivo()) {
            inimigos.clear();
            adicionarInimigoInterno("Capitão Morgano — Corsário", 45, 5, 1, 4, "corsario");
        }

        for (Personagem p : herois.values()) {
            if (!p.isMortoNarrativo() && p.getPv() <= 0) {
                p.setPv(Math.max(1, p.getPvMax() / 2));
            }
            prepararPilhasCombateHeroi(p);
        }

        recalcularOrdemTurnos();
        cartasNaMesa.clear();
        armadilhasAtivas.clear();
        improvisosUsadosBatalha.clear();
        solicitacaoImprovisoAtiva = null;
        this.faseJogo = "COMBATE";
        this.numeroRodada = 1;
        this.indiceTurnoAtual = 0;

        String iniciadorId = (payload != null && payload.get("iniciadorId") != null)
                ? payload.get("iniciadorId").toString() : "";

        if (!iniciadorId.isEmpty() && herois.containsKey(iniciadorId) && !herois.get(iniciadorId).isMortoNarrativo()) {
            for (int i = 0; i < ordemTurnos.size(); i++) {
                Map<String, Object> itemTurno = (Map<String, Object>) ordemTurnos.get(i);
                if (iniciadorId.equals(itemTurno.get("id"))) {
                    Object primeiro = ordemTurnos.remove(i);
                    ordemTurnos.add(0, primeiro);
                    indiceTurnoAtual = 0;
                    break;
                }
            }
            Personagem iniP = herois.get(iniciadorId);
            String msg = "⚔️ EMBOSCADA! " + iniP.getNome() + " puxou o combate, comprou 4 cartas e age primeiro!";
            registrarLog(msg);
            registrarEventoVisual("SUPORTE", "FOCO", iniP.getId(), iniP.getNome(), "", "", "Emboscada Surpresa", "1º Turno!", msg);
        } else {
            String msg = "⚔️ COMBATE INICIADO! Todos compraram 4 cartas. Turno de: " + getNomeTurnoAtual();
            registrarLog(msg);
            registrarEventoVisual("SUPORTE", "FOCO", "", getNomeTurnoAtual(), "", "", "Batalha Iniciada", "Iniciativa VLC", msg);
        }

        return Map.of("ok", true, "turnoAtual", getTurnoAtualObj());
    }

    @PostMapping("/voltar-exploracao")
    public Map<String, Object> voltarExploracao() {
        this.faseJogo = "EXPLORACAO";
        cartasNaMesa.clear();
        armadilhasAtivas.clear();
        improvisosUsadosBatalha.clear();
        solicitacaoImprovisoAtiva = null;
        for (Personagem p : herois.values()) {
            if (!p.isMortoNarrativo() && p.getPv() <= 0) {
                p.setPv(Math.max(1, p.getPvMax() / 2));
            }
            p.setEp(p.getEpMax());
            p.setAtkTemp(0);
            p.setDefTemp(0);
            p.setEscudo(0);
            p.getMao().clear();
            p.getPilhaCompra().clear();
            p.getPilhaDescarte().clear();
            p.getPilhaExilio().clear();
            renovarEstoqueTaverna(p.getId());
        }
        registrarLog("🧭 Tripulação retornou à Fase de Exploração.");
        return Map.of("ok", true);
    }

    @PostMapping("/jogar")
    public Map<String, Object> jogarCarta(@RequestBody Map<String, Object> payload) {
        String personagemId = payload.get("personagemId").toString();
        String cartaUid = payload.getOrDefault("cartaUid", payload.getOrDefault("cartaId", "")).toString();
        String inimigoAlvoId = payload.getOrDefault("inimigoAlvoId", "").toString();
        String aliadoAlvoId = payload.getOrDefault("aliadoAlvoId", personagemId).toString();

        Map<String, Object> turno = getTurnoAtualObj();
        if (!personagemId.equals(turno.get("id"))) {
            return Map.of("erro", "Aguarde sua vez! Turno atual: " + turno.get("nome"));
        }

        Personagem p = herois.get(personagemId);
        if (p == null || p.isMortoNarrativo()) return Map.of("erro", "Personagem indisponível.");

        Carta carta = p.getMao().stream().filter(c -> c.getUid().equals(cartaUid)).findFirst().orElse(null);
        if (carta == null) return Map.of("erro", "Carta não está na sua mão atual.");

        int custoFinal = Math.max(0, carta.getCustoEpAtual() - p.getDescontoProximoEp());
        if (p.getEp() < custoFinal) return Map.of("erro", "Energia (EP) insuficiente!");

        p.setEp(p.getEp() - custoFinal);
        if (p.getDescontoProximoEp() > 0 && carta.getCustoEpAtual() > 0) {
            p.setDescontoProximoEp(0);
        }
        p.setCartasJogadasTurno(p.getCartasJogadasTurno() + 1);
        p.getMao().remove(carta);

        String resumo;
        String alvoId = "";
        String alvoNome = "";
        String efeitoTexto = "";
        String ef = carta.getEfeitoEspecial();

        switch (carta.getTipo()) {
            case "ATAQUE" -> {
                boolean isAoe = ef.startsWith("AOE_");
                List alvos = new ArrayList<>();
                if (isAoe) {
                    for (Object obj : inimigos) {
                        Map<String, Object> ini = (Map<String, Object>) obj;
                        if ((int) ini.get("pv") > 0) alvos.add(ini);
                    }
                } else {
                    Map<String, Object> alvoIni = null;
                    Map<String, Object> primeiroVivo = null;
                    for (Object obj : inimigos) {
                        Map<String, Object> ini = (Map<String, Object>) obj;
                        if ((int) ini.get("pv") > 0) {
                            if (primeiroVivo == null) primeiroVivo = ini;
                            if (ini.get("id").equals(inimigoAlvoId)) {
                                alvoIni = ini;
                                break;
                            }
                        }
                    }
                    if (alvoIni == null) alvoIni = primeiroVivo;
                    if (alvoIni != null) alvos.add(alvoIni);
                }

                if (alvos.isEmpty()) return Map.of("erro", "Não há inimigos vivos na arena!");

                int totalDanoExibido = 0;
                for (Object objAlvo : alvos) {
                    Map<String, Object> alvoIni = (Map<String, Object>) objAlvo;
                    alvoId = alvoIni.get("id").toString();
                    alvoNome = isAoe ? "Todos os Inimigos" : alvoIni.get("nome").toString();
                    int defInimigo = (int) alvoIni.get("def");
                    int escudoIni = (int) alvoIni.getOrDefault("escudo", 0);
                    int poder = carta.getPoderTotal() + p.getAtk() + p.getAtkTemp();

                    if ("CRITICO_SEM_ESCUDO".equals(ef) && escudoIni == 0) poder += 4;
                    if ("BONUS_ESCUDO".equals(ef) && p.getEscudo() > 0) poder += 4;
                    if ("QUEBRA_ESCUDO".equals(ef) && escudoIni > 0) poder += 4;
                    if ("COMBO_CARTAS".equals(ef)) poder = (3 * p.getCartasJogadasTurno()) + p.getAtkTemp();
                    if ("DANO_ESCUDO_ATUAL".equals(ef)) poder += p.getEscudo();

                    if ((boolean) alvoIni.getOrDefault("vulneravel", false)) {
                        poder = (int) Math.round(poder * 1.5);
                        alvoIni.put("vulneravel", false);
                        if ("AOE_ATORDOAR_VULN".equals(ef)) alvoIni.put("atordoado", true);
                    }

                    boolean perfurar = "PERFURAR".equals(carta.getPalavraChave()) || p.isIgnorarEscudoTurno();
                    int danoTotal = Math.max(1, poder - (perfurar ? 0 : defInimigo));

                    if (!perfurar && escudoIni > 0) {
                        int absorvido = Math.min(escudoIni, danoTotal);
                        alvoIni.put("escudo", escudoIni - absorvido);
                        danoTotal -= absorvido;
                    }

                    int pvRestante = Math.max(0, (int) alvoIni.get("pv") - danoTotal);
                    alvoIni.put("pv", pvRestante);
                    totalDanoExibido += danoTotal;

                    if ("ENFRAQUECER".equals(ef)) {
                        int novoAtk = Math.max(1, (int) alvoIni.get("atk") - 2);
                        alvoIni.put("atk", novoAtk);
                        alvoIni.put("intencaoTexto", "⚔️ " + novoAtk);
                    }
                    if ("AOE_QUEIMADURA".equals(ef)) {
                        alvoIni.put("queimadura", (int) alvoIni.getOrDefault("queimadura", 0) + 2);
                    }
                    if ("ATORDOAR".equals(ef)) {
                        alvoIni.put("atordoado", true);
                        alvoIni.put("intencaoTexto", "💫 ATORDOADO");
                    }
                }

                if ("PERFURAR_COMPRA".equals(ef)) comprarCartas(p, 1);
                if ("AOE_ESCUDO".equals(ef)) p.setEscudo(p.getEscudo() + (3 * alvos.size()));
                if ("ROUBO_VIDA".equals(ef)) p.setPv(Math.min(p.getPvMax(), p.getPv() + 4));
                if ("RESGATAR_DESCARTE".equals(ef) && !p.getPilhaDescarte().isEmpty()) {
                    p.getMao().add(p.getPilhaDescarte().remove(p.getPilhaDescarte().size() - 1));
                }

                efeitoTexto = "-" + totalDanoExibido + " PV";
                resumo = "⚔️ " + p.getNome() + " usou [" + carta.getNome() + "] em " + alvoNome + " (" + efeitoTexto + ")!";
            }
            case "DEFESA" -> {
                int ganhoEscudo = carta.getPoderTotal();
                if ("ESCUDO_GRUPO".equals(ef)) {
                    for (Personagem aliado : herois.values()) {
                        if (!aliado.isMortoNarrativo() && aliado.getPv() > 0) {
                            aliado.setEscudo(aliado.getEscudo() + ganhoEscudo);
                        }
                    }
                } else {
                    p.setEscudo(p.getEscudo() + ganhoEscudo);
                }

                if ("CONTRA_ATAQUE".equals(ef)) p.setContraAtaqueDano(4);
                if ("PROVOCAR".equals(ef)) p.setProvocarAtivo(true);
                if ("ESCUDO_DEF".equals(ef)) p.setDefTemp(p.getDefTemp() + 2);
                if ("ESCUDO_COMPRA".equals(ef)) comprarCartas(p, 1);

                alvoId = p.getId();
                alvoNome = p.getNome();
                efeitoTexto = "+" + ganhoEscudo + " Escudo";
                resumo = "🛡️ " + p.getNome() + " ativou [" + carta.getNome() + "] (" + efeitoTexto + ")!";
            }
            case "ARMADILHA" -> {
                Map<String, Object> trap = new LinkedHashMap<>();
                trap.put("donoId", p.getId());
                trap.put("donoNome", p.getNome());
                trap.put("cartaNome", carta.getNome());
                trap.put("poder", carta.getPoderTotal());
                trap.put("efeitoEspecial", ef);
                armadilhasAtivas.add(trap);
                alvoNome = "Emboscada Oculta";
                efeitoTexto = carta.getPoderTotal() + " Dano Oculto";
                resumo = "🪤 " + p.getNome() + " armou [" + carta.getNome() + "] na mesa!";
            }
            case "CONTROLE" -> {
                Map<String, Object> alvoIni = null;
                Map<String, Object> primeiroVivo = null;
                for (Object obj : inimigos) {
                    Map<String, Object> ini = (Map<String, Object>) obj;
                    if ((int) ini.get("pv") > 0) {
                        if (primeiroVivo == null) primeiroVivo = ini;
                        if (ini.get("id").equals(inimigoAlvoId)) {
                            alvoIni = ini;
                            break;
                        }
                    }
                }
                if (alvoIni == null) alvoIni = primeiroVivo;
                if (alvoIni == null) return Map.of("erro", "Nenhum inimigo alvo disponível!");

                alvoId = alvoIni.get("id").toString();
                alvoNome = alvoIni.get("nome").toString();
                if ("VULNERAVEL".equals(ef)) {
                    alvoIni.put("vulneravel", true);
                    efeitoTexto = "VULNERÁVEL (+50%)";
                } else if ("ENFRAQUECER".equals(ef)) {
                    int novoAtk = Math.max(1, (int) alvoIni.get("atk") - 2);
                    alvoIni.put("atk", novoAtk);
                    alvoIni.put("intencaoTexto", "⚔️ " + novoAtk);
                    efeitoTexto = "-2 ATK Inimigo";
                } else if ("DISPERSAR_COMPRA".equals(ef)) {
                    alvoIni.put("escudo", 0);
                    comprarCartas(p, 1);
                    efeitoTexto = "Escudo Disperso +1 Carta";
                }
                resumo = "🌀 " + p.getNome() + " aplicou [" + carta.getNome() + "] em " + alvoNome + " (" + efeitoTexto + ")!";
            }
            default -> {
                Personagem aliadoAlvo = herois.getOrDefault(aliadoAlvoId, p);
                if (aliadoAlvo.isMortoNarrativo()) aliadoAlvo = p;
                int valor = carta.getPoderTotal();

                switch (ef) {
                    case "EP_E_COMPRA" -> { p.setEp(p.getEp() + 1); comprarCartas(p, 1); efeitoTexto = "+1 EP, +1 Carta"; }
                    case "COMPRA_2_ESCUDO" -> { comprarCartas(p, 2); p.setEscudo(p.getEscudo() + 4); efeitoTexto = "+2 Cartas, +4 Escudo"; }
                    case "ANCORA_EXTRA" -> { p.setEscudo(p.getEscudo() + 4); p.setAncorasPermitidasTurno(2); efeitoTexto = "+4 Escudo, 2 Âncoras"; }
                    case "COMPRA_2" -> { comprarCartas(p, 2); p.setBonusImproviso(p.getBonusImproviso() + 2); efeitoTexto = "+2 Cartas, +2 Improviso"; }
                    case "BUFF_PERFURAR" -> { p.setIgnorarEscudoTurno(true); p.setAtkTemp(p.getAtkTemp() + 3); efeitoTexto = "Perfurar +3 ATK"; }
                    case "CURA_E_COMPRA" -> { p.setPv(Math.min(p.getPvMax(), p.getPv() + valor)); comprarCartas(p, 1); efeitoTexto = "+" + valor + " PV, +1 Carta"; }
                    case "BUFF_ATK" -> { p.setAtkTemp(p.getAtkTemp() + 3); comprarCartas(p, 1); efeitoTexto = "+3 ATK, +1 Carta"; }
                    case "ESCUDO_E_EP" -> { p.setEscudo(p.getEscudo() + 4); p.setEp(p.getEp() + 1); efeitoTexto = "+4 Escudo, +1 EP"; }
                    case "DESCONTO_PROXIMA" -> { p.setDescontoProximoEp(1); efeitoTexto = "Próxima Carta -1 EP"; }
                    case "ESCUDO_COMPRA" -> { p.setEscudo(p.getEscudo() + 3); comprarCartas(p, 1); efeitoTexto = "+3 Escudo, +1 Carta"; }
                    case "CURA_E_EP" -> { aliadoAlvo.setPv(Math.min(aliadoAlvo.getPvMax(), aliadoAlvo.getPv() + valor)); aliadoAlvo.setEp(aliadoAlvo.getEp() + 1); efeitoTexto = "+" + valor + " PV, +1 EP"; }
                    case "CRESCIMENTO_CURA" -> { aliadoAlvo.setPv(Math.min(aliadoAlvo.getPvMax(), aliadoAlvo.getPv() + valor)); aliadoAlvo.setEscudo(aliadoAlvo.getEscudo() + 3); efeitoTexto = "+" + valor + " PV, +3 Escudo"; }
                    case "BUFF_GRUPO_ATK" -> {
                        for (Personagem h : herois.values()) if (!h.isMortoNarrativo()) h.setAtkTemp(h.getAtkTemp() + 2);
                        efeitoTexto = "+2 ATK Grupo";
                    }
                    case "CURA_GRUPO" -> {
                        for (Personagem h : herois.values()) if (!h.isMortoNarrativo() && h.getPv() > 0) h.setPv(Math.min(h.getPvMax(), h.getPv() + valor));
                        efeitoTexto = "+" + valor + " PV Grupo";
                    }
                    case "COMPRA_GRUPO" -> {
                        for (Personagem h : herois.values()) if (!h.isMortoNarrativo()) { comprarCartas(h, 2); h.setEp(h.getEp() + 1); }
                        efeitoTexto = "+2 Cartas & +1 EP Grupo";
                    }
                    default -> {
                        aliadoAlvo.setPv(Math.min(aliadoAlvo.getPvMax(), aliadoAlvo.getPv() + valor));
                        efeitoTexto = "+" + valor + " PV";
                    }
                }
                alvoId = aliadoAlvo.getId();
                alvoNome = aliadoAlvo.getNome();
                resumo = "✨ " + p.getNome() + " usou [" + carta.getNome() + "] (" + efeitoTexto + ")!";
            }
        }

        if ("USO_UNICO".equals(carta.getPalavraChave())) {
            p.getPilhaExilio().add(carta);
        } else {
            p.getPilhaDescarte().add(carta);
        }

        adicionarCartaMesa(p.getNome(), alvoNome, carta.getNome(), carta.getTipo(), efeitoTexto);
        registrarEventoVisual(carta.getTipo(), carta.getEfeitoEspecial(), p.getId(), p.getNome(),
                              alvoId, alvoNome, carta.getNome(), efeitoTexto, resumo);
        recalcularOrdemTurnos();
        registrarLog(resumo);
        verificarFimDeCombate();
        return Map.of("ok", true, "mensagem", resumo);
    }

    // ==================== PASSAR TURNO & MOMENTO DA ÂNCORA ====================

    @PostMapping("/turno")
    public Map<String, Object> encerrarTurno(@RequestBody(required = false) Map<String, Object> payload) {
        if (ordemTurnos.isEmpty()) recalcularOrdemTurnos();
        if (ordemTurnos.isEmpty()) return Map.of("ok", true);

        Map<String, Object> turnoAtual = getTurnoAtualObj();
        boolean forcarMestre = payload != null && Boolean.parseBoolean(payload.getOrDefault("forcarMestre", "false").toString());

        if ("HEROI".equals(turnoAtual.get("tipo"))) {
            Personagem p = herois.get(turnoAtual.get("id").toString());
            if (p != null) {
                List<String> ancoradasUids = new ArrayList<>();
                if (payload != null && payload.get("ancoradasUids") instanceof List) {
                    for (Object o : (List<?>) payload.get("ancoradasUids")) {
                        ancoradasUids.add(o.toString());
                    }
                }

                List<Carta> mantidas = new ArrayList<>();
                int limiteAncoras = p.getAncorasPermitidasTurno();

                for (Carta c : p.getMao()) {
                    boolean podeAncorar = !"EFEMERA".equals(c.getPalavraChave());
                    if (!forcarMestre && podeAncorar && ancoradasUids.contains(c.getUid()) && mantidas.size() < limiteAncoras) {
                        mantidas.add(c);
                        if ("CRESCIMENTO".equals(c.getPalavraChave())) {
                            if ("CRESCIMENTO_CUSTO".equals(c.getEfeitoEspecial())) {
                                c.setReducaoCustoCombate(c.getReducaoCustoCombate() + 1);
                            } else if ("CRESCIMENTO_CURA".equals(c.getEfeitoEspecial())) {
                                c.setBonusCrescimento(c.getBonusCrescimento() + 2);
                            } else {
                                c.setBonusCrescimento(c.getBonusCrescimento() + 4);
                            }
                            registrarLog("⚓✨ [" + c.getNome() + "] ancorada ativou CRESCIMENTO!");
                        }
                    } else {
                        p.getPilhaDescarte().add(c);
                    }
                }

                p.getMao().clear();
                p.getMao().addAll(mantidas);

                if (!mantidas.isEmpty()) {
                    String nomesAnc = mantidas.stream().map(Carta::getNome).collect(Collectors.joining(", "));
                    registrarLog("⚓ " + p.getNome() + " ancorou [" + nomesAnc + "] na mão!");
                }
            }
        } else if ("INIMIGO".equals(turnoAtual.get("tipo"))) {
            for (Object obj : inimigos) {
                Map<String, Object> ini = (Map<String, Object>) obj;
                if (ini.get("id").equals(turnoAtual.get("id")) && (int) ini.get("pv") > 0) {
                    int queim = (int) ini.getOrDefault("queimadura", 0);
                    if (queim > 0) {
                        int novoPv = Math.max(0, (int) ini.get("pv") - queim);
                        ini.put("pv", novoPv);
                        ini.put("queimadura", Math.max(0, queim - 1));
                        registrarLog("🔥 " + ini.get("nome") + " sofreu " + queim + " de dano de Queimadura!");
                    }
                }
            }
            verificarFimDeCombate();
            if (!"COMBATE".equals(faseJogo)) return Map.of("ok", true);
        }

        cartasNaMesa.clear();
        recalcularOrdemTurnos();
        if (ordemTurnos.isEmpty()) return Map.of("ok", true);

        indiceTurnoAtual++;
        if (indiceTurnoAtual >= ordemTurnos.size()) {
            indiceTurnoAtual = 0;
            numeroRodada++;
            registrarLog("🔄 Rodada " + numeroRodada + " iniciada!");
        }

        Map<String, Object> proximo = getTurnoAtualObj();
        if ("HEROI".equals(proximo.get("tipo"))) {
            Personagem proxP = herois.get(proximo.get("id").toString());
            if (proxP != null) {
                iniciarTurnoHeroi(proxP);
                registrarLog("⏭️ Turno de " + proxP.getNome() + " (EP restaurado e +4 cartas compradas).");
            }
        } else {
            registrarLog("⏭️ Turno do inimigo: " + proximo.get("nome"));
        }

        return Map.of("ok", true, "turnoAtual", proximo);
    }

    // ==================== TURNO DO INIMIGO (MESTRE) ====================

    @PostMapping("/mestre/jogar-carta-inimigo")
    public Map<String, Object> mestreJogarCartaInimigo(@RequestBody Map<String, Object> payload) {
        String inimigoId = payload.get("inimigoId").toString();
        String cartaId = payload.get("cartaId").toString();
        String alvoId = payload.get("alvoId").toString();

        Map<String, Object> turno = getTurnoAtualObj();
        if (!inimigoId.equals(turno.get("id"))) {
            return Map.of("erro", "Não é a vez deste inimigo! Turno atual: " + turno.get("nome"));
        }

        Map<String, Object> iniAtivo = null;
        for (Object obj : inimigos) {
            Map<String, Object> ini = (Map<String, Object>) obj;
            if (ini.get("id").equals(inimigoId)) {
                iniAtivo = ini;
                break;
            }
        }
        if (iniAtivo == null) return Map.of("erro", "Inimigo não encontrado.");

        if ((boolean) iniAtivo.getOrDefault("atordoado", false)) {
            iniAtivo.put("atordoado", false);
            iniAtivo.put("intencaoTexto", "⚔️ " + iniAtivo.get("atk"));
            String msg = "💫 " + iniAtivo.get("nome") + " estava ATORDOADO e perdeu a ação!";
            registrarLog(msg);
            return Map.of("ok", true, "mensagem", msg);
        }

        Personagem alvo = herois.values().stream()
            .filter(h -> !h.isMortoNarrativo() && h.getPv() > 0 && h.isProvocarAtivo())
            .findFirst()
            .orElse(herois.get(alvoId));

        if (alvo == null || alvo.isMortoNarrativo() || alvo.getPv() <= 0) {
            alvo = herois.values().stream().filter(h -> !h.isMortoNarrativo() && h.getPv() > 0).findFirst().orElse(null);
        }
        if (alvo == null) return Map.of("erro", "Nenhum pirata alvo disponível.");

        List<Carta> deck = (List<Carta>) iniAtivo.get("baralho");
        Carta carta = deck.stream().filter(c -> c.getId().equals(cartaId)).findFirst().orElse(null);
        if (carta == null) return Map.of("erro", "Carta inimiga inválida.");

        String autorNome = iniAtivo.get("nome").toString();
        String msg;
        String alvoFinalId;
        String alvoFinalNome;
        String efeitoTexto;

        if ("DEFESA".equals(carta.getTipo())) {
            int esc = (int) iniAtivo.getOrDefault("escudo", 0) + carta.getValorBase();
            iniAtivo.put("escudo", esc);
            iniAtivo.put("intencaoTexto", "🛡️ +" + carta.getValorBase());
            alvoFinalId = inimigoId;
            alvoFinalNome = autorNome;
            efeitoTexto = "+" + carta.getValorBase() + " Escudo";
            msg = "🛡️ INIMIGO: " + autorNome + " usou [" + carta.getNome() + "] (" + efeitoTexto + ")!";
        } else if ("SUPORTE".equals(carta.getTipo())) {
            int novoPv = Math.min((int) iniAtivo.get("pvMax"), (int) iniAtivo.get("pv") + 5);
            int novoAtk = (int) iniAtivo.get("atk") + 2;
            iniAtivo.put("pv", novoPv);
            iniAtivo.put("atk", novoAtk);
            iniAtivo.put("intencaoTexto", "⚔️ " + novoAtk);
            alvoFinalId = inimigoId;
            alvoFinalNome = autorNome;
            efeitoTexto = "+5 PV, +2 ATK";
            msg = "💀 INIMIGO: " + autorNome + " usou [" + carta.getNome() + "] (" + efeitoTexto + ")!";
        } else {
            if (!armadilhasAtivas.isEmpty()) {
                Map<String, Object> trap = (Map<String, Object>) armadilhasAtivas.remove(0);
                int danoTrap = (int) trap.get("poder");
                iniAtivo.put("pv", Math.max(0, (int) iniAtivo.get("pv") - danoTrap));
                if ("ARMADILHA_VULN".equals(trap.get("efeitoEspecial"))) {
                    iniAtivo.put("vulneravel", true);
                }
                alvoFinalId = inimigoId;
                alvoFinalNome = autorNome;
                efeitoTexto = "Armadilha -" + danoTrap + " PV!";
                msg = "💥 ARMADILHA ATIVADA! [" + trap.get("cartaNome") + "] de " + trap.get("donoNome") + " atingiu " + autorNome + "!";
            } else {
                int dano = Math.max(1, carta.getValorBase() - (alvo.getDef() + alvo.getDefTemp()));
                if (alvo.getEscudo() > 0) {
                    int absorvido = Math.min(alvo.getEscudo(), dano);
                    alvo.setEscudo(alvo.getEscudo() - absorvido);
                    dano -= absorvido;
                }
                alvo.setPv(Math.max(0, alvo.getPv() - dano));
                iniAtivo.put("intencaoTexto", "⚔️ " + iniAtivo.get("atk"));
                alvoFinalId = alvo.getId();
                alvoFinalNome = alvo.getNome();
                efeitoTexto = "-" + dano + " PV";
                msg = "🩸 ATAQUE INIMIGO! " + autorNome + " atacou " + alvo.getNome() + " com [" + carta.getNome() + "] (" + efeitoTexto + ")!";

                if (alvo.getContraAtaqueDano() > 0) {
                    int refl = alvo.getContraAtaqueDano();
                    iniAtivo.put("pv", Math.max(0, (int) iniAtivo.get("pv") - refl));
                    msg += " ⚡ Contra-ataque devolveu " + refl + " de dano!";
                }
            }
        }

        adicionarCartaMesa(autorNome, alvoFinalNome, carta.getNome(), "INIMIGO", efeitoTexto);
        registrarEventoVisual("INIMIGO", carta.getEfeitoEspecial(), inimigoId, autorNome,
                              alvoFinalId, alvoFinalNome, carta.getNome(), efeitoTexto, msg);
        recalcularOrdemTurnos();
        registrarLog(msg);
        verificarFimDeCombate();
        return Map.of("ok", true, "mensagem", msg);
    }

    // ==================== DRAFT PÓS-COMBATE (VITÓRIA) ====================

    @PostMapping("/draft/escolher")
    public Map<String, Object> escolherCartaDraft(@RequestBody Map<String, Object> payload) {
        String personagemId = payload.get("personagemId").toString();
        String acao = payload.get("acao").toString(); // PEGAR ou OURO
        int indice = Integer.parseInt(payload.getOrDefault("indice", 0).toString());

        Personagem p = herois.get(personagemId);
        if (p == null) return Map.of("erro", "Pirata inválido.");
        if (p.isDraftConcluido()) return Map.of("erro", "Escolha pós-batalha já realizada!");

        if ("OURO".equals(acao)) {
            p.setOuro(p.getOuro() + 12);
            p.setDraftConcluido(true);
            p.getDraftOpcoes().clear();
            String msg = "💰 " + p.getNome() + " recusou as cartas misteriosas e embolsou +12g de Ouro!";
            registrarLog(msg);
            return Map.of("ok", true, "mensagem", msg);
        } else {
            List<Carta> opcoes = p.getDraftOpcoes();
            if (indice < 0 || indice >= opcoes.size()) return Map.of("erro", "Carta inválida.");
            Carta escolhida = opcoes.get(indice).clonarNovaInstancia();
            p.getBaralho().add(escolhida);
            p.setDraftConcluido(true);
            p.getDraftOpcoes().clear();
            String msg = "🃏✨ " + p.getNome() + " revelou [" + escolhida.getNome() + "] (" + escolhida.getRaridade() + ") e adicionou ao baralho!";
            registrarLog(msg);
            return Map.of("ok", true, "mensagem", msg, "cartaRevelada", escolhida);
        }
    }

    // ==================== TAVERNA COMPLETA (COMPRA, FORJA + E QUEIMA) ====================

    @PostMapping("/loja")
    public Map<String, Object> acaoTaverna(@RequestBody Map<String, Object> payload) {
        String personagemId = payload.get("personagemId").toString();
        String item = String.valueOf(payload.get("item"));
        String cartaUid = String.valueOf(payload.getOrDefault("cartaUid", ""));

        Personagem p = herois.get(personagemId);
        if (p == null) return Map.of("erro", "Personagem inválido.");

        switch (item) {
            case "pocao" -> {
                if (p.getOuro() < 15) return Map.of("erro", "Ouro insuficiente (15g).");
                p.setOuro(p.getOuro() - 15);
                p.setPv(Math.min(p.getPvMax(), p.getPv() + 8));
                registrarLog("🧪 " + p.getNome() + " bebeu um Elixir Pirata (+8 PV).");
            }
            case "renovar" -> {
                if (p.getOuro() < 5) return Map.of("erro", "Ouro insuficiente (5g).");
                p.setOuro(p.getOuro() - 5);
                renovarEstoqueTaverna(personagemId);
                registrarLog("🔄 " + p.getNome() + " renovou o estoque da Taverna (-5g).");
            }
            case "comprar_carta" -> {
                List<Carta> estoque = estoqueTaverna.getOrDefault(personagemId, new ArrayList<>());
                Carta alvo = estoque.stream().filter(c -> c.getUid().equals(cartaUid)).findFirst().orElse(null);
                if (alvo == null) return Map.of("erro", "Carta não disponível no balcão.");
                int preco = getPrecoCarta(alvo);
                if (p.getOuro() < preco) return Map.of("erro", "Ouro insuficiente (" + preco + "g).");
                p.setOuro(p.getOuro() - preco);
                p.getBaralho().add(alvo.clonarNovaInstancia());
                estoque.remove(alvo);
                registrarLog("⚖️ " + p.getNome() + " comprou [" + alvo.getNome() + "] na Taverna (-" + preco + "g)!");
            }
            case "forja" -> {
                if (p.getOuro() < 25) return Map.of("erro", "Ouro insuficiente (25g).");
                Carta alvo = p.getBaralho().stream().filter(c -> c.getUid().equals(cartaUid)).findFirst().orElse(null);
                if (alvo == null) return Map.of("erro", "Selecione uma carta para forjar.");
                p.setOuro(p.getOuro() - 25);
                alvo.setNivel(alvo.getNivel() + 1);
                if (!alvo.getNome().endsWith("+")) alvo.setNome(alvo.getNome() + "+");
                registrarLog("🔨 " + p.getNome() + " forjou [" + alvo.getNome() + "] (+2 poder permanente)!");
            }
            case "queimar" -> {
                if (p.getBaralho().size() <= 6) return Map.of("erro", "O baralho não pode ter menos de 6 cartas!");
                int custoQueima = p.getCustoProximaQueima();
                if (p.getOuro() < custoQueima) return Map.of("erro", "Ouro insuficiente (" + custoQueima + "g).");
                Carta alvo = p.getBaralho().stream().filter(c -> c.getUid().equals(cartaUid)).findFirst().orElse(null);
                if (alvo == null) return Map.of("erro", "Selecione uma carta para queimar.");
                p.setOuro(p.getOuro() - custoQueima);
                p.getBaralho().remove(alvo);
                p.setQueimasRealizadas(p.getQueimasRealizadas() + 1);
                registrarLog("🔥 " + p.getNome() + " queimou [" + alvo.getNome() + "] definitivamente (-" + custoQueima + "g)!");
            }
        }
        return Map.of("ok", true);
    }

    // ==================== IMPROVISO NARRATIVO ====================

    @PostMapping("/solicitar-improviso")
    public Map<String, Object> solicitarImproviso(@RequestBody Map<String, Object> payload) {
        String personagemId = payload.get("personagemId").toString();
        String descricao = payload.getOrDefault("descricao", "Ação Criativa").toString();
        Personagem p = herois.get(personagemId);
        if (p == null || p.isMortoNarrativo()) return Map.of("erro", "Pirata indisponível.");

        if ("COMBATE".equals(faseJogo) && improvisosUsadosBatalha.contains(personagemId)) {
            return Map.of("erro", p.getNome() + " já utilizou seu Improviso Narrativo nesta batalha!");
        }

        if ("COMBATE".equals(faseJogo)) {
            improvisosUsadosBatalha.add(personagemId);
        }

        Map<String, Object> req = new LinkedHashMap<>();
        req.put("personagemId", p.getId());
        req.put("personagemNome", p.getNome());
        req.put("descricao", descricao);
        req.put("bonusAcumulado", p.getBonusImproviso());
        this.solicitacaoImprovisoAtiva = req;

        String msg = "🎭 " + p.getNome() + " solicitou Improviso Narrativo: \"" + descricao + "\"" +
                     (p.getBonusImproviso() > 0 ? " (Possui +" + p.getBonusImproviso() + " de bônus de cartas!)" : "");
        registrarLog(msg);
        return Map.of("ok", true, "solicitacao", req);
    }

    @PostMapping("/mestre/improviso")
    public Map<String, Object> calcularImproviso(@RequestBody Map<String, Object> payload) {
        String personagemId = payload.get("personagemId").toString();
        int dadoFisico = Integer.parseInt(payload.get("dadoFisico").toString());
        String atributo = payload.getOrDefault("atributo", "VLC").toString();
        String descricao = payload.getOrDefault("descricao", "Ação de Improviso").toString();

        Personagem p = herois.get(personagemId);
        if (p == null) return Map.of("erro", "Pirata inválido.");

        int bonusAtributo = switch (atributo) {
            case "ATK" -> p.getAtk() + p.getAtkTemp();
            case "DEF" -> p.getDef() + p.getDefTemp();
            case "VLC" -> p.getVlc();
            default -> 0;
        };
        int bonusCartas = p.getBonusImproviso();
        int total = dadoFisico + bonusAtributo + bonusCartas;
        p.setBonusImproviso(0);
        this.solicitacaoImprovisoAtiva = null;

        String sucesso = total >= 15 ? "✅ SUCESSO ÉPICO!" : (total >= 10 ? "☑️ SUCESSO!" : "❌ FALHA!");
        String msg = "🎲 Improviso de " + p.getNome() + " [" + descricao + "]: d20 (" + dadoFisico +
                     ") + " + atributo + " (" + bonusAtributo + ")" +
                     (bonusCartas > 0 ? " + Cartas (+" + bonusCartas + ")" : "") +
                     " = " + total + " → " + sucesso;
        registrarEventoVisual("SUPORTE", "FOCO", p.getId(), p.getNome(), p.getId(), p.getNome(),
                              "Improviso: " + descricao, "Total: " + total, msg);
        registrarLog(msg);
        return Map.of("ok", true, "mensagem", msg, "total", total);
    }

    // ==================== CONTROLES EXCLUSIVOS DO MESTRE ====================

    @PostMapping("/mestre/ajustar-entidade")
    public Map<String, Object> ajustarEntidade(@RequestBody Map<String, Object> payload) {
        String alvoId = payload.get("alvoId").toString();
        String tipoAjuste = payload.get("tipoAjuste").toString();
        int valor = Integer.parseInt(payload.getOrDefault("valor", 0).toString());

        if (herois.containsKey(alvoId)) {
            Personagem p = herois.get(alvoId);
            String msg;
            switch (tipoAjuste) {
                case "pv" -> {
                    p.setPv(Math.max(0, Math.min(p.getPvMax(), p.getPv() + valor)));
                    msg = (valor >= 0 ? "💚 Mestre curou +" : "💔 Mestre aplicou ") + valor + " PV em " + p.getNome() + " (" + p.getPv() + "/" + p.getPvMax() + ").";
                }
                case "pvMax" -> {
                    p.setPv(p.getPvMax());
                    p.setEp(p.getEpMax());
                    msg = "✨ " + p.getNome() + " teve PV e EP restaurados ao máximo!";
                }
                case "atk" -> {
                    p.setAtkTemp(p.getAtkTemp() + valor);
                    msg = (valor >= 0 ? "⚔️ Buff em " : "🔻 Debuff em ") + p.getNome() + ": " + (valor >= 0 ? "+" : "") + valor + " ATK!";
                }
                case "def" -> {
                    p.setDefTemp(p.getDefTemp() + valor);
                    msg = (valor >= 0 ? "🛡️ Buff em " : "🔻 Debuff em ") + p.getNome() + ": " + (valor >= 0 ? "+" : "") + valor + " DEF!";
                }
                case "vlc" -> {
                    p.setVlc(Math.max(1, p.getVlc() + valor));
                    msg = (valor >= 0 ? "💨 Buff em " : "🔻 Debuff em ") + p.getNome() + ": " + (valor >= 0 ? "+" : "") + valor + " VLC!";
                }
                case "matar_narrativo" -> {
                    if (!p.isMortoNarrativo()) {
                        p.setPvAntesMorte(Math.max(1, p.getPv()));
                        p.setMortoNarrativo(true);
                        p.setPv(0);
                        p.setEscudo(0);
                    }
                    msg = "🕯️ MORTE NARRATIVA: " + p.getNome() + " caiu definitivamente na história!";
                }
                case "desfazer_morte" -> {
                    if (p.isMortoNarrativo()) {
                        p.setMortoNarrativo(false);
                        p.setPv(Math.max(1, p.getPvAntesMorte()));
                        if ("COMBATE".equals(faseJogo) && p.getMao().isEmpty()) {
                            prepararPilhasCombateHeroi(p);
                        }
                    }
                    msg = "🕊️ MORTE DESFEITA: " + p.getNome() + " retornou à crônica com " + p.getPv() + " PV!";
                }
                default -> msg = "Ajuste aplicado.";
            }
            recalcularOrdemTurnos();
            registrarLog(msg);
            verificarFimDeCombate();
            return Map.of("ok", true);
        }

        for (Object obj : inimigos) {
            Map<String, Object> ini = (Map<String, Object>) obj;
            if (alvoId.equals(ini.get("id"))) {
                String nomeIni = ini.get("nome").toString();
                String msg;
                switch (tipoAjuste) {
                    case "pv" -> {
                        int novoPv = Math.max(0, Math.min((int) ini.get("pvMax"), (int) ini.get("pv") + valor));
                        ini.put("pv", novoPv);
                        msg = (valor >= 0 ? "💚 Mestre curou +" : "💔 Mestre aplicou ") + valor + " PV em " + nomeIni + " (" + novoPv + "/" + ini.get("pvMax") + ").";
                    }
                    case "pvMax" -> {
                        ini.put("pv", ini.get("pvMax"));
                        msg = "✨ " + nomeIni + " teve PV restaurado ao máximo!";
                    }
                    case "atk" -> {
                        int novoAtk = Math.max(1, (int) ini.get("atk") + valor);
                        ini.put("atk", novoAtk);
                        ini.put("intencaoTexto", "⚔️ " + novoAtk);
                        msg = (valor >= 0 ? "⚔️ Buff em " : "🔻 Debuff em ") + nomeIni + ": " + (valor >= 0 ? "+" : "") + valor + " ATK!";
                    }
                    case "def" -> {
                        int novoDef = Math.max(0, (int) ini.get("def") + valor);
                        ini.put("def", novoDef);
                        msg = (valor >= 0 ? "🛡️ Buff em " : "🔻 Debuff em ") + nomeIni + ": " + (valor >= 0 ? "+" : "") + valor + " DEF!";
                    }
                    case "vlc" -> {
                        int novoVlc = Math.max(1, (int) ini.get("vlc") + valor);
                        ini.put("vlc", novoVlc);
                        msg = (valor >= 0 ? "💨 Buff em " : "🔻 Debuff em ") + nomeIni + ": " + (valor >= 0 ? "+" : "") + valor + " VLC!";
                    }
                    default -> msg = "Ajuste aplicado.";
                }
                recalcularOrdemTurnos();
                registrarLog(msg);
                verificarFimDeCombate();
                return Map.of("ok", true);
            }
        }

        return Map.of("erro", "Alvo não encontrado.");
    }

    @PostMapping("/mestre/cenario")
    public Map<String, Object> mudarCenario(@RequestBody Map<String, Object> payload) {
        this.cenarioAtual = String.valueOf(payload.getOrDefault("cenario", "porto"));
        this.cenarioTitulo = switch (cenarioAtual) {
            case "conves" -> "Convés do Galeão — Tempestade em Alto-Mar";
            case "ruinas" -> "Ilha das Ruínas — Santuário Esquecido";
            case "taverna" -> "Taverna Subterrânea — Porto dos Renegados";
            default -> "Porto Pirata — Docas da Alvorada";
        };
        for (String hId : herois.keySet()) renovarEstoqueTaverna(hId);
        registrarLog("🗺️ Cenário alterado para: " + cenarioTitulo + " (Estoque da Taverna renovado!)");
        return Map.of("ok", true);
    }

    @PostMapping("/mestre/novo-inimigo")
    public Map<String, Object> novoInimigo(@RequestBody Map<String, Object> payload) {
        String nome = payload.getOrDefault("nome", "Corsário Sombrio").toString();
        int pv = Integer.parseInt(payload.getOrDefault("pv", 35).toString());
        int atk = Integer.parseInt(payload.getOrDefault("atk", 4).toString());
        int def = Integer.parseInt(payload.getOrDefault("def", 1).toString());
        int vlc = Integer.parseInt(payload.getOrDefault("vlc", 3).toString());
        String arquetipo = payload.getOrDefault("arquetipo", "corsario").toString();
        boolean limparAnteriores = Boolean.parseBoolean(payload.getOrDefault("limpar", "false").toString());

        if (limparAnteriores) inimigos.clear();
        adicionarInimigoInterno(nome, pv, atk, def, vlc, arquetipo);
        recalcularOrdemTurnos();
        registrarLog("💀 Oponente adicionado: " + nome + " (PV " + pv + " | VLC " + vlc + ")!");
        return Map.of("ok", true);
    }

    @PostMapping("/mestre/remover-inimigo")
    public Map<String, Object> removerInimigo(@RequestBody Map<String, Object> payload) {
        String inimigoId = payload.get("inimigoId").toString();
        inimigos.removeIf(i -> inimigoId.equals(((Map<String, Object>) i).get("id")));
        recalcularOrdemTurnos();
        registrarLog("🗑️ Mestre removeu um oponente do campo.");
        verificarFimDeCombate();
        return Map.of("ok", true);
    }

    @PostMapping("/mestre/heroi")
    public Map<String, Object> ajustarHeroi(@RequestBody Map<String, Object> payload) {
        Personagem p = herois.get(payload.get("personagemId").toString());
        if (p == null) return Map.of("erro", "Herói inválido.");
        String acao = payload.get("acao").toString();
        switch (acao) {
            case "ouro" -> { p.setOuro(p.getOuro() + 15); registrarLog("💰 Mestre concedeu +15g para " + p.getNome()); }
            case "nivel" -> {
                p.setNivel(p.getNivel() + 1);
                p.setPvMax(p.getPvMax() + 4);
                p.setPv(p.getPvMax());
                p.setAtk(p.getAtk() + 1);
                p.setVlc(p.getVlc() + 1);
                renovarEstoqueTaverna(p.getId());
                recalcularOrdemTurnos();
                registrarLog("⭐ " + p.getNome() + " subiu para o Nível " + p.getNivel() + " (Novos Tiers na Taverna)!");
            }
            case "fruta" -> {
                String fNome = payload.getOrDefault("frutaNome", "Fruta do Poder").toString();
                p.setFrutaNome(fNome);
                p.setAtk(p.getAtk() + 2);
                Carta cartaFruta = new Carta("fruta_" + p.getId(), "Poder: " + fNome, "ATAQUE", "RARA", 3, "PERFURAR", false, 2, 12, "AOE_PERFURAR", "Fruta do Poder: causa 12 + ATK dano em área ignorando Escudo.", "");
                p.getBaralho().add(cartaFruta);
                registrarLog("🍎 " + p.getNome() + " comeu [" + fNome + "] (+2 ATK e nova carta Rara no baralho)!");
            }
            case "bonusDado" -> {
                p.setBonusImproviso(p.getBonusImproviso() + 3);
                registrarLog("🎲 " + p.getNome() + " recebeu +3 de bônus para Improviso!");
            }
        }
        return Map.of("ok", true);
    }

    @PostMapping("/mestre/restaurar-save")
    public Map<String, Object> restaurarSave(@RequestBody Map<String, Object> save) {
        if (save == null || !save.containsKey("herois")) return Map.of("erro", "Save inválido.");
        if (save.containsKey("cenario")) this.cenarioAtual = save.get("cenario").toString();
        if (save.containsKey("cenarioTitulo")) this.cenarioTitulo = save.get("cenarioTitulo").toString();

        if (save.get("inimigos") instanceof List) {
            this.inimigos.clear();
            List listaIni = (List) save.get("inimigos");
            for (Object objM : listaIni) {
                Map<String, Object> m = (Map<String, Object>) objM;
                String arq = String.valueOf(m.getOrDefault("arquetipo", "corsario"));
                int atk = Integer.parseInt(m.get("atk").toString());
                m.put("baralho", gerarBaralhoInimigo(arq, atk));
                this.inimigos.add(m);
            }
        }
        if (save.get("herois") instanceof List) {
            List listaHerois = (List) save.get("herois");
            for (Object objH : listaHerois) {
                Map<String, Object> dadosH = (Map<String, Object>) objH;
                Personagem p = herois.get(dadosH.get("id").toString());
                if (p != null) {
                    p.setNivel(Integer.parseInt(dadosH.get("nivel").toString()));
                    p.setOuro(Integer.parseInt(dadosH.get("ouro").toString()));
                    p.setPv(Integer.parseInt(dadosH.get("pv").toString()));
                    p.setPvMax(Integer.parseInt(dadosH.get("pvMax").toString()));
                    p.setEp(Integer.parseInt(dadosH.get("ep").toString()));
                    p.setEpMax(Integer.parseInt(dadosH.get("epMax").toString()));
                    p.setAtk(Integer.parseInt(dadosH.get("atk").toString()));
                    p.setDef(Integer.parseInt(dadosH.get("def").toString()));
                    p.setVlc(Integer.parseInt(dadosH.getOrDefault("vlc", p.getVlc()).toString()));
                    p.setEscudo(Integer.parseInt(dadosH.get("escudo").toString()));
                    p.setFrutaNome(String.valueOf(dadosH.getOrDefault("frutaNome", "")));
                    p.setQueimasRealizadas(Integer.parseInt(dadosH.getOrDefault("queimasRealizadas", 0).toString()));
                    p.setMortoNarrativo(Boolean.parseBoolean(dadosH.getOrDefault("mortoNarrativo", "false").toString()));
                    p.setPvAntesMorte(Integer.parseInt(dadosH.getOrDefault("pvAntesMorte", p.getPvMax()).toString()));

                    if (dadosH.get("baralho") instanceof List) {
                        List listaCartas = (List) dadosH.get("baralho");
                        if (!listaCartas.isEmpty()) {
                            p.getBaralho().clear();
                            for (Object objC : listaCartas) {
                                Map<String, Object> cDados = (Map<String, Object>) objC;
                                Carta c = new Carta(
                                    String.valueOf(cDados.getOrDefault("id", "c_save")),
                                    String.valueOf(cDados.getOrDefault("nome", "Carta")),
                                    String.valueOf(cDados.getOrDefault("tipo", "ATAQUE")),
                                    String.valueOf(cDados.getOrDefault("raridade", "COMUM")),
                                    Integer.parseInt(cDados.getOrDefault("tier", 1).toString()),
                                    String.valueOf(cDados.getOrDefault("palavraChave", "")),
                                    Boolean.parseBoolean(cDados.getOrDefault("basica", "false").toString()),
                                    Integer.parseInt(cDados.getOrDefault("custoEp", 1).toString()),
                                    Integer.parseInt(cDados.getOrDefault("valorBase", 4).toString()),
                                    String.valueOf(cDados.getOrDefault("efeitoEspecial", "")),
                                    String.valueOf(cDados.getOrDefault("descricao", "")),
                                    String.valueOf(cDados.getOrDefault("imagemUrl", ""))
                                );
                                c.setNivel(Integer.parseInt(cDados.getOrDefault("nivel", 1).toString()));
                                p.getBaralho().add(c);
                            }
                        }
                    }
                    renovarEstoqueTaverna(p.getId());
                }
            }
        }
        recalcularOrdemTurnos();
        registrarLog("📖 Crônica restaurada! Baralhos e progresso carregados.");
        return Map.of("ok", true);
    }

    @PostMapping("/mestre/resetar")
    public Map<String, Object> resetar() {
        inicializarJogo();
        return Map.of("ok", true);
    }

    private void registrarLog(String texto) {
        logs.add(0, texto);
        if (logs.size() > 40) logs.remove(logs.size() - 1);
    }
}
