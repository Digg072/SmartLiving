package com.example.smartlivingmobile.listeners;

import com.example.smartlivingmobile.modelo.Item;

public interface CriarItemListener {

    void onItemGuardado(String mensagem);

    void onItemDuplicado(Item item);

    void onErroCriarItem(String mensagem);
}