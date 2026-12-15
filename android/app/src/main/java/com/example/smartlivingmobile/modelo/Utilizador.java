package com.example.smartlivingmobile.modelo;

public class Utilizador {

    private int id;
    private String nome;
    private String username;
    private String email;
    private String telefone;

    public Utilizador(int id, String nome, String username, String email, String telefone) {
        this.id = id;
        this.nome = nome;
        this.username = username;
        this.email = email;
        this.telefone = telefone;
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getTelefone() {
        return telefone;
    }
}