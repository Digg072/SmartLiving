package com.example.smartlivingmobile.listeners;

import com.example.smartlivingmobile.modelo.Movimento;

import java.util.ArrayList;

public interface MovimentosListener {

    void onRefreshListaMovimentos(
            ArrayList<Movimento> movimentos
    );

    void onErroMovimentos(String mensagem);
}