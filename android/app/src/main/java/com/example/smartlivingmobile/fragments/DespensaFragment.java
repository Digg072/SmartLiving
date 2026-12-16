package com.example.smartlivingmobile.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.smartlivingmobile.ItemDetalhesActivity;
import com.example.smartlivingmobile.ItemFormActivity;
import com.example.smartlivingmobile.R;
import com.example.smartlivingmobile.adaptadores.ItemRecyclerAdapter;
import com.example.smartlivingmobile.databinding.FragmentDespensaBinding;
import com.example.smartlivingmobile.listeners.ItensListener;
import com.example.smartlivingmobile.modelo.Item;
import com.example.smartlivingmobile.modelo.SingletonGestorSmartLiving;

import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;

public class DespensaFragment extends Fragment
        implements ItensListener {

    private FragmentDespensaBinding binding;

    // Relacionar as posições do Spinner com IDs reais
    private final ArrayList<Integer> idsCategorias =
            new ArrayList<>();

    private final Locale portugal =
            Locale.forLanguageTag("pt-PT");

    public DespensaFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        binding = FragmentDespensaBinding.inflate(
                inflater,
                container,
                false
        );

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        binding.recyclerItens.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        // Botão Adicionar
        binding.btnAdicionarItem.setOnClickListener(v -> {

            if (!SingletonGestorSmartLiving
                    .getInstance(requireContext())
                    .podeAlterarDados()) {

                atualizarEstadoOffline();

                Toast.makeText(
                        requireContext(),
                        "Esta operação necessita de ligação ao servidor.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            Intent intent = new Intent(
                    requireContext(),
                    ItemFormActivity.class
            );

            startActivity(intent);
        });

        // Pesquisa em tempo real
        binding.edtPesquisar.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        aplicarFiltrosOrdenacao();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                }
        );

        // Filtro por categoria e ordenação
        AdapterView.OnItemSelectedListener listenerSpinner =
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        aplicarFiltrosOrdenacao();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                };

        binding.spinnerCategorias.setOnItemSelectedListener(
                listenerSpinner
        );

        binding.spinnerOrdenacao.setOnItemSelectedListener(
                listenerSpinner
        );

        // Carregar as categorias da sessão
        preencherCategorias();

        SingletonGestorSmartLiving gestor =
                SingletonGestorSmartLiving.getInstance(
                        requireContext()
                );

        // Mostrar os dados da memória
        aplicarFiltrosOrdenacao();

        // Atualizar apenas quando o utilizador clicar
        binding.btnAtualizarItens.setOnClickListener(
                v -> atualizarDespensa()
        );
    }

    // Preencher Spinner com categorias reais
    private void preencherCategorias() {

        if (binding == null) {
            return;
        }

        int categoriaAnterior = categoriaSelecionada();

        SingletonGestorSmartLiving gestor =
                SingletonGestorSmartLiving.getInstance(
                        requireContext()
                );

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

        nomes.add("Todas as categorias");

        for (Map.Entry<Integer, String> categoria : entradas) {

            idsCategorias.add(categoria.getKey());
            nomes.add(categoria.getValue());
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        nomes
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        binding.spinnerCategorias.setAdapter(adapter);

        int posicao = idsCategorias.indexOf(
                categoriaAnterior
        );

        binding.spinnerCategorias.setSelection(
                posicao >= 0 ? posicao : 0
        );
    }

    // Obter o ID da categoria selecionada
    private int categoriaSelecionada() {

        if (binding == null) {
            return 0;
        }

        int posicao =
                binding.spinnerCategorias.getSelectedItemPosition();

        if (posicao < 0 || posicao >= idsCategorias.size()) {
            return 0;
        }

        return idsCategorias.get(posicao);
    }

    // Normalizar texto como no Front-Office
    private String normalizar(String texto) {

        if (texto == null) {
            return "";
        }

        return Normalizer.normalize(
                        texto,
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}+", "")
                .toLowerCase(portugal)
                .trim();
    }

    // Filtrar e ordenar sem fazer pedidos HTTP
    private void aplicarFiltrosOrdenacao() {

        if (binding == null || !isAdded()) {
            return;
        }

        SingletonGestorSmartLiving gestor =
                SingletonGestorSmartLiving.getInstance(
                        requireContext()
                );

        atualizarEstadoOffline();

        if (!gestor.temDespensaCarregada()) {

            binding.recyclerItens.setVisibility(View.GONE);
            binding.txtDespensaVazia.setVisibility(View.VISIBLE);
            binding.txtDespensaVazia.setText(
                    "Os dados ainda não foram carregados. "
                            + "Clica em Atualizar."
            );

            return;
        }

        ArrayList<Item> todos =
                gestor.getItensEmMemoria();

        ArrayList<Item> filtrados =
                new ArrayList<>();

        String pesquisa = normalizar(
                binding.edtPesquisar.getText().toString()
        );

        int categoriaId = categoriaSelecionada();

        // Pesquisa e filtro por categoria
        for (Item item : todos) {

            boolean correspondeNome =
                    normalizar(item.getNome())
                            .startsWith(pesquisa);

            boolean correspondeCategoria =
                    categoriaId == 0 ||
                            item.getCategoriaId() == categoriaId;

            if (correspondeNome && correspondeCategoria) {
                filtrados.add(item);
            }
        }

        // Ordenação
        int ordenacao =
                binding.spinnerOrdenacao.getSelectedItemPosition();

        Map<Integer, String> categorias =
                gestor.getCategoriasEmMemoria();

        Collator comparador =
                Collator.getInstance(portugal);

        if (ordenacao == 0 || ordenacao == 1) {

            // Categoria A-Z ou Z-A
            filtrados.sort((a, b) -> {

                String categoriaA =
                        categorias.getOrDefault(
                                a.getCategoriaId(),
                                "Sem categoria"
                        );

                String categoriaB =
                        categorias.getOrDefault(
                                b.getCategoriaId(),
                                "Sem categoria"
                        );

                int resultado = comparador.compare(
                        categoriaA,
                        categoriaB
                );

                if (ordenacao == 1) {
                    resultado = -resultado;
                }

                if (resultado != 0) {
                    return resultado;
                }

                // Agrupar por ID da categoria
                resultado = Integer.compare(
                        a.getCategoriaId(),
                        b.getCategoriaId()
                );

                if (resultado != 0) {
                    return resultado;
                }

                // Dentro da categoria, nome A-Z
                return comparador.compare(
                        a.getNome(),
                        b.getNome()
                );
            });

        } else if (ordenacao == 2 || ordenacao == 3) {

            // Validade mais cedo ou mais tarde
            filtrados.sort((a, b) -> {

                String dataA = a.getValidade();
                String dataB = b.getValidade();

                boolean semDataA =
                        dataA == null || dataA.isEmpty();

                boolean semDataB =
                        dataB == null || dataB.isEmpty();

                // Sem validade fica sempre no fim
                if (semDataA != semDataB) {
                    return semDataA ? 1 : -1;
                }

                int resultado = 0;

                if (!semDataA) {

                    // Datas ISO: yyyy-MM-dd
                    resultado = dataA.compareTo(dataB);

                    if (ordenacao == 3) {
                        resultado = -resultado;
                    }
                }

                if (resultado != 0) {
                    return resultado;
                }

                return comparador.compare(
                        a.getNome(),
                        b.getNome()
                );
            });

        } else {

            // Nome A-Z ou Z-A
            filtrados.sort((a, b) -> {

                if (ordenacao == 5) {

                    return comparador.compare(
                            b.getNome(),
                            a.getNome()
                    );
                }

                return comparador.compare(
                        a.getNome(),
                        b.getNome()
                );
            });
        }

        // Apresentar os resultados
        if (filtrados.isEmpty()) {

            binding.recyclerItens.setAdapter(null);
            binding.recyclerItens.setVisibility(View.GONE);
            binding.txtDespensaVazia.setVisibility(View.VISIBLE);

            binding.txtDespensaVazia.setText(
                    todos.isEmpty()
                            ? "Ainda não existem itens na despensa."
                            : "Nenhum produto encontrado "
                              + "com os filtros selecionados."
            );

            return;
        }

        binding.txtDespensaVazia.setVisibility(View.GONE);
        binding.recyclerItens.setVisibility(View.VISIBLE);

        boolean agruparPorCategoria =
                ordenacao == 0 || ordenacao == 1;

        ItemRecyclerAdapter adapter =
                new ItemRecyclerAdapter(
                        filtrados,
                        categorias,
                        agruparPorCategoria,
                        item -> {

                            Intent intent = new Intent(
                                    requireContext(),
                                    ItemDetalhesActivity.class
                            );

                            intent.putExtra(
                                    ItemDetalhesActivity.EXTRA_ITEM_ID,
                                    item.getId()
                            );

                            startActivity(intent);
                        }
                );

        binding.recyclerItens.setAdapter(adapter);
    }

    private void atualizarEstadoOffline() {

        if (binding == null || !isAdded()) {
            return;
        }

        SingletonGestorSmartLiving gestor =
                SingletonGestorSmartLiving.getInstance(
                        requireContext()
                );

        binding.txtModoOffline.setVisibility(
                gestor.estaOffline()
                        ? View.VISIBLE
                        : View.GONE
        );

        binding.btnAdicionarItem.setEnabled(
                gestor.temDespensaCarregada()
                        && gestor.podeAlterarDados()
                        && binding.btnAtualizarItens.isEnabled()
        );
    }

    private void atualizarDespensa() {

        if (binding == null ||
                !isAdded() ||
                !binding.btnAtualizarItens.isEnabled()) {

            return;
        }

        binding.btnAtualizarItens.setEnabled(false);

        binding.btnAdicionarItem.setEnabled(false);

        binding.btnAtualizarItens.setText(
                R.string.despensa_atualizando
        );

        SingletonGestorSmartLiving
                .getInstance(requireContext())
                .getItensDespensaAPI(this);
    }

    @Override
    public void onRefreshListaItens(
            ArrayList<Item> itens,
            String nomeDespensa) {

        if (!isAdded() || binding == null) {
            return;
        }

        binding.btnAtualizarItens.setEnabled(true);

        binding.btnAtualizarItens.setText(
                R.string.despensa_atualizar
        );

        preencherCategorias();

        aplicarFiltrosOrdenacao();

        SingletonGestorSmartLiving gestor =
                SingletonGestorSmartLiving.getInstance(
                        requireContext()
                );

        if (!gestor.estaOffline()) {

            Toast.makeText(
                    requireContext(),
                    "Despensa atualizada!",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    public void onErroItens(String mensagem) {

        if (!isAdded() || binding == null) {
            return;
        }

        SingletonGestorSmartLiving gestor =
                SingletonGestorSmartLiving.getInstance(
                        requireContext()
                );

        if (!gestor.temSessao()) {

            Intent intent = new Intent(
                    requireContext(),
                    com.example.smartlivingmobile.LoginActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);

            requireActivity().finish();

            return;
        }

        binding.btnAtualizarItens.setEnabled(true);

        binding.btnAtualizarItens.setText(
                R.string.despensa_atualizar
        );

        preencherCategorias();

        aplicarFiltrosOrdenacao();

        if (!gestor.temDespensaCarregada()) {

            binding.txtDespensaVazia.setText(mensagem);
        }

        Toast.makeText(
                requireContext(),
                mensagem,
                Toast.LENGTH_LONG
        ).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onResume() {

        super.onResume();

        if (binding != null && isAdded()) {

            preencherCategorias();

            aplicarFiltrosOrdenacao();

            SingletonGestorSmartLiving gestor =
                    SingletonGestorSmartLiving.getInstance(
                            requireContext()
                    );

            if (gestor.estaOffline()) {

                atualizarDespensa();
            }
        }
    }
}