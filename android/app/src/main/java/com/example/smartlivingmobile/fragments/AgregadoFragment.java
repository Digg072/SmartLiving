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
import com.example.smartlivingmobile.adaptadores.MembroRecyclerAdapter;
import com.example.smartlivingmobile.databinding.FragmentAgregadoBinding;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.smartlivingmobile.listeners.AgregadoListener;
import com.example.smartlivingmobile.listeners.AlterarAgregadoListener;
import com.example.smartlivingmobile.modelo.Agregado;
import com.example.smartlivingmobile.modelo.SingletonGestorSmartLiving;

import com.example.smartlivingmobile.listeners.MembrosListener;
import com.example.smartlivingmobile.modelo.Membro;

import java.util.ArrayList;
import com.example.smartlivingmobile.HomeActivity;
import android.widget.EditText;

public class AgregadoFragment extends Fragment
        implements AgregadoListener,
        AlterarAgregadoListener,
        MembrosListener {

    private FragmentAgregadoBinding binding;
    private Agregado agregadoAtual;

    private boolean aCarregar = false;

    private boolean aAlterar = false;
    private boolean aCarregarMembros = false;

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

        binding.btnAdicionarMembro.setOnClickListener(
                v -> mostrarFormularioMembro()
        );

        binding.btnSairAgregado.setOnClickListener(
                v -> confirmarSaida()
        );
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
                aCarregarMembros ||
                aAlterar) {

            return;
        }

        aCarregar = true;

        binding.btnAdicionarMembro.setVisibility(View.GONE);
        binding.btnSairAgregado.setVisibility(View.GONE);
        binding.recyclerMembros.setVisibility(View.GONE);
        binding.recyclerMembros.setAdapter(null);
        binding.txtMembrosVazio.setVisibility(View.VISIBLE);
        binding.txtMembrosVazio.setText(
                "A carregar membros..."
        );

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

        carregarMembros();
    }

    private void confirmarEliminacao() {

        if (agregadoAtual == null ||
                !eGestor() ||
                aAlterar) {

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
                aAlterar) {

            return;
        }

        iniciarAlteracao();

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

        if (aAlterar && isAdded()) {

            ((HomeActivity) requireActivity())
                    .setNavegacaoAtiva(true);
        }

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

        binding.txtMembrosVazio.setText(
                "Não foi possível consultar os membros."
        );
    }

    @Override
    public void onAgregadoAlterado(String mensagem) {

        terminarAlteracao();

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

        terminarAlteracao();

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

    private void carregarMembros() {

        if (binding == null ||
                agregadoAtual == null ||
                aCarregarMembros ||
                aAlterar) {

            return;
        }

        aCarregarMembros = true;

        binding.btnEditarAgregado.setEnabled(false);

        binding.btnEliminarAgregado.setEnabled(false);

        binding.txtMembrosVazio.setVisibility(View.VISIBLE);

        binding.txtMembrosVazio.setText(
                "A carregar membros..."
        );

        SingletonGestorSmartLiving
                .getInstance(requireContext())
                .getMembrosAPI(
                        agregadoAtual.getId(),
                        this
                );
    }

    private void atualizarAcoesMembros() {

        boolean temAgregado = agregadoAtual != null;

        boolean gestor = temAgregado && eGestor();

        binding.btnAdicionarMembro.setVisibility(
                gestor ? View.VISIBLE : View.GONE
        );

        binding.btnSairAgregado.setVisibility(
                temAgregado && !gestor
                        ? View.VISIBLE
                        : View.GONE
        );

        binding.btnAdicionarMembro.setEnabled(!aAlterar);

        binding.btnSairAgregado.setEnabled(!aAlterar);

        binding.btnEditarAgregado.setEnabled(!aAlterar);

        binding.btnEliminarAgregado.setEnabled(!aAlterar);
    }

    private void iniciarAlteracao() {

        aAlterar = true;

        binding.btnAdicionarMembro.setEnabled(false);

        binding.btnSairAgregado.setEnabled(false);

        binding.btnEditarAgregado.setEnabled(false);

        binding.btnEliminarAgregado.setEnabled(false);

        binding.recyclerMembros.setVisibility(View.GONE);

        binding.txtMembrosVazio.setVisibility(View.VISIBLE);

        binding.txtMembrosVazio.setText(
                "A processar..."
        );

        ((HomeActivity) requireActivity())
                .setNavegacaoAtiva(false);
    }

    private void terminarAlteracao() {

        aAlterar = false;

        if (isAdded()) {

            ((HomeActivity) requireActivity())
                    .setNavegacaoAtiva(true);
        }
    }

    private void mostrarFormularioMembro() {

        if (agregadoAtual == null ||
                !eGestor() ||
                aAlterar ||
                aCarregarMembros) {

            return;
        }

        EditText edtUsername =
                new EditText(requireContext());

        edtUsername.setHint("Nome de utilizador");

        edtUsername.setSingleLine(true);

        AlertDialog dialog = new AlertDialog.Builder(
                requireContext())

                .setTitle("Adicionar membro")

                .setMessage(
                        "Introduz o nome de utilizador "
                                + "da pessoa que pretendes adicionar."
                )

                .setView(edtUsername)

                .setPositiveButton("Adicionar", null)

                .setNegativeButton("Cancelar", null)

                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String username = edtUsername.getText()
                            .toString()
                            .trim();

                    if (username.isEmpty()) {

                        edtUsername.setError(
                                "Introduz o nome de utilizador."
                        );

                        return;
                    }

                    if (username.length() > 255) {

                        edtUsername.setError(
                                "Nome de utilizador demasiado longo."
                        );

                        return;
                    }

                    dialog.dismiss();

                    adicionarMembro(username);
                });
    }

    private void adicionarMembro(String username) {

        if (agregadoAtual == null ||
                !eGestor() ||
                aAlterar ||
                aCarregarMembros) {

            return;
        }

        iniciarAlteracao();

        SingletonGestorSmartLiving
                .getInstance(requireContext())
                .adicionarMembroAPI(
                        agregadoAtual.getId(),
                        username,
                        this
                );
    }

    private void confirmarRemocao(Membro membro) {

        if (agregadoAtual == null ||
                !eGestor() ||
                membro.eGestor() ||
                aAlterar ||
                aCarregarMembros) {

            return;
        }

        new AlertDialog.Builder(requireContext())

                .setTitle("Remover membro")

                .setMessage(
                        "Tens a certeza de que pretendes remover "
                                + membro.getUsername()
                                + " do agregado familiar?"
                                + "\n\nO utilizador voltará a ter acesso "
                                + "à sua despensa pessoal."
                )

                .setPositiveButton(
                        "Remover",
                        (dialog, which) -> removerMembro(membro)
                )

                .setNegativeButton("Cancelar", null)

                .show();
    }

    private void removerMembro(Membro membro) {

        if (agregadoAtual == null ||
                !eGestor() ||
                membro.eGestor() ||
                aAlterar ||
                aCarregarMembros) {

            return;
        }

        iniciarAlteracao();

        SingletonGestorSmartLiving
                .getInstance(requireContext())
                .removerMembroAPI(
                        agregadoAtual.getId(),
                        membro.getUserId(),
                        this
                );
    }

    private void confirmarSaida() {

        if (agregadoAtual == null ||
                eGestor() ||
                aAlterar ||
                aCarregarMembros) {

            return;
        }

        new AlertDialog.Builder(requireContext())

                .setTitle("Sair do agregado")

                .setMessage(
                        "Tens a certeza de que pretendes "
                                + "sair do agregado familiar?"
                                + "\n\nDeixarás de ter acesso à despensa "
                                + "partilhada e voltarás a utilizar "
                                + "a tua despensa pessoal."
                )

                .setPositiveButton(
                        "Sair",
                        (dialog, which) -> sairAgregado()
                )

                .setNegativeButton("Cancelar", null)

                .show();
    }

    private void sairAgregado() {

        if (agregadoAtual == null ||
                eGestor() ||
                aAlterar ||
                aCarregarMembros) {

            return;
        }

        iniciarAlteracao();

        SingletonGestorSmartLiving
                .getInstance(requireContext())
                .sairAgregadoAPI(
                        agregadoAtual.getId(),
                        this
                );
    }

    @Override
    public void onResume() {
        super.onResume();
        carregarAgregado();
    }

    @Override
    public void onRefreshListaMembros(
            ArrayList<Membro> membros) {

        aCarregarMembros = false;

        if (!isAdded() ||
                binding == null ||
                agregadoAtual == null ||
                aAlterar ||
                aCarregar) {

            return;
        }

        atualizarAcoesMembros();

        if (membros.isEmpty()) {

            binding.recyclerMembros.setAdapter(null);

            binding.recyclerMembros.setVisibility(View.GONE);

            binding.txtMembrosVazio.setVisibility(View.VISIBLE);

            binding.txtMembrosVazio.setText(
                    "Ainda não existem membros."
            );

            return;
        }

        MembroRecyclerAdapter adapter =
                new MembroRecyclerAdapter(
                        membros,
                        eGestor(),
                        membro -> confirmarRemocao(membro)
                );

        binding.recyclerMembros.setAdapter(adapter);

        binding.recyclerMembros.setVisibility(View.VISIBLE);

        binding.txtMembrosVazio.setVisibility(View.GONE);
    }

    @Override
    public void onErroMembros(String mensagem) {

        aCarregarMembros = false;

        if (!isAdded() ||
                binding == null ||
                agregadoAtual == null ||
                aAlterar ||
                aCarregar) {

            return;
        }

        atualizarAcoesMembros();

        binding.recyclerMembros.setVisibility(View.GONE);

        binding.txtMembrosVazio.setVisibility(View.VISIBLE);

        binding.txtMembrosVazio.setText(mensagem);
    }
}
