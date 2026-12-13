package com.example.smartlivingmobile.listeners;

import com.example.smartlivingmobile.modelo.Agregado;

public interface AgregadoListener {

    void onAgregadoCarregado(Agregado agregado);

    void onErroAgregado(String mensagem);
}