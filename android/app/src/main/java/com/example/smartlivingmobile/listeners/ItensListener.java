package com.example.smartlivingmobile.listeners;

import com.example.smartlivingmobile.modelo.Item;
import java.util.ArrayList;

public interface ItensListener {

    void onRefreshListaItens(
            ArrayList<Item> itens,
            String nomeDespensa
    );

    void onErroItens(String mensagem);
}