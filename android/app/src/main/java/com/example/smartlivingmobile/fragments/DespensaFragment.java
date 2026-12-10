package com.example.smartlivingmobile.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.smartlivingmobile.ItemFormActivity;
import com.example.smartlivingmobile.R;
import com.example.smartlivingmobile.databinding.FragmentDespensaBinding;
import android.widget.Toast;

import com.example.smartlivingmobile.modelo.Item;
import com.example.smartlivingmobile.modelo.SingletonGestorSmartLiving;
import com.example.smartlivingmobile.listeners.ItensListener;

import java.util.ArrayList;
import com.example.smartlivingmobile.adaptadores.ItemRecyclerAdapter;
import com.example.smartlivingmobile.ItemDetalhesActivity;

public class DespensaFragment extends Fragment implements ItensListener {

    private FragmentDespensaBinding binding;

    public DespensaFragment() {
        // Construtor vazio obrigatório
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        binding = FragmentDespensaBinding.inflate(
                inflater, container, false
        );


// Obter os dados da sessão atual
        SingletonGestorSmartLiving gestor =
                SingletonGestorSmartLiving.getInstance(
                        requireContext()
                );

        // Apresentar imediatamente os dados existentes
        if (gestor.temDespensaCarregada()) {

            mostrarItens(gestor.getItensEmMemoria());

        } else {

            binding.txtDespensaVazia.setText(
                    "Os dados ainda não foram carregados. "
                            + "Clica em Atualizar."
            );
        }

        // Só consultar a API quando o utilizador clicar
        binding.btnAtualizarItens.setOnClickListener(v -> {

            binding.btnAtualizarItens.setEnabled(false);
            binding.btnAtualizarItens.setText(
                    R.string.despensa_atualizando
            );

            gestor.getItensDespensaAPI(this);
        });


        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        // Preparar RecyclerView
        binding.recyclerItens.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        // Adicionar item
        binding.btnAdicionarItem.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    ItemFormActivity.class
            );

            startActivity(intent);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }


    @Override
    public void onRefreshListaItens(
            ArrayList<Item> itens,
            String nomeDespensa) {

        if (!isAdded() || binding == null) {
            return;
        }

        // Reativar o botão
        binding.btnAtualizarItens.setEnabled(true);
        binding.btnAtualizarItens.setText(
                R.string.despensa_atualizar
        );

        // Mostrar a lista mais recente
        mostrarItens(itens);

        Toast.makeText(
                requireContext(),
                "Despensa atualizada!",
                Toast.LENGTH_SHORT
        ).show();
    }

    @Override
    public void onErroItens(String mensagem) {

        if (!isAdded() || binding == null) {
            return;
        }

        // Permitir tentar novamente
        binding.btnAtualizarItens.setEnabled(true);
        binding.btnAtualizarItens.setText(
                R.string.despensa_atualizar
        );

        SingletonGestorSmartLiving gestor =
                SingletonGestorSmartLiving.getInstance(
                        requireContext()
                );

        // Se não existem dados guardados, apresentar o erro
        if (!gestor.temDespensaCarregada()) {

            binding.txtDespensaVazia.setText(mensagem);
        }

        // Se existem dados guardados, mantê-los visíveis
        Toast.makeText(
                requireContext(),
                mensagem,
                Toast.LENGTH_LONG
        ).show();
    }


    private void mostrarItens(ArrayList<Item> itens) {

        if (!isAdded() || binding == null) {
            return;
        }

        if (itens.isEmpty()) {

            binding.recyclerItens.setAdapter(null);
            binding.recyclerItens.setVisibility(View.GONE);

            binding.txtDespensaVazia.setVisibility(View.VISIBLE);
            binding.txtDespensaVazia.setText(
                    "Ainda não existem itens na despensa."
            );

            return;
        }

        binding.txtDespensaVazia.setVisibility(View.GONE);
        binding.recyclerItens.setVisibility(View.VISIBLE);

        ItemRecyclerAdapter adapter =
                new ItemRecyclerAdapter(
                        itens,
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

}