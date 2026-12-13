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

import com.example.smartlivingmobile.AgregadoFormActivity;
import com.example.smartlivingmobile.R;
import com.example.smartlivingmobile.databinding.FragmentAgregadoBinding;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.smartlivingmobile.listeners.AgregadoListener;
import com.example.smartlivingmobile.listeners.AlterarAgregadoListener;
import com.example.smartlivingmobile.modelo.Agregado;
import com.example.smartlivingmobile.modelo.SingletonGestorSmartLiving;

public class AgregadoFragment extends Fragment
        implements AgregadoListener, AlterarAgregadoListener {

    private FragmentAgregadoBinding binding;
    private Agregado agregadoAtual;

    private boolean aCarregar = false;

    private boolean aEliminar = false;

    public AgregadoFragment() {
        // Construtor vazio obrigatório
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        binding = FragmentAgregadoBinding.inflate(
                inflater, container, false
        );

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        // Preparar RecyclerView dos membros
        binding.recyclerMembros.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        // Botão Criar Agregado
        binding.btnCriarAgregado.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    AgregadoFormActivity.class
            );

            startActivity(intent);
        });

        binding.btnEditarAgregado.setOnClickListener(v -> {

            if (agregadoAtual == null || !eGestor()) {
                return;
            }

            Intent intent = new Intent(
                    requireContext(),
                    AgregadoFormActivity.class
            );

            intent.putExtra(
                    AgregadoFormActivity.EXTRA_AGREGADO_ID,
                    agregadoAtual.getId()
            );

            intent.putExtra(
                    AgregadoFormActivity.EXTRA_AGREGADO_NOME,
                    agregadoAtual.getNome()
            );

            startActivity(intent);
        });

        binding.btnEliminarAgregado.setOnClickListener(
                v -> confirmarEliminacao()
        );

        binding.btnCriarAgregado.setEnabled(false);
    }

    private boolean eGestor() {

        if (agregadoAtual == null || !isAdded()) {
            return false;
        }

        int utilizadorId =
                SingletonGestorSmartLiving
                        .getInstance(requireContext())
                        .getUtilizadorId();

        return agregadoAtual.getGestorId()
                == utilizadorId;
    }

    private void carregarAgregado() {

        if (binding == null ||
                aCarregar ||
                aEliminar) {

            return;
        }

        aCarregar = true;

        binding.btnCriarAgregado.setEnabled(false);

        binding.layoutGestaoAgregado.setVisibility(
                View.GONE
        );

        binding.txtEstadoAgregado.setVisibility(
                View.VISIBLE
        );

        binding.txtEstadoAgregado.setText(
                "A carregar agregado..."
        );

        SingletonGestorSmartLiving
                .getInstance(requireContext())
                .getAgregadoAPI(this);
    }

    private void mostrarAgregado() {

        binding.btnCriarAgregado.setEnabled(true);

        binding.btnEditarAgregado.setEnabled(true);

        binding.btnEliminarAgregado.setEnabled(true);

        binding.recyclerMembros.setVisibility(View.GONE);

        if (agregadoAtual == null) {

            binding.txtNomeAgregado.setText(
                    "Sem agregado"
            );

            binding.txtPapelAgregado.setText(
                    "Nenhum"
            );

            binding.txtEstadoAgregado.setVisibility(
                    View.VISIBLE
            );

            binding.txtEstadoAgregado.setText(
                    "Estás a utilizar a tua despensa pessoal."
            );

            binding.btnCriarAgregado.setVisibility(
                    View.VISIBLE
            );

            binding.layoutGestaoAgregado.setVisibility(
                    View.GONE
            );

            binding.txtMembrosVazio.setText(
                    "Ainda não pertences a um agregado."
            );

            return;
        }

        boolean gestor = eGestor();

        binding.txtNomeAgregado.setText(
                agregadoAtual.getNome()
        );

        binding.txtPapelAgregado.setText(
                gestor ? "Gestor" : "Membro"
        );

        binding.txtEstadoAgregado.setVisibility(
                View.VISIBLE
        );

        binding.txtEstadoAgregado.setText(
                "Estás a utilizar a despensa familiar."
        );

        binding.btnCriarAgregado.setVisibility(
                View.GONE
        );

        binding.layoutGestaoAgregado.setVisibility(
                gestor ? View.VISIBLE : View.GONE
        );

        binding.txtMembrosVazio.setText(
                "Consulta dos membros por implementar."
        );
    }

    private void confirmarEliminacao() {

        if (agregadoAtual == null ||
                !eGestor() ||
                aEliminar) {

            return;
        }

        new AlertDialog.Builder(requireContext())

                .setTitle("Eliminar agregado familiar")

                .setMessage(
                        "Tens a certeza de que pretendes "
                                + "eliminar o agregado "
                                + agregadoAtual.getNome() + "?"
                                + "\n\nA despensa familiar, os seus itens "
                                + "e o histórico serão eliminados."
                                + "\n\nTodos os membros voltarão "
                                + "às suas despensas pessoais."
                                + "\n\nEsta ação não pode ser desfeita."
                )

                .setPositiveButton(
                        "Eliminar",
                        (dialog, which) -> eliminarAgregado()
                )

                .setNegativeButton(
                        "Cancelar",
                        null
                )

                .show();
    }

    private void eliminarAgregado() {

        if (agregadoAtual == null ||
                !eGestor() ||
                aEliminar) {

            return;
        }

        aEliminar = true;

        binding.btnEditarAgregado.setEnabled(false);

        binding.btnEliminarAgregado.setEnabled(false);

        binding.btnEliminarAgregado.setText(
                "A eliminar..."
        );

        SingletonGestorSmartLiving
                .getInstance(requireContext())
                .eliminarAgregadoAPI(
                        agregadoAtual.getId(),
                        this
                );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onAgregadoCarregado(Agregado agregado) {

        aCarregar = false;

        if (!isAdded() || binding == null) {
            return;
        }

        agregadoAtual = agregado;

        mostrarAgregado();
    }

    @Override
    public void onErroAgregado(String mensagem) {

        aCarregar = false;

        if (!isAdded() || binding == null) {
            return;
        }

        agregadoAtual = null;

        binding.btnCriarAgregado.setEnabled(false);

        binding.layoutGestaoAgregado.setVisibility(
                View.GONE
        );

        binding.txtNomeAgregado.setText("—");

        binding.txtPapelAgregado.setText("—");

        binding.txtEstadoAgregado.setVisibility(
                View.VISIBLE
        );

        binding.txtEstadoAgregado.setText(mensagem);
    }

    @Override
    public void onAgregadoAlterado(String mensagem) {

        aEliminar = false;

        if (!isAdded() || binding == null) {
            return;
        }

        binding.btnEliminarAgregado.setText(
                R.string.agregado_eliminar
        );

        Toast.makeText(
                requireContext(),
                mensagem,
                Toast.LENGTH_LONG
        ).show();

        carregarAgregado();
    }

    @Override
    public void onErroAlterarAgregado(String mensagem) {

        aEliminar = false;

        if (!isAdded() || binding == null) {
            return;
        }

        binding.btnEliminarAgregado.setText(
                R.string.agregado_eliminar
        );

        Toast.makeText(
                requireContext(),
                mensagem,
                Toast.LENGTH_LONG
        ).show();

        carregarAgregado();
    }

    @Override
    public void onResume() {
        super.onResume();
        carregarAgregado();
    }
}
