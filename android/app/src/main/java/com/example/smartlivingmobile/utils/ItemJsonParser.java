package com.example.smartlivingmobile.utils;

import com.example.smartlivingmobile.modelo.Item;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;

public class ItemJsonParser {

    public static ArrayList<Item> parserJsonItens(
            JSONArray resposta) throws JSONException {

        ArrayList<Item> itens = new ArrayList<>();

        for (int i = 0; i < resposta.length(); i++) {

            JSONObject json = resposta.getJSONObject(i);

            Item item = new Item();

            item.setId(json.getInt("id"));
            item.setNome(json.getString("nome"));
            item.setQuantidade(json.getDouble("quantidade"));
            item.setUnidade(json.getString("unidade"));
            item.setCategoriaId(json.getInt("categoria_id"));
            item.setDespensaId(json.getInt("despensa_id"));

            item.setValidade(
                    json.isNull("validade")
                            ? ""
                            : json.getString("validade")
            );

            itens.add(item);
        }

        return itens;
    }
}