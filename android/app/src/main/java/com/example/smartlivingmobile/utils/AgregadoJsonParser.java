package com.example.smartlivingmobile.utils;

import com.example.smartlivingmobile.modelo.Agregado;

import org.json.JSONException;
import org.json.JSONObject;

public class AgregadoJsonParser {

    public static Agregado parserJsonAgregado(
            JSONObject json) throws JSONException {

        return new Agregado(
                json.getInt("id"),
                json.getString("nome"),
                json.getInt("gestor_id")
        );
    }
}