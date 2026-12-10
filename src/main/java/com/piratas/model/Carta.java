package com.piratas.model;

import java.util.UUID;

public class Carta {
    private String uid;
    private String id;
    private String nome;
    private String tipo;          // ATAQUE, DEFESA, ARMADILHA, SUPORTE, CONTROLE
    private String raridade;      // COMUM, INCOMUM, RARA
    private int tier;             // 1, 2, 3
    private String palavraChave;  // CRESCIMENTO, EFEMERA, USO_UNICO, PERFURAR ou ""
    private boolean basica;
    private int custoEp;
    private int valorBase;
    private int nivel;
    private int bonusCrescimento;
    private int reducaoCustoCombate;
    private String efeitoEspecial;
    private String descricao;
    private String imagemUrl;

    public Carta() {
        this.uid = UUID.randomUUID().toString().substring(0, 8);
        this.nivel = 1;
        this.raridade = "COMUM";
        this.tier = 1;
        this.palavraChave = "";
    }

    public Carta(String id, String nome, String tipo, String raridade, int tier,
                 String palavraChave, boolean basica, int custoEp, int valorBase,
                 String efeitoEspecial, String descricao, String imagemUrl) {
        this.uid = UUID.randomUUID().toString().substring(0, 8);
        this.id = id;
        this.nome = nome;
        this.tipo = tipo;
        this.raridade = raridade != null ? raridade : "COMUM";
        this.tier = tier;
        this.palavraChave = palavraChave != null ? palavraChave : "";
        this.basica = basica;
        this.custoEp = custoEp;
        this.valorBase = valorBase;
        this.nivel = 1;
        this.bonusCrescimento = 0;
        this.reducaoCustoCombate = 0;
        this.efeitoEspecial = efeitoEspecial != null ? efeitoEspecial : "";
        this.descricao = descricao != null ? descricao : "";
        this.imagemUrl = imagemUrl != null ? imagemUrl : "";
    }

    public Carta clonarNovaInstancia() {
        Carta copia = new Carta(
            this.id, this.nome, this.tipo, this.raridade, this.tier,
            this.palavraChave, this.basica, this.custoEp, this.valorBase,
            this.efeitoEspecial, this.descricao, this.imagemUrl
        );
        copia.setNivel(this.nivel);
        return copia;
    }

    public void resetarEstadoCombate() {
        this.bonusCrescimento = 0;
        this.reducaoCustoCombate = 0;
    }

    public int getPoderTotal() {
        return valorBase + ((nivel - 1) * 2) + bonusCrescimento;
    }

    public int getCustoEpAtual() {
        return Math.max(0, custoEp - reducaoCustoCombate);
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getRaridade() { return raridade; }
    public void setRaridade(String raridade) { this.raridade = raridade; }
    public int getTier() { return tier; }
    public void setTier(int tier) { this.tier = tier; }
    public String getPalavraChave() { return palavraChave; }
    public void setPalavraChave(String palavraChave) { this.palavraChave = palavraChave; }
    public boolean isBasica() { return basica; }
    public void setBasica(boolean basica) { this.basica = basica; }
    public int getCustoEp() { return custoEp; }
    public void setCustoEp(int custoEp) { this.custoEp = custoEp; }
    public int getValorBase() { return valorBase; }
    public void setValorBase(int valorBase) { this.valorBase = valorBase; }
    public int getNivel() { return nivel; }
    public void setNivel(int nivel) { this.nivel = nivel; }
    public int getBonusCrescimento() { return bonusCrescimento; }
    public void setBonusCrescimento(int bonusCrescimento) { this.bonusCrescimento = bonusCrescimento; }
    public int getReducaoCustoCombate() { return reducaoCustoCombate; }
    public void setReducaoCustoCombate(int reducaoCustoCombate) { this.reducaoCustoCombate = reducaoCustoCombate; }
    public String getEfeitoEspecial() { return efeitoEspecial; }
    public void setEfeitoEspecial(String efeitoEspecial) { this.efeitoEspecial = efeitoEspecial; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getImagemUrl() { return imagemUrl; }
    public void setImagemUrl(String imagemUrl) { this.imagemUrl = imagemUrl; }
}
