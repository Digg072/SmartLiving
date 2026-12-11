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
import com.android.volley.toolbox.JsonObjectRequest;
import com.example.smartlivingmobile.listeners.ItensListener;
import com.example.smartlivingmobile.utils.ItemJsonParser;

import org.json.JSONArray;
import java.util.ArrayList;
import com.example.smartlivingmobile.listeners.ItemListener;

public class SingletonGestorSmartLiving {

    // Única instância da classe
    private static SingletonGestorSmartLiving INSTANCE = null;

    private final Map<Integer, String> categoriasEmMemoria =
            new HashMap<>();

    // Fila de pedidos HTTP
    private final RequestQueue volleyQueue;

    private final Context appContext;
    private String usernameAutenticado;
    private String passwordAutenticada;

    // Dados da despensa guardados durante a sessão
    private final ArrayList<Item> itensEmMemoria = new ArrayList<>();

    private String nomeDespensaEmMemoria = "";
    private boolean despensaCarregada = false;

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

                        // Limpar os dados da sessão anterior
                        itensEmMemoria.clear();
                        nomeDespensaEmMemoria = "";
                        despensaCarregada = false;
                        categoriasEmMemoria.clear();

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


    private Map<String, String> headersAutenticacao() {

        Map<String, String> headers = new HashMap<>();

        String credenciais =
                usernameAutenticado + ":" + passwordAutenticada;

        String autenticacao = Base64.encodeToString(
                credenciais.getBytes(StandardCharsets.UTF_8),
                Base64.NO_WRAP
        );

        headers.put("Authorization", "Basic " + autenticacao);
        headers.put("Accept", "application/json");

        return headers;
    }


    public void getItensDespensaAPI(
            final ItensListener listener) {

        if (usernameAutenticado == null ||
                passwordAutenticada == null) {

            listener.onErroItens(
                    "É necessário iniciar sessão."
            );
            return;
        }

        String url = getUrlAPI();

        if (url.isEmpty()) {
            listener.onErroItens(
                    "Configura primeiro o servidor."
            );
            return;
        }

        // Primeiro pedido: obter a despensa ativa
        JsonObjectRequest pedidoDespensa =
                new JsonObjectRequest(
                        Request.Method.GET,
                        url + "/despensas/ativa",
                        null,

                        resposta -> {
                            try {
                                int despensaId =
                                        resposta.getInt("id");

                                // Segundo pedido: obter os itens
                                carregarItensAPI(
                                        despensaId,
                                        listener
                                );

                            } catch (JSONException e) {
                                listener.onErroItens(
                                        "Erro ao interpretar a despensa."
                                );
                            }
                        },

                        erro -> {
                            int codigo = erro.networkResponse != null
                                    ? erro.networkResponse.statusCode
                                    : -1;

                            listener.onErroItens(
                                    "Erro ao consultar despensa. HTTP "
                                            + codigo
                            );
                        }
                ) {
                    @Override
                    public Map<String, String> getHeaders() {
                        return headersAutenticacao();
                    }
                };

        pedidoDespensa.setRetryPolicy(
                new DefaultRetryPolicy(15000, 0, 1.0f)
        );

        pedidoDespensa.setShouldCache(false);
        volleyQueue.add(pedidoDespensa);
    }

    private void carregarItensAPI(
            int despensaId,
            final ItensListener listener) {

        String url = getUrlAPI()
                + "/despensas/"
                + despensaId
                + "/itens";

        JsonObjectRequest pedidoItens =
                new JsonObjectRequest(
                        Request.Method.GET,
                        url,
                        null,

                        resposta -> {
                            try {
                                JSONObject despensa =
                                        resposta.getJSONObject("despensa");

                                JSONArray dadosItens =
                                        resposta.getJSONArray("itens");

                                JSONArray dadosCategorias =
                                        resposta.getJSONArray("categorias");

                                // Interpretar os itens
                                ArrayList<Item> itens =
                                        ItemJsonParser.parserJsonItens(dadosItens);

                                // Interpretar as categorias
                                Map<Integer, String> categorias =
                                        new HashMap<>();

                                for (int i = 0; i < dadosCategorias.length(); i++) {

                                    JSONObject categoria =
                                            dadosCategorias.getJSONObject(i);

                                    categorias.put(
                                            categoria.getInt("id"),
                                            categoria.getString("nome")
                                    );
                                }

                                // Guardar os dados da sessão
                                itensEmMemoria.clear();
                                itensEmMemoria.addAll(itens);

                                categoriasEmMemoria.clear();
                                categoriasEmMemoria.putAll(categorias);

                                nomeDespensaEmMemoria =
                                        despensa.getString("nome");

                                despensaCarregada = true;

                                listener.onRefreshListaItens(
                                        getItensEmMemoria(),
                                        nomeDespensaEmMemoria
                                );

                            } catch (JSONException e) {
                                listener.onErroItens(
                                        "Erro ao interpretar os dados da despensa."
                                );
                            }
                        },

                        erro -> {
                            int codigo = erro.networkResponse != null
                                    ? erro.networkResponse.statusCode
                                    : -1;

                            listener.onErroItens(
                                    "Erro ao consultar itens. HTTP "
                                            + codigo
                            );
                        }
                ) {
                    @Override
                    public Map<String, String> getHeaders() {
                        return headersAutenticacao();
                    }
                };

        pedidoItens.setRetryPolicy(
                new DefaultRetryPolicy(15000, 0, 1.0f)
        );

        pedidoItens.setShouldCache(false);
        volleyQueue.add(pedidoItens);
    }

    // Verificar se já carregámos a despensa
    public boolean temDespensaCarregada() {
        return despensaCarregada;
    }

    // Obter os itens sem fazer um novo pedido HTTP
    public ArrayList<Item> getItensEmMemoria() {
        return new ArrayList<>(itensEmMemoria);
    }

    // Obter o nome da despensa
    public String getNomeDespensaEmMemoria() {
        return nomeDespensaEmMemoria;
    }



    public Item getItemEmMemoria(int itemId) {

        for (Item item : itensEmMemoria) {

            if (item.getId() == itemId) {
                return item;
            }
        }

        return null;
    }


    public void getItemAPI(
            int itemId,
            final ItemListener listener) {

        if (usernameAutenticado == null ||
                passwordAutenticada == null) {

            listener.onErroItem(
                    "É necessário iniciar sessão."
            );
            return;
        }

        if (getUrlAPI().isEmpty() || itemId <= 0) {
            listener.onErroItem(
                    "Servidor ou item inválido."
            );
            return;
        }

        String url = getUrlAPI() + "/itens/" + itemId;

        JsonObjectRequest pedido = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,

                resposta -> {
                    try {
                        Item item =
                                ItemJsonParser.parserJsonItem(
                                        resposta
                                );

                        listener.onItemCarregado(item);

                    } catch (JSONException e) {
                        listener.onErroItem(
                                "Erro ao interpretar o item."
                        );
                    }
                },

                erro -> {
                    int codigo = erro.networkResponse != null
                            ? erro.networkResponse.statusCode
                            : -1;

                    listener.onErroItem(
                            "Erro ao consultar item. HTTP "
                                    + codigo
                    );
                }
        ) {
            @Override
            public Map<String, String> getHeaders() {
                return headersAutenticacao();
            }
        };

        pedido.setShouldCache(false);

        pedido.setRetryPolicy(
                new DefaultRetryPolicy(15000, 0, 1.0f)
        );

        volleyQueue.add(pedido);
    }


    public Map<Integer, String> getCategoriasEmMemoria() {
        return new HashMap<>(categoriasEmMemoria);
    }

    public String getNomeCategoriaEmMemoria(int categoriaId) {
        return categoriasEmMemoria.getOrDefault(
                categoriaId,
                "Sem categoria"
        );
    }

}