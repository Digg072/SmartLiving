package com.example.smartlivingmobile.modelo;

public class Agregado {

    private int id;
    private String nome;
    private int gestorId;

    public Agregado(int id, String nome, int gestorId) {
        this.id = id;
        this.nome = nome;
        this.gestorId = gestorId;
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public int getGestorId() {
        return gestorId;
    }
}