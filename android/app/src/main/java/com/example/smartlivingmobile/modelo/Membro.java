package com.example.smartlivingmobile.modelo;

public class Membro {

    private int userId;
    private String username;
    private String nome;
    private String papel;

    public Membro(int userId, String username, String nome, String papel){
        this.userId = userId;
        this.username = username;
        this.nome = nome;
        this.papel = papel;
    }

    public int getUserId() {
        return userId;
    }

    public String getNome() {
        return nome;
    }

    public String getUsername() {
        return username;
    }

    public String getPapel() {
        return papel;
    }

    public boolean eGestor() {
        return "gestor".equals(papel);
    }
}