package com.example.smartlivingmobile.modelo;

import android.content.Context;
import android.content.SharedPreferences;

import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;

import com.example.smartlivingmobile.ConfigServidorActivity;

import android.util.Base64;

import com.android.volley.Request;
import com.android.volley.toolbox.JsonArrayRequest;

import com.example.smartlivingmobile.listeners.LoginListener;

import org.json.JSONObject;
import org.json.JSONException;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.android.volley.DefaultRetryPolicy;

public class SingletonGestorSmartLiving {

    // Única instância da classe
    private static SingletonGestorSmartLiving INSTANCE = null;

    // Fila de pedidos HTTP
    private final RequestQueue volleyQueue;

    private final Context appContext;
    private String usernameAutenticado;
    private String passwordAutenticada;

    // Construtor privado
    private SingletonGestorSmartLiving(Context context) {

        appContext = context.getApplicationContext();

        volleyQueue = Volley.newRequestQueue(appContext);
    }

    // Obter a única instância
    public static synchronized SingletonGestorSmartLiving getInstance(
            Context context) {

        if (INSTANCE == null) {
            INSTANCE = new SingletonGestorSmartLiving(context);
        }

        return INSTANCE;
    }

    // Obter o URL guardado nas SharedPreferences
    private String getUrlAPI() {

        SharedPreferences preferences =
                appContext.getSharedPreferences(
                        ConfigServidorActivity.PREFS_NAME,
                        Context.MODE_PRIVATE
                );

        return preferences.getString(
                ConfigServidorActivity.API_URL_KEY,
                ""
        );
    }

    // Verificar se existe um servidor configurado
    public boolean temServidorConfigurado() {
        return !getUrlAPI().isEmpty();
    }


    public void loginAPI(
            final String username,
            final String password,
            final LoginListener loginListener) {

        String url = getUrlAPI();

        if (url.isEmpty()) {
            loginListener.onErroLogin(
                    "Configura primeiro o servidor da API."
            );
            return;
        }

        // Credenciais HTTP Basic
        String credenciais = username + ":" + password;

        String autenticacao = Base64.encodeToString(
                credenciais.getBytes(StandardCharsets.UTF_8),
                Base64.NO_WRAP
        );

        String urlLogin = url + "/utilizadores";

        android.util.Log.d(
                "SmartLivingAPI",
                "URL do pedido: " + urlLogin
        );

        JsonArrayRequest pedido = new JsonArrayRequest(
                Request.Method.GET,
                urlLogin,
                null,

                resposta -> {
                    try {
                        if (resposta.length() == 0) {
                            loginListener.onErroLogin(
                                    "Não foi encontrado o utilizador."
                            );
                            return;
                        }

                        JSONObject utilizador =
                                resposta.getJSONObject(0);

                        // Guardar credenciais em memória
                        usernameAutenticado = username;
                        passwordAutenticada = password;

                        loginListener.onValidateLogin(utilizador);

                    } catch (JSONException e) {
                        loginListener.onErroLogin(
                                "Erro ao interpretar os dados."
                        );
                    }
                },


                erro -> {
                    int codigo = erro.networkResponse != null
                            ? erro.networkResponse.statusCode
                            : -1;

                    String tipoErro = erro.getClass().getSimpleName();

                    android.util.Log.e(
                            "SmartLivingAPI",
                            "Erro no login: HTTP " + codigo,
                            erro
                    );

                    loginListener.onErroLogin(
                            "Erro: " + tipoErro + " | HTTP " + codigo
                    );
                }


        ) {
            @Override
            public Map<String, String> getHeaders() {

                Map<String, String> headers = new HashMap<>();

                headers.put(
                        "Authorization",
                        "Basic " + autenticacao
                );

                headers.put(
                        "Accept",
                        "application/json"
                );

                return headers;
            }
        };

        // Tempo máximo de espera: 15 segundos
        pedido.setRetryPolicy(new DefaultRetryPolicy(
                15000,
                0,
                1.0f
        ));

        volleyQueue.add(pedido);
    }
}