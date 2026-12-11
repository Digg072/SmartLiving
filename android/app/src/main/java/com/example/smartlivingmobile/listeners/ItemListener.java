package com.example.smartlivingmobile.listeners;

import com.example.smartlivingmobile.modelo.Item;

public interface ItemListener {

    void onItemCarregado(Item item);

    void onErroItem(String mensagem);
}