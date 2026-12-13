package com.example.smartlivingmobile.utils;

import com.example.smartlivingmobile.modelo.Movimento;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;

public class MovimentoJsonParser {

    public static Movimento parserJsonMovimento(
            JSONObject json) throws JSONException {

        return new Movimento(
                json.getInt("id"),
                json.getInt("item_id"),
                json.getInt("utilizador_id"),
                json.getString("item_nome"),
                json.getString("utilizador_nome"),
                json.getDouble("quantidade_anterior"),
                json.getDouble("quantidade_nova"),
                json.getString("data_movimento")
        );
    }

    public static ArrayList<Movimento> parserJsonMovimentos(
            JSONArray resposta) throws JSONException {

        ArrayList<Movimento> movimentos =
                new ArrayList<>();

        for (int i = 0; i < resposta.length(); i++) {

            movimentos.add(
                    parserJsonMovimento(
                            resposta.getJSONObject(i)
                    )
            );
        }

        return movimentos;
    }
}