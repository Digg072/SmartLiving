package com.example.smartlivingmobile;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.method.DigitsKeyListener;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.smartlivingmobile.databinding.ActivityItemFormBinding;
import com.example.smartlivingmobile.listeners.CriarItemListener;
import com.example.smartlivingmobile.modelo.Item;
import com.example.smartlivingmobile.modelo.SingletonGestorSmartLiving;

import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.text.Collator;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;
import com.example.smartlivingmobile.listeners.AlterarItemListener;

public class ItemFormActivity extends AppCompatActivity implements CriarItemListener, AlterarItemListener {
    private ActivityItemFormBinding binding;

    private SingletonGestorSmartLiving gestor;

    private final ArrayList<Integer> idsCategorias =
            new ArrayList<>();

    private final ArrayList<Item> itensCategoria =
            new ArrayList<>();

    private final String[] unidades = {
            "Seleciona uma unidade",
            "un", "kg", "g", "L", "ml", "pacote", "lata"
    };

    private final Locale portugal =
            Locale.forLanguageTag("pt-PT");

    private boolean modoNovo = false;
    private boolean aGuardar = false;

    private int ultimaCategoria = -1;

    private String validadeISO = "";

    private JSONObject dadosPendentes;
    public static final String EXTRA_ITEM_ID = "item_id";

    private int itemId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        binding = ActivityItemFormBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(
                binding.main,
                (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        gestor = SingletonGestorSmartLiving.getInstance(this);

        itemId = getIntent().getIntExtra(
                EXTRA_ITEM_ID,
                -1
        );

        modoNovo = modoEdicao();

        if (!gestor.temDespensaCarregada()) {

            Toast.makeText(
                    this,
                    "Atualiza primeiro a despensa.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        // Aceitar vírgulas e pontos decimais.
        binding.edtQuantidade.setKeyListener(
                DigitsKeyListener.getInstance("0123456789,.")
        );

        binding.txtVoltar.setOnClickListener(v -> finish());

        preencherCategorias();
        preencherUnidades();

        configurarListeners();

        if (modoEdicao()) {

            prepararEdicao();

        } else {

            carregarItensCategoria();
        }

        atualizarCampos();
    }

    @Override
    public void onItemGuardado(String mensagem) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        aGuardar = false;

        dadosPendentes = null;

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show();

        finish();
    }

    @Override
    public void onItemDuplicado(Item item) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        aGuardar = false;

        atualizarCampos();

        String categoria =
                gestor.getNomeCategoriaEmMemoria(
                        item.getCategoriaId()
                );

        String mensagem =
                "Encontrámos um item semelhante: "
                        + item.getNome()
                        + "\n\nCategoria: " + categoria
                        + "\nUnidade: " + item.getUnidade()
                        + "\nValidade: "
                        + (item.getValidade() == null ||
                        item.getValidade().isEmpty()
                        ? "Sem validade"
                        : formatarValidade(item.getValidade()))
                        + "\n\nQueres associar a quantidade "
                        + "ao item existente?"
                        + "\n\nSerão mantidas a categoria, "
                        + "a unidade e a validade originais.";

        if (!item.getUnidade().equals(
                dadosPendentes.optString("unidade"))) {

            mensagem += "\n\nAtenção: a unidade é diferente. "
                    + "A quantidade não será convertida.";
        }

        new AlertDialog.Builder(this)

                .setTitle("Já existe um item semelhante!")

                .setMessage(mensagem)

                .setPositiveButton(
                        "Sim, associar",
                        (dialog, which) -> {

                            BigDecimal quantidade =
                                    new BigDecimal(
                                            dadosPendentes.optString(
                                                    "quantidade"
                                            )
                                    );

                            if (!quantidadeValida(
                                    quantidade,
                                    item.getUnidade())) {

                                Toast.makeText(
                                        this,
                                        "A quantidade é incompatível "
                                                + "com a unidade do item existente.",
                                        Toast.LENGTH_LONG
                                ).show();

                                return;
                            }

                            enviarDecisaoDuplicado("associar");
                        }
                )

                .setNegativeButton(
                        "Não, criar separado",
                        (dialog, which) ->
                                enviarDecisaoDuplicado("separado")
                )

                .setNeutralButton(
                        "Cancelar",
                        (dialog, which) -> {
                            dadosPendentes = null;
                        }
                )

                .show();
    }

    @Override
    public void onErroCriarItem(String mensagem) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        aGuardar = false;

        dadosPendentes = null;

        atualizarCampos();

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show();
    }

    private void preencherCategorias() {

        Map<Integer, String> categorias =
                gestor.getCategoriasEmMemoria();

        ArrayList<Map.Entry<Integer, String>> entradas =
                new ArrayList<>(categorias.entrySet());

        Collator comparador =
                Collator.getInstance(portugal);

        entradas.sort((a, b) ->
                comparador.compare(
                        a.getValue(),
                        b.getValue()
                )
        );

        idsCategorias.clear();
        idsCategorias.add(0);

        ArrayList<String> nomes =
                new ArrayList<>();

        nomes.add("Seleciona uma categoria");

        for (Map.Entry<Integer, String> categoria : entradas) {

            idsCategorias.add(categoria.getKey());
            nomes.add(categoria.getValue());
        }

        preencherSpinner(
                binding.spinnerCategoria,
                nomes
        );
    }

    private void preencherSpinner(
            Spinner spinner,
            ArrayList<String> valores) {

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        valores
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);
    }

    private int categoriaSelecionada() {

        int posicao =
                binding.spinnerCategoria.getSelectedItemPosition();

        if (posicao < 0 ||
                posicao >= idsCategorias.size()) {

            return 0;
        }

        return idsCategorias.get(posicao);
    }

    private void preencherUnidades() {

        ArrayList<String> lista =
                new ArrayList<>();

        for (String unidade : unidades) {
            lista.add(unidade);
        }

        preencherSpinner(
                binding.spinnerUnidade,
                lista
        );
    }

    private String unidadeSelecionada() {

        int posicao =
                binding.spinnerUnidade.getSelectedItemPosition();

        if (posicao <= 0 ||
                posicao >= unidades.length) {

            return "";
        }

        return unidades[posicao];
    }

    private void selecionarUnidade(String unidade) {

        for (int i = 1; i < unidades.length; i++) {

            if (unidades[i].equals(unidade)) {

                binding.spinnerUnidade.setSelection(i);
                return;
            }
        }

        binding.spinnerUnidade.setSelection(0);
    }

    private void carregarItensCategoria() {

        int categoriaId = categoriaSelecionada();

        itensCategoria.clear();

        for (Item item : gestor.getItensEmMemoria()) {

            if (item.getCategoriaId() == categoriaId) {
                itensCategoria.add(item);
            }
        }

        Collator comparador =
                Collator.getInstance(portugal);

        itensCategoria.sort((a, b) ->
                comparador.compare(
                        a.getNome(),
                        b.getNome()
                )
        );

        ArrayList<String> nomes =
                new ArrayList<>();

        if (categoriaId == 0) {

            nomes.add("Seleciona primeiro uma categoria");

        } else if (itensCategoria.isEmpty()) {

            nomes.add("Não existem itens nesta categoria");

        } else {

            nomes.add("Seleciona um item");
        }

        for (Item item : itensCategoria) {

            String descricao = item.getNome()
                    + " (" + item.getUnidade();

            if (item.getValidade() != null &&
                    !item.getValidade().isEmpty()) {

                descricao += " — "
                        + formatarValidade(item.getValidade());
            }

            descricao += ")";

            nomes.add(descricao);
        }

        preencherSpinner(
                binding.spinnerItemExistente,
                nomes
        );

        binding.spinnerItemExistente.setSelection(0);
    }

    private Item itemExistenteSelecionado() {

        int posicao =
                binding.spinnerItemExistente
                        .getSelectedItemPosition();

        if (posicao <= 0 ||
                posicao > itensCategoria.size()) {

            return null;
        }

        return itensCategoria.get(posicao - 1);
    }

    private void preencherItemExistente() {

        Item item = itemExistenteSelecionado();

        if (item == null) {

            limparCamposItem();
            return;
        }

        binding.edtNome.setText(item.getNome());

        selecionarUnidade(item.getUnidade());

        definirValidade(item.getValidade());
    }

    private void limparCamposItem() {

        binding.edtNome.setText("");

        binding.spinnerUnidade.setSelection(0);

        definirValidade("");
    }

    private void atualizarCampos() {

        if (modoEdicao()) {

            boolean editavel = !aGuardar;

            binding.spinnerCategoria.setEnabled(editavel);

            binding.edtNome.setEnabled(editavel);

            binding.spinnerUnidade.setEnabled(editavel);

            binding.edtQuantidade.setEnabled(editavel);

            binding.edtValidade.setEnabled(editavel);

            binding.btnLimparValidade.setEnabled(editavel);

            binding.txtVoltar.setEnabled(editavel);

            binding.btnGuardarItem.setEnabled(editavel);

            binding.btnGuardarItem.setText(
                    aGuardar
                            ? "A guardar..."
                            : "Guardar Alterações"
            );

            return;
        }

        boolean temCategoria =
                categoriaSelecionada() > 0;

        boolean itemSelecionado =
                itemExistenteSelecionado() != null;

        boolean podePreencher =
                temCategoria && !aGuardar;

        binding.spinnerCategoria.setEnabled(!aGuardar);

        binding.btnAlternarModo.setEnabled(podePreencher);

        binding.btnAlternarModo.setText(
                modoNovo
                        ? "Selecionar existente"
                        : "Adicionar novo"
        );

        binding.spinnerItemExistente.setEnabled(
                podePreencher && !modoNovo
        );

        binding.edtNome.setEnabled(
                podePreencher && modoNovo
        );

        binding.spinnerUnidade.setEnabled(
                podePreencher && modoNovo
        );

        binding.edtValidade.setEnabled(
                podePreencher && modoNovo
        );

        binding.btnLimparValidade.setEnabled(
                podePreencher && modoNovo
        );

        binding.edtQuantidade.setEnabled(
                podePreencher &&
                        (modoNovo || itemSelecionado)
        );

        binding.edtQuantidade.setHint(
                modoNovo
                        ? "Quantidade"
                        : "Quantidade a acrescentar"
        );

        binding.btnGuardarItem.setEnabled(
                podePreencher &&
                        (modoNovo || itemSelecionado)
        );

        binding.btnGuardarItem.setText(
                aGuardar
                        ? "A guardar..."
                        : "Guardar Item"
        );

        binding.txtVoltar.setEnabled(!aGuardar);
    }

    private void configurarListeners() {

        binding.spinnerCategoria.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        if (modoEdicao()) {
                            return;
                        }

                        int categoriaId =
                                categoriaSelecionada();

                        if (categoriaId == ultimaCategoria) {
                            return;
                        }

                        ultimaCategoria = categoriaId;

                        modoNovo = false;

                        binding.edtQuantidade.setText("");

                        limparCamposItem();
                        carregarItensCategoria();
                        atualizarCampos();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );

        binding.spinnerItemExistente.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        if (!modoNovo) {

                            preencherItemExistente();
                            atualizarCampos();
                        }
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );

        binding.btnAlternarModo.setOnClickListener(v -> {

            modoNovo = !modoNovo;

            binding.spinnerItemExistente.setSelection(0);

            binding.edtQuantidade.setText("");

            limparCamposItem();
            atualizarCampos();

            if (modoNovo) {
                binding.edtNome.requestFocus();
            }
        });

        binding.edtValidade.setOnClickListener(
                v -> abrirDatePicker()
        );

        binding.btnLimparValidade.setOnClickListener(
                v -> definirValidade("")
        );

        binding.btnGuardarItem.setOnClickListener(
                v -> guardarItem()
        );
    }

    private String formatarValidade(String data) {

        if (data == null || data.isEmpty()) {
            return "";
        }

        try {

            return LocalDate.parse(data).format(
                    DateTimeFormatter.ofPattern(
                            "dd/MM/yyyy",
                            portugal
                    )
            );

        } catch (Exception e) {
            return data;
        }
    }

    private void definirValidade(String data) {

        validadeISO = data == null ? "" : data;

        binding.edtValidade.setText(
                formatarValidade(validadeISO)
        );
    }

    private void abrirDatePicker() {

        LocalDate data = LocalDate.now(
                ZoneId.of("Europe/Lisbon")
        );

        if (!validadeISO.isEmpty()) {

            try {
                data = LocalDate.parse(validadeISO);
            } catch (Exception ignored) {
            }
        }

        DatePickerDialog datePicker =
                new DatePickerDialog(
                        this,

                        (view, ano, mes, dia) -> {

                            LocalDate selecionada =
                                    LocalDate.of(
                                            ano,
                                            mes + 1,
                                            dia
                                    );

                            definirValidade(
                                    selecionada.toString()
                            );
                        },

                        data.getYear(),
                        data.getMonthValue() - 1,
                        data.getDayOfMonth()
                );

        datePicker.show();
    }

    private boolean unidadeInteira(String unidade) {

        return "un".equals(unidade)
                || "pacote".equals(unidade)
                || "lata".equals(unidade);
    }

    private boolean quantidadeValida(
            BigDecimal quantidade,
            String unidade) {

        if (quantidade.signum() < 0) {
            return false;
        }

        int casasDecimais =
                quantidade.stripTrailingZeros().scale();

        if (unidadeInteira(unidade)) {
            return casasDecimais <= 0;
        }

        return casasDecimais <= 1;
    }

    private BigDecimal validarQuantidade(String unidade) {

        String texto = binding.edtQuantidade
                .getText()
                .toString()
                .trim()
                .replace(',', '.');

        if (texto.isEmpty()) {

            binding.edtQuantidade.setError(
                    "Introduz a quantidade."
            );

            return null;
        }

        if (!texto.matches("[0-9]+(\\.[0-9]+)?")) {

            binding.edtQuantidade.setError(
                    "Introduz uma quantidade válida."
            );

            return null;
        }

        try {

            BigDecimal quantidade =
                    new BigDecimal(texto);

            if (!quantidadeValida(quantidade, unidade)) {

                binding.edtQuantidade.setError(
                        unidadeInteira(unidade)
                                ? "Introduz uma quantidade inteira."
                                : "Só é permitida uma casa decimal."
                );

                return null;
            }

            return quantidade;

        } catch (NumberFormatException e) {

            binding.edtQuantidade.setError(
                    "Quantidade inválida."
            );

            return null;
        }
    }

    private void guardarItem() {

        if (aGuardar) {
            return;
        }

        int categoriaId = categoriaSelecionada();

        if (categoriaId == 0) {

            Toast.makeText(
                    this,
                    "Seleciona uma categoria.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String unidade;

        Item existente = itemExistenteSelecionado();

        if (modoNovo) {

            String nome = binding.edtNome
                    .getText()
                    .toString()
                    .trim();

            if (nome.isEmpty() || nome.length() > 150) {

                binding.edtNome.setError(
                        "Introduz um nome válido até 150 caracteres."
                );

                return;
            }

            unidade = unidadeSelecionada();

            if (unidade.isEmpty()) {

                Toast.makeText(
                        this,
                        "Seleciona uma unidade.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

        } else {

            if (existente == null) {

                Toast.makeText(
                        this,
                        "Seleciona um item existente.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            unidade = existente.getUnidade();
        }

        BigDecimal quantidade =
                validarQuantidade(unidade);

        if (quantidade == null) {
            return;
        }

        try {

            JSONObject dados = new JSONObject();

            dados.put(
                    "quantidade",
                    quantidade.toPlainString()
            );

            if (modoNovo) {

                dados.put(
                        "nome",
                        binding.edtNome.getText()
                                .toString().trim()
                );

                dados.put("categoria_id", categoriaId);

                dados.put("unidade", unidade);

                dados.put(
                        "validade",
                        validadeISO.isEmpty()
                                ? JSONObject.NULL
                                : validadeISO
                );

            } else {

                dados.put(
                        "itemExistenteId",
                        existente.getId()
                );
            }

            dadosPendentes = dados;

            enviarPedido();

        } catch (JSONException e) {

            Toast.makeText(
                    this,
                    "Erro ao preparar os dados.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void enviarPedido() {

        if (aGuardar || dadosPendentes == null) {
            return;
        }

        if (!gestor.podeAlterarDados()) {

            Toast.makeText(
                    this,
                    "Não é possível guardar itens em modo offline.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        aGuardar = true;

        atualizarCampos();

        if (modoEdicao()) {

            gestor.editarItemAPI(
                    itemId,
                    dadosPendentes,
                    this
            );

        } else {

            gestor.criarItemAPI(
                    dadosPendentes,
                    this
            );
        }
    }

    private void enviarDecisaoDuplicado(String decisao) {

        if (dadosPendentes == null || aGuardar) {
            return;
        }

        try {

            dadosPendentes.put(
                    "decisaoDuplicado",
                    decisao
            );

            enviarPedido();

        } catch (JSONException e) {

            onErroCriarItem(
                    "Erro ao preparar a decisão."
            );
        }
    }

    private boolean modoEdicao() {

        return itemId > 0;
    }

    private void prepararEdicao() {

        Item item = gestor.getItemEmMemoria(itemId);

        if (item == null) {

            Toast.makeText(
                    this,
                    "Item não encontrado. Atualiza a despensa.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        binding.txtTituloFormulario.setText("Editar Item");

        binding.txtDescricaoFormulario.setText(
                "Altera os dados do item selecionado."
        );

        // Esconder controlos exclusivos da criação.
        binding.txtItemExistente.setVisibility(View.GONE);

        binding.spinnerItemExistente.setVisibility(View.GONE);

        binding.btnAlternarModo.setVisibility(View.GONE);

        // Selecionar a categoria atual.
        int posicaoCategoria =
                idsCategorias.indexOf(item.getCategoriaId());

        binding.spinnerCategoria.setSelection(
                Math.max(posicaoCategoria, 0)
        );

        binding.edtNome.setText(item.getNome());

        selecionarUnidade(item.getUnidade());

        // Apresentar a quantidade em formato português.
        String quantidade = BigDecimal
                .valueOf(item.getQuantidade())
                .stripTrailingZeros()
                .toPlainString()
                .replace('.', ',');

        binding.edtQuantidade.setText(quantidade);

        definirValidade(item.getValidade());

        binding.edtQuantidade.setHint("Quantidade total");

        binding.btnGuardarItem.setText(
                "Guardar Alterações"
        );
    }

    @Override
    public void onItemAlterado(String mensagem) {
        onItemGuardado(mensagem);
    }

    @Override
    public void onErroAlterarItem(String mensagem) {
        onErroCriarItem(mensagem);
    }
}