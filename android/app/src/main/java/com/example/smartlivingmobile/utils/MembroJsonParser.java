package com.example.smartlivingmobile.utils;

import com.example.smartlivingmobile.modelo.Membro;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;

public class MembroJsonParser {

    public static Membro parserJsonMembro(
            JSONObject json) throws JSONException {

        return new Membro(
                json.getInt("user_id"),
                json.getString("username"),
                json.getString("nome"),
                json.getString("papel")
        );
    }

    public static ArrayList<Membro> parserJsonMembros(
            JSONArray resposta) throws JSONException {

        ArrayList<Membro> membros = new ArrayList<>();

        for (int i = 0; i < resposta.length(); i++) {

            membros.add(
                    parserJsonMembro(
                            resposta.getJSONObject(i)
                    )
            );
        }

        return membros;
    }
}