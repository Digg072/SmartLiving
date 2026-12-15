package com.example.smartlivingmobile.utils;

import com.example.smartlivingmobile.modelo.Utilizador;

import org.json.JSONException;
import org.json.JSONObject;

public class UtilizadorJsonParser {

    public static Utilizador parserJsonUtilizador(
            JSONObject json) throws JSONException {

        return new Utilizador(
                json.getInt("id"),
                json.isNull("nome")
                        ? "" : json.getString("nome"),
                json.getString("username"),
                json.getString("email"),
                json.isNull("telefone")
                        ? "" : json.getString("telefone")
        );
    }
}