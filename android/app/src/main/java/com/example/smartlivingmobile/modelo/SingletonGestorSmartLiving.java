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
import com.example.smartlivingmobile.listeners.CriarItemListener;
import com.example.smartlivingmobile.listeners.AlterarItemListener;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.example.smartlivingmobile.listeners.MovimentosListener;
import com.example.smartlivingmobile.utils.MovimentoJsonParser;
import com.example.smartlivingmobile.listeners.AgregadoListener;
import com.example.smartlivingmobile.listeners.AlterarAgregadoListener;
import com.example.smartlivingmobile.utils.AgregadoJsonParser;
import com.example.smartlivingmobile.listeners.MembrosListener;
import com.example.smartlivingmobile.utils.MembroJsonParser;
import com.example.smartlivingmobile.listeners.RegistoListener;
import com.example.smartlivingmobile.listeners.PerfilListener;
import com.example.smartlivingmobile.utils.UtilizadorJsonParser;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import com.android.volley.TimeoutError;
import com.android.volley.NetworkError;
import android.database.Cursor;
import android.database.sqlite.SQLiteException;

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
    private int utilizadorId = -1;
    private final SmartLivingBDHelper smartLivingBD;
    private int despensaIdEmMemoria = -1;

    // Dados da despensa guardados durante a sessão
    private final ArrayList<Item> itensEmMemoria = new ArrayList<>();

    private String nomeDespensaEmMemoria = "";
    private boolean despensaCarregada = false;

    private boolean modoOffline = false;

    private long ultimaAtualizacaoLocal = 0;

    // Construtor privado
    private SingletonGestorSmartLiving(Context context) {

        appContext = context.getApplicationContext();

        volleyQueue = Volley.newRequestQueue(appContext);

        smartLivingBD = new SmartLivingBDHelper(appContext);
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

                        utilizadorId = utilizador.getInt("id");

                        // Guardar credenciais em memória
                        usernameAutenticado = username;
                        passwordAutenticada = password;

                        // Limpar os dados da sessão anterior
                        limparDespensaEmMemoria();
                        modoOffline = false;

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
        pedido.setShouldCache(false);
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

        if (!temLigacaoRede()) {

            ativarModoOffline(listener);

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
                                if (despensaIdEmMemoria > 0 &&
                                        despensaIdEmMemoria != despensaId) {

                                    limparDespensaEmMemoria();
                                }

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

                        erro -> tratarErroDespensa(erro, listener)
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
        pedidoDespensa.setTag("despensa");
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

                                despensaIdEmMemoria =
                                        despensa.getInt("id");

                                despensaCarregada = true;

                                modoOffline = false;

                                // Guardar uma cópia local da despensa.
                                guardarDespensaLocal();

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
        pedidoItens.setTag("despensa");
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

    private void atualizarItemEmMemoria(Item itemAtualizado) {

        if (!despensaCarregada ||
                itemAtualizado.getDespensaId()
                        != despensaIdEmMemoria) {

            limparDespensaEmMemoria();

            return;
        }

        for (int i = 0; i < itensEmMemoria.size(); i++) {

            if (itensEmMemoria.get(i).getId()
                    == itemAtualizado.getId()) {

                itensEmMemoria.set(i, itemAtualizado);

                guardarDespensaLocal();

                return;
            }
        }

        itensEmMemoria.add(itemAtualizado);

        guardarDespensaLocal();
    }

    private String obterMensagemErro(JSONObject resposta) {

        JSONObject detalhes =
                resposta.optJSONObject("detalhes");

        if (detalhes != null) {

            java.util.Iterator<String> campos =
                    detalhes.keys();

            while (campos.hasNext()) {

                String campo = campos.next();

                JSONArray mensagens =
                        detalhes.optJSONArray(campo);

                if (mensagens != null &&
                        mensagens.length() > 0) {

                    return mensagens.optString(0);
                }
            }
        }

        return resposta.optString(
                "mensagem",
                resposta.optString(
                        "message",
                        resposta.optString(
                                "erro",
                                "Não foi possível guardar o item."
                        )
                )
        );
    }

    public void criarItemAPI(
            final JSONObject dados,
            final CriarItemListener listener) {

        if (!podeAlterarDados()) {

            listener.onErroCriarItem(
                    "Não é possível criar itens em modo offline."
            );

            return;
        }

        if (usernameAutenticado == null ||
                passwordAutenticada == null) {

            listener.onErroCriarItem(
                    "É necessário iniciar sessão."
            );
            return;
        }

        if (getUrlAPI().isEmpty()) {

            listener.onErroCriarItem(
                    "Configura primeiro o servidor."
            );
            return;
        }

        String url = getUrlAPI() + "/itens";

        JsonObjectRequest pedido = new JsonObjectRequest(
                Request.Method.POST,
                url,
                dados,

                resposta -> {

                    String estado =
                            resposta.optString("estado");

                    boolean validadeDiferente =
                            resposta.optBoolean(
                                    "validadeDiferente",
                                    false
                            );

                    String mensagem;

                    if ("acumulado".equals(estado)) {

                        mensagem =
                                "Quantidade adicionada com sucesso.";

                        if (validadeDiferente) {
                            mensagem +=
                                    " A validade original foi mantida.";
                        }

                    } else if ("criado".equals(estado)) {

                        mensagem = "Item criado com sucesso.";

                    } else {

                        mensagem =
                                "Pedido aceite pelo servidor.";
                    }

                    try {

                        Item item =
                                ItemJsonParser.parserJsonItem(
                                        resposta.getJSONObject("item")
                                );

                        atualizarItemEmMemoria(item);

                        listener.onItemGuardado(mensagem);

                    } catch (JSONException e) {

                        // O POST foi bem-sucedido.
                        // Tentar recuperar os dados através de GET.
                        final String mensagemSucesso = mensagem;

                        getItensDespensaAPI(new ItensListener() {

                            @Override
                            public void onRefreshListaItens(
                                    ArrayList<Item> itens,
                                    String nomeDespensa) {

                                listener.onItemGuardado(
                                        mensagemSucesso
                                );
                            }

                            @Override
                            public void onErroItens(
                                    String erroAtualizacao) {

                                listener.onItemGuardado(
                                        mensagemSucesso
                                                + " Não foi possível atualizar "
                                                + "a lista. Clica em Atualizar."
                                );
                            }
                        });
                    }
                },

                erro -> {

                    if (erro.networkResponse == null ||
                            erro.networkResponse.statusCode >= 500) {

                        listener.onErroCriarItem(
                                "Não foi possível confirmar a gravação. "
                                        + "Atualiza a despensa antes de tentar "
                                        + "novamente."
                        );
                        return;
                    }

                    int codigo =
                            erro.networkResponse.statusCode;

                    try {

                        String corpo = new String(
                                erro.networkResponse.data,
                                StandardCharsets.UTF_8
                        );

                        JSONObject resposta =
                                new JSONObject(corpo);

                        if (codigo == 409 &&
                                "duplicado".equals(
                                        resposta.optString("estado")
                                )) {

                            Item itemExistente =
                                    ItemJsonParser.parserJsonItem(
                                            resposta.getJSONObject("item")
                                    );

                            listener.onItemDuplicado(
                                    itemExistente
                            );

                            return;
                        }

                        listener.onErroCriarItem(
                                obterMensagemErro(resposta)
                        );

                    } catch (JSONException e) {

                        listener.onErroCriarItem(
                                "Erro ao guardar item. HTTP "
                                        + codigo
                        );
                    }
                }

        ) {
            @Override
            public Map<String, String> getHeaders() {
                return headersAutenticacao();
            }
        };

        pedido.setShouldCache(false);

        pedido.setRetryPolicy(
                new DefaultRetryPolicy(
                        15000,
                        0,
                        1.0f
                )
        );

        volleyQueue.add(pedido);
    }

    private String mensagemErroAlteracao(VolleyError erro) {

        if (erro.networkResponse == null ||
                erro.networkResponse.statusCode >= 500) {

            return "Não foi possível confirmar a operação. "
                    + "Atualiza a despensa antes de tentar novamente.";
        }

        int codigo = erro.networkResponse.statusCode;

        try {

            if (erro.networkResponse.data != null) {

                String corpo = new String(
                        erro.networkResponse.data,
                        StandardCharsets.UTF_8
                );

                JSONObject resposta = new JSONObject(corpo);

                return obterMensagemErro(resposta);
            }

        } catch (JSONException ignored) {
        }

        return "Não foi possível concluir a operação. HTTP "
                + codigo;
    }

    public void editarItemAPI(
            int itemId,
            final JSONObject dados,
            final AlterarItemListener listener) {

        if (!podeAlterarDados()) {

            listener.onErroAlterarItem(
                    "Não é possível alterar itens em modo offline."
            );

            return;
        }

        if (usernameAutenticado == null ||
                passwordAutenticada == null) {

            listener.onErroAlterarItem(
                    "É necessário iniciar sessão."
            );
            return;
        }

        if (getUrlAPI().isEmpty() || itemId <= 0) {

            listener.onErroAlterarItem(
                    "Servidor ou item inválido."
            );
            return;
        }

        String url = getUrlAPI() + "/itens/" + itemId;

        JsonObjectRequest pedido = new JsonObjectRequest(
                Request.Method.PUT,
                url,
                dados,

                resposta -> {

                    try {

                        Item item =
                                ItemJsonParser.parserJsonItem(
                                        resposta
                                );

                        atualizarItemEmMemoria(item);

                        listener.onItemAlterado(
                                "Item atualizado com sucesso."
                        );

                    } catch (JSONException e) {

                        // O PUT foi aceite pelo servidor.
                        // Recuperar os dados através de GET.
                        getItensDespensaAPI(new ItensListener() {

                            @Override
                            public void onRefreshListaItens(
                                    ArrayList<Item> itens,
                                    String nomeDespensa) {

                                listener.onItemAlterado(
                                        "Item atualizado com sucesso."
                                );
                            }

                            @Override
                            public void onErroItens(String mensagem) {

                                listener.onItemAlterado(
                                        "Item atualizado, mas não foi "
                                                + "possível atualizar a lista. "
                                                + "Clica em Atualizar na despensa."
                                );
                            }
                        });
                    }
                },

                erro -> listener.onErroAlterarItem(
                        mensagemErroAlteracao(erro)
                )

        ) {
            @Override
            public Map<String, String> getHeaders() {
                return headersAutenticacao();
            }
        };

        pedido.setShouldCache(false);

        pedido.setRetryPolicy(
                new DefaultRetryPolicy(
                        15000,
                        0,
                        1.0f
                )
        );

        volleyQueue.add(pedido);
    }

    private void removerItemEmMemoria(int itemId) {

        for (int i = 0; i < itensEmMemoria.size(); i++) {

            if (itensEmMemoria.get(i).getId() == itemId) {

                itensEmMemoria.remove(i);

                guardarDespensaLocal();

                return;
            }
        }
    }

    public void eliminarItemAPI(
            int itemId,
            final AlterarItemListener listener) {

        if (!podeAlterarDados()) {

            listener.onErroAlterarItem(
                    "Não é possível alterar itens em modo offline."
            );

            return;
        }

        if (usernameAutenticado == null ||
                passwordAutenticada == null) {

            listener.onErroAlterarItem(
                    "É necessário iniciar sessão."
            );
            return;
        }

        if (getUrlAPI().isEmpty() || itemId <= 0) {

            listener.onErroAlterarItem(
                    "Servidor ou item inválido."
            );
            return;
        }

        String url = getUrlAPI() + "/itens/" + itemId;

        StringRequest pedido = new StringRequest(
                Request.Method.DELETE,
                url,

                resposta -> {

                    removerItemEmMemoria(itemId);

                    listener.onItemAlterado(
                            "Item eliminado com sucesso."
                    );
                },

                erro -> listener.onErroAlterarItem(
                        mensagemErroAlteracao(erro)
                )

        ) {
            @Override
            public Map<String, String> getHeaders() {
                return headersAutenticacao();
            }
        };

        pedido.setShouldCache(false);

        pedido.setRetryPolicy(
                new DefaultRetryPolicy(
                        15000,
                        0,
                        1.0f
                )
        );

        volleyQueue.add(pedido);
    }

    public void getMovimentosAPI(
            final MovimentosListener listener) {

        if (usernameAutenticado == null ||
                passwordAutenticada == null) {

            listener.onErroMovimentos(
                    "É necessário iniciar sessão."
            );

            return;
        }

        if (getUrlAPI().isEmpty()) {

            listener.onErroMovimentos(
                    "Configura primeiro o servidor."
            );

            return;
        }

        String url = getUrlAPI()
                + "/movimentos/recentes?limite=5";

        JsonArrayRequest pedido = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,

                resposta -> {

                    try {

                        ArrayList<Movimento> movimentos =
                                MovimentoJsonParser
                                        .parserJsonMovimentos(
                                                resposta
                                        );

                        listener.onRefreshListaMovimentos(
                                movimentos
                        );

                    } catch (JSONException e) {

                        listener.onErroMovimentos(
                                "Erro ao interpretar os movimentos."
                        );
                    }
                },

                erro -> {

                    int codigo =
                            erro.networkResponse != null
                                    ? erro.networkResponse.statusCode
                                    : -1;

                    listener.onErroMovimentos(
                            "Erro ao consultar histórico. HTTP "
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
                new DefaultRetryPolicy(
                        15000,
                        0,
                        1.0f
                )
        );

        volleyQueue.add(pedido);
    }

    public int getUtilizadorId() {
        return utilizadorId;
    }

    public void getAgregadoAPI(
            final AgregadoListener listener) {

        if (usernameAutenticado == null ||
                passwordAutenticada == null) {

            listener.onErroAgregado(
                    "É necessário iniciar sessão."
            );
            return;
        }

        if (getUrlAPI().isEmpty()) {

            listener.onErroAgregado(
                    "Configura primeiro o servidor."
            );
            return;
        }

        String url = getUrlAPI() + "/agregados";

        JsonArrayRequest pedido = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,

                resposta -> {

                    try {

                        if (resposta.length() == 0) {

                            listener.onAgregadoCarregado(null);
                            return;
                        }

                        Agregado agregado =
                                AgregadoJsonParser
                                        .parserJsonAgregado(
                                                resposta.getJSONObject(0)
                                        );

                        listener.onAgregadoCarregado(agregado);

                    } catch (JSONException e) {

                        listener.onErroAgregado(
                                "Erro ao interpretar o agregado."
                        );
                    }
                },

                erro -> listener.onErroAgregado(
                        mensagemErroAlteracao(erro)
                )

        ) {
            @Override
            public Map<String, String> getHeaders() {
                return headersAutenticacao();
            }
        };

        pedido.setShouldCache(false);

        pedido.setRetryPolicy(
                new DefaultRetryPolicy(
                        15000,
                        0,
                        1.0f
                )
        );

        volleyQueue.add(pedido);
    }

    private void limparDespensaEmMemoria() {

        volleyQueue.cancelAll("despensa");

        itensEmMemoria.clear();

        categoriasEmMemoria.clear();

        nomeDespensaEmMemoria = "";

        despensaIdEmMemoria = -1;

        despensaCarregada = false;

        try {

            smartLivingBD.limparBD();

        } catch (android.database.sqlite.SQLiteException e) {

            android.util.Log.e(
                    "SmartLivingSQLite",
                    "Erro ao limpar os dados locais.",
                    e
            );
        }
    }

    private void atualizarDespensaAposAgregado(
            String mensagemSucesso,
            AlterarAgregadoListener listener) {

        limparDespensaEmMemoria();

        getItensDespensaAPI(new ItensListener() {

            @Override
            public void onRefreshListaItens(
                    ArrayList<Item> itens,
                    String nomeDespensa) {

                listener.onAgregadoAlterado(
                        mensagemSucesso
                );
            }

            @Override
            public void onErroItens(String mensagem) {

                listener.onAgregadoAlterado(
                        mensagemSucesso
                                + " Não foi possível carregar "
                                + "a despensa. Clica em Atualizar."
                );
            }
        });
    }

    public void guardarAgregadoAPI(
            int agregadoId,
            String nome,
            final AlterarAgregadoListener listener) {

        if (!podeAlterarDados()) {

            listener.onErroAlterarAgregado(
                    "Não é possível alterar o agregado em modo offline."
            );

            return;
        }

        if (usernameAutenticado == null ||
                passwordAutenticada == null ||
                getUrlAPI().isEmpty()) {

            listener.onErroAlterarAgregado(
                    "Sessão ou servidor inválido."
            );
            return;
        }

        boolean emEdicao = agregadoId > 0;

        String url = getUrlAPI() + "/agregados";

        if (emEdicao) {
            url += "/" + agregadoId;
        }

        JSONObject dados = new JSONObject();

        try {

            dados.put("nome", nome);

        } catch (JSONException e) {

            listener.onErroAlterarAgregado(
                    "Erro ao preparar os dados."
            );
            return;
        }

        JsonObjectRequest pedido = new JsonObjectRequest(

                emEdicao
                        ? Request.Method.PUT
                        : Request.Method.POST,

                url,
                dados,

                resposta -> {

                    String mensagem = emEdicao
                            ? "Agregado atualizado com sucesso."
                            : "Agregado criado com sucesso.";

                    if (emEdicao) {

                        listener.onAgregadoAlterado(mensagem);

                    } else {

                        atualizarDespensaAposAgregado(
                                mensagem,
                                listener
                        );
                    }
                },

                erro -> {

                    if (erro.networkResponse == null ||
                            erro.networkResponse.statusCode >= 500) {

                        limparDespensaEmMemoria();
                    }

                    listener.onErroAlterarAgregado(
                            mensagemErroAlteracao(erro)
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
                new DefaultRetryPolicy(
                        15000,
                        0,
                        1.0f
                )
        );

        volleyQueue.add(pedido);
    }

    public void eliminarAgregadoAPI(
            int agregadoId,
            final AlterarAgregadoListener listener) {

        if (!podeAlterarDados()) {

            listener.onErroAlterarAgregado(
                    "Não é possível alterar o agregado em modo offline."
            );

            return;
        }

        if (usernameAutenticado == null ||
                passwordAutenticada == null ||
                getUrlAPI().isEmpty() ||
                agregadoId <= 0) {

            listener.onErroAlterarAgregado(
                    "Servidor ou agregado inválido."
            );
            return;
        }

        String url = getUrlAPI()
                + "/agregados/"
                + agregadoId;

        StringRequest pedido = new StringRequest(
                Request.Method.DELETE,
                url,

                resposta -> {

                    atualizarDespensaAposAgregado(
                            "Agregado eliminado com sucesso.",
                            listener
                    );
                },

                erro -> {

                    if (erro.networkResponse == null ||
                            erro.networkResponse.statusCode >= 500) {

                        limparDespensaEmMemoria();
                    }

                    listener.onErroAlterarAgregado(
                            mensagemErroAlteracao(erro)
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
                new DefaultRetryPolicy(
                        15000,
                        0,
                        1.0f
                )
        );

        volleyQueue.add(pedido);
    }

    public void getMembrosAPI(
            int agregadoId,
            final MembrosListener listener) {

        if (usernameAutenticado == null ||
                passwordAutenticada == null ||
                getUrlAPI().isEmpty() ||
                agregadoId <= 0) {

            listener.onErroMembros(
                    "Sessão ou agregado inválido."
            );
            return;
        }

        String url = getUrlAPI()
                + "/agregados/"
                + agregadoId
                + "/membros";

        JsonArrayRequest pedido = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,

                resposta -> {

                    try {

                        ArrayList<Membro> membros =
                                MembroJsonParser
                                        .parserJsonMembros(resposta);

                        listener.onRefreshListaMembros(membros);

                    } catch (JSONException e) {

                        listener.onErroMembros(
                                "Erro ao interpretar os membros."
                        );
                    }
                },

                erro -> listener.onErroMembros(
                        mensagemErroAlteracao(erro)
                )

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

    public void adicionarMembroAPI(
            int agregadoId,
            String username,
            final AlterarAgregadoListener listener) {

        if (!podeAlterarDados()) {

            listener.onErroAlterarAgregado(
                    "Não é possível alterar o agregado em modo offline."
            );

            return;
        }

        if (usernameAutenticado == null ||
                passwordAutenticada == null ||
                getUrlAPI().isEmpty() ||
                agregadoId <= 0) {

            listener.onErroAlterarAgregado(
                    "Sessão ou agregado inválido."
            );
            return;
        }

        String url = getUrlAPI()
                + "/agregados/"
                + agregadoId
                + "/membros";

        JSONObject dados = new JSONObject();

        try {

            dados.put("username", username);

        } catch (JSONException e) {

            listener.onErroAlterarAgregado(
                    "Erro ao preparar os dados."
            );
            return;
        }

        JsonObjectRequest pedido = new JsonObjectRequest(
                Request.Method.POST,
                url,
                dados,

                resposta -> listener.onAgregadoAlterado(
                        "Membro adicionado com sucesso."
                ),

                erro -> listener.onErroAlterarAgregado(
                        mensagemErroAlteracao(erro)
                )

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

    private void retirarMembroAPI(
            int agregadoId,
            int userId,
            boolean sair,
            final AlterarAgregadoListener listener) {

        if (!podeAlterarDados()) {

            listener.onErroAlterarAgregado(
                    "Não é possível alterar o agregado em modo offline."
            );

            return;
        }

        if (usernameAutenticado == null ||
                passwordAutenticada == null ||
                getUrlAPI().isEmpty() ||
                agregadoId <= 0 ||
                (!sair && userId <= 0)) {

            listener.onErroAlterarAgregado(
                    "Sessão ou agregado inválido."
            );
            return;
        }

        String url = getUrlAPI()
                + "/agregados/"
                + agregadoId;

        if (sair) {

            url += "/sair";

        } else {

            url += "/membros/" + userId;
        }

        StringRequest pedido = new StringRequest(

                sair
                        ? Request.Method.POST
                        : Request.Method.DELETE,

                url,

                resposta -> {

                    if (sair) {

                        atualizarDespensaAposAgregado(
                                "Saíste do agregado familiar.",
                                listener
                        );

                    } else {

                        listener.onAgregadoAlterado(
                                "Membro removido com sucesso."
                        );
                    }
                },

                erro -> {

                    if (sair &&
                            (erro.networkResponse == null ||
                                    erro.networkResponse.statusCode >= 500)) {

                        limparDespensaEmMemoria();
                    }

                    listener.onErroAlterarAgregado(
                            mensagemErroAlteracao(erro)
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

    public void removerMembroAPI(
            int agregadoId,
            int userId,
            AlterarAgregadoListener listener) {

        retirarMembroAPI(
                agregadoId,
                userId,
                false,
                listener
        );
    }

    public void sairAgregadoAPI(
            int agregadoId,
            AlterarAgregadoListener listener) {

        retirarMembroAPI(
                agregadoId,
                getUtilizadorId(),
                true,
                listener
        );
    }

    public void registarAPI(
            String nome,
            String username,
            String email,
            String password,
            final RegistoListener listener) {

        if (getUrlAPI().isEmpty()) {

            listener.onErroRegisto(
                    "Configura primeiro o servidor."
            );
            return;
        }

        String url = getUrlAPI() + "/utilizadores";

        JSONObject dados = new JSONObject();

        try {

            dados.put("nome", nome);
            dados.put("username", username);
            dados.put("email", email);
            dados.put("password", password);

        } catch (JSONException e) {

            listener.onErroRegisto(
                    "Erro ao preparar os dados."
            );
            return;
        }

        JsonObjectRequest pedido = new JsonObjectRequest(
                Request.Method.POST,
                url,
                dados,

                resposta -> {

                    String mensagem = resposta.optString(
                            "mensagem",
                            "Conta criada. Confirma o teu email."
                    );

                    listener.onRegistoConcluido(mensagem);
                },

                erro -> {

                    if (erro.networkResponse == null ||
                            erro.networkResponse.statusCode >= 500) {

                        listener.onErroRegisto(
                                "Não foi possível confirmar o registo. "
                                        + "Verifica o teu email antes de tentar novamente."
                        );

                        return;
                    }

                    listener.onErroRegisto(
                            mensagemErroAlteracao(erro)
                    );
                }
        );

        pedido.setShouldCache(false);

        pedido.setRetryPolicy(
                new DefaultRetryPolicy(30000, 0, 1.0f)
        );

        volleyQueue.add(pedido);
    }

    public boolean temSessao() {

        return utilizadorId > 0
                && usernameAutenticado != null
                && passwordAutenticada != null;
    }

    public void terminarSessao() {

        // Cancelar os pedidos pendentes da sessão.
        volleyQueue.cancelAll(pedido -> true);
        usernameAutenticado = null;
        passwordAutenticada = null;
        utilizadorId = -1;
        limparDespensaEmMemoria();
        modoOffline = false;
    }

    private void tratarErroPerfil(
            VolleyError erro,
            boolean alteracao,
            PerfilListener listener) {

        int codigo = erro.networkResponse != null
                ? erro.networkResponse.statusCode
                : -1;

        if (codigo == 401) {

            terminarSessao();

            listener.onErroPerfil(
                    "A sessão deixou de ser válida. "
                            + "Inicia sessão novamente."
            );

            return;
        }

        if (codigo == -1 || codigo >= 500) {

            if (alteracao) {

                terminarSessao();

                listener.onErroPerfil(
                        "Não foi possível confirmar a operação. "
                                + "Inicia sessão novamente para "
                                + "verificar o estado da conta."
                );

            } else {

                listener.onErroPerfil(
                        "Não foi possível comunicar com o servidor."
                );
            }

            return;
        }

        listener.onErroPerfil(
                mensagemErroAlteracao(erro)
        );
    }

    private void enviarPedidoPerfil(
            int metodo,
            JSONObject dados,
            final PerfilListener listener) {

        if (!temSessao() || getUrlAPI().isEmpty()) {

            listener.onErroPerfil(
                    "Sessão ou servidor inválido."
            );

            return;
        }

        boolean editar = metodo == Request.Method.PUT;

        String url = getUrlAPI()
                + "/utilizadores/"
                + utilizadorId;

        JsonObjectRequest pedido = new JsonObjectRequest(
                metodo,
                url,
                dados,

                resposta -> {

                    try {

                        Utilizador utilizador =
                                UtilizadorJsonParser
                                        .parserJsonUtilizador(resposta);

                        // Atualizar as credenciais se o
                        // username tiver sido alterado.
                        usernameAutenticado =
                                utilizador.getUsername();

                        listener.onPerfilCarregado(utilizador);

                    } catch (JSONException e) {

                        if (editar) {

                            terminarSessao();

                            listener.onErroPerfil(
                                    "Não foi possível confirmar os "
                                            + "novos dados. Inicia sessão novamente."
                            );

                        } else {

                            listener.onErroPerfil(
                                    "Erro ao interpretar o perfil."
                            );
                        }
                    }
                },

                erro -> tratarErroPerfil(
                        erro,
                        editar,
                        listener
                )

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

    public void getPerfilAPI(PerfilListener listener) {

        enviarPedidoPerfil(
                Request.Method.GET,
                null,
                listener
        );
    }

    public void editarPerfilAPI(
            String nome,
            String username,
            String email,
            String telefone,
            PerfilListener listener) {

        if (!podeAlterarDados()) {

            listener.onErroPerfil(
                    "Não é possível alterar a conta em modo offline."
            );

            return;
        }

        JSONObject dados = new JSONObject();

        try {

            dados.put("nome", nome);
            dados.put("username", username);
            dados.put("email", email);
            dados.put("telefone", telefone);

        } catch (JSONException e) {

            listener.onErroPerfil(
                    "Erro ao preparar os dados."
            );
            return;
        }

        enviarPedidoPerfil(
                Request.Method.PUT,
                dados,
                listener
        );
    }

    public void eliminarContaAPI(
            final PerfilListener listener) {

        if (!podeAlterarDados()) {

            listener.onErroPerfil(
                    "Não é possível alterar a conta em modo offline."
            );

            return;
        }

        if (!temSessao() || getUrlAPI().isEmpty()) {

            listener.onErroPerfil(
                    "Sessão ou servidor inválido."
            );

            return;
        }

        String url = getUrlAPI()
                + "/utilizadores/"
                + utilizadorId;

        StringRequest pedido = new StringRequest(
                Request.Method.DELETE,
                url,

                resposta -> {

                    terminarSessao();

                    listener.onContaEliminada();
                },

                erro -> tratarErroPerfil(
                        erro,
                        true,
                        listener
                )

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

    private void guardarDespensaLocal() {

        if (!temSessao() ||
                !despensaCarregada ||
                despensaIdEmMemoria <= 0) {

            return;
        }

        try {

            smartLivingBD.guardarDespensaBD(
                    utilizadorId,
                    getUrlAPI(),
                    despensaIdEmMemoria,
                    nomeDespensaEmMemoria,
                    itensEmMemoria,
                    categoriasEmMemoria
            );

        } catch (android.database.sqlite.SQLiteException e) {

            android.util.Log.e(
                    "SmartLivingSQLite",
                    "Erro ao guardar a despensa local.",
                    e
            );
        }
    }

    public boolean temLigacaoRede() {

        ConnectivityManager connectivityManager =
                (ConnectivityManager) appContext.getSystemService(
                        Context.CONNECTIVITY_SERVICE
                );

        if (connectivityManager == null) {
            return false;
        }

        Network rede = connectivityManager.getActiveNetwork();

        if (rede == null) {
            return false;
        }

        NetworkCapabilities capacidades =
                connectivityManager.getNetworkCapabilities(rede);

        return capacidades != null &&
                capacidades.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_INTERNET
                );
    }

    public boolean estaOffline() {

        if (!temLigacaoRede()) {
            modoOffline = true;
        }

        return modoOffline;
    }

    public boolean podeAlterarDados() {

        return temSessao() && !estaOffline();
    }

    private boolean carregarDespensaLocal() {

        if (!temSessao()) {
            return false;
        }

        try (Cursor cursor = smartLivingBD.getDespensaBD(
                utilizadorId,
                getUrlAPI()
        )) {

            if (!cursor.moveToFirst()) {
                return false;
            }

            int despensaId = cursor.getInt(
                    cursor.getColumnIndexOrThrow("despensa_id")
            );

            String nome = cursor.getString(
                    cursor.getColumnIndexOrThrow("nome")
            );

            ArrayList<Item> itens =
                    smartLivingBD.getAllItensBD(despensaId);

            Map<Integer, String> categorias =
                    smartLivingBD.getCategoriasBD();

            itensEmMemoria.clear();

            itensEmMemoria.addAll(itens);

            categoriasEmMemoria.clear();

            categoriasEmMemoria.putAll(categorias);

            despensaIdEmMemoria = despensaId;

            nomeDespensaEmMemoria = nome;

            despensaCarregada = true;

            return true;

        } catch (android.database.sqlite.SQLiteException e) {

            android.util.Log.e(
                    "SmartLivingSQLite",
                    "Erro ao consultar a despensa local.",
                    e
            );

            return false;
        }
    }

    private void ativarModoOffline(
            ItensListener listener) {

        modoOffline = true;

        if (carregarDespensaLocal()) {

            listener.onRefreshListaItens(
                    getItensEmMemoria(),
                    nomeDespensaEmMemoria
            );

        } else {

            limparDespensaEmMemoria();

            listener.onErroItens(
                    "Sem ligação ao servidor e sem "
                            + "dados locais disponíveis."
            );
        }
    }

    private void tratarErroDespensa(
            VolleyError erro,
            ItensListener listener) {

        if (erro.networkResponse == null &&
                (erro instanceof com.android.volley.TimeoutError ||
                        erro instanceof com.android.volley.NoConnectionError ||
                        erro instanceof com.android.volley.NetworkError)) {

            ativarModoOffline(listener);

            return;
        }

        int codigo = erro.networkResponse != null
                ? erro.networkResponse.statusCode
                : -1;

        if (codigo == 401) {

            terminarSessao();

            listener.onErroItens(
                    "Sessão inválida. Inicia sessão novamente."
            );

            return;
        }

        if (codigo == 403 || codigo == 404) {

            limparDespensaEmMemoria();

            listener.onErroItens(
                    "Não foi possível aceder à despensa. HTTP "
                            + codigo
            );

            return;
        }

        listener.onErroItens(
                "Erro ao consultar a despensa. HTTP "
                        + codigo
        );
    }
}