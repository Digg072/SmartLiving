package com.example.smartlivingmobile.modelo;

public class Movimento {

    private int id;
    private int itemId;
    private String itemNome;
    private int utilizadorId;
    private String utilizadorNome;
    private double quantidadeAnterior;
    private double quantidadeNova;
    private String dataMovimento;

    public Movimento(int id, int itemId, int utilizadorId, String itemNome, String utilizadorNome, double quantidadeAnterior, double quantidadeNova, String dataMovimento) {
        this.id = id;
        this.itemId = itemId;
        this.utilizadorId = utilizadorId;
        this.itemNome = itemNome;
        this.utilizadorNome = utilizadorNome;
        this.quantidadeAnterior = quantidadeAnterior;
        this.quantidadeNova = quantidadeNova;
        this.dataMovimento = dataMovimento;
    }

    public int getId() {
        return id;
    }

    public int getItemId() {
        return itemId;
    }

    public String getItemNome() {
        return itemNome;
    }

    public int getUtilizadorId() {
        return utilizadorId;
    }

    public String getUtilizadorNome() {
        return utilizadorNome;
    }

    public double getQuantidadeAnterior() {
        return quantidadeAnterior;
    }

    public double getQuantidadeNova() {
        return quantidadeNova;
    }

    public String getDataMovimento() {
        return dataMovimento;
    }
}