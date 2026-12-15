package com.example.smartlivingmobile.listeners;

import com.example.smartlivingmobile.modelo.Utilizador;

public interface PerfilListener {

    void onPerfilCarregado(Utilizador utilizador);

    void onErroPerfil(String mensagem);

    void onContaEliminada();
}