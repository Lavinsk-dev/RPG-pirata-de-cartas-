package com.piratas.model;

import java.util.ArrayList;
import java.util.List;

public class Personagem {
    private String id;
    private String nome;
    private String titulo;
    private String profissao;
    private String imagemUrl;
    private int nivel;
    private int xp;
    private int ouro;
    private int pv;
    private int pvMax;
    private int ep;
    private int epMax;
    private int atk;
    private int def;
    private int vlc;
    private int escudo;
    private int bonusImproviso;
    private int atkTemp;
    private int defTemp;
    private String frutaNome;
    private String frutaDescricao;

    // Deck Builder & Combate
    private List<Carta> baralho = new ArrayList<>();
    private List<Carta> pilhaCompra = new ArrayList<>();
    private List<Carta> mao = new ArrayList<>();
    private List<Carta> pilhaDescarte = new ArrayList<>();
    private List<Carta> pilhaExilio = new ArrayList<>();
    private int ancorasPermitidasTurno = 1;
    private int cartasJogadasTurno = 0;
    private int descontoProximoEp = 0;
    private boolean provocarAtivo = false;
    private int contraAtaqueDano = 0;
    private boolean ignorarEscudoTurno = false;

    // Taverna & Draft
    private int queimasRealizadas = 0;
    private List<Carta> draftOpcoes = new ArrayList<>();
    private boolean draftConcluido = false;

    // Morte Narrativa (Mestre)
    private boolean mortoNarrativo = false;
    private int pvAntesMorte = 0;

    public Personagem() {}

    public Personagem(String id, String nome, String titulo, String profissao, String imagemUrl, int pvMax, int atk, int def, int vlc) {
        this.id = id;
        this.nome = nome;
        this.titulo = titulo;
        this.profissao = profissao;
        this.imagemUrl = imagemUrl;
        this.nivel = 1;
        this.xp = 0;
        this.ouro = 25;
        this.pvMax = pvMax;
        this.pv = pvMax;
        this.epMax = 4;
        this.ep = 4;
        this.atk = atk;
        this.def = def;
        this.vlc = vlc;
        this.escudo = 0;
        this.bonusImproviso = 0;
        this.atkTemp = 0;
        this.defTemp = 0;
        this.frutaNome = "";
        this.frutaDescricao = "";
    }

    public int getCustoProximaQueima() {
        if (queimasRealizadas == 0) return 15;
        if (queimasRealizadas == 1) return 25;
        return 35;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getProfissao() { return profissao; }
    public void setProfissao(String profissao) { this.profissao = profissao; }
    public String getImagemUrl() { return imagemUrl; }
    public void setImagemUrl(String imagemUrl) { this.imagemUrl = imagemUrl; }
    public int getNivel() { return nivel; }
    public void setNivel(int nivel) { this.nivel = nivel; }
    public int getXp() { return xp; }
    public void setXp(int xp) { this.xp = xp; }
    public int getOuro() { return ouro; }
    public void setOuro(int ouro) { this.ouro = ouro; }
    public int getPv() { return pv; }
    public void setPv(int pv) { this.pv = pv; }
    public int getPvMax() { return pvMax; }
    public void setPvMax(int pvMax) { this.pvMax = pvMax; }
    public int getEp() { return ep; }
    public void setEp(int ep) { this.ep = ep; }
    public int getEpMax() { return epMax; }
    public void setEpMax(int epMax) { this.epMax = epMax; }
    public int getAtk() { return atk; }
    public void setAtk(int atk) { this.atk = atk; }
    public int getDef() { return def; }
    public void setDef(int def) { this.def = def; }
    public int getVlc() { return vlc; }
    public void setVlc(int vlc) { this.vlc = vlc; }
    public int getEscudo() { return escudo; }
    public void setEscudo(int escudo) { this.escudo = escudo; }
    public int getBonusImproviso() { return bonusImproviso; }
    public void setBonusImproviso(int bonusImproviso) { this.bonusImproviso = bonusImproviso; }
    public int getAtkTemp() { return atkTemp; }
    public void setAtkTemp(int atkTemp) { this.atkTemp = atkTemp; }
    public int getDefTemp() { return defTemp; }
    public void setDefTemp(int defTemp) { this.defTemp = defTemp; }
    public String getFrutaNome() { return frutaNome; }
    public void setFrutaNome(String frutaNome) { this.frutaNome = frutaNome; }
    public String getFrutaDescricao() { return frutaDescricao; }
    public void setFrutaDescricao(String frutaDescricao) { this.frutaDescricao = frutaDescricao; }

    public List<Carta> getBaralho() { return baralho; }
    public void setBaralho(List<Carta> baralho) { this.baralho = baralho; }
    public List<Carta> getPilhaCompra() { return pilhaCompra; }
    public void setPilhaCompra(List<Carta> pilhaCompra) { this.pilhaCompra = pilhaCompra; }
    public List<Carta> getMao() { return mao; }
    public void setMao(List<Carta> mao) { this.mao = mao; }
    public List<Carta> getPilhaDescarte() { return pilhaDescarte; }
    public void setPilhaDescarte(List<Carta> pilhaDescarte) { this.pilhaDescarte = pilhaDescarte; }
    public List<Carta> getPilhaExilio() { return pilhaExilio; }
    public void setPilhaExilio(List<Carta> pilhaExilio) { this.pilhaExilio = pilhaExilio; }
    public int getAncorasPermitidasTurno() { return ancorasPermitidasTurno; }
    public void setAncorasPermitidasTurno(int ancorasPermitidasTurno) { this.ancorasPermitidasTurno = ancorasPermitidasTurno; }
    public int getCartasJogadasTurno() { return cartasJogadasTurno; }
    public void setCartasJogadasTurno(int cartasJogadasTurno) { this.cartasJogadasTurno = cartasJogadasTurno; }
    public int getDescontoProximoEp() { return descontoProximoEp; }
    public void setDescontoProximoEp(int descontoProximoEp) { this.descontoProximoEp = descontoProximoEp; }
    public boolean isProvocarAtivo() { return provocarAtivo; }
    public void setProvocarAtivo(boolean provocarAtivo) { this.provocarAtivo = provocarAtivo; }
    public int getContraAtaqueDano() { return contraAtaqueDano; }
    public void setContraAtaqueDano(int contraAtaqueDano) { this.contraAtaqueDano = contraAtaqueDano; }
    public boolean isIgnorarEscudoTurno() { return ignorarEscudoTurno; }
    public void setIgnorarEscudoTurno(boolean ignorarEscudoTurno) { this.ignorarEscudoTurno = ignorarEscudoTurno; }

    public int getQueimasRealizadas() { return queimasRealizadas; }
    public void setQueimasRealizadas(int queimasRealizadas) { this.queimasRealizadas = queimasRealizadas; }
    public List<Carta> getDraftOpcoes() { return draftOpcoes; }
    public void setDraftOpcoes(List<Carta> draftOpcoes) { this.draftOpcoes = draftOpcoes; }
    public boolean isDraftConcluido() { return draftConcluido; }
    public void setDraftConcluido(boolean draftConcluido) { this.draftConcluido = draftConcluido; }

    public boolean isMortoNarrativo() { return mortoNarrativo; }
    public void setMortoNarrativo(boolean mortoNarrativo) { this.mortoNarrativo = mortoNarrativo; }
    public int getPvAntesMorte() { return pvAntesMorte; }
    public void setPvAntesMorte(int pvAntesMorte) { this.pvAntesMorte = pvAntesMorte; }
}
