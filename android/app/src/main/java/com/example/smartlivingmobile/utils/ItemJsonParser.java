package com.example.smartlivingmobile.utils;

import com.example.smartlivingmobile.modelo.Item;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;

public class ItemJsonParser {

    // Converter um único produto
    public static Item parserJsonItem(
            JSONObject json) throws JSONException {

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

        return item;
    }

    // Converter uma lista de produtos
    public static ArrayList<Item> parserJsonItens(
            JSONArray resposta) throws JSONException {

        ArrayList<Item> itens = new ArrayList<>();

        for (int i = 0; i < resposta.length(); i++) {
            itens.add(
                    parserJsonItem(
                            resposta.getJSONObject(i)
                    )
            );
        }

        return itens;
    }
}