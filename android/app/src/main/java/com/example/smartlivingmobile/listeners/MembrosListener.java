package com.example.smartlivingmobile.listeners;

import com.example.smartlivingmobile.modelo.Membro;

import java.util.ArrayList;

public interface MembrosListener {

    void onRefreshListaMembros(ArrayList<Membro> membros);

    void onErroMembros(String mensagem);
}