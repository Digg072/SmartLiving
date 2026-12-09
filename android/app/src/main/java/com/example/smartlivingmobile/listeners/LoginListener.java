package com.example.smartlivingmobile.listeners;

import org.json.JSONObject;

public interface LoginListener {

    void onValidateLogin(JSONObject utilizador);

    void onErroLogin(String mensagem);
}
